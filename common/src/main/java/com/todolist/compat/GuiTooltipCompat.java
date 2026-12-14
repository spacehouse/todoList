package com.todolist.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * 物品悬浮提示绘制的版本兼容入口。
 *
 * <p>主源码树用于 1.21.1~1.21.5（{@code renderTooltip} 直接绘制）；
 * 1.21.6+ 由 {@code v1_21_6} 覆盖为延迟帧提示接口。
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
    public static void drawItemTooltip(GuiGraphics context, Font font, ItemStack stack, int mouseX, int mouseY) {
        context.renderTooltip(font, stack, mouseX, mouseY);
    }
}
