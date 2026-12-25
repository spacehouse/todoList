package com.todolist.client;

import com.todolist.task.ItemVariantSupport;
import com.todolist.task.TitleMarkupParser;
import com.todolist.task.TitleSegment;
import com.todolist.task.TriggerTarget;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务标题分段渲染工具。
 * 将标题内联标记解析结果转换为"文本段 / 图标+名称段"的可绘制序列，
 * 提供宽度截断（保护图标完整）与解析缓存，供 HUD 与 GUI 列表共用。
 */
public final class ItemTitleRenderer {
    /** 解析缓存最大条目数，超过后整体清空重建。 */
    private static final int PARSE_CACHE_MAX_ENTRIES = 512;
    /** 图标与文本之间的像素间距。 */
    private static final int ICON_TEXT_GAP = 1;
    /** 省略号文本。 */
    private static final String ELLIPSIS = "...";

    /** 标题解析缓存：标题原文 → 分段结果。 */
    private static final Map<String, List<TitleSegment>> PARSE_CACHE = new ConcurrentHashMap<>();
    /** 普通物品堆缓存：物品资源 ID → 物品堆（无 NBT，渲染时只读）。 */
    private static final Map<String, ItemStack> PLAIN_STACK_CACHE = new ConcurrentHashMap<>();
    /** 变体物品堆缓存：目标串 → 携带目标 NBT 的物品堆（渲染时只读）。 */
    private static final Map<String, ItemStack> VARIANT_STACK_CACHE = new ConcurrentHashMap<>();
    /** 目标引用解析缓存：目标引用 → 解析结果（渲染热路径每帧解析，带 NBT 的引用解析代价不可忽略）。 */
    private static final Map<String, TriggerTarget> TARGET_CACHE = new ConcurrentHashMap<>();

    private ItemTitleRenderer() {
    }

    /**
     * 可绘制标题分段：文本段携带文本，物品段携带目标引用并先绘制图标。
     * 目标引用可为裸物品 ID、{@code #标签} 或带 NBT 的变体，见 {@link TriggerTarget}。
     */
    public static final class Part {
        private final Component text;
        private final String itemId;
        private final int iconSize;
        private final int advance;

        private Part(Component text, String itemId, int iconSize, int advance) {
            this.text = text;
            this.itemId = itemId;
            this.iconSize = iconSize;
            this.advance = advance;
        }

        /**
         * 返回段文本；物品段为名称文本。
         *
         * @return 段文本
         */
        public Component getText() {
            return text;
        }

        /**
         * 返回物品段的目标引用（裸物品 ID、{@code #标签} 或带 NBT 的变体）；文本段返回 null。
         *
         * @return 目标引用
         */
        public String getItemId() {
            return itemId;
        }

        /**
         * 返回图标绘制尺寸（像素）。
         *
         * @return 图标尺寸
         */
        public int getIconSize() {
            return iconSize;
        }

        /**
         * 返回该段占用的水平 advance 宽度。
         *
         * @return advance 宽度
         */
        public int getAdvance() {
            return advance;
        }

        /**
         * 判断是否为物品段。
         *
         * @return 物品段返回 true
         */
        public boolean isItem() {
            return itemId != null;
        }
    }

    /**
     * 将标题构建为可绘制分段序列。
     *
     * @param title      标题原文
     * @param font       字体（用于宽度测量）
     * @param iconSize   图标绘制尺寸（像素）
     * @param strikethrough 是否应用删除线样式（已完成任务）
     * @param gray          是否应用灰色样式（已完成任务）
     * @return 分段序列；空标题返回空列表
     */
    public static List<Part> buildParts(String title, net.minecraft.client.gui.Font font, int iconSize, boolean strikethrough, boolean gray) {
        List<TitleSegment> segments = parseCached(title);
        if (segments.isEmpty()) {
            return List.of();
        }
        List<Part> parts = new ArrayList<>(segments.size());
        for (TitleSegment segment : segments) {
            if (segment.isText()) {
                String raw = segment.getValue();
                if (raw.isEmpty()) {
                    continue;
                }
                parts.add(new Part(styled(Component.literal(raw), strikethrough, gray), null, 0, font.width(raw)));
            } else {
                Component name = resolveItemName(segment.getValue(), strikethrough, gray);
                int textWidth = name == null ? 0 : font.width(name);
                int advance = iconSize + (name == null ? 0 : ICON_TEXT_GAP + textWidth);
                parts.add(new Part(name, segment.getValue(), iconSize, advance));
            }
        }
        return parts;
    }

    /**
     * 将分段序列截断到最大宽度，超限时对末段文本追加省略号，物品图标不会被截半。
     *
     * @param parts    原分段序列
     * @param maxWidth 最大宽度
     * @param font     字体
     * @return 截断后的新分段序列
     */
    public static List<Part> truncate(List<Part> parts, int maxWidth, net.minecraft.client.gui.Font font) {
        if (parts == null || parts.isEmpty() || maxWidth <= 0) {
            return List.of();
        }
        int total = 0;
        for (Part part : parts) {
            total += part.getAdvance();
        }
        if (total <= maxWidth) {
            return parts;
        }
        int ellipsisWidth = font.width(ELLIPSIS);
        int budget = maxWidth - ellipsisWidth;
        List<Part> result = new ArrayList<>();
        int used = 0;
        for (Part part : parts) {
            if (used >= budget) {
                break;
            }
            int remaining = budget - used;
            if (part.getAdvance() <= remaining) {
                result.add(part);
                used += part.getAdvance();
                continue;
            }
            if (part.isItem()) {
                int iconAdvance = part.getIconSize();
                if (iconAdvance <= remaining) {
                    result.add(new Part(null, part.getItemId(), part.getIconSize(), iconAdvance));
                    used += iconAdvance;
                }
                break;
            }
            Component text = part.getText();
            String raw = text == null ? "" : text.getString();
            String core = font.plainSubstrByWidth(raw, remaining);
            if (!core.isEmpty()) {
                MutableComponent truncated = Component.literal(core + ELLIPSIS);
                if (text != null && text.getStyle().isStrikethrough()) {
                    truncated = truncated.withStyle(ChatFormatting.STRIKETHROUGH);
                }
                result.add(new Part(truncated, null, 0, font.width(truncated.getString())));
            }
            break;
        }
        if (result.isEmpty()) {
            result.add(new Part(Component.literal(ELLIPSIS), null, 0, ellipsisWidth));
        }
        return result;
    }

    /**
     * 解析目标引用对应的名称文本。
     * 标签返回友好名称（「任意xxx」，见 {@link TagDisplay#friendlyName}）；
     * 带 NBT 的变体返回该物品堆自己的名称（如「治疗药水 II」）；
     * 目标写法非法或物品缺失时降级为目标引用原文。
     *
     * @param itemId 目标引用（裸物品 ID、#标签 或带 NBT 的变体）
     * @param strikethrough 是否删除线
     * @param gray          是否灰色
     * @return 名称文本
     */
    public static Component resolveItemName(String itemId, boolean strikethrough, boolean gray) {
        TriggerTarget target = parseTarget(itemId);
        if (!target.isValid()) {
            return styled(Component.literal(itemId), strikethrough, gray);
        }
        if (target.isTag()) {
            return styled(TagDisplay.friendlyName(target.id()), strikethrough, gray);
        }
        ItemStack stack = resolveStack(target);
        return stack == null
                ? styled(Component.literal(itemId), strikethrough, gray)
                : styled(stack.getHoverName(), strikethrough, gray);
    }

    /**
     * 解析目标引用对应的 ItemStack，供列表、HUD 与提示直接绘制。
     * 标签返回当前轮换到的成员物品；带 NBT 的变体返回携带该 NBT 的物品堆；物品缺失时返回 null。
     *
     * @param itemId 目标引用（裸物品 ID、#标签 或带 NBT 的变体）
     * @return 物品堆；无法解析时返回 null
     */
    public static ItemStack resolveItemStack(String itemId) {
        TriggerTarget target = parseTarget(itemId);
        if (!target.isValid()) {
            return null;
        }
        if (target.isTag()) {
            return TagDisplay.rotatingIcon(target.id());
        }
        return resolveStack(target);
    }

    /**
     * 解析目标引用（带缓存）。HUD 与列表每帧都会解析图标引用，带 NBT 的变体若每次都重新解析 SNBT 会造成无谓开销。
     *
     * @param ref 目标引用
     * @return 解析结果；引用为 null 时返回不合法的空目标
     */
    private static TriggerTarget parseTarget(String ref) {
        if (ref == null) {
            return TriggerTarget.parse(null);
        }
        TriggerTarget cached = TARGET_CACHE.get(ref);
        if (cached != null) {
            return cached;
        }
        if (TARGET_CACHE.size() >= PARSE_CACHE_MAX_ENTRIES) {
            TARGET_CACHE.clear();
        }
        TriggerTarget parsed = TriggerTarget.parse(ref);
        TARGET_CACHE.put(ref, parsed);
        return parsed;
    }

    /**
     * 返回不带 NBT 的物品堆（缓存复用，调用方不得修改返回值）。
     *
     * @param itemId 物品资源 ID
     * @return 物品堆；物品未注册时返回 null
     */
    public static ItemStack plainStack(String itemId) {
        Item item = resolveItem(itemId);
        if (item == null || item == Items.AIR) {
            return null;
        }
        ItemStack cached = PLAIN_STACK_CACHE.get(itemId);
        return cached != null ? cached : PLAIN_STACK_CACHE.computeIfAbsent(itemId, ignored -> new ItemStack(item));
    }

    /**
     * 按解析结果还原物品堆：不带 NBT 要求时取普通物品堆，否则构造携带目标 NBT 的物品堆（缓存复用）。
     *
     * @param target 已解析的目标（非标签）
     * @return 物品堆；物品未注册时返回 null
     */
    private static ItemStack resolveStack(TriggerTarget target) {
        if (!target.hasNbt()) {
            return plainStack(target.id());
        }
        ItemStack cached = VARIANT_STACK_CACHE.get(target.text());
        if (cached != null) {
            return cached;
        }
        if (VARIANT_STACK_CACHE.size() >= PARSE_CACHE_MAX_ENTRIES) {
            VARIANT_STACK_CACHE.clear();
        }
        ItemStack created = createVariantStack(target);
        if (created != null) {
            VARIANT_STACK_CACHE.put(target.text(), created);
        }
        return created;
    }

    /**
     * 构造携带目标 NBT 的物品堆（数量 1）。
     *
     * @param target 带 NBT 要求的目标
     * @return 物品堆；物品未注册时返回 null
     */
    private static ItemStack createVariantStack(TriggerTarget target) {
        if (plainStack(target.id()) == null) {
            return null;
        }
        net.minecraft.client.Minecraft current = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.core.RegistryAccess access = current == null || current.level == null
                ? null : current.level.registryAccess();
        return ItemVariantSupport.createStack(target.id(), target.nbtCopy(), access);
    }

    /**
     * 解析物品资源 ID 对应的物品实例。
     *
     * @param itemId 物品资源 ID
     * @return 物品实例，无法解析时返回 null
     */
    private static Item resolveItem(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        Identifier location = Identifier.tryParse(itemId);
        if (location == null) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(location).orElse(null);
    }

    /**
     * 为文本应用可选的删除线与灰色样式。
     *
     * @param component    原文本
     * @param strikethrough 是否删除线
     * @param gray          是否灰色
     * @return 样式化文本
     */
    private static Component styled(Component component, boolean strikethrough, boolean gray) {
        MutableComponent mutable = component.copy();
        if (strikethrough) {
            mutable = mutable.withStyle(ChatFormatting.STRIKETHROUGH);
        }
        if (gray) {
            mutable = mutable.withStyle(ChatFormatting.GRAY);
        }
        return mutable;
    }

    /**
     * 读取标题解析缓存，未命中时解析并写入。
     *
     * @param title 标题原文
     * @return 分段结果
     */
    private static List<TitleSegment> parseCached(String title) {
        if (title == null || title.isEmpty()) {
            return List.of();
        }
        List<TitleSegment> cached = PARSE_CACHE.get(title);
        if (cached != null) {
            return cached;
        }
        List<TitleSegment> parsed = TitleMarkupParser.parse(title);
        if (PARSE_CACHE.size() >= PARSE_CACHE_MAX_ENTRIES) {
            PARSE_CACHE.clear();
        }
        PARSE_CACHE.put(title, parsed);
        return parsed;
    }
}
