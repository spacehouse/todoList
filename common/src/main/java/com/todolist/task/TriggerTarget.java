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
 * 触发器目标（1.20.5+ DataComponents 形态）：把目标字符串解析为「标签 / 物品 ID / 组件变体」三要素，并提供匹配判定。
 *
 * <p>语法与原版 {@code /give} 的物品参数一致（省略命名空间时补 minecraft）：
 * <ul>
 *     <li>{@code namespace:path}：裸物品 ID，任意变体均匹配；</li>
 *     <li>{@code #namespace:path}：物品标签，标签内任意成员均匹配；</li>
 *     <li>{@code namespace:path[组件=SNBT,...]}：带组件要求的变体，实际物品的组件补丁 **包含** 所写组件
 *         才匹配（组件值按 SNBT 子集匹配：复合递归、列表无序、数值按值）。</li>
 * </ul>
 * 解析在构造时完成一次并重写为规范形式（补全命名空间、组件按资源 ID 排序），使内容相同的目标字符串恒等；
 * 非法写法保留原值且永不匹配，避免存量数据被静默丢弃。
 * 本类不依赖注册表，可完全离线测试。
 *
 * <p>内部变体树使用 {@link CompoundTag} 表示「组件资源 ID → 组件值」，与实际物品快照
 * （{@code ItemVariantSupport#snapshot}）保持同一形态，子集匹配算法与 1.20.1~1.20.4 共用同一套语义。
 */
public final class TriggerTarget {
    /** 目标形式。 */
    public enum Form {
        /** 精确物品 ID（可附带组件变体要求） */
        PLAIN,
        /** 物品标签（任意成员均匹配，可附带组件变体要求） */
        TAG
    }

    /** 目标长度上限，与 H2 tasks.trigger_target 列宽一致。 */
    public static final int MAX_LENGTH = 2048;

    private final String text;
    private final Form form;
    private final String id;
    private final CompoundTag variant;
    private final boolean valid;

    /**
     * 创建目标。
     *
     * @param text    规范化后的完整目标串
     * @param form    目标形式
     * @param id      物品或标签资源 ID（不带 # 前缀）
     * @param variant 组件要求，无要求时为 null
     * @param valid   解析是否成功
     */
    private TriggerTarget(String text, Form form, String id, CompoundTag variant, boolean valid) {
        this.text = text;
        this.form = form;
        this.id = id;
        this.variant = variant;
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
        int bracket = body.indexOf('[');
        String id = bracket < 0 ? body : body.substring(0, bracket);
        if (!isValidResourceId(id)) {
            return invalid(text);
        }
        String normalizedId = ResourceLocation.tryParse(id).toString();
        Form form = tag ? Form.TAG : Form.PLAIN;
        if (bracket < 0) {
            // 1.20.5+ 物品变体使用组件语法，花括号 NBT 写法不再接受
            if (body.indexOf('{') >= 0) {
                return invalid(text);
            }
            return new TriggerTarget((tag ? "#" : "") + normalizedId, form, normalizedId, null, true);
        }
        int closing = findClosingBracket(body, bracket);
        if (closing < 0 || !body.substring(closing + 1).trim().isEmpty()) {
            return invalid(text);
        }
        CompoundTag variant = parseComponents(body.substring(bracket + 1, closing));
        if (variant == null) {
            return invalid(text);
        }
        if (variant.isEmpty()) {
            // 空方括号等同于裸 ID
            return new TriggerTarget((tag ? "#" : "") + normalizedId, form, normalizedId, null, true);
        }
        String canonical = (tag ? "#" : "") + normalizedId + formatComponents(variant);
        if (canonical.length() > MAX_LENGTH) {
            return invalid(text);
        }
        return new TriggerTarget(canonical, form, normalizedId, variant, true);
    }

    /**
     * 由物品 ID 与组件变体拼出规范目标串，供背包采样、导入等生产方使用。
     *
     * @param itemId  物品资源 ID
     * @param variant 组件变体，null 或空时退化为裸 ID
     * @return 规范目标串
     */
    public static String format(String itemId, CompoundTag variant) {
        if (itemId == null) {
            return "";
        }
        if (variant == null || variant.isEmpty()) {
            return itemId.trim();
        }
        return itemId.trim() + formatComponents(variant);
    }

    /**
     * 判断指定触发类型是否支持该目标形式：标签与组件变体仅收集、合成两类可用。
     *
     * @param type   触发类型
     * @param target 目标
     * @return 支持时返回 true
     */
    public static boolean isSupported(TaskTrigger.Type type, TriggerTarget target) {
        if (type == null || target == null) {
            return false;
        }
        boolean itemBased = type == TaskTrigger.Type.ITEM_COLLECT || type == TaskTrigger.Type.CRAFT_ITEM;
        return itemBased || (target.form == Form.PLAIN && target.variant == null);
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
     * 返回物品或标签资源 ID（标签不带 # 前缀，变体不含组件后缀）。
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
     * 判断是否带有组件变体要求（方法名沿用 1.20.1~1.20.4 的 NBT 命名，便于跨版本调用方一致）。
     *
     * @return 带变体要求时返回 true
     */
    public boolean hasNbt() {
        return variant != null;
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
     * 返回组件变体要求的副本。
     *
     * @return 变体副本；无要求时返回 null
     */
    public CompoundTag nbtCopy() {
        return variant == null ? null : variant.copy();
    }

    /**
     * 判定一次事件是否命中本目标：先比形式（标签归属或物品 ID 相等），再比组件子集。
     *
     * @param itemId        事件物品资源 ID
     * @param itemVariant   事件物品的组件变体快照，无变体时传 null
     * @param tagMembership 标签归属判定器：（标签 ID, 物品 ID）→ 是否属于该标签
     * @return 命中时返回 true
     */
    public boolean matches(String itemId, CompoundTag itemVariant, BiPredicate<String, String> tagMembership) {
        if (!valid || itemId == null || itemId.isEmpty()) {
            return false;
        }
        boolean formMatches = form == Form.TAG
                ? tagMembership != null && tagMembership.test(id, itemId)
                : id.equals(itemId);
        return formMatches && matchesNbt(itemVariant);
    }

    /**
     * 判定实际变体是否包含本目标的全部组件要求。目标无要求时恒为 true；
     * 目标有要求而实际物品没有变体数据时为 false。
     *
     * @param itemVariant 实际物品的组件变体快照，可为 null
     * @return 满足要求时返回 true
     */
    public boolean matchesNbt(CompoundTag itemVariant) {
        return variant == null || (itemVariant != null && isSubset(variant, itemVariant));
    }

    /**
     * 判断期望值是否为实际值的子集：复合按键递归，列表按元素无序匹配，
     * 数值按值比较（{@code 5} 与 {@code 5s} 等价），其余类型要求完全相等。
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
     * 找到与给定左方括号配对的右方括号，忽略引号内的括号。
     *
     * @param text  目标正文（未含 #）
     * @param start 左方括号下标
     * @return 配对右方括号下标；未闭合时返回 -1
     */
    private static int findClosingBracket(String text, int start) {
        int depth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 解析方括号内的组件列表为「组件资源 ID → 组件值」复合标签。
     *
     * @param body 方括号内部文本
     * @return 组件复合标签；语法非法时返回 null
     */
    private static CompoundTag parseComponents(String body) {
        String trimmed = body.trim();
        CompoundTag result = new CompoundTag();
        if (trimmed.isEmpty()) {
            return result;
        }
        List<String> entries = splitTopLevel(trimmed, ',');
        if (entries == null) {
            return null;
        }
        for (String entry : entries) {
            String item = entry.trim();
            if (item.isEmpty()) {
                return null;
            }
            int eq = findTopLevelEquals(item);
            if (eq <= 0 || eq >= item.length() - 1) {
                return null;
            }
            String key = item.substring(0, eq).trim();
            String valueText = item.substring(eq + 1).trim();
            if (!isValidResourceId(key)) {
                return null;
            }
            ResourceLocation keyLocation = ResourceLocation.tryParse(key);
            if (keyLocation == null) {
                return null;
            }
            Tag value = parseSnbtValue(valueText);
            if (value == null) {
                return null;
            }
            result.put(keyLocation.toString(), value);
        }
        return result;
    }

    /**
     * 按顶层逗号切分组件列表，忽略引号与花括号/方括号内部。
     *
     * @param text      文本
     * @param separator 分隔符
     * @return 切分结果；括号或引号未配平时返回 null
     */
    private static List<String> splitTopLevel(String text, char separator) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int braceDepth = 0;
        int bracketDepth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '{') {
                braceDepth++;
            } else if (c == '}') {
                braceDepth--;
                if (braceDepth < 0) {
                    return null;
                }
            } else if (c == '[') {
                bracketDepth++;
            } else if (c == ']') {
                bracketDepth--;
                if (bracketDepth < 0) {
                    return null;
                }
            } else if (c == separator && braceDepth == 0 && bracketDepth == 0) {
                parts.add(text.substring(start, i));
                start = i + 1;
            }
        }
        if (braceDepth != 0 || bracketDepth != 0 || quote != 0) {
            return null;
        }
        parts.add(text.substring(start));
        return parts;
    }

    /**
     * 找到条目中第一个顶层等号，忽略引号与括号内部。
     *
     * @param item 条目
     * @return 等号下标；不存在时返回 -1
     */
    private static int findTopLevelEquals(String item) {
        int braceDepth = 0;
        int bracketDepth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int i = 0; i < item.length(); i++) {
            char c = item.charAt(i);
            if (quote != 0) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '{') {
                braceDepth++;
            } else if (c == '}') {
                braceDepth--;
            } else if (c == '[') {
                bracketDepth++;
            } else if (c == ']') {
                bracketDepth--;
            } else if (c == '=' && braceDepth == 0 && bracketDepth == 0) {
                return i;
            }
            if (braceDepth < 0 || bracketDepth < 0) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * 解析单个 SNBT 值；语法错误或存在尾部残余时返回 null。
     *
     * @param snbt SNBT 文本
     * @return 解析结果；非法时返回 null
     */
    private static Tag parseSnbtValue(String snbt) {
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

    /**
     * 输出规范组件后缀：组件按资源 ID 字典序排列，值使用确定性 SNBT。
     *
     * @param variant 组件复合标签
     * @return 形如 {@code [a=1,b={...}]} 的后缀
     */
    private static String formatComponents(CompoundTag variant) {
        StringBuilder builder = new StringBuilder("[");
        List<String> keys = new ArrayList<>(variant.getAllKeys());
        Collections.sort(keys);
        boolean first = true;
        for (String key : keys) {
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append(key).append('=').append(canonicalSnbt(variant.get(key)));
        }
        return builder.append(']').toString();
    }

    /**
     * 输出确定性 SNBT：复合键按字典序（结果自带花括号），列表保持元素顺序，
     * 叶子取原版文本形式（字符串带引号、数值带类型后缀）。
     *
     * @param tag 标签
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
        if (colon >= 0 && text.indexOf(':', colon + 1) >= 0) {
            return false;
        }
        return ResourceLocation.tryParse(text) != null;
    }

    @Override
    public String toString() {
        return "TriggerTarget{" + form + ", id='" + id + "', valid=" + valid + ", text='" + text + "'}";
    }
}
