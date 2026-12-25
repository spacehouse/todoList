package com.todolist.task;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import com.todolist.compat.ResourceIdCompat;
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
        return snapshot(stack, null);
    }

    /**
     * 读取物品变体快照副本（带注册表上下文，兼容动态注册表组件如附魔）。
     *
     * @param stack  物品堆
     * @param access 注册表访问；为 null 时退化为纯 NbtOps（仅支持静态注册表组件）
     * @return 变体 NBT 副本；物品为空或没有非默认组件时返回 null
     */
    public static CompoundTag snapshot(ItemStack stack, RegistryAccess access) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch == null || patch.isEmpty()) {
            return null;
        }
        DynamicOps<Tag> ops = access == null ? NbtOps.INSTANCE : access.createSerializationContext(NbtOps.INSTANCE);
        DataResult<Tag> encoded = DataComponentPatch.CODEC.encodeStart(ops, patch);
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
     * 判断物品堆是否带有变体数据（带注册表上下文）。
     *
     * @param stack  物品堆
     * @param access 注册表访问
     * @return 带变体数据时返回 true
     */
    public static boolean hasVariant(ItemStack stack, RegistryAccess access) {
        return snapshot(stack, access) != null;
    }

    /**
     * 把物品堆格式化为规范目标串（物品 ID + 组件变体）；无变体时退化为裸物品 ID。
     *
     * @param stack 物品堆
     * @return 规范目标串；空物品返回空串
     */
    public static String formatTarget(ItemStack stack) {
        return formatTarget(stack, null);
    }

    /**
     * 把物品堆格式化为规范目标串（带注册表上下文）。
     *
     * @param stack  物品堆
     * @param access 注册表访问
     * @return 规范目标串；空物品返回空串
     */
    public static String formatTarget(ItemStack stack, RegistryAccess access) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return TriggerTarget.format(itemId, snapshot(stack, access));
    }

    /**
     * 按物品 ID 与变体快照还原物品堆（数量 1）。
     *
     * @param itemId  物品资源 ID
     * @param variant 组件补丁 NBT，可为 null
     * @return 物品堆；物品未注册或组件补丁非法时返回 null
     */
    public static ItemStack createStack(String itemId, CompoundTag variant) {
        return createStack(itemId, variant, null);
    }

    /**
     * 按物品 ID 与变体快照还原物品堆（带注册表上下文）。
     *
     * @param itemId  物品资源 ID
     * @param variant 组件补丁 NBT，可为 null
     * @param access  注册表访问
     * @return 物品堆；物品未注册或组件补丁非法时返回 null
     */
    public static ItemStack createStack(String itemId, CompoundTag variant, RegistryAccess access) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        Item item = ResourceIdCompat.lookup(BuiltInRegistries.ITEM, itemId);
        if (item == null || item == Items.AIR) {
            return null;
        }
        ItemStack stack = new ItemStack(item);
        if (variant != null && !variant.isEmpty()) {
            DynamicOps<Tag> ops = access == null ? NbtOps.INSTANCE : access.createSerializationContext(NbtOps.INSTANCE);
            DataResult<DataComponentPatch> decoded = DataComponentPatch.CODEC.parse(ops, variant);
            DataComponentPatch patch = decoded.result().orElse(null);
            if (patch == null) {
                return null;
            }
            stack.applyComponents(patch);
        }
        return stack;
    }
}
