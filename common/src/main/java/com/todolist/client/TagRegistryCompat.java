package com.todolist.client;

import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 物品标签清单的版本兼容入口（1.21.1 形态：Registry#getTagNames 返回标签键流）。
 */
final class TagRegistryCompat {
    private TagRegistryCompat() {
    }

    /**
     * 返回全部已绑定物品标签的资源 ID（按字典序）。
     *
     * @return 标签 ID 列表
     */
    static List<String> allTagIds() {
        List<String> ids = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagNames().forEach(tag -> ids.add(tag.location().toString()));
        ids.sort(String::compareTo);
        return ids;
    }
}
