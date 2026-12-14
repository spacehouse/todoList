package com.todolist.task;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.util.ArrayList;
import java.util.List;

/**
 * 触发器目标匹配用 NBT 兼容工具（1.21.5+ 形态：CompoundTag#keySet、NumericTag#longValue/doubleValue、
 * TagParser#parseCompoundFully，适用于 1.21.9~1.21.11）。
 */
final class NbtCompat {
    private NbtCompat() {
    }

    /**
     * 返回复合标签的全部键列表。
     *
     * @param tag 复合标签
     * @return 键列表
     */
    static List<String> keys(CompoundTag tag) {
        return new ArrayList<>(tag.keySet());
    }

    /**
     * 读取数值标签的 long 值。
     *
     * @param tag 数值标签
     * @return long 值
     */
    static long asLong(NumericTag tag) {
        return tag.longValue();
    }

    /**
     * 读取数值标签的 double 值。
     *
     * @param tag 数值标签
     * @return double 值
     */
    static double asDouble(NumericTag tag) {
        return tag.doubleValue();
    }

    /**
     * 解析单个 SNBT 值；语法错误或存在尾部残余时返回 null。
     *
     * @param snbt SNBT 文本
     * @return 解析结果；非法时返回 null
     */
    static Tag parseSnbtValue(String snbt) {
        try {
            CompoundTag wrapper = TagParser.parseCompoundFully("{v:" + snbt + "}");
            if (wrapper == null || !wrapper.contains("v")) {
                return null;
            }
            return wrapper.get("v");
        } catch (CommandSyntaxException | RuntimeException exception) {
            return null;
        }
    }
}
