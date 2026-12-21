package com.customblockhighlight.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.resources.Identifier;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Targets;

/**
 * 收集要画的方块盒子（方块坐标 + ARGB 颜色）。真正的绘制在 {@link MalilibBoxRenderer} 里，
 * 用 MaLiLib 的 RenderContext 在 world-last 阶段画（与 Litematica 相同的渲染路径）。
 * 列表只在命中或配色变化时重建。
 */
public final class ThroughWallRenderer {
	private List<RenderBox> cachedBoxes = List.of();
	private int cachedHitsVersion = -1;
	private int cachedColorVersion = -1;

	public List<RenderBox> boxes() {
		if (!Configs.Generic.ENABLED.getBooleanValue()) {
			cachedHitsVersion = -1;
			cachedColorVersion = -1;
			cachedBoxes = List.of();
			return List.of();
		}
		List<BlockScanner.Hit> hits = BlockScanner.hits();
		if (hits.isEmpty()) {
			cachedHitsVersion = -1;
			cachedColorVersion = -1;
			cachedBoxes = List.of();
			return List.of();
		}
		int hv = BlockScanner.hitsVersion();
		int tv = Targets.colorVersion();
		if (hv != cachedHitsVersion || tv != cachedColorVersion) {
			cachedHitsVersion = hv;
			cachedColorVersion = tv;
			Map<Identifier, Integer> colors = Targets.colorMap();
			List<RenderBox> list = new ArrayList<>(hits.size());
			for (BlockScanner.Hit hit : hits) {
				list.add(new RenderBox(hit.pos(), colors.getOrDefault(hit.blockId(), Targets.DEFAULT_COLOR)));
			}
			cachedBoxes = list;
		}
		return cachedBoxes;
	}
}
