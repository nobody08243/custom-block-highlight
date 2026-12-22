package com.customblockhighlight;

import java.util.List;

import fi.dy.masa.malilib.hotkeys.IHotkey;
import fi.dy.masa.malilib.hotkeys.IKeybindManager;
import fi.dy.masa.malilib.hotkeys.IKeybindProvider;

public class InputHandler implements IKeybindProvider {
	private static final InputHandler INSTANCE = new InputHandler();
	private static final List<IHotkey> HOTKEYS = List.of(
			Configs.Generic.ENABLED,
			Configs.Generic.SHOW_HIGHLIGHT,
			Configs.Generic.OPEN_GUI,
			Configs.Generic.ADD_LOOKING_BLOCK,
			Configs.Generic.RESET_SCAN
	);

	public static InputHandler getInstance() {
		return INSTANCE;
	}

	@Override
	public void addKeysToMap(IKeybindManager manager) {
		for (IHotkey hotkey : HOTKEYS) {
			manager.addKeybindToMap(hotkey.getKeybind());
		}
	}

	@Override
	public void addHotkeys(IKeybindManager manager) {
		manager.addHotkeysForCategory(Reference.MOD_NAME, "customblockhighlight.hotkeys.category", HOTKEYS);
	}
}
