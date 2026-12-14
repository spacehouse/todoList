package com.todolist.task;

import com.todolist.gui.testsupport.GuiTestSupport;
import com.todolist.trigger.TriggerTestSyntax;
import com.todolist.trigger.TriggerTestSyntax;
import net.minecraft.nbt.CompoundTag;

/**
 * TaskTriggerTestMain 覆盖触发器实体的进度收敛、类型解析与 NBT 往返序列化。
 */
public final class TaskTriggerTestMain {
    /**
     * 工具类不需要实例化。
     */
    private TaskTriggerTestMain() {
    }

    /**
     * 执行触发器实体测试。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldClampProgressAndCount", TaskTriggerTestMain::shouldClampProgressAndCount);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldRoundTripTriggerThroughNbt", TaskTriggerTestMain::shouldRoundTripTriggerThroughNbt);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldRoundTripTriggerInsideTaskNbt", TaskTriggerTestMain::shouldRoundTripTriggerInsideTaskNbt);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldParseTypeWithFallback", TaskTriggerTestMain::shouldParseTypeWithFallback);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldTreatInvalidTriggerAsAbsent", TaskTriggerTestMain::shouldTreatInvalidTriggerAsAbsent);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldRoundTripTagAndVariantTargets", TaskTriggerTestMain::shouldRoundTripTagAndVariantTargets);
        GuiTestSupport.runTestCase("TaskTriggerTestMain.shouldExposeMatchabilityWithoutDroppingData", TaskTriggerTestMain::shouldExposeMatchabilityWithoutDroppingData);
    }

    /**
     * 验证标签目标与带 NBT 的变体目标经任务 NBT 往返后保持一致，且写法不同但内容相同的目标被视为相等。
     */
    private static void shouldRoundTripTagAndVariantTargets() {
        Task task = new Task("收集 任意木板", "收集 [item:#minecraft:planks] ×8");
        task.setTrigger(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8));
        TaskTrigger restored = Task.fromNbt(task.toNbt()).getTrigger();
        GuiTestSupport.assertEquals("#minecraft:planks", restored.getTarget(), "标签目标往返后应保持 # 前缀");
        GuiTestSupport.assertTrue(restored.getTargetSpec().isTag(), "往返后仍应识别为标签目标");

        TaskTrigger variant = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT,
                TriggerTestSyntax.variantTwoField(), 3);
        variant.setProgress(1);
        TaskTrigger variantRestored = TaskTrigger.fromNbt(variant.toNbt());
        GuiTestSupport.assertEquals(variant, variantRestored, "变体目标 NBT 往返应保留全部字段");
        GuiTestSupport.assertEquals(1, variantRestored.getProgress(), "变体目标往返后进度应保留");
        GuiTestSupport.assertTrue(variantRestored.getTargetSpec().hasNbt(), "往返后仍应带 NBT 要求");

        TaskTrigger reordered = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT,
                TriggerTestSyntax.variantTwoFieldReordered(), 3);
        reordered.setProgress(1);
        GuiTestSupport.assertEquals(variant, reordered, "NBT 键顺序不同的相同内容应规范化为同一个目标");
        GuiTestSupport.assertEquals(variant.hashCode(), reordered.hashCode(), "相同内容的目标哈希应一致");
    }

    /**
     * 验证可匹配性：裸目标可匹配；类型不支持的目标形式与写法非法的目标不可匹配，
     * 但仍是有效触发器（任务反序列化时不会被剔除，避免静默丢数据）。
     */
    private static void shouldExposeMatchabilityWithoutDroppingData() {
        TaskTrigger plain = new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 1);
        GuiTestSupport.assertTrue(plain.canMatch(), "裸资源 ID 目标应可匹配");

        TaskTrigger tagForUnsupportedType = new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "#minecraft:zombies", 1);
        GuiTestSupport.assertTrue(tagForUnsupportedType.isValid(), "类型不支持的标签目标仍是有效触发器");
        GuiTestSupport.assertFalse(tagForUnsupportedType.canMatch(), "击杀类不支持标签目标，不应可匹配");

        TaskTrigger malformed = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion{Potion:", 1);
        GuiTestSupport.assertTrue(malformed.isValid(), "写法非法的目标仍是有效触发器");
        GuiTestSupport.assertEquals("minecraft:potion{Potion:", malformed.getTarget(), "写法非法的目标应保留原文");
        GuiTestSupport.assertFalse(malformed.canMatch(), "写法非法的目标不应可匹配");

        CompoundTag nbt = new CompoundTag();
        nbt.putString("title", "写法非法的触发任务");
        nbt.putString("description", "");
        nbt.putString("priority", "MEDIUM");
        nbt.putLong("createdAt", 1L);
        CompoundTag triggerTag = malformed.toNbt();
        nbt.put("trigger", triggerTag);
        Task restored = Task.fromNbt(nbt);
        GuiTestSupport.assertTrue(restored.hasTrigger(), "写法非法的目标在任务反序列化时不应被剔除");
    }

    /**
     * 验证目标数量下限与进度收敛区间。
     */
    private static void shouldClampProgressAndCount() {
        TaskTrigger zeroCount = new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 0);
        GuiTestSupport.assertEquals(1, zeroCount.getTargetCount(), "目标数量最小应为 1");

        TaskTrigger trigger = new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "minecraft:zombie", 3);
        GuiTestSupport.assertFalse(trigger.addProgress(2), "推进 2/3 不应达标");
        GuiTestSupport.assertEquals(2, trigger.getProgress(), "进度应为 2");
        GuiTestSupport.assertFalse(trigger.addProgress(-5), "负增量不应触发达标");
        GuiTestSupport.assertEquals(0, trigger.getProgress(), "进度下限应收敛为 0");
        trigger.addProgress(10);
        GuiTestSupport.assertEquals(3, trigger.getProgress(), "进度上限应收敛为目标数量");
        GuiTestSupport.assertTrue(trigger.isSatisfied(), "进度达到目标数量后应达标");
    }

    /**
     * 验证触发器 NBT 往返保留全部字段。
     */
    private static void shouldRoundTripTriggerThroughNbt() {
        TaskTrigger trigger = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 64);
        trigger.setProgress(12);
        CompoundTag nbt = trigger.toNbt();

        TaskTrigger restored = TaskTrigger.fromNbt(nbt);
        GuiTestSupport.assertEquals(trigger, restored, "触发器 NBT 往返应保留字段");
        GuiTestSupport.assertEquals(12, restored.getProgress(), "往返后进度应保留");
        GuiTestSupport.assertEquals(64, restored.getTargetCount(), "往返后目标数量应保留");
        GuiTestSupport.assertEquals("minecraft:iron_ingot", restored.getTarget(), "往返后目标资源 ID 应保留");
    }

    /**
     * 验证任务 NBT 往返保留触发器字段且无触发器任务不受影响。
     */
    private static void shouldRoundTripTriggerInsideTaskNbt() {
        Task withTrigger = new Task("收集铁锭", "");
        withTrigger.setTrigger(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32));
        Task restored = Task.fromNbt(withTrigger.toNbt());
        GuiTestSupport.assertTrue(restored.hasTrigger(), "任务 NBT 往返应保留触发器");
        GuiTestSupport.assertEquals(32, restored.getTrigger().getTargetCount(), "往返后触发器目标数量应保留");

        Task plain = Task.fromNbt(new Task("普通任务", "").toNbt());
        GuiTestSupport.assertFalse(plain.hasTrigger(), "无触发器任务往返后不应凭空出现触发器");
    }

    /**
     * 验证类型解析的大小写与非法值回退。
     */
    private static void shouldParseTypeWithFallback() {
        GuiTestSupport.assertEquals(
                TaskTrigger.Type.KILL_ENTITY,
                TaskTrigger.Type.parse("kill_entity"),
                "小写类型名应正确解析"
        );
        GuiTestSupport.assertEquals(
                TaskTrigger.Type.BREAK_BLOCK,
                TaskTrigger.Type.parse("Break_Block"),
                "混合大小写类型名应正确解析"
        );
        GuiTestSupport.assertEquals(
                TaskTrigger.Type.ITEM_COLLECT,
                TaskTrigger.Type.parse("not_a_type"),
                "非法类型名应回退为 ITEM_COLLECT"
        );
        GuiTestSupport.assertEquals(
                TaskTrigger.Type.ITEM_COLLECT,
                TaskTrigger.Type.parse(null),
                "空类型名应回退为 ITEM_COLLECT"
        );
    }

    /**
     * 验证空目标触发器按无效处理，任务读取时会被剔除。
     */
    private static void shouldTreatInvalidTriggerAsAbsent() {
        TaskTrigger invalid = new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "  ", 1);
        GuiTestSupport.assertFalse(invalid.isValid(), "空目标触发器应判定为无效");

        CompoundTag nbt = new CompoundTag();
        nbt.putString("title", "无效触发任务");
        nbt.putString("description", "");
        nbt.putString("priority", "MEDIUM");
        nbt.putLong("createdAt", 1L);
        CompoundTag triggerTag = new CompoundTag();
        triggerTag.putString("type", "KILL_ENTITY");
        triggerTag.putString("target", "");
        triggerTag.putInt("targetCount", 1);
        nbt.put("trigger", triggerTag);
        Task restored = Task.fromNbt(nbt);
        GuiTestSupport.assertFalse(restored.hasTrigger(), "空目标触发器在任务反序列化时应被剔除");
    }
}
