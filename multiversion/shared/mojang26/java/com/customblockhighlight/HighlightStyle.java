package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 方块高亮渲染样式。 */
public enum HighlightStyle implements IConfigOptionListEntry {
	BOTH("both", "customblockhighlight.config.generic.value.highlightStyle.both"),
	OUTLINE("outline", "customblockhighlight.config.generic.value.highlightStyle.outline"),
	FILL("fill", "customblockhighlight.config.generic.value.highlightStyle.fill");

	private final String value;
	private final String translationKey;

	HighlightStyle(String value, String translationKey) {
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
	public HighlightStyle fromString(String value) {
		return fromStringStatic(value);
	}

	public static HighlightStyle fromStringStatic(String value) {
		for (HighlightStyle style : values()) {
			if (style.value.equalsIgnoreCase(value)) {
				return style;
			}
		}
		return BOTH;
	}
}
