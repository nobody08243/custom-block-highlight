package com.customblockhighlight;

import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 与「分析选区」联动时的坐标来源：不再用扫描器重新扫区块，而是直接用原版
 * RegionFile/NbtIo 读取存档的 region 文件（*.mca），从区块 NBT 的 block_states
 * 调色板里解码出所有选中方块（可多选）的坐标。一次读档同时找多个方块。
 *
 * 仅在单人（内置服务器）且能定位存档 region 目录时启用；否则调用方回退到内存扫描。
 * 读档在独立后台线程里做，不卡主线程；每读完一个区域就发布一次结果。
 */
public final class RegionFileSearch {
	private static final int MAX_STORED = 8192;
	/** 选区覆盖的区域文件数超过这个值（比如选了整个世界）就不读档，回退内存扫描。 */
	private static final long MAX_REGIONS = 65_536L;

	private record Raw(long pos, Identifier id) {
	}

	private record Snapshot(List<Raw> list, int version) {
	}

	private static volatile boolean supported;
	private static volatile String jobKey = "";
	private static volatile Thread current;
	private static volatile boolean done;
	private static volatile boolean cancelled;
	private static volatile String error = "";
	private static volatile long regionsTotal, regionsDone, chunksRead;
	private static volatile Snapshot snap = new Snapshot(List.of(), 0);
	private static volatile double px, py, pz;

	private static int cachedVersion = -1;
	private static double cachedPx, cachedPy, cachedPz;
	private static Raw[] cachedSorted = new Raw[0];
	private static int hitsRevision;

	private RegionFileSearch() {
	}

	/** 每 tick 调用：维持/启动读档任务并刷新玩家坐标。返回 true 表示当前结果由读档提供。 */
	public static boolean tick(Minecraft client, SelectionSource.Result sel) {
		supported = false;
		if (!LinkFocus.active() || client.level == null || client.player == null) {
			cancel();
			return false;
		}
		px = client.player.getX();
		py = client.player.getY();
		pz = client.player.getZ();
		if (!client.hasSingleplayerServer()) {
			cancel();
			return false;
		}
		IntegratedServer server = client.getSingleplayerServer();
		if (server == null) {
			cancel();
			return false;
		}
		Path worldDir = server.getWorldPath(LevelResource.ROOT);
		Path regionDir = regionDir(worldDir, client.level);
		if (regionDir == null || !Files.isDirectory(regionDir)) {
			cancel();
			return false;
		}

		List<SelectionSource.Box> boxes = sel.boxes();
		long regionCount = countRegions(boxes);
		if (regionCount <= 0 || regionCount > MAX_REGIONS) {
			cancel();
			return false;
		}
		supported = true;

		int limit = Configs.Generic.MAX_HITS.getIntegerValue();
		int maxDist = Configs.Generic.MAX_DISTANCE.getIntegerValue();
		String key = regionDir + "|" + LinkFocus.key() + "|" + limit + "|" + maxDist + "|" + boxesKey(boxes);
		if (!key.equals(jobKey)) {
			start(client.level.dimension(), regionDir, boxes, LinkFocus.ids(), maxDist, limit, key, regionCount);
		}
		return true;
	}

	public static String status(String detail) {
		String err = error;
		if (!err.isEmpty()) {
			return detail + " · " + Lang.t("customblockhighlight.rfs.fail", err);
		}
		if (done) {
			return detail + " · " + Lang.t("customblockhighlight.rfs.done", snap.list().size());
		}
		return detail + " · " + Lang.t("customblockhighlight.rfs.progress", regionsDone, regionsTotal, chunksRead, snap.list().size());
	}

	/** 最近的 limit 个命中（按离玩家距离升序）。只在结果变化/玩家移动 2 格时重排一次。 */
	public static int hitsRevision() {
		return hitsRevision;
	}

	public static List<BlockScanner.Hit> hits(int limit) {
		Snapshot sn = snap;
		List<Raw> list = sn.list();
		if (list.isEmpty()) {
			return List.of();
		}
		if (sn.version() != cachedVersion
				|| Math.abs(px - cachedPx) + Math.abs(py - cachedPy) + Math.abs(pz - cachedPz) >= 2.0) {
			cachedVersion = sn.version();
			cachedPx = px;
			cachedPy = py;
			cachedPz = pz;
			Raw[] arr = list.toArray(new Raw[0]);
			double fx = px, fy = py, fz = pz;
			Arrays.sort(arr, (a, b) -> Double.compare(distSq(a.pos(), fx, fy, fz), distSq(b.pos(), fx, fy, fz)));
			cachedSorted = arr;
			hitsRevision++;
		}
		Raw[] sorted = cachedSorted;
		int n = Math.min(limit, sorted.length);
		List<BlockScanner.Hit> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			long k = sorted[i].pos();
			out.add(new BlockScanner.Hit(new BlockPos(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k)), sorted[i].id()));
		}
		return out;
	}

	private static double distSq(long pos, double x, double y, double z) {
		double dx = BlockPos.getX(pos) + 0.5 - x;
		double dy = BlockPos.getY(pos) + 0.5 - y;
		double dz = BlockPos.getZ(pos) + 0.5 - z;
		return dx * dx + dy * dy + dz * dz;
	}

	public static synchronized void cancel() {
		Thread t = current;
		cancelled = true;
		current = null;
		jobKey = "";
		if (t != null) {
			t.interrupt();
		}
		regionsTotal = regionsDone = chunksRead = 0;
		done = false;
	}

	private static synchronized void start(ResourceKey<Level> dim, Path regionDir, List<SelectionSource.Box> boxes,
			List<Identifier> ids, int maxDist, int limit, String key, long regionCount) {
		cancel();
		jobKey = key;
		done = false;
		error = "";
		regionsTotal = regionCount;
		regionsDone = 0;
		chunksRead = 0;
		snap = new Snapshot(List.of(), snap.version() + 1);
		cancelled = false;
		List<String> idStrings = new ArrayList<>(ids.size());
		for (Identifier id : ids) {
			idStrings.add(id.toString());
		}
		Thread t = new Thread(() -> run(dim, regionDir, boxes, idStrings, maxDist, limit), "customblockhighlight-file-search");
		t.setDaemon(true);
		current = t;
		t.start();
	}

	private static void run(ResourceKey<Level> dim, Path regionDir, List<SelectionSource.Box> boxes,
			List<String> idStrings, int maxDist, int limit) {
		List<Raw> local = new ArrayList<>();
		try {
			HashMap<String, Identifier> wanted = new HashMap<>();
			for (String s : idStrings) {
				Identifier id = Identifier.tryParse(s);
				if (id != null) {
					wanted.put(s, id);
				}
			}
			if (wanted.isEmpty()) {
				done = true;
				return;
			}
			HashSet<Long> regionSet = new HashSet<>();
			for (SelectionSource.Box b : boxes) {
				for (int rx = b.min().getX() >> 9; rx <= b.max().getX() >> 9; rx++) {
					for (int rz = b.min().getZ() >> 9; rz <= b.max().getZ() >> 9; rz++) {
						regionSet.add(pack(rx, rz));
					}
				}
			}
			List<Long> regionList = new ArrayList<>(regionSet);
			double sx = px, sz = pz;
			regionList.sort((a, b) -> Double.compare(regionDistSq(a, sx, sz), regionDistSq(b, sx, sz)));
			regionsTotal = regionList.size();
			RegionStorageInfo info = new RegionStorageInfo("customblockhighlight", dim, "region");

			for (long rk : regionList) {
				if (cancelled || Thread.currentThread() != current) {
					return;
				}
				int rx = (int) (rk >> 32);
				int rz = (int) rk;
				Path file = regionDir.resolve("r." + rx + "." + rz + ".mca");
				if (Files.isRegularFile(file)) {
					try (RegionFile rf = new RegionFile(info, file, regionDir, false)) {
						for (int i = 0; i < 1024; i++) {
							if (cancelled || Thread.currentThread() != current) {
								return;
							}
							int cx = (rx << 5) + (i & 31);
							int cz = (rz << 5) + (i >> 5);
							if (!chunkInBoxes(cx, cz, boxes)) {
								continue;
							}
							chunksRead++;
							try (DataInputStream in = rf.getChunkDataInputStream(new ChunkPos(cx, cz))) {
								if (in == null) {
									continue;
								}
								CompoundTag tag = NbtIo.read(in, NbtAccounter.create(64L * 1024 * 1024));
								scanChunk(tag, cx, cz, boxes, wanted, maxDist, limit, local);
							} catch (Exception ignored) {
								// 区块损坏/格式不认识：跳过这个区块
							}
						}
					} catch (Exception e) {
						if (error.isEmpty()) {
							error = Lang.t("customblockhighlight.rfs.unreadable", file.getFileName());
						}
					}
				}
				regionsDone++;
				snap = new Snapshot(new ArrayList<>(local), snap.version() + 1);
			}
			done = true;
		} catch (Throwable t) {
			error = t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
		} finally {
			snap = new Snapshot(new ArrayList<>(local), snap.version() + 1);
		}
	}

	private static void scanChunk(CompoundTag tag, int cx, int cz, List<SelectionSource.Box> boxes,
			Map<String, Identifier> wanted, int maxDist, int limit, List<Raw> out) {
		ListTag sections = tag.getListOrEmpty("sections");
		int baseX = cx << 4;
		int baseZ = cz << 4;
		double maxDistSq = maxDist > 0 ? (double) maxDist * maxDist : 0.0;
		for (int i = 0; i < sections.size(); i++) {
			CompoundTag sec = sections.getCompoundOrEmpty(i);
			int baseY = sec.getByteOr("Y", (byte) 0) << 4;
			boolean yOverlap = false;
			for (SelectionSource.Box b : boxes) {
				if (b.min().getY() <= baseY + 15 && b.max().getY() >= baseY) {
					yOverlap = true;
					break;
				}
			}
			if (!yOverlap) {
				continue;
			}
			CompoundTag states = sec.getCompoundOrEmpty("block_states");
			ListTag palette = states.getListOrEmpty("palette");
			int ps = palette.size();
			if (ps == 0) {
				continue;
			}
			Identifier[] match = new Identifier[ps];
			boolean any = false;
			for (int j = 0; j < ps; j++) {
				String name = palette.getCompoundOrEmpty(j).getStringOr("Name", "");
				Identifier id = wanted.get(name);
				if (id != null) {
					match[j] = id;
					any = true;
				}
			}
			if (!any) {
				continue;
			}
			long[] data = states.getLongArray("data").orElse(null);
			int bits = Math.max(4, 32 - Integer.numberOfLeadingZeros(ps - 1));
			int perLong = 64 / bits;
			long mask = (1L << bits) - 1L;
			for (int idx = 0; idx < 4096; idx++) {
				int p;
				if (data == null || data.length == 0) {
					p = 0;
				} else {
					p = (int) ((data[idx / perLong] >>> ((idx % perLong) * bits)) & mask);
				}
				if (p < 0 || p >= ps || match[p] == null) {
					continue;
				}
				int x = baseX + (idx & 15);
				int z = baseZ + ((idx >> 4) & 15);
				int y = baseY + (idx >> 8);
				if (!inBoxes(boxes, x, y, z)) {
					continue;
				}
				if (maxDist > 0) {
					double dx = x + 0.5 - px;
					double dy = y + 0.5 - py;
					double dz = z + 0.5 - pz;
					if (dx * dx + dy * dy + dz * dz > maxDistSq) {
						continue;
					}
				}
				out.add(new Raw(BlockPos.asLong(x, y, z), match[p]));
				if (out.size() >= MAX_STORED) {
					compact(out, limit);
				}
			}
		}
	}

	/** 命中太多时只保留离玩家最近的若干个，防止内存无限增长。 */
	private static void compact(List<Raw> out, int limit) {
		double fx = px, fy = py, fz = pz;
		List<Raw> copy = new ArrayList<>(out);
		copy.sort((a, b) -> Double.compare(distSq(a.pos(), fx, fy, fz), distSq(b.pos(), fx, fy, fz)));
		int keep = Math.min(copy.size(), Math.max(limit * 4, 1024));
		out.clear();
		out.addAll(copy.subList(0, keep));
	}

	private static boolean chunkInBoxes(int cx, int cz, List<SelectionSource.Box> boxes) {
		int x0 = cx << 4;
		int z0 = cz << 4;
		for (SelectionSource.Box b : boxes) {
			if (b.max().getX() >= x0 && b.min().getX() <= x0 + 15 && b.max().getZ() >= z0 && b.min().getZ() <= z0 + 15) {
				return true;
			}
		}
		return false;
	}

	private static boolean inBoxes(List<SelectionSource.Box> boxes, int x, int y, int z) {
		for (SelectionSource.Box b : boxes) {
			if (x >= b.min().getX() && x <= b.max().getX() && y >= b.min().getY() && y <= b.max().getY()
					&& z >= b.min().getZ() && z <= b.max().getZ()) {
				return true;
			}
		}
		return false;
	}

	/** 每 tick 调用，必须 O(选区数量)：只按区域范围乘出来（重叠子区域会多算一点，仅用于上限判断）。 */
	private static long countRegions(List<SelectionSource.Box> boxes) {
		long n = 0;
		for (SelectionSource.Box b : boxes) {
			long cx = ((long) (b.max().getX() >> 9) - (b.min().getX() >> 9) + 1);
			long cz = ((long) (b.max().getZ() >> 9) - (b.min().getZ() >> 9) + 1);
			n += Math.max(0L, cx) * Math.max(0L, cz);
			if (n > MAX_REGIONS) {
				return n;
			}
		}
		return n;
	}

	private static long pack(int rx, int rz) {
		return ((long) rx << 32) | (rz & 0xFFFFFFFFL);
	}

	private static double regionDistSq(long rk, double x, double z) {
		int rx = (int) (rk >> 32);
		int rz = (int) rk;
		double dx = ((rx << 9) + 256.0) - x;
		double dz = ((rz << 9) + 256.0) - z;
		return dx * dx + dz * dz;
	}

	private static Path regionDir(Path worldDir, Level level) {
		if (worldDir == null || level == null) {
			return null;
		}
		Identifier id = level.dimension().identifier();
		String ns = id.getNamespace();
		String path = id.getPath();
		if ("minecraft".equals(ns)) {
			if ("overworld".equals(path)) {
				return worldDir.resolve("region");
			}
			if ("the_nether".equals(path)) {
				return worldDir.resolve("DIM-1").resolve("region");
			}
			if ("the_end".equals(path)) {
				return worldDir.resolve("DIM-2").resolve("region");
			}
		}
		return worldDir.resolve("dimensions").resolve(ns).resolve(path).resolve("region");
	}

	private static String boxesKey(List<SelectionSource.Box> boxes) {
		StringBuilder sb = new StringBuilder();
		for (SelectionSource.Box b : boxes) {
			sb.append(b.min().asLong()).append('-').append(b.max().asLong()).append(',');
		}
		return sb.toString();
	}
}
