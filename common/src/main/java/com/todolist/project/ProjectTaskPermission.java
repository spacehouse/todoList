package com.todolist.project;

import com.todolist.permission.PermissionCenter;
import com.todolist.permission.PermissionCenter.Context;
import com.todolist.permission.PermissionCenter.Operation;
import com.todolist.permission.PermissionCenter.Role;
import com.todolist.permission.PermissionCenter.ViewScope;
import net.minecraft.server.level.ServerPlayer;

/**
 * 项目任务创建权限：统一判定玩家能否在指定项目下新增任务。
 *
 * <p>个人项目只允许无主或本人所有；团队项目允许 OP、项目经理 / 负责人，
 * 普通成员需项目开启 {@code allowMemberCreate}。命令 {@code /todo task add}、
 * 导入命令与导入网络包共用本判定，避免三处权限矩阵漂移。
 */
public final class ProjectTaskPermission {

    /**
     * 工具类不允许实例化。
     */
    private ProjectTaskPermission() {
    }

    /**
     * 判断玩家是否允许在指定项目下新增任务。
     *
     * @param player  目标玩家
     * @param project 目标项目
     * @return 允许新增时返回 true
     */
    public static boolean canAddTask(ServerPlayer player, Project project) {
        if (player == null || project == null) {
            return false;
        }
        if (project.getScope() == Project.Scope.PERSONAL) {
            String ownerUuid = project.getOwnerUuid();
            return ownerUuid == null || ownerUuid.isEmpty() || ownerUuid.equals(player.getStringUUID());
        }
        if (com.todolist.compat.PlayerPermissionCompat.isGameMaster(player)) {
            return true;
        }
        String playerUuid = player.getStringUUID();
        boolean projectMember = project.getMemberRole(playerUuid) != null;
        Role role = resolveRole(project, playerUuid);
        boolean allowMemberCreate = project.isAllowMemberCreate();
        boolean allowAllPlayersClaimComplete = project.isAllowAllPlayersClaimComplete();
        Context context = new Context(ViewScope.TEAM_ALL, false, false, false, false, false,
                projectMember, allowMemberCreate, allowAllPlayersClaimComplete);
        return PermissionCenter.canPerform(Operation.ADD_TASK, role, context);
    }

    /**
     * 把项目成员角色映射为权限中心的角色枚举；非成员按 MEMBER 处理（由上下文成员标记拦截）。
     *
     * @param project    团队项目
     * @param playerUuid 玩家 UUID
     * @return 权限中心角色
     */
    private static Role resolveRole(Project project, String playerUuid) {
        Project.ProjectRole memberRole = project.getMemberRole(playerUuid);
        if (memberRole == Project.ProjectRole.PROJECT_MANAGER) {
            return Role.PROJECT_MANAGER;
        }
        if (memberRole == Project.ProjectRole.LEAD) {
            return Role.LEAD;
        }
        return Role.MEMBER;
    }
}
