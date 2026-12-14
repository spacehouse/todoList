package com.todolist.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * 物品悬浮提示绘制的版本兼容入口（26.x 形态：GuiGraphicsExtractor 延迟帧提示接口）。
 */
public final class GuiTooltipCompat {
    private GuiTooltipCompat() {
    }

    /**
     * 在当前帧绘制物品原生悬浮提示。
     *
     * @param context 绘制上下文
     * @param font    字体
     * @param stack   物品堆
     * @param mouseX  鼠标 X
     * @param mouseY  鼠标 Y
     */
    public static void drawItemTooltip(GuiGraphicsExtractor context, Font font, ItemStack stack, int mouseX, int mouseY) {
        context.setTooltipForNextFrame(font, stack, mouseX, mouseY);
    }
}
