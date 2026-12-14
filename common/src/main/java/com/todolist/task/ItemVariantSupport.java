package com.todolist.task;

import com.mojang.serialization.DataResult;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 物品变体读写兼容层（1.20.5+ DataComponents 形态）。
 *
 * <p>变体以 {@link DataComponentPatch} 的 NBT 编码表示：键为组件资源 ID，值为组件数据。
 * 目标串沿用 {@code 物品ID[组件=SNBT,...]} 写法；1.20.1~1.20.4 的 NBT 形态由主源码树提供。
 */
public final class ItemVariantSupport {
    private ItemVariantSupport() {
    }

    /**
     * 读取物品变体快照副本（非默认组件补丁的 NBT 编码）。
     *
     * @param stack 物品堆
     * @return 变体 NBT 副本；物品为空或没有非默认组件时返回 null
     */
    public static CompoundTag snapshot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch == null || patch.isEmpty()) {
            return null;
        }
        DataResult<Tag> encoded = DataComponentPatch.CODEC.encodeStart(NbtOps.INSTANCE, patch);
        Tag tag = encoded.result().orElse(null);
        if (!(tag instanceof CompoundTag compound) || compound.isEmpty()) {
            return null;
        }
        return compound.copy();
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
     * 把物品堆格式化为规范目标串（物品 ID + 组件变体）；无变体时退化为裸物品 ID。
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
     * @param variant 组件补丁 NBT，可为 null
     * @return 物品堆；物品未注册或组件补丁非法时返回 null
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
            DataResult<DataComponentPatch> decoded = DataComponentPatch.CODEC.parse(NbtOps.INSTANCE, variant);
            DataComponentPatch patch = decoded.result().orElse(null);
            if (patch == null) {
                return null;
            }
            stack.applyComponents(patch);
        }
        return stack;
    }
}
