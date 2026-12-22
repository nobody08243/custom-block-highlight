package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

import com.customblockhighlight.Configs;
import com.customblockhighlight.HighlightStyle;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4fc;
import org.joml.Vector4f;

import fi.dy.masa.malilib.interfaces.IRenderer;
import fi.dy.masa.malilib.render.MaLiLibPipelines;
import fi.dy.masa.malilib.render.RenderContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.data.Color4f;

/**
 * 与投影(Litematica)完全相同的绘制方式：MaLiLib 的 RenderContext +
 * POSITION_COLOR_TRANSLUCENT_NO_DEPTH_NO_CULL 管线，通过 RenderEventHandler 注册为 world-last 渲染器。
 * 这是 Litematica / MiniHUD / Tweakeroo 共用的渲染路径，天然兼容 Iris 光影与 Sodium。
 */
public final class MalilibBoxRenderer implements IRenderer {
	private static final Supplier<String> PROFILER = () -> "customblockhighlight_boxes";

	private final ThroughWallRenderer boxes;
	private boolean failed;

	public MalilibBoxRenderer(ThroughWallRenderer boxes) {
		this.boxes = boxes;
	}

	@Override
	public Supplier<String> getProfilerSectionSupplier() {
		return PROFILER;
	}

	@Override
	public void onRenderWorldLast(RenderTarget target, Matrix4fc modelView, CameraRenderState cameraState,
			Frustum frustum, RenderBuffers buffers, GpuBufferSlice fogBuffer, Vector4f fogColor, ProfilerFiller profiler) {
		if (failed || !Configs.Generic.SHOW_HIGHLIGHT.getBooleanValue()) {
			return;
		}
		List<RenderBox> list = boxes.boxes();
		if (list.isEmpty()) {
			return;
		}
		try {
		Object styleValue = Configs.Generic.HIGHLIGHT_STYLE.getOptionListValue();
		HighlightStyle style = styleValue instanceof HighlightStyle s ? s : HighlightStyle.BOTH;
		float opacityMul = Math.max(0, Math.min(100, Configs.Generic.HIGHLIGHT_FILL_OPACITY.getIntegerValue())) / 100f;
		float outlineWidth = Math.max(1, Math.min(4, Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.getIntegerValue()));
			Minecraft mc = Minecraft.getInstance();
			Vec3 cam = mc.gameRenderer.mainCamera().position();
			RenderContext ctx = new RenderContext(PROFILER, MaLiLibPipelines.POSITION_COLOR_TRANSLUCENT_NO_DEPTH_NO_CULL, 0);
			BufferBuilder builder = ctx.getBuilder();
			for (RenderBox box : list) {
				int argb = box.argb();
				float a = ((argb >>> 24) & 0xFF) / 255f;
				if (a < 0.05f) {
					a = 0.45f;
				}
				float r = ((argb >> 16) & 0xFF) / 255f;
				float g = ((argb >> 8) & 0xFF) / 255f;
				float b = (argb & 0xFF) / 255f;
				double dx = box.pos().getX() + 0.5 - cam.x;
				double dy = box.pos().getY() + 0.5 - cam.y;
				double dz = box.pos().getZ() + 0.5 - cam.z;
				double d2 = dx * dx + dy * dy + dz * dz;
				float expand = d2 < 2.25 ? 0.08f : d2 < 16.0 ? 0.04f : 0.01f;
				float x1 = (float) (box.pos().getX() - cam.x) - expand;
				float y1 = (float) (box.pos().getY() - cam.y) - expand;
				float z1 = (float) (box.pos().getZ() - cam.z) - expand;
				float x2 = (float) (box.pos().getX() + 1 - cam.x) + expand;
				float y2 = (float) (box.pos().getY() + 1 - cam.y) + expand;
				float z2 = (float) (box.pos().getZ() + 1 - cam.z) + expand;
				if (style != HighlightStyle.OUTLINE && opacityMul > 0.001f) {
					RenderUtils.drawBoxAllSidesBatchedQuads(x1, y1, z1, x2, y2, z2,
							new Color4f(r, g, b, a * opacityMul), builder);
				}
				if (style != HighlightStyle.FILL) {
					drawOutlineQuads(builder, x1, y1, z1, x2, y2, z2,
							new Color4f(r, g, b, 0.9f), 0.012f * outlineWidth);
				}
			}
			MeshData mesh = builder.build();
			if (mesh != null) {
				try {
					ctx.draw(mesh, false, false);
				} finally {
					mesh.close();
				}
			}
			ctx.close();
		} catch (Throwable t) {
			failed = true;
			System.err.println("[customblockhighlight] overlay render disabled after error: " + t);
		}
	}

	private static void drawOutlineQuads(BufferBuilder builder, float x1, float y1, float z1, float x2, float y2, float z2,
			Color4f c, float t) {
		// 12 条边用细长方块拼出来，不依赖线宽/线段管线，各版本表现一致
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y1 - t, z1 - t, x2 + t, y1 + t, z1 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y1 - t, z2 - t, x2 + t, y1 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y2 - t, z1 - t, x2 + t, y2 + t, z1 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y2 - t, z2 - t, x2 + t, y2 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y1 - t, z1 - t, x1 + t, y2 + t, z1 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y1 - t, z2 - t, x1 + t, y2 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x2 - t, y1 - t, z1 - t, x2 + t, y2 + t, z1 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x2 - t, y1 - t, z2 - t, x2 + t, y2 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y1 - t, z1 - t, x1 + t, y1 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x2 - t, y1 - t, z1 - t, x2 + t, y1 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x1 - t, y2 - t, z1 - t, x1 + t, y2 + t, z2 + t, c, builder);
		RenderUtils.drawBoxAllSidesBatchedQuads(x2 - t, y2 - t, z1 - t, x2 + t, y2 + t, z2 + t, c, builder);
	}
}
