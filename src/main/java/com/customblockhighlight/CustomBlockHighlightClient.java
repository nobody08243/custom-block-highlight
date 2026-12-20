package com.customblockhighlight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import com.customblockhighlight.hud.HudOverlay;
import com.customblockhighlight.render.ThroughWallRenderer;

import fi.dy.masa.malilib.event.InitializationHandler;

/**
 * 客户端入口：只做“接线”，不含业务逻辑。
 *
 * 【移植边界 - Fabric API 事件】这里用到的几个注册点随 Fabric API 版本变化最明显：
 *   - WorldRenderEvents.BEFORE_TRANSLUCENT（0.141+ 在 ...rendering.v1.world 包）
 *   - ClientTickEvents.END_CLIENT_TICK
 *   - HudElementRegistry.attachElementAfter / VanillaHudElements
 * 若新版本事件改名/换包，只改这个文件。
 */
public class CustomBlockHighlightClient implements ClientModInitializer {
	private static final boolean HAS_LITEMATICA = FabricLoader.getInstance().isModLoaded("litematica");
	private static int idleTicks;
	private static boolean scanErrorLogged;

	@Override
	public void onInitializeClient() {
		InitializationHandler.getInstance().registerInitializationHandler(new InitHandler());

		ThroughWallRenderer renderer = new ThroughWallRenderer();
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(renderer::render);

		ClientTickEvents.END_CLIENT_TICK.register(CustomBlockHighlightClient::onClientTick);

		HudElementRegistry.attachElementAfter(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(Reference.MOD_ID, "coords"),
				HudOverlay::render
		);
	}

	private static void onClientTick(Minecraft client) {
		// 与投影「分析选区」界面联动：点击材料列表里的方块 → 只高亮该方块并在右下角显示坐标
		if (HAS_LITEMATICA) {
			try {
				LitematicaLink.poll(client);
			} catch (Throwable ignored) {
			}
		}
		if (client.player == null || client.level == null) {
			RegionFileSearch.cancel();
			return;
		}
		try {
			if (!BlockScanner.isScanComplete()) {
				BlockScanner.scan(client);
			} else if (++idleTicks >= 40) {
				idleTicks = 0;
				BlockScanner.scan(client);
			}
		} catch (Throwable t) {
			// 扫描异常不应crash游戏：跳过本 tick
			if (!scanErrorLogged) {
				scanErrorLogged = true;
				System.err.println("[customblockhighlight] scan error: " + t);
			}
		}
	}
}
