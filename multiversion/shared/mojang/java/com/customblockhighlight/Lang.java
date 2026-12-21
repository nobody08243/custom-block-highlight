package com.customblockhighlight;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/** 语言文本助手：所有显示文字都走语言文件（en_us 默认 / zh_cn 中文）。 */
public final class Lang {
	private Lang() {
	}

	public static String t(String key, Object... args) {
		return I18n.get(key, args);
	}

	public static Component c(String key, Object... args) {
		return Component.translatable(key, args);
	}
}
