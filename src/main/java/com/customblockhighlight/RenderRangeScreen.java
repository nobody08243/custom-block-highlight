package com.customblockhighlight;

import org.lwjgl.glfw.GLFW;

import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.util.KeyCodes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * 渲染范围界面：参考投影的渲染层，支持 X/Y/Z 轴、全部/单层/范围/此层以下/此层以上、
 * 跟随玩家、设为此处和 4 个可绑定热键。只过滤显示，不影响扫描、校验和已记录。
 */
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

	@Override
	protected void init() {
		int cx = this.width / 2;
		int x = cx - 150;
		int y = 42;

		addRenderableWidget(Button.builder(modeText(), b -> {
			Configs.Generic.RANGE_MODE.setOptionListValue(RangeFilter.mode().cycle(true));
			RangeFilter.changed();
			this.rebuildWidgets();
		}).bounds(x, y, 180, 20).build());
		addRenderableWidget(Button.builder(axisText(), b -> {
			Configs.Generic.RANGE_AXIS.setOptionListValue(RangeFilter.axis().cycle(true));
			RangeFilter.changed();
			this.rebuildWidgets();
		}).bounds(x + 186, y, 114, 20).build());
		y += 28;

		RangeMode mode = RangeFilter.mode();
		if (mode == RangeMode.SINGLE || mode == RangeMode.BELOW || mode == RangeMode.ABOVE) {
			addRenderableWidget(Button.builder(Component.literal("-"), b -> {
				Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() - 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 70, y, 24, 20).build());
			layerBox = new EditBox(this.font, x + 98, y, 76, 20, Component.literal("layer"));
			layerBox.setMaxLength(12);
			layerBox.setValue(String.valueOf(Configs.Generic.RANGE_LAYER.getIntegerValue()));
			layerBox.setResponder(s -> {
				if (!updatingBox) {
					applyNumber(s, Configs.Generic.RANGE_LAYER);
				}
			});
			addRenderableWidget(layerBox);
			addRenderableWidget(Button.builder(Component.literal("+"), b -> {
				Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() + 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 178, y, 24, 20).build());
			addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.range.set_here"), b -> {
				RangeFilter.setHere();
				syncBoxes();
			}).bounds(x + 206, y, 94, 20).build());
			y += 28;
		} else if (mode == RangeMode.RANGE) {
			minBox = new EditBox(this.font, x + 98, y, 76, 20, Component.literal("min"));
			minBox.setMaxLength(12);
			minBox.setValue(String.valueOf(Configs.Generic.RANGE_MIN.getIntegerValue()));
			minBox.setResponder(s -> {
				if (!updatingBox) {
					applyNumber(s, Configs.Generic.RANGE_MIN);
				}
			});
			addRenderableWidget(Button.builder(Component.literal("-"), b -> {
				Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() - 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 70, y, 24, 20).build());
			addRenderableWidget(minBox);
			addRenderableWidget(Button.builder(Component.literal("+"), b -> {
				Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() + 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 178, y, 24, 20).build());
			addRenderableWidget(Button.builder(hotkeyBoundaryText(), b -> {
				boolean next = !Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue();
				Configs.Generic.RANGE_HOTKEY_HIGH.setBooleanValue(next);
				Configs.saveToFile();
				b.setMessage(hotkeyBoundaryText());
			}).bounds(x + 206, y, 94, 20).build());
			y += 26;
			addRenderableWidget(Button.builder(Component.literal("-"), b -> {
				Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() - 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 70, y, 24, 20).build());
			maxBox = new EditBox(this.font, x + 98, y, 76, 20, Component.literal("max"));
			maxBox.setMaxLength(12);
			maxBox.setValue(String.valueOf(Configs.Generic.RANGE_MAX.getIntegerValue()));
			maxBox.setResponder(s -> {
				if (!updatingBox) {
					applyNumber(s, Configs.Generic.RANGE_MAX);
				}
			});
			addRenderableWidget(maxBox);
			addRenderableWidget(Button.builder(Component.literal("+"), b -> {
				Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() + 1);
				RangeFilter.changed();
				syncBoxes();
			}).bounds(x + 178, y, 24, 20).build());
			y += 28;
			addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.range.set_here"), b -> {
				RangeFilter.setHere();
				syncBoxes();
			}).bounds(x, y, 120, 20).build());
			y += 26;
		}

		if (mode != RangeMode.ALL) {
			addRenderableWidget(Button.builder(followText(), b -> {
				boolean next = !Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue();
				Configs.Generic.RANGE_FOLLOW_PLAYER.setBooleanValue(next);
				Configs.saveToFile();
				RangeFilter.changed();
				b.setMessage(followText());
			}).bounds(x, y, 150, 20).build());
			y += 28;
		}

		// 热键绑定（全部放在本界面里）
		addRenderableWidget(Button.builder(hotkeyText("customblockhighlight.gui.range.hotkey.mode",
				Configs.Generic.RANGE_MODE_NEXT), b -> startCapture(Configs.Generic.RANGE_MODE_NEXT))
				.bounds(x, y, 300, 20).build());
		y += 24;
		addRenderableWidget(Button.builder(hotkeyText("customblockhighlight.gui.range.hotkey.up",
				Configs.Generic.RANGE_LAYER_UP), b -> startCapture(Configs.Generic.RANGE_LAYER_UP))
				.bounds(x, y, 300, 20).build());
		y += 24;
		addRenderableWidget(Button.builder(hotkeyText("customblockhighlight.gui.range.hotkey.down",
				Configs.Generic.RANGE_LAYER_DOWN), b -> startCapture(Configs.Generic.RANGE_LAYER_DOWN))
				.bounds(x, y, 300, 20).build());
		y += 24;
		addRenderableWidget(Button.builder(hotkeyText("customblockhighlight.gui.range.hotkey.set_here",
				Configs.Generic.RANGE_SET_HERE), b -> startCapture(Configs.Generic.RANGE_SET_HERE))
				.bounds(x, y, 300, 20).build());
		y += 30;

		addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.range.done"), b -> onClose())
				.bounds(cx - 50, Math.min(this.height - 30, y), 100, 20).build());
	}

	private Component modeText() {
		return Lang.c("customblockhighlight.gui.range.mode", RangeFilter.mode().getDisplayName());
	}

	private Component axisText() {
		return Lang.c("customblockhighlight.gui.range.axis", RangeFilter.axis().getDisplayName());
	}

	private Component followText() {
		return Lang.c(Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue()
				? "customblockhighlight.gui.range.follow_on"
				: "customblockhighlight.gui.range.follow_off");
	}

	private Component hotkeyBoundaryText() {
		return Lang.c(Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue()
				? "customblockhighlight.gui.range.hotkey_boundary_high"
				: "customblockhighlight.gui.range.hotkey_boundary_low");
	}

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
		if (raw == null) {
			return;
		}
		String s = raw.trim();
		if (s.isEmpty() || s.equals("-")) {
			return;
		}
		try {
			int v = Integer.parseInt(s);
			v = Math.max(ConfigDefaults.RANGE_COORD_MIN, Math.min(ConfigDefaults.RANGE_COORD_MAX, v));
			option.setIntegerValue(v);
			RangeFilter.changed();
		} catch (NumberFormatException ignored) {
		}
	}

	private void syncBoxes() {
		updatingBox = true;
		try {
			if (layerBox != null) {
				layerBox.setValue(String.valueOf(Configs.Generic.RANGE_LAYER.getIntegerValue()));
			}
			if (minBox != null) {
				minBox.setValue(String.valueOf(Configs.Generic.RANGE_MIN.getIntegerValue()));
			}
			if (maxBox != null) {
				maxBox.setValue(String.valueOf(Configs.Generic.RANGE_MAX.getIntegerValue()));
			}
		} finally {
			updatingBox = false;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		graphics.drawCenteredString(this.font, this.title, cx, 14, 0xFFFFFFFF);
		RangeMode mode = RangeFilter.mode();
		if (mode == RangeMode.SINGLE || mode == RangeMode.BELOW || mode == RangeMode.ABOVE) {
			graphics.drawString(this.font, Lang.t("customblockhighlight.gui.range.layer_label",
					RangeFilter.axis().getDisplayName()), cx - 150, 42 + 28 + 5, 0xFFE8E8E8);
		} else if (mode == RangeMode.RANGE) {
			graphics.drawString(this.font, Lang.t("customblockhighlight.gui.range.min_label",
					RangeFilter.axis().getDisplayName()), cx - 150, 42 + 28 + 5, 0xFFE8E8E8);
			graphics.drawString(this.font, Lang.t("customblockhighlight.gui.range.max_label",
					RangeFilter.axis().getDisplayName()), cx - 150, 42 + 54 + 5, 0xFFE8E8E8);
		}
		graphics.drawCenteredString(this.font, Lang.c("customblockhighlight.gui.range.note"),
				cx, this.height - 42, 0xFFAAAAAA);
		if (this.capturing != null) {
			graphics.drawCenteredString(this.font, Lang.c("customblockhighlight.gui.range.hotkey_hint"),
					cx, this.height - 28, 0xFFFFE066);
		}
	}

	@Override
	public void onClose() {
		Configs.saveToFile();
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
