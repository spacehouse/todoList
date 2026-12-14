package com.todolist.client;

import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 物品标签清单的版本兼容入口（1.21.2+ 形态：Registry#getTags 返回命名标签集流）。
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
        BuiltInRegistries.ITEM.getTags().forEach(named -> ids.add(named.key().location().toString()));
        ids.sort(String::compareTo);
        return ids;
    }
}
