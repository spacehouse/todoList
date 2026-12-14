package com.todolist.task;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务标题内联标记解析器。
 *
 * <p>标记语法为 {@code [item:目标]}，目标写法与触发器目标一致（见 {@link TriggerTarget}）：
 * <ul>
 *     <li>{@code [item:命名空间:路径]}：物品，例如 {@code [item:minecraft:iron_ingot]}；</li>
 *     <li>{@code [item:#命名空间:路径]}：物品标签，图标在成员间轮换，例如 {@code [item:#minecraft:planks]}；</li>
 *     <li>{@code [item:命名空间:路径{nbt}]}：1.20.1~1.20.4 的带 NBT 变体，例如
 *         {@code [item:minecraft:potion{Potion:"minecraft:healing"}]}；</li>
 *     <li>{@code [item:命名空间:路径[...]]}：1.20.5+ 的带组件变体，例如
 *         {@code [item:minecraft:potion[minecraft:potion_contents={potion:"minecraft:healing"}]]}。</li>
 * </ul>
 * 解析输出分段列表，供各渲染层按段排版（文本 / 图标+名称）。
 *
 * 规则：
 * - 非法标记（未闭合、目标写法错误、超过长度上限）按普通文本原样保留；
 * - 省略命名空间时自动补默认命名空间 minecraft；
 * - 物品 / 标签 ID 大写输入宽松归一为小写，变体部分保持原样；
 * - 变体后缀里可以出现 {@code ]}（如 SNBT 列表、组件语法方括号），标记结束符按括号配平与引号感知确定；
 * - 本类零平台依赖，物品名称与图标的解析由调用方注入。
 */
public final class TitleMarkupParser {
    /** 标记前缀。 */
    private static final String ITEM_PREFIX = "[item:";
    /** 标记结束符。 */
    private static final char MARKUP_END = ']';
    /** 无命名空间时补齐的默认命名空间。 */
    private static final String DEFAULT_NAMESPACE = "minecraft";
    /** 目标最大长度，与 H2 trigger_target 列宽保持一致。 */
    private static final int MAX_ITEM_ID_LENGTH = TriggerTarget.MAX_LENGTH;

    private TitleMarkupParser() {
    }

    /**
     * 解析标题为分段列表。
     *
     * @param title 标题原文
     * @return 分段列表，空标题返回空列表
     */
    public static List<TitleSegment> parse(String title) {
        List<TitleSegment> segments = new ArrayList<>();
        if (title == null || title.isEmpty()) {
            return segments;
        }
        int length = title.length();
        int cursor = 0;
        StringBuilder textBuffer = new StringBuilder();
        while (cursor < length) {
            int start = title.indexOf(ITEM_PREFIX, cursor);
            if (start < 0) {
                textBuffer.append(title, cursor, length);
                break;
            }
            int end = findMarkupEnd(title, start + ITEM_PREFIX.length());
            if (end < 0) {
                textBuffer.append(title, cursor, length);
                break;
            }
            String normalized = normalizeItemRef(title.substring(start + ITEM_PREFIX.length(), end));
            if (normalized == null) {
                textBuffer.append(title, cursor, end + 1);
                cursor = end + 1;
                continue;
            }
            textBuffer.append(title, cursor, start);
            flushText(segments, textBuffer);
            segments.add(TitleSegment.item(normalized));
            cursor = end + 1;
        }
        flushText(segments, textBuffer);
        return segments;
    }

    /**
     * 将标题降级为控制台纯文本：物品标记替换为资源 ID 原文。
     *
     * @param title 标题原文
     * @return 控制台可读文本
     */
    public static String toConsoleText(String title) {
        return rebuildPlainText(title, false);
    }

    /**
     * 计算标题的可见文本长度：物品标记不计入长度预算。
     *
     * @param title 标题原文
     * @return 可见文本长度
     */
    public static int visibleTextLength(String title) {
        return rebuildPlainText(title, true).length();
    }

    /**
     * 按段重建纯文本。
     *
     * @param title       标题原文
     * @param dropMarkers 为 true 时丢弃物品标记，否则替换为资源 ID
     * @return 重建文本
     */
    private static String rebuildPlainText(String title, boolean dropMarkers) {
        List<TitleSegment> segments = parse(title);
        StringBuilder builder = new StringBuilder();
        for (TitleSegment segment : segments) {
            if (segment.isText()) {
                builder.append(segment.getValue());
            } else if (!dropMarkers) {
                builder.append(segment.getValue());
            }
        }
        return builder.toString();
    }

    /**
     * 查找标记的结束符位置。
     *
     * <p>同时兼容两种变体后缀：
     * <ul>
     *     <li>花括号 SNBT（{@code {}}）：内部 {@code ]}（如附魔列表）不能当作结束符，花括号内引号串整体跳过；</li>
     *     <li>组件语法方括号（{@code []}）：仅当与 id 后的第一个 {@code [} 配平的 {@code ]} 之后紧跟
     *         标记结束符时才按嵌套处理，否则仍按旧的非法标记在第一个 {@code ]} 处结束，
     *         避免旧写法吞掉后续合法标记。</li>
     * </ul>
     *
     * @param title 标题原文
     * @param from  标记内容起点（前缀之后）
     * @return 结束符下标；未闭合时返回 -1
     */
    private static int findMarkupEnd(String title, int from) {
        int depth = 0;
        for (int i = from; i < title.length(); i++) {
            char c = title.charAt(i);
            if (depth > 0 && (c == '"' || c == '\'')) {
                int closing = skipQuoted(title, i, c);
                if (closing < 0) {
                    return -1;
                }
                i = closing;
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && depth > 0) {
                depth--;
            } else if (c == '[' && depth == 0) {
                int componentEnd = findBalancedBracketEnd(title, i);
                if (componentEnd > i) {
                    int markupEnd = skipSpaces(title, componentEnd + 1);
                    if (markupEnd < title.length() && title.charAt(markupEnd) == MARKUP_END) {
                        return markupEnd;
                    }
                }
            } else if (c == MARKUP_END && depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 查找与给定左方括号配平的右方括号，跳过引号串与花括号内部。
     *
     * @param text  标题原文
     * @param open  左方括号下标
     * @return 配平的右方括号下标；未闭合时返回 -1
     */
    private static int findBalancedBracketEnd(String text, int open) {
        int depth = 0;
        int braceDepth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                int closing = skipQuoted(text, i, c);
                if (closing < 0) {
                    return -1;
                }
                i = closing;
            } else if (c == '{') {
                braceDepth++;
            } else if (c == '}' && braceDepth > 0) {
                braceDepth--;
            } else if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0 && braceDepth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 跳过空白字符，返回下一个非空白字符下标。
     *
     * @param text 文本
     * @param from 起始下标
     * @return 下一个非空白下标；越界时返回文本长度
     */
    private static int skipSpaces(String text, int from) {
        int i = from;
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        return i;
    }

    /**
     * 跳过一个引号串（含反斜杠转义），返回闭合引号的下标。
     *
     * @param text 文本
     * @param open 起始引号下标
     * @param quote 引号字符
     * @return 闭合引号下标；未闭合时返回 -1
     */
    private static int skipQuoted(String text, int open, char quote) {
        for (int i = open + 1; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                i++;
            } else if (c == quote) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 归一化标记内的目标写法，非法时返回 null。
     *
     * <p>物品 / 标签 ID 省略命名空间时补 minecraft，大写归一为小写；变体后缀（{@code {...}} 或
     * {@code [...]}）保持原样并交给 {@link TriggerTarget#parse} 规范化（所以相同内容的不同写法得到同一个标记值）。
     *
     * @param raw 标记内原文
     * @return 归一化后的目标串，非法时 null
     */
    private static String normalizeItemRef(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_ITEM_ID_LENGTH) {
            return null;
        }
        int brace = trimmed.indexOf('{');
        int bracket = trimmed.indexOf('[');
        int suffix = -1;
        if (brace >= 0) {
            suffix = brace;
        }
        if (bracket >= 0 && (suffix < 0 || bracket < suffix)) {
            suffix = bracket;
        }
        String idPart = suffix < 0 ? trimmed : trimmed.substring(0, suffix);
        String suffixPart = suffix < 0 ? "" : trimmed.substring(suffix);
        if (idPart.indexOf('[') >= 0 || idPart.indexOf(']') >= 0) {
            return null;
        }
        String lowerId = idPart.toLowerCase(java.util.Locale.ROOT);
        boolean tag = lowerId.startsWith("#");
        String id = tag ? lowerId.substring(1) : lowerId;
        if (id.indexOf(':') < 0) {
            id = DEFAULT_NAMESPACE + ':' + id;
        }
        TriggerTarget target = TriggerTarget.parse((tag ? "#" : "") + id + suffixPart);
        return target.isValid() ? target.text() : null;
    }

    /**
     * 将缓冲文本刷入分段列表。
     *
     * @param segments   分段列表
     * @param textBuffer 文本缓冲
     */
    private static void flushText(List<TitleSegment> segments, StringBuilder textBuffer) {
        if (textBuffer.length() > 0) {
            segments.add(TitleSegment.text(textBuffer.toString()));
            textBuffer.setLength(0);
        }
    }
}
