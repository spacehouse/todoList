package com.todolist.gui;

import com.todolist.client.AdvancementCatalog;
import com.todolist.client.ItemTitleRenderer;
import com.todolist.client.TagDisplay;
import com.todolist.client.TriggerTargetSupport;
import com.todolist.task.ItemVariantSupport;
import com.todolist.task.TaskTrigger;
import com.todolist.task.TriggerTarget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import com.todolist.compat.ResourceIdCompat;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 目标选择器界面。
 * 按 {@link Kind} 列出物品 / 方块 / 实体 / 进度 / 物品标签 / 背包物品变体，提供资源 ID 与本地化名称
 * 双匹配的搜索（中文名可直接搜索），选中后通过回调返回目标串，供标题标记输入与触发器目标设置复用。
 *
 * <p>构造时可指定一组可切换的来源页签（如触发器编辑器的「物品 / 标签 / 背包」），
 * 页签之间通过重建界面实例切换；不指定时保持单一来源的原有形态。
 */
public class ItemSelectorScreen extends Screen {

    /** 26.x 屏幕切换后文本输入重新拉起辅助（见 ScreenTextInputSupport）。 */
    private final ScreenTextInputSupport textInputReassert = new ScreenTextInputSupport();
    /** 列表行高（像素）：16px 图标 + 2px 间距。 */
    private static final int ROW_HEIGHT = 18;
    /** 搜索结果最大保留条数，控制渲染与匹配成本。 */
    private static final int MAX_RESULTS = 256;
    /** 页签按钮宽度（像素）。 */
    private static final int TAB_WIDTH = 56;
    /** 页签按钮间距（像素）。 */
    private static final int TAB_GAP = 4;
    /** 页签栏占用的高度（像素）。 */
    private static final int TAB_BAR_HEIGHT = 22;
    /** 标签条目参与搜索匹配的成员名称个数上限。 */
    private static final int TAG_SEARCH_MEMBER_LIMIT = 16;
    /** 行右侧标识文本超宽时，从末尾取来量宽度的最大字符数。 */
    private static final int TAIL_SOURCE_LIMIT = 96;

    /**
     * 选择器目标类型。
     */
    public enum Kind {
        /** 物品 */
        ITEM,
        /** 方块 */
        BLOCK,
        /** 实体 */
        ENTITY,
        /** 游戏进度 */
        ADVANCEMENT,
        /** 物品标签：任意成员物品均计入（目标写作 #命名空间:路径） */
        ITEM_TAG,
        /** 背包中带附加数据（NBT）的物品变体 */
        INVENTORY_ITEM;

        /**
         * 判断该类型的候选是否需要每次打开时重建。
         * 进度目录随存档与服务端数据包变化、标签随数据包重载变化、背包随时在变，
         * 且前两者首次打开时可能尚未就绪，缓存会把「空结果」永久留住。
         *
         * @return 需要每次重建时返回 true
         */
        public boolean rebuildsOnOpen() {
            return this == ADVANCEMENT || this == ITEM_TAG || this == INVENTORY_ITEM;
        }
    }

    /** 各类型的选择候选缓存，首次打开时构建。 */
    private static final Map<Kind, List<ItemEntry>> CACHE = new EnumMap<>(Kind.class);

    private final Screen parent;

    /**
     * 返回父界面。
     *
     * @return 打开本选择器前的界面
     */
    public Screen getParentScreen() {
        return parent;
    }
    private final Kind kind;
    private final Consumer<String> selectCallback;
    private final boolean includeTagWrap;
    /** 限定可选项的资源 ID 集合；为 null 表示不限制（如「选择替代材料」只列出该配方的候选物品）。 */
    private final Set<String> allowedIds;
    /** 可切换的来源页签；为 null 或不足两个时不显示页签栏。 */
    private final List<Kind> tabs;
    private List<ItemEntry> filtered = List.of();
    private EditBox searchField;
    /** 当前帧悬停的候选项，用于在 scissor 之外渲染其物品提示。 */
    private ItemEntry hoveredEntry;
    private int listTop;
    private int listBottom;
    private int listLeft;
    private int listRight;
    private int scrollOffset;

    /**
     * 创建物品选择器（等价于 {@link Kind#ITEM}）。
     *
     * @param parent         父界面，关闭时返回
     * @param selectCallback 选中回调，参数为目标串
     * @param includeTagWrap 为 true 时回调值带 [item:...] 标记包裹（用于标题插入）
     */
    public ItemSelectorScreen(Screen parent, Consumer<String> selectCallback, boolean includeTagWrap) {
        this(parent, Kind.ITEM, selectCallback, includeTagWrap);
    }

    /**
     * 创建目标选择器。
     *
     * @param parent         父界面，关闭时返回
     * @param kind           目标类型
     * @param selectCallback 选中回调，参数为目标串
     * @param includeTagWrap 为 true 时回调值带 [item:...] 标记包裹（用于标题插入）
     */
    public ItemSelectorScreen(Screen parent, Kind kind, Consumer<String> selectCallback, boolean includeTagWrap) {
        this(parent, kind, selectCallback, includeTagWrap, null);
    }

    /**
     * 创建限定候选范围的目标选择器。
     *
     * @param parent         父界面，关闭时返回
     * @param kind           目标类型
     * @param selectCallback 选中回调，参数为目标串
     * @param includeTagWrap 为 true 时回调值带 [item:...] 标记包裹（用于标题插入）
     * @param allowedIds     限定可选项的资源 ID 集合；为 null 或空表示不限制
     */
    public ItemSelectorScreen(Screen parent,
                              Kind kind,
                              Consumer<String> selectCallback,
                              boolean includeTagWrap,
                              Set<String> allowedIds) {
        this(parent, kind, selectCallback, includeTagWrap, allowedIds, null);
    }

    /**
     * 创建带来源页签的目标选择器。
     *
     * @param parent         父界面，关闭时返回
     * @param kind           当前显示的目标类型
     * @param selectCallback 选中回调，参数为目标串
     * @param includeTagWrap 为 true 时回调值带 [item:...] 标记包裹（用于标题插入）
     * @param allowedIds     限定可选项的资源 ID 集合；为 null 或空表示不限制
     * @param tabs           可切换的来源页签；为 null 或不足两个时不显示页签栏
     */
    public ItemSelectorScreen(Screen parent,
                              Kind kind,
                              Consumer<String> selectCallback,
                              boolean includeTagWrap,
                              Set<String> allowedIds,
                              List<Kind> tabs) {
        super(Component.translatable("gui.todolist.item_selector.title." + kind.name().toLowerCase(Locale.ROOT)));
        this.parent = parent;
        this.kind = kind;
        this.selectCallback = selectCallback;
        this.includeTagWrap = includeTagWrap;
        this.allowedIds = allowedIds == null || allowedIds.isEmpty() ? null : Set.copyOf(allowedIds);
        this.tabs = tabs == null || tabs.size() < 2 ? null : List.copyOf(tabs);
    }

    /**
     * 初始化搜索框、页签栏与取消按钮，并加载对应类型的候选缓存。
     */
    @Override
    protected void init() {
        int w = panelWidth();
        int h = panelHeight();
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int tabOffset = hasTabs() ? TAB_BAR_HEIGHT : 0;
        listLeft = x + 8;
        listRight = x + w - 8;
        listTop = y + 46 + tabOffset;
        listBottom = y + h - 34;

        if (hasTabs()) {
            int totalWidth = tabs.size() * TAB_WIDTH + (tabs.size() - 1) * TAB_GAP;
            int tabX = x + (w - totalWidth) / 2;
            for (Kind tab : tabs) {
                boolean current = tab == kind;
                Component label = Component.translatable("gui.todolist.item_selector.tab." + tab.name().toLowerCase(Locale.ROOT));
                Button button = Button.builder(current ? Component.literal("[ ").append(label).append(" ]") : label,
                        pressed -> switchTab(tab)).bounds(tabX, y + 22, TAB_WIDTH, 18).build();
                if (current) {
                    // 当前页签只做标识，不响应点击
                    button.active = false;
                }
                addRenderableWidget(button);
                tabX += TAB_WIDTH + TAB_GAP;
            }
        }

        searchField = new EditBox(font, x + 8, y + 24 + tabOffset, w - 16, 18,
                Component.translatable("gui.todolist.item_selector.search"));
        searchField.setMaxLength(64);
        searchField.setHint(Component.translatable(searchHintKey()));
        searchField.setResponder(query -> refreshFilter());
        addRenderableWidget(searchField);

        addRenderableWidget(Button.builder(Component.translatable("gui.todolist.cancel"), button -> onClose())
                .bounds(x + w - 8 - 70, y + h - 26, 70, 18).build());

        ensureCache();
        refreshFilter();
        setFocused(searchField);
        textInputReassert.armAfterInit();
    }

    /**
     * 判断是否显示来源页签栏。
     *
     * @return 显示页签栏时返回 true
     */
    private boolean hasTabs() {
        return tabs != null;
    }

    /**
     * 计算面板宽度（随窗口宽度自适应）。
     *
     * @return 面板宽度
     */
    private int panelWidth() {
        return Math.max(220, Math.min(360, width - 40));
    }

    /**
     * 计算面板高度（随窗口高度自适应，带页签时多留页签栏的空间）。
     *
     * @return 面板高度
     */
    private int panelHeight() {
        int tabBar = hasTabs() ? TAB_BAR_HEIGHT : 0;
        return Math.max(200 + tabBar, Math.min(280 + tabBar, height - 40));
    }

    /**
     * 切换到另一个来源页签：以同一组参数重建界面实例（搜索词不保留）。
     *
     * @param tab 目标页签
     */
    private void switchTab(Kind tab) {
        if (minecraft == null || tab == kind) {
            return;
        }
        minecraft.gui.setScreen(new ItemSelectorScreen(parent, tab, selectCallback, includeTagWrap, allowedIds, tabs));
    }

    /**
     * 返回当前类型的搜索框提示键。
     *
     * @return 语言键
     */
    private String searchHintKey() {
        return "gui.todolist.item_selector.search_hint." + kind.name().toLowerCase(Locale.ROOT);
    }

    /**
     * 懒加载当前类型的候选缓存。
     * 进度、标签与背包变体每次打开都重建（见 {@link Kind#rebuildsOnOpen()}），
     * 其余类型首次打开后缓存。
     */
    private void ensureCache() {
        if (kind.rebuildsOnOpen() || !CACHE.containsKey(kind)) {
            CACHE.put(kind, buildEntries(kind));
        }
    }

    /**
     * 按类型构建候选条目。
     *
     * @param kind 目标类型
     * @return 候选条目列表
     */
    private List<ItemEntry> buildEntries(Kind kind) {
        switch (kind) {
            case BLOCK:
                return buildBlockEntries();
            case ENTITY:
                return buildEntityEntries();
            case ADVANCEMENT:
                return buildAdvancementEntries();
            case ITEM_TAG:
                return buildItemTagEntries();
            case INVENTORY_ITEM:
                return buildInventoryVariantEntries();
            default:
                return buildItemEntries();
        }
    }

    /**
     * 构建物品候选列表。
     *
     * @return 物品条目
     */
    private static List<ItemEntry> buildItemEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == null || item == Items.AIR) {
                continue;
            }
            String key = ResourceIdCompat.registryKey(BuiltInRegistries.ITEM, item);
            if (key == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            entries.add(newItemEntry(key, stack, item.getName(stack).getString()));
        }
        return entries;
    }

    /**
     * 构建方块候选列表，图标使用方块的物品形态。
     *
     * @return 方块条目
     */
    private static List<ItemEntry> buildBlockEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block == null) {
                continue;
            }
            String key = ResourceIdCompat.registryKey(BuiltInRegistries.BLOCK, block);
            if (key == null) {
                continue;
            }
            Item item = block.asItem();
            ItemStack stack = item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
            entries.add(newItemEntry(key, stack, block.getName().getString()));
        }
        return entries;
    }

    /**
     * 构建实体候选列表，图标按刷怪蛋约定降级解析。
     *
     * @return 实体条目
     */
    private static List<ItemEntry> buildEntityEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
            if (entityType == null) {
                continue;
            }
            String key = ResourceIdCompat.registryKey(BuiltInRegistries.ENTITY_TYPE, entityType);
            if (key == null) {
                continue;
            }
            ItemStack egg = TriggerTargetSupport.resolveIconStack(TaskTrigger.Type.KILL_ENTITY, key);
            entries.add(newItemEntry(key, egg, entityType.getDescription().getString()));
        }
        return entries;
    }

    /**
     * 构建服务端权威进度目录中的候选列表。
     * 客户端自带的进度列表只含「已解锁 / 可见」进度，新存档下几乎为空，
     * 因此这里使用服务端随任务同步下发的完整目录（见 {@link AdvancementCatalog}）。
     *
     * @return 进度条目
     */
    private static List<ItemEntry> buildAdvancementEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        for (AdvancementCatalog.Entry entry : AdvancementCatalog.getEntries()) {
            if (entry == null || entry.id() == null) {
                continue;
            }
            entries.add(newItemEntry(entry.id(), ItemStack.EMPTY, entry.title()));
        }
        return entries;
    }

    /**
     * 构建物品标签候选列表：名称为友好名称（「任意木板」），图标取首个成员，
     * 回调值为 {@code #命名空间:路径}；成员名称也参与搜索，输入「橡木」同样能找到木板标签。
     * 没有任何成员的标签不列出（无法触发也无法展示）。
     *
     * @return 标签条目
     */
    private static List<ItemEntry> buildItemTagEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        for (String tagId : TagDisplay.allTagIds()) {
            List<String> members = TagDisplay.members(tagId);
            if (members.isEmpty()) {
                continue;
            }
            ItemStack icon = ItemTitleRenderer.plainStack(members.get(0));
            String display = TagDisplay.friendlyName(tagId).getString();
            StringBuilder searchableMembers = new StringBuilder();
            for (int i = 0; i < members.size() && i < TAG_SEARCH_MEMBER_LIMIT; i++) {
                ItemStack member = ItemTitleRenderer.plainStack(members.get(i));
                if (member != null) {
                    searchableMembers.append(member.getHoverName().getString()).append(' ');
                }
            }
            String ref = "#" + tagId;
            entries.add(newItemEntry(ref, icon, display, ref, searchableMembers.toString()));
        }
        return entries;
    }

    /**
     * 构建背包中带附加数据（NBT）的物品变体列表，按「物品 ID + NBT」去重。
     * 只扫描背包槽位本身（含快捷栏与副手），不展开潜影盒等容器；回调值为
     * {@code 物品ID[组件=SNBT,...]}（见 {@link TriggerTarget#format}）。
     *
     * @return 变体条目
     */
    private List<ItemEntry> buildInventoryVariantEntries() {
        List<ItemEntry> entries = new ArrayList<>();
        if (minecraft == null || minecraft.player == null) {
            return entries;
        }
        Map<String, ItemStack> variants = new LinkedHashMap<>();
        Inventory inventory = minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            net.minecraft.core.RegistryAccess access = minecraft.level == null ? null : minecraft.level.registryAccess();
            if (stack == null || stack.isEmpty() || !ItemVariantSupport.hasVariant(stack, access)) {
                continue;
            }
            ItemStack sample = stack.copy();
            sample.setCount(1);
            variants.computeIfAbsent(ItemVariantSupport.formatTarget(sample, access), ignored -> sample);
        }
        for (Map.Entry<String, ItemStack> entry : variants.entrySet()) {
            ItemStack sample = entry.getValue();
            entries.add(newItemEntry(itemId(sample), sample, sample.getHoverName().getString(), entry.getKey(), null));
        }
        return entries;
    }

    /**
     * 读取物品堆的物品资源 ID。
     *
     * @param stack 物品堆
     * @return 资源 ID；无法解析时返回空串
     */
    private static String itemId(ItemStack stack) {
        String key = ResourceIdCompat.registryKey(BuiltInRegistries.ITEM, stack.getItem());
        return key == null ? "" : key;
    }

    /**
     * 创建候选项，统一计算用于匹配的小写字段，回调值即资源 ID。
     *
     * @param id      资源 ID
     * @param stack   图标物品堆，可为空
     * @param display 本地化显示名
     * @return 候选项
     */
    private static ItemEntry newItemEntry(String id, ItemStack stack, String display) {
        return newItemEntry(id, stack, display, id, null);
    }

    /**
     * 创建候选项，统一计算用于匹配的小写字段。
     *
     * @param id           展示用资源 ID（显示在行的右侧）
     * @param stack        图标物品堆，可为空
     * @param display      本地化显示名
     * @param value        选中后的回调值；为 null 时取资源 ID
     * @param extraSearch  额外参与搜索匹配的文本；为 null 时不追加
     * @return 候选项
     */
    private static ItemEntry newItemEntry(String id, ItemStack stack, String display, String value, String extraSearch) {
        String lowerId = id.toLowerCase(Locale.ROOT);
        String safeDisplay = display == null ? id : display;
        ItemStack safeStack = stack == null ? ItemStack.EMPTY : stack;
        String searchable = extraSearch == null ? safeDisplay : safeDisplay + " " + extraSearch;
        return new ItemEntry(id, safeStack, lowerId, searchable.toLowerCase(Locale.ROOT), safeDisplay,
                value == null ? id : value);
    }

    /**
     * 按搜索词刷新过滤结果并复位滚动。
     */
    private void refreshFilter() {
        String query = searchField == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<ItemEntry> source = CACHE.getOrDefault(kind, List.of());
        List<ItemEntry> result = new ArrayList<>();
        for (ItemEntry entry : source) {
            if (allowedIds != null && !allowedIds.contains(entry.id())) {
                continue;
            }
            if (query.isEmpty() || entry.lowerId().contains(query) || entry.lowerName().contains(query)) {
                result.add(entry);
                if (result.size() >= MAX_RESULTS) {
                    break;
                }
            }
        }
        filtered = result;
        scrollOffset = 0;
    }

    /**
     * 计算列表区域可显示的行数。
     *
     * @return 可见行数
     */
    private int visibleRows() {
        return Math.max(1, (listBottom - listTop) / ROW_HEIGHT);
    }

    /**
     * 把行右侧的标识文本压进给定宽度：放得下时原样返回，放不下时保留**尾部**并以前导省略号标示。
     * 带附加数据的变体目标串很长，区别彼此的信息（{@code {…}} 里的内容）都在后半段，
     * 从头部截断会让不同的药水 / 附魔书显示成同一个前缀。
     *
     * @param text      原文
     * @param maxWidth  最大宽度（像素），不大于 0 时返回空串
     * @return 压缩后的文本
     */
    private String fitTail(String text, int maxWidth) {
        if (text == null || maxWidth <= 0) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        // 只从末尾取一小段来量宽度，避免超长目标串逐字符测量拖慢渲染
        String tail = text.length() > TAIL_SOURCE_LIMIT ? text.substring(text.length() - TAIL_SOURCE_LIMIT) : text;
        String ellipsis = "…";
        int budget = maxWidth - font.width(ellipsis);
        int start = tail.length();
        int used = 0;
        while (start > 0) {
            int charWidth = font.width(String.valueOf(tail.charAt(start - 1)));
            if (used + charWidth > budget) {
                break;
            }
            start--;
            used += charWidth;
        }
        return ellipsis + tail.substring(start);
    }

    /**
     * 滚轮滚动列表。
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double xDelta, double yDelta) {
        if (yDelta < 0) {
            scrollOffset = Math.min(scrollOffset + 1, Math.max(0, filtered.size() - visibleRows()));
        } else if (yDelta > 0) {
            scrollOffset = Math.max(0, scrollOffset - 1);
        }
        return super.mouseScrolled(mouseX, mouseY, xDelta, yDelta);
    }

    /**
     * 点击列表行即选中目标并回调返回。
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 1
                && mouseX >= listLeft && mouseX < listRight
                && mouseY >= listTop && mouseY < listBottom) {
            int index = ((int) mouseY - listTop) / ROW_HEIGHT + scrollOffset;
            if (index >= 0 && index < filtered.size()) {
                accept(filtered.get(index));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * 选中条目并按需包裹标记后回调关闭。
     *
     * @param entry 选中的条目
     */
    private void accept(ItemEntry entry) {
        String value = includeTagWrap ? "[item:" + entry.value() + "]" : entry.value();
        if (selectCallback != null) {
            selectCallback.accept(value);
        }
        // 回调可能已经切到别的界面（例如材料反推预览），此时不能再把它覆盖回父界面
        if (minecraft != null && minecraft.gui.screen() == this) {
            minecraft.gui.setScreen(parent);
        }
    }

    /**
     * 回车选中当前列表首项，Esc 关闭返回父界面。
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            onClose();
            return true;
        }
        if (event.isConfirmation()
                && searchField != null && searchField.isFocused() && !filtered.isEmpty()) {
            accept(filtered.get(scrollOffset));
            return true;
        }
        return super.keyPressed(event);
    }

    /**
     * 关闭并返回父界面。
     */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(parent);
        }
    }

    /**
     * 渲染搜索框、结果列表（图标 + 名称 + ID）与滚动指示；悬停某行时在该行上方显示物品原生提示。
     */
    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // Background is drawn manually in render to keep cross-loader consistency.
    }

    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        hoveredEntry = null;
        context.fill(0, 0, this.width, this.height, com.todolist.config.ModConfig.getInstance().getBackgroundColor());
        int w = panelWidth();
        int h = panelHeight();
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        context.fill(x, y, x + w, y + h, 0xE6161616);
        context.outline(x, y, w, h, 0xFF606060);

        context.text(font, title, x + 8, y + 10, 0xFFE0B240, false);
        super.extractRenderState(context);

        int rows = visibleRows();
        int endIndex = Math.min(filtered.size(), scrollOffset + rows);
        context.enableScissor(listLeft, listTop, listRight, listBottom);
        for (int i = scrollOffset; i < endIndex; i++) {
            ItemEntry entry = filtered.get(i);
            int rowY = listTop + (i - scrollOffset) * ROW_HEIGHT;
            if (mouseY >= rowY && mouseY < rowY + ROW_HEIGHT && mouseX >= listLeft && mouseX < listRight) {
                context.fill(listLeft, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
                hoveredEntry = entry;
            }
            if (!entry.stack().isEmpty()) {
                context.item(entry.stack(), listLeft + 1, rowY + 1);
            }
            int textY = rowY + (ROW_HEIGHT - font.lineHeight) / 2;
            context.text(font, entry.displayName(), listLeft + 22, textY, 0xFFFFFFFF, false);
            String idText = fitTail(entry.id(), listRight - listLeft - 130);
            int idWidth = font.width(idText);
            context.text(font, idText, listRight - idWidth - 2, textY, 0xFF888888, false);
        }
        if (filtered.isEmpty() && kind == Kind.INVENTORY_ITEM) {
            // 背包里没有带附加数据的物品：说明原因，而不是只显示「共 0 项」
            context.centeredText(font, Component.translatable("gui.todolist.item_selector.inventory_empty"),
                    (listLeft + listRight) / 2, listTop + 8, 0xFFAAAAAA);
        }
        context.disableScissor();

        int total = filtered.size();
        String summary = total > MAX_RESULTS ? MAX_RESULTS + "+" : String.valueOf(total);
        context.text(font, Component.translatable("gui.todolist.item_selector.count", summary),
                x + 8, y + h - 22, 0xFFAAAAAA, false);

        if (total > rows) {
            int barHeight = Math.max(6, (listBottom - listTop) * rows / total);
            int barTrack = listBottom - listTop - barHeight;
            int barY = listTop + (total - rows <= 0 ? 0 : barTrack * scrollOffset / (total - rows));
            context.fill(listRight - 2, listTop, listRight, listBottom, 0x30FFFFFF);
            context.fill(listRight - 2, barY, listRight, barY + barHeight, 0x80FFFFFF);
        }

        if (hoveredEntry != null && !hoveredEntry.stack().isEmpty()) {
            // 1.20.1 的物品提示是即时绘制，必须放在列表的 scissor 之外，否则会被裁掉
            com.todolist.compat.GuiTooltipCompat.drawItemTooltip(context, font, hoveredEntry.stack(), mouseX, mouseY);
        }
    }

    /**
     * 返回搜索框，供同包测试写入搜索词。
     *
     * @return 搜索输入框
     */
    EditBox getSearchFieldForTest() {
        return searchField;
    }

    /**
     * 返回当前过滤结果数量，供同包测试断言搜索命中。
     *
     * @return 过滤结果数量
     */
    int getFilteredCountForTest() {
        return filtered.size();
    }

    /**
     * 返回当前选择器类型，供同包测试断言。
     *
     * @return 目标类型
     */
    Kind getKindForTest() {
        return kind;
    }

    /**
     * 选择候选项。
     *
     * @param id          展示用资源 ID（显示在行的右侧，也用于搜索）
     * @param stack       图标物品堆，可为空
     * @param lowerId     资源 ID 的小写形式，用于搜索匹配
     * @param lowerName   名称（含额外搜索文本）的小写形式，用于搜索匹配
     * @param displayName 本地化显示名
     * @param value       选中后的回调值：资源 ID、{@code #标签} 或带 NBT 的变体
     */
    public record ItemEntry(String id, ItemStack stack, String lowerId, String lowerName, String displayName,
                            String value) {
    }


    /**
     * 每帧回调：首帧重新拉起预聚焦输入框的文本输入（26.x setScreen 会无条件关闭，见 ScreenTextInputSupport）。
     */
    @Override
    public void tick() {
        super.tick();
        textInputReassert.tickAfterInit(this, searchField);
    }
}
