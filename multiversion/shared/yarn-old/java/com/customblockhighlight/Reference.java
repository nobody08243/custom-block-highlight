package com.customblockhighlight;

import net.fabricmc.loader.api.FabricLoader;

public final class Reference {
	public static final String MOD_ID = "customblockhighlight";
	public static final String MOD_NAME = "Custom Block Highlight";
	/**
	 * 版本号直接取自 fabric.mod.json（由 gradle.properties 的 mod_version 展开），
	 * 以后移植改 gradle.properties 就不用回来改这里。
	 */
	public static final String MOD_VERSION = FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString())
			.orElse("dev");

	private Reference() {
	}
}
