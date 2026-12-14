package com.todolist.bootstrap;

import com.todolist.task.ItemVariantSupport;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * selftest 用的物品与变体目标构造辅助（1.21+ DataComponents 形态）。
 *
 * <p>药水效果、附魔与容器内容分别写入对应 DataComponents 组件；1.21 起附魔为数据驱动注册表，
 * 附魔书构造需要传入服务端以取得注册表访问。变体目标串统一从实际物品堆经
 * {@link ItemVariantSupport#formatTarget(ItemStack)} 生成，与组件匹配引擎保持同一套规范写法。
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
        ResourceLocation location = ResourceLocation.tryParse(effect);
        Potion potion = location == null
                ? null : BuiltInRegistries.POTION.getOptional(location).orElse(null);
        Holder<Potion> holder = potion == null ? null : BuiltInRegistries.POTION.wrapAsHolder(potion);
        if (holder != null) {
            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(holder));
        }
        return stack;
    }


    /**
     * 取得数据驱动附魔注册表（1.21.1~1.21.8 通用：遍历 RegistryAccess#registries 按 key 匹配）。
     *
     * @param server 服务端
     * @return 附魔注册表；不可用时返回 null
     */
    @SuppressWarnings("unchecked")
    private static Registry<Enchantment> enchantmentRegistry(MinecraftServer server) {
        if (server == null) {
            return null;
        }
        return server.registryAccess().registries()
                .filter(entry -> Registries.ENCHANTMENT.equals(entry.key()))
                .map(entry -> (Registry<Enchantment>) entry.value())
                .findFirst().orElse(null);
    }

    /**
     * 构造一本带若干附魔的附魔书。
     *
     * @param server       服务端（用于访问数据驱动附魔注册表）
     * @param enchantments 交替的「附魔资源 ID（字符串）、等级（整数）」序列
     * @return 附魔书物品堆
     */
    public static ItemStack enchantedBook(MinecraftServer server, Object... enchantments) {
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        Registry<Enchantment> registry = enchantmentRegistry(server);
        for (int i = 0; i + 1 < enchantments.length; i += 2) {
            ResourceLocation location = ResourceLocation.tryParse(String.valueOf(enchantments[i]));
            Enchantment enchantment = location == null || registry == null
                    ? null : registry.getOptional(location).orElse(null);
            Holder<Enchantment> holder = enchantment == null ? null : registry.wrapAsHolder(enchantment);
            if (holder != null) {
                mutable.set(holder, ((Number) enchantments[i + 1]).intValue());
            }
        }
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        stack.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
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
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        Item item = location == null ? null : BuiltInRegistries.ITEM.getOptional(location).orElse(null);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        if (item != null) {
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(item, count))));
        }
        return box;
    }

    /**
     * 构造一个内部装有指定物品堆（可带组件变体）的潜影盒。
     *
     * @param contents 内部物品堆
     * @return 潜影盒物品堆
     */
    public static ItemStack shulkerBoxWithItems(ItemStack... contents) {
        List<ItemStack> items = new ArrayList<>();
        if (contents != null) {
            for (ItemStack stack : contents) {
                if (stack != null && !stack.isEmpty()) {
                    items.add(stack.copy());
                }
            }
        }
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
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
     * @param server 服务端（用于访问数据驱动附魔注册表）
     * @return 变体目标串
     */
    public static String sharpnessBookTarget(MinecraftServer server) {
        return ItemVariantSupport.formatTarget(enchantedBook(server, "minecraft:sharpness", 5));
    }
}
