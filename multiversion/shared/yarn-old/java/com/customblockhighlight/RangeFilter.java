package com.customblockhighlight;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

/**
 * 渲染范围过滤器（显示过滤，不影响扫描、校验和已记录总数）。
 * 参考投影的渲染层：按所选轴 X/Y/Z 做 全部 / 单层 / 范围 / 此层以下 / 此层以上 过滤。
 */
public final class RangeFilter {
	private static int version;

	private RangeFilter() {
	}

	public static synchronized int version() {
		return version;
	}

	public static void changed() {
		version++;
		Configs.saveToFile();
	}

	public static RangeMode mode() {
		Object v = Configs.Generic.RANGE_MODE.getOptionListValue();
		return v instanceof RangeMode m ? m : RangeMode.ALL;
	}

	public static RangeAxis axis() {
		Object v = Configs.Generic.RANGE_AXIS.getOptionListValue();
		return v instanceof RangeAxis a ? a : RangeAxis.Y;
	}

	private static int coord(BlockPos pos, RangeAxis axis) {
		return axis == RangeAxis.X ? pos.getX() : axis == RangeAxis.Y ? pos.getY() : pos.getZ();
	}

	public static int coord(int x, int y, int z, RangeAxis axis) {
		return axis == RangeAxis.X ? x : axis == RangeAxis.Y ? y : z;
	}

	/** 当前生效的层坐标：单层/上下模式开启“跟随玩家”时取玩家在所选轴上的方块坐标。 */
	public static int effectiveLayer() {
		RangeMode mode = mode();
		if (mode == RangeMode.RANGE) {
			return Configs.Generic.RANGE_LAYER.getIntegerValue();
		}
		if (Configs.Generic.RANGE_FOLLOW_PLAYER.getBooleanValue()) {
			MinecraftClient client = MinecraftClient.getInstance();
			if (client != null && client.player != null) {
				BlockPos p = client.player.getBlockPos();
				return coord(p, axis());
			}
		}
		return Configs.Generic.RANGE_LAYER.getIntegerValue();
	}

	public static boolean contains(BlockPos pos) {
		return contains(pos.getX(), pos.getY(), pos.getZ());
	}

	public static boolean contains(int x, int y, int z) {
		RangeMode mode = mode();
		if (mode == RangeMode.ALL) {
			return true;
		}
		int c = coord(x, y, z, axis());
		if (mode == RangeMode.RANGE) {
			int min = Configs.Generic.RANGE_MIN.getIntegerValue();
			int max = Configs.Generic.RANGE_MAX.getIntegerValue();
			int lo = Math.min(min, max);
			int hi = Math.max(min, max);
			return c >= lo && c <= hi;
		}
		int layer = effectiveLayer();
		return switch (mode) {
			case SINGLE -> c == layer;
			case BELOW -> c <= layer;
			case ABOVE -> c >= layer;
			default -> true;
		};
	}

	public static void setHere() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null) {
			return;
		}
		int value = coord(client.player.getBlockPos(), axis());
		if (mode() == RangeMode.RANGE) {
			if (Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue()) {
				Configs.Generic.RANGE_MAX.setIntegerValue(value);
			} else {
				Configs.Generic.RANGE_MIN.setIntegerValue(value);
			}
		} else {
			Configs.Generic.RANGE_LAYER.setIntegerValue(value);
		}
		changed();
	}

	/** 热键上移/下移一层：范围模式调整当前选中的最高层或最低层，其它模式调整当前层。 */
	public static void adjustLayer(int delta) {
		if (mode() == RangeMode.RANGE) {
			if (Configs.Generic.RANGE_HOTKEY_HIGH.getBooleanValue()) {
				Configs.Generic.RANGE_MAX.setIntegerValue(Configs.Generic.RANGE_MAX.getIntegerValue() + delta);
			} else {
				Configs.Generic.RANGE_MIN.setIntegerValue(Configs.Generic.RANGE_MIN.getIntegerValue() + delta);
			}
		} else {
			Configs.Generic.RANGE_LAYER.setIntegerValue(Configs.Generic.RANGE_LAYER.getIntegerValue() + delta);
		}
		changed();
	}
}
