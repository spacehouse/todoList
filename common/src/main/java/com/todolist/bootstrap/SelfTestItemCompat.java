package com.todolist.bootstrap;

import com.todolist.task.ItemVariantSupport;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * selftest 用的物品与变体目标构造辅助（1.20.1~1.20.4 物品 NBT 形态）。
 *
 * <p>1.20.5+（DataComponents 时代）由 {@code src/main-versioned/mc1205} 覆盖为组件实现，
 * {@link SelfTestSupport} 与测试保持版本无关。变体目标串统一从实际物品堆经
 * {@link ItemVariantSupport#formatTarget(ItemStack)} 生成，确保目标写法与匹配引擎同源。
 */
public final class SelfTestItemCompat {
    private SelfTestItemCompat() {
    }

    /**
     * 构造一瓶指定效果的药水。
     *
     * @param effect 药水效果资源 ID
     * @param count  数量
     * @return 药水物品堆
     */
    public static ItemStack potion(String effect, int count) {
        ItemStack stack = new ItemStack(Items.POTION, count);
        stack.getOrCreateTag().putString("Potion", effect);
        return stack;
    }

    /**
     * 构造一本带若干附魔的附魔书。
     *
     * @param enchantments 交替的「附魔资源 ID（字符串）、等级（整数）」序列
     * @return 附魔书物品堆
     */
    public static ItemStack enchantedBook(Object... enchantments) {
        ListTag stored = new ListTag();
        for (int i = 0; i + 1 < enchantments.length; i += 2) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", String.valueOf(enchantments[i]));
            entry.putShort("lvl", ((Number) enchantments[i + 1]).shortValue());
            stored.add(entry);
        }
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        stack.getOrCreateTag().put("StoredEnchantments", stored);
        return stack;
    }

    /**
     * 构造一个内部装有指定物品的潜影盒。
     *
     * @param itemId 内部物品资源 ID
     * @param count  内部物品数量
     * @return 潜影盒物品堆
     */
    public static ItemStack shulkerBoxContaining(String itemId, int count) {
        CompoundTag slot = new CompoundTag();
        slot.putByte("Slot", (byte) 0);
        slot.putString("id", itemId);
        slot.putByte("Count", (byte) count);
        ListTag items = new ListTag();
        items.add(slot);
        CompoundTag blockEntity = new CompoundTag();
        blockEntity.put("Items", items);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.getOrCreateTag().put("BlockEntityTag", blockEntity);
        return box;
    }

    /**
     * 构造一个内部装有指定物品堆（可带 NBT 变体）的潜影盒。
     *
     * @param contents 内部物品堆
     * @return 潜影盒物品堆
     */
    public static ItemStack shulkerBoxWithItems(ItemStack... contents) {
        ListTag items = new ListTag();
        if (contents != null) {
            int slot = 0;
            for (ItemStack stack : contents) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) slot++);
                entry.putString("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                entry.putByte("Count", (byte) stack.getCount());
                if (stack.getTag() != null) {
                    entry.put("tag", stack.getTag().copy());
                }
                items.add(entry);
            }
        }
        CompoundTag blockEntity = new CompoundTag();
        blockEntity.put("Items", items);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.getOrCreateTag().put("BlockEntityTag", blockEntity);
        return box;
    }

    /**
     * 返回治疗药水的规范变体目标串。
     *
     * @return 变体目标串
     */
    public static String healingPotionTarget() {
        return ItemVariantSupport.formatTarget(potion("minecraft:healing", 1));
    }

    /**
     * 返回「锋利 V」附魔书的规范变体目标串。
     *
     * @return 变体目标串
     */
    public static String sharpnessBookTarget() {
        return ItemVariantSupport.formatTarget(enchantedBook("minecraft:sharpness", 5));
    }
}
