package com.todolist.task;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 物品变体读写兼容层。
 *
 * <p>本类（主源码树）为 1.20.1~1.20.4 的物品 NBT 形态：变体快照取 {@link ItemStack#getTag()}，
 * 目标串沿用 {@code 物品ID{SNBT}} 写法；1.20.5+（DataComponents 时代）由
 * {@code src/main-versioned/mc1205} 覆盖为组件实现，调用方保持版本无关。
 */
public final class ItemVariantSupport {
    private ItemVariantSupport() {
    }

    /**
     * 读取物品变体快照副本。
     *
     * @param stack 物品堆
     * @return 变体 NBT 副本；物品为空或没有 NBT 时返回 null
     */
    public static CompoundTag snapshot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        return tag == null || tag.isEmpty() ? null : tag.copy();
    }

    /**
     * 判断物品堆是否带有变体数据。
     *
     * @param stack 物品堆
     * @return 带变体数据时返回 true
     */
    public static boolean hasVariant(ItemStack stack) {
        return snapshot(stack) != null;
    }

    /**
     * 把物品堆格式化为规范目标串（物品 ID + 变体）；无变体时退化为裸物品 ID。
     *
     * @param stack 物品堆
     * @return 规范目标串；空物品返回空串
     */
    public static String formatTarget(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return TriggerTarget.format(itemId, snapshot(stack));
    }

    /**
     * 按物品 ID 与变体快照还原物品堆（数量 1）。
     *
     * @param itemId  物品资源 ID
     * @param variant 变体快照，可为 null
     * @return 物品堆；物品未注册时返回 null
     */
    public static ItemStack createStack(String itemId, CompoundTag variant) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(location).orElse(null);
        if (item == null || item == Items.AIR) {
            return null;
        }
        ItemStack stack = new ItemStack(item);
        if (variant != null && !variant.isEmpty()) {
            stack.setTag(variant.copy());
        }
        return stack;
    }
}
