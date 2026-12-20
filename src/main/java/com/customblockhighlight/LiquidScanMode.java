package com.customblockhighlight;

import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/** 水 / 岩浆的扫描方式。 */
public enum LiquidScanMode implements IConfigOptionListEntry {
	/** 不特殊处理（可由目标列表自行添加水/岩浆方块，按方块类型全部匹配）。 */
	OFF("off", "customblockhighlight.config.generic.value.liquidScanMode.off"),
	/** 只匹配源头方块（fluid level == 0）。 */
	SOURCE("source", "customblockhighlight.config.generic.value.liquidScanMode.source"),
	/** 源头 + 流动（方块的所有状态）。 */
	ALL("all", "customblockhighlight.config.generic.value.liquidScanMode.all");

	private final String value;
	private final String translationKey;

	LiquidScanMode(String value, String translationKey) {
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
	public LiquidScanMode fromString(String value) {
		return fromStringStatic(value);
	}

	public static LiquidScanMode fromStringStatic(String value) {
		for (LiquidScanMode mode : values()) {
			if (mode.value.equalsIgnoreCase(value)) {
				return mode;
			}
		}
		return OFF;
	}
}
