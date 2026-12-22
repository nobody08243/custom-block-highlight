package com.customblockhighlight;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerEntity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 扫描范围来源：自动模式优先用有效的投影(Litematica)选区，没有可用选区（未安装/未创建/角点没设全）时回退扫描玩家周围。
 * 仅投影选区模式下，选区无效就不扫描，不回退到玩家周围。
 */
public final class SelectionSource {
	public record Box(BlockPos min, BlockPos max) {
	}

	public enum Kind {
		LITEMATICA,
		PLAYER,
		NONE
	}

	public record Result(Kind kind, List<Box> boxes, String detail) {
	}

	private static final Logger LOG = LoggerFactory.getLogger("customblockhighlight");
	private static String lastLitematicaError = "";
	private static String lastLoggedError = "";

	private SelectionSource() {
	}

	public static Result current() {
		ScanMode mode = Configs.Generic.SCAN_MODE.getOptionListValue() instanceof ScanMode m ? m : ScanMode.AUTO;
		if (mode != ScanMode.PLAYER) {
			LitematicaRead lita = readLitematica();
			if (!lita.boxes().isEmpty()) {
				return new Result(Kind.LITEMATICA, lita.boxes(), Lang.t("customblockhighlight.sel.litematica", lita.boxes().size()));
			}
			if (mode == ScanMode.SELECTION) {
				if (lita.selectionExists()) {
					// 仅投影选区模式：选区存在但角点没设全，不回退到玩家周围
					return new Result(Kind.NONE, List.of(), Lang.t("customblockhighlight.sel.invalid", lita.error()));
				}
				String err = lastLitematicaError.isEmpty() ? Lang.t("customblockhighlight.sel.not_ready") : lastLitematicaError;
				return new Result(Kind.NONE, List.of(), Lang.t("customblockhighlight.sel.no_selection", err));
			}
			// 自动模式：没有可用选区（未安装/未创建/选区角点没设全）→ 自动回退扫描玩家周围
		}
		MinecraftClient client = MinecraftClient.getInstance();
		PlayerEntity player = client.player;
		if (player != null) {
			int radius = Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue();
			BlockPos center = player.getBlockPos();
			int minY = Math.max(client.world != null ? client.world.getBottomY() : -64, center.getY() - radius);
			int maxY = Math.min(client.world != null ? client.world.getTopYInclusive() : 319, center.getY() + radius);
			Box box = new Box(
					new BlockPos(center.getX() - radius, minY, center.getZ() - radius),
					new BlockPos(center.getX() + radius, maxY, center.getZ() + radius)
			);
			return new Result(Kind.PLAYER, List.of(box), Lang.t("customblockhighlight.sel.player", radius));
		}
		return new Result(Kind.NONE, List.of(), Lang.t("customblockhighlight.status.no_world"));
	}

	/** 当前 Litematica 选区盒子的指纹（无选区返回空串），用于检测“重新选区”。 */
	public static String litematicaSelectionKey() {
		LitematicaRead r = readLitematica();
		if (r.boxes().isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (Box b : r.boxes()) {
			sb.append(b.min().getX()).append(',').append(b.min().getY()).append(',').append(b.min().getZ())
					.append('-').append(b.max().getX()).append(',').append(b.max().getY()).append(',').append(b.max().getZ())
					.append('|');
		}
		return sb.toString();
	}

	private record LitematicaRead(boolean selectionExists, List<Box> boxes, String error) {
	}

	private static LitematicaRead readLitematica() {
		lastLitematicaError = "";
		try {
			Class<?> dataManager = Class.forName("fi.dy.masa.litematica.data.DataManager");
			Object manager = dataManager.getMethod("getSelectionManager").invoke(null);
			if (manager == null) {
				return fail(false, "SelectionManager=null");
			}

			Object selection = invoke(manager, "getCurrentSelection");
			if (selection == null) {
				selection = invoke(manager, "getSimpleSelection");
			}
			if (selection == null) {
				try {
					selection = dataManager.getMethod("getSimpleArea").invoke(null);
				} catch (Throwable ignored) {
				}
			}
			if (selection == null) {
				return fail(false, Lang.t("customblockhighlight.sel.no_current"));
			}

			List<Box> out = new ArrayList<>();
			Object boxesObj = invoke(selection, "getAllSubRegionBoxes");
			if (boxesObj instanceof Collection<?> boxes) {
				for (Object box : boxes) {
					Box b = boxFromLitematicaBox(box);
					if (b != null) {
						out.add(b);
					}
				}
			}
			if (out.isEmpty()) {
				Box b = boxFromLitematicaBox(invoke(selection, "getSelectedSubRegionBox"));
				if (b != null) {
					out.add(b);
				}
			}
			if (out.isEmpty()) {
				return fail(true, Lang.t("customblockhighlight.sel.incomplete"));
			}
			lastLoggedError = "";
			return new LitematicaRead(true, out, "");
		} catch (ClassNotFoundException e) {
			return fail(false, Lang.t("customblockhighlight.sel.not_installed"));
		} catch (Throwable e) {
			return fail(false, e.getClass().getSimpleName() + ": " + e.getMessage());
		}
	}

	private static LitematicaRead fail(boolean selectionExists, String error) {
		lastLitematicaError = error;
		if (!error.equals(lastLoggedError)) {
			lastLoggedError = error;
			LOG.info("[customblockhighlight] Litematica selection: {}", error);
		}
		return new LitematicaRead(selectionExists, List.of(), error);
	}

	private static Box boxFromLitematicaBox(Object box) {
		if (box == null) {
			return null;
		}
		// 注意：Litematica 的 Box.getPos1()/getPos2() 返回的就是 net.minecraft.core.BlockPos，
		// 直接强转即可。不能反射调 getX()/getY()/getZ() —— 正式环境（intermediary 映射）里
		// BlockPos 的方法名是 method_xxxx，按名字反射会找不到方法，导致误报“角点未设全”。
		BlockPos p1 = asBlockPos(first(box, "getPos1", "getCorner1"));
		BlockPos p2 = asBlockPos(first(box, "getPos2", "getCorner2"));
		if (p1 == null && p2 == null) {
			return null;
		}
		if (p1 == null) {
			p1 = p2;
		}
		if (p2 == null) {
			p2 = p1;
		}
		return new Box(
				new BlockPos(Math.min(p1.getX(), p2.getX()), Math.min(p1.getY(), p2.getY()), Math.min(p1.getZ(), p2.getZ())),
				new BlockPos(Math.max(p1.getX(), p2.getX()), Math.max(p1.getY(), p2.getY()), Math.max(p1.getZ(), p2.getZ()))
		);
	}

	private static Object invoke(Object target, String name) {
		try {
			Method method = target.getClass().getMethod(name);
			return method.invoke(target);
		} catch (ReflectiveOperationException ignored) {
			return null;
		}
	}

	private static Object first(Object target, String... names) {
		for (String name : names) {
			Object value = invoke(target, name);
			if (value != null) {
				return value;
			}
		}
		return null;
	}

	private static BlockPos asBlockPos(Object pos) {
		return pos instanceof BlockPos bp ? bp : null;
	}
}
