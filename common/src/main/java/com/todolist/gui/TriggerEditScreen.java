package com.todolist.gui;

import com.todolist.client.TriggerTargetSupport;
import com.todolist.task.TaskTrigger;
import com.todolist.task.TriggerTarget;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 任务触发器编辑界面。
 * 提供触发类型切换、目标输入（可打开目标选择器）、目标数量输入，
 * 保存后通过回调交由调用方落库，取消则原样返回父界面。
 *
 * <p>收集 / 合成类的目标支持三种写法（见 {@link TriggerTarget}）：物品 ID、{@code #标签}
 * 与带 NBT 的变体 {@code 物品ID{nbt}}；可从「物品 / 标签 / 背包」三类来源中选择，也可直接手输。
 * 写法非法或目标形式不受当前类型支持时保存按钮不可用，并在输入框下方给出提示。
 */
public class TriggerEditScreen extends Screen {

    /** 26.x 屏幕切换后文本输入重新拉起辅助（见 ScreenTextInputSupport）。 */
    private final ScreenTextInputSupport textInputReassert = new ScreenTextInputSupport();
    /** 全部内置触发类型，按按钮轮换顺序排列。 */
    private static final TaskTrigger.Type[] TYPES = TaskTrigger.Type.values();
    /** 目标说明行里 NBT 摘要的截断长度。 */
    private static final int ABBREVIATE_LENGTH = 48;

    private final Screen parent;
    private final Consumer<TaskTrigger> saveCallback;
    private TaskTrigger.Type type = TaskTrigger.Type.ITEM_COLLECT;
    private String target = "";
    private int count = 1;
    private EditBox targetField;
    private EditBox countField;
    private Button typeButton;
    private Button pickTargetButton;
    private Button saveButton;

    /**
     * 创建触发器编辑界面。
     *
     * @param parent       父界面
     * @param existing     现有触发器，可为 null（新建）
     * @param saveCallback 保存回调，参数为编辑后的触发器
     */
    public TriggerEditScreen(Screen parent, TaskTrigger existing, Consumer<TaskTrigger> saveCallback) {
        super(Component.translatable("gui.todolist.trigger.edit.title"));
        this.parent = parent;
        this.saveCallback = saveCallback;
        if (existing != null) {
            this.type = existing.getType();
            this.target = existing.getTarget() == null ? "" : existing.getTarget();
            this.count = existing.getTargetCount();
        }
    }

    /**
     * 初始化类型按钮、目标输入、数量输入与确认按钮。
     */
    @Override
    protected void init() {
        int w = Math.max(220, Math.min(320, width - 30));
        int h = panelHeight();
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        typeButton = Button.builder(typeText(), button -> {
            int next = (indexOfType(type) + 1) % TYPES.length;
            type = TYPES[next];
            button.setMessage(typeText());
            // 切换类型后旧目标不再适用，清空并要求重新选择
            target = "";
            if (targetField != null) {
                targetField.setValue("");
            }
            applyTypeDependentWidgetState();
            refreshSaveState();
        }).bounds(x + 10, y + 40, w - 20, 20).build();
        addRenderableWidget(typeButton);

        targetField = new EditBox(font, x + 10, y + 80, w - 100, 18, Component.translatable("gui.todolist.trigger.edit.target"));
        // 带 NBT 的变体目标可能较长，上限与触发器目标的存储宽度一致
        targetField.setMaxLength(TriggerTarget.MAX_LENGTH);
        targetField.setValue(target);
        targetField.setResponder(text -> {
            target = text;
            refreshSaveState();
        });
        addRenderableWidget(targetField);

        pickTargetButton = Button.builder(pickTargetText(), button -> openTargetSelector())
                .bounds(x + w - 84, y + 79, 74, 20).build();
        addRenderableWidget(pickTargetButton);

        countField = new EditBox(font, x + 10, y + 128, 80, 18, Component.translatable("gui.todolist.trigger.edit.count"));
        countField.setMaxLength(9);
        countField.setValue(String.valueOf(count));
        addRenderableWidget(countField);

        addRenderableWidget(Button.builder(Component.translatable("gui.todolist.trigger.edit.clear"), button -> {
            if (saveCallback != null) {
                saveCallback.accept(null);
            }
            onClose();
        }).bounds(x + 10, y + 162, 85, 20).build());

        saveButton = Button.builder(Component.translatable("gui.todolist.save"), button -> save())
                .bounds(x + w - 95, y + 162, 85, 20).build();
        addRenderableWidget(saveButton);

        applyTypeDependentWidgetState();
        refreshSaveState();
        setFocused(targetField);
        textInputReassert.armAfterInit();
    }

    /**
     * 按当前触发类型刷新依赖控件状态。
     * 获得进度触发器只会达成一次，因此数量固定为 1 且不可编辑。
     */
    private void applyTypeDependentWidgetState() {
        if (pickTargetButton != null) {
            pickTargetButton.setMessage(pickTargetText());
        }
        if (countField != null) {
            boolean countEditable = type != TaskTrigger.Type.ADVANCEMENT;
            countField.setEditable(countEditable);
            countField.active = countEditable;
            if (!countEditable) {
                count = 1;
                countField.setValue("1");
            }
        }
    }

    /**
     * 生成类型按钮显示文本。
     *
     * @return 本地化类型文本
     */
    private Component typeText() {
        return Component.translatable("gui.todolist.trigger.type." + type.name().toLowerCase(Locale.ROOT));
    }

    /**
     * 把触发类型映射为选择器目标类型。
     *
     * @param value 触发类型
     * @return 选择器目标类型
     */
    static ItemSelectorScreen.Kind selectorKind(TaskTrigger.Type value) {
        switch (value) {
            case BREAK_BLOCK:
                return ItemSelectorScreen.Kind.BLOCK;
            case KILL_ENTITY:
                return ItemSelectorScreen.Kind.ENTITY;
            case ADVANCEMENT:
                return ItemSelectorScreen.Kind.ADVANCEMENT;
            default:
                return ItemSelectorScreen.Kind.ITEM;
        }
    }

    /**
     * 生成目标选择按钮文本，按当前类型区分「选择物品 / 方块 / 实体 / 进度」。
     *
     * @return 本地化按钮文本
     */
    private Component pickTargetText() {
        return Component.translatable("gui.todolist.trigger.edit.pick." + selectorKind(type).name().toLowerCase(Locale.ROOT));
    }

    /**
     * 计算面板高度：底部预留两行提示（目标写法提示与收集范围说明）。
     *
     * @return 面板高度
     */
    private static int panelHeight() {
        return 214;
    }

    /**
     * 判断当前触发类型是否以物品为目标（收集 / 合成），这两类支持标签与带 NBT 的变体。
     *
     * @return 物品类触发类型返回 true
     */
    private boolean isItemBasedType() {
        return selectorKind(type) == ItemSelectorScreen.Kind.ITEM;
    }

    /**
     * 打开与当前触发类型匹配的目标选择器，选中后回填目标输入框。
     * 收集 / 合成类的选择器带「物品 / 标签 / 背包」三个来源页签，其余类型为单一来源。
     */
    private void openTargetSelector() {
        if (minecraft == null) {
            return;
        }
        ItemSelectorScreen.Kind kind = selectorKind(type);
        if (kind == ItemSelectorScreen.Kind.ITEM) {
            List<ItemSelectorScreen.Kind> tabs = List.of(
                    ItemSelectorScreen.Kind.ITEM, ItemSelectorScreen.Kind.ITEM_TAG, ItemSelectorScreen.Kind.INVENTORY_ITEM);
            minecraft.gui.setScreen(new ItemSelectorScreen(this, kind, this::applySelectedTarget, false, null, tabs));
        } else {
            minecraft.gui.setScreen(new ItemSelectorScreen(this, kind, this::applySelectedTarget, false));
        }
    }

    /**
     * 回填选择器选中的目标并刷新保存按钮。
     *
     * @param selected 选中的目标串（物品 ID、#标签 或带 NBT 的变体）
     */
    private void applySelectedTarget(String selected) {
        target = selected;
        if (targetField != null) {
            targetField.setValue(selected);
        }
        refreshSaveState();    }

    /**
     * 返回类型在轮换数组中的序号。
     *
     * @param value 目标类型
     * @return 序号
     */
    private static int indexOfType(TaskTrigger.Type value) {
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i] == value) {
                return i;
            }
        }
        return 0;
    }

    /**
     * 根据输入有效性刷新保存按钮状态：目标须写法合法，且目标形式受当前触发类型支持
     * （标签与带 NBT 的变体仅收集 / 合成类可用）。
     */
    private void refreshSaveState() {
        if (saveButton != null) {
            saveButton.active = isTargetAcceptable();
        }
    }

    /**
     * 判断当前输入的目标是否可以保存。
     *
     * @return 写法合法且类型支持时返回 true
     */
    private boolean isTargetAcceptable() {
        TriggerTarget parsed = TriggerTarget.parse(target);
        return parsed.isValid() && type != null && TriggerTarget.isSupported(type, parsed);
    }

    /**
     * 校验输入并回调保存；目标以规范化后的形式写入（NBT 键按字典序）。
     */
    private void save() {
        TriggerTarget parsed = TriggerTarget.parse(target);
        if (!parsed.isValid() || type == null || !TriggerTarget.isSupported(type, parsed)) {
            return;
        }
        if (saveCallback != null) {
            saveCallback.accept(new TaskTrigger(type, parsed.text(), resolveTargetCount(type, parseCount())));
        }
        onClose();
    }

    /**
     * 计算最终生效的目标数量：获得进度只会达成一次，数量恒为 1；其余类型至少为 1。
     *
     * @param value       触发类型
     * @param parsedCount 数量输入框解析出的值
     * @return 生效的目标数量
     */
    static int resolveTargetCount(TaskTrigger.Type value, int parsedCount) {
        if (value == TaskTrigger.Type.ADVANCEMENT) {
            return 1;
        }
        return Math.max(1, parsedCount);
    }

    /**
     * 解析数量输入，非法输入回退为 1。
     *
     * @return 目标数量
     */
    private int parseCount() {
        try {
            return Integer.parseInt(countField.getValue().trim());
        } catch (NumberFormatException | NullPointerException ignored) {
            return 1;
        }
    }

    /**
     * 目标输入框内回车直接保存。
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)
                && targetField != null && targetField.isFocused()) {
            if (saveButton != null && saveButton.active) {
                save();
                return true;
            }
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
     * 渲染编辑面板与字段标签。
     */
    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        // Background is drawn manually in render to keep cross-loader consistency.
    }

    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, com.todolist.config.ModConfig.getInstance().getBackgroundColor());
        int w = Math.max(220, Math.min(320, width - 30));
        int h = panelHeight();
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        context.fill(x, y, x + w, y + h, 0xE6161616);
        context.outline(x, y, w, h, 0xFF606060);

        context.text(font, title, x + 10, y + 10, 0xFFE0B240, false);
        context.text(font, Component.translatable("gui.todolist.trigger.edit.type_label"), x + 10, y + 30, 0xFFAAAAAA, false);
        context.text(font, Component.translatable("gui.todolist.trigger.edit.target_label"), x + 10, y + 70, 0xFFAAAAAA, false);
        renderResolvedTargetName(context, x, y, w);
        context.text(font, Component.translatable("gui.todolist.trigger.edit.count_label"), x + 10, y + 118, 0xFFAAAAAA, false);
        if (countField != null && countField.getValue().trim().isEmpty()) {
            context.text(font, Component.translatable("gui.todolist.trigger.edit.count_hint"), x + 96, y + 132, 0xFF777777, false);
        }
        if (isItemBasedType()) {
            context.text(font, Component.translatable("gui.todolist.trigger.edit.target_hint"),
                    x + 10, y + h - 24, 0xFF777777, false);
        }
        if (type == TaskTrigger.Type.ITEM_COLLECT) {
            context.text(font, Component.translatable("gui.todolist.trigger.edit.collect_scope_hint"), x + 10, y + h - 12, 0xFF777777, false);
        }
        super.extractRenderState(context, mouseX, mouseY, delta);
    }

    /**
     * 在目标输入框下方渲染当前目标的解析结果：合法时显示本地化名称（如「橡木木板」「任意木板」「治疗药水 II」，
     * 变体附 NBT 摘要）；写法非法或目标形式不受当前类型支持时改为红色提示。
     * 名称与输入相同时不渲染，避免重复信息；超宽文本按面板宽度截断。
     *
     * @param context 绘制上下文
     * @param x       面板左上角 x
     * @param y       面板左上角 y
     * @param w       面板宽度
     */
    private void renderResolvedTargetName(GuiGraphicsExtractor context, int x, int y, int w) {
        String trimmed = target == null ? "" : target.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        TriggerTarget parsed = TriggerTarget.parse(trimmed);
        if (!parsed.isValid()) {
            drawTargetLine(context, Component.translatable("gui.todolist.trigger.edit.target_invalid", abbreviate(trimmed))
                    .withStyle(ChatFormatting.RED), x, y, w);
            return;
        }
        if (type != null && !TriggerTarget.isSupported(type, parsed)) {
            drawTargetLine(context, Component.translatable("gui.todolist.trigger.edit.target_unsupported")
                    .withStyle(ChatFormatting.RED), x, y, w);
            return;
        }
        String displayName = TriggerTargetSupport.resolveTargetDisplayName(type, trimmed);
        if (displayName == null || displayName.isEmpty() || displayName.equals(trimmed)) {
            return;
        }
        String text = "↳ " + displayName;
        if (parsed.hasNbt()) {
            // 同名变体（如不同附魔的附魔书）靠 NBT 摘要区分
            text += "  " + abbreviate(trimmed);
        }
        drawTargetLine(context, Component.literal(text), x, y, w);
    }

    /**
     * 在目标输入框下方右对齐绘制一行说明，超宽时靠左并按面板宽度截断。
     *
     * @param context 绘制上下文
     * @param line    说明文本
     * @param x       面板左上角 x
     * @param y       面板左上角 y
     * @param w       面板宽度
     */
    private void drawTargetLine(GuiGraphicsExtractor context, Component line, int x, int y, int w) {
        int maxWidth = w - 20;
        String text = font.plainSubstrByWidth(line.getString(), maxWidth);
        int textWidth = font.width(text);
        int drawX = x + w - 10 - textWidth;
        if (drawX < x + 10) {
            drawX = x + 10;
        }
        context.text(font, Component.literal(text).withStyle(line.getStyle()), drawX, y + 101, 0xFF9CDF9C, false);
    }

    /**
     * 截断过长文本用于提示展示。
     *
     * @param text 原文
     * @return 截断后的文本
     */
    private static String abbreviate(String text) {
        return text.length() <= ABBREVIATE_LENGTH ? text : text.substring(0, ABBREVIATE_LENGTH) + "…";
    }

    /**
     * 返回保存按钮，供同包测试断言可用状态。
     *
     * @return 保存按钮
     */
    Button getSaveButtonForTest() {
        return saveButton;
    }

    /**
     * 返回目标输入框，供同包测试写入目标。
     *
     * @return 目标输入框
     */
    EditBox getTargetFieldForTest() {
        return targetField;
    }


    /**
     * 每帧回调：首帧重新拉起预聚焦输入框的文本输入（26.x setScreen 会无条件关闭，见 ScreenTextInputSupport）。
     */
    @Override
    public void tick() {
        super.tick();
        textInputReassert.tickAfterInit(this, targetField);
    }
}
