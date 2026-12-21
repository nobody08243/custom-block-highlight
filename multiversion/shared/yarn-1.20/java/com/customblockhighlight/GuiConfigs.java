package com.customblockhighlight;

import java.util.List;

import fi.dy.masa.malilib.gui.GuiConfigsBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import net.minecraft.client.MinecraftClient;

public class GuiConfigs extends GuiConfigsBase {
	public GuiConfigs() {
		super(10, 50, Reference.MOD_ID, null, "customblockhighlight.gui.title.configs", Reference.MOD_VERSION);
	}

	@Override
	public void initGui() {
		super.initGui();
		int x = 10;
		int y = 14;
		ButtonGeneric picker = new ButtonGeneric(x, y, 180, 20, Lang.t("customblockhighlight.gui.picker.button"));
		this.addButton(picker, (btn, mouseButton) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			client.setScreen(new BlockPickerScreen(client.currentScreen));
		});
	}

	@Override
	public List<ConfigOptionWrapper> getConfigs() {
		return ConfigOptionWrapper.createFor(Configs.Generic.OPTIONS);
	}
}
