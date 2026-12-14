package com.todolist.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 资源 ID 与物品标签注册表访问的版本兼容入口（1.21.9~1.21.10 形态：ResourceLocation）。
 *
 * <p>1.21.11 起资源 ID 类改名为 {@code Identifier}，由 {@code v1_21_11} 覆盖目录提供同名实现，
 * 使业务代码只面向字符串 ID，无需关心底层类名差异。
 */
public final class ResourceIdCompat {
    private ResourceIdCompat() {
    }

    /**
     * 解析并规范化资源 ID（省略命名空间时补 minecraft）。
     *
     * @param raw 原始资源 ID 文本
     * @return 规范化后的资源 ID；非法时返回 null
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location == null ? null : location.toString();
    }

    /**
     * 判断文本是否为合法资源 ID。
     *
     * @param raw 原始资源 ID 文本
     * @return 合法时返回 true
     */
    public static boolean isValid(String raw) {
        return raw != null && ResourceLocation.tryParse(raw) != null;
    }

    /**
     * 读取资源 ID 的命名空间。
     *
     * @param raw 资源 ID 文本
     * @return 命名空间；非法时返回 null
     */
    public static String namespace(String raw) {
        if (raw == null) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location == null ? null : location.getNamespace();
    }

    /**
     * 读取资源 ID 的路径部分。
     *
     * @param raw 资源 ID 文本
     * @return 路径；非法时返回 null
     */
    public static String path(String raw) {
        if (raw == null) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location == null ? null : location.getPath();
    }

    /**
     * 在资源 ID 路径末尾追加后缀并重新规范化。
     *
     * @param raw    原资源 ID 文本
     * @param suffix 追加后缀
     * @return 新资源 ID；原 ID 非法时返回 null
     */
    public static String appendPath(String raw, String suffix) {
        if (raw == null) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        if (location == null) {
            return null;
        }
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), location.getPath() + suffix).toString();
    }

    /**
     * 按字符串资源 ID 查询注册表。
     *
     * @param registry 目标注册表
     * @param raw      资源 ID 文本
     * @param <T>      注册表元素类型
     * @return 注册表元素；注册表为空、ID 非法或未注册时返回 null
     */
    public static <T> T lookup(Registry<T> registry, String raw) {
        if (registry == null || raw == null) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location == null ? null : registry.getOptional(location).orElse(null);
    }

    /**
     * 判断资源 ID 是否已注册到指定注册表。
     *
     * @param registry 目标注册表
     * @param raw      资源 ID 文本
     * @param <T>      注册表元素类型
     * @return 已注册时返回 true
     */
    public static <T> boolean contains(Registry<T> registry, String raw) {
        if (registry == null || raw == null) {
            return false;
        }
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location != null && registry.containsKey(location);
    }

    /**
     * 读取注册表元素的资源 ID 文本。
     *
     * @param registry 目标注册表
     * @param value    注册表元素
     * @param <T>      注册表元素类型
     * @return 资源 ID 文本；无键时返回 null
     */
    public static <T> String registryKey(Registry<T> registry, T value) {
        if (registry == null || value == null) {
            return null;
        }
        ResourceLocation location = registry.getKey(value);
        return location == null ? null : location.toString();
    }

    /**
     * 取得物品标签当前绑定的成员集（对象身份随数据包重载变化，可用于缓存失效判定）。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 标签成员集；标签 ID 非法时返回空集合
     */
    public static Iterable<Holder<Item>> itemTagHolders(String tagId) {
        if (tagId == null) {
            return List.of();
        }
        ResourceLocation location = ResourceLocation.tryParse(tagId);
        if (location == null) {
            return List.of();
        }
        TagKey<Item> tagKey = TagKey.create(Registries.ITEM, location);
        return BuiltInRegistries.ITEM.getTagOrEmpty(tagKey);
    }

    /**
     * 列出全部已绑定的物品标签资源 ID（按字典序）。
     *
     * @return 标签 ID 列表
     */
    public static List<String> allItemTagIds() {
        List<String> ids = new ArrayList<>();
        BuiltInRegistries.ITEM.getTags().forEach(named -> ids.add(named.key().location().toString()));
        ids.sort(String::compareTo);
        return ids;
    }

    /**
     * 判断物品是否属于指定物品标签。
     *
     * @param tagId  标签资源 ID（不带 # 前缀）
     * @param itemId 物品资源 ID
     * @return 属于该标签时返回 true
     */
    public static boolean itemInTag(String tagId, String itemId) {
        if (tagId == null || itemId == null) {
            return false;
        }
        ResourceLocation tagLocation = ResourceLocation.tryParse(tagId);
        Item item = lookup(BuiltInRegistries.ITEM, itemId);
        if (tagLocation == null || item == null) {
            return false;
        }
        return new ItemStack(item).is(TagKey.create(Registries.ITEM, tagLocation));
    }
}
