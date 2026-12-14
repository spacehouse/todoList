package com.todolist.importer;

import com.todolist.compat.PlayerPermissionCompat;
import com.todolist.TodoConstants;
import com.todolist.TodoListCommon;
import com.todolist.network.ProjectPackets;
import com.todolist.project.Project;
import com.todolist.project.ProjectManager;
import com.todolist.project.ProjectNameFormatter;
import com.todolist.project.ProjectTaskPermission;
import com.todolist.storage.StorageFailureNotifier;
import com.todolist.task.Task;
import com.todolist.task.TaskStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * 任务导入的应用层入口：把「文档解析 → 目标项目解析 → 作用域/归属校验 → 落库」
 * 收敛到同一处，供 {@code /todo import} 命令与客户端导入网络包复用。
 *
 * <p>文档的解析与严格校验仍由 {@link TaskImporter} 负责（纯数据、无服务端上下文依赖）；
 * 本类只处理服务端上下文相关的部分：解析目标项目、校验文档作用域与目标项目一致、
 * 校验个人项目归属 / 团队项目创建权限，然后按作用域写入个人桶或团队桶。
 * 网络协议不携带作用域，因此格式 v2 的团队导入不需要改动协议。
 *
 * <p>本类不负责向客户端同步任务快照：命令层与网络包层在成功后按
 * {@link ImportResult#isTeamImport()} 选择个人同步或团队广播，保持本类只依赖存储与项目模型。
 */
public final class TaskImportService {

    private static final String LOG_PREFIX = "[task-import] ";

    /**
     * 工具类不允许实例化。
     */
    private TaskImportService() {
    }

    /**
     * 导入结果状态。
     */
    public enum Status {
        /** 导入并落库成功 */
        SUCCESS,
        /** 显式指定的项目不存在 */
        PROJECT_NOT_FOUND,
        /** 目标项目是团队项目，但文档声明为个人作用域（v1 文档也按个人处理） */
        PROJECT_NOT_PERSONAL,
        /** 目标项目无权写入（个人项目属他人 / 团队项目无创建权限） */
        PROJECT_NOT_ALLOWED,
        /** 文档声明团队作用域，但没有显式指定团队项目 */
        PROJECT_REQUIRED,
        /** 文档作用域与目标项目作用域不一致 */
        SCOPE_MISMATCH,
        /** 导入文档本身不合法（语法 / 版本 / 空 / 超限 / 字段校验失败） */
        INVALID_DOCUMENT,
        /** 解析器出现未预见的运行时异常 */
        PARSE_FAILED,
        /** 读取或写回存储失败 */
        STORAGE_FAILED,
        /** 存储处于维护中，暂不可写 */
        STORAGE_UNAVAILABLE,
        /** 缺少服务端或玩家上下文等非法调用 */
        INVALID_REQUEST
    }

    /**
     * 一次导入的完整结果。
     *
     * @param status       结果状态
     * @param projectId    实际目标项目 ID（未分组时为 null）
     * @param document     文档解析结果（成功或文档级失败时均非 null）
     * @param total        导入任务总数（失败为 0）
     * @param subtaskCount 导入的子任务数（失败为 0）
     * @param storageError 存储异常（仅 STORAGE_FAILED / STORAGE_UNAVAILABLE 时非 null）
     */
    public record ImportResult(Status status,
                               String projectId,
                               TaskImporter.Result document,
                               int total,
                               int subtaskCount,
                               Throwable storageError) {

        /**
         * 判断本次导入是否成功。
         *
         * @return 成功返回 true
         */
        public boolean isSuccess() {
            return status == Status.SUCCESS;
        }

        /**
         * 返回顶层任务数（总数减子任务数）。
         *
         * @return 顶层任务数
         */
        public int parentCount() {
            return Math.max(0, total - subtaskCount);
        }

        /**
         * 返回文档级错误码（仅 INVALID_DOCUMENT 时可能非 null）。
         *
         * @return 错误码；字段级错误与成功时为 null
         */
        public String documentErrorCode() {
            return document == null ? null : document.documentErrorCode();
        }

        /**
         * 返回错误明细（字段级错误为多条，文档级错误为单条）。
         *
         * @return 错误明细列表
         */
        public List<String> errors() {
            return document == null ? List.of() : document.errors();
        }

        /**
         * 返回文档声明的作用域；无文档或解析失败时按 PERSONAL 处理。
         *
         * @return 导入作用域
         */
        public Task.Scope scope() {
            if (document == null || document.tasks().isEmpty()) {
                return Task.Scope.PERSONAL;
            }
            Task.Scope scope = document.tasks().get(0).getScope();
            return scope == null ? Task.Scope.PERSONAL : scope;
        }

        /**
         * 判断本次导入是否为团队任务（供调用方选择个人同步或团队广播）。
         *
         * @return 团队作用域返回 true
         */
        public boolean isTeamImport() {
            return scope() == Task.Scope.TEAM;
        }
    }

    /**
     * 文档来源：把“从 JSON 文本 / 从文件”统一成同一个解析函数，便于两种入口共用落库流程。
     */
    @FunctionalInterface
    private interface DocumentSource {
        /**
         * 解析导入文档。
         *
         * @param context 导入上下文（创建者与目标项目）
         * @return 解析结果
         */
        TaskImporter.Result parse(TaskImporter.ImportContext context);
    }

    /**
     * 从 JSON 文本导入任务（网络包路径）。
     *
     * @param server          当前服务端
     * @param player          发包玩家（导入任务强制归属该玩家）
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目选择器（ID 或名称），null / 空白表示按默认规则解析
     * @return 导入结果
     */
    public static ImportResult importJson(MinecraftServer server,
                                          ServerPlayer player,
                                          String json,
                                          String projectSelector) {
        return importDocument(server, player, projectSelector,
                context -> TaskImporter.importTasks(json, context));
    }

    /**
     * 从文件导入任务（命令路径）。
     *
     * @param server          当前服务端
     * @param player          执行导入的玩家（导入任务强制归属该玩家）
     * @param file            已解析好的导入文件路径
     * @param projectSelector 目标项目选择器（ID 或名称），null / 空白表示按默认规则解析
     * @return 导入结果
     */
    public static ImportResult importFile(MinecraftServer server,
                                          ServerPlayer player,
                                          Path file,
                                          String projectSelector) {
        return importDocument(server, player, projectSelector,
                context -> TaskImporter.parse(file, context));
    }

    /**
     * 导入流程主干：解析目标项目 → 解析文档 → 校验作用域/权限 → 按作用域落库。
     *
     * @param server          当前服务端
     * @param player          执行导入的玩家
     * @param projectSelector 目标项目选择器
     * @param source          文档来源
     * @return 导入结果
     */
    private static ImportResult importDocument(MinecraftServer server,
                                               ServerPlayer player,
                                               String projectSelector,
                                               DocumentSource source) {
        if (server == null || player == null) {
            return new ImportResult(Status.INVALID_REQUEST, null, null, 0, 0, null);
        }
        ProjectResolution target = resolveProjectCandidate(player, projectSelector);
        if (target.status() != Status.SUCCESS) {
            return new ImportResult(target.status(), target.projectId(), null, 0, 0, null);
        }
        TaskImporter.ImportContext context = new TaskImporter.ImportContext(
                player.getStringUUID(),
                target.projectId());
        TaskImporter.Result parsed;
        try {
            parsed = source.parse(context);
        } catch (RuntimeException exception) {
            // 解析器已覆盖已知异常输入，这里是最后防线：任何未预见的运行时异常按通用失败返回，
            // 不让异常直穿命令线程或服务端主线程
            TodoConstants.LOGGER.error(LOG_PREFIX + "unexpected failure while parsing import document for {}",
                    player.getStringUUID(), exception);
            return new ImportResult(Status.PARSE_FAILED, target.projectId(), null, 0, 0, null);
        }
        if (parsed == null || !parsed.isSuccess()) {
            return new ImportResult(Status.INVALID_DOCUMENT, target.projectId(), parsed, 0, 0, null);
        }
        Task.Scope scope = parsed.tasks().get(0).getScope();
        Status validation = validateTargetScope(player, target, scope);
        if (validation != Status.SUCCESS) {
            return new ImportResult(validation, target.projectId(), parsed, 0, 0, null);
        }
        TaskStorage storage = TodoListCommon.getTaskStorage();
        try {
            if (scope == Task.Scope.TEAM) {
                List<Task> tasks = storage.loadTeamTasks();
                tasks.addAll(parsed.tasks());
                storage.saveTeamTasks(tasks);
            } else {
                List<Task> tasks = storage.loadPersonalTasks(server, player.getUUID());
                tasks.addAll(parsed.tasks());
                storage.savePersonalTasks(server, player.getUUID(), tasks);
            }
            long subtasks = parsed.tasks().stream().filter(Task::isSubtask).count();
            TodoConstants.LOGGER.info(LOG_PREFIX + "imported {} {} tasks ({} subtasks) for {} into project {}",
                    parsed.tasks().size(), scope.name().toLowerCase(java.util.Locale.ROOT),
                    subtasks, player.getStringUUID(),
                    target.projectId() == null ? "<ungrouped>" : target.projectId());
            return new ImportResult(Status.SUCCESS, target.projectId(), parsed,
                    parsed.tasks().size(), (int) subtasks, null);
        } catch (IOException exception) {
            TodoConstants.LOGGER.error(LOG_PREFIX + "failed to persist imported tasks for {}",
                    player.getStringUUID(), exception);
            Status status = StorageFailureNotifier.isStorageUnavailable(exception)
                    ? Status.STORAGE_UNAVAILABLE
                    : Status.STORAGE_FAILED;
            return new ImportResult(status, target.projectId(), parsed, 0, 0, exception);
        }
    }

    /**
     * 解析目标项目候选（不校验作用域，作用域要等文档解析后才知道）。
     *
     * <p>选择器为空时沿用任务新增的归属规则：优先当前激活的个人项目，其次默认个人项目；
     * 团队导入必须显式指定项目，因此空选择器只可能解析出个人项目（或未分组）。
     *
     * @param player          执行导入的玩家
     * @param projectSelector 目标项目选择器
     * @return 解析结果（成功时 projectId 可能为 null）
     */
    private static ProjectResolution resolveProjectCandidate(ServerPlayer player, String projectSelector) {
        String normalizedSelector = projectSelector == null ? "" : projectSelector.trim();
        if (normalizedSelector.isEmpty()) {
            String defaultProjectId = resolveDefaultProjectId(player);
            Project project = defaultProjectId == null
                    ? null
                    : TodoListCommon.getProjectManager().getProject(defaultProjectId);
            return new ProjectResolution(Status.SUCCESS, project, defaultProjectId, false);
        }
        Project project = resolveProject(normalizedSelector, player);
        if (project == null) {
            return new ProjectResolution(Status.PROJECT_NOT_FOUND, null, null, true);
        }
        return new ProjectResolution(Status.SUCCESS, project, project.getId(), true);
    }

    /**
     * 校验文档作用域与目标项目是否匹配、当前玩家是否有写入权限。
     *
     * <ul>
     *   <li>团队作用域：必须显式指定团队项目；目标不是团队项目 → {@code SCOPE_MISMATCH}；
     *       无团队任务创建权限 → {@code PROJECT_NOT_ALLOWED}</li>
     *   <li>个人作用域：目标不能是团队项目（v1 文档维持原有 {@code PROJECT_NOT_PERSONAL} 反馈）；
     *       个人项目必须无主或本人所有</li>
     * </ul>
     *
     * @param player 执行导入的玩家
     * @param target 目标项目解析结果
     * @param scope  文档作用域
     * @return 校验通过的 SUCCESS，或具体失败状态
     */
    private static Status validateTargetScope(ServerPlayer player, ProjectResolution target, Task.Scope scope) {
        if (scope == Task.Scope.TEAM) {
            if (!target.explicit() || target.project() == null) {
                return Status.PROJECT_REQUIRED;
            }
            if (target.project().getScope() != Project.Scope.TEAM) {
                return Status.SCOPE_MISMATCH;
            }
            if (!ProjectTaskPermission.canAddTask(player, target.project())) {
                return Status.PROJECT_NOT_ALLOWED;
            }
            return Status.SUCCESS;
        }
        if (target.project() != null && target.project().getScope() != Project.Scope.PERSONAL) {
            return Status.PROJECT_NOT_PERSONAL;
        }
        if (target.project() != null && !isProjectBindable(target.project(), player)) {
            return Status.PROJECT_NOT_ALLOWED;
        }
        return Status.SUCCESS;
    }

    /**
     * 解析默认目标项目 ID：优先玩家当前激活的个人项目，其次默认个人项目。
     *
     * <p>与 {@code /todo task add} 的归属规则一致；激活项目是团队项目或属于他人时跳过。
     *
     * @param player 目标玩家
     * @return 可绑定的个人项目 ID；没有时返回 null（任务不绑定项目）
     */
    public static String resolveDefaultProjectId(ServerPlayer player) {
        if (player == null) {
            return null;
        }
        String activeProjectId = ProjectPackets.getActiveProjectId(player);
        if (activeProjectId != null && !activeProjectId.isBlank()) {
            Project active = TodoListCommon.getProjectManager().getProject(activeProjectId);
            if (active != null
                    && active.getScope() == Project.Scope.PERSONAL
                    && isProjectBindable(active, player)) {
                return activeProjectId;
            }
        }
        String defaultId = ProjectNameFormatter.DEFAULT_PERSONAL_PROJECT_ID;
        Project defaultProject = TodoListCommon.getProjectManager().getProject(defaultId);
        if (defaultProject != null
                && defaultProject.getScope() == Project.Scope.PERSONAL
                && isProjectBindable(defaultProject, player)) {
            return defaultId;
        }
        return null;
    }

    /**
     * 按项目选择器为指定玩家解析项目：先按 ID 精确查找，再按名称在全部项目中精确匹配。
     *
     * <p>团队项目也会被返回（由调用方做作用域校验并给出更准确的拒绝状态）；
     * 名称可能跨玩家重名，优先返回当前玩家可绑定的同名项目，其次返回第一个同名项目，
     * 以便在全部同名项目都属于他人时给出「归属不允许」而不是「项目不存在」。
     *
     * @param selector 项目 ID 或名称
     * @param player   目标玩家
     * @return 匹配的项目；都不存在时返回 null
     */
    public static Project resolveProject(String selector, ServerPlayer player) {
        if (selector == null || selector.isBlank()) {
            return null;
        }
        String normalized = selector.trim();
        ProjectManager projectManager = TodoListCommon.getProjectManager();
        Project byId = projectManager.getProject(normalized);
        if (byId != null) {
            return byId;
        }
        Project firstMatch = null;
        for (Project project : projectManager.getAllProjects()) {
            if (!normalized.equals(project.getName())) {
                continue;
            }
            if (isProjectBindable(project, player)) {
                return project;
            }
            if (firstMatch == null) {
                firstMatch = project;
            }
        }
        return firstMatch;
    }

    /**
     * 判断项目是否允许指定玩家绑定写入：个人项目只允许无主或本人所有；
     * 团队项目允许 OP、项目所有者与任意成员（为后续团队导入预留）。
     *
     * @param project 目标项目
     * @param player  目标玩家
     * @return 允许写入时返回 true
     */
    public static boolean isProjectBindable(Project project, ServerPlayer player) {
        if (project == null || player == null) {
            return false;
        }
        String playerUuid = player.getStringUUID();
        if (project.getScope() == Project.Scope.PERSONAL) {
            String ownerUuid = project.getOwnerUuid();
            return ownerUuid == null || ownerUuid.isEmpty() || ownerUuid.equals(playerUuid);
        }
        if (PlayerPermissionCompat.isGameMaster(player)) {
            return true;
        }
        if (playerUuid.equals(project.getOwnerUuid())) {
            return true;
        }
        return project.getMemberRole(playerUuid) != null;
    }

    /**
     * 目标项目解析的中间结果。
     *
     * @param status    解析状态
     * @param project   目标项目对象（未分组 / 未找到时为 null）
     * @param projectId 目标项目 ID（成功且未分组时为 null）
     * @param explicit  是否由调用方显式指定（团队导入要求显式指定）
     */
    private record ProjectResolution(Status status, Project project, String projectId, boolean explicit) {
    }
}
