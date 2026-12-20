package com.customblockhighlight.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import com.customblockhighlight.BlockScanner;
import com.customblockhighlight.Configs;
import com.customblockhighlight.Targets;
import com.customblockhighlight.compat.IrisCompat;
import com.customblockhighlight.compat.RenderBackend;
import com.customblockhighlight.compat.VanillaRenderBackend;
import com.customblockhighlight.hud.ProjectedBoxes;

/**
 * 穿墙高亮渲染入口：把扫描命中转换成盒子列表，再交给可替换的渲染后端。
 * 本类不直接碰 GPU 管线，移植时一般不用改。
 *
 * 渲染路径：
 *   - 普通环境（原版 / Sodium / Iris 未开光影）：3D 自定义管线（VanillaRenderBackend）；
 *   - Iris/Oculus 开启 shaderpack：改走 HUD 2D 投影（ProjectedBoxes），不碰 Iris 管线，避免冲突/被后处理覆盖。
 * 盒子列表只在命中或目标配色变化时重建，避免每帧分配。
 */
public final class ThroughWallRenderer {
	private final RenderBackend backend = new VanillaRenderBackend();
	private static boolean backendFailed;

	private List<RenderBox> cachedBoxes = List.of();
	private int cachedHitsVersion = -1;
	private int cachedTargetsVersion = -1;

	public void render(WorldRenderContext context) {
		if (!Configs.Generic.ENABLED.getBooleanValue()) {
			ProjectedBoxes.clear();
			return;
		}
		if (IrisCompat.renderingShadowPass()) {
			return;
		}
		List<BlockScanner.Hit> hits = BlockScanner.hits();
		if (hits.isEmpty()) {
			ProjectedBoxes.clear();
			cachedHitsVersion = -1;
			cachedTargetsVersion = -1;
			return;
		}

		int hv = BlockScanner.hitsVersion();
		int tv = Targets.colorVersion();
		if (hv != cachedHitsVersion || tv != cachedTargetsVersion) {
			cachedHitsVersion = hv;
			cachedTargetsVersion = tv;
			Map<Identifier, Integer> colors = Targets.colorMap();
			List<RenderBox> boxes = new ArrayList<>(hits.size());
			for (BlockScanner.Hit hit : hits) {
				int argb = colors.getOrDefault(hit.blockId(), Targets.DEFAULT_COLOR);
				boxes.add(new RenderBox(hit.pos(), argb));
			}
			cachedBoxes = boxes;
		}

		if (IrisCompat.shadersActive()) {
			// 光影开启：只记录 VP 矩阵，真实绘制在 HUD 层完成
			Vec3 cam = context.worldState().cameraRenderState.pos;
			Matrix4f view = new Matrix4f(context.matrices().last().pose())
					.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
			float fov = Minecraft.getInstance().options.fov().get().floatValue();
			Matrix4f proj = context.gameRenderer().getProjectionMatrix(fov);
			ProjectedBoxes.capture(view, proj, cachedBoxes, cam);
			return;
		}
		ProjectedBoxes.clear();

		if (backendFailed) {
			return;
		}
		try {
			backend.render(context, cachedBoxes);
		} catch (Throwable t) {
			// 渲染出错不拖垮游戏：本次会话停用 3D 渲染并记录一次
			backendFailed = true;
			System.err.println("[customblockhighlight] render backend disabled after error: " + t);
		}
	}
}
