package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.Vec3d;

import org.joml.Matrix4f;

import fi.dy.masa.malilib.interfaces.IRenderer;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.Color4f;

/**
 * 旧版 MaLiLib(0.21~0.23，MC 1.21~1.21.4) 的绘制方式：
 * Tessellator/BufferBuilder + RenderUtils.renderAreaSidesBatched，world-last 阶段关深度绘制。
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
	public void onRenderWorldLast(Matrix4f modelView, Matrix4f projection) {
		if (failed) {
			return;
		}
		List<RenderBox> list = boxes.boxes();
		if (list.isEmpty()) {
			return;
		}
		try {
			MinecraftClient mc = MinecraftClient.getInstance();
			Vec3d cam = mc.gameRenderer.getCamera().getPos();
			Tessellator tessellator = Tessellator.getInstance();
			BufferBuilder builder = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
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
				RenderUtils.renderAreaSidesBatched(box.pos(), box.pos(), new Color4f(r, g, b, a), expand, builder, mc);
			}
			BuiltBuffer mesh = builder.endNullable();
			if (mesh != null) {
				RenderSystem.enableBlend();
				RenderSystem.defaultBlendFunc();
				RenderSystem.disableCull();
				RenderSystem.disableDepthTest();
				try {
					BufferRenderer.drawWithGlobalProgram(mesh);
				} finally {
					mesh.close();
					RenderSystem.enableDepthTest();
					RenderSystem.enableCull();
					RenderSystem.disableBlend();
				}
			}
		} catch (Throwable t) {
			failed = true;
			System.err.println("[customblockhighlight] overlay render disabled after error: " + t);
		}
	}
}
