package com.customblockhighlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

import com.customblockhighlight.compat.BlockCompat;

/**
 * 区块节级剔除的扫描器：近处区块优先，支持增量缓存，每 tick 用方块数 + 时间双预算限制卡顿。
 *
 * 超大选区（类似投影的“分析选区”）：
 *   - 不再按体积整盒跳过；区块列数 ≤ {@link #SORT_LIMIT} 时按离玩家距离排序后扫，
 *     更大时改为不建大数组的流式分区块扫描（从离玩家最近的角开始，逐区块推进，随时可断点续扫）；
 *   - HUD 状态里显示「未扫区块 N」和扫描百分比，直到全部扫完。
 */
public final class BlockScanner {
	private static final int PLAYER_RECENTER = ConfigDefaults.SCAN_PLAYER_RECENTER;
	private static final double SECTION_R = ConfigDefaults.SCAN_SECTION_RADIUS;
	private static final long DEADLINE_NS_BASE = ConfigDefaults.SCAN_DEADLINE_NS_BASE;
	private static final long DEADLINE_NS_PER_SPEED = ConfigDefaults.SCAN_DEADLINE_NS_PER_SPEED;
	/** 区块中心到该区块内任意方块的最远水平距离（8√2 格），用于“命中已满”提前结束判定。 */
	private static final double CHUNK_RADIUS_SLACK = 11.3137085;
	/** 区块列数不超过此值才建数组+排序；更大的选区走流式分区块扫描（不分配大数组）。 */
	private static final int SORT_LIMIT = 262_144;
	/** 增量缓存最多记住的已扫区块节数量，防止超大选区长期运行时 HashSet 无限膨胀。 */
	private static final int DONE_SECTIONS_CAP = 1_000_000;

	public record Hit(BlockPos pos, Identifier blockId) {
	}

	private static List<Hit> hits = List.of();
	private static int hitsVersion;
	private static int lastLinkHitsRevision = -1;
	private static final HashMap<Long, Block> found = new HashMap<>();
	private static final HashSet<Long> doneSections = new HashSet<>();
	private static String status = "";
	private static String refreshStamp = "";
	private static final Identifier WATER_ID = Identifier.withDefaultNamespace("water");
	private static final Identifier LAVA_ID = Identifier.withDefaultNamespace("lava");
	private static String lastSelKey = "";
	private static String lastTgtKey = "";
	private static int rBox;
	private static long rChunk;
	private static int rSec, rLocal;
	private static boolean complete;
	private static boolean hasCenter;
	private static BlockPos lastCenter = BlockPos.ZERO;
	private static double px, py, pz;
	private static int sectionsTotal, sectionsDone;
	private static long chunksTotal, chunksDone;

	private static Set<Block> targets = Set.of();
	private static int targetVersion = -1;
	private static int linkVersion = -1;
	private static final IdentityHashMap<Block, Identifier> idCache = new IdentityHashMap<>();

	private static int cachedForBox = -1;
	private static int streamDirBox = -1;
	private static int streamDirX = 1;
	private static int streamDirZ = 1;
	private static double cachedPx, cachedPz;
	private static int[] cachedCxs = new int[0];
	private static int[] cachedCzs = new int[0];
	private static double[] cachedCds = new double[0];
	private static int cachedNc;

	private BlockScanner() {
	}

	public static List<Hit> hits() {
		return hits;
	}

	/** hits 列表每次变化（重扫/完成/发布）都递增，渲染端据此缓存盒子列表。 */
	public static int hitsVersion() {
		return hitsVersion;
	}

	public static String status() {
		return status;
	}

	public static boolean isScanComplete() {
		return complete;
	}

	/** 还没扫到的区块数量（右上角提示用）。 */
	public static int unscannedChunks() {
		return (int) Math.max(0L, chunksTotal - chunksDone);
	}

	/** 扫描进度百分比 0~100。 */
	public static int scanPercent() {
		return (int) Math.min(100L, (long) sectionsDone * 100L / Math.max(1, sectionsTotal));
	}

	/** 与扫描相关的配置/目标/联动是否变了：变了要立即重扫，不能等 40 tick 的空闲刷新。 */
	public static boolean refreshNeeded() {
		return !stamp().equals(refreshStamp);
	}

	private static String stamp() {
		return Targets.version() + "|" + LinkFocus.version()
				+ "|wl=" + Configs.Generic.SCAN_WATERLOGGED.getBooleanValue()
				+ "|w=" + liquidMode(Configs.Generic.WATER_SCAN)
				+ "|l=" + liquidMode(Configs.Generic.LAVA_SCAN)
				+ "|inc=" + Configs.Generic.INCREMENTAL_SCAN.getBooleanValue()
				+ "|hits=" + Configs.Generic.MAX_HITS.getIntegerValue()
				+ "|dist=" + Configs.Generic.MAX_DISTANCE.getIntegerValue()
				+ "|r=" + Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue()
				+ "|mode=" + Configs.Generic.SCAN_MODE.getStringValue();
	}

	/** 该方块是否属于玩家“标记”的目标（目标列表、或显式开启的水/岩浆检测）。含水检测的额外命中不算。 */
	public static boolean isMarkedId(Identifier id) {
		if (LinkFocus.active()) {
			return LinkFocus.ids().contains(id);
		}
		if (Targets.colorMap().containsKey(id)) {
			return true;
		}
		if (WATER_ID.equals(id) && liquidMode(Configs.Generic.WATER_SCAN) != 0) {
			return true;
		}
		return LAVA_ID.equals(id) && liquidMode(Configs.Generic.LAVA_SCAN) != 0;
	}

	public static void resetProgress() {
		refreshStamp = "";
		found.clear();
		doneSections.clear();
		hits = List.of();
		hitsVersion++;
		rBox = 0;
		rChunk = 0;
		rSec = rLocal = 0;
		complete = false;
		hasCenter = false;
		lastCenter = BlockPos.ZERO;
		sectionsTotal = sectionsDone = 0;
		chunksTotal = chunksDone = 0;
		cachedForBox = -1;
		cachedNc = 0;
		streamDirBox = -1;
		status = Lang.t("customblockhighlight.status.reset");
	}

	public static void scan(Minecraft client) {
		if (!Configs.Generic.ENABLED.getBooleanValue()) {
			shutdown();
			return;
		}
		if (client.level == null || client.player == null) {
			clear(Lang.t("customblockhighlight.status.no_world"));
			return;
		}
		refreshStamp = stamp();

		boolean waterloggedMode = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		int waterMode = liquidMode(Configs.Generic.WATER_SCAN);
		int lavaMode = liquidMode(Configs.Generic.LAVA_SCAN);
		int tv = Targets.version();
		int lv = LinkFocus.version();
		if (tv != targetVersion || lv != linkVersion) {
			targetVersion = tv;
			linkVersion = lv;
			rebuildTargets();
		}
		if (targets.isEmpty() && !waterloggedMode && waterMode == 0 && lavaMode == 0) {
			found.clear();
			hits = List.of();
			hitsVersion++;
			status = Lang.t("customblockhighlight.status.no_targets");
			return;
		}

		SelectionSource.Result sel = SelectionSource.current();
		String detail = LinkFocus.active()
				? Lang.t("customblockhighlight.status.link_prefix", LinkFocus.size(), LinkFocus.label()) + " · " + sel.detail()
				: sel.detail();
		if (sel.kind() == SelectionSource.Kind.NONE || sel.boxes().isEmpty()) {
			clear(detail);
			return;
		}

		// 与「分析选区」联动时：直接读存档 region 文件拿坐标，不再重新扫描
		if (LinkFocus.active() && RegionFileSearch.tick(client, sel)) {
			hits = RegionFileSearch.hits(Configs.Generic.MAX_HITS.getIntegerValue());
			int rev = RegionFileSearch.hitsRevision();
			if (rev != lastLinkHitsRevision) {
				lastLinkHitsRevision = rev;
				hitsVersion++;
			}
			status = RegionFileSearch.status(detail);
			complete = true;
			return;
		}

		boolean playerMode = sel.kind() == SelectionSource.Kind.PLAYER;
		// 玩家周围模式也使用区块节缓存：走动触发重新居心时只扫新露出来的边缘区块节
		boolean incr = Configs.Generic.INCREMENTAL_SCAN.getBooleanValue() || playerMode;

		if (playerMode) {
			BlockPos c = client.player.blockPosition();
			if (!hasCenter || c.distManhattan(lastCenter) >= PLAYER_RECENTER) {
				boolean first = !hasCenter;
				lastCenter = c;
				hasCenter = true;
				if (first) {
					found.clear();
					doneSections.clear();
				} else {
					pruneFoundToBoxes(sel);
				}
				rBox = 0;
				rChunk = 0;
				rSec = rLocal = 0;
				complete = false;
				cachedForBox = -1;
				sectionsDone = 0;
				sectionsTotal = estimateSections(sel);
				chunksDone = 0;
				chunksTotal = estimateChunks(sel);
			}
		}

		// 玩家周围模式的选区盒子随玩家移动而变，缓存不因盒子变化而清空（由 recenter 增量处理）
		String sk = playerMode ? "player|" + Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue() : keyOf(sel);
		String tk = tv + "|" + lv + "|wl=" + waterloggedMode + "|w=" + waterMode + "|l=" + lavaMode;
		if (!sk.equals(lastSelKey) || !tk.equals(lastTgtKey)) {
			lastSelKey = sk;
			lastTgtKey = tk;
			found.clear();
			doneSections.clear();
			rBox = 0;
			rChunk = 0;
			rSec = rLocal = 0;
			complete = false;
			sectionsDone = 0;
			sectionsTotal = estimateSections(sel);
			chunksDone = 0;
			chunksTotal = estimateChunks(sel);
			cachedForBox = -1;
			streamDirBox = -1;
		}

		if (complete && incr) {
			publish();
			status = Lang.t("customblockhighlight.status.done", detail, hits.size());
			return;
		}

		pass(client, sel, incr, detail, waterMode, lavaMode);
	}

	private static void clear(String msg) {
		found.clear();
		doneSections.clear();
		hits = List.of();
		hitsVersion++;
		complete = false;
		rBox = 0;
		rChunk = 0;
		rSec = rLocal = 0;
		cachedForBox = -1;
		streamDirBox = -1;
		chunksTotal = chunksDone = 0;
		sectionsTotal = sectionsDone = 0;
		status = msg;
	}

	/** 玩家移动后重新居心：丢弃已经不在新框内的旧命中（框内的保留，不用重扫）。 */
	private static void pruneFoundToBoxes(SelectionSource.Result sel) {
		if (found.isEmpty()) {
			return;
		}
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (SelectionSource.Box b : sel.boxes()) {
			minX = Math.min(minX, b.min().getX());
			minY = Math.min(minY, b.min().getY());
			minZ = Math.min(minZ, b.min().getZ());
			maxX = Math.max(maxX, b.max().getX());
			maxY = Math.max(maxY, b.max().getY());
			maxZ = Math.max(maxZ, b.max().getZ());
		}
		final int fx0 = minX, fy0 = minY, fz0 = minZ, fx1 = maxX, fy1 = maxY, fz1 = maxZ;
		found.keySet().removeIf(k -> {
			int x = BlockPos.getX(k);
			int y = BlockPos.getY(k);
			int z = BlockPos.getZ(k);
			return x < fx0 || x > fx1 || y < fy0 || y > fy1 || z < fz0 || z > fz1;
		});
	}

	private static void rebuildTargets() {
		Set<Block> set = Collections.newSetFromMap(new IdentityHashMap<>());
		if (LinkFocus.active()) {
			set.addAll(LinkFocus.blocks());
		} else {
			for (Identifier id : Targets.colorMap().keySet()) {
				BlockCompat.blockOptional(id).ifPresent(set::add);
			}
		}
		targets = set;
		idCache.clear();
	}

	private static Identifier idOf(Block b) {
		Identifier id = idCache.get(b);
		if (id != null) {
			return id;
		}
		id = BlockCompat.keyOf(b);
		idCache.put(b, id);
		return id;
	}

	private static int budget() {
		int s = Configs.Generic.SCAN_SPEED.getIntegerValue();
		return ConfigDefaults.SCAN_BASE_BUDGET + (s - 1) * ConfigDefaults.SCAN_BUDGET_PER_SPEED;
	}

	private static long deadlineNs(int speed) {
		return DEADLINE_NS_BASE + (speed - 1) * DEADLINE_NS_PER_SPEED;
	}

	private static String scanStatus(String detail, int skipped) {
		int pct = (int) Math.min(99L, (long) sectionsDone * 100L / Math.max(1, sectionsTotal));
		long remaining = Math.max(0L, chunksTotal - chunksDone);
		return Lang.t("customblockhighlight.status.scanning", detail, pct, remaining, hits.size(), skipped);
	}

	private static int liquidMode(fi.dy.masa.malilib.config.options.ConfigOptionList option) {
		Object v = option.getOptionListValue();
		return v instanceof LiquidScanMode m ? m.ordinal() : 0;
	}

	/** 水/岩浆方块匹配：0=关闭, 1=只扫源头(level==0), 2=源头+流动。 */
	private static boolean matchesLiquid(BlockState state, int waterMode, int lavaMode) {
		if (waterMode != 0 && state.is(Blocks.WATER)) {
			return waterMode == 2 || state.getValue(BlockStateProperties.LEVEL) == 0;
		}
		if (lavaMode != 0 && state.is(Blocks.LAVA)) {
			return lavaMode == 2 || state.getValue(BlockStateProperties.LEVEL) == 0;
		}
		return false;
	}

	private static void pass(Minecraft client, SelectionSource.Result sel, boolean incr, String detail,
			int waterMode, int lavaMode) {
		final int limit = Configs.Generic.MAX_HITS.getIntegerValue();
		final int maxCheck = budget();
		final int maxDist = Configs.Generic.MAX_DISTANCE.getIntegerValue();
		final boolean useDist = maxDist > 0;
		final double maxDistSq = useDist ? (double) maxDist * maxDist : 0.0;
		final double cullSq = useDist ? (maxDist + SECTION_R) * (maxDist + SECTION_R) : 0.0;
		final boolean wlMode = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		final boolean hasTargets = !targets.isEmpty();
		final boolean anyLiquid = waterMode != 0 || lavaMode != 0;
		final int speed = Configs.Generic.SCAN_SPEED.getIntegerValue();
		final long deadline = System.nanoTime() + deadlineNs(speed);

		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		double cutoffCd = computeCutoffCd(limit);
		ClientLevel level = client.level;
		int checked = 0;
		int skipped = 0;
		List<SelectionSource.Box> boxes = sel.boxes();
		int minSectionY = level.getMinY() >> 4;

		for (int bi = Math.max(0, rBox); bi < boxes.size(); bi++) {
			SelectionSource.Box box = boxes.get(bi);
			final int minX = box.min().getX();
			final int minY = box.min().getY();
			final int minZ = box.min().getZ();
			final int maxX = box.max().getX();
			final int maxY = box.max().getY();
			final int maxZ = box.max().getZ();
			final int minCx = minX >> 4;
			final int maxCx = maxX >> 4;
			final int minCz = minZ >> 4;
			final int maxCz = maxZ >> 4;
			final long ncx = (long) maxCx - minCx + 1;
			final long ncz = (long) maxCz - minCz + 1;
			final long totalChunks = ncx * ncz;
			final boolean useList = totalChunks <= SORT_LIMIT;

			if (useList) {
				boolean moved = cachedForBox == bi
						&& (Math.abs(px - cachedPx) + Math.abs(pz - cachedPz) >= 4.0);
				if (cachedForBox != bi || moved) {
					cachedPx = px;
					cachedPz = pz;
					int n = (int) totalChunks;
					if (cachedCxs.length < n) {
						cachedCxs = new int[n];
						cachedCzs = new int[n];
						cachedCds = new double[n];
					}
					int nc = 0;
					for (int cx = minCx; cx <= maxCx; cx++) {
						for (int cz = minCz; cz <= maxCz; cz++) {
							double dx = ((cx << 4) + 8) - px;
							double dz = ((cz << 4) + 8) - pz;
							cachedCxs[nc] = cx;
							cachedCzs[nc] = cz;
							cachedCds[nc] = dx * dx + dz * dz;
							nc++;
						}
					}
					// 按距离从近到远：打包 (float 位模式, 下标) 成 long 用 Arrays.sort，O(n log n)
					long[] keys = new long[nc];
					for (int i = 0; i < nc; i++) {
						long bits = Float.floatToRawIntBits((float) cachedCds[i]) & 0xFFFFFFFFL;
						keys[i] = (bits << 32) | i;
					}
					Arrays.sort(keys);
					int[] xs = new int[nc];
					int[] zs = new int[nc];
					double[] ds = new double[nc];
					for (int i = 0; i < nc; i++) {
						int idx = (int) keys[i];
						xs[i] = cachedCxs[idx];
						zs[i] = cachedCzs[idx];
						ds[i] = cachedCds[idx];
					}
					System.arraycopy(xs, 0, cachedCxs, 0, nc);
					System.arraycopy(zs, 0, cachedCzs, 0, nc);
					System.arraycopy(ds, 0, cachedCds, 0, nc);
					cachedNc = nc;
					if (bi == rBox && moved) {
						rChunk = 0;
						rSec = 0;
						rLocal = 0;
					}
					cachedForBox = bi;
				}
			}

			// 流式模式：从离玩家最近的一侧开始逐区块推进。
			// 方向每个盒子只定一次并缓存，玩家移动导致方向翻转时不会让断点 rChunk 对不上。
			if (streamDirBox != bi) {
				streamDirBox = bi;
				streamDirX = px < ((minCx + maxCx) * 8.0 + 8.0) ? 1 : -1;
				streamDirZ = pz < ((minCz + maxCz) * 8.0 + 8.0) ? 1 : -1;
			}
			final int dirX = streamDirX;
			final int dirZ = streamDirZ;

			final long count = useList ? cachedNc : totalChunks;
			final long startChunk = (bi == rBox) ? rChunk : 0;
			final int boxStartSec = (bi == rBox) ? rSec : 0;
			final int boxStartLocal = (bi == rBox) ? rLocal : 0;

			for (long ci = Math.max(0, startChunk); ci < count; ci++) {
				int cx;
				int cz;
				double cd;
				if (useList) {
					int ii = (int) ci;
					cx = cachedCxs[ii];
					cz = cachedCzs[ii];
					cd = cachedCds[ii];
					if (cd > cutoffCd) {
						// 列表按距离升序：后面的区块不可能再找到更近的方块 → 本盒结束
						chunksDone += count - ci;
						break;
					}
				} else {
					long i = ci / ncz;
					long j = ci % ncz;
					cx = (int) (dirX > 0 ? minCx + i : maxCx - i);
					cz = (int) (dirZ > 0 ? minCz + j : maxCz - j);
					double dx = ((cx << 4) + 8) - px;
					double dz = ((cz << 4) + 8) - pz;
					cd = dx * dx + dz * dz;
					if (cd > cutoffCd) {
						chunksDone++;
						continue;
					}
				}

				if (!level.hasChunk(cx, cz)) {
					chunksDone++;
					continue;
				}
				LevelChunk chunk = level.getChunk(cx, cz);
				LevelChunkSection[] sections = chunk.getSections();
				int baseX = cx << 4;
				int baseZ = cz << 4;
				int x0 = Math.max(minX, baseX);
				int x1 = Math.min(maxX, baseX + 15);
				int z0 = Math.max(minZ, baseZ);
				int z1 = Math.min(maxZ, baseZ + 15);
				if (x0 > x1 || z0 > z1) {
					chunksDone++;
					continue;
				}
				// 整个区块都在最大显示距离之外（留 8√2 余量）→ 直接跳过，不进区块节循环
				if (useDist) {
					double qx = Math.max(0.0, Math.max(x0 - px, px - (x1 + 1)));
					double qz = Math.max(0.0, Math.max(z0 - pz, pz - (z1 + 1)));
					if (qx * qx + qz * qz > cullSq) {
						chunksDone++;
						if (incr) {
							// 不标记区块节完成：玩家走近后还需要重新扫这里（只在玩家模式下会走到这条分支）
						}
						continue;
					}
				}

				int sec0 = (ci == startChunk) ? boxStartSec : 0;
				for (int si = sec0; si < sections.length; si++) {
					LevelChunkSection section = sections[si];
					int secMinY = (minSectionY + si) << 4;
					if (secMinY > maxY) {
						break;
					}
					int secMaxY = secMinY + 15;
					if (secMaxY < minY) {
						continue;
					}

					long sKey = (((long) cx) << 42) ^ (((long) cz) << 16) ^ (si & 0xFFFF);
					if (incr && doneSections.contains(sKey)) {
						continue;
					}
					// 只有完整落在扫描框内的区块节才能写进缓存：边缘区块节在玩家移动/框变化后
					// 可能包含更多方块，不能标记为“已扫完”。
					boolean fullInside = baseX >= minX && baseX + 15 <= maxX
							&& baseZ >= minZ && baseZ + 15 <= maxZ
							&& secMinY >= minY && secMaxY <= maxY;

					// 先做便宜的区块节距离剔除，再做调色板 maybeHas
					if (useDist) {
						double scx = baseX + 8.0 - px;
						double scy = secMinY + 8.0 - py;
						double scz = baseZ + 8.0 - pz;
						if (scx * scx + scy * scy + scz * scz > cullSq) {
							markDone(incr && fullInside, sKey);
							skipped++;
							sectionsDone++;
							continue;
						}
					}

					if (section == null || section.hasOnlyAir()) {
						markDone(incr && fullInside, sKey);
						skipped++;
						sectionsDone++;
						continue;
					}

					boolean hasT;
					try {
						hasT = section.maybeHas(st -> (hasTargets && targets.contains(st.getBlock()))
								|| (wlMode && BlockCompat.isWaterlogged(st))
								|| (anyLiquid && matchesLiquid(st, waterMode, lavaMode)));
					} catch (Throwable ex) {
						hasT = true;
					}
					if (!hasT) {
						markDone(incr && fullInside, sKey);
						skipped++;
						sectionsDone++;
						continue;
					}

					if (checked >= maxCheck || System.nanoTime() >= deadline) {
						rBox = bi;
						rChunk = ci;
						rSec = si;
						rLocal = 0;
						publish();
						status = scanStatus(detail, skipped);
						return;
					}

					PalettedContainer<BlockState> container = section.getStates();
					int y0 = Math.max(minY, secMinY);
					int y1 = Math.min(maxY, secMaxY);
					int nx = x1 - x0 + 1;
					int nz = z1 - z0 + 1;
					int localStart = (ci == startChunk && si == sec0) ? boxStartLocal : 0;
					if (localStart >= nx * nz * (y1 - y0 + 1)) {
						localStart = 0;
					}
					int local = localStart;
					int wyStart = y0 + localStart / (nx * nz);
					int rem = localStart % (nx * nz);
					int wzFrom = z0 + rem / nx;
					int wxFrom = x0 + rem % nx;

					for (int wy = wyStart; wy <= y1; wy++) {
						int ly = wy - secMinY;
						double dy = (wy + 0.5) - py;
						double dy2 = dy * dy;
						for (int wz = wzFrom; wz <= z1; wz++) {
							int lz = wz - baseZ;
							int wx0 = (wy == wyStart && wz == wzFrom) ? wxFrom : x0;
							double base2 = 0.0;
							if (useDist) {
								double dz = (wz + 0.5) - pz;
								base2 = dy2 + dz * dz;
								if (base2 > maxDistSq) {
									local += x1 - wx0 + 1;
									continue;
								}
							}
							for (int wx = wx0; wx <= x1; wx++) {
								if (checked >= maxCheck || ((checked & 511) == 0 && System.nanoTime() >= deadline)) {
									rBox = bi;
									rChunk = ci;
									rSec = si;
									rLocal = local;
									publish();
									status = scanStatus(detail, skipped);
									return;
								}
								checked++;
								local++;
								if (useDist) {
									double dx = (wx + 0.5) - px;
									if (base2 + dx * dx > maxDistSq) {
										continue;
									}
								}
								BlockState state = container.get(wx - baseX, ly, lz);
								Block block = state.getBlock();
								boolean match = hasTargets && targets.contains(block);
								if (!match && wlMode && BlockCompat.isWaterlogged(state)) {
									match = true;
								}
								if (!match && anyLiquid && matchesLiquid(state, waterMode, lavaMode)) {
									match = true;
								}
								if (match) {
									found.put(BlockPos.asLong(wx, wy, wz), block);
								}
							}
						}
						wzFrom = z0;
						wxFrom = x0;
					}

					markDone(incr && fullInside, sKey);
					sectionsDone++;

					if (found.size() > limit * 3) {
						publish();
						cutoffCd = computeCutoffCd(limit);
					}
					if (useList && found.size() >= limit && ci > startChunk + 2 && cachedCds[(int) ci] > 64 * 64) {
						rBox = bi;
						rChunk = ci + 1;
						rSec = 0;
						rLocal = 0;
						chunksDone++;
						publish();
						status = Lang.t("customblockhighlight.status.near_full", detail, hits.size());
						return;
					}
				}
				chunksDone++;
			}
			rBox = bi + 1;
			rChunk = 0;
			rSec = 0;
			rLocal = 0;
			cachedForBox = -1;
			streamDirBox = -1;
		}

		complete = true;
		publish();
		status = Lang.t("customblockhighlight.status.done", detail, hits.size());
	}

	private static void markDone(boolean incr, long sKey) {
		if (incr && doneSections.size() < DONE_SECTIONS_CAP) {
			doneSections.add(sKey);
		}
	}

	private static void publish() {
		int limit = Configs.Generic.MAX_HITS.getIntegerValue();
		int size = found.size();
		if (size == 0) {
			hits = List.of();
			hitsVersion++;
			return;
		}
		// 按距离平方排序：打包 (float 位模式, 下标) 成 long 用 Arrays.sort，O(n log n)
		long[] keys = new long[size];
		long[] order = new long[size];
		int i = 0;
		double fx = px, fy = py, fz = pz;
		for (Long k : found.keySet()) {
			keys[i] = k;
			double dx = BlockPos.getX(k) + 0.5 - fx;
			double dy = BlockPos.getY(k) + 0.5 - fy;
			double dz = BlockPos.getZ(k) + 0.5 - fz;
			long bits = Float.floatToRawIntBits((float) (dx * dx + dy * dy + dz * dz)) & 0xFFFFFFFFL;
			order[i] = (bits << 32) | i;
			i++;
		}
		Arrays.sort(order);
		int n = Math.min(limit, size);
		List<Hit> list = new ArrayList<>(n);
		if (size > limit) {
			HashMap<Long, Block> next = new HashMap<>(n * 2);
			for (int j = 0; j < n; j++) {
				long k = keys[(int) order[j]];
				Block b = found.get(k);
				next.put(k, b);
				list.add(new Hit(new BlockPos(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k)), idOf(b)));
			}
			found.clear();
			found.putAll(next);
		} else {
			for (int j = 0; j < n; j++) {
				long k = keys[(int) order[j]];
				Block b = found.get(k);
				list.add(new Hit(new BlockPos(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k)), idOf(b)));
			}
		}
		hits = Collections.unmodifiableList(list);
		hitsVersion++;
	}

	/**
	 * 命中数已满时返回一个“区块中心距离平方”阈值：中心比它远的区块不可能再提供更近的方块。
	 * 未满时返回 Double.MAX_VALUE（不提前结束）。
	 */
	private static double computeCutoffCd(int limit) {
		if (hits.size() < limit || hits.isEmpty()) {
			return Double.MAX_VALUE;
		}
		Hit last = hits.get(hits.size() - 1);
		double dx = last.pos().getX() + 0.5 - px;
		double dy = last.pos().getY() + 0.5 - py;
		double dz = last.pos().getZ() + 0.5 - pz;
		double r = Math.sqrt(dx * dx + dy * dy + dz * dz) + CHUNK_RADIUS_SLACK;
		return r * r;
	}

	/** 模组关闭时调用：取消后台读档并清空所有缓存，不做任何扫描/文件读取。 */
	public static void shutdown() {
		RegionFileSearch.cancel();
		if (hits.isEmpty() && found.isEmpty() && doneSections.isEmpty() && !complete && Lang.t("customblockhighlight.status.disabled").equals(status)) {
			return;
		}
		found.clear();
		doneSections.clear();
		hits = List.of();
		hitsVersion++;
		rBox = 0;
		rChunk = 0;
		rSec = rLocal = 0;
		complete = false;
		cachedForBox = -1;
		streamDirBox = -1;
		chunksTotal = chunksDone = 0;
		sectionsTotal = sectionsDone = 0;
		status = Lang.t("customblockhighlight.status.disabled");
	}

	/**
	 * 校验当前已高亮的方块是否还在/还是目标：玩家挖掉或换掉后立即移除，不必重扫整个选区。
	 * 区块未加载的位置无法校验，保留原样。
	 */
	public static void validateHits(Minecraft client) {
		if (hits.isEmpty() || client.level == null) {
			return;
		}
		ClientLevel level = client.level;
		List<Hit> list = hits;
		boolean link = LinkFocus.active();
		Set<Block> linkBlocks = link ? Collections.newSetFromMap(new java.util.IdentityHashMap<>()) : null;
		if (link) {
			linkBlocks.addAll(LinkFocus.blocks());
		}
		boolean wl = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		int wMode = liquidMode(Configs.Generic.WATER_SCAN);
		int lMode = liquidMode(Configs.Generic.LAVA_SCAN);
		List<Hit> kept = null;
		for (int i = 0; i < list.size(); i++) {
			Hit h = list.get(i);
			BlockPos p = h.pos();
			if (!level.hasChunkAt(p)) {
				if (kept != null) {
					kept.add(h);
				}
				continue;
			}
			BlockState st = level.getBlockState(p);
			Block b = st.getBlock();
			boolean matched = link
					? linkBlocks.contains(b)
					: targets.contains(b) || (wl && BlockCompat.isWaterlogged(st)) || matchesLiquid(st, wMode, lMode);
			// 还必须仍是同一种方块：例如水源被台阶/石板填成含水方块后，旧的“水”命中应移除而不是继续显示原 ID
			boolean ok = matched && (link || BlockCompat.keyOf(b).equals(h.blockId()));
			if (ok) {
				if (kept != null) {
					kept.add(h);
				}
			} else {
				if (kept == null) {
					kept = new ArrayList<>(list.size());
					for (int j = 0; j < i; j++) {
						kept.add(list.get(j));
					}
				}
				found.remove(BlockPos.asLong(p.getX(), p.getY(), p.getZ()));
			}
		}
		if (kept != null) {
			hits = Collections.unmodifiableList(kept);
			hitsVersion++;
		}
	}

	private static int estimateSections(SelectionSource.Result sel) {
		long total = 0;
		for (SelectionSource.Box b : sel.boxes()) {
			long cx = (long) (b.max().getX() >> 4) - (b.min().getX() >> 4) + 1;
			long cz = (long) (b.max().getZ() >> 4) - (b.min().getZ() >> 4) + 1;
			long sy = (long) (b.max().getY() >> 4) - (b.min().getY() >> 4) + 1;
			total += Math.max(1L, cx) * Math.max(1L, cz) * Math.max(1L, sy);
		}
		return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, total));
	}

	private static long estimateChunks(SelectionSource.Result sel) {
		long total = 0;
		for (SelectionSource.Box b : sel.boxes()) {
			long cx = (long) (b.max().getX() >> 4) - (b.min().getX() >> 4) + 1;
			long cz = (long) (b.max().getZ() >> 4) - (b.min().getZ() >> 4) + 1;
			long n = Math.max(1L, cx) * Math.max(1L, cz);
			total = total > Long.MAX_VALUE - n ? Long.MAX_VALUE : total + n;
		}
		return Math.max(1L, total);
	}

	private static String keyOf(SelectionSource.Result sel) {
		StringBuilder sb = new StringBuilder(sel.kind().name());
		for (SelectionSource.Box b : sel.boxes()) {
			sb.append('|').append(b.min().getX()).append(',').append(b.min().getY()).append(',')
					.append(b.min().getZ()).append('-').append(b.max().getX()).append(',')
					.append(b.max().getY()).append(',').append(b.max().getZ());
		}
		return sb.toString();
	}
}
