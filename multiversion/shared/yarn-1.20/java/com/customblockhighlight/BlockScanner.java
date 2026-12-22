package com.customblockhighlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Identifier;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;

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
	/** 已记录的“标记方块”数量：只在扫到新标记方块时增加、只在检测到被移除时减少，不随玩家远离而减少。 */
	private static int recorded = 0;
	private static double lastPassPx;
	private static double lastPassPz;
	private static long[] validateKeys;
	private static int validatePos;
	private static int validateTickCounter;
	private static final HashMap<Long, Integer> playerEdits = new HashMap<>();
	private static int editTick;
	private static final int PLAYER_EDIT_TTL_TICKS = 100;
	// ---- 大选区优化模式 ----
	private static final HashSet<Long> largePending = new HashSet<>();
	private static final HashMap<Long, LongList> largeChunkHits = new HashMap<>();
	private static boolean largeModeActive;
	private static boolean largeBuilt;
	private static long largePauseKey = Long.MIN_VALUE;
	private static int largePauseSec;
	private static int largePauseLocal;
	private static int largeChecked;
	private static long largeDeadline;
	private static double largeLastPx, largeLastPz;
	private static boolean largeHasPx;
	private static boolean largeHitsDirty;
	private static int largeRenderDist = 8;
	private static long lastLargePublishNs;
	private static List<int[]> unscannedPosCache = List.of();
	private static long unscannedPosCacheNs;
	private static int unscannedPosCachePcx, unscannedPosCachePcz, unscannedPosCacheRem = -1;
	private static int lastRangeVersion = -1;
	private static Set<Identifier> lastTargetIds;
	private static String lastTgtKeyBase = "";
	private static Object lastLevelRef;
	private static Object lastDimKey;
	private static List<SelectionSource.Box> lastBoxes = List.of();

	private static long chunkKey(int bi, int cx, int cz) {
		return (((long) (cx + (1 << 25)) & 0x3FFFFFFL) << 38)
				| (((long) (cz + (1 << 25)) & 0x3FFFFFFL) << 12)
				| (bi & 0xFFFL);
	}

	private static final class LongList {
		long[] a = new long[16];
		int n;

		void add(long v) {
			if (n == a.length) {
				a = Arrays.copyOf(a, n * 2);
			}
			a[n++] = v;
		}
	}
	private static final Identifier WATER_ID = new Identifier("minecraft", "water");
	private static final Identifier LAVA_ID = new Identifier("minecraft", "lava");
	private static String lastSelKey = "";
	private static String lastTgtKey = "";
	private static int rBox;
	private static long rChunk;
	private static int rSec, rLocal;
	private static boolean complete;
	private static boolean hasCenter;
	private static BlockPos lastCenter = BlockPos.ORIGIN;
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

	/** 还没扫到的区块数量（右上角提示用，只在投影选区模式有意义）。 */
	public static int unscannedChunks() {
		if (Configs.Generic.SCAN_MODE.getOptionListValue() != ScanMode.SELECTION) {
			return 0;
		}
		if (largeModeActive) {
			return largeBuilt ? largePending.size() : 0;
		}
		return (int) Math.max(0L, chunksTotal - chunksDone);
	}

	public static List<int[]> nearestUnscannedChunks(MinecraftClient client, int max) {
		if (client == null || client.player == null || max <= 0) {
			return List.of();
		}
		int remaining = unscannedChunks();
		if (remaining <= 0) {
			return List.of();
		}
		int pcx = Math.floorDiv((int) Math.floor(client.player.getX()), 16);
		int pcz = Math.floorDiv((int) Math.floor(client.player.getZ()), 16);
		long now = System.nanoTime();
		if (remaining == unscannedPosCacheRem && pcx == unscannedPosCachePcx && pcz == unscannedPosCachePcz
				&& now - unscannedPosCacheNs < 400_000_000L) {
			return unscannedPosCache;
		}
		double[] bestD = new double[max];
		int[] bestX = new int[max];
		int[] bestZ = new int[max];
		int n = 0;
		double fx = client.player.getX();
		double fz = client.player.getZ();
		List<SelectionSource.Box> boxes = lastBoxes;
		if (!boxes.isEmpty() && largeModeActive && largeBuilt) {
			final int radius = 64;
			for (int bi = 0; bi < boxes.size(); bi++) {
				SelectionSource.Box b = boxes.get(bi);
				int minCx = Math.max(b.min().getX() >> 4, pcx - radius);
				int maxCx = Math.min(b.max().getX() >> 4, pcx + radius);
				int minCz = Math.max(b.min().getZ() >> 4, pcz - radius);
				int maxCz = Math.min(b.max().getZ() >> 4, pcz + radius);
				for (int cx = minCx; cx <= maxCx; cx++) {
					for (int cz = minCz; cz <= maxCz; cz++) {
						if (!largePending.contains(chunkKey(bi, cx, cz))) {
							continue;
						}
						double dx = ((cx << 4) + 8) - fx;
						double dz = ((cz << 4) + 8) - fz;
						double d = dx * dx + dz * dz;
						boolean dup = false;
						for (int j = 0; j < n; j++) {
							if (bestX[j] == cx && bestZ[j] == cz) {
								dup = true;
								break;
							}
						}
						if (dup) {
							continue;
						}
						if (n < max) {
							bestX[n] = cx;
							bestZ[n] = cz;
							bestD[n] = d;
							n++;
						} else if (d < bestD[n - 1]) {
							bestX[n - 1] = cx;
							bestZ[n - 1] = cz;
							bestD[n - 1] = d;
						} else {
							continue;
						}
						int idx = n - 1;
						while (idx > 0 && bestD[idx] < bestD[idx - 1]) {
							double td = bestD[idx];
							bestD[idx] = bestD[idx - 1];
							bestD[idx - 1] = td;
							int tx = bestX[idx];
							bestX[idx] = bestX[idx - 1];
							bestX[idx - 1] = tx;
							int tz = bestZ[idx];
							bestZ[idx] = bestZ[idx - 1];
							bestZ[idx - 1] = tz;
							idx--;
						}
					}
				}
			}
		}
		List<int[]> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			out.add(new int[]{bestX[i], bestZ[i]});
		}
		unscannedPosCache = out;
		unscannedPosCacheNs = now;
		unscannedPosCachePcx = pcx;
		unscannedPosCachePcz = pcz;
		unscannedPosCacheRem = remaining;
		return out;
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
				+ "|mode=" + Configs.Generic.SCAN_MODE.getStringValue()
				+ "|range=" + RangeFilter.version()
				+ "|world=" + (MinecraftClient.getInstance().world == null ? "null"
						: System.identityHashCode(MinecraftClient.getInstance().world) + ":"
								+ MinecraftClient.getInstance().world.getRegistryKey());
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

	/** 已记录的标记方块总数（联动模式直接用联动命中数）。 */
	public static int recordedCount() {
		return LinkFocus.active() ? hits.size() : recorded;
	}

	private static boolean isMarkedBlock(Block b) {
		if (LinkFocus.active()) {
			return LinkFocus.blocks().contains(b);
		}
		if (targets.contains(b)) {
			return true;
		}
		if (b == Blocks.WATER) {
			return liquidMode(Configs.Generic.WATER_SCAN) != 0;
		}
		if (b == Blocks.LAVA) {
			return liquidMode(Configs.Generic.LAVA_SCAN) != 0;
		}
		return false;
	}

	private static void clearFound() {
		found.clear();
		recorded = 0;
		validateKeys = null;
		validatePos = 0;
		validateTickCounter = 0;
		unscannedPosCacheRem = -1;
		unscannedPosCache = List.of();
		playerEdits.clear();
		editTick = 0;
	}

	private static void clearLarge() {
		largePending.clear();
		largeChunkHits.clear();
		largeBuilt = false;
		largePauseKey = Long.MIN_VALUE;
		largePauseSec = 0;
		largePauseLocal = 0;
		largeChecked = 0;
		largeHasPx = false;
		largeHitsDirty = false;
		largeModeActive = false;
	}

	public static void resetProgress() {
		refreshStamp = "";
		clearFound();
		doneSections.clear();
		hits = List.of();
		hitsVersion++;
		rBox = 0;
		rChunk = 0;
		rSec = rLocal = 0;
		complete = false;
		hasCenter = false;
		lastCenter = BlockPos.ORIGIN;
		sectionsTotal = sectionsDone = 0;
		chunksTotal = chunksDone = 0;
		cachedForBox = -1;
		cachedNc = 0;
		streamDirBox = -1;
		clearLarge();
		status = Lang.t("customblockhighlight.status.reset");
	}

	public static void onWorldUnloaded() {
		if (lastLevelRef == null && lastDimKey == null && found.isEmpty() && hits.isEmpty()) {
			return;
		}
		resetProgress();
		lastLevelRef = null;
		lastDimKey = null;
		lastTargetIds = null;
		lastSelKey = "";
		lastTgtKey = "";
		lastTgtKeyBase = "";
	}

	public static void onPlayerEdit(BlockPos pos) {
		if (pos == null) {
			return;
		}
		long key = BlockPos.asLong(pos.getX(), pos.getY(), pos.getZ());
		if (found.containsKey(key)) {
			playerEdits.put(key, editTick + PLAYER_EDIT_TTL_TICKS);
		}
	}

	private static void removeBlockResultsInternal(Block block) {
		if (block == null) {
			return;
		}
		Identifier id = idOf(block);
		boolean changed = false;
		int removed = 0;
		Iterator<Map.Entry<Long, Block>> it = found.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Long, Block> e = it.next();
			if (e.getValue() == block) {
				it.remove();
				removed++;
				changed = true;
			}
		}
		if (removed > 0) {
			recorded = Math.max(0, recorded - removed);
		}
		if (changed) {
			if (!hits.isEmpty()) {
				List<Hit> kept = new ArrayList<>(hits.size());
				for (Hit h : hits) {
					if (!id.equals(h.blockId())) {
						kept.add(h);
					}
				}
				hits = kept.isEmpty() ? List.of() : Collections.unmodifiableList(kept);
				hitsVersion++;
			}
			if (largeModeActive) {
				publishLarge();
			} else if (!LinkFocus.active()) {
				publish();
			}
		}
	}

	public static void scan(MinecraftClient client) {
		if (!Configs.Generic.ENABLED.getBooleanValue()) {
			shutdown();
			return;
		}
		if (client.world == null || client.player == null) {
			clear(Lang.t("customblockhighlight.status.no_world"));
			return;
		}
		Object dimKey = client.world.getRegistryKey();
		if (lastLevelRef != null && (lastLevelRef != client.world || !java.util.Objects.equals(lastDimKey, dimKey))) {
			resetProgress();
		}
		lastLevelRef = client.world;
		lastDimKey = dimKey;
		refreshStamp = stamp();
		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		if (lastRangeVersion != RangeFilter.version()) {
			lastRangeVersion = RangeFilter.version();
			if (!LinkFocus.active()) {
				if (largeModeActive && largeBuilt) {
					publishLarge();
				} else if (!found.isEmpty()) {
					publish();
				}
			}
		}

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
			clearFound();
			hits = List.of();
			hitsVersion++;
			status = Lang.t("customblockhighlight.status.no_targets");
			return;
		}

		SelectionSource.Result sel = SelectionSource.current();
		lastBoxes = sel.boxes();
		String detail = sel.detail();
		if (sel.kind() == SelectionSource.Kind.NONE || sel.boxes().isEmpty()) {
			clear(detail);
			return;
		}

		// 与「分析选区」联动时：直接读存档 region 文件拿坐标，不再重新扫描
		if (LinkFocus.active() && RegionFileSearch.tick(client, sel)) {
			List<Hit> raw = RegionFileSearch.hits(Configs.Generic.MAX_HITS.getIntegerValue());
			List<Hit> filtered = new ArrayList<>(raw.size());
			for (Hit h : raw) {
				if (RangeFilter.contains(h.pos())) {
					filtered.add(h);
				}
			}
			hits = filtered.isEmpty() ? List.of() : Collections.unmodifiableList(filtered);
			int rev = RegionFileSearch.hitsRevision();
			if (rev != lastLinkHitsRevision || lastRangeVersion != RangeFilter.version()) {
				lastLinkHitsRevision = rev;
				lastRangeVersion = RangeFilter.version();
				hitsVersion++;
			}
			status = RegionFileSearch.status(detail);
			complete = true;
			return;
		}

		boolean playerMode = sel.kind() == SelectionSource.Kind.PLAYER;
		// 玩家周围模式也使用区块节缓存：走动触发重新居心时只扫新露出来的边缘区块节
		boolean incr = Configs.Generic.INCREMENTAL_SCAN.getBooleanValue() || playerMode;
		boolean largeMode = Configs.Generic.LARGE_SELECTION_MODE.getBooleanValue()
				&& sel.kind() == SelectionSource.Kind.LITEMATICA && !LinkFocus.active();
		largeModeActive = largeMode;

		if (playerMode) {
			BlockPos c = client.player.getBlockPos();
			if (!hasCenter || c.getManhattanDistance(lastCenter) >= PLAYER_RECENTER) {
				boolean first = !hasCenter;
				lastCenter = c;
				hasCenter = true;
				if (first) {
					clearFound();
					doneSections.clear();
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
		String tkBase = "wl=" + waterloggedMode + "|w=" + waterMode + "|l=" + lavaMode + "|large=" + largeMode;
		String tk = tv + "|" + lv + "|" + tkBase;
		Set<Identifier> curIds = LinkFocus.active() ? null : new java.util.HashSet<>(Targets.colorMap().keySet());
		boolean removalOnly = curIds != null && lastTargetIds != null
				&& curIds.size() < lastTargetIds.size() && lastTargetIds.containsAll(curIds)
				&& sk.equals(lastSelKey) && tkBase.equals(lastTgtKeyBase);
		if (!sk.equals(lastSelKey) || (!removalOnly && !tk.equals(lastTgtKey))) {
			lastSelKey = sk;
			lastTgtKey = tk;
			lastTgtKeyBase = tkBase;
			clearFound();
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
			clearLarge();
			largeModeActive = largeMode;
		} else if (removalOnly) {
			for (Identifier rid : lastTargetIds) {
				if (!curIds.contains(rid)) {
					BlockCompat.blockOptional(rid).ifPresent(BlockScanner::removeBlockResultsInternal);
				}
			}
			lastTgtKey = tk;
			lastTgtKeyBase = tkBase;
		}
		lastTargetIds = curIds;
		if (largeMode) {
			largeModeActive = true;
			if (!largeBuilt) {
				buildLargePending(sel);
			}
			scanLargeSelection(client, sel, detail, waterMode, lavaMode);
			return;
		}

		// 增量扫描时（选区模式）：还有未扫描区块（超出显示距离/未加载/还没轮到）时，玩家移动 ≥8 格
		// 就自动重跑一遍，把新进入范围/新加载的区块扫掉（已扫区块节命中缓存直接跳过，不会重扫）。
		if (complete && incr && unscannedChunks() > 0) {
			double mx = client.player.getX() - lastPassPx;
			double mz = client.player.getZ() - lastPassPz;
			if (mx * mx + mz * mz >= 64.0) {
				sectionsDone = 0;
				chunksDone = 0;
				rBox = 0;
				rChunk = 0;
				rSec = rLocal = 0;
				complete = false;
			}
		}

		if (complete && incr) {
			publish();
			status = Lang.t("customblockhighlight.status.done", detail, hits.size());
			return;
		}

		pass(client, sel, incr, detail, waterMode, lavaMode);
	}

	private static void clear(String msg) {
		clearFound();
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
		clearLarge();
		status = msg;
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
		if (waterMode != 0 && state.isOf(Blocks.WATER)) {
			return waterMode == 2 || state.get(net.minecraft.block.FluidBlock.LEVEL) == 0;
		}
		if (lavaMode != 0 && state.isOf(Blocks.LAVA)) {
			return lavaMode == 2 || state.get(net.minecraft.block.FluidBlock.LEVEL) == 0;
		}
		return false;
	}

	private static void pass(MinecraftClient client, SelectionSource.Result sel, boolean incr, String detail,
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
		lastPassPx = px;
		lastPassPz = pz;
		ClientWorld level = client.world;
		int checked = 0;
		int skipped = 0;
		List<SelectionSource.Box> boxes = sel.boxes();
		int minSectionY = level.getBottomY() >> 4;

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
				// 大选区补扫时大多数区块节走缓存，格数预算不会触发，这里用时间预算保证不卡顿
				if ((ci & 63) == 0 && ci > startChunk && System.nanoTime() >= deadline) {
					rBox = bi;
					rChunk = ci;
					rSec = 0;
					rLocal = 0;
					publishThrottled();
					status = scanStatus(detail, skipped);
					return;
				}
				int cx;
				int cz;
				double cd;
				if (useList) {
					int ii = (int) ci;
					cx = cachedCxs[ii];
					cz = cachedCzs[ii];
					cd = cachedCds[ii];
				} else {
					long i = ci / ncz;
					long j = ci % ncz;
					cx = (int) (dirX > 0 ? minCx + i : maxCx - i);
					cz = (int) (dirZ > 0 ? minCz + j : maxCz - j);
					double dx = ((cx << 4) + 8) - px;
					double dz = ((cz << 4) + 8) - pz;
					cd = dx * dx + dz * dz;
				}

				boolean chunkAllDone = true;
				if (!level.isChunkLoaded(cx, cz)) {
					// 区块还没加载/超出视距：算“未扫描”，走近加载后会补扫
					continue;
				}
				WorldChunk chunk = level.getChunk(cx, cz);
				ChunkSection[] sections = chunk.getSectionArray();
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
						// 整块在最大显示距离外：未扫描，不计入 chunksDone，也不写缓存（走近后重跑会扫）
						continue;
					}
				}

				int sec0 = (ci == startChunk) ? boxStartSec : 0;
				for (int si = sec0; si < sections.length; si++) {
					ChunkSection section = sections[si];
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
						sectionsDone++;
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
							// 距离外未扫描：不写缓存、不算进度、该区块不算已扫完（走近后重跑会补扫）
							chunkAllDone = false;
							skipped++;
							continue;
						}
					}

					if (section == null || section.isEmpty()) {
						markDone(incr && fullInside, sKey);
						skipped++;
						sectionsDone++;
						continue;
					}

					boolean hasT;
					try {
						hasT = section.hasAny(st -> (hasTargets && targets.contains(st.getBlock()))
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
						publishThrottled();
						status = scanStatus(detail, skipped);
						return;
					}

					PalettedContainer<BlockState> container = section.getBlockStateContainer();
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
									publishThrottled();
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
									long key = BlockPos.asLong(wx, wy, wz);
									Block prev = found.put(key, block);
									if (prev == null) {
										if (isMarkedBlock(block)) {
											recorded++;
										}
									} else if (prev != block) {
										if (isMarkedBlock(prev)) {
											recorded--;
										}
										if (isMarkedBlock(block)) {
											recorded++;
										}
									}
								}
							}
						}
						wzFrom = z0;
						wxFrom = x0;
					}

					markDone(incr && fullInside, sKey);
					sectionsDone++;

					if (found.size() > limit * 3) {
						publishThrottled();
					}
				}
				if (chunkAllDone) {
					chunksDone++;
				}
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

	// ---- 大选区优化模式实现（仅投影选区，实验性） ----

	private static int chunkKeyBox(long k) {
		return (int) (k & 0xFFFL);
	}

	private static int chunkKeyCx(long k) {
		return (int) (((k >>> 38) & 0x3FFFFFFL) - (1 << 25));
	}

	private static int chunkKeyCz(long k) {
		return (int) (((k >>> 12) & 0x3FFFFFFL) - (1 << 25));
	}

	private static long plainChunkKey(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	/** 把整个选区按区块切成待处理队列（离玩家距离不作为固定顺序，每 tick 只挑玩家附近已加载的）。 */
	private static void buildLargePending(SelectionSource.Result sel) {
		largePending.clear();
		largeChunkHits.clear();
		largePauseKey = Long.MIN_VALUE;
		largePauseSec = 0;
		largePauseLocal = 0;
		for (int bi = 0; bi < sel.boxes().size(); bi++) {
			SelectionSource.Box b = sel.boxes().get(bi);
			int minCx = b.min().getX() >> 4;
			int maxCx = b.max().getX() >> 4;
			int minCz = b.min().getZ() >> 4;
			int maxCz = b.max().getZ() >> 4;
			for (int cx = minCx; cx <= maxCx; cx++) {
				for (int cz = minCz; cz <= maxCz; cz++) {
					largePending.add(chunkKey(bi, cx, cz));
				}
			}
		}
		largeBuilt = true;
		largeHitsDirty = true;
	}

	private static void maybePublishLarge(boolean force) {
		if (!largeHitsDirty && !force) {
			return;
		}
		long now = System.nanoTime();
		if (!force && found.size() > 400 && now - lastLargePublishNs < 200_000_000L) {
			return;
		}
		publishLarge();
	}

	/** 大选区模式只从玩家附近区块的命中里挑最近的 maxHits 条显示，不遍历整个 found。 */
	private static void publishLarge() {
		lastLargePublishNs = System.nanoTime();
		int limit = Configs.Generic.MAX_HITS.getIntegerValue();
		int maxDist = Configs.Generic.MAX_DISTANCE.getIntegerValue();
		double maxDistSq = maxDist > 0 ? (double) maxDist * maxDist : 0.0;
		int rc = maxDist > 0
				? Math.max(1, Math.min(largeRenderDist + 1, (maxDist + 15) / 16 + 2))
				: largeRenderDist + 1;
		int pcx = Math.floorDiv((int) Math.floor(px), 16);
		int pcz = Math.floorDiv((int) Math.floor(pz), 16);
		LongList buf = new LongList();
		for (int cx = pcx - rc; cx <= pcx + rc; cx++) {
			for (int cz = pcz - rc; cz <= pcz + rc; cz++) {
				LongList l = largeChunkHits.get(plainChunkKey(cx, cz));
				if (l == null) {
					continue;
				}
				for (int i = 0; i < l.n; i++) {
					long pkey = l.a[i];
					int bx = BlockPos.unpackLongX(pkey);
					int by = BlockPos.unpackLongY(pkey);
					int bz = BlockPos.unpackLongZ(pkey);
					if (!RangeFilter.contains(bx, by, bz)) {
						continue;
					}
					if (maxDist > 0) {
						double dx = bx + 0.5 - px;
						double dy = by + 0.5 - py;
						double dz = bz + 0.5 - pz;
						if (dx * dx + dy * dy + dz * dz > maxDistSq) {
							continue;
						}
					}
					buf.add(pkey);
				}
			}
		}
		int size = buf.n;
		if (size == 0) {
			hits = List.of();
			hitsVersion++;
			largeLastPx = px;
			largeLastPz = pz;
			largeHasPx = true;
			largeHitsDirty = false;
			return;
		}
		long[] keys = new long[size];
		long[] order = new long[size];
		for (int i = 0; i < size; i++) {
			long k = buf.a[i];
			keys[i] = k;
			double dx = BlockPos.unpackLongX(k) + 0.5 - px;
			double dy = BlockPos.unpackLongY(k) + 0.5 - py;
			double dz = BlockPos.unpackLongZ(k) + 0.5 - pz;
			long bits = Float.floatToRawIntBits((float) (dx * dx + dy * dy + dz * dz)) & 0xFFFFFFFFL;
			order[i] = (bits << 32) | i;
		}
		int n = Math.min(limit, size);
		if (size > n) {
			selectSmallest(order, 0, size - 1, n - 1);
			Arrays.sort(order, 0, n);
		} else {
			Arrays.sort(order);
		}
		List<Hit> list = new ArrayList<>(n);
		for (int j = 0; j < n; j++) {
			long k = keys[(int) order[j]];
			Block b = found.get(k);
			if (b == null) {
				continue;
			}
			list.add(new Hit(new BlockPos(BlockPos.unpackLongX(k), BlockPos.unpackLongY(k), BlockPos.unpackLongZ(k)), idOf(b)));
		}
		hits = Collections.unmodifiableList(list);
		hitsVersion++;
		largeLastPx = px;
		largeLastPz = pz;
		largeHasPx = true;
		largeHitsDirty = false;
	}

	/**
	 * 扫描一个区块在选区内的所有方块（不按最大显示距离逐方块剔除，整块扫完从 pending 移除）。
	 * 返回 true=区块扫完；false=预算用完，暂停位置存进 largePause*，下 tick 继续。
	 */
	private static boolean processLargeChunk(MinecraftClient client, SelectionSource.Result sel, int bi, int cx, int cz,
			long key, int waterMode, int lavaMode, int maxCheck) {
		ClientWorld level = client.world;
		List<SelectionSource.Box> boxes = sel.boxes();
		if (level == null || bi < 0 || bi >= boxes.size()) {
			return true;
		}
		SelectionSource.Box box = boxes.get(bi);
		final int minX = box.min().getX();
		final int minY = box.min().getY();
		final int minZ = box.min().getZ();
		final int maxX = box.max().getX();
		final int maxY = box.max().getY();
		final int maxZ = box.max().getZ();
		final int baseX = cx << 4;
		final int baseZ = cz << 4;
		final int x0 = Math.max(minX, baseX);
		final int x1 = Math.min(maxX, baseX + 15);
		final int z0 = Math.max(minZ, baseZ);
		final int z1 = Math.min(maxZ, baseZ + 15);
		if (x0 > x1 || z0 > z1) {
			return true;
		}
		WorldChunk chunk = level.getChunk(cx, cz);
		ChunkSection[] sections = chunk.getSectionArray();
		final boolean wlMode = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		final boolean hasTargets = !targets.isEmpty();
		final boolean anyLiquid = waterMode != 0 || lavaMode != 0;
		final int minSectionY = level.getBottomY() >> 4;
		int startSi = (key == largePauseKey) ? largePauseSec : 0;
		int startLocal = (key == largePauseKey) ? largePauseLocal : 0;
		if (startSi < 0) {
			startSi = 0;
		}
		for (int si = startSi; si < sections.length; si++) {
			int secMinY = (minSectionY + si) << 4;
			if (secMinY > maxY) {
				break;
			}
			int secMaxY = secMinY + 15;
			if (secMaxY < minY) {
				continue;
			}
			ChunkSection section = sections[si];
			if (section == null || section.isEmpty()) {
				continue;
			}
			boolean hasT;
			try {
				hasT = section.hasAny(st -> (hasTargets && targets.contains(st.getBlock()))
						|| (wlMode && BlockCompat.isWaterlogged(st))
						|| (anyLiquid && matchesLiquid(st, waterMode, lavaMode)));
			} catch (Throwable ex) {
				hasT = true;
			}
			if (!hasT) {
				continue;
			}
			PalettedContainer<BlockState> container = section.getBlockStateContainer();
			int y0 = Math.max(minY, secMinY);
			int y1 = Math.min(maxY, secMaxY);
			int nx = x1 - x0 + 1;
			int nz = z1 - z0 + 1;
			int total = nx * nz * (y1 - y0 + 1);
			int local = (si == startSi && startLocal > 0 && startLocal < total) ? startLocal : 0;
			int wyStart = y0 + local / (nx * nz);
			int rem = local % (nx * nz);
			int wzFrom = z0 + rem / nx;
			int wxFrom = x0 + rem % nx;
			for (int wy = wyStart; wy <= y1; wy++) {
				int ly = wy - secMinY;
				for (int wz = wzFrom; wz <= z1; wz++) {
					int lz = wz - baseZ;
					int wx0 = (wy == wyStart && wz == wzFrom) ? wxFrom : x0;
					for (int wx = wx0; wx <= x1; wx++) {
						if (largeChecked >= maxCheck || ((largeChecked & 511) == 0 && System.nanoTime() >= largeDeadline)) {
							largePauseKey = key;
							largePauseSec = si;
							largePauseLocal = local;
							return false;
						}
						largeChecked++;
						local++;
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
							long pkey = BlockPos.asLong(wx, wy, wz);
							Block prev = found.put(pkey, block);
							if (prev == null) {
								if (isMarkedBlock(block)) {
									recorded++;
								}
								largeChunkHits.computeIfAbsent(plainChunkKey(cx, cz), k -> new LongList()).add(pkey);
								largeHitsDirty = true;
							}
						}
					}
				}
				wzFrom = z0;
				wxFrom = x0;
			}
		}
		return true;
	}

	private static boolean chunkFullyLoaded(ClientWorld level, int cx, int cz) {
		return level.isChunkLoaded(cx, cz);
	}

	private static void scanLargeSelection(MinecraftClient client, SelectionSource.Result sel, String detail,
			int waterMode, int lavaMode) {
		ClientWorld level = client.world;
		if (level == null || client.player == null) {
			return;
		}
		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		boolean moved = !largeHasPx;
		if (!moved) {
			double dx = px - largeLastPx;
			double dz = pz - largeLastPz;
			moved = dx * dx + dz * dz >= 64.0;
		}
		if (moved) {
			largeHitsDirty = true;
		}
		int renderDist = 8;
		try {
			renderDist = client.options.getClampedViewDistance();
		} catch (Throwable ignored) {
		}
		largeRenderDist = Math.max(2, renderDist) + 1;

		if (largePending.isEmpty()) {
			complete = true;
			if (largeHitsDirty || moved) {
				publishLarge();
			}
			status = Lang.t("customblockhighlight.status.done", detail);
			return;
		}
		complete = false;

		final int maxCheck = budget();
		final long deadline = System.nanoTime() + deadlineNs(Configs.Generic.SCAN_SPEED.getIntegerValue());
		largeChecked = 0;
		largeDeadline = deadline;

		// 先继续上次暂停的区块（如果它还在 pending 且已加载）
		boolean budgetExhausted = false;
		if (largePauseKey != Long.MIN_VALUE) {
			long pk = largePauseKey;
			if (!largePending.contains(pk)) {
				largePauseKey = Long.MIN_VALUE;
			} else {
				int pbi = chunkKeyBox(pk);
				int pcx0 = chunkKeyCx(pk);
				int pcz0 = chunkKeyCz(pk);
				if (chunkFullyLoaded(level, pcx0, pcz0)) {
					if (processLargeChunk(client, sel, pbi, pcx0, pcz0, pk, waterMode, lavaMode, maxCheck)) {
						largePending.remove(pk);
						largePauseKey = Long.MIN_VALUE;
					} else {
						budgetExhausted = true;
					}
				}
			}
		}

		if (!budgetExhausted) {
			final int maxDist = Configs.Generic.MAX_DISTANCE.getIntegerValue();
			final boolean useDist = maxDist > 0;
			int radius = useDist
					? Math.max(1, Math.min(largeRenderDist + 1, (maxDist + 15) / 16 + 1))
					: largeRenderDist + 1;
			int pcx = Math.floorDiv((int) Math.floor(px), 16);
			int pcz = Math.floorDiv((int) Math.floor(pz), 16);
			int cap = 256;
			int[] cBi = new int[cap];
			int[] cCx = new int[cap];
			int[] cCz = new int[cap];
			double[] cD = new double[cap];
			int n = 0;
			List<SelectionSource.Box> boxes = sel.boxes();
			for (int bi = 0; bi < boxes.size(); bi++) {
				SelectionSource.Box b = boxes.get(bi);
				int minCx = Math.max(b.min().getX() >> 4, pcx - radius);
				int maxCx = Math.min(b.max().getX() >> 4, pcx + radius);
				int minCz = Math.max(b.min().getZ() >> 4, pcz - radius);
				int maxCz = Math.min(b.max().getZ() >> 4, pcz + radius);
				for (int cx = minCx; cx <= maxCx; cx++) {
					for (int cz = minCz; cz <= maxCz; cz++) {
						long key = chunkKey(bi, cx, cz);
						if (!largePending.contains(key)) {
							continue;
						}
						if (key == largePauseKey) {
							continue;
						}
						if (!chunkFullyLoaded(level, cx, cz)) {
							continue;
						}
						if (n == cap) {
							cap *= 2;
							cBi = Arrays.copyOf(cBi, cap);
							cCx = Arrays.copyOf(cCx, cap);
							cCz = Arrays.copyOf(cCz, cap);
							cD = Arrays.copyOf(cD, cap);
						}
						double dx = ((cx << 4) + 8) - px;
						double dz = ((cz << 4) + 8) - pz;
						cBi[n] = bi;
						cCx[n] = cx;
						cCz[n] = cz;
						cD[n] = dx * dx + dz * dz;
						n++;
					}
				}
			}
			long[] order = new long[n];
			for (int i = 0; i < n; i++) {
				long bits = Float.floatToRawIntBits((float) cD[i]) & 0xFFFFFFFFL;
				order[i] = (bits << 32) | i;
			}
			Arrays.sort(order);
			for (int oi = 0; oi < n; oi++) {
				int i = (int) order[oi];
				if (largeChecked >= maxCheck || System.nanoTime() >= deadline) {
					break;
				}
				int bi = cBi[i];
				int cx = cCx[i];
				int cz = cCz[i];
				long key = chunkKey(bi, cx, cz);
				if (!largePending.contains(key) || key == largePauseKey) {
					continue;
				}
				if (!chunkFullyLoaded(level, cx, cz)) {
					continue;
				}
				if (processLargeChunk(client, sel, bi, cx, cz, key, waterMode, lavaMode, maxCheck)) {
					largePending.remove(key);
					if (key == largePauseKey) {
						largePauseKey = Long.MIN_VALUE;
					}
				} else {
					break;
				}
			}
		}

		if (largePending.isEmpty()) {
			complete = true;
			publishLarge();
			status = Lang.t("customblockhighlight.status.done", detail);
		} else {
			maybePublishLarge(false);
			status = Lang.t("customblockhighlight.status.scanning", detail);
		}
	}

	private static void markDone(boolean incr, long sKey) {
		if (incr && doneSections.size() < DONE_SECTIONS_CAP) {
			doneSections.add(sKey);
		}
	}

	private static long lastPublishNs;

	/** 扫描过程中限制重建命中列表的频率（大选区记录很多时避免每 tick 都排序）。 */
	private static void publishThrottled() {
		long now = System.nanoTime();
		if (found.size() <= 400 || now - lastPublishNs >= 120_000_000L) {
			publish();
		}
	}

	private static void publish() {
		lastPublishNs = System.nanoTime();
		int limit = Configs.Generic.MAX_HITS.getIntegerValue();
		int size = found.size();
		if (size == 0) {
			hits = List.of();
			hitsVersion++;
			return;
		}
		// 只生成“最近的 N 个”用于渲染/HUD 列表；found 里保留全部已记录方块（不因远离而丢弃）
		long[] keys = new long[size];
		long[] order = new long[size];
		int i = 0;
		double fx = px, fy = py, fz = pz;
		for (Long k : found.keySet()) {
			int bx = BlockPos.unpackLongX(k);
			int by = BlockPos.unpackLongY(k);
			int bz = BlockPos.unpackLongZ(k);
			if (!RangeFilter.contains(bx, by, bz)) {
				continue;
			}
			keys[i] = k;
			double dx = bx + 0.5 - fx;
			double dy = by + 0.5 - fy;
			double dz = bz + 0.5 - fz;
			long bits = Float.floatToRawIntBits((float) (dx * dx + dy * dy + dz * dz)) & 0xFFFFFFFFL;
			order[i] = (bits << 32) | i;
			i++;
		}
		size = i;
		if (size == 0) {
			hits = List.of();
			hitsVersion++;
			return;
		}
		int n = Math.min(limit, size);
		if (size > n) {
			selectSmallest(order, 0, size - 1, n - 1);
			Arrays.sort(order, 0, n);
		} else {
			Arrays.sort(order);
		}
		List<Hit> list = new ArrayList<>(n);
		for (int j = 0; j < n; j++) {
			long k = keys[(int) order[j]];
			Block b = found.get(k);
			list.add(new Hit(new BlockPos(BlockPos.unpackLongX(k), BlockPos.unpackLongY(k), BlockPos.unpackLongZ(k)), idOf(b)));
		}
		hits = Collections.unmodifiableList(list);
		hitsVersion++;
	}

	/** 原地把前 k+1 小的元素移到数组前部（快速选择，O(n) 平均）。 */
	private static void selectSmallest(long[] a, int left, int right, int k) {
		while (left < right) {
			long pivot = a[(left + right) >>> 1];
			int i = left;
			int j = right;
			while (i <= j) {
				while (a[i] < pivot) {
					i++;
				}
				while (a[j] > pivot) {
					j--;
				}
				if (i <= j) {
					long t = a[i];
					a[i] = a[j];
					a[j] = t;
					i++;
					j--;
				}
			}
			if (k <= j) {
				right = j;
			} else if (k >= i) {
				left = i;
			} else {
				break;
			}
		}
	}

	/** 模组关闭时调用：取消后台读档并清空所有缓存，不做任何扫描/文件读取。 */
	public static void shutdown() {
		RegionFileSearch.cancel();
		if (hits.isEmpty() && found.isEmpty() && doneSections.isEmpty() && !complete && Lang.t("customblockhighlight.status.disabled").equals(status)) {
			return;
		}
		clearFound();
		doneSections.clear();
		clearLarge();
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
	 * 校验已记录的方块是否还在/还是同一种目标：玩家挖掉或替换后立即移除。
	 * 每 tick 校验 HUD 列表里的命中；每 10 tick 校验全部已记录位置（远离玩家的也能检测到被挖掉）。
	 * 区块未加载的位置无法校验，保留原样。
	 */
	public static void validateHits(MinecraftClient client) {
		editTick++;
		if (!playerEdits.isEmpty()) {
			Iterator<Map.Entry<Long, Integer>> it = playerEdits.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<Long, Integer> e = it.next();
				if (e.getValue() < editTick) {
					it.remove();
				}
			}
		}
		if (largeModeActive && !complete) {
			return;
		}
		int interval = Configs.Generic.VALIDATE_INTERVAL_TICKS.getIntegerValue();
		if (interval < 1) {
			interval = 1;
		} else if (interval > 100) {
			interval = 100;
		}
		if (++validateTickCounter < interval) {
			return;
		}
		validateTickCounter = 0;
		if (client.world == null || (hits.isEmpty() && found.isEmpty())) {
			return;
		}
		ClientWorld level = client.world;
		boolean link = LinkFocus.active();
		boolean wl = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		int wMode = liquidMode(Configs.Generic.WATER_SCAN);
		int lMode = liquidMode(Configs.Generic.LAVA_SCAN);
		boolean anyLiquid = wMode != 0 || lMode != 0;

		// 1) 每 tick：校验 HUD 列表里的命中
		if (!hits.isEmpty()) {
			List<Hit> list = hits;
			List<Hit> kept = null;
			for (int i = 0; i < list.size(); i++) {
				Hit h = list.get(i);
				BlockPos p = h.pos();
				if (!level.isChunkLoaded(p)) {
					if (kept != null) {
						kept.add(h);
					}
					continue;
				}
				BlockState st = level.getBlockState(p);
				Block b = st.getBlock();
				boolean ok;
				if (link) {
					ok = LinkFocus.blocks().contains(b);
				} else {
					long key = BlockPos.asLong(p.getX(), p.getY(), p.getZ());
					Block expected = found.get(key);
					boolean matched = targets.contains(b)
							|| (wl && BlockCompat.isWaterlogged(st))
							|| (anyLiquid && matchesLiquid(st, wMode, lMode));
					ok = matched && (expected == null || expected == b);
					if (!ok) {
						Block old = found.remove(key);
						boolean edited = playerEdits.remove(key) != null;
						if (edited && old != null && isMarkedBlock(old)) {
							recorded = Math.max(0, recorded - 1);
						}
					}
				}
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
				}
			}
			if (kept != null) {
				hits = Collections.unmodifiableList(kept);
				hitsVersion++;
			}
		}

		// 2) 分片校验 found 里的全部已记录位置：每 tick 最多校验 512 个，
		//    一轮校验完再重新取快照。只看已加载的区块，保证远离玩家的记录不会误删。
		if (link) {
			return;
		}
		if (validateKeys == null || validatePos >= validateKeys.length) {
			if (found.isEmpty()) {
				validateKeys = null;
				validatePos = 0;
				return;
			}
			validateKeys = new long[found.size()];
			int idx = 0;
			for (Long k : found.keySet()) {
				validateKeys[idx++] = k;
			}
			validatePos = 0;
			return;
		}
		int end = Math.min(validateKeys.length, validatePos + 512);
		boolean changed = false;
		for (; validatePos < end; validatePos++) {
			long k = validateKeys[validatePos];
			Block expected = found.get(k);
			if (expected == null) {
				continue;
			}
			int x = BlockPos.unpackLongX(k);
			int y = BlockPos.unpackLongY(k);
			int z = BlockPos.unpackLongZ(k);
			if (!level.isChunkLoaded(x >> 4, z >> 4)) {
				continue;
			}
			BlockState st = level.getBlockState(new BlockPos(x, y, z));
			Block b = st.getBlock();
			boolean ok = b == expected && (targets.contains(b)
					|| (wl && BlockCompat.isWaterlogged(st))
					|| (anyLiquid && matchesLiquid(st, wMode, lMode)));
			if (!ok) {
				found.remove(k);
				boolean edited = playerEdits.remove(k) != null;
				if (edited && isMarkedBlock(expected)) {
					recorded = Math.max(0, recorded - 1);
				}
				changed = true;
			}
		}
		if (changed) {
			if (largeModeActive) {
				publishLarge();
			} else {
				publish();
			}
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
