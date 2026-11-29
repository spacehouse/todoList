package com.todolist.task;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * 触发器目标：把目标字符串解析为「标签 / 物品 ID / NBT 子集」三要素，并提供匹配判定。
 *
 * <p>语法与原版 {@code /give} 的物品参数一致（省略命名空间时补 minecraft）：
 * <ul>
 *     <li>{@code namespace:path}：裸物品 ID，任意变体均匹配；</li>
 *     <li>{@code #namespace:path}：物品标签，标签内任意成员均匹配；</li>
 *     <li>{@code namespace:path{nbt}}：带 NBT 的变体，实际物品 NBT **包含**所写条目才匹配
 *         （列表按元素无序匹配，数值按值比较）。</li>
 * </ul>
 * 解析在构造时完成一次并重写为规范形式（补全命名空间、NBT 键按字典序输出），使内容相同的目标字符串恒等；
 * 非法写法保留原值且永不匹配，避免存量数据被静默丢弃。
 * 本类不依赖注册表，可完全离线测试。
 */
public final class TriggerTarget {
    /** 目标形式。 */
    public enum Form {
        /** 精确物品 ID（可附带 NBT 子集要求） */
        PLAIN,
        /** 物品标签（任意成员均匹配，可附带 NBT 子集要求） */
        TAG
    }

    /** 目标长度上限，与 H2 tasks.trigger_target 列宽一致。 */
    public static final int MAX_LENGTH = 2048;

    private final String text;
    private final Form form;
    private final String id;
    private final CompoundTag nbt;
    private final boolean valid;

    /**
     * 创建目标。
     *
     * @param text  规范化后的完整目标串
     * @param form  目标形式
     * @param id    物品或标签资源 ID（不带 # 前缀）
     * @param nbt   NBT 子集要求，无要求时为 null
     * @param valid 解析是否成功
     */
    private TriggerTarget(String text, Form form, String id, CompoundTag nbt, boolean valid) {
        this.text = text;
        this.form = form;
        this.id = id;
        this.nbt = nbt;
        this.valid = valid;
    }

    /**
     * 解析目标字符串。为 null 或空白时返回空目标（不合法、不匹配）。
     *
     * @param raw 目标原文
     * @return 解析结果
     */
    public static TriggerTarget parse(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return new TriggerTarget("", Form.PLAIN, "", null, false);
        }
        if (text.length() > MAX_LENGTH) {
            return invalid(text);
        }
        boolean tag = text.charAt(0) == '#';
        String body = tag ? text.substring(1) : text;
        int brace = body.indexOf('{');
        String id = brace < 0 ? body : body.substring(0, brace);
        if (!isValidResourceId(id)) {
            return invalid(text);
        }
        // 与 /give 一致：省略命名空间时补默认命名空间（已校验合法，这里必定解析成功）
        String normalizedId = ResourceLocation.tryParse(id).toString();
        Form form = tag ? Form.TAG : Form.PLAIN;
        if (brace < 0) {
            return new TriggerTarget((tag ? "#" : "") + normalizedId, form, normalizedId, null, true);
        }
        CompoundTag nbt = parseNbt(body.substring(brace));
        if (nbt == null) {
            return invalid(text);
        }
        if (nbt.isEmpty()) {
            // 空花括号等同于裸 ID
            return new TriggerTarget((tag ? "#" : "") + normalizedId, form, normalizedId, null, true);
        }
        String canonical = (tag ? "#" : "") + normalizedId + canonicalSnbt(nbt);
        if (canonical.length() > MAX_LENGTH) {
            return invalid(text);
        }
        return new TriggerTarget(canonical, form, normalizedId, nbt, true);
    }

    /**
     * 由物品 ID 与 NBT 拼出规范目标串，供背包采样、导入等生产方使用。
     *
     * @param itemId 物品资源 ID
     * @param nbt    NBT 子集，null 或空时退化为裸 ID
     * @return 规范目标串
     */
    public static String format(String itemId, CompoundTag nbt) {
        if (nbt == null || nbt.isEmpty()) {
            return itemId == null ? "" : itemId.trim();
        }
        return itemId.trim() + canonicalSnbt(nbt);
    }

    /**
     * 判断指定触发类型是否支持该目标形式：标签与 NBT 子集仅收集、合成两类可用。
     *
     * @param type 触发类型
     * @param target 目标
     * @return 支持时返回 true
     */
    public static boolean isSupported(TaskTrigger.Type type, TriggerTarget target) {
        if (type == null || target == null) {
            return false;
        }
        boolean itemBased = type == TaskTrigger.Type.ITEM_COLLECT || type == TaskTrigger.Type.CRAFT_ITEM;
        return itemBased || (target.form == Form.PLAIN && target.nbt == null);
    }

    /**
     * 返回规范化后的完整目标串（即 {@link TaskTrigger#getTarget()} 的值）。
     *
     * @return 目标串；解析失败时为去空白后的原文
     */
    public String text() {
        return text;
    }

    /**
     * 返回目标形式。
     *
     * @return 目标形式
     */
    public Form form() {
        return form;
    }

    /**
     * 返回物品或标签资源 ID（标签不带 # 前缀，变体不含 NBT）。
     *
     * @return 资源 ID
     */
    public String id() {
        return id;
    }

    /**
     * 判断是否为标签目标。
     *
     * @return 标签目标返回 true
     */
    public boolean isTag() {
        return form == Form.TAG;
    }

    /**
     * 判断是否带有 NBT 子集要求。
     *
     * @return 带要求时返回 true
     */
    public boolean hasNbt() {
        return nbt != null;
    }

    /**
     * 判断目标是否解析成功。
     *
     * @return 解析成功时返回 true
     */
    public boolean isValid() {
        return valid;
    }

    /**
     * 返回 NBT 子集要求的副本。
     *
     * @return NBT 副本；无要求时返回 null
     */
    public CompoundTag nbtCopy() {
        return nbt == null ? null : nbt.copy();
    }

    /**
     * 判定一次事件是否命中本目标：先比形式（标签归属或物品 ID 相等），再比 NBT 子集。
     *
     * @param itemId        事件物品资源 ID
     * @param itemNbt       事件物品 NBT，无 NBT 时传 null
     * @param tagMembership 标签归属判定器：（标签 ID, 物品 ID）→ 是否属于该标签
     * @return 命中时返回 true
     */
    public boolean matches(String itemId, CompoundTag itemNbt, BiPredicate<String, String> tagMembership) {
        if (!valid || itemId == null || itemId.isEmpty()) {
            return false;
        }
        boolean formMatches = form == Form.TAG
                ? tagMembership != null && tagMembership.test(id, itemId)
                : id.equals(itemId);
        return formMatches && matchesNbt(itemNbt);
    }

    /**
     * 判定实际 NBT 是否包含本目标的全部要求。目标无要求时恒为 true；
     * 目标有要求而实际物品没有 NBT 时为 false。
     *
     * @param itemNbt 实际物品 NBT，可为 null
     * @return 满足要求时返回 true
     */
    public boolean matchesNbt(CompoundTag itemNbt) {
        return nbt == null || (itemNbt != null && isSubset(nbt, itemNbt));
    }

    /**
     * 判断期望 NBT 是否为实际 NBT 的子集：复合按键递归，列表按元素无序匹配，
     * 数值按值比较（{@code 5} 与 {@code 5s} 等价），数组要求完全相等。
     *
     * @param expected 期望值
     * @param actual   实际值
     * @return 是子集时返回 true
     */
    static boolean isSubset(Tag expected, Tag actual) {
        if (expected instanceof NumericTag expectedNumber && actual instanceof NumericTag actualNumber) {
            return numbersEqual(expectedNumber, actualNumber);
        }
        if (expected instanceof CompoundTag expectedCompound) {
            return actual instanceof CompoundTag actualCompound && isSubset(expectedCompound, actualCompound);
        }
        if (expected instanceof ListTag expectedList) {
            return actual instanceof ListTag actualList && isSubset(expectedList, actualList);
        }
        // 其余类型（字符串、数组等）要求完全相等
        return expected.equals(actual);
    }

    /**
     * 判定期望复合是否为实际复合的子集：期望的每个键在实际中存在且值为子集。
     *
     * @param expected 期望复合
     * @param actual   实际复合
     * @return 是子集时返回 true
     */
    private static boolean isSubset(CompoundTag expected, CompoundTag actual) {
        for (String key : expected.getAllKeys()) {
            if (!actual.contains(key) || !isSubset(expected.get(key), actual.get(key))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判定期望列表是否为实际列表的子集：期望的每个元素都能在实际列表中找到一个匹配元素。
     *
     * @param expected 期望列表
     * @param actual   实际列表
     * @return 是子集时返回 true
     */
    private static boolean isSubset(ListTag expected, ListTag actual) {
        for (Tag expectedElement : expected) {
            boolean found = false;
            for (Tag actualElement : actual) {
                if (isSubset(expectedElement, actualElement)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * 按值比较两个数值标签：双方均为整数类型时按 long 比较，否则按 double 比较。
     *
     * @param left  期望数值
     * @param right 实际数值
     * @return 数值相等时返回 true
     */
    private static boolean numbersEqual(NumericTag left, NumericTag right) {
        boolean leftIntegral = left.getId() != Tag.TAG_FLOAT && left.getId() != Tag.TAG_DOUBLE;
        boolean rightIntegral = right.getId() != Tag.TAG_FLOAT && right.getId() != Tag.TAG_DOUBLE;
        return leftIntegral && rightIntegral
                ? left.getAsLong() == right.getAsLong()
                : left.getAsDouble() == right.getAsDouble();
    }

    /**
     * 解析 SNBT 文本为复合标签；语法错误或存在尾部残余时返回 null。
     *
     * @param snbt 以 { 开头的 SNBT 文本
     * @return 解析结果；非法时返回 null
     */
    private static CompoundTag parseNbt(String snbt) {
        try {
            StringReader reader = new StringReader(snbt);
            CompoundTag nbt = new TagParser(reader).readStruct();
            if (nbt == null || reader.canRead()) {
                return null;
            }
            return nbt;
        } catch (CommandSyntaxException exception) {
            return null;
        }
    }

    /**
     * 输出确定性 SNBT：复合键按字典序（结果自带花括号），列表保持元素顺序，
     * 叶子取原版文本形式（字符串带引号、数值带类型后缀，与 /give 写法一致）。
     *
     * @param tag NBT 标签
     * @return 规范 SNBT 文本
     */
    static String canonicalSnbt(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            StringBuilder builder = new StringBuilder("{");
            List<String> keys = new ArrayList<>(compound.getAllKeys());
            Collections.sort(keys);
            boolean first = true;
            for (String key : keys) {
                if (!first) {
                    builder.append(',');
                }
                first = false;
                builder.append(quoteKey(key)).append(':').append(canonicalSnbt(compound.get(key)));
            }
            return builder.append('}').toString();
        }
        if (tag instanceof ListTag list) {
            StringBuilder builder = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(canonicalSnbt(list.get(i)));
            }
            return builder.append(']').toString();
        }
        // 不能用 getAsString()：StringTag 的 getAsString() 返回不带引号的纯值，无法再被解析
        return tag.toString();
    }

    /**
     * 为复合键生成 SNBT 文本：仅含安全字符时直接输出，否则按原版规则加引号与转义。
     *
     * @param key 键名
     * @return SNBT 键文本
     */
    private static String quoteKey(String key) {
        boolean simple = !key.isEmpty();
        for (int i = 0; i < key.length() && simple; i++) {
            char c = key.charAt(i);
            simple = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '_' || c == '-' || c == '.' || c == '+';
        }
        if (simple) {
            return key;
        }
        StringBuilder builder = new StringBuilder("\"");
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '"' || c == '\\') {
                builder.append('\\');
            }
            builder.append(c);
        }
        return builder.append('"').toString();
    }

    /**
     * 创建非法目标：保留原文，永不匹配。
     *
     * @param text 去空白后的原文
     * @return 非法目标
     */
    private static TriggerTarget invalid(String text) {
        return new TriggerTarget(text, Form.PLAIN, "", null, false);
    }

    /**
     * 判断文本是否为合法资源 ID。
     *
     * <p>与 /give 一致：允许省略命名空间（视为 minecraft），但显式写出的命名空间与路径都必须非空，
     * 且只含合法字符（小写字母、数字与有限符号）。判定只返回布尔值，方便对任意外部输入做入口校验。
     *
     * @param text 待检文本
     * @return 合法时返回 true
     */
    public static boolean isValidResourceId(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        int colon = text.indexOf(':');
        if (colon == 0 || colon == text.length() - 1) {
            return false;
        }
        return ResourceLocation.isValidResourceLocation(text);
    }

    @Override
    public String toString() {
        return "TriggerTarget{" + form + ", id='" + id + "', valid=" + valid + ", text='" + text + "'}";
    }
}
