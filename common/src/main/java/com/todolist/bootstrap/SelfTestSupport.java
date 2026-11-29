package com.todolist.bootstrap;

import com.todolist.TodoConstants;
import com.todolist.TodoListCommon;
import com.todolist.importer.TaskImportService;
import com.todolist.material.MaterialIngredient;
import com.todolist.material.MaterialPlan;
import com.todolist.material.MaterialRecipe;
import com.todolist.material.MaterialRecipeIndex;
import com.todolist.material.MaterialResolver;
import com.todolist.material.MaterialTaskContext;
import com.todolist.material.MaterialTaskGenerator;
import com.todolist.material.MaterialTaskMode;
import com.todolist.material.VanillaMaterialRecipeResolver;
import com.todolist.network.TaskImportPackets;
import com.todolist.network.TaskPackets;
import com.todolist.project.Project;
import com.todolist.storage.H2ConnectionProvider;
import com.todolist.storage.H2StorageAvailability;
import com.todolist.task.Task;
import com.todolist.task.TaskManager;
import com.todolist.task.TaskStorage;
import com.todolist.task.TaskTrigger;
import com.todolist.trigger.TaskTriggerService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 服务端自检命令族（/todo selftest）的支撑类。
 *
 * <p>把原手测清单中的语义回归场景命令化：自动建任务/挂触发器（预生成）→
 * 直调服务端事件入口或存储链路 → 断言状态（自动验证）。结果以
 * {@code [CMD][CASE ][PASS/FAIL]} 标签行输出（与离线 TestMain 框架同格式，
 * 面板 logparse 可直接解析），末尾输出 {@code SELFTEST SUMMARY} 汇总行供
 * verify-all 判定。
 *
 * <p>两档场景：控制台档（无需玩家，可在专用服务器控制台执行）与玩家档
 * （需要执行玩家，驱动 {@code TaskTriggerService.handle*} 事件入口）。
 * 所有场景使用独立数据（selftest 前缀任务 + 测试 UUID / 快照恢复），不污染真实数据。
 *
 * <p>2026-11-29 随触发器目标扩展（物品标签 / 带 NBT 的变体）新增 4 个场景：
 * 标签归属、NBT 子集匹配与 {@code Ingredient#toJson()} 的输出形态都依赖真实注册表 / 配方数据，
 * 离线测试无法覆盖，只能在这里实机断言。
 *
 * <p>边界：本类直调事件入口，验证「事件入口 → 触发引擎 → H2 存储」链路；
 * Mixin 真实注入层（真实合成/掉落）不在此覆盖，由 L1 启动冒烟与视觉抽查兜底。
 */
public final class SelfTestSupport {
    private SelfTestSupport() {
    }

    /** verify-all 轮询判定的汇总 marker（非标签行）。 */
    public static final String SUMMARY_MARKER = "SELFTEST SUMMARY";
    /** 自检专用 UUID（控制台档的存储隔离空间）。 */
    private static final UUID SELFTEST_UUID =
            UUID.nameUUIDFromBytes("todolist-selftest".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final String CASE_PREFIX = "selftest.";
    private static final String TASK_MARK = "selftest-";

    /** 单场景定义。 */
    private record SelfCase(String id, String title, boolean requiresPlayer, CaseBody body) {
    }

    @FunctionalInterface
    private interface CaseBody {
        void run(MinecraftServer server, ServerPlayer player) throws Exception;
    }

    /** 单场景执行结果。 */
    public record CaseResult(String id, String title, boolean pass, long ms, String detail) {
    }

    /** 套件执行汇总。 */
    public record SuiteResult(int pass, int fail, List<CaseResult> results) {
        public int total() {
            return pass + fail;
        }
    }

    private static class SelfTestAssertion extends AssertionError {
        private SelfTestAssertion(String message) {
            super(message);
        }
    }

    private static void check(boolean cond, String detail) {
        if (!cond) {
            throw new SelfTestAssertion(detail);
        }
    }

    /**
     * 是否处于自动模式：系统属性 todolist.selftest.auto 或环境变量
     * TODOLIST_SELFTEST_AUTO 置 1/true（服务端启动完成后自动执行控制台档）。
     */
    public static boolean isAutoMode() {
        return flagValue("todolist.selftest.auto", "TODOLIST_SELFTEST_AUTO");
    }

    /** 自动模式下自检完成后是否自动停服（todolist.selftest.stop / TODOLIST_SELFTEST_STOP）。 */
    static boolean isAutoStop() {
        return flagValue("todolist.selftest.stop", "TODOLIST_SELFTEST_STOP");
    }

    private static boolean flagValue(String propKey, String envKey) {
        String v = System.getProperty(propKey, "");
        if (v.isEmpty()) {
            v = System.getenv(envKey) == null ? "" : System.getenv(envKey);
        }
        return v.equals("1") || v.equalsIgnoreCase("true");
    }

    /** 场景注册表（顺序即执行顺序）。 */
    private static final List<SelfCase> CASES = List.of(
            // ---- 控制台档（无需玩家） ----
            new SelfCase("storage-availability", "H2 存储可用与健康检查", false,
                    SelfTestSupport::caseStorageAvailability),
            new SelfCase("h2-roundtrip", "任务含触发器落库重读一致", false,
                    SelfTestSupport::caseH2Roundtrip),
            new SelfCase("trigger-machine", "真实 H2 往返后的父任务级联状态机", false,
                    SelfTestSupport::caseTriggerMachine),
            new SelfCase("merge-assignee-reset", "领取人变更清零与引擎进度合并", false,
                    SelfTestSupport::caseMergeAssigneeReset),
            new SelfCase("material-tag-target", "真实配方取回标签身份并生成 #标签 目标", false,
                    SelfTestSupport::caseMaterialTagTarget),
            // ---- 玩家档（需要执行玩家） ----
            new SelfCase("trigger-collect", "收集触发器：背包塞入即推进并完成", true,
                    SelfTestSupport::caseTriggerCollect),
            new SelfCase("trigger-tag-collect", "标签收集：任意成员聚合、非成员不计、潜影盒内计入", true,
                    SelfTestSupport::caseTriggerTagCollect),
            new SelfCase("trigger-variant-collect", "变体收集：NBT 子集匹配、附魔书子集、裸目标回归", true,
                    SelfTestSupport::caseTriggerVariantCollect),
            new SelfCase("trigger-tag-craft", "标签与变体目标被携带 NBT 的合成产物推进", true,
                    SelfTestSupport::caseTriggerTagCraft),
            new SelfCase("trigger-first-load", "先持有后建触发器应立即完成", true,
                    SelfTestSupport::caseTriggerFirstLoad),
            new SelfCase("trigger-craft", "合成触发器累计语义", true,
                    SelfTestSupport::caseTriggerCraft),
            new SelfCase("trigger-break", "破坏方块触发器累计语义", true,
                    SelfTestSupport::caseTriggerBreak),
            new SelfCase("trigger-kill", "击杀触发器累计语义", true,
                    SelfTestSupport::caseTriggerKill),
            new SelfCase("trigger-advancement", "进度触发器一次性上报", true,
                    SelfTestSupport::caseTriggerAdvancement),
            new SelfCase("persist-roundtrip", "引擎进度落库后重载保持", true,
                    SelfTestSupport::casePersistRoundtrip),
            new SelfCase("import-json", "JSON 导入服务落库与回执映射", true,
                    SelfTestSupport::caseImportJson),
            new SelfCase("team-import", "团队项目 JSON 导入落库与未指派语义", true,
                    SelfTestSupport::caseTeamImport),
            new SelfCase("trigger-cascade", "父任务级联完成真实数据版", true,
                    SelfTestSupport::caseTriggerCascade)
    );

    /** 列出场景 id（requiresPlayer 过滤；includePlayer 为 false 时只给控制台档）。 */
    public static List<String> caseIds(boolean includePlayer) {
        List<String> ids = new ArrayList<>();
        for (SelfCase c : CASES) {
            if (includePlayer || !c.requiresPlayer()) {
                ids.add(c.id());
            }
        }
        return ids;
    }

    /**
     * 执行自检套件，输出标签行与汇总。
     *
     * @param server   当前服务端
     * @param player   执行玩家（null = 控制台模式，只跑控制台档）
     * @param onlyId   只跑指定场景；null 或 "all" 表示全部
     * @param lineSink 每行输出的出口（命令反馈 / 日志）
     * @return 套件汇总
     */
    public static SuiteResult runSuite(MinecraftServer server, ServerPlayer player,
                                       String onlyId, Consumer<String> lineSink) {
        // 探针：记录 server.execute 在当前线程的真实调度行为（同步直跑 or 入队延迟）
        final boolean[] probeRan = {false};
        long probeSubmit = System.currentTimeMillis();
        server.execute(() -> {
            probeRan[0] = true;
            TodoConstants.LOGGER.info("[selftest] 探针 runnable 线程={} 距提交={}ms",
                    Thread.currentThread().getName(), System.currentTimeMillis() - probeSubmit);
        });
        TodoConstants.LOGGER.info("[selftest] 探针提交线程={} 同步已跑={}",
                Thread.currentThread().getName(), probeRan[0]);
        boolean includePlayer = player != null;
        List<SelfCase> selected = new ArrayList<>();
        for (SelfCase c : CASES) {
            if (c.requiresPlayer() && !includePlayer) {
                continue;
            }
            if (onlyId != null && !"all".equals(onlyId) && !c.id().equals(onlyId)) {
                continue;
            }
            selected.add(c);
        }
        List<CaseResult> results = new ArrayList<>();
        int pass = 0;
        int fail = 0;
        for (SelfCase c : selected) {
            String name = CASE_PREFIX + c.id();
            lineSink.accept("[CMD][CASE ][RUN] " + name);
            long start = System.nanoTime();
            CaseResult r;
            try {
                c.body().run(server, player);
                long ms = (System.nanoTime() - start) / 1_000_000L;
                r = new CaseResult(c.id(), c.title(), true, ms, null);
                lineSink.accept("[CMD][CASE ][PASS] " + name + " (" + ms + " ms)");
            } catch (Throwable t) {
                long ms = (System.nanoTime() - start) / 1_000_000L;
                r = new CaseResult(c.id(), c.title(), false, ms, String.valueOf(t.getMessage()));
                lineSink.accept("[CMD][CASE ][FAIL] " + name + " (" + ms + " ms)");
                lineSink.accept("    失败详情: " + t.getMessage());
            }
            if (r.pass()) {
                pass++;
            } else {
                fail++;
            }
            results.add(r);
        }
        long totalMs = results.stream().mapToLong(CaseResult::ms).sum();
        lineSink.accept("[CMD][GROUP][" + (fail == 0 ? "PASS" : "FAIL") + "] SELFTEST ("
                + totalMs + " ms)");
        lineSink.accept(SUMMARY_MARKER + " pass=" + pass + " fail=" + fail
                + " total=" + results.size()
                + (includePlayer ? " mode=player" : " mode=console"));
        return new SuiteResult(pass, fail, results);
    }

    /** 启动钩子入口：控制台档自动执行（走日志输出），autoStop 模式下跑完自动停服。 */
    public static void runConsoleSuite(MinecraftServer server) {
        server.execute(() -> {
            TodoConstants.LOGGER.info("[selftest] 自动模式：开始执行控制台档自检（{} 个场景）",
                    caseIds(false).size());
            SuiteResult result = runSuite(server, null, "all", line -> TodoConstants.LOGGER.info(line));
            if (isAutoStop()) {
                TodoConstants.LOGGER.info("[selftest] autoStop：自检完成，准备停服");
                server.execute(() -> server.halt(false));
            }
        });
    }

    // ==================== 控制台档场景 ====================

    private static void caseStorageAvailability(MinecraftServer server, ServerPlayer player) {
        H2StorageAvailability.StatusSnapshot snap = H2StorageAvailability.getStatusSnapshot(
                new H2ConnectionProvider().getDatabaseBasePath());
        check(snap.isAvailable(), "H2 存储不可用: " + snap.getMessage());
    }

    private static void caseH2Roundtrip(MinecraftServer server, ServerPlayer player) throws Exception {
        TaskStorage storage = TodoListCommon.getTaskStorage();
        UUID uuid = SELFTEST_UUID;
        List<Task> snapshot = storage.loadPersonalTasks(server, uuid);
        try {
            TaskManager tm = new TaskManager();
            Task parent = tm.addTask(TASK_MARK + "父任务", "");
            Task child = tm.addTask(TASK_MARK + "子任务", "");
            child.setParentTaskId(parent.getId());
            child.setTrigger(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 10));
            child.getTrigger().setProgress(4);
            tm.addTask(child);
            storage.savePersonalTasks(server, uuid, tm.getAllTasks());

            List<Task> reloaded = storage.loadPersonalTasks(server, uuid);
            check(reloaded.size() == 2, "重读数量应為 2，实际 " + reloaded.size());
            Task reChild = reloaded.stream()
                    .filter(t -> t.getTrigger() != null).findFirst().orElse(null);
            check(reChild != null, "重读后应存在挂触发器的任务");
            check(reChild.getTrigger().getProgress() == 4,
                    "触发器进度应保持 4，实际 " + reChild.getTrigger().getProgress());
            check(reChild.getTrigger().getTargetCount() == 10, "触发器目标数量应保持 10");
            Task reParent = reloaded.stream()
                    .filter(t -> t.getId().equals(reChild.getParentTaskId())).findFirst().orElse(null);
            check(reParent != null, "父子关系应在往返后保持");
        } finally {
            storage.savePersonalTasks(server, uuid, snapshot);
        }
    }

    private static void caseTriggerMachine(MinecraftServer server, ServerPlayer player) throws Exception {
        TaskStorage storage = TodoListCommon.getTaskStorage();
        UUID uuid = SELFTEST_UUID;
        List<Task> snapshot = storage.loadPersonalTasks(server, uuid);
        try {
            TaskManager tm = new TaskManager();
            Task parent = tm.addTask(TASK_MARK + "级联父", "");
            Task child = tm.addTask(TASK_MARK + "级联子", "");
            child.setParentTaskId(parent.getId());
            child.setTrigger(new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot", 5));
            child.getTrigger().setProgress(2);
            tm.addTask(child);

            // 状态机：级联完成只切完成态、不改写触发器进度
            tm.toggleTaskCompletion(parent.getId());
            check(child.isCompleted(), "勾选父任务应级联完成子任务");
            check(child.getTrigger().getProgress() == 2, "级联不应改写触发器进度");

            // 真实 H2 往返后再验证状态持久化
            storage.savePersonalTasks(server, uuid, tm.getAllTasks());
            TaskManager reloaded = new TaskManager();
            for (Task t : storage.loadPersonalTasks(server, uuid)) {
                reloaded.addTask(t);
            }
            check(reloaded.getTask(parent.getId()).isCompleted(), "完成态应持久化");
            check(reloaded.getTask(child.getId()).isCompleted(), "级联完成态应持久化");

            // 级联还原
            reloaded.toggleTaskCompletion(parent.getId());
            check(!reloaded.getTask(child.getId()).isCompleted(), "取消勾选应级联还原");
            check(reloaded.getTask(child.getId()).getTrigger().getProgress() == 2,
                    "取消后触发器进度仍不被改写");
        } finally {
            storage.savePersonalTasks(server, uuid, snapshot);
        }
    }

    private static void caseMergeAssigneeReset(MinecraftServer server, ServerPlayer player) {
        Task a = new Task(TASK_MARK + "领取变更", "");
        a.setScope(Task.Scope.TEAM);
        a.setAssigneeUuid("uuid-owner-a");
        a.setTrigger(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 10));
        a.getTrigger().setProgress(5);

        List<Task> previous = new ArrayList<>();
        previous.add(cloneTask(a));
        List<Task> incoming = new ArrayList<>();
        Task changed = cloneTask(a);
        changed.setAssigneeUuid("uuid-owner-b");
        incoming.add(changed);

        TaskTriggerService.resetTriggerProgressOnAssigneeChange(previous, incoming);
        check(incoming.get(0).getTrigger().getProgress() == 0,
                "领取人变更后进度应清零");

        // merge 语义：引擎进度应并入即将保存的快照
        Task stored = cloneTask(a);
        stored.getTrigger().setProgress(0);
        List<Task> incoming2 = new ArrayList<>();
        incoming2.add(stored);
        TaskTriggerService.mergeTeamTriggerStateInto(incoming2);
        check(incoming2.get(0).getTrigger().getProgress() == 0,
                "merge 不应改变一致状态的任务进度");
    }

    /**
     * 真实配方上取回标签身份：原版箱子配方（8 块任意木板）经解析器应得到带 {@code minecraft:planks}
     * 标签身份的输入，材料反推生成「收集 #minecraft:planks ×8」。
     * {@code Ingredient#toJson()} 的输出形态随加载器补丁而异，这一条只能在真实服务端验证。
     */
    private static void caseMaterialTagTarget(MinecraftServer server, ServerPlayer player) {
        net.minecraft.resources.ResourceLocation chestId =
                new net.minecraft.resources.ResourceLocation("minecraft:chest");
        net.minecraft.world.item.crafting.Recipe<?> chestRecipe = null;
        for (net.minecraft.world.item.crafting.Recipe<?> recipe : server.getRecipeManager()
                .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
            if (recipe.getId().equals(chestId)) {
                chestRecipe = recipe;
                break;
            }
        }
        check(chestRecipe != null, "未找到原版箱子合成配方 minecraft:chest");

        MaterialRecipe material = new VanillaMaterialRecipeResolver().resolve(chestRecipe, server.registryAccess());
        check(material != null, "箱子配方应能解析为材料反推的中立模型");
        long taggedPlanks = material.inputs().stream()
                .filter(input -> "minecraft:planks".equals(input.tagId())).count();
        check(taggedPlanks == 8, "箱子配方应有 8 个带 minecraft:planks 标签身份的输入，实际 " + taggedPlanks
                + "（全部输入：" + describeInputs(material) + "）");

        MaterialRecipeIndex index = new MaterialRecipeIndex();
        index.add(material);
        MaterialPlan plan = MaterialResolver.resolve("minecraft:chest", 1, index);
        List<Task> tasks = MaterialTaskGenerator.generate(plan, "minecraft:chest", 1,
                MaterialTaskMode.TARGET_WITH_MATERIALS,
                new MaterialTaskContext(null, Task.Scope.PERSONAL, null, null, null, null));
        Task planksTask = tasks.stream()
                .filter(task -> task.getTrigger() != null && "#minecraft:planks".equals(task.getTrigger().getTarget()))
                .findFirst().orElse(null);
        check(planksTask != null, "材料反推应生成目标为 #minecraft:planks 的木板收集任务，实际目标："
                + tasks.stream().map(task -> task.getTrigger() == null ? "-" : task.getTrigger().getTarget()).toList());
        check(planksTask.getTrigger().getTargetCount() == 8,
                "木板任务数量应为 8，实际 " + planksTask.getTrigger().getTargetCount());
        check(planksTask.getTrigger().canMatch(), "标签目标的触发器应可参与匹配");
    }

    /** 拼接配方输入的诊断描述（标签身份 + 候选数），用于失败详情。 */
    private static String describeInputs(MaterialRecipe recipe) {
        StringBuilder builder = new StringBuilder();
        for (MaterialIngredient input : recipe.inputs()) {
            builder.append(input.isTagged() ? "#" + input.tagId() : input.representative())
                    .append("×").append(input.count()).append(' ');
        }
        return builder.toString().trim();
    }

    // ==================== 玩家档场景 ====================

    private static void caseTriggerCollect(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32));
        try {
            // 清背包后引擎重算：无物品 → 进度 0
            List<ItemStack> backup = snapshotInventory(player);
            try {
                player.getInventory().clearContent();
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, t.getId(), 0, false, "空背包阶段");

                // 塞入 32 个铁锭 → 真实背包重读 → 推进并完成
                player.getInventory().add(new ItemStack(Items.IRON_INGOT, 32));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, t.getId(), 32, true, "塞入 32 铁锭后");
            } finally {
                restoreInventory(player, backup);
                TaskTriggerService.selftestInventoryChanged(player);
            }
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    private static void caseTriggerFirstLoad(MinecraftServer server, ServerPlayer player) throws Exception {
        List<ItemStack> backup = snapshotInventory(player);
        Task t = null;
        try {
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.IRON_INGOT, 32));
            // 先持有物品，再创建触发器任务并保存
            t = prepareTriggerTask(server, player,
                    new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32));
            TaskTriggerService.invalidatePersonal(server, player.getUUID());
            TaskTriggerService.selftestInventoryChanged(player);
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 32, true, "已有存量时建触发器应立即完成");
        } finally {
            restoreInventory(player, backup);
            TaskTriggerService.selftestInventoryChanged(player);
            if (t != null) {
                cleanupTask(server, player, t.getId());
            }
        }
    }

    private static void caseTriggerCraft(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot", 5));
        try {
            TaskTriggerService.selftestItemCrafted(player, "minecraft:iron_ingot", 3);
            TaskTriggerService.selftestItemCrafted(player, "minecraft:iron_ingot", 2);
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 5, true, "合成 3+2 后");
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    private static void caseTriggerBreak(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 3));
        try {
            for (int i = 0; i < 3; i++) {
                TaskTriggerService.selftestBlockBroken(player, "minecraft:stone");
            }
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 3, true, "破坏 3 次后");
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    private static void caseTriggerKill(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 2));
        try {
            TaskTriggerService.selftestEntityKilled(player, "minecraft:zombie");
            TaskTriggerService.selftestEntityKilled(player, "minecraft:zombie");
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 2, true, "击杀 2 次后");
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    private static void caseTriggerAdvancement(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.ADVANCEMENT, "minecraft:story/mine_stone", 1));
        try {
            TaskTriggerService.selftestAdvancementAwarded(player, "minecraft:story/mine_stone");
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 1, true, "达成进度后");
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    private static void casePersistRoundtrip(MinecraftServer server, ServerPlayer player) throws Exception {
        Task t = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot", 10));
        try {
            TaskTriggerService.selftestItemCrafted(player, "minecraft:iron_ingot", 6);
            TaskTriggerService.flushForPlayer(player);
            // 清引擎桶模拟重进世界，重载后进度应保持且可继续推进
            TaskTriggerService.invalidatePersonal(server, player.getUUID());
            TaskTriggerService.selftestItemCrafted(player, "minecraft:iron_ingot", 4);
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, t.getId(), 10, true, "桶清空重载后继续推进");
        } finally {
            cleanupTask(server, player, t.getId());
        }
    }

    /**
     * 导入服务场景：把一段导入 JSON 交给公共导入入口（网络包与命令共用），
     * 断言任务落库、父子关系、创建者与回执映射，最后恢复玩家任务快照。
     *
     * <p>这条场景在真实服务端与真实 H2 上执行，覆盖网络包入口在服务端侧依赖的
     * 落库链路；网络编解码与请求分块由离线 taskImportPacketTest 覆盖。
     */
    private static void caseImportJson(MinecraftServer server, ServerPlayer player) throws Exception {
        UUID uuid = player.getUUID();
        TaskStorage storage = TodoListCommon.getTaskStorage();
        List<Task> snapshot = storage.loadPersonalTasks(server, uuid);
        try {
            String json = """
                    {
                      "formatVersion": 1,
                      "tasks": [
                        { "id": "parent", "title": "selftest-导入父任务",
                          "trigger": { "type": "ITEM_COLLECT", "target": "minecraft:iron_ingot", "targetCount": 3 } },
                        { "title": "selftest-导入子任务", "parentId": "parent" }
                      ]
                    }
                    """;
            TaskImportService.ImportResult result = TaskImportService.importJson(server, player, json, null);
            check(result.isSuccess(), "导入应成功，实际状态 " + result.status());
            check(result.total() == 2, "导入任务数应为 2，实际 " + result.total());
            check(result.subtaskCount() == 1, "导入子任务数应为 1，实际 " + result.subtaskCount());

            TaskImportPackets.Receipt receipt = TaskImportPackets.toReceipt(result);
            check(receipt.success(), "成功回执应为 success");
            check(TaskImportPackets.CODE_SUCCESS.equals(receipt.code()),
                    "成功回执码应为 ok，实际 " + receipt.code());
            check(receipt.total() == 2 && receipt.parentCount() == 1 && receipt.subtaskCount() == 1,
                    "回执计数应为 2/1/1，实际 " + receipt.total() + "/" + receipt.parentCount()
                            + "/" + receipt.subtaskCount());

            List<Task> reloaded = storage.loadPersonalTasks(server, uuid);
            Task parent = null;
            Task child = null;
            for (Task task : reloaded) {
                if ((TASK_MARK + "导入父任务").equals(task.getTitle())) {
                    parent = task;
                } else if ((TASK_MARK + "导入子任务").equals(task.getTitle())) {
                    child = task;
                }
            }
            check(parent != null, "导入父任务应落库");
            check(child != null, "导入子任务应落库");
            check(player.getStringUUID().equals(parent.getCreatorUuid()),
                    "导入任务创建者应为执行玩家，实际 " + parent.getCreatorUuid());
            check(parent.getId().equals(child.getParentTaskId()), "导入子任务应挂接到父任务");
            check(parent.getTrigger() != null
                            && TaskTrigger.Type.ITEM_COLLECT == parent.getTrigger().getType()
                            && "minecraft:iron_ingot".equals(parent.getTrigger().getTarget()),
                    "导入父任务的触发器应与文档一致");
        } finally {
            storage.savePersonalTasks(server, uuid, snapshot);
            TaskTriggerService.invalidatePersonal(server, uuid);
            // 恢复快照后同步一次，避免客户端残留在场景中导入的任务
            TaskPackets.syncTasksToPlayer(player);
        }
    }

    /**
     * 团队导入场景：临时团队项目 + v2 团队文档，断言团队桶落库、未指派语义与回执映射，
     * 最后恢复团队任务快照并删除临时项目。
     *
     * <p>发布局域网 / 专用服上的真实团队可见性由实机冒烟覆盖；本场景在真实服务端与真实 H2 上
     * 验证导入服务（网络包与命令共用的落库入口）的团队分支。
     */
    private static void caseTeamImport(MinecraftServer server, ServerPlayer player) throws Exception {
        UUID uuid = player.getUUID();
        TaskStorage storage = TodoListCommon.getTaskStorage();
        List<Task> teamSnapshot = storage.loadTeamTasks();
        int personalCount = storage.loadPersonalTasks(server, uuid).size();
        String projectId = "selftest-team-import-project";
        Project project = new Project(TASK_MARK + "团队导入项目", Project.Scope.TEAM, uuid.toString());
        project.setId(projectId);
        project.addMember(uuid.toString(), Project.ProjectRole.PROJECT_MANAGER, player.getName().getString());
        TodoListCommon.getProjectManager().addProject(project);
        try {
            String json = """
                    {
                      "formatVersion": 2,
                      "scope": "team",
                      "tasks": [
                        { "id": "parent", "title": "selftest-团队导入父任务",
                          "trigger": { "type": "ITEM_COLLECT", "target": "minecraft:iron_ingot", "targetCount": 3 } },
                        { "title": "selftest-团队导入子任务", "parentId": "parent" }
                      ]
                    }
                    """;
            TaskImportService.ImportResult result = TaskImportService.importJson(server, player, json, projectId);
            check(result.isSuccess(), "团队导入应成功，实际状态 " + result.status());
            check(result.isTeamImport(), "结果应标记为团队导入");
            check(result.total() == 2, "团队导入任务数应为 2，实际 " + result.total());
            check(result.subtaskCount() == 1, "团队导入子任务数应为 1，实际 " + result.subtaskCount());

            TaskImportPackets.Receipt receipt = TaskImportPackets.toReceipt(result);
            check(receipt.success(), "团队导入成功回执应为 success");
            check(TaskImportPackets.CODE_SUCCESS.equals(receipt.code()),
                    "团队导入成功回执码应为 ok，实际 " + receipt.code());

            List<Task> teamTasks = storage.loadTeamTasks();
            Task parent = null;
            Task child = null;
            for (Task task : teamTasks) {
                if ((TASK_MARK + "团队导入父任务").equals(task.getTitle())) {
                    parent = task;
                } else if ((TASK_MARK + "团队导入子任务").equals(task.getTitle())) {
                    child = task;
                }
            }
            check(parent != null, "团队导入父任务应落库");
            check(child != null, "团队导入子任务应落库");
            check(parent.getScope() == Task.Scope.TEAM, "团队任务作用域应为 TEAM");
            check(projectId.equals(parent.getProjectId()), "团队任务应归属临时团队项目");
            check(player.getStringUUID().equals(parent.getCreatorUuid()),
                    "团队任务创建者应为执行玩家，实际 " + parent.getCreatorUuid());
            check(parent.getAssigneeUuid() == null || parent.getAssigneeUuid().isEmpty(),
                    "导入的团队任务应保持未指派");
            check(parent.getId().equals(child.getParentTaskId()), "团队子任务应挂接父任务");
            check(parent.getTrigger() != null && parent.getTrigger().getProgress() == 0,
                    "未指派团队任务的触发器进度应保持 0");
            check(storage.loadPersonalTasks(server, uuid).size() == personalCount,
                    "团队导入不得写入个人桶");
        } finally {
            storage.saveTeamTasks(teamSnapshot);
            TodoListCommon.getProjectManager().deleteProject(projectId);
            com.todolist.project.ProjectSaveDebouncer.requestSave(server, Project.Scope.TEAM);
            TaskPackets.broadcastTeamTasks(server);
        }
    }

    private static void caseTriggerCascade(MinecraftServer server, ServerPlayer player) throws Exception {
        UUID uuid = player.getUUID();
        TaskStorage storage = TodoListCommon.getTaskStorage();
        List<Task> snapshot = storage.loadPersonalTasks(server, uuid);
        try {
            Task parent = new Task(TASK_MARK + "级联父", "");
            Task child = new Task(TASK_MARK + "级联子", "");
            child.setParentTaskId(parent.getId());
            child.setTrigger(new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 5));
            child.getTrigger().setProgress(1);
            TaskManager tm = new TaskManager();
            tm.addTask(parent);
            tm.addTask(child);
            TaskTriggerService.mergeTriggerStateInto(server, uuid, tm.getAllTasks());
            storage.savePersonalTasks(server, uuid, tm.getAllTasks());
            TaskTriggerService.invalidatePersonal(server, uuid);

            // 手动勾选父任务 → 级联完成真实数据
            TaskManager working = new TaskManager();
            for (Task t : storage.loadPersonalTasks(server, uuid)) {
                working.addTask(t);
            }
            working.toggleTaskCompletion(parent.getId());
            TaskTriggerService.mergeTriggerStateInto(server, uuid, working.getAllTasks());
            storage.savePersonalTasks(server, uuid, working.getAllTasks());

            TaskManager verify = new TaskManager();
            for (Task t : storage.loadPersonalTasks(server, uuid)) {
                verify.addTask(t);
            }
            check(verify.getTask(parent.getId()).isCompleted(), "父任务应已完成");
            check(verify.getTask(child.getId()).isCompleted(), "子任务应被级联完成");
            check(verify.getTask(child.getId()).getTrigger().getProgress() == 1,
                    "级联不应改写触发器进度");
        } finally {
            TaskTriggerService.mergeTriggerStateInto(server, uuid, snapshot);
            storage.savePersonalTasks(server, uuid, snapshot);
            TaskTriggerService.invalidatePersonal(server, uuid);
        }
    }

    /**
     * 标签收集：任意成员物品的数量聚合到同一个目标（橡木 5 + 云杉 3 → 8/8），非成员不计入，
     * 潜影盒内的成员同样计入（容器只展开一层）。标签归属走真实注册表，离线测试无法覆盖。
     */
    private static void caseTriggerTagCollect(MinecraftServer server, ServerPlayer player) throws Exception {
        Task tagTask = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8));
        try {
            List<ItemStack> backup = snapshotInventory(player);
            try {
                player.getInventory().clearContent();
                player.getInventory().add(new ItemStack(Items.STONE, 64));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, tagTask.getId(), 0, false, "只有非成员物品");

                player.getInventory().add(new ItemStack(Items.OAK_PLANKS, 5));
                player.getInventory().add(new ItemStack(Items.SPRUCE_PLANKS, 3));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, tagTask.getId(), 8, true, "橡木 5 + 云杉 3 聚合到标签");
            } finally {
                restoreInventory(player, backup);
                TaskTriggerService.selftestInventoryChanged(player);
            }
        } finally {
            cleanupTask(server, player, tagTask.getId());
        }

        Task boxedTask = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 6));
        try {
            List<ItemStack> backup = snapshotInventory(player);
            try {
                player.getInventory().clearContent();
                player.getInventory().add(shulkerBoxContaining("minecraft:birch_planks", 6));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, boxedTask.getId(), 6, true, "潜影盒内的白桦木板");
            } finally {
                restoreInventory(player, backup);
                TaskTriggerService.selftestInventoryChanged(player);
            }
        } finally {
            cleanupTask(server, player, boxedTask.getId());
        }
    }

    /**
     * 变体收集：只计入 NBT 满足目标子集的物品堆（治疗药水不计迅捷药水）；
     * 附魔书按子集匹配（「锋利 V」匹配带额外附魔的书，不匹配只有耐久的书）；
     * 不带 NBT 的裸目标仍计入该物品的任意变体（回归）。
     */
    private static void caseTriggerVariantCollect(MinecraftServer server, ServerPlayer player) throws Exception {
        List<ItemStack> backup = snapshotInventory(player);
        try {
            player.getInventory().clearContent();

            Task potionTask = prepareTriggerTask(server, player, new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT,
                    "minecraft:potion{Potion:\"minecraft:healing\"}", 3));
            try {
                player.getInventory().add(potion("minecraft:swiftness", 3));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, potionTask.getId(), 0, false, "只有迅捷药水");

                player.getInventory().add(potion("minecraft:healing", 2));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, potionTask.getId(), 2, false, "迅捷 3 + 治疗 2");

                player.getInventory().add(potion("minecraft:healing", 1));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, potionTask.getId(), 3, true, "治疗药水累计 3");
            } finally {
                cleanupTask(server, player, potionTask.getId());
            }

            Task bookTask = prepareTriggerTask(server, player, new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT,
                    "minecraft:enchanted_book{StoredEnchantments:[{id:\"minecraft:sharpness\",lvl:5s}]}", 1));
            try {
                player.getInventory().clearContent();
                player.getInventory().add(enchantedBook("minecraft:unbreaking", 3));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, bookTask.getId(), 0, false, "只有耐久附魔书");

                player.getInventory().add(enchantedBook("minecraft:sharpness", 5, "minecraft:unbreaking", 3));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, bookTask.getId(), 1, true, "锋利 V + 耐久 III 的附魔书");
            } finally {
                cleanupTask(server, player, bookTask.getId());
            }

            Task plainTask = prepareTriggerTask(server, player,
                    new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion", 10));
            try {
                player.getInventory().clearContent();
                player.getInventory().add(potion("minecraft:healing", 4));
                player.getInventory().add(potion("minecraft:swiftness", 6));
                TaskTriggerService.selftestInventoryChanged(player);
                TaskTriggerService.flushForPlayer(player);
                assertStoredProgress(server, player, plainTask.getId(), 10, true, "裸目标计入任意变体");
            } finally {
                cleanupTask(server, player, plainTask.getId());
            }
        } finally {
            restoreInventory(player, backup);
            TaskTriggerService.selftestInventoryChanged(player);
        }
    }

    /**
     * 携带 NBT 的合成事件：标签目标被任意成员产物推进而精确目标不受影响；
     * 变体目标只被 NBT 满足的产物推进，其他变体与不带 NBT 的产物都不推进。
     */
    private static void caseTriggerTagCraft(MinecraftServer server, ServerPlayer player) throws Exception {
        Task tagTask = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "#minecraft:planks", 4));
        Task exactTask = prepareTriggerTask(server, player,
                new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 4));
        try {
            TaskTriggerService.selftestItemCrafted(player, new ItemStack(Items.SPRUCE_PLANKS, 4));
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, tagTask.getId(), 4, true, "合成云杉木板推进标签目标");
            assertStoredProgress(server, player, exactTask.getId(), 0, false, "其他成员不推进精确目标");

            TaskTriggerService.selftestItemCrafted(player, new ItemStack(Items.OAK_PLANKS, 4));
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, exactTask.getId(), 4, true, "合成橡木木板推进精确目标");
        } finally {
            cleanupTask(server, player, tagTask.getId());
            cleanupTask(server, player, exactTask.getId());
        }

        Task variantTask = prepareTriggerTask(server, player, new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM,
                "minecraft:potion{Potion:\"minecraft:healing\"}", 2));
        try {
            TaskTriggerService.selftestItemCrafted(player, potion("minecraft:swiftness", 1));
            TaskTriggerService.selftestItemCrafted(player, new ItemStack(Items.POTION, 1));
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, variantTask.getId(), 0, false, "其他变体与无 NBT 产物不推进");

            TaskTriggerService.selftestItemCrafted(player, potion("minecraft:healing", 2));
            TaskTriggerService.flushForPlayer(player);
            assertStoredProgress(server, player, variantTask.getId(), 2, true, "NBT 满足的产物推进变体目标");
        } finally {
            cleanupTask(server, player, variantTask.getId());
        }
    }

    // ==================== 场景辅助 ====================

    /**
     * 构造一瓶指定效果的药水（NBT 与酿造产物一致）。
     *
     * @param effect 药水效果资源 ID
     * @param count  数量
     * @return 药水物品堆
     */
    private static ItemStack potion(String effect, int count) {
        ItemStack stack = new ItemStack(Items.POTION, count);
        stack.getOrCreateTag().putString("Potion", effect);
        return stack;
    }

    /**
     * 构造一本带若干附魔的附魔书。
     *
     * @param enchantments 交替的「附魔资源 ID（字符串）、等级（整数）」序列
     * @return 附魔书物品堆
     */
    private static ItemStack enchantedBook(Object... enchantments) {
        net.minecraft.nbt.ListTag stored = new net.minecraft.nbt.ListTag();
        for (int i = 0; i + 1 < enchantments.length; i += 2) {
            net.minecraft.nbt.CompoundTag entry = new net.minecraft.nbt.CompoundTag();
            entry.putString("id", String.valueOf(enchantments[i]));
            entry.putShort("lvl", ((Number) enchantments[i + 1]).shortValue());
            stored.add(entry);
        }
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        stack.getOrCreateTag().put("StoredEnchantments", stored);
        return stack;
    }

    /**
     * 构造一个内部装有指定物品的潜影盒（方块实体 NBT，与游戏内存档形态一致）。
     *
     * @param itemId 内部物品资源 ID
     * @param count  内部物品数量
     * @return 潜影盒物品堆
     */
    private static ItemStack shulkerBoxContaining(String itemId, int count) {
        net.minecraft.nbt.CompoundTag slot = new net.minecraft.nbt.CompoundTag();
        slot.putByte("Slot", (byte) 0);
        slot.putString("id", itemId);
        slot.putByte("Count", (byte) count);
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        items.add(slot);
        net.minecraft.nbt.CompoundTag blockEntity = new net.minecraft.nbt.CompoundTag();
        blockEntity.put("Items", items);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.getOrCreateTag().put("BlockEntityTag", blockEntity);
        return box;
    }

    /**
     * 在玩家个人空间创建一个挂触发器的 selftest 任务并落库（场景 finally 里 cleanupTask 清理）。
     */
    private static Task prepareTriggerTask(MinecraftServer server, ServerPlayer player,
                                           TaskTrigger trigger) throws Exception {
        UUID uuid = player.getUUID();
        TaskStorage storage = TodoListCommon.getTaskStorage();
        List<Task> tasks = storage.loadPersonalTasks(server, uuid);
        TaskManager tm = new TaskManager();
        for (Task t : tasks) {
            tm.addTask(t);
        }
        Task t = tm.addTask(TASK_MARK + trigger.getType().name().toLowerCase(Locale.ROOT), "");
        t.setTrigger(trigger);
        t.setAssigneeUuid(uuid.toString());
        TaskTriggerService.mergeTriggerStateInto(server, uuid, tm.getAllTasks());
        storage.savePersonalTasks(server, uuid, tm.getAllTasks());
        TaskTriggerService.invalidatePersonal(server, uuid);
        return t;
    }

    /** 删除 selftest 任务并落库、清桶（场景收尾）。 */
    private static void cleanupTask(MinecraftServer server, ServerPlayer player, String taskId) {
        try {
            UUID uuid = player.getUUID();
            TaskStorage storage = TodoListCommon.getTaskStorage();
            List<Task> tasks = storage.loadPersonalTasks(server, uuid);
            tasks.removeIf(t -> t.getId().equals(taskId) || taskId.equals(t.getParentTaskId()));
            storage.savePersonalTasks(server, uuid, tasks);
            TaskTriggerService.invalidatePersonal(server, uuid);
        } catch (Exception e) {
            TodoConstants.LOGGER.warn("[selftest] 清理任务失败: {}", e.getMessage());
        }
    }

    /** 从存储重读指定任务，断言触发器进度与完成态。 */
    private static void assertStoredProgress(MinecraftServer server, ServerPlayer player,
                                             String taskId, int progress, boolean completed,
                                             String stage) throws Exception {
        int engineProgress = TaskTriggerService.debugPersonalTriggerProgress(
                server, player.getUUID(), taskId);
        TodoConstants.LOGGER.info("[selftest] 诊断 {} taskId={} 引擎内存进度={} 期望={} 桶摘要={}",
                stage, taskId, engineProgress, progress,
                TaskTriggerService.debugPersonalBucketSummary(server, player.getUUID()));
        List<Task> tasks = TodoListCommon.getTaskStorage().loadPersonalTasks(server, player.getUUID());
        Task t = tasks.stream().filter(x -> x.getId().equals(taskId)).findFirst().orElse(null);
        check(t != null, stage + ": 任务应存在于存储（引擎内存进度=" + engineProgress + "）");
        check(t.getTrigger() != null && t.getTrigger().getProgress() == progress,
                stage + ": 进度应为 " + progress + "，实际 "
                        + (t.getTrigger() == null ? "无触发器" : t.getTrigger().getProgress())
                        + "（引擎内存进度=" + engineProgress + "）");
        check(t.isCompleted() == completed,
                stage + ": 完成态应为 " + completed + "，实际 " + t.isCompleted());
    }

    /** 克隆任务用于数据语义场景（隔离内存引用，保留 id 以便按 id 匹配的方法生效）。 */
    private static Task cloneTask(Task source) {
        Task copy = new Task(source.getTitle(), source.getDescription());
        copy.setId(source.getId());
        copy.setScope(source.getScope());
        copy.setAssigneeUuid(source.getAssigneeUuid());
        if (source.getTrigger() != null) {
            TaskTrigger trigger = new TaskTrigger(source.getTrigger().getType(),
                    source.getTrigger().getTarget(), source.getTrigger().getTargetCount());
            trigger.setProgress(source.getTrigger().getProgress());
            copy.setTrigger(trigger);
        }
        return copy;
    }

    private static List<ItemStack> snapshotInventory(ServerPlayer player) {
        List<ItemStack> backup = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            backup.add(player.getInventory().getItem(i).copy());
        }
        return backup;
    }

    private static void restoreInventory(ServerPlayer player, List<ItemStack> backup) {
        player.getInventory().clearContent();
        for (int i = 0; i < backup.size() && i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = backup.get(i);
            if (!stack.isEmpty()) {
                player.getInventory().setItem(i, stack.copy());
            }
        }
        player.getInventory().setChanged();
    }
}
