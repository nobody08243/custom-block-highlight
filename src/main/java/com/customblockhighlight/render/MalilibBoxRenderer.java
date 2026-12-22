package com.customblockhighlight.render;

import java.util.List;
import java.util.function.Supplier;

import com.customblockhighlight.Configs;
import com.customblockhighlight.HighlightStyle;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import fi.dy.masa.malilib.interfaces.IRenderer;
import fi.dy.masa.malilib.render.MaLiLibPipelines;
import fi.dy.masa.malilib.render.RenderContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.data.Color4f;

/**
 * 与投影(Litematica)完全相同的绘制方式：MaLiLib 的 RenderContext +
 * POSITION_COLOR_TRANSLUCENT_NO_DEPTH_NO_CULL 管线，通过 RenderEventHandler 注册为 world-last 渲染器。
 * 这是 Litematica / MiniHUD / Tweakeroo 共用的渲染路径，天然兼容 Iris 光影与 Sodium。
 *
 * 高亮样式（在“高亮设置”界面里调）：
 *   - 边框+填充 / 仅边框 / 仅填充
 *   - 填充透明度（在方块颜色 alpha 基础上缩放）
 *   - 边框粗细 1–4（使用 MaLiLib 的带线宽线段顶点格式）
 */
public final class MalilibBoxRenderer implements IRenderer {
	private static final Supplier<String> PROFILER = () -> "customblockhighlight_boxes";

	private final ThroughWallRenderer boxes;
	private boolean failed;
	private boolean outlineFailed;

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
			int opacity = Configs.Generic.HIGHLIGHT_FILL_OPACITY.getIntegerValue();
			float opacityMul = Math.max(0, Math.min(100, opacity)) / 100f;
			float outlineWidth = Math.max(1, Math.min(4,
					Configs.Generic.HIGHLIGHT_OUTLINE_WIDTH.getIntegerValue()));
			Minecraft mc = Minecraft.getInstance();
			Vec3 cam = mc.gameRenderer.getMainCamera().position();

			boolean doFill = style != HighlightStyle.OUTLINE && opacityMul > 0.001f;
			boolean doOutline = style != HighlightStyle.FILL;

			if (doFill) {
				RenderContext ctx = new RenderContext(PROFILER, MaLiLibPipelines.POSITION_COLOR_TRANSLUCENT_NO_DEPTH_NO_CULL);
				try {
					BufferBuilder builder = ctx.getBuilder();
					for (RenderBox box : list) {
						int argb = box.argb();
						float a = ((argb >>> 24) & 0xFF) / 255f;
						if (a < 0.05f) {
							a = 0.45f;
						}
						a *= opacityMul;
						float r = ((argb >> 16) & 0xFF) / 255f;
						float g = ((argb >> 8) & 0xFF) / 255f;
						float b = (argb & 0xFF) / 255f;
						double expand = expandFor(box, cam);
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
				} finally {
					ctx.close();
				}
			}

			if (doOutline && !outlineFailed) {
				try {
					RenderContext ctx = new RenderContext(PROFILER, MaLiLibPipelines.POSITION_COLOR_LINES_TRANSLUCENT_NO_DEPTH_NO_CULL);
					try {
						BufferBuilder builder = ctx.getBuilder();
						for (RenderBox box : list) {
							int argb = box.argb();
							float r = ((argb >> 16) & 0xFF) / 255f;
							float g = ((argb >> 8) & 0xFF) / 255f;
							float b = (argb & 0xFF) / 255f;
							double expand = expandFor(box, cam) + 0.001;
							RenderUtils.drawBlockBoundingBoxOutlinesBatchedLines(box.pos(), cam,
									new Color4f(r, g, b, 0.9f), expand, outlineWidth, builder);
						}
						MeshData mesh = builder.build();
						if (mesh != null) {
							try {
								ctx.draw(mesh, false, false);
							} finally {
								mesh.close();
							}
						}
					} finally {
						ctx.close();
					}
				} catch (Throwable t) {
					outlineFailed = true;
					System.err.println("[customblockhighlight] outline render disabled after error: " + t);
				}
			}
		} catch (Throwable t) {
			failed = true;
			System.err.println("[customblockhighlight] overlay render disabled after error: " + t);
		}
	}

	private static double expandFor(RenderBox box, Vec3 cam) {
		double dx = box.pos().getX() + 0.5 - cam.x;
		double dy = box.pos().getY() + 0.5 - cam.y;
		double dz = box.pos().getZ() + 0.5 - cam.z;
		double d2 = dx * dx + dy * dy + dz * dz;
		return d2 < 2.25 ? 0.08 : d2 < 16.0 ? 0.04 : 0.01;
	}
}
