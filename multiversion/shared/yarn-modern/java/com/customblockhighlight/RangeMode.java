package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 渲染范围（显示过滤）模式，参考投影的渲染层模式。 */
public enum RangeMode implements IConfigOptionListEntry {
	ALL("all", "customblockhighlight.config.generic.value.rangeMode.all"),
	SINGLE("single", "customblockhighlight.config.generic.value.rangeMode.single"),
	RANGE("range", "customblockhighlight.config.generic.value.rangeMode.range"),
	BELOW("below", "customblockhighlight.config.generic.value.rangeMode.below"),
	ABOVE("above", "customblockhighlight.config.generic.value.rangeMode.above");

	private final String value;
	private final String translationKey;

	RangeMode(String value, String translationKey) {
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
	public RangeMode fromString(String value) {
		return fromStringStatic(value);
	}

	public static RangeMode fromStringStatic(String value) {
		for (RangeMode mode : values()) {
			if (mode.value.equalsIgnoreCase(value)) {
				return mode;
			}
		}
		return ALL;
	}
}
