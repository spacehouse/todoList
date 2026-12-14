package com.todolist.task;

import com.todolist.gui.testsupport.GuiTestSupport;
import net.minecraft.nbt.CompoundTag;

import java.util.function.BiPredicate;

/**
 * TriggerTargetTestMain（1.20.5+ DataComponents 形态）覆盖触发器目标解析、规范化、
 * 形式支持判定与组件子集匹配。全部为纯逻辑断言，不依赖注册表与游戏运行时。
 */
public final class TriggerTargetTestMain {
    /** 测试用标签归属判定器：木板标签包含各种 *_planks。 */
    private static final BiPredicate<String, String> PLANKS_TAG =
            (tag, item) -> "minecraft:planks".equals(tag) && item.endsWith("_planks");

    /**
     * 工具类不需要实例化。
     */
    private TriggerTargetTestMain() {
    }

    /**
     * 执行触发器目标测试。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldParsePlainTagAndVariant", TriggerTargetTestMain::shouldParsePlainTagAndVariant);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldNormalizeVariantWriting", TriggerTargetTestMain::shouldNormalizeVariantWriting);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldKeepInvalidTargetWithoutThrowing", TriggerTargetTestMain::shouldKeepInvalidTargetWithoutThrowing);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldGuardSupportedForms", TriggerTargetTestMain::shouldGuardSupportedForms);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldMatchForm", TriggerTargetTestMain::shouldMatchForm);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldMatchNbtSubset", TriggerTargetTestMain::shouldMatchNbtSubset);
        GuiTestSupport.runTestCase("TriggerTargetTestMain.shouldFormatVariant", TriggerTargetTestMain::shouldFormatVariant);
    }

    /**
     * 验证三种形式都能被识别：裸物品 ID、#标签、带组件后缀的变体；标签须带命名空间。
     */
    private static void shouldParsePlainTagAndVariant() {
        TriggerTarget plain = TriggerTarget.parse("minecraft:iron_ingot");
        GuiTestSupport.assertTrue(plain.isValid(), "裸物品 ID 应解析成功");
        GuiTestSupport.assertEquals(TriggerTarget.Form.PLAIN, plain.form(), "裸物品 ID 应为 PLAIN 形式");
        GuiTestSupport.assertEquals("minecraft:iron_ingot", plain.id(), "裸物品 ID 的资源 ID 应原样保留");
        GuiTestSupport.assertFalse(plain.hasNbt(), "裸物品 ID 不应带变体要求");

        TriggerTarget tag = TriggerTarget.parse("  #minecraft:planks  ");
        GuiTestSupport.assertTrue(tag.isValid(), "标签目标应解析成功");
        GuiTestSupport.assertEquals(TriggerTarget.Form.TAG, tag.form(), "# 前缀的目标应为 TAG 形式");
        GuiTestSupport.assertTrue(tag.isTag(), "# 前缀的目标应判定为标签");
        GuiTestSupport.assertEquals("minecraft:planks", tag.id(), "标签 ID 不应带 # 前缀");
        GuiTestSupport.assertEquals("#minecraft:planks", tag.text(), "目标串应去掉首尾空白并保留 # 前缀");

        TriggerTarget variant = TriggerTarget.parse("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]");
        GuiTestSupport.assertTrue(variant.isValid(), "组件变体目标应解析成功");
        GuiTestSupport.assertEquals(TriggerTarget.Form.PLAIN, variant.form(), "组件变体目标应为 PLAIN 形式");
        GuiTestSupport.assertEquals("minecraft:potion", variant.id(), "变体目标的资源 ID 不应包含组件后缀");
        GuiTestSupport.assertTrue(variant.hasNbt(), "组件变体目标应带变体要求");
        GuiTestSupport.assertTrue(variant.nbtCopy().contains("minecraft:potion_contents"),
                "变体目标应保留组件内容");
        GuiTestSupport.assertEquals("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]",
                variant.text(), "变体目标应规范化为组件写法");

        TriggerTarget taggedVariant = TriggerTarget.parse("#minecraft:planks[minecraft:custom_data={display:{Name:\"x\"}}]");
        GuiTestSupport.assertTrue(taggedVariant.isTag() && taggedVariant.hasNbt(), "标签也可以附带组件子集要求");

        // 与 /give 一致：省略命名空间时补默认命名空间
        GuiTestSupport.assertEquals("minecraft:iron_ingot", TriggerTarget.parse("iron_ingot").text(),
                "省略命名空间的物品 ID 应补 minecraft");
        GuiTestSupport.assertEquals("#minecraft:planks", TriggerTarget.parse("#planks").text(),
                "省略命名空间的标签应补 minecraft");
        GuiTestSupport.assertEquals("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]",
                TriggerTarget.parse("potion[potion_contents={potion:\"minecraft:healing\"}]").text(),
                "省略命名空间的变体与组件名应补 minecraft");

        GuiTestSupport.assertFalse(TriggerTarget.parse("").isValid(), "空目标不合法");
        GuiTestSupport.assertFalse(TriggerTarget.parse("#").isValid(), "只有 # 的目标不合法");
        GuiTestSupport.assertFalse(TriggerTarget.parse(null).isValid(), "null 目标不合法");
    }

    /**
     * 验证规范化：组件按键排序、组件内复合键排序、空白被规整，相同内容得到同一个目标串。
     */
    private static void shouldNormalizeVariantWriting() {
        TriggerTarget compact = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={b:2,a:1}]");
        GuiTestSupport.assertEquals("minecraft:stone[minecraft:custom_data={a:1,b:2}]", compact.text(),
                "组件内复合键应按字典序输出");

        TriggerTarget spaced = TriggerTarget.parse("minecraft:potion[ minecraft:potion_contents = { potion : \"minecraft:healing\" } ]");
        GuiTestSupport.assertEquals("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]",
                spaced.text(), "组件语法内的空白应被规整");

        TriggerTarget orderA = TriggerTarget.parse(
                "minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"},minecraft:custom_name={text:\"x\"}]");
        TriggerTarget orderB = TriggerTarget.parse(
                "minecraft:potion[minecraft:custom_name={text:\"x\"},minecraft:potion_contents={potion:\"minecraft:healing\"}]");
        GuiTestSupport.assertEquals(
                "minecraft:potion[minecraft:custom_name={text:\"x\"},minecraft:potion_contents={potion:\"minecraft:healing\"}]",
                orderB.text(), "组件应按资源 ID 字典序输出");
        GuiTestSupport.assertEquals(orderB.text(), orderA.text(), "组件顺序不同的相同内容应规范化为同一个目标");

        TriggerTarget emptyBrackets = TriggerTarget.parse("minecraft:potion[]");
        GuiTestSupport.assertEquals("minecraft:potion", emptyBrackets.text(), "空方括号应退化为裸物品 ID");
        GuiTestSupport.assertFalse(emptyBrackets.hasNbt(), "空方括号不应带变体要求");
    }

    /**
     * 验证写法错误的目标（组件语法非法、尾部残余、旧 NBT 写法、资源 ID 非法、超长）
     * 被判定为不合法，保留原文且永不匹配。
     */
    private static void shouldKeepInvalidTargetWithoutThrowing() {
        String[] invalidTargets = {
                "minecraft:potion[minecraft:potion_contents=]",
                "minecraft:potion[minecraft:potion_contents={potion:}]",
                "minecraft:potion[minecraft:custom_data={}]garbage",
                "minecraft:potion[minecraft:custom_data={]",
                "minecraft:potion{Potion:\"minecraft:healing\"}",
                "minecraft:",
                ":potion",
                "#minecraft:bad tag",
                "minecraft:Upper_Case",
                "iron:ingot:extra"
        };
        for (String raw : invalidTargets) {
            TriggerTarget target = TriggerTarget.parse(raw);
            GuiTestSupport.assertFalse(target.isValid(), "非法目标应判定为不合法：" + raw);
            GuiTestSupport.assertEquals(raw, target.text(), "非法目标应保留原文：" + raw);
            GuiTestSupport.assertFalse(target.matches("minecraft:potion", null, (tag, item) -> true),
                    "非法目标不应匹配任何事件：" + raw);
        }

        String tooLong = "minecraft:potion[minecraft:custom_name=\"" + "x".repeat(TriggerTarget.MAX_LENGTH) + "\"]";
        TriggerTarget oversized = TriggerTarget.parse(tooLong);
        GuiTestSupport.assertFalse(oversized.isValid(), "超过长度上限的目标应判定为不合法");
        GuiTestSupport.assertFalse(oversized.matches("minecraft:potion", null, (tag, item) -> true),
                "超长目标不应匹配任何事件");
    }

    /**
     * 验证目标形式与触发类型的支持关系：标签与变体仅收集、合成两类可用。
     */
    private static void shouldGuardSupportedForms() {
        TriggerTarget plain = TriggerTarget.parse("minecraft:iron_ingot");
        TriggerTarget tag = TriggerTarget.parse("#minecraft:iron_ores");
        TriggerTarget variant = TriggerTarget.parse("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]");

        for (TaskTrigger.Type type : TaskTrigger.Type.values()) {
            GuiTestSupport.assertTrue(TriggerTarget.isSupported(type, plain),
                    "裸物品 ID 应被全部类型支持：" + type);
        }
        GuiTestSupport.assertTrue(TriggerTarget.isSupported(TaskTrigger.Type.ITEM_COLLECT, tag), "收集类应支持标签");
        GuiTestSupport.assertTrue(TriggerTarget.isSupported(TaskTrigger.Type.CRAFT_ITEM, tag), "合成类应支持标签");
        GuiTestSupport.assertTrue(TriggerTarget.isSupported(TaskTrigger.Type.ITEM_COLLECT, variant), "收集类应支持变体");
        GuiTestSupport.assertTrue(TriggerTarget.isSupported(TaskTrigger.Type.CRAFT_ITEM, variant), "合成类应支持变体");
        for (TaskTrigger.Type type : new TaskTrigger.Type[]{
                TaskTrigger.Type.BREAK_BLOCK, TaskTrigger.Type.KILL_ENTITY, TaskTrigger.Type.ADVANCEMENT}) {
            GuiTestSupport.assertFalse(TriggerTarget.isSupported(type, tag), "该类型不应支持标签：" + type);
            GuiTestSupport.assertFalse(TriggerTarget.isSupported(type, variant), "该类型不应支持变体：" + type);
        }
        GuiTestSupport.assertFalse(TriggerTarget.isSupported(null, plain), "空类型不应支持任何目标");
        GuiTestSupport.assertFalse(TriggerTarget.isSupported(TaskTrigger.Type.ITEM_COLLECT, null), "空目标不应被支持");
    }

    /**
     * 验证形式匹配：裸 ID 按字符串相等，标签按注入的归属判定器，判定器缺失时标签不匹配。
     */
    private static void shouldMatchForm() {
        TriggerTarget plain = TriggerTarget.parse("minecraft:oak_planks");
        GuiTestSupport.assertTrue(plain.matches("minecraft:oak_planks", null, null), "裸 ID 应匹配同名事件");
        GuiTestSupport.assertFalse(plain.matches("minecraft:spruce_planks", null, null), "裸 ID 不应匹配其他物品");
        GuiTestSupport.assertFalse(plain.matches(null, null, null), "空事件物品不应被匹配");

        TriggerTarget tag = TriggerTarget.parse("#minecraft:planks");
        GuiTestSupport.assertTrue(tag.matches("minecraft:oak_planks", null, PLANKS_TAG), "标签成员应匹配标签目标");
        GuiTestSupport.assertTrue(tag.matches("minecraft:spruce_planks", null, PLANKS_TAG), "任意标签成员都应匹配");
        GuiTestSupport.assertFalse(tag.matches("minecraft:stone", null, PLANKS_TAG), "非标签成员不应匹配");
        GuiTestSupport.assertFalse(tag.matches("minecraft:oak_planks", null, null), "缺少归属判定器时标签目标不应匹配");

        TriggerTarget taggedVariant = TriggerTarget.parse("#minecraft:planks[minecraft:custom_data={display:{Name:\"x\"}}]");
        GuiTestSupport.assertFalse(taggedVariant.matches("minecraft:oak_planks", null, PLANKS_TAG),
                "带变体要求的标签目标不应匹配没有变体数据的物品");
        GuiTestSupport.assertTrue(taggedVariant.matches("minecraft:oak_planks",
                        tag("minecraft:custom_data", tag("display", tag("Name", "x"))), PLANKS_TAG),
                "带变体要求的标签目标应匹配满足组件子集的成员");
    }

    /**
     * 验证组件子集匹配：复合递归、列表按元素无序、数值按值、数组要求完全相等。
     */
    private static void shouldMatchNbtSubset() {
        TriggerTarget potion = TriggerTarget.parse(
                "minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]");
        GuiTestSupport.assertTrue(potion.matchesNbt(
                        tag("minecraft:potion_contents", tag("potion", "minecraft:healing"))),
                "完全相同的组件应匹配");
        CompoundTag renamedHealing = tag("minecraft:potion_contents", tag("potion", "minecraft:healing"));
        renamedHealing.put("minecraft:custom_name", tag("text", "x"));
        GuiTestSupport.assertTrue(potion.matchesNbt(renamedHealing),
                "实际组件多出条目仍应匹配（子集语义）");
        GuiTestSupport.assertFalse(potion.matchesNbt(
                        tag("minecraft:potion_contents", tag("potion", "minecraft:swiftness"))),
                "组件取值不同不应匹配");
        GuiTestSupport.assertFalse(potion.matchesNbt(null), "带变体要求的目标不应匹配没有变体数据的物品");
        GuiTestSupport.assertFalse(potion.matchesNbt(new CompoundTag()), "带变体要求的目标不应匹配空组件");

        TriggerTarget plain = TriggerTarget.parse("minecraft:potion");
        GuiTestSupport.assertTrue(plain.matchesNbt(null), "无变体要求的目标应匹配没有变体数据的物品");
        GuiTestSupport.assertTrue(plain.matchesNbt(tag("minecraft:potion_contents", tag("potion", "minecraft:swiftness"))),
                "无变体要求的目标应匹配任意变体");

        TriggerTarget nested = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={display:{Name:\"n\"}}]");
        GuiTestSupport.assertTrue(nested.matchesNbt(
                        tag("minecraft:custom_data", tag("display", tag("Name", "n")))),
                "嵌套复合完全相同应匹配");
        CompoundTag nestedDisplay = tag("Name", "n");
        nestedDisplay.putString("Color", "red");
        CompoundTag nestedActual = tag("minecraft:custom_data", tag("display", nestedDisplay));
        GuiTestSupport.assertTrue(nested.matchesNbt(nestedActual), "嵌套复合子集应匹配");
        GuiTestSupport.assertFalse(nested.matchesNbt(
                        tag("minecraft:custom_data", tag("display", tag("Lore", "n")))),
                "嵌套键不同不应匹配");

        TriggerTarget list = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={L:[\"b\",\"a\"]}]");
        CompoundTag actualListComp = new CompoundTag();
        net.minecraft.nbt.ListTag actualList = new net.minecraft.nbt.ListTag();
        actualList.add(net.minecraft.nbt.StringTag.valueOf("a"));
        actualList.add(net.minecraft.nbt.StringTag.valueOf("b"));
        actualList.add(net.minecraft.nbt.StringTag.valueOf("c"));
        actualListComp.put("L", actualList);
        GuiTestSupport.assertTrue(list.matchesNbt(tag("minecraft:custom_data", actualListComp)),
                "列表应按元素无序匹配");
        CompoundTag shortListComp = new CompoundTag();
        net.minecraft.nbt.ListTag shortList = new net.minecraft.nbt.ListTag();
        shortList.add(net.minecraft.nbt.StringTag.valueOf("a"));
        shortListComp.put("L", shortList);
        GuiTestSupport.assertFalse(list.matchesNbt(tag("minecraft:custom_data", shortListComp)),
                "实际列表缺少期望元素不应匹配");

        TriggerTarget book = TriggerTarget.parse(
                "minecraft:enchanted_book[minecraft:stored_enchantments={levels:{\"minecraft:sharpness\":5s}}]");
        CompoundTag levels = tag("minecraft:sharpness", (short) 5);
        levels.putShort("minecraft:unbreaking", (short) 3);
        CompoundTag sharpnessBook = tag("minecraft:stored_enchantments", tag("levels", levels));
        GuiTestSupport.assertTrue(book.matchesNbt(sharpnessBook), "带额外附魔的锋利 V 附魔书应匹配");
        GuiTestSupport.assertFalse(book.matchesNbt(tag("minecraft:stored_enchantments",
                tag("levels", tag("minecraft:sharpness", (short) 4)))), "锋利 IV 不应匹配");
        GuiTestSupport.assertFalse(book.matchesNbt(tag("minecraft:stored_enchantments",
                tag("levels", tag("minecraft:unbreaking", (short) 5)))), "其他附魔不应匹配");

        TriggerTarget numeric = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={lvl:5}]");
        GuiTestSupport.assertTrue(numeric.matchesNbt(tag("minecraft:custom_data", tag("lvl", (short) 5))),
                "int 5 与 short 5s 应视为相等");
        CompoundTag doubleValue = new CompoundTag();
        doubleValue.putDouble("lvl", 5.0d);
        GuiTestSupport.assertTrue(numeric.matchesNbt(tag("minecraft:custom_data", doubleValue)),
                "int 5 与 double 5.0 应视为相等");
        GuiTestSupport.assertFalse(numeric.matchesNbt(tag("minecraft:custom_data", tag("lvl", 6))),
                "数值不同不应匹配");

        TriggerTarget array = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={Arr:[I;1,2]}]");
        CompoundTag sameArray = new CompoundTag();
        sameArray.putIntArray("Arr", new int[]{1, 2});
        GuiTestSupport.assertTrue(array.matchesNbt(tag("minecraft:custom_data", sameArray)),
                "数组完全相同应匹配");
        CompoundTag reorderedArray = new CompoundTag();
        reorderedArray.putIntArray("Arr", new int[]{2, 1});
        GuiTestSupport.assertFalse(array.matchesNbt(tag("minecraft:custom_data", reorderedArray)),
                "数组顺序不同不应匹配");

        TriggerTarget string = TriggerTarget.parse("minecraft:stone[minecraft:custom_data={a:\"1\"}]");
        GuiTestSupport.assertFalse(string.matchesNbt(tag("minecraft:custom_data", tag("a", 1))),
                "字符串与数值类型不同不应匹配");
    }

    /**
     * 验证由物品 ID 与组件变体拼规范目标串。
     */
    private static void shouldFormatVariant() {
        CompoundTag variant = tag("minecraft:potion_contents", tag("potion", "minecraft:healing"));
        GuiTestSupport.assertEquals("minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]",
                TriggerTarget.format("minecraft:potion", variant), "应由物品 ID 与组件变体拼出规范目标串");
        GuiTestSupport.assertEquals("minecraft:potion", TriggerTarget.format("minecraft:potion", null), "无变体时应退化为裸 ID");
        GuiTestSupport.assertEquals("minecraft:potion", TriggerTarget.format("minecraft:potion", new CompoundTag()), "空变体应退化为裸 ID");
        GuiTestSupport.assertEquals("", TriggerTarget.format(null, null), "空物品 ID 应得到空目标串");
        GuiTestSupport.assertEquals(TriggerTarget.format("minecraft:potion", variant),
                TriggerTarget.parse(TriggerTarget.format("minecraft:potion", variant)).text(),
                "拼出的目标串应已是规范形式");
    }

    /**
     * 构造「单键 → 任意类型值」的复合标签。
     *
     * @param key   键
     * @param value 值（字符串、数值或标签）
     * @return 复合标签
     */
    private static CompoundTag tag(String key, Object value) {
        CompoundTag compound = new CompoundTag();
        if (value instanceof Integer intValue) {
            compound.putInt(key, intValue);
        } else if (value instanceof Short shortValue) {
            compound.putShort(key, shortValue);
        } else if (value instanceof net.minecraft.nbt.Tag tagValue) {
            compound.put(key, tagValue.copy());
        } else {
            compound.putString(key, String.valueOf(value));
        }
        return compound;
    }
}
