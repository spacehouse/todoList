package com.todolist.client;

import com.todolist.gui.testsupport.GuiTestSupport;

import java.util.List;

/**
 * TagDisplayTestMain 覆盖标签友好名称的推断算法：成员物品名的公共 / 多数派后缀。
 * 推断是纯字符串算法，不依赖注册表；用例中的名称一律取自原版官方译名
 * （2026-11-29 实机冒烟发现：凭印象写成「竹木板」的用例离线通过，而官方译名是「竹板」，实机推断成了「任意板」）。
 * 标签成员枚举与轮换图标在离线环境没有绑定数据，只验证空结果行为。
 */
public final class TagDisplayTestMain {
    /** {@code #minecraft:planks} 的 11 个成员的官方中文名（竹板不带「木」字）。 */
    private static final List<String> PLANKS_ZH = List.of(
            "橡木木板", "云杉木板", "白桦木板", "丛林木板", "金合欢木板", "深色橡木木板", "红树木板", "樱花木板",
            "竹板", "绯红木板", "诡异木板");
    /** {@code #minecraft:planks} 的 11 个成员的英文名。 */
    private static final List<String> PLANKS_EN = List.of(
            "Oak Planks", "Spruce Planks", "Birch Planks", "Jungle Planks", "Acacia Planks", "Dark Oak Planks",
            "Mangrove Planks", "Cherry Planks", "Bamboo Planks", "Crimson Planks", "Warped Planks");

    /**
     * 工具类不需要实例化。
     */
    private TagDisplayTestMain() {
    }

    /**
     * 执行标签展示测试。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.bootstrapEnvironment();
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldInferChineseSuffix", TagDisplayTestMain::shouldInferChineseSuffix);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldPreferLongerSuffixAmongRepresentativeCandidates", TagDisplayTestMain::shouldPreferLongerSuffixAmongRepresentativeCandidates);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldDropModifierTailForColorAndSizeModifiers", TagDisplayTestMain::shouldDropModifierTailForColorAndSizeModifiers);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldInferEnglishSuffixOnWordBoundary", TagDisplayTestMain::shouldInferEnglishSuffixOnWordBoundary);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldInferMajoritySuffixForMixedTag", TagDisplayTestMain::shouldInferMajoritySuffixForMixedTag);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldFallBackWhenNoMajoritySuffix", TagDisplayTestMain::shouldFallBackWhenNoMajoritySuffix);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldHandleDegenerateInputs", TagDisplayTestMain::shouldHandleDegenerateInputs);
        GuiTestSupport.runTestCase("TagDisplayTestMain.shouldReturnEmptyForUnboundTag", TagDisplayTestMain::shouldReturnEmptyForUnboundTag);
    }

    /**
     * 中文名称没有空格分词，公共后缀直接得到「剑」这类单字基础名。
     */
    private static void shouldInferChineseSuffix() {
        GuiTestSupport.assertEquals("剑", TagDisplay.inferBaseName(List.of(
                "木剑", "石剑", "铁剑", "金剑", "钻石剑", "下界合金剑")), "剑标签应推断为单字「剑」");
        GuiTestSupport.assertEquals("圆石", TagDisplay.inferBaseName(List.of("圆石", "圆石", "圆石")),
                "名称全部相同时应得到该名称");
        GuiTestSupport.assertEquals("染料", TagDisplay.inferBaseName(List.of(
                "黑色染料", "红色染料", "绿色染料", "蓝色染料", "白色染料")), "染料标签应推断为「染料」");
    }

    /**
     * 实机暴露的缺陷：全覆盖的短后缀不应压过近全覆盖的更长后缀。
     * 木板标签里 11 个成员有 10 个叫「XX木板」、「竹板」不带「木」字，「板」覆盖 11/11 而「木板」10/11，
     * 旧规则（覆盖数最大者优先）会得到「任意板」；现在「木板」足够有代表性，应取更长的它。
     */
    private static void shouldPreferLongerSuffixAmongRepresentativeCandidates() {
        GuiTestSupport.assertEquals("木板", TagDisplay.inferBaseName(PLANKS_ZH),
                "木板标签应推断为「木板」，而不是全覆盖的「板」");
        GuiTestSupport.assertEquals("Planks", TagDisplay.inferBaseName(PLANKS_EN),
                "英文木板标签同样应推断为 Planks");

        // 代表性不足的长后缀不能靠「更长」胜出：四个成员里只有两个以 Log 结尾
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(List.of(
                        "Oak Log", "Spruce Log", "Crimson Stem", "Warped Stem")),
                "各占一半时应无法推断");
        GuiTestSupport.assertEquals("Log", TagDisplay.inferBaseName(List.of(
                        "Oak Log", "Spruce Log", "Dark Oak Log", "Crimson Stem")),
                "占 3/4 的 Log 仍有代表性");
    }

    /**
     * 中文没有分词，最长公共后缀会把颜色 / 大小这类修饰语的尾字吞进去；
     * 这类后缀的特征是成员名剩下的前缀退化成单字，应把尾字去掉。
     */
    private static void shouldDropModifierTailForColorAndSizeModifiers() {
        GuiTestSupport.assertEquals("染料", TagDisplay.inferBaseName(List.of(
                        "黑色染料", "红色染料", "绿色染料", "蓝色染料", "白色染料")),
                "颜色类修饰语的「色」不应并入「染料」");
        GuiTestSupport.assertEquals("羊毛", TagDisplay.inferBaseName(List.of(
                        "白色羊毛", "橙色羊毛", "品红色羊毛", "淡蓝色羊毛", "黄色羊毛", "黄绿色羊毛", "粉红色羊毛", "灰色羊毛",
                        "淡灰色羊毛", "青色羊毛", "紫色羊毛", "蓝色羊毛", "棕色羊毛", "绿色羊毛", "红色羊毛", "黑色羊毛")),
                "16 色羊毛（10 个单字前缀）应推断为「羊毛」而不是「色羊毛」");
        GuiTestSupport.assertEquals("紫晶芽", TagDisplay.inferBaseName(List.of(
                        "小型紫晶芽", "中型紫晶芽", "大型紫晶芽")),
                "大小类修饰语的「型」不应并入「紫晶芽」");
        GuiTestSupport.assertEquals("床", TagDisplay.inferBaseName(List.of(
                        "白色床", "红色床", "蓝色床", "黑色床")),
                "裁剪应进行到前缀不再是单字为止");
        // 前缀是完整词的中心词不受裁剪影响
        GuiTestSupport.assertEquals("原木", TagDisplay.inferBaseName(List.of(
                        "橡木原木", "云杉原木", "白桦原木", "丛林原木", "金合欢原木", "深色橡木原木", "红树原木", "樱花原木")),
                "「原木」的前缀都是完整词，不应被裁成「木」");
        GuiTestSupport.assertEquals("树叶", TagDisplay.inferBaseName(List.of(
                        "橡树树叶", "云杉树叶", "白桦树叶", "丛林树叶", "金合欢树叶", "深色橡树树叶", "红树树叶", "樱花树叶")),
                "「树叶」的前缀都是完整词，不应被裁成「叶」");
        // 不过度推断：原版只有橡木船、深色橡木船带「木」字，公共后缀就是「船」
        GuiTestSupport.assertEquals("船", TagDisplay.inferBaseName(List.of(
                        "橡木船", "云杉船", "白桦船", "丛林船", "金合欢船", "深色橡木船", "红树船", "樱花船")),
                "只有部分成员带「木」字时不应推断出「木船」");
        // 英文靠单词边界挡住裁剪
        GuiTestSupport.assertEquals("Dirt", TagDisplay.inferBaseName(List.of("Dirt", "Coarse Dirt", "Rooted Dirt")),
                "英文去掉首字会切进单词内部，不应裁剪");
    }

    /**
     * 英文名称按词边界取后缀：优先不切在单词中间的候选，结果去掉前导空格。
     */
    private static void shouldInferEnglishSuffixOnWordBoundary() {
        GuiTestSupport.assertEquals("Planks", TagDisplay.inferBaseName(PLANKS_EN),
                "木板标签应推断为 Planks 而不是切词的 lanks");
        GuiTestSupport.assertEquals("Door", TagDisplay.inferBaseName(List.of("Oak Door", "Iron Door")),
                "带前导空格的候选不应胜出，结果不应带空格");
        GuiTestSupport.assertEquals("Stairs", TagDisplay.inferBaseName(List.of("Oak Stairs", "Cobblestone Stairs")),
                "楼梯标签应推断为 Stairs");
    }

    /**
     * 成员后缀不完全一致时取多数派：原木标签里混有菌柄 / Stem，仍能推断出占多数的「原木」「Log」。
     */
    private static void shouldInferMajoritySuffixForMixedTag() {
        GuiTestSupport.assertEquals("原木", TagDisplay.inferBaseName(List.of(
                "橡木原木", "云杉原木", "白桦原木", "丛林原木", "金合欢原木", "深色橡木原木", "红树原木", "樱花原木",
                "绯红菌柄", "诡异菌柄")), "中文原木标签应取多数派「原木」");
        GuiTestSupport.assertEquals("Log", TagDisplay.inferBaseName(List.of(
                "Oak Log", "Spruce Log", "Birch Log", "Jungle Log", "Acacia Log", "Dark Oak Log", "Mangrove Log", "Cherry Log",
                "Crimson Stem", "Warped Stem")), "英文原木标签应取多数派 Log");
    }

    /**
     * 没有足够代表性的后缀时返回 null，由调用方回退为标签 ID。
     */
    private static void shouldFallBackWhenNoMajoritySuffix() {
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(List.of(
                "Dandelion", "Poppy", "Blue Orchid", "Allium", "Azure Bluet", "Tulip", "Oxeye Daisy", "Cornflower")),
                "小花标签没有公共后缀，应无法推断");
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(List.of("Oak Log", "Iron Ingot", "Stone")),
                "后缀各不相同时应无法推断");
    }

    /**
     * 边界输入：空列表、null、空白名称、单成员、重复名称。
     */
    private static void shouldHandleDegenerateInputs() {
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(List.of()), "空列表应无法推断");
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(null), "null 应无法推断");
        GuiTestSupport.assertNull(TagDisplay.inferBaseName(List.of(" ", "")), "全部为空白名称应无法推断");
        GuiTestSupport.assertEquals("Oak Planks", TagDisplay.inferBaseName(List.of("Oak Planks")),
                "单成员标签应直接使用成员名称");
        GuiTestSupport.assertEquals("Planks", TagDisplay.inferBaseName(List.of("Oak Planks", "Oak Planks", "Spruce Planks")),
                "重复名称应先去重再推断");
    }

    /**
     * 离线环境没有绑定任何标签：成员为空、没有轮换图标、基础名称回退为标签 ID；
     * 回退时友好名称直接是标签 ID，不套「任意」前缀（实机曾出现「任意#c:bows」）。
     */
    private static void shouldReturnEmptyForUnboundTag() {
        String tagId = "todolist:not_bound_in_offline_tests";
        GuiTestSupport.assertTrue(TagDisplay.members(tagId).isEmpty(), "未绑定的标签应没有成员");
        GuiTestSupport.assertNull(TagDisplay.rotatingIcon(tagId), "未绑定的标签应没有轮换图标");
        GuiTestSupport.assertEquals("#" + tagId, TagDisplay.baseName(tagId), "无法推断名称时应回退为标签 ID");
        GuiTestSupport.assertEquals("#" + tagId, TagDisplay.friendlyName(tagId).getString(),
                "回退为标签 ID 时不应再套「任意」前缀");
        GuiTestSupport.assertTrue(TagDisplay.members("not a resource id").isEmpty(), "非法标签 ID 应安全返回空列表");
    }
}
