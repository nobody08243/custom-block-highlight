package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.Vec3d;

import net.minecraft.client.util.math.MatrixStack;

import org.joml.Matrix4f;

import fi.dy.masa.malilib.interfaces.IRenderer;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.Color4f;

/**
 * MC 1.20.x 旧渲染管线的穿墙方块渲染（Tessellator + MaLiLib drawBoxAllSidesBatchedQuads，world-last 阶段关深度）。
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
	public void onRenderWorldLast(MatrixStack matrices, Matrix4f projection) {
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
			BufferBuilder builder = tessellator.getBuffer();
			builder.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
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
				double minX = box.pos().getX() - cam.x - expand;
				double minY = box.pos().getY() - cam.y - expand;
				double minZ = box.pos().getZ() - cam.z - expand;
				double maxX = box.pos().getX() + 1 - cam.x + expand;
				double maxY = box.pos().getY() + 1 - cam.y + expand;
				double maxZ = box.pos().getZ() + 1 - cam.z + expand;
				RenderUtils.drawBoxAllSidesBatchedQuads(minX, minY, minZ, maxX, maxY, maxZ, new Color4f(r, g, b, a), builder);
			}
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.disableCull();
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			try {
				tessellator.draw();
			} finally {
				RenderSystem.depthMask(true);
				RenderSystem.enableDepthTest();
				RenderSystem.enableCull();
				RenderSystem.disableBlend();
			}
		} catch (Throwable t) {
			failed = true;
			System.err.println("[customblockhighlight] overlay render disabled after error: " + t);
		}
	}
}
