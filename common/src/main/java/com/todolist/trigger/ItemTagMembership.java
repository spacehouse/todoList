package com.todolist.trigger;

import com.todolist.task.TriggerTarget;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 运行时的物品标签归属判定：判断某物品是否属于某物品标签。
 *
 * <p>匹配引擎在离线测试中注入固定关系，运行期才使用本类走注册表。
 * 本类不做缓存——标签内容会随数据包重载变化，而单次查询只是一次注册表查表与成员比对，成本可忽略。
 * 标签成员枚举与清单属于客户端展示职责，见 {@code TagDisplay}。
 */
public final class ItemTagMembership {
    private ItemTagMembership() {
    }

    /**
     * 判断物品是否属于标签。标签或物品未注册、标签未绑定成员时返回 false。
     *
     * @param tagId  标签资源 ID（不带 # 前缀）
     * @param itemId 物品资源 ID
     * @return 属于该标签时返回 true
     */
    public static boolean contains(String tagId, String itemId) {
        if (!TriggerTarget.isValidResourceId(tagId) || !TriggerTarget.isValidResourceId(itemId)) {
            return false;
        }
        ResourceLocation itemLocation = ResourceLocation.tryParse(itemId);
        ResourceLocation tagLocation = ResourceLocation.tryParse(tagId);
        if (itemLocation == null || tagLocation == null) {
            return false;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(itemLocation).orElse(null);
        if (item == null) {
            return false;
        }
        // ItemStack#is(TagKey) 内部走注册表的标签成员判定，标签未绑定时为 false
        return new ItemStack(item).is(TagKey.create(Registries.ITEM, tagLocation));
    }
}
