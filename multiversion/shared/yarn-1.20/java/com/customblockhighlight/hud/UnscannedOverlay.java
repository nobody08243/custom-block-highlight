package com.customblockhighlight.hud;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Lang;
import com.customblockhighlight.ScanMode;

public final class UnscannedOverlay {
	private static final int MAX_ENTRIES = 3;

	private UnscannedOverlay() {
	}

	public static void render(DrawContext graphics) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.options.hudHidden || client.currentScreen != null
				|| !Configs.Generic.ENABLED.getBooleanValue()
				|| !Configs.Generic.SHOW_HUD.getBooleanValue()
				|| Configs.Generic.SCAN_MODE.getOptionListValue() != ScanMode.SELECTION) {
			return;
		}
		int remaining = BlockScanner.unscannedChunks();
		if (remaining <= 0) {
			return;
		}
		TextRenderer font = client.textRenderer;
		int guiW = client.getWindow().getScaledWidth();
		List<String> lines = new ArrayList<>(MAX_ENTRIES + 1);
		lines.add(Lang.t("customblockhighlight.hud.unscanned", remaining));
		List<int[]> positions = BlockScanner.nearestUnscannedChunks(client, MAX_ENTRIES);
		for (int[] p : positions) {
			lines.add(Lang.t("customblockhighlight.hud.unscanned_entry", p[0], p[1], p[0] << 4, p[1] << 4));
		}
		int maxW = 0;
		for (String s : lines) {
			maxW = Math.max(maxW, font.getWidth(s));
		}
		int right = guiW - 3;
		int left = Math.max(2, right - maxW - 6);
		int lineH = font.fontHeight + 1;
		int top = 3;
		int height = lines.size() * lineH + 4;
		graphics.fill(left, top, right, top + height, 0x90000000);
		int y = top + 2;
		for (int i = 0; i < lines.size(); i++) {
			int color = i == 0 ? 0xFFFFE066 : 0xFFD8D8D8;
			graphics.drawText(font, lines.get(i), left + 3, y, color, true);
			y += lineH;
		}
	}
}
