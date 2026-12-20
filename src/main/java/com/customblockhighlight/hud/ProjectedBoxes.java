package com.customblockhighlight.hud;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

import com.customblockhighlight.render.RenderBox;

/**
 * 光影（Iris / Oculus 开启 shaderpack）时的穿墙高亮替代绘制。
 *
 * 做法：世界渲染阶段只记录视图投影矩阵（VP）和命中方块；到 HUD 阶段（最终合成之后、最上层）
 * 把每个方块的 8 个角投影到屏幕坐标，用 2D 半透明矩形 + 亮边框画出来。
 * 好处：不碰 GPU 管线，不与 Iris/Sodium 冲突，且永远盖在所有东西上面（穿墙效果）。
 */
public final class ProjectedBoxes {
	private static final float PAD = 0.01f;
	private static final int BORDER = 2;
	private static final Vector4f V = new Vector4f();

	private static volatile Matrix4f vp;
	private static volatile List<RenderBox> boxes = List.of();
	private static volatile double camX, camY, camZ;

	private ProjectedBoxes() {
	}

	/** 在世界渲染线程每帧调用：记录本帧的 VP 矩阵与要画的方块列表。 */
	public static void capture(Matrix4fc viewModel, Matrix4f projection, List<RenderBox> boxesIn, Vec3 cameraPos) {
		Matrix4f vpMat = new Matrix4f(projection).mul(viewModel);
		camX = cameraPos.x;
		camY = cameraPos.y;
		camZ = cameraPos.z;
		boxes = boxesIn;
		vp = vpMat;
	}

	public static void clear() {
		vp = null;
		boxes = List.of();
	}

	/** 在 HUD 层调用（GuiGraphics 已经处于 GUI 坐标系）。 */
	public static void render(GuiGraphics graphics) {
		Matrix4f m = vp;
		List<RenderBox> list = boxes;
		if (m == null || list.isEmpty()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		int gw = client.getWindow().getGuiScaledWidth();
		int gh = client.getWindow().getGuiScaledHeight();
		if (gw <= 0 || gh <= 0) {
			return;
		}
		// 远的先画、近的后画，近处盖住远处，观感接近 3D
		RenderBox[] sorted = list.toArray(new RenderBox[0]);
		double cx = camX, cy = camY, cz = camZ;
		Arrays.sort(sorted, (a, b) -> Double.compare(distSq(b, cx, cy, cz), distSq(a, cx, cy, cz)));
		for (RenderBox box : sorted) {
			int argb = box.argb();
			int alpha = (argb >>> 24) & 0xFF;
			if (alpha <= 0) {
				alpha = 0x59;
			}
			// 2D 层叠在一切之上，填充略降低不透明度，避免完全挡住方块
			int fill = (argb & 0xFFFFFF) | (Math.min(255, alpha) * 3 / 4 << 24);
			int line = (argb & 0xFFFFFF) | 0xFF000000;

			float minX = Float.MAX_VALUE;
			float minY = Float.MAX_VALUE;
			float maxX = -Float.MAX_VALUE;
			float maxY = -Float.MAX_VALUE;
			boolean ok = true;
			for (int i = 0; i < 8; i++) {
				float wx = box.pos().getX() + ((i & 1) == 0 ? -PAD : 1f + PAD);
				float wy = box.pos().getY() + ((i & 2) == 0 ? -PAD : 1f + PAD);
				float wz = box.pos().getZ() + ((i & 4) == 0 ? -PAD : 1f + PAD);
				V.set(wx, wy, wz, 1f);
				m.transform(V);
				if (V.w <= 0.05f) { // 角点在相机背后：整块不画，避免投影错乱
					ok = false;
					break;
				}
				float invW = 1f / V.w;
				float sx = ((V.x * invW) * 0.5f + 0.5f) * gw;
				float sy = (1f - ((V.y * invW) * 0.5f + 0.5f)) * gh;
				if (sx < minX) {
					minX = sx;
				}
				if (sx > maxX) {
					maxX = sx;
				}
				if (sy < minY) {
					minY = sy;
				}
				if (sy > maxY) {
					maxY = sy;
				}
			}
			if (!ok) {
				continue;
			}
			int x0 = Math.max(0, (int) Math.floor(minX));
			int y0 = Math.max(0, (int) Math.floor(minY));
			int x1 = Math.min(gw, (int) Math.ceil(maxX));
			int y1 = Math.min(gh, (int) Math.ceil(maxY));
			if (x1 - x0 < 2 || y1 - y0 < 2) {
				continue;
			}
			graphics.fill(x0, y0, x1, y1, fill);
			graphics.fill(x0, y0, x1, Math.min(y0 + BORDER, y1), line);
			graphics.fill(x0, Math.max(y1 - BORDER, y0), x1, y1, line);
			graphics.fill(x0, y0, Math.min(x0 + BORDER, x1), y1, line);
			graphics.fill(Math.max(x1 - BORDER, x0), y0, x1, y1, line);
		}
	}

	private static double distSq(RenderBox box, double cx, double cy, double cz) {
		double dx = box.pos().getX() + 0.5 - cx;
		double dy = box.pos().getY() + 0.5 - cy;
		double dz = box.pos().getZ() + 0.5 - cz;
		return dx * dx + dy * dy + dz * dz;
	}
}
