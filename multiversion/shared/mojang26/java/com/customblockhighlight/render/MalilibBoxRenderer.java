package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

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
		if (failed) {
			return;
		}
		List<RenderBox> list = boxes.boxes();
		if (list.isEmpty()) {
			return;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			Vec3 cam = mc.gameRenderer.getMainCamera().position();
			RenderContext ctx = new RenderContext(PROFILER, MaLiLibPipelines.POSITION_COLOR_TRANSLUCENT_NO_DEPTH_NO_CULL);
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
				double expand = d2 < 2.25 ? 0.08 : d2 < 16.0 ? 0.04 : 0.01;
				// 注意：RenderContext 用的是相机相对坐标（与 Litematica 选区框相同的 renderAreaSidesBatched，
				// 内部会减去相机位置）。直接写世界坐标会被模型视图矩阵放大/裁掉而看不见。
				RenderUtils.renderAreaSidesBatched(box.pos(), box.pos(), new Color4f(r, g, b, a), expand, builder);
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
}
