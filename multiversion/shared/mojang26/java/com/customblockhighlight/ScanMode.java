package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 扫描范围来源选择。 */
public enum ScanMode implements IConfigOptionListEntry {
	/** 自动：有投影选区只扫选区；没有选区扫玩家周围。 */
	AUTO("auto", "customblockhighlight.config.generic.value.scanMode.auto"),
	/** 只用投影选区，没有选区就不扫。 */
	SELECTION("selection", "customblockhighlight.config.generic.value.scanMode.selection"),
	/** 只扫玩家周围。 */
	PLAYER("player", "customblockhighlight.config.generic.value.scanMode.player");

	private final String value;
	private final String translationKey;

	ScanMode(String value, String translationKey) {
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
	public ScanMode fromString(String value) {
		return fromStringStatic(value);
	}

	public static ScanMode fromStringStatic(String value) {
		for (ScanMode mode : values()) {
			if (mode.value.equalsIgnoreCase(value)) {
				return mode;
			}
		}
		return AUTO;
	}
}
