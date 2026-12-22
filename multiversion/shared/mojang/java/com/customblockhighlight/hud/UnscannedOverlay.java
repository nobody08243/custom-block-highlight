package com.customblockhighlight.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Lang;

/**
 * 右上角「未扫描区块 N」提示：只显示剩余区块数（不显示百分比）。
 * 大选区优化模式下 N = 待处理区块队列剩余数；普通模式 = 选区总区块数 - 已处理数。
 * 剩余 0、打开界面、F1 隐藏界面或总开关关闭时自动隐藏。
 */
public final class UnscannedOverlay {
	private UnscannedOverlay() {
	}

	public static void render(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui || client.screen != null
				|| !Configs.Generic.ENABLED.getBooleanValue()) {
			return;
		}
		int remaining = BlockScanner.unscannedChunks();
		if (remaining <= 0) {
			return;
		}
		Font font = client.font;
		int guiW = client.getWindow().getGuiScaledWidth();
		String text = Lang.t("customblockhighlight.hud.unscanned", remaining);
		int textW = font.width(text);
		int right = guiW - 3;
		int left = Math.max(2, right - textW - 6);
		int top = 3;
		int height = font.lineHeight + 4;
		graphics.fill(left, top, right, top + height, 0xB0000000);
		graphics.drawString(font, text, left + 3, top + 2, 0xFFFFE066, true);
	}
}
