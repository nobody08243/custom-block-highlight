package com.customblockhighlight;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.Identifier;

/** Target blocks with per-id colors. LinkedHashMap keeps insert order; snapshot is cached for render/HUD. */
public final class Targets {
	public static final int DEFAULT_COLOR = 0x59F2FF59;
	/** 20 个预设颜色，添加方块和选方块界面循环点击都用这一套；超过 20 种后从第 1 个继续循环。 */
	public static final int[] PRESETS = {
			0x59F2FF59, 0x80FF5050, 0x8050FF50, 0x805050FF,
			0x80FFFF50, 0x80FF50FF, 0x8050FFFF, 0x80FFFFFF,
			0x80FFA500, 0x80AA00FF, 0x80FF7A7A, 0x807AFF7A,
			0x807A7AFF, 0x80FFD27A, 0x80FF7AD4, 0x807AD4FF,
			0x80D47AFF, 0x80C0FF7A, 0x80FFC07A, 0x807AFFD4
	};

	public record Entry(Identifier id, int argb) {
	}

	private static final LinkedHashMap<Identifier, Integer> MAP = new LinkedHashMap<>();
	private static Map<Identifier, Integer> snapshot = Map.of();
	private static int version;
	private static int colorVersion;

	private Targets() {
	}

	private static void bump() {
		version++;
		colorVersion++;
		snapshot = Map.copyOf(MAP);
		Configs.Generic.BLOCK_IDS.setValueFromString(joinIds());
	}

	/** 每次目标列表变化（增/删/清空/迁移/加载）都会递增，扫描器用它判断是否需要重扫。 */
	public static synchronized int version() {
		return version;
	}

	/** 只改颜色/列表内容（需要重扫）时递增；仅改颜色时 version 也变但重点供渲染端判断配色变化。 */
	public static synchronized int colorVersion() {
		return colorVersion;
	}

	public static synchronized List<Entry> all() {
		List<Entry> list = new ArrayList<>(MAP.size());
		for (Map.Entry<Identifier, Integer> e : MAP.entrySet()) {
			list.add(new Entry(e.getKey(), e.getValue()));
		}
		return list;
	}

	/** 不可变快照，可直接缓存，不要修改。 */
	public static synchronized Map<Identifier, Integer> colorMap() {
		return snapshot;
	}

	public static synchronized boolean contains(Identifier id) {
		return MAP.containsKey(id);
	}

	public static synchronized void add(Identifier id) {
		if (id == null || MAP.containsKey(id)) {
			return;
		}
		MAP.put(id, defaultColorForNew());
		bump();
	}

	/** 新添加方块的默认颜色：与列表里上一个方块的颜色不同，20 个预设色循环。 */
	private static int defaultColorForNew() {
		if (MAP.isEmpty()) {
			return PRESETS[0];
		}
		int last = DEFAULT_COLOR;
		for (int c : MAP.values()) {
			last = c;
		}
		int start = MAP.size() % PRESETS.length;
		for (int i = 0; i < PRESETS.length; i++) {
			int c = PRESETS[(start + i) % PRESETS.length];
			if (c != last) {
				return c;
			}
		}
		return PRESETS[0];
	}

	/** 循环到下一个预设颜色（选方块界面点击色块时用），20 色循环。 */
	public static int nextPreset(int current) {
		for (int i = 0; i < PRESETS.length; i++) {
			if (PRESETS[i] == current) {
				return PRESETS[(i + 1) % PRESETS.length];
			}
		}
		return PRESETS[0];
	}

	public static synchronized void remove(Identifier id) {
		if (MAP.remove(id) != null) {
			bump();
		}
	}

	public static synchronized void setColor(Identifier id, int argb) {
		if (MAP.containsKey(id)) {
			MAP.put(id, argb);
			colorVersion++;
			snapshot = Map.copyOf(MAP);
		}
	}

	public static synchronized void clear() {
		if (!MAP.isEmpty()) {
			MAP.clear();
			bump();
		}
	}

	public static synchronized void toggle(Identifier id) {
		if (MAP.containsKey(id)) {
			MAP.remove(id);
		} else if (id != null) {
			MAP.put(id, defaultColorForNew());
		} else {
			return;
		}
		bump();
	}

	public static synchronized void replaceFromIdString(String raw) {
		Map<Identifier, Integer> old = new LinkedHashMap<>(MAP);
		MAP.clear();
		if (raw != null && !raw.isBlank()) {
			for (String part : raw.split("[,;\\s]+")) {
				String token = part.trim();
				if (token.isEmpty()) {
					continue;
				}
				if (!token.contains(":")) {
					token = "minecraft:" + token;
				}
				Identifier id = Identifier.tryParse(token);
				if (id != null && !MAP.containsKey(id)) {
					MAP.put(id, old.getOrDefault(id, defaultColorForNew()));
				}
			}
		}
		bump();
	}

	private static String joinIds() {
		if (MAP.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (Identifier id : MAP.keySet()) {
			if (sb.length() > 0) {
				sb.append(',');
			}
			sb.append(id);
		}
		return sb.toString();
	}

	public static synchronized JsonArray toJson() {
		JsonArray arr = new JsonArray();
		for (Map.Entry<Identifier, Integer> e : MAP.entrySet()) {
			JsonObject o = new JsonObject();
			o.addProperty("id", e.getKey().toString());
			o.addProperty("color", String.format("%08X", e.getValue()));
			arr.add(o);
		}
		return arr;
	}

	public static synchronized void fromJson(JsonElement element) {
		MAP.clear();
		if (element != null && element.isJsonArray()) {
			for (JsonElement el : element.getAsJsonArray()) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject o = el.getAsJsonObject();
				if (!o.has("id")) {
					continue;
				}
				Identifier id = Identifier.tryParse(o.get("id").getAsString());
				if (id == null || MAP.containsKey(id)) {
					continue;
				}
				int color = defaultColorForNew();
				if (o.has("color")) {
					try {
						String c = o.get("color").getAsString().replace("#", "");
						color = (int) Long.parseLong(c, 16);
					} catch (Exception ignored) {
					}
				}
				MAP.put(id, color);
			}
		}
		bump();
	}
}
