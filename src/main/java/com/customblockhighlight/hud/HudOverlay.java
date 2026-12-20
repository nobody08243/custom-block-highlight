package com.customblockhighlight.hud;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.HudNameMode;
import com.customblockhighlight.compat.BlockCompat;

/**
 * 右下角 HUD：第一行「透视 数量 | 扫描状态」，下面最多 8 行 方块名称 x,y,z。
 * hudNameMode 配置决定方块显示为 ID（minecraft:xxx）还是本地化名称（如 草方块）。
 *
 * 【移植边界】只用到 GuiGraphics.fill / drawString(Font, String, x, y, color, shadow) 和 Font.width/lineHeight，
 * 这些接口在 1.20~1.21.x 基本稳定；如果新版本改了文本绘制签名，只改这里。
 */
public final class HudOverlay {
	private static final int MAX_LINES = 8;
	private static final int PAD = 4;
	private static final Map<Identifier, String> NAME_CACHE = new HashMap<>();

	private HudOverlay() {
	}

	public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker ignored) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui
				|| !Configs.Generic.ENABLED.getBooleanValue()
				|| !Configs.Generic.SHOW_HUD.getBooleanValue()) {
			return;
		}

		// 光影模式下的 2D 投影方块框（无光影时为空操作）
		ProjectedBoxes.render(graphics);

		var hits = BlockScanner.hits();
		int shown = Math.min(hits.size(), MAX_LINES);
		int lh = client.font.lineHeight + 1;
		int lines = 1 + shown + (hits.size() > shown ? 1 : 0);

		String status = BlockScanner.status();
		if (status.length() > 72) {
			status = status.substring(0, 71) + "…";
		}
		String head = "透视 " + hits.size() + " | " + status;

		int maxW = client.font.width(head);
		for (int i = 0; i < shown; i++) {
			maxW = Math.max(maxW, client.font.width(formatLine(hits.get(i))));
		}
		if (hits.size() > shown) {
			maxW = Math.max(maxW, client.font.width("…+" + (hits.size() - shown)));
		}

		int boxW = maxW + PAD * 2;
		int boxH = lines * lh + PAD * 2 - 1;
		int x1 = client.getWindow().getGuiScaledWidth() - 3 - boxW;
		int y1 = client.getWindow().getGuiScaledHeight() - 3 - boxH;
		int x2 = client.getWindow().getGuiScaledWidth() - 3;
		int y2 = client.getWindow().getGuiScaledHeight() - 3;

		graphics.fill(x1, y1, x2, y2, 0xB0000000);

		int y = y1 + PAD;
		int textX = x1 + PAD;
		graphics.drawString(client.font, head, textX, y, 0xFF7FDBFF, true);
		y += lh;
		for (int i = 0; i < shown; i++) {
			graphics.drawString(client.font, formatLine(hits.get(i)), textX, y, 0xFFFFFFFF, true);
			y += lh;
		}
		if (hits.size() > shown) {
			graphics.drawString(client.font, "…+" + (hits.size() - shown), textX, y, 0xFFAAAAAA, true);
		}
	}

	private static String formatLine(BlockScanner.Hit hit) {
		return label(hit.blockId()) + "  " + hit.pos().getX() + "," + hit.pos().getY() + "," + hit.pos().getZ();
	}

	private static String label(Identifier id) {
		if (Configs.Generic.HUD_NAME_MODE.getOptionListValue() != HudNameMode.NAME) {
			return id.toString();
		}
		return NAME_CACHE.computeIfAbsent(id, key -> {
			String name = BlockCompat.blockOptional(key).map(BlockCompat::displayName).orElse("");
			return name.isEmpty() ? key.toString() : name;
		});
	}
}
