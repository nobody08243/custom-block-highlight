package com.customblockhighlight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import com.customblockhighlight.compat.BlockCompat;

/**
 * 与 Litematica「分析选区」界面联动的焦点方块集合（可多选）：
 * 在材料列表里点中的方块都会加入/移出这个集合，集合内的所有方块都会被扫描
 * （读存档 region 文件）并在右下角显示坐标 + 穿墙高亮。再点同一个方块取消它。
 */
public final class LinkFocus {
	private static final LinkedHashSet<Block> SET = new LinkedHashSet<>();
	private static List<Block> blockList = List.of();
	private static List<Identifier> idList = List.of();
	private static String label = "";
	private static String key = "";
	private static int version;

	private LinkFocus() {
	}

	public static synchronized boolean toggle(Block b) {
		if (b == null) {
			return false;
		}
		boolean on;
		if (SET.remove(b)) {
			on = false;
		} else {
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
		if (SET.isEmpty()) {
			return;
		}
		SET.clear();
		rebuild();
		version++;
		RegionFileSearch.cancel();
		BlockScanner.resetProgress();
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
