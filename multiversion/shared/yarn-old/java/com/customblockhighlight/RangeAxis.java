package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 渲染范围过滤轴。 */
public enum RangeAxis implements IConfigOptionListEntry {
	X("x", "customblockhighlight.config.generic.value.rangeAxis.x"),
	Y("y", "customblockhighlight.config.generic.value.rangeAxis.y"),
	Z("z", "customblockhighlight.config.generic.value.rangeAxis.z");

	private final String value;
	private final String translationKey;

	RangeAxis(String value, String translationKey) {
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
	public RangeAxis fromString(String value) {
		return fromStringStatic(value);
	}

	public static RangeAxis fromStringStatic(String value) {
		for (RangeAxis axis : values()) {
			if (axis.value.equalsIgnoreCase(value)) {
				return axis;
			}
		}
		return Y;
	}
}
