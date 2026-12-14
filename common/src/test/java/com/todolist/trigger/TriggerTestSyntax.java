package com.todolist.trigger;

import net.minecraft.world.item.ItemStack;

import java.util.Collections;

/**
 * 测试用触发目标语法夹具（1.20.1~1.20.4 物品 NBT 形态）。
 *
 * <p>1.20.5+ 的 DataComponents 语法由 {@code src/test-versioned/mc1205} 同名类覆盖，
 * 使各测试类只关心断言而不绑定某一代的变体写法。
 */
public final class TriggerTestSyntax {
    private TriggerTestSyntax() {
    }

    /** 返回导入格式测试使用的药水目标原文（单引号写法，验证规范化）。 */
    public static String potionImportRaw() {
        return "minecraft:potion{Potion:'minecraft:healing'}";
    }

    /** 返回省略命名空间的药水目标原文。 */
    public static String potionImportShortRaw() {
        return "potion{Potion:'minecraft:healing'}";
    }

    /** 返回药水目标的规范写法。 */
    public static String potionCanonical() {
        return "minecraft:potion{Potion:\"minecraft:healing\"}";
    }

    /** 返回写法错误的目标列表。 */
    public static String[] rejectedTargets() {
        return new String[]{
                "minecraft:potion{Potion:}",
                "minecraft:potion{}garbage",
                "#minecraft:bad tag",
                "minecraft:Upper_Case{Potion:1}"
        };
    }

    /** 返回带两个字段的规范变体目标。 */
    public static String variantTwoField() {
        return "minecraft:potion{Potion:\"minecraft:healing\",display:{Name:\"x\"}}";
    }

    /** 返回字段顺序打乱但内容相同的变体目标。 */
    public static String variantTwoFieldReordered() {
        return "minecraft:potion{display:{Name:\"x\"},Potion:\"minecraft:healing\"}";
    }

    /** 返回超过旧列宽 256 的长变体目标（规范写法）。 */
    public static String longVariantTarget() {
        String enchantment = "{id:\"minecraft:sharpness\",lvl:5s}";
        return "minecraft:enchanted_book{StoredEnchantments:["
                + String.join(",", Collections.nCopies(8, enchantment)) + "]}";
    }

    /** 返回含嵌套括号/引号的标题标记目标（用于 TitleMarkupParser 测试）。 */
    public static String markupNestedVariant() {
        return "minecraft:enchanted_book{StoredEnchantments:[{id:\"minecraft:sharpness\",lvl:5s}]}";
    }

    /** 返回引号内含括号的标题标记目标。 */
    public static String markupQuotedVariant() {
        return "minecraft:stone{display:{Name:\"a}b]c\"}}";
    }

    /** 返回大写物品 ID 的未规范化标题标记目标。 */
    public static String markupUppercaseRaw() {
        return "POTION{Potion:\"minecraft:Healing\"}";
    }

    /** 返回大写物品 ID 规范化后的标题标记目标。 */
    public static String markupUppercaseExpected() {
        return "minecraft:potion{Potion:\"minecraft:Healing\"}";
    }

    /** 返回含转义引号的未规范化标题标记目标。 */
    public static String markupEscapedRaw() {
        return "potion{Potion:\"a\\\"b\"}";
    }

    /** 返回含转义引号的规范化标题标记目标。 */
    public static String markupEscapedExpected() {
        return "minecraft:potion{Potion:'a\"b'}";
    }

    /**
     * 读取变体图标物品堆上的药水效果资源 ID。
     *
     * @param icon 图标物品堆
     * @return 药水效果 ID；无数据时返回 null
     */
    public static String potionEffectOf(ItemStack icon) {
        if (icon == null || icon.isEmpty() || icon.getTag() == null) {
            return null;
        }
        return icon.getTag().getString("Potion");
    }
}
