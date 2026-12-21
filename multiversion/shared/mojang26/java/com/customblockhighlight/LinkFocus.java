package com.customblockhighlight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import com.customblockhighlight.compat.BlockCompat;

/**
 * 与 Litematica「分析选区」界面联动的焦点方块集合（可多选）。
 * 选中的方块会同时加入目标方块列表（目标方块界面可见、可删除、可改色）；
 * 重新选区（投影选区变化）时，联动添加的方块会自动移除。
 */
public final class LinkFocus {
	private static final LinkedHashSet<Block> SET = new LinkedHashSet<>();
	/** 这些方块是联动时自动加进目标列表的（用户本来就有的话不算），移除联动时一起删掉。 */
	private static final HashSet<Identifier> ADDED_TO_TARGETS = new HashSet<>();
	private static List<Block> blockList = List.of();
	private static List<Identifier> idList = List.of();
	private static String label = "";
	private static String key = "";
	private static String boundSelectionKey = "";
	private static int version;

	private LinkFocus() {
	}

	public static synchronized boolean toggle(Block b) {
		if (b == null) {
			return false;
		}
		Identifier id = BlockCompat.keyOf(b);
		boolean on;
		if (SET.remove(b)) {
			on = false;
			if (ADDED_TO_TARGETS.remove(id)) {
				Targets.remove(id);
				Configs.saveToFile();
			}
		} else {
			if (!Targets.contains(id)) {
				Targets.add(id);
				ADDED_TO_TARGETS.add(id);
				Configs.saveToFile();
			}
			SET.add(b);
			on = true;
		}
		rebuild();
		version++;
		RegionFileSearch.cancel();
		BlockScanner.resetProgress();
		return on;
	}

	public static synchronized void clear() {
		if (SET.isEmpty() && ADDED_TO_TARGETS.isEmpty()) {
			return;
		}
		removeAddedFromTargets();
		SET.clear();
		rebuild();
		version++;
		RegionFileSearch.cancel();
		BlockScanner.resetProgress();
	}

	private static void removeAddedFromTargets() {
		if (!ADDED_TO_TARGETS.isEmpty()) {
			for (Identifier id : ADDED_TO_TARGETS) {
				Targets.remove(id);
			}
			ADDED_TO_TARGETS.clear();
			Configs.saveToFile();
		}
	}

	/** 目标方块界面里删掉了某个方块：联动里也同步移除。返回是否有变化。 */
	public static synchronized boolean syncWithTargets() {
		boolean changed = false;
		for (Block b : new ArrayList<>(SET)) {
			Identifier id = BlockCompat.keyOf(b);
			if (!Targets.contains(id)) {
				SET.remove(b);
				ADDED_TO_TARGETS.remove(id);
				changed = true;
			}
		}
		if (changed) {
			rebuild();
			version++;
			RegionFileSearch.cancel();
			BlockScanner.resetProgress();
		}
		return changed;
	}

	/**
	 * 绑定当前投影选区。选区发生变化（重新选区）时，自动移除所有联动添加的方块。
	 * 返回 true 表示发生了自动清理。
	 */
	public static synchronized boolean bindSelection(String selKey) {
		String k = selKey == null ? "" : selKey;
		if (boundSelectionKey.isEmpty()) {
			boundSelectionKey = k;
			return false;
		}
		if (boundSelectionKey.equals(k)) {
			return false;
		}
		boundSelectionKey = k;
		if (SET.isEmpty() && ADDED_TO_TARGETS.isEmpty()) {
			return false;
		}
		removeAddedFromTargets();
		SET.clear();
		rebuild();
		version++;
		RegionFileSearch.cancel();
		BlockScanner.resetProgress();
		return true;
	}

	private static void rebuild() {
		List<Block> blocks = new ArrayList<>(SET);
		List<Identifier> ids = new ArrayList<>(blocks.size());
		StringBuilder sb = new StringBuilder();
		StringBuilder kb = new StringBuilder();
		for (Block b : blocks) {
			Identifier id = BlockCompat.keyOf(b);
			ids.add(id);
			String name = BlockCompat.displayName(b);
			sb.append(sb.length() == 0 ? "" : ", ").append(name.isEmpty() ? id.toString() : name);
			kb.append(kb.length() == 0 ? "" : ",").append(id);
		}
		blockList = Collections.unmodifiableList(blocks);
		idList = Collections.unmodifiableList(ids);
		label = sb.length() > 40 ? sb.substring(0, 39) + "…" : sb.toString();
		key = kb.toString();
	}

	public static synchronized boolean active() {
		return !SET.isEmpty();
	}

	public static synchronized int size() {
		return SET.size();
	}

	/** 不可变快照。 */
	public static synchronized List<Block> blocks() {
		return blockList;
	}

	/** 不可变快照。 */
	public static synchronized List<Identifier> ids() {
		return idList;
	}

	public static synchronized String label() {
		return label;
	}

	public static synchronized String key() {
		return key;
	}

	public static synchronized int version() {
		return version;
	}
}
