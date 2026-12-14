package com.todolist.client;

import com.todolist.gui.testsupport.GuiTestSupport;
import com.todolist.task.TaskTrigger;
import com.todolist.trigger.TriggerTestSyntax;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * TriggerTargetSupport 离线自测入口，覆盖触发器目标到图标 / 显示名 / 默认标题的解析。
 */
public final class TriggerTargetSupportTestMain {
    /**
     * 私有构造方法，避免工具类被实例化。
     */
    private TriggerTargetSupportTestMain() {
    }

    /**
     * 程序入口，串行执行触发器目标解析的离线自测。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.bootstrapEnvironment();
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldResolveItemIconForItemTargets", TriggerTargetSupportTestMain::shouldResolveItemIconForItemTargets);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldResolveBlockIconThroughItemForm", TriggerTargetSupportTestMain::shouldResolveBlockIconThroughItemForm);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldReturnNullForUnresolvableTargets", TriggerTargetSupportTestMain::shouldReturnNullForUnresolvableTargets);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldBuildNonEmptyDefaultTitle", TriggerTargetSupportTestMain::shouldBuildNonEmptyDefaultTitle);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldEmbedItemMarkupInDefaultTitle", TriggerTargetSupportTestMain::shouldEmbedItemMarkupInDefaultTitle);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldFallbackAdvancementDisplayNameToRawId", TriggerTargetSupportTestMain::shouldFallbackAdvancementDisplayNameToRawId);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldBuildMaterialTaskTitleWithoutStation", TriggerTargetSupportTestMain::shouldBuildMaterialTaskTitleWithoutStation);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldResolveVariantIconAndTitleMarkup", TriggerTargetSupportTestMain::shouldResolveVariantIconAndTitleMarkup);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldNotResolveIconForUnknownTagOrUnsupportedTag", TriggerTargetSupportTestMain::shouldNotResolveIconForUnknownTagOrUnsupportedTag);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldBuildMaterialTaskTitleForTagTarget", TriggerTargetSupportTestMain::shouldBuildMaterialTaskTitleForTagTarget);
        GuiTestSupport.runTestCase("TriggerTargetSupportTestMain.shouldBuildTargetDetailLines", TriggerTargetSupportTestMain::shouldBuildTargetDetailLines);
    }

    /** 测试用变体目标：治疗药水（写法随目标版本）。 */
    private static String healingPotionTarget() {
        return TriggerTestSyntax.potionCanonical();
    }

    /**
     * 校验变体目标：图标引用为完整目标串，图标物品堆携带目标 NBT，默认标题内联变体标记，
     * 显示名取该物品堆自己的名称而不是裸物品名。
     */
    private static void shouldResolveVariantIconAndTitleMarkup() {
        GuiTestSupport.assertEquals(healingPotionTarget(),
                TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, healingPotionTarget()),
                "变体目标的图标引用应是完整目标串");

        ItemStack icon = TriggerTargetSupport.resolveIconStack(TaskTrigger.Type.ITEM_COLLECT, healingPotionTarget());
        GuiTestSupport.assertFalse(icon.isEmpty(), "变体目标应解析出图标物品堆");
        GuiTestSupport.assertEquals("minecraft:potion",
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(icon.getItem()).toString(),
                "变体图标应是对应的物品");
        GuiTestSupport.assertEquals("minecraft:healing", TriggerTestSyntax.potionEffectOf(icon),
                "变体图标应携带目标变体数据");

        TaskTrigger variantTrigger = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, healingPotionTarget(), 3);
        GuiTestSupport.assertEquals("[item:" + healingPotionTarget() + "]", titleTargetArgument(variantTrigger),
                "变体目标的默认标题应内联变体标记");

        String variantName = TriggerTargetSupport.resolveTargetDisplayName(TaskTrigger.Type.ITEM_COLLECT, healingPotionTarget());
        String plainName = TriggerTargetSupport.resolveTargetDisplayName(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion");
        GuiTestSupport.assertFalse(variantName.isEmpty(), "变体目标应有显示名");
        GuiTestSupport.assertFalse(variantName.equals(healingPotionTarget()), "变体目标显示名不应回退为目标原文");
        GuiTestSupport.assertFalse(plainName.equals(variantName), "治疗药水的显示名应区别于裸药水");
    }

    /**
     * 校验无法解析的目标返回空图标：离线环境没有绑定任何标签数据，标签目标无成员故无图标；
     * 非物品类遇到标签写法同样无法解析。
     */
    private static void shouldNotResolveIconForUnknownTagOrUnsupportedTag() {
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, "#todolist:not_bound"),
                "没有成员的标签应返回空图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.KILL_ENTITY, "#minecraft:zombies"),
                "击杀类不应把标签写法解析为图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, "minecraft:potion{Potion:"),
                "写法非法的目标应返回空图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, "todolist:not_an_item{Potion:1}"),
                "变体的物品未注册时应返回空图标");
        GuiTestSupport.assertTrue(TriggerTargetSupport.resolveIconStack(TaskTrigger.Type.ITEM_COLLECT, "#todolist:not_bound").isEmpty(),
                "没有成员的标签应返回空物品堆");
    }

    /**
     * 校验材料反推任务标题对标签目标的处理：标签引用原样进入 [item:...] 标记。
     */
    private static void shouldBuildMaterialTaskTitleForTagTarget() {
        net.minecraft.network.chat.contents.TranslatableContents contents = translatableContents(
                TriggerTargetSupport.buildMaterialTaskTitle("#minecraft:planks", 8));
        GuiTestSupport.assertNotNull(contents, "标签目标的材料任务标题应是可翻译组件");
        GuiTestSupport.assertEquals("gui.todolist.material.task_title.collect", contents.getKey(),
                "标签目标同样使用「收集」措辞");
        GuiTestSupport.assertEquals("[item:#minecraft:planks]", contents.getArgs()[0],
                "标题应内联标签标记");
        GuiTestSupport.assertEquals(8, contents.getArgs()[1], "标题应带上需求数量");
    }

    /**
     * 校验触发器的目标说明行：普通目标不产生说明，变体与标签目标各有一行，写法非法时给出无效提示。
     */
    private static void shouldBuildTargetDetailLines() {
        GuiTestSupport.assertNull(TriggerTargetSupport.buildTargetDetail(
                new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32)),
                "普通目标不需要目标说明");
        GuiTestSupport.assertNull(TriggerTargetSupport.buildTargetDetail(null), "空触发器不应产生目标说明");

        net.minecraft.network.chat.contents.TranslatableContents variant = translatableContents(
                TriggerTargetSupport.buildTargetDetail(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, healingPotionTarget(), 3)));
        GuiTestSupport.assertNotNull(variant, "变体目标应产生说明行");
        GuiTestSupport.assertEquals("gui.todolist.trigger.target_detail.variant", variant.getKey(),
                "变体目标应使用变体说明键");
        GuiTestSupport.assertEquals(healingPotionTarget(), variant.getArgs()[1], "变体说明应带上完整目标串");

        net.minecraft.network.chat.contents.TranslatableContents tag = translatableContents(
                TriggerTargetSupport.buildTargetDetail(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "#minecraft:planks", 8)));
        GuiTestSupport.assertNotNull(tag, "标签目标应产生说明行");
        GuiTestSupport.assertEquals("gui.todolist.trigger.target_detail.tag", tag.getKey(),
                "标签目标应使用标签说明键");
        GuiTestSupport.assertEquals("#minecraft:planks", tag.getArgs()[1], "标签说明应带上标签引用");
        GuiTestSupport.assertEquals(0, tag.getArgs()[2], "离线环境标签没有成员，成员数应为 0");

        net.minecraft.network.chat.contents.TranslatableContents invalid = translatableContents(
                TriggerTargetSupport.buildTargetDetail(new TaskTrigger(TaskTrigger.Type.KILL_ENTITY, "#minecraft:zombies", 1)));
        GuiTestSupport.assertNotNull(invalid, "类型不支持的目标应产生提示");
        GuiTestSupport.assertEquals("gui.todolist.trigger.target_detail.invalid", invalid.getKey(),
                "类型不支持的目标应提示写法无效");
    }

    /**
     * 校验材料反推任务标题：**2026-11-01 起统一为「收集」语义**（持有量达标即完成，
     * 标题不再按配方类型渲染动作词），且只内联产物标记（不再内联功能方块，避免 HUD 过长）。
     */
    private static void shouldBuildMaterialTaskTitleWithoutStation() {
        net.minecraft.network.chat.contents.TranslatableContents smelting = translatableContents(
                TriggerTargetSupport.buildMaterialTaskTitle("minecraft:iron_ingot", 27));
        GuiTestSupport.assertNotNull(smelting, "材料任务标题应是可翻译组件");
        GuiTestSupport.assertEquals("gui.todolist.material.task_title.collect", smelting.getKey(),
                "标题应统一为「收集」措辞，不随配方类型变化");
        GuiTestSupport.assertEquals("[item:minecraft:iron_ingot]", smelting.getArgs()[0],
                "标题应内联产物标记");
        GuiTestSupport.assertEquals(27, smelting.getArgs()[1], "标题应带上需求数量");
        GuiTestSupport.assertEquals(2, smelting.getArgs().length,
                "标题不应再内联功能方块（只有产物与数量两个参数）");

        net.minecraft.network.chat.contents.TranslatableContents collect = translatableContents(
                TriggerTargetSupport.buildMaterialTaskTitle("minecraft:raw_iron", 8));
        GuiTestSupport.assertNotNull(collect, "无配方时也应返回可翻译组件");
        GuiTestSupport.assertEquals("gui.todolist.material.task_title.collect", collect.getKey(),
                "无配方时同样使用「收集」措辞");
    }

    /**
     * 取出组件的可翻译内容。
     *
     * @param component 组件
     * @return 可翻译内容；不是可翻译组件时返回 null
     */
    private static net.minecraft.network.chat.contents.TranslatableContents translatableContents(
            net.minecraft.network.chat.Component component) {
        if (component == null
                || !(component.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents)) {
            return null;
        }
        return contents;
    }

    /**
     * 校验物品与合成类目标直接使用目标物品作为图标。
     */
    private static void shouldResolveItemIconForItemTargets() {
        GuiTestSupport.assertTrue(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecraft", "iron_ingot")),
                "测试环境应已注册原版物品");
        GuiTestSupport.assertEquals("minecraft:iron_ingot",
                TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot"),
                "收集类目标应直接返回目标物品作为图标");
        GuiTestSupport.assertEquals("minecraft:iron_ingot",
                TriggerTargetSupport.resolveIconId(TaskTrigger.Type.CRAFT_ITEM, "minecraft:iron_ingot"),
                "合成类目标应直接返回目标物品作为图标");
    }

    /**
     * 校验破坏方块类目标通过方块的物品形态解析出图标。
     */
    private static void shouldResolveBlockIconThroughItemForm() {
        GuiTestSupport.assertEquals("minecraft:stone",
                TriggerTargetSupport.resolveIconId(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone"),
                "破坏方块类目标应解析为方块对应的物品图标");
    }

    /**
     * 校验无法解析的目标返回空图标，不抛异常。
     */
    private static void shouldReturnNullForUnresolvableTargets() {
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ITEM_COLLECT, "todolist:not_an_item"),
                "未注册物品应返回空图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.BREAK_BLOCK, "todolist:not_a_block"),
                "未注册方块应返回空图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(TaskTrigger.Type.ADVANCEMENT, "minecraft:story/root"),
                "进度类目标没有图标");
        GuiTestSupport.assertNull(TriggerTargetSupport.resolveIconId(null, "minecraft:stone"),
                "空类型应返回空图标");
    }

    /**
     * 校验默认任务标题生成不抛异常且非空。
     */
    private static void shouldBuildNonEmptyDefaultTitle() {
        TaskTrigger trigger = new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32);
        GuiTestSupport.assertNotNull(TriggerTargetSupport.buildDefaultTaskTitle(trigger), "默认标题不应为 null");
        GuiTestSupport.assertTrue(!TriggerTargetSupport.buildDefaultTaskTitle(trigger).getString().isEmpty(),
                "默认标题文本不应为空");
        GuiTestSupport.assertNotNull(TriggerTargetSupport.buildDefaultTaskTitle(null), "空触发器应返回空文本而非抛异常");
    }

    /**
     * 校验由触发器创建的任务默认标题内联 `[item:...]` 标记（渲染为物品图标），
     * 覆盖收集 / 合成 / 破坏方块三类目标。
     * 离线环境不加载语言文件，因此从 {@code TranslatableContents} 的参数位取值断言。
     */
    private static void shouldEmbedItemMarkupInDefaultTitle() {
        GuiTestSupport.assertEquals("[item:minecraft:iron_ingot]",
                titleTargetArgument(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32)),
                "收集类默认标题应内联物品标记");
        GuiTestSupport.assertEquals("[item:minecraft:oak_planks]",
                titleTargetArgument(new TaskTrigger(TaskTrigger.Type.CRAFT_ITEM, "minecraft:oak_planks", 4)),
                "合成类默认标题应内联物品标记");
        GuiTestSupport.assertEquals("[item:minecraft:stone]",
                titleTargetArgument(new TaskTrigger(TaskTrigger.Type.BREAK_BLOCK, "minecraft:stone", 1)),
                "破坏方块类默认标题应内联方块物品标记");
    }

    /**
     * 提取默认标题可翻译组件的第一个参数（目标片段）。
     *
     * @param trigger 触发器
     * @return 目标片段文本
     */
    private static String titleTargetArgument(TaskTrigger trigger) {
        net.minecraft.network.chat.Component title = TriggerTargetSupport.buildDefaultTaskTitle(trigger);
        if (title == null || !(title.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents)) {
            return "<not-translatable>";
        }
        Object[] args = contents.getArgs();
        return args != null && args.length > 0 && args[0] instanceof String value ? value : "<no-arg>";
    }

    /**
     * 校验离线（无客户端连接）环境下进度目标显示名回退为资源 ID 原文，
     * 保证渲染端拿不到进度列表时不显示错误占位。
     */
    private static void shouldFallbackAdvancementDisplayNameToRawId() {
        String advancementId = "minecraft:story/mine_stone";
        GuiTestSupport.assertEquals(advancementId,
                TriggerTargetSupport.resolveTargetDisplayName(TaskTrigger.Type.ADVANCEMENT, advancementId),
                "离线环境进度显示名应回退为资源 ID 原文");
    }
}
