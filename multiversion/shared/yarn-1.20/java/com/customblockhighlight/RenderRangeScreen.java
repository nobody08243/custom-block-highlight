package com.customblockhighlight;

import org.lwjgl.glfw.GLFW;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.util.KeyCodes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** 渲染范围界面：X/Y/Z 轴、全部/单层/范围/此层以下/此层以上、跟随玩家、设为此处和热键绑定。只过滤显示，不影响扫描。 */
public class RenderRangeScreen extends Screen {
	private final Screen parent;
	private ConfigHotkey capturing;
	private TextFieldWidget layerBox;
	private TextFieldWidget minBox;
	private TextFieldWidget maxBox;
	private boolean updatingBox;

	public RenderRangeScreen(Screen parent) {
		super(Lang.c("customblockhighlight.gui.range.title"));
		this.parent = parent;
	}

	private ButtonWidget addBtn(Text msg, java.util.function.Consumer<ButtonWidget> onClick, int x, int y, int w, int h) {
		ButtonWidget b = ButtonWidget.builder(msg, btn -> onClick.accept(btn)).dimensions(x, y, w, h).build();
		addDrawableChild(b);
		return b;
	}

	private TextFieldWidget field(int x, int y, int w, String name) {
		TextFieldWidget e = new TextFieldWidget(this.textRenderer, x, y, w, 20, Text.literal(name));
		e.setMaxLength(12);
		addDrawableChild(e);
		return e;
	}
	private void setField(TextFieldWidget e, String s) { e.setText(s); }
	private void onField(TextFieldWidget e, java.util.function.Consumer<String> c) { e.setChangedListener(c); }

	private void center(DrawContext g, String s, int cx, int y, int color) { g.drawText(this.textRenderer, s, cx - this.textRenderer.getWidth(s) / 2, y, color, false); }
	private void left(DrawContext g, String s, int x, int y, int color) { g.drawText(this.textRenderer, s, x, y, color, false); }

	@Override
	protected void init() {
		int cx = this.width / 2;
		int x = cx - 150;
		int y = 42;

		addBtn(modeText(), b -> { Configs.Generic.RANGE_MODE.setOptionListValue(RangeFilter.mode().cycle(true)); RangeFilter.changed(); this.clearAndInit(); }, x, y, 180, 20);
		addBtn(axisText(), b -> { Configs.Generic.RANGE_AXIS.setOptionListValue(RangeFilter.axis().cycle(true)); RangeFilter.changed(); this.clearAndInit(); }, x + 186, y, 114, 20);
		y += 28;

		RangeMode mode = RangeFilter.mode();
		if (mode == RangeMode.SINGLE || mode == RangeMode.BELOW || mode == RangeMode.ABOVE) {
			addBtn(Text.literal("-"), b -> { Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			layerBox = field(x + 98, y, 76, "layer");
			setField(layerBox, String.valueOf(Configs.Generic.RANGE_LAYER.getIntegerValue()));
			onField(layerBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_LAYER); });
			addBtn(Text.literal("+"), b -> { Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
			addBtn(Lang.c("customblockhighlight.gui.range.set_here"), b -> { RangeFilter.setHere(); syncBoxes(); }, x + 206, y, 94, 20);
			y += 28;
		} else if (mode == RangeMode.RANGE) {
			minBox = field(x + 98, y, 76, "min");
			setField(minBox, String.valueOf(Configs.Generic.RANGE_MIN.getIntegerValue()));
			onField(minBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_MIN); });
			addBtn(Text.literal("-"), b -> { Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			addBtn(Text.literal("+"), b -> { Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
			addBtn(hotkeyBoundaryText(), b -> { boolean next = !Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue(); Configs.Generic.RANGE_HOTKEY_HIGH.setBooleanValue(next); Configs.saveToFile(); b.setMessage(hotkeyBoundaryText()); }, x + 206, y, 94, 20);
			y += 26;
			addBtn(Text.literal("-"), b -> { Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			maxBox = field(x + 98, y, 76, "max");
			setField(maxBox, String.valueOf(Configs.Generic.RANGE_MAX.getIntegerValue()));
			onField(maxBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_MAX); });
			addBtn(Text.literal("+"), b -> { Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
			y += 28;
			addBtn(Lang.c("customblockhighlight.gui.range.set_here"), b -> { RangeFilter.setHere(); syncBoxes(); }, x, y, 120, 20);
			y += 26;
		}

		if (mode != RangeMode.ALL) {
			addBtn(followText(), b -> { boolean next = !Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue(); Configs.Generic.RANGE_FOLLOW_PLAYER.setBooleanValue(next); Configs.saveToFile(); RangeFilter.changed(); b.setMessage(followText()); }, x, y, 150, 20);
			y += 28;
		}

		addBtn(hotkeyText("customblockhighlight.gui.range.hotkey.mode", Configs.Generic.RANGE_MODE_NEXT), b -> { startCapture(Configs.Generic.RANGE_MODE_NEXT); }, x, y, 300, 20);
		y += 24;
		addBtn(hotkeyText("customblockhighlight.gui.range.hotkey.up", Configs.Generic.RANGE_LAYER_UP), b -> { startCapture(Configs.Generic.RANGE_LAYER_UP); }, x, y, 300, 20);
		y += 24;
		addBtn(hotkeyText("customblockhighlight.gui.range.hotkey.down", Configs.Generic.RANGE_LAYER_DOWN), b -> { startCapture(Configs.Generic.RANGE_LAYER_DOWN); }, x, y, 300, 20);
		y += 24;
		addBtn(hotkeyText("customblockhighlight.gui.range.hotkey.set_here", Configs.Generic.RANGE_SET_HERE), b -> { startCapture(Configs.Generic.RANGE_SET_HERE); }, x, y, 300, 20);
		y += 30;

		addBtn(Lang.c("customblockhighlight.gui.range.done"), b -> { close(); }, cx - 50, Math.min(this.height - 30, y), 100, 20);
	}

	private Text modeText() { return Lang.c("customblockhighlight.gui.range.mode", RangeFilter.mode().getDisplayName()); }
	private Text axisText() { return Lang.c("customblockhighlight.gui.range.axis", RangeFilter.axis().getDisplayName()); }
	private Text followText() { return Lang.c(Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue() ? "customblockhighlight.gui.range.follow_on" : "customblockhighlight.gui.range.follow_off"); }
	private Text hotkeyBoundaryText() { return Lang.c(Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue() ? "customblockhighlight.gui.range.hotkey_boundary_high" : "customblockhighlight.gui.range.hotkey_boundary_low"); }

	private Text hotkeyText(String key, ConfigHotkey hotkey) {
		String bound = hotkey.getStringValue();
		if (capturing == hotkey) {
			return Lang.c("customblockhighlight.gui.range.hotkey_capturing");
		}
		if (bound == null || bound.isEmpty()) {
			return Lang.c(key, Lang.c("customblockhighlight.gui.range.hotkey_none"));
		}
		return Lang.c(key, Text.literal(bound));
	}

	private void startCapture(ConfigHotkey hotkey) {
		this.capturing = hotkey;
		this.clearAndInit();
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (this.capturing != null) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				this.capturing = null;
				this.clearAndInit();
				return true;
			}
			String name = KeyCodes.getNameForKey(keyCode);
			if (name != null && !name.isEmpty()) {
				this.capturing.setValueFromString(name);
				Configs.saveToFile();
			}
			this.capturing = null;
			this.clearAndInit();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	private void applyNumber(String raw, fi.dy.masa.malilib.config.options.ConfigInteger option) {
		if (raw == null) return;
		String s = raw.trim();
		if (s.isEmpty() || s.equals("-")) return;
		try {
			int v = Integer.parseInt(s);
			v = Math.max(ConfigDefaults.RANGE_COORD_MIN, Math.min(ConfigDefaults.RANGE_COORD_MAX, v));
			option.setIntegerValue(v);
			RangeFilter.changed();
		} catch (NumberFormatException ignored) {}
	}

	private void syncBoxes() {
		updatingBox = true;
		try {
			if (layerBox != null) setField(layerBox, String.valueOf(Configs.Generic.RANGE_LAYER.getIntegerValue()));
			if (minBox != null) setField(minBox, String.valueOf(Configs.Generic.RANGE_MIN.getIntegerValue()));
			if (maxBox != null) setField(maxBox, String.valueOf(Configs.Generic.RANGE_MAX.getIntegerValue()));
		} finally {
			updatingBox = false;
		}
	}

	@Override
	public void render(DrawContext graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		center(graphics, this.title.getString(), cx, 14, 0xFFFFFFFF);
		RangeMode mode = RangeFilter.mode();
		if (mode == RangeMode.SINGLE || mode == RangeMode.BELOW || mode == RangeMode.ABOVE) {
			left(graphics, Lang.t("customblockhighlight.gui.range.layer_label", RangeFilter.axis().getDisplayName()), cx - 150, 42 + 28 + 5, 0xFFE8E8E8);
		} else if (mode == RangeMode.RANGE) {
			left(graphics, Lang.t("customblockhighlight.gui.range.min_label", RangeFilter.axis().getDisplayName()), cx - 150, 42 + 28 + 5, 0xFFE8E8E8);
			left(graphics, Lang.t("customblockhighlight.gui.range.max_label", RangeFilter.axis().getDisplayName()), cx - 150, 42 + 54 + 5, 0xFFE8E8E8);
		}
		center(graphics, Lang.t("customblockhighlight.gui.range.note"), cx, this.height - 42, 0xFFAAAAAA);
		if (this.capturing != null) {
			center(graphics, Lang.t("customblockhighlight.gui.range.hotkey_hint"), cx, this.height - 28, 0xFFFFE066);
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
