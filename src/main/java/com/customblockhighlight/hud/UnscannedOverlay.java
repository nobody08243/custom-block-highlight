package com.customblockhighlight.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Lang;

/**
 * 右上角「未扫描区块」提示：选区很大还没扫完时显示剩余区块数与进度，扫完自动消失。
 * 打开任何界面（背包、聊天、投影/配置界面）或按 F1 隐藏时也自动隐藏。
 */
public final class UnscannedOverlay {
	private UnscannedOverlay() {
	}

	public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker ignored) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui || client.screen != null
				|| !Configs.Generic.ENABLED.getBooleanValue()) {
			return;
		}
		int remaining = BlockScanner.unscannedChunks();
		if (remaining <= 0 || BlockScanner.isScanComplete()) {
			return;
		}
		Font font = client.font;
		String text = Lang.t("customblockhighlight.hud.unscanned", remaining, BlockScanner.scanPercent());
		int textW = font.width(text);
		int guiW = client.getWindow().getGuiScaledWidth();
		int x2 = guiW - 4;
		int x1 = x2 - textW - 8;
		int y1 = 4;
		int y2 = y1 + font.lineHeight + 6;
		graphics.fill(x1, y1, x2, y2, 0xB0000000);
		graphics.drawString(font, text, x1 + 4, y1 + 3, 0xFFFFC857, true);
	}
}
