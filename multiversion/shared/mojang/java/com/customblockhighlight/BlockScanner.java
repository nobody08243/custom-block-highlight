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
import net.minecraft.world.level.chunk.status.ChunkStatus;

import com.customblockhighlight.compat.BlockCompat;

/**
 * 动态扫描器（玩家一直在移动时也能正确工作）：
 *   - 每轮只为「玩家周围的区块窗口」建候选队列（只看已加载区块，按离玩家距离排序），
 *     随玩家移动自动重建队列、优先扫玩家附近新进入范围的区块，不再整选区排序/从头重跑；
 *   - 已完整扫过的区块记进 doneChunks / doneSections 缓存（仅增量扫描），移动后不会重扫；
 *   - 每 tick 用方块数 + 时间双预算限制卡顿，可断点续扫。
 *
 * 「已记录标记方块数量」= 扫描发现过的标记方块累计数量（按坐标去重，可增不减），
 * 只有检测到玩家自己挖掉/放置替换了某个已记录方块时才减 1（由玩家操作 mixin 标记位置）。
 */
public final class BlockScanner {
	private static final double SECTION_R = ConfigDefaults.SCAN_SECTION_RADIUS;
	private static final long DEADLINE_NS_BASE = ConfigDefaults.SCAN_DEADLINE_NS_BASE;
	private static final long DEADLINE_NS_PER_SPEED = ConfigDefaults.SCAN_DEADLINE_NS_PER_SPEED;
	/** 增量缓存上限，防止超大选区长期探索时集合无限膨胀。 */
	private static final int DONE_SECTIONS_CAP = 1_500_000;
	private static final int DONE_CHUNKS_CAP = 400_000;
	/** 重建候选队列的移动阈值（格²）：玩家移动 ≥8 格就按新位置重新排最近的区块。 */
	private static final double QUEUE_REBUILD_DIST_SQ = 64.0;
	/** 玩家操作标记的有效期（tick）：放置/挖掘调用后 5 秒内确认方块确实变了才扣记录数。 */
	private static final int PLAYER_EDIT_TTL_TICKS = 100;

	public record Hit(BlockPos pos, Identifier blockId) {
	}

	private static List<Hit> hits = List.of();
	private static int hitsVersion;
	private static int lastLinkHitsRevision = -1;
	private static final HashMap<Long, Block> found = new HashMap<>();
	private static final HashSet<Long> doneSections = new HashSet<>();
	private static final HashSet<Long> doneChunks = new HashSet<>();
	// ---- 大选区优化模式（仅投影选区，实验性） ----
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
	private static List<SelectionSource.Box> lastBoxes = List.of();
	private static List<int[]> unscannedPosCache = List.of();
	private static long unscannedPosCacheNs;
	private static int unscannedPosCachePcx, unscannedPosCachePcz, unscannedPosCacheRem = -1;
	private static int lastRangeVersion = -1;
	private static Set<Identifier> lastTargetIds;
	private static String lastTgtKeyBase = "";
	private static Object lastLevelRef;
	private static Object lastDimKey;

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
	private static String status = "";
	private static String refreshStamp = "";
	/** 已记录的“标记方块”累计数量：只在扫到新标记方块时增加、只在检测到玩家挖掉/替换时减少。 */
	private static int recorded = 0;
	/** 玩家操作过的坐标（挖掘/放置时由 mixin 标记，validateHits 确认后消费）。 */
	private static final HashMap<Long, Integer> playerEdits = new HashMap<>();
	private static int editTick;
	private static long[] validateKeys;
	private static int validatePos;
	private static int validateTickCounter;
	private static final Identifier WATER_ID = Identifier.withDefaultNamespace("water");
	private static final Identifier LAVA_ID = Identifier.withDefaultNamespace("lava");
	private static String lastSelKey = "";
	private static String lastTgtKey = "";
	private static boolean complete;
	private static double px, py, pz;
	private static int sectionsTotal, sectionsDone;
	private static long chunksTotal, chunksDone;

	// ---- 动态候选队列（玩家周围的已加载区块） ----
	private static int[] qBox = new int[0];
	private static int[] qCx = new int[0];
	private static int[] qCz = new int[0];
	private static int qN;
	private static int qPos;
	private static int qCurSec;
	private static int qCurLocal;
	private static double qPx, qPz;
	private static boolean qHasPx;
	private static boolean qDirty = true;

	private static Set<Block> targets = Set.of();
	private static int targetVersion = -1;
	private static int linkVersion = -1;
	private static final IdentityHashMap<Block, Identifier> idCache = new IdentityHashMap<>();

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

	/** 还没扫到的区块数量（右上角提示用）：大选区模式取持久队列剩余数，普通模式取总区块数-已处理。 */
	public static int unscannedChunks() {
		if (Configs.Generic.SCAN_MODE.getOptionListValue() != ScanMode.SELECTION) {
			return 0;
		}
		if (largeModeActive) {
			return largeBuilt ? largePending.size() : 0;
		}
		return (int) Math.max(0L, chunksTotal - chunksDone);
	}

	/**
	 * 最近的若干个未扫描区块坐标（区块坐标 cx,cz），供右上角像投影一样标注位置。
	 * 只在玩家周围 64 区块窗口里找（缓存 0.4 秒），避免遍历整个超大选区。
	 */
	public static List<int[]> nearestUnscannedChunks(Minecraft client, int max) {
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
		if (!boxes.isEmpty()) {
			final int radius = 64;
			for (int bi = 0; bi < boxes.size(); bi++) {
				SelectionSource.Box b = boxes.get(bi);
				int minCx = Math.max(b.min().getX() >> 4, pcx - radius);
				int maxCx = Math.min(b.max().getX() >> 4, pcx + radius);
				int minCz = Math.max(b.min().getZ() >> 4, pcz - radius);
				int maxCz = Math.min(b.max().getZ() >> 4, pcz + radius);
				for (int cx = minCx; cx <= maxCx; cx++) {
					for (int cz = minCz; cz <= maxCz; cz++) {
						long key = chunkKey(bi, cx, cz);
						if (largeModeActive) {
							if (!largeBuilt || !largePending.contains(key)) {
								continue;
							}
						} else if (doneChunks.contains(key)) {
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

	/** 完扫后玩家又移动了 ≥8 格：客户端每 tick 调一次，及时按新位置继续扫描。 */
	public static boolean playerMovedEnough(Minecraft client) {
		if (client.player == null) {
			return false;
		}
		if (largeModeActive) {
			if (!largeHasPx) {
				return false;
			}
			double ldx = client.player.getX() - largeLastPx;
			double ldz = client.player.getZ() - largeLastPz;
			return ldx * ldx + ldz * ldz >= QUEUE_REBUILD_DIST_SQ;
		}
		if (!qHasPx) {
			return false;
		}
		double dx = client.player.getX() - qPx;
		double dz = client.player.getZ() - qPz;
		return dx * dx + dz * dz >= QUEUE_REBUILD_DIST_SQ;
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
				+ "|large=" + Configs.Generic.LARGE_SELECTION_MODE.getBooleanValue()
				+ "|hits=" + Configs.Generic.MAX_HITS.getIntegerValue()
				+ "|dist=" + Configs.Generic.MAX_DISTANCE.getIntegerValue()
				+ "|r=" + Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue()
				+ "|mode=" + Configs.Generic.SCAN_MODE.getStringValue()
				+ "|range=" + RangeFilter.version()
				+ "|world=" + (Minecraft.getInstance().level == null ? "null"
						: System.identityHashCode(Minecraft.getInstance().level) + ":"
								+ Minecraft.getInstance().level.dimension());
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

	private static void clearQueue() {
		qN = 0;
		qPos = 0;
		qCurSec = 0;
		qCurLocal = 0;
		qDirty = true;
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
		doneChunks.clear();
		clearQueue();
		clearLarge();
		hits = List.of();
		hitsVersion++;
		complete = false;
		sectionsTotal = sectionsDone = 0;
		chunksTotal = chunksDone = 0;
		status = Lang.t("customblockhighlight.status.reset");
	}

	/** 离开世界/回标题时调用：清空旧世界记录，下次进入重新扫描。 */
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

	/** 从目标列表移除某方块后，立刻清掉它的命中与已记录数量，不重扫其它方块。 */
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

	/** 玩家挖掘或使用物品时由 mixin 调用：记录被操作的坐标，validateHits 确认方块真变了才扣已记录数量。 */
	public static void onPlayerEdit(BlockPos pos) {
		if (pos == null) {
			return;
		}
		long key = BlockPos.asLong(pos.getX(), pos.getY(), pos.getZ());
		if (found.containsKey(key)) {
			playerEdits.put(key, editTick + PLAYER_EDIT_TTL_TICKS);
		}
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
		// 切换维度 / 重新进入世界（ClientLevel 实例或维度变了）：自动清空旧世界扫描记录
		Object dimKey = client.level.dimension();
		if (lastLevelRef != null && (lastLevelRef != client.level || !java.util.Objects.equals(lastDimKey, dimKey))) {
			resetProgress();
		}
		lastLevelRef = client.level;
		lastDimKey = dimKey;
		refreshStamp = stamp();
		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		// 渲染范围（显示过滤）变了：只重新发布显示列表，不重扫、不清已记录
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
		boolean incr = Configs.Generic.INCREMENTAL_SCAN.getBooleanValue() || playerMode;
		boolean largeMode = Configs.Generic.LARGE_SELECTION_MODE.getBooleanValue()
				&& sel.kind() == SelectionSource.Kind.LITEMATICA && !LinkFocus.active();
		largeModeActive = largeMode;

		String sk = playerMode ? "player|" + Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue() : keyOf(sel);
		String tkBase = "wl=" + waterloggedMode + "|w=" + waterMode + "|l=" + lavaMode + "|large=" + largeMode;
		String tk = tv + "|" + lv + "|" + tkBase;
		// 只删除目标方块（不涉及添加/改选区/改其它配置）：直接清理该方块的命中与已记录，不整片重扫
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
			doneChunks.clear();
			clearQueue();
			clearLarge();
			largeModeActive = largeMode;
			complete = false;
			sectionsDone = 0;
			chunksDone = 0;
			sectionsTotal = estimateSections(sel);
			chunksTotal = estimateChunks(sel);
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

		if (!complete && playerMovedEnough(client)) {
			// 玩家一直在移动：扫描还没完也按新位置重排候选队列（已扫区块靠缓存跳过）
			qDirty = true;
			if (!incr) {
				doneSections.clear();
				doneChunks.clear();
			}
		}

		if (complete) {
			boolean moved = playerMovedEnough(client);
			if (!moved) {
				if (!incr) {
					publish();
					status = Lang.t("customblockhighlight.status.done", detail, hits.size());
					return;
				}
				// 空闲刷新（每 40 tick）：重建一次玩家周围窗口，看看有没有新加载进来的区块要补扫
				rebuildQueue(client, sel, incr);
				if (qN == 0) {
					publish();
					status = Lang.t("customblockhighlight.status.done", detail, hits.size());
					return;
				}
				complete = false;
			} else {
				complete = false;
				qDirty = true;
				if (!incr) {
					doneSections.clear();
					doneChunks.clear();
				}
			}
		}

		if (qDirty) {
			clearQueue();
			qDirty = false;
			rebuildQueue(client, sel, incr);
		}

		pass(client, sel, incr, detail, waterMode, lavaMode);
	}

	private static void clear(String msg) {
		clearFound();
		doneSections.clear();
		doneChunks.clear();
		clearQueue();
		clearLarge();
		hits = List.of();
		hitsVersion++;
		complete = false;
		chunksTotal = chunksDone = 0;
		sectionsTotal = sectionsDone = 0;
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
		if (waterMode != 0 && state.is(Blocks.WATER)) {
			return waterMode == 2 || state.getValue(BlockStateProperties.LEVEL) == 0;
		}
		if (lavaMode != 0 && state.is(Blocks.LAVA)) {
			return lavaMode == 2 || state.getValue(BlockStateProperties.LEVEL) == 0;
		}
		return false;
	}

	/** 区块缓存键：盒序号 + 区块坐标。 */
	private static long chunkKey(int bi, int cx, int cz) {
		return (((long) (cx + (1 << 25)) & 0x3FFFFFFL) << 38)
				| (((long) (cz + (1 << 25)) & 0x3FFFFFFL) << 12)
				| (bi & 0xFFFL);
	}

	/** 区块节缓存键：盒序号 + 区块坐标 + 节序号。 */
	private static long sectionKey(int bi, int cx, int cz, int si) {
		return (((long) (cx + (1 << 25)) & 0x3FFFFFFL) << 37)
				| (((long) (cz + (1 << 25)) & 0x3FFFFFFL) << 11)
				| (((long) si & 0x3FL) << 5)
				| (bi & 0x1FL);
	}

	/**
	 * 为玩家当前周围建候选区块队列：只收「选区盒子 ∩ 玩家周围窗口 ∩ 已加载」的区块，
	 * 排除增量缓存里已经完整扫完的区块，按离玩家距离从近到远排序。
	 */
	private static void rebuildQueue(Minecraft client, SelectionSource.Result sel, boolean incr) {
		ClientLevel level = client.level;
		if (level == null || client.player == null) {
			qN = 0;
			return;
		}
		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		qPx = px;
		qPz = pz;
		qHasPx = true;
		int maxDist = Configs.Generic.MAX_DISTANCE.getIntegerValue();
		boolean useDist = maxDist > 0;
		int renderDist = 8;
		try {
			renderDist = client.options.getEffectiveRenderDistance();
		} catch (Throwable ignored) {
		}
		renderDist = Math.max(2, renderDist) + 1;
		int rBlocks;
		if (sel.kind() == SelectionSource.Kind.PLAYER) {
			rBlocks = Configs.Generic.PLAYER_SCAN_RADIUS.getIntegerValue() + 16;
		} else {
			rBlocks = useDist ? maxDist + 24 : renderDist * 16;
		}
		int radius = Math.max(1, Math.min(renderDist + 1, (rBlocks + 15) / 16 + 1));
		int pcx = Math.floorDiv((int) Math.floor(px), 16);
		int pcz = Math.floorDiv((int) Math.floor(pz), 16);
		List<SelectionSource.Box> boxes = sel.boxes();
		int[] tb = new int[256];
		int[] tx = new int[256];
		int[] tz = new int[256];
		double[] td = new double[256];
		int n = 0;
		for (int bi = 0; bi < boxes.size(); bi++) {
			SelectionSource.Box b = boxes.get(bi);
			int minCx = Math.max(b.min().getX() >> 4, pcx - radius);
			int maxCx = Math.min(b.max().getX() >> 4, pcx + radius);
			int minCz = Math.max(b.min().getZ() >> 4, pcz - radius);
			int maxCz = Math.min(b.max().getZ() >> 4, pcz + radius);
			for (int cx = minCx; cx <= maxCx; cx++) {
				for (int cz = minCz; cz <= maxCz; cz++) {
					if (incr && doneChunks.contains(chunkKey(bi, cx, cz))) {
						continue;
					}
					if (!level.hasChunk(cx, cz)) {
						continue;
					}
					double dx = ((cx << 4) + 8) - px;
					double dz = ((cz << 4) + 8) - pz;
					double d = dx * dx + dz * dz;
					if (n == tb.length) {
						int cap = tb.length * 2;
						tb = Arrays.copyOf(tb, cap);
						tx = Arrays.copyOf(tx, cap);
						tz = Arrays.copyOf(tz, cap);
						td = Arrays.copyOf(td, cap);
					}
					tb[n] = bi;
					tx[n] = cx;
					tz[n] = cz;
					td[n] = d;
					n++;
				}
			}
		}
		long[] keys = new long[n];
		for (int i = 0; i < n; i++) {
			long bits = Float.floatToRawIntBits((float) td[i]) & 0xFFFFFFFFL;
			keys[i] = (bits << 32) | i;
		}
		Arrays.sort(keys);
		qBox = new int[n];
		qCx = new int[n];
		qCz = new int[n];
		for (int i = 0; i < n; i++) {
			int idx = (int) keys[i];
			qBox[i] = tb[idx];
			qCx[i] = tx[idx];
			qCz[i] = tz[idx];
		}
		qN = n;
		qPos = 0;
		qCurSec = 0;
		qCurLocal = 0;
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
		ClientLevel level = client.level;
		int checked = 0;
		int skipped = 0;
		List<SelectionSource.Box> boxes = sel.boxes();
		int minSectionY = level.getMinY() >> 4;

		if (qN == 0) {
			complete = true;
			publish();
			status = Lang.t("customblockhighlight.status.done", detail, hits.size());
			return;
		}

		for (; qPos < qN; qPos++) {
			int bi = qBox[qPos];
			int cx = qCx[qPos];
			int cz = qCz[qPos];
			if (bi >= boxes.size()) {
				qCurSec = 0;
				qCurLocal = 0;
				continue;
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
				qCurSec = 0;
				qCurLocal = 0;
				continue;
			}
			if (!level.hasChunk(cx, cz)) {
				// 区块还没加载好：不算扫完，等它加载后下次重建队列再扫
				qCurSec = 0;
				qCurLocal = 0;
				continue;
			}
			LevelChunk chunk = level.getChunk(cx, cz);
			LevelChunkSection[] sections = chunk.getSections();
			boolean chunkDistanceSkipped = false;
			int siStart = qCurSec > 0 ? qCurSec : 0;
			if (siStart >= sections.length) {
				siStart = 0;
			}
			for (int si = siStart; si < sections.length; si++) {
				LevelChunkSection section = sections[si];
				int secMinY = (minSectionY + si) << 4;
				if (secMinY > maxY) {
					break;
				}
				int secMaxY = secMinY + 15;
				if (secMaxY < minY) {
					continue;
				}
				long sKey = sectionKey(bi, cx, cz, si);
				if (incr && doneSections.contains(sKey)) {
					qCurSec = si + 1;
					qCurLocal = 0;
					continue;
				}
				boolean fullInside = baseX >= minX && baseX + 15 <= maxX
						&& baseZ >= minZ && baseZ + 15 <= maxZ
						&& secMinY >= minY && secMaxY <= maxY;
				if (useDist) {
					double scx = baseX + 8.0 - px;
					double scy = secMinY + 8.0 - py;
					double scz = baseZ + 8.0 - pz;
					if (scx * scx + scy * scy + scz * scz > cullSq) {
						chunkDistanceSkipped = true;
						skipped++;
						qCurSec = si + 1;
						qCurLocal = 0;
						continue;
					}
				}
				if (section == null || section.hasOnlyAir()) {
					markDone(incr && fullInside, sKey);
					skipped++;
					sectionsDone++;
					qCurSec = si + 1;
					qCurLocal = 0;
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
					qCurSec = si + 1;
					qCurLocal = 0;
					continue;
				}
				if (checked >= maxCheck || System.nanoTime() >= deadline) {
					qCurSec = si;
					qCurLocal = 0;
					publishThrottled();
					status = scanStatus(detail, skipped);
					return;
				}
				PalettedContainer<BlockState> container = section.getStates();
				int y0 = Math.max(minY, secMinY);
				int y1 = Math.min(maxY, secMaxY);
				int nx = x1 - x0 + 1;
				int nz = z1 - z0 + 1;
				int localStart = (si == qCurSec) ? qCurLocal : 0;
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
								qCurSec = si;
								qCurLocal = local;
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
								}
							}
						}
					}
					wzFrom = z0;
					wxFrom = x0;
				}
				markDone(incr && fullInside, sKey);
				sectionsDone++;
				qCurSec = si + 1;
				qCurLocal = 0;
				if (found.size() > limit * 3) {
					publishThrottled();
				}
			}
			if (!chunkDistanceSkipped && incr) {
				if (doneChunks.size() < DONE_CHUNKS_CAP) {
					doneChunks.add(chunkKey(bi, cx, cz));
				}
				chunksDone++;
			} else if (!chunkDistanceSkipped) {
				chunksDone++;
			}
			qCurSec = 0;
			qCurLocal = 0;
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
					int bx = BlockPos.getX(pkey);
					int by = BlockPos.getY(pkey);
					int bz = BlockPos.getZ(pkey);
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
			double dx = BlockPos.getX(k) + 0.5 - px;
			double dy = BlockPos.getY(k) + 0.5 - py;
			double dz = BlockPos.getZ(k) + 0.5 - pz;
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
			list.add(new Hit(new BlockPos(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k)), idOf(b)));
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
	private static boolean processLargeChunk(Minecraft client, SelectionSource.Result sel, int bi, int cx, int cz,
			long key, int waterMode, int lavaMode, int maxCheck) {
		ClientLevel level = client.level;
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
		LevelChunk chunk = level.getChunk(cx, cz);
		LevelChunkSection[] sections = chunk.getSections();
		final boolean wlMode = Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
		final boolean hasTargets = !targets.isEmpty();
		final boolean anyLiquid = waterMode != 0 || lavaMode != 0;
		final int minSectionY = level.getMinY() >> 4;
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
			LevelChunkSection section = sections[si];
			if (section == null || section.hasOnlyAir()) {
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
				continue;
			}
			PalettedContainer<BlockState> container = section.getStates();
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

	private static void scanLargeSelection(Minecraft client, SelectionSource.Result sel, String detail,
			int waterMode, int lavaMode) {
		ClientLevel level = client.level;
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
			moved = dx * dx + dz * dz >= QUEUE_REBUILD_DIST_SQ;
		}
		if (moved) {
			largeHitsDirty = true;
		}
		int renderDist = 8;
		try {
			renderDist = client.options.getEffectiveRenderDistance();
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
			int bx = BlockPos.getX(k);
			int by = BlockPos.getY(k);
			int bz = BlockPos.getZ(k);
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
			list.add(new Hit(new BlockPos(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k)), idOf(b)));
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
		if (hits.isEmpty() && found.isEmpty() && doneSections.isEmpty() && !complete
				&& Lang.t("customblockhighlight.status.disabled").equals(status)) {
			return;
		}
		clearFound();
		doneSections.clear();
		doneChunks.clear();
		clearQueue();
		clearLarge();
		hits = List.of();
		hitsVersion++;
		complete = false;
		chunksTotal = chunksDone = 0;
		sectionsTotal = sectionsDone = 0;
		status = Lang.t("customblockhighlight.status.disabled");
	}

	private static boolean chunkFullyLoaded(ClientLevel level, int cx, int cz) {
		if (!level.hasChunk(cx, cz)) {
			return false;
		}
		try {
			return level.getChunk(cx, cz, ChunkStatus.FULL, false) != null;
		} catch (Throwable ignored) {
			return true;
		}
	}

	/**
	 * 校验已记录的方块是否还在/还是同一种目标：玩家挖掉或替换后立即移除高亮。
	 * 区块未加载/未加载好时一律保留，绝不因玩家远离而误删。
	 * “已记录数量”只在检测到玩家自己挖掘/放置操作改变了该位置时才减 1，其它情况（包括走远、
	 * 区块卸载、其它原因导致方块变化）都不会减少。
	 */
	public static void validateHits(Minecraft client) {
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
			// 大选区优化模式：扫描还没结束时不校验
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
		if (client.level == null || (hits.isEmpty() && found.isEmpty())) {
			return;
		}
		ClientLevel level = client.level;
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
				if (!chunkFullyLoaded(level, p.getX() >> 4, p.getZ() >> 4)) {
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
		//    一轮校验完再重新取快照。只校验已完整加载的区块。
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
			int x = BlockPos.getX(k);
			int y = BlockPos.getY(k);
			int z = BlockPos.getZ(k);
			if (!chunkFullyLoaded(level, x >> 4, z >> 4)) {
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
