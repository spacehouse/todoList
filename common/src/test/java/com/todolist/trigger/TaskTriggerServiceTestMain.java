package com.todolist.trigger;

import com.todolist.bootstrap.SelfTestItemCompat;
import com.todolist.gui.testsupport.GuiTestSupport;
import com.todolist.task.ItemVariantSupport;
import com.todolist.task.Task;
import com.todolist.task.TaskTrigger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * TaskTriggerServiceTestMain 覆盖五种事件驱动型任务的引擎判定语义
 * （击杀 / 破坏方块 / 合成 / 收集 / 获得进度），走纯逻辑入口
 * {@code advanceMatchingTasksByUuid} / {@code recalculateItemCollectByUuid}，
 * 不依赖真实 ServerPlayer 与世界。
 */
public final class TaskTriggerServiceTestMain {
    /** 测试用玩家 A 的 UUID 文本。 */
    private static final String PLAYER_A = "50000000-0000-0000-0000-00000000000a";
    /** 测试用玩家 B 的 UUID 文本。 */
    private static final String PLAYER_B = "50000000-0000-0000-0000-00000000000b";

    /**
     * 工具类不需要实例化。
     */
    private TaskTriggerServiceTestMain() {
    }

    /**
     * 执行五种事件类型的引擎判定测试。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.bootstrapEnvironment();
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldCompleteKillEntityByAccumulatedKills", TaskTriggerServiceTestMain::shouldCompleteKillEntityByAccumulatedKills);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldAdvanceBreakBlockForTasksSharingTarget", TaskTriggerServiceTestMain::shouldAdvanceBreakBlockForTasksSharingTarget);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldAdvanceCraftItemByCraftedBatchAmount", TaskTriggerServiceTestMain::shouldAdvanceCraftItemByCraftedBatchAmount);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldTrackCollectProgressByAbsoluteHeldCount", TaskTriggerServiceTestMain::shouldTrackCollectProgressByAbsoluteHeldCount);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldCompleteAdvancementOnFirstAward", TaskTriggerServiceTestMain::shouldCompleteAdvancementOnFirstAward);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldIgnoreNonAssigneeEventsForTeamTask", TaskTriggerServiceTestMain::shouldIgnoreNonAssigneeEventsForTeamTask);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldSkipCompletedTasksInIndex", TaskTriggerServiceTestMain::shouldSkipCompletedTasksInIndex);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldTrackDirtyTasksForIncrementalFlush", TaskTriggerServiceTestMain::shouldTrackDirtyTasksForIncrementalFlush);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldPeekDirtyTasksWithoutConsumingForLightPush", TaskTriggerServiceTestMain::shouldPeekDirtyTasksWithoutConsumingForLightPush);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldIgnoreUnassignedTeamTaskForAllPlayers", TaskTriggerServiceTestMain::shouldIgnoreUnassignedTeamTaskForAllPlayers);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldResetTriggerProgressWhenTeamAssigneeChanges", TaskTriggerServiceTestMain::shouldResetTriggerProgressWhenTeamAssigneeChanges);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldAdvanceParentTaskWithSubtasks", TaskTriggerServiceTestMain::shouldAdvanceParentTaskWithSubtasks);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldCompleteDescendantsWhenParentCompletes", TaskTriggerServiceTestMain::shouldCompleteDescendantsWhenParentCompletes);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldCountHeldItemsInsideContainerItem", TaskTriggerServiceTestMain::shouldCountHeldItemsInsideContainerItem);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldAggregateTagCollectAcrossMembers", TaskTriggerServiceTestMain::shouldAggregateTagCollectAcrossMembers);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldSeparateVariantPlainAndTagTargets", TaskTriggerServiceTestMain::shouldSeparateVariantPlainAndTagTargets);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldCountTagMembersAndVariantsInsideContainer", TaskTriggerServiceTestMain::shouldCountTagMembersAndVariantsInsideContainer);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldAdvanceCraftEventForTagAndVariantTargets", TaskTriggerServiceTestMain::shouldAdvanceCraftEventForTagAndVariantTargets);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldKeepUnmatchableTriggerOnTaskButOutOfIndex", TaskTriggerServiceTestMain::shouldKeepUnmatchableTriggerOnTaskButOutOfIndex);
        GuiTestSupport.runTestCase("TaskTriggerServiceTestMain.shouldRecalculateTagCollectThroughPureEntry", TaskTriggerServiceTestMain::shouldRecalculateTagCollectThroughPureEntry);
    }


    /** 测试用标签归属判定器：木板标签包含各种 *_planks。 */
    private static final java.util.function.BiPredicate<String, String> PLANKS_TAG =
            (tag, item) -> "minecraft:planks".equals(tag) && item.endsWith("_planks");

    /**
     * 标签收集：任意成员物品的数量累加到同一个目标上，非成员不计入。
     */
    private static void shouldAggregateTagCollectAcrossMembers() {
        Task tagTask = newTask(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8);
        TaskTriggerService.HeldItemTally tally =
                new TaskTriggerService.HeldItemTally(List.of(tagTask.getTrigger()), PLANKS_TAG);

        tally.add("minecraft:oak_planks", null, 5);
        tally.add("minecraft:spruce_planks", null, 3);
        tally.add("minecraft:stone", null, 64);

        TaskTriggerService.CachedBucket bucket = newPersonalBucket(PLANKS_TAG, tagTask);
        java.util.Map<String, Integer> held = tally.snapshot();
        GuiTestSupport.assertEquals(1, held.size(), "只有标签目标应被计入持有量");
        GuiTestSupport.assertEquals(8, held.get("#minecraft:planks"), "橡木与云杉木板应累加到同一个标签目标");

        List<Task> completed = TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, held, bucket);
        GuiTestSupport.assertEquals(1, completed.size(), "标签成员合计达到目标数量应完成任务");
        GuiTestSupport.assertTrue(tagTask.isCompleted(), "标签收集任务应完成");
        GuiTestSupport.assertTrue(bucket.findTagged(TaskTrigger.Type.ITEM_COLLECT).isEmpty(),
                "完成的标签任务应移出标签索引");
    }

    /**
     * 同一物品 ID 下的变体目标、裸物品目标与标签目标各自独立计数：
     * 变体只收变体子集满足的物品堆，裸物品目标收任意变体，标签目标只收成员。
     */
    private static void shouldSeparateVariantPlainAndTagTargets() {
        String healingTarget = SelfTestItemCompat.healingPotionTarget();
        CompoundTag healing = ItemVariantSupport.snapshot(SelfTestItemCompat.potion("minecraft:healing", 1));
        CompoundTag swiftness = ItemVariantSupport.snapshot(SelfTestItemCompat.potion("minecraft:swiftness", 1));

        Task variantTask = newTask(TaskTrigger.Type.ITEM_COLLECT, healingTarget, 3);
        Task plainTask = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion", 10);
        Task tagTask = newTask(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8);
        TaskTriggerService.HeldItemTally tally = new TaskTriggerService.HeldItemTally(
                List.of(variantTask.getTrigger(), plainTask.getTrigger(), tagTask.getTrigger()), PLANKS_TAG);

        tally.add("minecraft:potion", healing, 3);
        tally.add("minecraft:potion", swiftness, 5);
        tally.add("minecraft:potion", null, 1);
        tally.add("minecraft:oak_planks", null, 4);

        java.util.Map<String, Integer> held = tally.snapshot();
        GuiTestSupport.assertEquals(3, held.get(healingTarget),
                "变体目标只应计入变体子集满足的治疗药水");
        GuiTestSupport.assertEquals(9, held.get("minecraft:potion"),
                "裸物品目标应计入该物品的任意变体（治疗 3 + 迅捷 5 + 无变体 1）");
        GuiTestSupport.assertEquals(4, held.get("#minecraft:planks"), "标签目标只应计入标签成员");

        TaskTriggerService.CachedBucket bucket = newPersonalBucket(PLANKS_TAG, variantTask, plainTask, tagTask);
        List<Task> completed = TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, held, bucket);
        GuiTestSupport.assertEquals(1, completed.size(), "只有变体任务达到目标数量");
        GuiTestSupport.assertTrue(variantTask.isCompleted(), "变体任务应完成");
        GuiTestSupport.assertEquals(9, plainTask.getTrigger().getProgress(), "裸物品任务进度应为 9/10");
        GuiTestSupport.assertEquals(4, tagTask.getTrigger().getProgress(), "标签任务进度应为 4/8");
    }

    /**
     * 潜影盒内的标签成员与带变体的物品同样计入持有量（容器内容由组件扫描展开）。
     */
    private static void shouldCountTagMembersAndVariantsInsideContainer() {
        String healingTarget = SelfTestItemCompat.healingPotionTarget();
        Task variantTask = newTask(TaskTrigger.Type.ITEM_COLLECT, healingTarget, 3);
        Task tagTask = newTask(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8);
        TaskTriggerService.HeldItemTally tally = new TaskTriggerService.HeldItemTally(
                List.of(variantTask.getTrigger(), tagTask.getTrigger()), PLANKS_TAG);

        ItemStack container = SelfTestItemCompat.shulkerBoxWithItems(
                new ItemStack(Items.OAK_PLANKS, 5),
                SelfTestItemCompat.potion("minecraft:healing", 3),
                SelfTestItemCompat.potion("minecraft:swiftness", 7));
        TaskTriggerService.addContainerContents(container, tally);

        java.util.Map<String, Integer> held = tally.snapshot();
        GuiTestSupport.assertEquals(3, held.get(healingTarget),
                "潜影盒内变体子集满足的药水应计入变体目标");
        GuiTestSupport.assertEquals(5, held.get("#minecraft:planks"), "潜影盒内的标签成员应计入标签目标");
    }

    /**
     * 合成事件：标签目标被任意成员产物推进，变体目标只被变体子集满足的产物推进，
     * 事件不带变体时变体目标不匹配，精确目标不受标签产物影响。
     */
    private static void shouldAdvanceCraftEventForTagAndVariantTargets() {
        Task tagTask = newTask(TaskTrigger.Type.CRAFT_ITEM, "#minecraft:planks", 4);
        Task exactTask = newTask(TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 4);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(PLANKS_TAG, tagTask, exactTask);

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:spruce_planks", null, 4);
        GuiTestSupport.assertEquals(1, completed.size(), "合成 4 块云杉木板应完成标签任务");
        GuiTestSupport.assertTrue(tagTask.isCompleted(), "标签合成任务应被非代表的成员产物完成");
        GuiTestSupport.assertEquals(0, exactTask.getTrigger().getProgress(), "精确目标不应被其他木板推进");

        completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", null, 4);
        GuiTestSupport.assertEquals(1, completed.size(), "合成 4 块橡木木板应完成精确任务");

        String healingTarget = SelfTestItemCompat.healingPotionTarget();
        CompoundTag healing = ItemVariantSupport.snapshot(SelfTestItemCompat.potion("minecraft:healing", 1));
        CompoundTag swiftness = ItemVariantSupport.snapshot(SelfTestItemCompat.potion("minecraft:swiftness", 1));
        Task variantTask = newTask(TaskTrigger.Type.CRAFT_ITEM, healingTarget, 1);
        TaskTriggerService.CachedBucket variantBucket = newPersonalBucket(PLANKS_TAG, variantTask);

        TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, variantBucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:potion", swiftness, 1);
        TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, variantBucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:potion", null, 1);
        GuiTestSupport.assertEquals(0, variantTask.getTrigger().getProgress(),
                "其他变体与不带变体的产物都不应推进变体目标");

        completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, variantBucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:potion", healing, 1);
        GuiTestSupport.assertEquals(1, completed.size(), "变体子集满足的产物应完成变体任务");
    }

    /**
     * 写法非法或形式不受类型支持的触发器：任务上仍然保留（不被剔除、不丢数据），
     * 但不进入索引，任何事件都不会推进它。
     */
    private static void shouldKeepUnmatchableTriggerOnTaskButOutOfIndex() {
        Task unsupported = newTask(TaskTrigger.Type.KILL_ENTITY, "#minecraft:zombies", 1);
        Task malformed = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion{Potion:", 1);
        Task normal = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 1);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(PLANKS_TAG, unsupported, malformed, normal);

        GuiTestSupport.assertFalse(unsupported.getTrigger().canMatch(), "击杀类不支持标签目标，应不可匹配");
        GuiTestSupport.assertFalse(malformed.getTrigger().canMatch(), "写法非法的目标应不可匹配");
        GuiTestSupport.assertTrue(normal.getTrigger().canMatch(), "普通目标应可匹配");
        GuiTestSupport.assertTrue(unsupported.getTrigger().isValid(), "不可匹配的目标仍是有效触发器（不丢数据）");
        GuiTestSupport.assertTrue(Task.fromNbt(unsupported.toNbt()).hasTrigger(), "不可匹配的触发器不应在任务反序列化时被剔除");

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 1);
        GuiTestSupport.assertEquals(1, completed.size(), "事件只应完成普通任务");
        GuiTestSupport.assertFalse(unsupported.isCompleted(), "不可匹配的任务不应被推进");
        GuiTestSupport.assertEquals(0, malformed.getTrigger().getProgress(), "写法非法的收集任务不应获得进度");
        GuiTestSupport.assertTrue(bucket.findTagged(TaskTrigger.Type.KILL_ENTITY).isEmpty(),
                "类型不支持的标签目标不应进入标签索引");
        GuiTestSupport.assertTrue(bucket.findTagged(TaskTrigger.Type.ITEM_COLLECT).isEmpty(),
                "写法非法的目标不应进入标签索引");
    }

    /**
     * 纯判定入口的候选收集应包含标签目标任务：传入标签目标的持有量即可完成该任务。
     */
    private static void shouldRecalculateTagCollectThroughPureEntry() {
        Task tagTask = newTask(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(PLANKS_TAG, tagTask);

        List<Task> completed = TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, held("#minecraft:planks", 6), bucket);
        GuiTestSupport.assertTrue(completed.isEmpty(), "标签目标持有 6/8 不应达标");
        GuiTestSupport.assertEquals(6, tagTask.getTrigger().getProgress(), "标签目标进度应等于标签成员合计持有量");

        completed = TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, held("#minecraft:planks", 9), bucket);
        GuiTestSupport.assertEquals(1, completed.size(), "标签成员合计超过目标数量应完成");
        GuiTestSupport.assertEquals(8, tagTask.getTrigger().getProgress(), "进度上限应收敛为目标数量");
    }

    /**
     * 父任务达标时级联完成其全部未完成后代（含带触发器的后代），并移出倒排索引。
     *
     * <p>固化「父任务达标不留幽灵任务」的规则：只完成自身会留下「父已完成、后代未完成」
     * 的子任务，未完成列表只列顶层任务、已完成区只列已完成子任务，两侧都看不见。
     * 级联只切换完成态、不改写触发器进度。
     */
    private static void shouldCompleteDescendantsWhenParentCompletes() {
        Task parent = newTask(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_block", 3);
        Task middle = newTask(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot", 27);
        middle.setParentTaskId(parent.getId());
        Task leaf = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:raw_iron", 27);
        leaf.setParentTaskId(middle.getId());
        Task doneChild = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        doneChild.setParentTaskId(parent.getId());
        doneChild.setCompleted(true);
        Task unrelated = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:dirt", 1);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(parent, middle, leaf, doneChild, unrelated);

        bucket.completeDescendants(parent);

        GuiTestSupport.assertTrue(middle.isCompleted(), "未完成的带触发器子任务应被级联完成");
        GuiTestSupport.assertTrue(leaf.isCompleted(), "多层级后代应被级联完成");
        GuiTestSupport.assertFalse(unrelated.isCompleted(), "不在该分支下的任务不应被级联完成");
        GuiTestSupport.assertEquals(2, bucket.peekDirtyTasks().size(),
                "级联完成的任务应进入脏集合等待增量落库");
        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot").isEmpty(),
                "级联完成的子任务应移出倒排索引");
        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.ITEM_COLLECT, "minecraft:raw_iron").isEmpty(),
                "级联完成的孙任务同样应移出倒排索引");
        GuiTestSupport.assertEquals(0, middle.getTrigger().getProgress(), "级联不应改写触发器进度");
        GuiTestSupport.assertEquals(0, leaf.getTrigger().getProgress(), "级联不应改写触发器进度");
    }

    /**
     * 击杀实体：累加语义，未达标持续推进，达标任务完成并移出索引。
     */
    private static void shouldCompleteKillEntityByAccumulatedKills() {
        Task task = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 3);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(task);

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 1);
        GuiTestSupport.assertTrue(completed.isEmpty(), "击杀 1/3 不应达标");
        GuiTestSupport.assertEquals(1, task.getTrigger().getProgress(), "击杀一次进度应为 1");
        GuiTestSupport.assertFalse(task.isCompleted(), "进度未达标任务不应完成");

        completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 2);
        GuiTestSupport.assertEquals(1, completed.size(), "累计击杀 3 次应触发一个任务完成");
        GuiTestSupport.assertTrue(task.isCompleted(), "击杀达标后任务应完成");
        GuiTestSupport.assertTrue(bucket.isDirty(), "进度变化应置脏桶");
        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie").isEmpty(),
                "达标任务应移出倒排索引");
    }

    /**
     * 破坏方块：同一目标被多个任务共享，其中一个达标移出索引时其余任务仍正常推进
     * （固化 Phase P 的 ConcurrentModificationException 防回归场景）。
     */
    private static void shouldAdvanceBreakBlockForTasksSharingTarget() {
        Task quick = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        Task slow = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 2);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(quick, slow);

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        GuiTestSupport.assertEquals(1, completed.size(), "一次破坏只应完成数量为 1 的任务");
        GuiTestSupport.assertTrue(quick.isCompleted(), "数量 1 任务应完成");
        GuiTestSupport.assertFalse(slow.isCompleted(), "数量 2 任务不应完成");
        GuiTestSupport.assertEquals(1, slow.getTrigger().getProgress(), "共享目标的另一任务仍应推进到 1");
        GuiTestSupport.assertEquals(1, bucket.find(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone").size(),
                "索引中应只剩未完成任务");
    }

    /**
     * 合成物品：按本次合成产物数量累加（一次合成多个直接计入）。
     */
    private static void shouldAdvanceCraftItemByCraftedBatchAmount() {
        Task task = newTask(TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 4);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(task);

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 2);
        GuiTestSupport.assertTrue(completed.isEmpty(), "合成 2/4 不应达标");
        GuiTestSupport.assertEquals(2, task.getTrigger().getProgress(), "批量合成应按数量累加");

        completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 4);
        GuiTestSupport.assertEquals(1, completed.size(), "再合成 4 个应达标");
        GuiTestSupport.assertEquals(4, task.getTrigger().getProgress(), "进度上限应收敛为目标数量");
    }

    /**
     * 收集物品：绝对持有量语义 —— 进度等于当前持有数、达标即完成、完成后持有量下降不回退。
     */
    private static void shouldTrackCollectProgressByAbsoluteHeldCount() {
        Task task = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:dirt", 32);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(task);

        List<Task> completed = TaskTriggerService.recalculateItemCollectByUuid(
                PLAYER_A, held("minecraft:dirt", 20), bucket);
        GuiTestSupport.assertTrue(completed.isEmpty(), "持有 20/32 不应达标");
        GuiTestSupport.assertEquals(20, task.getTrigger().getProgress(), "进度应等于当前持有量");

        completed = TaskTriggerService.recalculateItemCollectByUuid(
                PLAYER_A, held("minecraft:dirt", 40), bucket);
        GuiTestSupport.assertEquals(1, completed.size(), "持有超过目标数应达标");
        GuiTestSupport.assertTrue(task.isCompleted(), "持有量达标后任务应完成");
        GuiTestSupport.assertEquals(32, task.getTrigger().getProgress(), "进度上限应收敛为目标数量");

        TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, held("minecraft:dirt", 5), bucket);
        GuiTestSupport.assertTrue(task.isCompleted(), "完成后持有量下降不应回退完成态");
        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.ITEM_COLLECT, "minecraft:dirt").isEmpty(),
                "完成任务不应再参与收集重算");
    }

    /**
     * 获得进度：单次达标（数量恒为 1），再次上报不再匹配。
     */
    private static void shouldCompleteAdvancementOnFirstAward() {
        Task task = newTask(TaskTrigger.Type.ADVANCEMENT, "minecraft:story/mine_stone", 1);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(task);

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.ADVANCEMENT, "minecraft:story/mine_stone", 1);
        GuiTestSupport.assertEquals(1, completed.size(), "达成进度应立即完成任务");
        GuiTestSupport.assertTrue(task.isCompleted(), "进度任务应完成");

        completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.ADVANCEMENT, "minecraft:story/mine_stone", 1);
        GuiTestSupport.assertTrue(completed.isEmpty(), "重复上报同一条进度不应再次匹配");
    }

    /**
     * 团队任务：非负责人事件不计入，负责人事件正常推进。
     */
    private static void shouldIgnoreNonAssigneeEventsForTeamTask() {
        Task teamTask = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:skeleton", 2);
        teamTask.setScope(Task.Scope.TEAM);
        teamTask.setAssigneeUuid(PLAYER_A);
        TaskTriggerService.CachedBucket bucket = new TaskTriggerService.CachedBucket("T", null, List.of(teamTask));

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_B, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:skeleton", 1);
        GuiTestSupport.assertTrue(completed.isEmpty(), "非负责人击杀不应推进");
        GuiTestSupport.assertEquals(0, teamTask.getTrigger().getProgress(), "非负责人事件进度应保持 0");

        TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:skeleton", 1);
        GuiTestSupport.assertEquals(1, teamTask.getTrigger().getProgress(), "负责人击杀应推进");
    }

    /**
     * 已完成任务不进入倒排索引，事件到达时不参与匹配。
     */
    private static void shouldSkipCompletedTasksInIndex() {
        Task completedTask = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:creeper", 1);
        completedTask.setCompleted(true);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(completedTask);

        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.KILL_ENTITY, "minecraft:creeper").isEmpty(),
                "已完成任务不应进入倒排索引");
        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:creeper", 1);
        GuiTestSupport.assertTrue(completed.isEmpty(), "已完成任务不应被事件再次匹配");
    }

    /**
     * 引擎推进过进度的任务会进入脏集合，供增量落库只更新这些行；
     * 未引起变化的事件不产生脏任务；取出后集合清空，失败可恢复。
     * （固化「引擎增量落库不覆盖其他保存路径新任务」的数据基础）
     */
    private static void shouldTrackDirtyTasksForIncrementalFlush() {
        Task advanced = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 2);
        Task untouched = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:dirt", 10);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(advanced, untouched);

        TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        GuiTestSupport.assertTrue(bucket.isDirty(), "推进后桶应置脏");

        List<Task> dirtyTasks = bucket.takeDirtyTasks();
        GuiTestSupport.assertEquals(1, dirtyTasks.size(), "只有被推进的任务应进入脏集合");
        GuiTestSupport.assertEquals(advanced.getId(), dirtyTasks.get(0).getId(), "脏任务应是破坏方块任务");
        GuiTestSupport.assertTrue(bucket.takeDirtyTasks().isEmpty(), "取出后脏集合应清空");

        bucket.restoreDirtyTasks(dirtyTasks);
        List<Task> restored = bucket.takeDirtyTasks();
        GuiTestSupport.assertEquals(1, restored.size(), "恢复后脏任务应可再次取出");

        // 未引起进度变化的事件（持有量与进度相同）不产生脏任务
        TaskTriggerService.recalculateItemCollectByUuid(PLAYER_A, Map.of("minecraft:dirt", 0), bucket);
        List<Task> noChange = bucket.takeDirtyTasks();
        GuiTestSupport.assertTrue(noChange.isEmpty(), "进度无变化的事件不应产生脏任务");
    }

    /**
     * 轻量推送读取脏任务时不得消费脏集合（Phase T 数据基础）：
     * 推送是旁路，若消费了脏集合，随后的增量落库将拿不到任务、导致进度丢失。
     */
    private static void shouldPeekDirtyTasksWithoutConsumingForLightPush() {
        Task advanced = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 2);
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(advanced);

        TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);

        List<Task> firstPeek = bucket.peekDirtyTasks();
        List<Task> secondPeek = bucket.peekDirtyTasks();
        GuiTestSupport.assertEquals(1, firstPeek.size(), "被推进的任务应可被推送读到");
        GuiTestSupport.assertEquals(1, secondPeek.size(), "重复读取脏任务不应清空脏集合");
        GuiTestSupport.assertEquals(advanced.getId(), secondPeek.get(0).getId(), "推送读到的应是推进过的任务");

        List<Task> taken = bucket.takeDirtyTasks();
        GuiTestSupport.assertEquals(1, taken.size(), "推送后增量落库仍应拿到该任务");
        GuiTestSupport.assertTrue(bucket.peekDirtyTasks().isEmpty(), "落库取出后推送不应再读到脏任务");
    }

    /**
     * 未指派（待领取）的团队任务不参与任何事件触发。
     *
     * 团队任务遵循「创建 → 领取/指派 → 完成」流程：未指派时任何人做对应动作都不应
     * 推进共享进度，否则待领取状态失去意义；累加型与收集型都适用。
     */
    private static void shouldIgnoreUnassignedTeamTaskForAllPlayers() {
        Task unassigned = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:pig", 1);
        unassigned.setScope(Task.Scope.TEAM);
        TaskTriggerService.CachedBucket bucket = new TaskTriggerService.CachedBucket("T", null, List.of(unassigned));

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.KILL_ENTITY, "minecraft:pig", 1);
        GuiTestSupport.assertTrue(completed.isEmpty(), "未指派团队任务不应被事件完成");
        GuiTestSupport.assertEquals(0, unassigned.getTrigger().getProgress(), "未指派团队任务进度应保持 0");
        GuiTestSupport.assertFalse(unassigned.isCompleted(), "未指派团队任务不应完成");
        GuiTestSupport.assertFalse(bucket.isDirty(), "未指派团队任务被跳过时不应置脏");

        Task unassignedCollect = newTask(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 8);
        unassignedCollect.setScope(Task.Scope.TEAM);
        TaskTriggerService.CachedBucket collectBucket =
                new TaskTriggerService.CachedBucket("T", null, List.of(unassignedCollect));

        List<Task> collectCompleted = TaskTriggerService.recalculateItemCollectByUuid(
                PLAYER_A, held("minecraft:iron_ingot", 8), collectBucket);
        GuiTestSupport.assertTrue(collectCompleted.isEmpty(), "未指派团队收集任务不应被库存重算完成");
        GuiTestSupport.assertEquals(0, unassignedCollect.getTrigger().getProgress(),
                "未指派团队收集任务进度应保持 0");
        GuiTestSupport.assertFalse(collectBucket.isDirty(), "未指派团队收集任务被跳过时不应置脏");
    }

    /**
     * 团队任务领取人变化时清零触发器进度：取消领取清零、改派重新开始；
     * 领取人未变、以及新加入的任务不受影响。
     */
    private static void shouldResetTriggerProgressWhenTeamAssigneeChanges() {
        Task previousAbandon = teamTaskWithTrigger("team-abandon", PLAYER_A, 2, 1);
        Task incomingAbandon = teamTaskWithTrigger("team-abandon", null, 2, 1);
        Task previousReassign = teamTaskWithTrigger("team-reassign", PLAYER_A, 2, 1);
        Task incomingReassign = teamTaskWithTrigger("team-reassign", PLAYER_B, 2, 1);
        Task previousKeep = teamTaskWithTrigger("team-keep", PLAYER_A, 2, 1);
        Task incomingKeep = teamTaskWithTrigger("team-keep", PLAYER_A, 2, 1);
        Task incomingNew = teamTaskWithTrigger("team-new", PLAYER_B, 2, 1);

        TaskTriggerService.resetTriggerProgressOnAssigneeChange(
                List.of(previousAbandon, previousReassign, previousKeep),
                List.of(incomingAbandon, incomingReassign, incomingKeep, incomingNew));

        GuiTestSupport.assertEquals(0, incomingAbandon.getTrigger().getProgress(), "取消领取后进度应清零");
        GuiTestSupport.assertFalse(incomingAbandon.isCompleted(), "取消领取后不应保持完成态");
        GuiTestSupport.assertEquals(0, incomingReassign.getTrigger().getProgress(), "改派给他人后进度应清零");
        GuiTestSupport.assertFalse(incomingReassign.isCompleted(), "改派后不应保持完成态");
        GuiTestSupport.assertEquals(1, incomingKeep.getTrigger().getProgress(), "领取人未变时进度应保留");
        GuiTestSupport.assertEquals(1, incomingNew.getTrigger().getProgress(), "新加入的任务不应被重置");

        // GUI 就地变更领取人（局域网主机直写本地存储路径）走单任务入口
        Task guiTask = teamTaskWithTrigger("team-gui", PLAYER_A, 2, 1);
        String guiPreviousAssignee = guiTask.getAssigneeUuid();
        guiTask.setAssigneeUuid(null);
        TaskTriggerService.resetTriggerProgressIfAssigneeChanged(guiPreviousAssignee, guiTask);
        GuiTestSupport.assertEquals(0, guiTask.getTrigger().getProgress(), "取消领取时 GUI 就地重置应生效");
        GuiTestSupport.assertFalse(guiTask.isCompleted(), "GUI 就地重置应清除完成态");

        // 个人任务不受领取人变更规则影响
        Task personalTask = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:pig", 2);
        personalTask.getTrigger().setProgress(1);
        TaskTriggerService.resetTriggerProgressIfAssigneeChanged(PLAYER_A, personalTask);
        GuiTestSupport.assertEquals(1, personalTask.getTrigger().getProgress(), "个人任务不应被重置");
    }

    /**
     * 构造带触发器的团队任务，并指定任务 ID、领取人与当前进度。
     *
     * @param id           任务 ID（用于前后两份列表按 ID 配对）
     * @param assigneeUuid 领取人 UUID，null 表示未领取
     * @param count        目标数量
     * @param progress     当前进度
     * @return 团队任务
     */
    private static Task teamTaskWithTrigger(String id, String assigneeUuid, int count, int progress) {
        Task task = newTask(TaskTrigger.Type.KILL_ENTITY, "minecraft:pig", count);
        task.setId(id);
        task.setScope(Task.Scope.TEAM);
        task.setAssigneeUuid(assigneeUuid);
        task.getTrigger().setProgress(progress);
        return task;
    }

    /**
     * 父任务（已有直属子任务）同样参与事件判定：父任务挂触发器时完成态由触发器决定
     * （触发器优先），倒排索引一并收录父任务与叶子任务。
     */
    private static void shouldAdvanceParentTaskWithSubtasks() {
        Task parent = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        Task child = newTask(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        child.setParentTaskId(parent.getId());
        TaskTriggerService.CachedBucket bucket = newPersonalBucket(parent, child);

        GuiTestSupport.assertTrue(bucket.find(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone").size() == 2,
                "父任务与叶子任务都应进入倒排索引");

        List<Task> completed = TaskTriggerService.advanceMatchingTasksByUuid(
                PLAYER_A, bucket, TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1);
        GuiTestSupport.assertEquals(2, completed.size(), "一次事件应同时完成父任务与叶子任务");
        GuiTestSupport.assertTrue(parent.isCompleted(), "父任务应被事件完成");
        GuiTestSupport.assertTrue(child.isCompleted(), "叶子任务应正常完成");
    }

    /**
     * 创建带触发器的个人任务。
     *
     * @param type   触发类型
     * @param target 目标资源 ID
     * @param count  目标数量
     * @return 新任务
     */
    private static Task newTask(TaskTrigger.Type type, String target, int count) {
        Task task = new Task("测试任务", "");
        task.setTrigger(new TaskTrigger(type, target, count));
        return task;
    }

    /**
     * 创建个人桶（玩家 A）。
     *
     * @param tasks 桶内任务
     * @return 桶缓存
     */
    private static TaskTriggerService.CachedBucket newPersonalBucket(Task... tasks) {
        return new TaskTriggerService.CachedBucket("P:TEST", UUID.fromString(PLAYER_A), List.of(tasks));
    }

    /**
     * 创建个人桶（玩家 A），并注入固定的标签归属关系（离线环境没有绑定标签数据）。
     *
     * @param tagMembership 标签归属判定器
     * @param tasks         桶内任务
     * @return 桶缓存
     */
    private static TaskTriggerService.CachedBucket newPersonalBucket(
            java.util.function.BiPredicate<String, String> tagMembership, Task... tasks) {
        return new TaskTriggerService.CachedBucket("P:TEST", UUID.fromString(PLAYER_A), List.of(tasks), tagMembership);
    }

    /**
     * 构造持有量快照。
     *
     * @param itemId 物品资源 ID
     * @param count  持有数量
     * @return 单条目的持有量映射
     */
    private static Map<String, Integer> held(String itemId, int count) {
        Map<String, Integer> counts = new HashMap<>();
        counts.put(itemId, count);
        return counts;
    }

    /**
     * 收集类触发器统计持有量时，应展开容器物品（潜影盒）内部内容，且只展开一层。
     */
    private static void shouldCountHeldItemsInsideContainerItem() {
        Set<String> targets = new HashSet<>(List.of(
                "minecraft:iron_ingot",
                "minecraft:diamond",
                "minecraft:shulker_box"
        ));
        Map<String, Integer> counts = new HashMap<>();

        // 潜影盒内容 = DataComponents.CONTAINER 的物品列表；嵌套潜影盒内部装有钻石，用于验证不会递归展开
        ItemStack nestedBox = containerStack("minecraft:shulker_box", 1,
                List.of(itemStack("minecraft:diamond", 9)));
        ItemStack ironIngot = itemStack("minecraft:iron_ingot", 64);
        ItemStack goldIngot = itemStack("minecraft:gold_ingot", 5);

        TaskTriggerService.mergeContainerContents(
                ItemContainerContents.fromItems(List.of(ironIngot, goldIngot, nestedBox)), targets, counts);

        GuiTestSupport.assertEquals(64, counts.get("minecraft:iron_ingot"), "潜影盒内的铁锭应计入持有量");
        GuiTestSupport.assertEquals(1, counts.get("minecraft:shulker_box"), "潜影盒内嵌套的潜影盒应按物品本身计入一次");
        GuiTestSupport.assertNull(counts.get("minecraft:gold_ingot"), "未配置为目标的物品不应计入");
        GuiTestSupport.assertNull(counts.get("minecraft:diamond"), "嵌套容器内部内容不应被递归展开");
    }

    /**
     * 构造一个指定物品与数量的物品堆（1.21+ DataComponents 格式）。
     *
     * @param id    物品资源 ID
     * @param count 数量
     * @return 物品堆
     */
    private static ItemStack itemStack(String id, int count) {
        Item item = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath(id.split(":")[0], id.split(":", 2)[1])).orElse(null);
        ItemStack stack = new ItemStack(item, count);
        return stack;
    }

    /**
     * 构造一个携带容器内容组件的物品堆。
     *
     * @param id    容器物品资源 ID
     * @param count 数量
     * @param items 容器内物品堆列表
     * @return 携带容器内容的物品堆
     */
    private static ItemStack containerStack(String id, int count, List<ItemStack> items) {
        ItemStack stack = itemStack(id, count);
        stack.applyComponents(net.minecraft.core.component.DataComponentPatch.builder()
                .set(net.minecraft.core.component.DataComponents.CONTAINER,
                        ItemContainerContents.fromItems(items))
                .build());
        return stack;
    }
}
