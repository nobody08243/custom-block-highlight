package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 右下角 HUD 中方块的显示方式。 */
public enum HudNameMode implements IConfigOptionListEntry {
	/** 显示方块 ID，如 minecraft:grass_block */
	ID("id", "customblockhighlight.config.generic.value.hudNameMode.id"),
	/** 显示当前语言的方块名称，如 草方块 */
	NAME("name", "customblockhighlight.config.generic.value.hudNameMode.name");

	private final String value;
	private final String translationKey;

	HudNameMode(String value, String translationKey) {
		this.value = value;
		this.translationKey = translationKey;
	}

	@Override
	public String getStringValue() {
		return this.value;
	}

	@Override
	public String getDisplayName() {
		return StringUtils.translate(this.translationKey);
	}

	@Override
	public IConfigOptionListEntry cycle(boolean forward) {
		int id = this.ordinal();
		if (forward) {
			id = (id + 1) % values().length;
		} else {
			id = (id - 1 + values().length) % values().length;
		}
		return values()[id];
	}

	@Override
	public HudNameMode fromString(String value) {
		return fromStringStatic(value);
	}

	public static HudNameMode fromStringStatic(String value) {
		for (HudNameMode mode : values()) {
			if (mode.value.equalsIgnoreCase(value)) {
				return mode;
			}
		}
		return ID;
	}
}
