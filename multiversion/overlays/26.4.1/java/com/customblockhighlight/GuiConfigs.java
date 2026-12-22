package com.customblockhighlight;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.gui.GuiConfigsBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import net.minecraft.client.Minecraft;

public class GuiConfigs extends GuiConfigsBase {
	/** 这些项在各自的独立界面（高亮设置 / 渲染范围）里调，不在主配置列表里堆着。 */
	private static final Set<String> SUB_SCREEN_KEYS = Set.of(
			"highlightStyle", "highlightFillOpacity", "highlightOutlineWidth",
			"rangeMode", "rangeAxis", "rangeLayer", "rangeMin", "rangeMax",
			"rangeFollowPlayer", "rangeHotkeyHigh",
			"rangeModeNext", "rangeLayerUp", "rangeLayerDown", "rangeSetHere"
	);

	public GuiConfigs() {
		super(10, 50, Reference.MOD_ID, null, "customblockhighlight.gui.title.configs", Reference.MOD_VERSION);
	}

	@Override
	public void initGui() {
		super.initGui();
		int x = 10;
		// 放在配置列表下方，不遮挡标题、搜索框和配置项
		int y = this.height - 28;
		ButtonGeneric picker = new ButtonGeneric(x, y, 150, 20, Lang.t("customblockhighlight.gui.picker.button"));
		this.addButton(picker, (btn, mouseButton) -> {
			Minecraft client = Minecraft.getInstance();
			client.gui.setScreen(new BlockPickerScreen(client.gui.screen()));
			return true;
		});
		x += 156;
		ButtonGeneric highlight = new ButtonGeneric(x, y, 110, 20, Lang.t("customblockhighlight.gui.highlight.button"));
		this.addButton(highlight, (btn, mouseButton) -> {
			Minecraft client = Minecraft.getInstance();
			client.gui.setScreen(new HighlightSettingsScreen(client.gui.screen()));
			return true;
		});
		x += 116;
		ButtonGeneric range = new ButtonGeneric(x, y, 110, 20, Lang.t("customblockhighlight.gui.range.button"));
		this.addButton(range, (btn, mouseButton) -> {
			Minecraft client = Minecraft.getInstance();
			client.gui.setScreen(new RenderRangeScreen(client.gui.screen()));
			return true;
		});
	}

	@Override
	public List<ConfigOptionWrapper> getConfigs() {
		List<IConfigBase> visible = new ArrayList<>();
		for (IConfigBase option : Configs.Generic.OPTIONS) {
			if (!SUB_SCREEN_KEYS.contains(option.getName())) {
				visible.add(option);
			}
		}
		return ConfigOptionWrapper.createFor(visible);
	}
}
