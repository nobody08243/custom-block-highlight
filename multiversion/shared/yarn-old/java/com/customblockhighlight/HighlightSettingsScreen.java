package com.customblockhighlight;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** 高亮设置界面：高亮样式、填充透明度、边框粗细 + 实时预览。 */
public class HighlightSettingsScreen extends Screen {
	private final Screen parent;

	public HighlightSettingsScreen(Screen parent) {
		super(Lang.c("customblockhighlight.gui.highlight.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int x = cx - 120;
		int y = 54;

		addDrawableChild(ButtonWidget.builder(styleText(), b -> { HighlightStyle cur = currentStyle(); Configs.Generic.HIGHLIGHT_STYLE.setOptionListValue(cur.cycle(true)); Configs.saveToFile(); b.setMessage(styleText()); }).dimensions(x, y, 240, 20).build());
		y += 28;

		addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> { adjustOpacity(-5); }).dimensions(x, y, 28, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> { adjustOpacity(5); }).dimensions(x + 212, y, 28, 20).build());
		y += 28;

		addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> { adjustWidth(-1); }).dimensions(x, y, 28, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> { adjustWidth(1); }).dimensions(x + 212, y, 28, 20).build());
		y += 36;

		addDrawableChild(ButtonWidget.builder(Lang.c("customblockhighlight.gui.highlight.done"), b -> { close(); }).dimensions(cx - 50, Math.min(this.height - 32, y + 120), 100, 20).build());
	}

	private static HighlightStyle currentStyle() {
		Object v = Configs.Generic.HIGHLIGHT_STYLE.getOptionListValue();
		return v instanceof HighlightStyle s ? s : HighlightStyle.BOTH;
	}

	private Text styleText() {
		return Lang.c("customblockhighlight.gui.highlight.style", currentStyle().getDisplayName());
	}

	private void adjustOpacity(int delta) {
		int v = Configs.Generic.HIGHLIGHT_FILL_OPACITY.getIntegerValue() + delta;
		v = Math.max(ConfigDefaults.HIGHLIGHT_FILL_OPACITY_MIN,
				Math.min(ConfigDefaults.HIGHLIGHT_FILL_OPACITY_MAX, v));
		Configs.Generic.HIGHLIGHT_FILL_OPACITY.setIntegerValue(v);
		Configs.saveToFile();
	}

	private void adjustWidth(int delta) {
		int v = Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.getIntegerValue() + delta;
		v = Math.max(ConfigDefaults.HIGHLIGHT_OUTLINE_WIDTH_MIN,
				Math.min(ConfigDefaults.HIGHLIGHT_OUTLINE_WIDTH_MAX, v));
		Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.setIntegerValue(v);
		Configs.saveToFile();
	}

	private void drawCentered(DrawContext graphics, Text text, int y, int color) {
		graphics.drawText(this.textRenderer, text, this.width / 2 - this.textRenderer.getWidth(text) / 2, y, color, false);
	}

	@Override
	public void render(DrawContext graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		drawCentered(graphics, this.title, 20, 0xFFFFFFFF);
		drawCentered(graphics, Text.literal(Lang.t("customblockhighlight.gui.highlight.fill_opacity", Configs.Generic.HIGHLIGHT_FILL_OPACITY.getIntegerValue())), 88, 0xFFE8E8E8);
		drawCentered(graphics, Text.literal(Lang.t("customblockhighlight.gui.highlight.outline_width", Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.getIntegerValue())), 116, 0xFFE8E8E8);

		int pvY = 54 + 56 + 32;
		drawCentered(graphics, Lang.c("customblockhighlight.gui.highlight.preview"), 142, 0xFFAAAAAA);
		int size = 54;
		int x1 = cx - size / 2;
		int y1 = pvY + 16;
		int x2 = x1 + size;
		int y2 = y1 + size;
		int color = Targets.DEFAULT_COLOR;
		for (int c : Targets.colorMap().values()) {
			color = c;
			break;
		}
		int alpha = (color >>> 24) & 0xFF;
		if (alpha < 13) {
			alpha = (int) (0.45f * 255);
		}
		float opacity = Configs.Generic.HIGHLIGHT_FILL_OPACITY.getIntegerValue() / 100f;
		int fillA = Math.max(0, Math.min(255, Math.round(alpha * opacity)));
		HighlightStyle style = currentStyle();
		if (style != HighlightStyle.OUTLINE && fillA > 0) {
			graphics.fill(x1, y1, x2, y2, (fillA << 24) | (color & 0xFFFFFF));
		}
		if (style != HighlightStyle.FILL) {
			int w = Math.max(1, Math.min(4, Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.getIntegerValue()));
			int lineColor = 0xE6000000 | (color & 0xFFFFFF);
			graphics.fill(x1, y1, x2, y1 + w, lineColor);
			graphics.fill(x1, y2 - w, x2, y2, lineColor);
			graphics.fill(x1, y1, x1 + w, y2, lineColor);
			graphics.fill(x2 - w, y1, x2, y2, lineColor);
		}
	}

	@Override
	public void close() {
		Configs.saveToFile();
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
