package com.customblockhighlight;

import java.io.File;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fi.dy.masa.malilib.config.ConfigUtils;
import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.IConfigHandler;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigBooleanHotkeyed;
import fi.dy.masa.malilib.config.options.ConfigColor;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import fi.dy.masa.malilib.config.options.ConfigOptionList;
import fi.dy.masa.malilib.config.options.ConfigString;
import fi.dy.masa.malilib.util.FileUtils;
import fi.dy.masa.malilib.util.JsonUtils;

/**
 * MaLiLib 配置。默认值全部来自 {@link ConfigDefaults}。
 */
public class Configs implements IConfigHandler {
	private static final String CONFIG_FILE_NAME = Reference.MOD_ID + ".json";
	private static final String GENERIC_KEY = Reference.MOD_ID + ".config.generic";

	public static class Generic {
		public static final ConfigBooleanHotkeyed ENABLED = new ConfigBooleanHotkeyed("enabled", ConfigDefaults.ENABLED, "customblockhighlight.config.generic.comment.enabled", ConfigDefaults.KEY_ENABLED, "customblockhighlight.config.generic.prettyName.enabled");
		/** 扫描范围来源：自动(选区优先) / 仅投影选区 / 仅玩家周围。 */
		public static final ConfigOptionList SCAN_MODE = new ConfigOptionList("scanMode", ConfigDefaults.SCAN_MODE, "customblockhighlight.config.generic.comment.scanMode", "customblockhighlight.config.generic.prettyName.scanMode");
		public static final ConfigInteger PLAYER_SCAN_RADIUS = new ConfigInteger("playerScanRadius", ConfigDefaults.PLAYER_SCAN_RADIUS, ConfigDefaults.PLAYER_SCAN_RADIUS_MIN, ConfigDefaults.PLAYER_SCAN_RADIUS_MAX, "customblockhighlight.config.generic.comment.playerScanRadius");
		public static final ConfigString BLOCK_IDS = new ConfigString("blockIds", ConfigDefaults.BLOCK_IDS, "customblockhighlight.config.generic.comment.blockIds");
		public static final ConfigInteger MAX_HITS = new ConfigInteger("maxHits", ConfigDefaults.MAX_HITS, ConfigDefaults.MAX_HITS_MIN, ConfigDefaults.MAX_HITS_MAX, "customblockhighlight.config.generic.comment.maxHits");
		/** 0 = unlimited. Only blocks within this distance of the player are highlighted. */
		public static final ConfigInteger MAX_DISTANCE = new ConfigInteger("maxDistance", ConfigDefaults.MAX_DISTANCE, ConfigDefaults.MAX_DISTANCE_MIN, ConfigDefaults.MAX_DISTANCE_MAX, "customblockhighlight.config.generic.comment.maxDistance");
		public static final ConfigBoolean INCREMENTAL_SCAN = new ConfigBoolean("incrementalScan", ConfigDefaults.INCREMENTAL_SCAN, "customblockhighlight.config.generic.comment.incrementalScan", "customblockhighlight.config.generic.prettyName.incrementalScan");
		/** Highlight blocks that are currently waterlogged (state true), not merely waterloggable types. */
		public static final ConfigBoolean SCAN_WATERLOGGED = new ConfigBoolean("scanWaterlogged", ConfigDefaults.SCAN_WATERLOGGED, "customblockhighlight.config.generic.comment.scanWaterlogged", "customblockhighlight.config.generic.prettyName.scanWaterlogged");
		/** Show the bottom-right coordinate / status HUD. */
		public static final ConfigBoolean SHOW_HUD = new ConfigBoolean("showHud", ConfigDefaults.SHOW_HUD, "customblockhighlight.config.generic.comment.showHud", "customblockhighlight.config.generic.prettyName.showHud");
		/** HUD 中显示方块 ID 还是本地化名称。 */
		public static final ConfigOptionList HUD_NAME_MODE = new ConfigOptionList("hudNameMode", ConfigDefaults.HUD_NAME_MODE, "customblockhighlight.config.generic.comment.hudNameMode", "customblockhighlight.config.generic.prettyName.hudNameMode");
		/** 水方块扫描方式：关闭 / 只扫水源 / 水源+水流。 */
		public static final ConfigOptionList WATER_SCAN = new ConfigOptionList("waterScan", ConfigDefaults.LIQUID_SCAN_MODE, "customblockhighlight.config.generic.comment.waterScan", "customblockhighlight.config.generic.prettyName.waterScan");
		/** 岩浆方块扫描方式：关闭 / 只扫岩浆源 / 岩浆源+流动岩浆。 */
		public static final ConfigOptionList LAVA_SCAN = new ConfigOptionList("lavaScan", ConfigDefaults.LIQUID_SCAN_MODE, "customblockhighlight.config.generic.comment.lavaScan", "customblockhighlight.config.generic.prettyName.lavaScan");
		/** Scan speed 1–10. Higher = faster completion, more likely to hitch. */
		public static final ConfigInteger SCAN_SPEED = new ConfigInteger("scanSpeed", ConfigDefaults.SCAN_SPEED, ConfigDefaults.SCAN_SPEED_MIN, ConfigDefaults.SCAN_SPEED_MAX, "customblockhighlight.config.generic.comment.scanSpeed");
		public static final ConfigColor HIGHLIGHT_COLOR = new ConfigColor("highlightColor", ConfigDefaults.HIGHLIGHT_COLOR, "customblockhighlight.config.generic.comment.highlightColor");
		public static final ConfigHotkey RESET_SCAN = new ConfigHotkey("resetScan", ConfigDefaults.KEY_RESET_SCAN, "customblockhighlight.config.generic.comment.resetScan", "customblockhighlight.config.generic.prettyName.resetScan");
		public static final ConfigHotkey OPEN_GUI = new ConfigHotkey("openGui", ConfigDefaults.KEY_OPEN_GUI, "customblockhighlight.config.generic.comment.openGui", "customblockhighlight.config.generic.prettyName.openGui");
		public static final ConfigHotkey ADD_LOOKING_BLOCK = new ConfigHotkey("addLookingBlock", ConfigDefaults.KEY_ADD_LOOKING_BLOCK, "customblockhighlight.config.generic.comment.addLookingBlock", "customblockhighlight.config.generic.prettyName.addLookingBlock");

		/** 仅持久化、不在配置界面显示的项（已含水检测只在选方块界面里有开关；blockIds 仅用于旧配置迁移）。 */
		private static final ImmutableList<IConfigBase> HIDDEN = ImmutableList.of(SCAN_WATERLOGGED, BLOCK_IDS);

		public static final ImmutableList<IConfigBase> OPTIONS = ImmutableList.of(
				ENABLED,
				SCAN_MODE,
				PLAYER_SCAN_RADIUS,
				// BLOCK_IDS moved to BlockPickerScreen (manual ID input)
				MAX_HITS,
				MAX_DISTANCE,
				INCREMENTAL_SCAN,
				SHOW_HUD,
				HUD_NAME_MODE,
				WATER_SCAN,
				LAVA_SCAN,
				SCAN_SPEED,
				HIGHLIGHT_COLOR,
				RESET_SCAN,
				OPEN_GUI,
				ADD_LOOKING_BLOCK
		);
	}

	public static void loadFromFile() {
		File dir = FileUtils.getConfigDirectory();
		if (dir == null) {
			return;
		}
		File file = new File(dir, CONFIG_FILE_NAME);
		if (!file.isFile()) {
			saveToFile();
			return;
		}
		JsonElement element = JsonUtils.parseJsonFile(file);
		if (element != null && element.isJsonObject()) {
			JsonObject root = element.getAsJsonObject();
			ConfigUtils.readConfigBase(root, "Generic", Generic.OPTIONS);
			ConfigUtils.readConfigBase(root, "Generic", Generic.HIDDEN);
			if (root.has("Targets")) {
				Targets.fromJson(root.get("Targets"));
			} else {
				// migrate from legacy blockIds string
				Targets.replaceFromIdString(Generic.BLOCK_IDS.getStringValue());
			}
		}
	}

	public static void saveToFile() {
		File dir = FileUtils.getConfigDirectory();
		if (dir == null) {
			return;
		}
		dir.mkdirs();
		JsonObject root = new JsonObject();
		ConfigUtils.writeConfigBase(root, "Generic", Generic.OPTIONS);
		ConfigUtils.writeConfigBase(root, "Generic", Generic.HIDDEN);
		root.add("Targets", Targets.toJson());
		JsonUtils.writeJsonToFile(root, new File(dir, CONFIG_FILE_NAME));
	}

	@Override
	public void load() {
		loadFromFile();
	}

	@Override
	public void save() {
		saveToFile();
	}
}
