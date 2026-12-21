package com.customblockhighlight.compat;

import com.customblockhighlight.GuiConfigs;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** 旧版 MaLiLib(1.20.x) 没有 Registry.CONFIG_SCREEN，用 Mod Menu 入口注册配置界面。 */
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
