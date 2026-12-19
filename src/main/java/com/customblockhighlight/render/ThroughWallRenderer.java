package com.customblockhighlight.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.resources.Identifier;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Targets;
import com.customblockhighlight.compat.RenderBackend;
import com.customblockhighlight.compat.VanillaRenderBackend;

/**
 * 穿墙高亮渲染入口：把扫描命中转换成盒子列表，再交给可替换的渲染后端。
 * 本类不直接碰 GPU 管线，移植时一般不用改。
 */
public final class ThroughWallRenderer {
	private final RenderBackend backend = new VanillaRenderBackend();

	public void render(WorldRenderContext context) {
		if (!Configs.Generic.ENABLED.getBooleanValue()) {
			return;
		}
		List<BlockScanner.Hit> hits = BlockScanner.hits();
		if (hits.isEmpty()) {
			return;
		}
		Map<Identifier, Integer> colors = Targets.colorMap();
		List<RenderBox> boxes = new ArrayList<>(hits.size());
		for (BlockScanner.Hit hit : hits) {
			int argb = colors.getOrDefault(hit.blockId(), Targets.DEFAULT_COLOR);
			boxes.add(new RenderBox(hit.pos(), argb));
		}
		backend.render(context, boxes);
	}
}
