package com.customblockhighlight.compat;

import com.customblockhighlight.GuiConfigs;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;

/** Mod Menu 入口：在模组列表里给本模组提供“配置”按钮，打开 MaLiLib 配置界面。 */
public final class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> {
			GuiConfigs gui = new GuiConfigs();
			gui.setParent(parent);
			return gui;
		};
	}
}
