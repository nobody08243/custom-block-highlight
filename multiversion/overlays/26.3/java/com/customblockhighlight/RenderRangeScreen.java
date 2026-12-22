package com.customblockhighlight;

import org.lwjgl.glfw.GLFW;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.util.input.KeyCodes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** 渲染范围界面：X/Y/Z 轴、全部/单层/范围/此层以下/此层以上、跟随玩家、设为此处和热键绑定。只过滤显示，不影响扫描。 */
public class RenderRangeScreen extends Screen {
	private final Screen parent;
	private ConfigHotkey capturing;
	private EditBox layerBox;
	private EditBox minBox;
	private EditBox maxBox;
	private boolean updatingBox;

	public RenderRangeScreen(Screen parent) {
		super(Lang.c("customblockhighlight.gui.range.title"));
		this.parent = parent;
	}

	private Button addBtn(Component msg, java.util.function.Consumer<Button> onClick, int x, int y, int w, int h) {
		Button b = Button.builder(msg, btn -> onClick.accept(btn)).bounds(x, y, w, h).build();
		addRenderableWidget(b);
		return b;
	}

	private EditBox field(int x, int y, int w, String name) {
		EditBox e = new EditBox(this.font, x, y, w, 20, Component.literal(name));
		e.setMaxLength(12);
		addRenderableWidget(e);
		return e;
	}
	private void setField(EditBox e, String s) { e.setValue(s); }
	private void onField(EditBox e, java.util.function.Consumer<String> c) { e.setResponder(c); }

	private void center(GuiGraphicsExtractor g, String s, int cx, int y, int color) { g.text(this.font, s, cx - this.font.width(s) / 2, y, color, false); }
	private void left(GuiGraphicsExtractor g, String s, int x, int y, int color) { g.text(this.font, s, x, y, color, false); }

	@Override
	protected void init() {
		int cx = this.width / 2;
		int x = cx - 150;
		int y = 42;

		addBtn(modeText(), b -> { Configs.Generic.RANGE_MODE.setOptionListValue(RangeFilter.mode().cycle(true)); RangeFilter.changed(); this.rebuildWidgets(); }, x, y, 180, 20);
		addBtn(axisText(), b -> { Configs.Generic.RANGE_AXIS.setOptionListValue(RangeFilter.axis().cycle(true)); RangeFilter.changed(); this.rebuildWidgets(); }, x + 186, y, 114, 20);
		y += 28;

		RangeMode mode = RangeFilter.mode();
		if (mode == RangeMode.SINGLE || mode == RangeMode.BELOW || mode == RangeMode.ABOVE) {
			addBtn(Component.literal("-"), b -> { Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			layerBox = field(x + 98, y, 76, "layer");
			setField(layerBox, String.valueOf(Configs.Generic.RANGE_LAYER.getIntegerValue()));
			onField(layerBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_LAYER); });
			addBtn(Component.literal("+"), b -> { Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
			addBtn(Lang.c("customblockhighlight.gui.range.set_here"), b -> { RangeFilter.setHere(); syncBoxes(); }, x + 206, y, 94, 20);
			y += 28;
		} else if (mode == RangeMode.RANGE) {
			minBox = field(x + 98, y, 76, "min");
			setField(minBox, String.valueOf(Configs.Generic.RANGE_MIN.getIntegerValue()));
			onField(minBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_MIN); });
			addBtn(Component.literal("-"), b -> { Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			addBtn(Component.literal("+"), b -> { Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
			addBtn(hotkeyBoundaryText(), b -> { boolean next = !Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue(); Configs.Generic.RANGE_HOTKEY_HIGH.setBooleanValue(next); Configs.saveToFile(); b.setMessage(hotkeyBoundaryText()); }, x + 206, y, 94, 20);
			y += 26;
			addBtn(Component.literal("-"), b -> { Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() - 1); RangeFilter.changed(); syncBoxes(); }, x + 70, y, 24, 20);
			maxBox = field(x + 98, y, 76, "max");
			setField(maxBox, String.valueOf(Configs.Generic.RANGE_MAX.getIntegerValue()));
			onField(maxBox, s -> { if (!updatingBox) applyNumber(s, Configs.Generic.RANGE_MAX); });
			addBtn(Component.literal("+"), b -> { Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() + 1); RangeFilter.changed(); syncBoxes(); }, x + 178, y, 24, 20);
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

		addBtn(Lang.c("customblockhighlight.gui.range.done"), b -> { onClose(); }, cx - 50, Math.min(this.height - 30, y), 100, 20);
	}

	private Component modeText() { return Lang.c("customblockhighlight.gui.range.mode", RangeFilter.mode().getDisplayName()); }
	private Component axisText() { return Lang.c("customblockhighlight.gui.range.axis", RangeFilter.axis().getDisplayName()); }
	private Component followText() { return Lang.c(Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue() ? "customblockhighlight.gui.range.follow_on" : "customblockhighlight.gui.range.follow_off"); }
	private Component hotkeyBoundaryText() { return Lang.c(Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue() ? "customblockhighlight.gui.range.hotkey_boundary_high" : "customblockhighlight.gui.range.hotkey_boundary_low"); }

	private Component hotkeyText(String key, ConfigHotkey hotkey) {
		String bound = hotkey.getStringValue();
		if (capturing == hotkey) {
			return Lang.c("customblockhighlight.gui.range.hotkey_capturing");
		}
		if (bound == null || bound.isEmpty()) {
			return Lang.c(key, Lang.c("customblockhighlight.gui.range.hotkey_none"));
		}
		return Lang.c(key, Component.literal(bound));
	}

	private void startCapture(ConfigHotkey hotkey) {
		this.capturing = hotkey;
		this.rebuildWidgets();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.capturing != null) {
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				this.capturing = null;
				this.rebuildWidgets();
				return true;
			}
			String name = KeyCodes.getNameForKey(event.key());
			if (name != null && !name.isEmpty()) {
				this.capturing.setValueFromString(name);
				Configs.saveToFile();
			}
			this.capturing = null;
			this.rebuildWidgets();
			return true;
		}
		return super.keyPressed(event);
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
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
	public void onClose() {
		Configs.saveToFile();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
