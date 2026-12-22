package com.customblockhighlight.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.HudNameMode;
import com.customblockhighlight.Lang;
import com.customblockhighlight.ScanMode;
import com.customblockhighlight.compat.BlockCompat;

/**
 * 右下角 HUD：
 *   第一行「透视 数量 | 扫描状态」
 *   下面最多 8 行 方块名称 x,y,z
 * hudNameMode 配置决定方块显示为 ID（minecraft:xxx）还是本地化名称（如 草方块）。
 * 面板宽度有上限（不超过屏幕宽度的 42%，最多 260 像素），文字过长时截断加省略号，
 * 坐标保持可见（先截断名称）。打开任何界面 / F1 隐藏界面时自动隐藏。
 *
 * 【移植边界】只用到 GuiGraphics.fill / drawString(Font, String, x, y, color, shadow) 和 Font.width/lineHeight/plainSubstrByWidth。
 */
public final class HudOverlay {
	private static final int MAX_LINES = 8;
	private static final int PAD = 4;
	private static final int MIN_PANEL_W = 110;
	private static final int MAX_PANEL_W = 260;
	private static final float MAX_SCREEN_FRACTION = 0.42f;
	private static final int COLOR_HEAD = 0xFF7FDBFF;
	private static final int COLOR_RECORDED = 0xFF9BE28B;
	private static final int COLOR_LINE = 0xFFFFFFFF;
	private static final int COLOR_MORE = 0xFFAAAAAA;
	private static final Map<Identifier, String> NAME_CACHE = new HashMap<>();

	private HudOverlay() {
	}

	// 统一入口：画右上角未扫描提示与右下角 HUD。
	public static void renderAll(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
		UnscannedOverlay.render(graphics);
		render(graphics, delta);
	}

	public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker ignored) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui || client.screen != null
				|| !Configs.Generic.ENABLED.getBooleanValue()
				|| !Configs.Generic.SHOW_HUD.getBooleanValue()) {
			return;
		}
		Font font = client.font;
		int guiW = client.getWindow().getGuiScaledWidth();
		int capW = Math.max(MIN_PANEL_W, Math.min(MAX_PANEL_W, (int) (guiW * MAX_SCREEN_FRACTION)));

		// 只列出玩家标记的方块（目标列表 / 显式开启的水、岩浆检测）；含水检测带出来的额外方块不列
		List<BlockScanner.Hit> all = BlockScanner.hits();
		List<BlockScanner.Hit> hits = new ArrayList<>(all.size());
		for (BlockScanner.Hit h : all) {
			if (BlockScanner.isMarkedId(h.blockId())) {
				hits.add(h);
			}
		}
		int shown = Math.min(hits.size(), MAX_LINES);
		List<String> texts = new ArrayList<>(MAX_LINES + 3);
		List<Integer> colors = new ArrayList<>(MAX_LINES + 3);

		texts.add(clip(font, Lang.t("customblockhighlight.hud.head", hits.size(), BlockScanner.status()), capW));
		colors.add(COLOR_HEAD);
		// 已记录只在投影选区模式显示；玩家周围模式没有累计意义，不显示这一行
		if (Configs.Generic.SCAN_MODE.getOptionListValue() == ScanMode.SELECTION) {
			texts.add(clip(font, Lang.t("customblockhighlight.hud.recorded", BlockScanner.recordedCount()), capW));
			colors.add(COLOR_RECORDED);
		}
		for (int i = 0; i < shown; i++) {
			texts.add(clipLine(font, hits.get(i), capW));
			colors.add(COLOR_LINE);
		}
		if (hits.size() > shown) {
			texts.add("…+" + (hits.size() - shown));
			colors.add(COLOR_MORE);
		}

		int maxW = 0;
		for (String t : texts) {
			maxW = Math.max(maxW, font.width(t));
		}
		maxW = Math.min(maxW, capW);

		int lh = font.lineHeight + 1;
		int boxW = maxW + PAD * 2;
		int boxH = texts.size() * lh + PAD * 2 - 1;
		int x2 = guiW - 3;
		int y2 = client.getWindow().getGuiScaledHeight() - 3;
		int x1 = x2 - boxW;
		int y1 = y2 - boxH;

		graphics.fill(x1, y1, x2, y2, 0xB0000000);

		int y = y1 + PAD;
		int textX = x1 + PAD;
		for (int i = 0; i < texts.size(); i++) {
			graphics.drawString(font, texts.get(i), textX, y, colors.get(i), true);
			y += lh;
		}
	}

	/** 一行方块：名称过长时只截名称，坐标始终保留。 */
	private static String clipLine(Font font, BlockScanner.Hit hit, int maxW) {
		String coords = hit.pos().getX() + "," + hit.pos().getY() + "," + hit.pos().getZ();
		String name = label(hit.blockId());
		int gap = 6;
		int coordsW = font.width(coords);
		int nameMax = maxW - coordsW - gap;
		if (nameMax < 24) {
			return clip(font, name + "  " + coords, maxW);
		}
		if (font.width(name) > nameMax) {
			name = clip(font, name, nameMax);
		}
		String line = name + "  " + coords;
		return font.width(line) > maxW ? clip(font, line, maxW) : line;
	}

	private static String clip(Font font, String s, int maxW) {
		if (font.width(s) <= maxW) {
			return s;
		}
		String ellipsis = "…";
		int room = Math.max(0, maxW - font.width(ellipsis));
		return font.plainSubstrByWidth(s, room) + ellipsis;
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
