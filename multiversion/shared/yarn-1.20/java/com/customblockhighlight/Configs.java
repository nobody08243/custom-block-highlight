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
		public static final ConfigBoolean LARGE_SELECTION_MODE = new ConfigBoolean("largeSelectionMode", ConfigDefaults.LARGE_SELECTION_MODE, "customblockhighlight.config.generic.comment.largeSelectionMode", "customblockhighlight.config.generic.prettyName.largeSelectionMode");
		public static final ConfigBooleanHotkeyed SHOW_HIGHLIGHT = new ConfigBooleanHotkeyed("showHighlight", ConfigDefaults.SHOW_HIGHLIGHT, "customblockhighlight.config.generic.comment.showHighlight", ConfigDefaults.KEY_TOGGLE_HIGHLIGHT, "customblockhighlight.config.generic.prettyName.showHighlight");
		public static final ConfigInteger VALIDATE_INTERVAL_TICKS = new ConfigInteger("validateIntervalTicks", ConfigDefaults.VALIDATE_INTERVAL_TICKS, ConfigDefaults.VALIDATE_INTERVAL_TICKS_MIN, ConfigDefaults.VALIDATE_INTERVAL_TICKS_MAX, "customblockhighlight.config.generic.comment.validateIntervalTicks");
		public static final ConfigOptionList HIGHLIGHT_STYLE = new ConfigOptionList("highlightStyle", ConfigDefaults.HIGHLIGHT_STYLE, "customblockhighlight.config.generic.comment.highlightStyle", "customblockhighlight.config.generic.prettyName.highlightStyle");
		public static final ConfigInteger HIGHLIGHT_FILL_OPACITY = new ConfigInteger("highlightFillOpacity", ConfigDefaults.HIGHLIGHT_FILL_OPACITY, ConfigDefaults.HIGHLIGHT_FILL_OPACITY_MIN, ConfigDefaults.HIGHLIGHT_FILL_OPACITY_MAX, "customblockhighlight.config.generic.comment.highlightFillOpacity");
		public static final ConfigInteger HIGHLIGHT_OUTLINE_WIDTH = new ConfigInteger("highlightOutlineWidth", ConfigDefaults.HIGHLIGHT_OUTLINE_WIDTH, ConfigDefaults.HIGHLIGHT_OUTLINE_WIDTH_MIN, ConfigDefaults.HIGHLIGHT_OUTLINE_WIDTH_MAX, "customblockhighlight.config.generic.comment.highlightOutlineWidth");
		public static final ConfigOptionList RANGE_MODE = new ConfigOptionList("rangeMode", ConfigDefaults.RANGE_MODE, "customblockhighlight.config.generic.comment.rangeMode", "customblockhighlight.config.generic.prettyName.rangeMode");
		public static final ConfigOptionList RANGE_AXIS = new ConfigOptionList("rangeAxis", ConfigDefaults.RANGE_AXIS, "customblockhighlight.config.generic.comment.rangeAxis", "customblockhighlight.config.generic.prettyName.rangeAxis");
		public static final ConfigInteger RANGE_LAYER = new ConfigInteger("rangeLayer", ConfigDefaults.RANGE_LAYER, ConfigDefaults.RANGE_COORD_MIN, ConfigDefaults.RANGE_COORD_MAX, "customblockhighlight.config.generic.comment.rangeLayer");
		public static final ConfigInteger RANGE_MIN = new ConfigInteger("rangeMin", ConfigDefaults.RANGE_MIN, ConfigDefaults.RANGE_COORD_MIN, ConfigDefaults.RANGE_COORD_MAX, "customblockhighlight.config.generic.comment.rangeMin");
		public static final ConfigInteger RANGE_MAX = new ConfigInteger("rangeMax", ConfigDefaults.RANGE_MAX, ConfigDefaults.RANGE_COORD_MIN, ConfigDefaults.RANGE_COORD_MAX, "customblockhighlight.config.generic.comment.rangeMax");
		public static final ConfigBoolean RANGE_FOLLOW_PLAYER = new ConfigBoolean("rangeFollowPlayer", ConfigDefaults.RANGE_FOLLOW_PLAYER, "customblockhighlight.config.generic.comment.rangeFollowPlayer", "customblockhighlight.config.generic.prettyName.rangeFollowPlayer");
		public static final ConfigBoolean RANGE_HOTKEY_HIGH = new ConfigBoolean("rangeHotkeyHigh", ConfigDefaults.RANGE_HOTKEY_HIGH, "customblockhighlight.config.generic.comment.rangeHotkeyHigh", "customblockhighlight.config.generic.prettyName.rangeHotkeyHigh");
		public static final ConfigHotkey RANGE_MODE_NEXT = new ConfigHotkey("rangeModeNext", ConfigDefaults.KEY_RANGE_MODE_NEXT, "customblockhighlight.config.generic.comment.rangeModeNext", "customblockhighlight.config.generic.prettyName.rangeModeNext");
		public static final ConfigHotkey RANGE_LAYER_UP = new ConfigHotkey("rangeLayerUp", ConfigDefaults.KEY_RANGE_LAYER_UP, "customblockhighlight.config.generic.comment.rangeLayerUp", "customblockhighlight.config.generic.prettyName.rangeLayerUp");
		public static final ConfigHotkey RANGE_LAYER_DOWN = new ConfigHotkey("rangeLayerDown", ConfigDefaults.KEY_RANGE_LAYER_DOWN, "customblockhighlight.config.generic.comment.rangeLayerDown", "customblockhighlight.config.generic.prettyName.rangeLayerDown");
		public static final ConfigHotkey RANGE_SET_HERE = new ConfigHotkey("rangeSetHere", ConfigDefaults.KEY_RANGE_SET_HERE, "customblockhighlight.config.generic.comment.rangeSetHere", "customblockhighlight.config.generic.prettyName.rangeSetHere");

		/** 仅持久化、不在配置界面显示的项（已含水检测只在选方块界面里有开关；blockIds 仅用于旧配置迁移）。 */
		private static final ImmutableList<IConfigBase> HIDDEN = ImmutableList.of(SCAN_WATERLOGGED, BLOCK_IDS);

		public static final ImmutableList<IConfigBase> OPTIONS = ImmutableList.of(
				ENABLED,
				SCAN_MODE,
				PLAYER_SCAN_RADIUS,
				MAX_HITS,
				MAX_DISTANCE,
				INCREMENTAL_SCAN,
				LARGE_SELECTION_MODE,
				SHOW_HUD,
				SHOW_HIGHLIGHT,
				HUD_NAME_MODE,
				WATER_SCAN,
				LAVA_SCAN,
				SCAN_SPEED,
				VALIDATE_INTERVAL_TICKS,
				HIGHLIGHT_COLOR,
				HIGHLIGHT_STYLE,
				HIGHLIGHT_FILL_OPACITY,
				HIGHLIGHT_OUTLINE_WIDTH,
				RANGE_MODE,
				RANGE_AXIS,
				RANGE_LAYER,
				RANGE_MIN,
				RANGE_MAX,
				RANGE_FOLLOW_PLAYER,
				RANGE_HOTKEY_HIGH,
				RANGE_MODE_NEXT,
				RANGE_LAYER_UP,
				RANGE_LAYER_DOWN,
				RANGE_SET_HERE,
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
