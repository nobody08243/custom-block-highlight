package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

import com.customblockhighlight.Configs;
import com.customblockhighlight.HighlightStyle;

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
