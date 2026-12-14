package com.todolist.task;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.util.ArrayList;
import java.util.List;

/**
 * 触发器目标匹配用 NBT 兼容工具：屏蔽 1.21.1~1.21.8 间 CompoundTag / NumericTag / TagParser 的 API 变动。
 *
 * <p>主源码树为 1.21.1~1.21.4 形态；1.21.5+ 的形态由 {@code v1_21_5} / {@code v1_21_6} 覆盖目录提供。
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
        return new ArrayList<>(tag.getAllKeys());
    }

    /**
     * 读取数值标签的 long 值。
     *
     * @param tag 数值标签
     * @return long 值
     */
    static long asLong(NumericTag tag) {
        return tag.getAsLong();
    }

    /**
     * 读取数值标签的 double 值。
     *
     * @param tag 数值标签
     * @return double 值
     */
    static double asDouble(NumericTag tag) {
        return tag.getAsDouble();
    }

    /**
     * 解析单个 SNBT 值；语法错误或存在尾部残余时返回 null。
     *
     * @param snbt SNBT 文本
     * @return 解析结果；非法时返回 null
     */
    static Tag parseSnbtValue(String snbt) {
        try {
            StringReader reader = new StringReader("{v:" + snbt + "}");
            CompoundTag wrapper = new TagParser(reader).readStruct();
            if (wrapper == null || reader.canRead() || !wrapper.contains("v")) {
                return null;
            }
            return wrapper.get("v");
        } catch (CommandSyntaxException | RuntimeException exception) {
            return null;
        }
    }
}
