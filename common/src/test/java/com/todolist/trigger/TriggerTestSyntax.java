package com.todolist.trigger;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.Collections;

/**
 * 测试用触发目标语法夹具（1.20.5+ DataComponents 形态）。
 *
 * <p>与主测试源码树同名，按目标版本择一生效。
 */
public final class TriggerTestSyntax {
    private TriggerTestSyntax() {
    }

    /** 返回导入格式测试使用的药水目标原文（单引号写法，验证规范化）。 */
    public static String potionImportRaw() {
        return "minecraft:potion[potion_contents={potion:'minecraft:healing'}]";
    }

    /** 返回省略命名空间的药水目标原文。 */
    public static String potionImportShortRaw() {
        return "potion[potion_contents={potion:'minecraft:healing'}]";
    }

    /** 返回药水目标的规范写法。 */
    public static String potionCanonical() {
        return "minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"}]";
    }

    /** 返回写法错误的目标列表。 */
    public static String[] rejectedTargets() {
        return new String[]{
                "minecraft:potion[minecraft:potion_contents=]",
                "minecraft:potion[minecraft:potion_contents={potion:}]",
                "#minecraft:bad tag",
                "minecraft:Upper_Case[minecraft:custom_data={}]",
                "minecraft:potion[minecraft:custom_data={}]garbage"
        };
    }

    /** 返回带两个组件的规范变体目标。 */
    public static String variantTwoField() {
        return "minecraft:potion[minecraft:custom_name={text:\"x\"},minecraft:potion_contents={potion:\"minecraft:healing\"}]";
    }

    /** 返回组件顺序打乱但内容相同的变体目标。 */
    public static String variantTwoFieldReordered() {
        return "minecraft:potion[minecraft:potion_contents={potion:\"minecraft:healing\"},minecraft:custom_name={text:\"x\"}]";
    }

    /** 返回超过旧列宽 256 的长变体目标（规范写法）。 */
    public static String longVariantTarget() {
        String entry = "{id:\"minecraft:sharpness\",lvl:5s}";
        return "minecraft:stone[minecraft:custom_data={entries:["
                + String.join(",", Collections.nCopies(8, entry)) + "]}]";
    }

    /** 返回含嵌套方括号/引号的标题标记目标（用于 TitleMarkupParser 测试）。 */
    public static String markupNestedVariant() {
        return "minecraft:enchanted_book[minecraft:stored_enchantments={levels:{\"minecraft:sharpness\":5}}]";
    }

    /** 返回引号内含括号的标题标记目标。 */
    public static String markupQuotedVariant() {
        return "minecraft:stone[minecraft:custom_data={msg:\"a}b]c\"}]";
    }

    /** 返回大写物品 ID 的未规范化标题标记目标。 */
    public static String markupUppercaseRaw() {
        return "POTION[minecraft:custom_name={text:\"x\"}]";
    }

    /** 返回大写物品 ID 规范化后的标题标记目标。 */
    public static String markupUppercaseExpected() {
        return "minecraft:potion[minecraft:custom_name={text:\"x\"}]";
    }

    /** 返回含转义引号的未规范化标题标记目标。 */
    public static String markupEscapedRaw() {
        return "potion[minecraft:custom_name={text:\"a\\\"b\"}]";
    }

    /** 返回含转义引号的规范化标题标记目标。 */
    public static String markupEscapedExpected() {
        return "minecraft:potion[minecraft:custom_name={text:'a\"b'}]";
    }

    /**
     * 读取变体图标物品堆上的药水效果资源 ID。
     *
     * @param icon 图标物品堆
     * @return 药水效果 ID；无数据时返回 null
     */
    public static String potionEffectOf(ItemStack icon) {
        if (icon == null || icon.isEmpty()) {
            return null;
        }
        PotionContents contents = icon.get(DataComponents.POTION_CONTENTS);
        if (contents == null || contents.potion().isEmpty()) {
            return null;
        }
        return BuiltInRegistries.POTION.getKey(contents.potion().get().value()).toString();
    }
}
