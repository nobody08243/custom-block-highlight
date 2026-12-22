package com.customblockhighlight;

/**
 * 所有默认值集中在这一个文件里。
 * 想改默认开关、默认数值、默认颜色，或者以后想给某个热键恢复默认按键，只改这里。
 *
 * 注意：按需求，所有热键默认留空（未绑定）。
 */
public final class ConfigDefaults {
	private ConfigDefaults() {
	}

	// ------------------------------------------------------------------
	// 热键默认值 —— 全部留空（未绑定）
	// ------------------------------------------------------------------
	public static final String KEY_ENABLED = "F9";
	public static final String KEY_OPEN_GUI = "F10";
	public static final String KEY_ADD_LOOKING_BLOCK = "";
	public static final String KEY_RESET_SCAN = "";
	public static final String KEY_RANGE_MODE_NEXT = "";
	public static final String KEY_RANGE_LAYER_UP = "";
	public static final String KEY_RANGE_LAYER_DOWN = "";
	public static final String KEY_RANGE_SET_HERE = "";

	// ------------------------------------------------------------------
	// 布尔开关默认值
	// ------------------------------------------------------------------
	/** 第一次安装默认关闭；玩家手动开启后才开始扫描。 */
	public static final boolean ENABLED = false;
	public static final boolean INCREMENTAL_SCAN = true;
	/** 大选区优化（仅投影选区生效）：实验性低开销模式，关闭实时校验、改用持久区块队列。 */
	public static final boolean LARGE_SELECTION_MODE = false;
	public static final boolean SCAN_WATERLOGGED = false;
	public static final boolean SHOW_HUD = true;
	/** 世界里的方块高亮框开关：关掉只隐藏高亮，不清扫描进度。 */
	public static final boolean SHOW_HIGHLIGHT = true;
	public static final String KEY_TOGGLE_HIGHLIGHT = "";

	// ------------------------------------------------------------------
	// 数值默认值与范围
	// ------------------------------------------------------------------
	public static final int PLAYER_SCAN_RADIUS = 32;
	public static final int PLAYER_SCAN_RADIUS_MIN = 8;
	public static final int PLAYER_SCAN_RADIUS_MAX = 384;

	public static final int MAX_HITS = 48;
	public static final int MAX_HITS_MIN = 1;
	public static final int MAX_HITS_MAX = 800;

	public static final int MAX_DISTANCE = 64;
	public static final int MAX_DISTANCE_MIN = 0;
	public static final int MAX_DISTANCE_MAX = 2048;

	public static final int SCAN_SPEED = 8;
	public static final int SCAN_SPEED_MIN = 1;
	public static final int SCAN_SPEED_MAX = 20;

	/** 校验间隔（tick）：每隔多少 tick 校验一次已高亮方块是否还在。 */
	public static final int VALIDATE_INTERVAL_TICKS = 10;
	public static final int VALIDATE_INTERVAL_TICKS_MIN = 1;
	public static final int VALIDATE_INTERVAL_TICKS_MAX = 100;

	// 高亮样式（在“高亮设置”界面里调）
	public static final HighlightStyle HIGHLIGHT_STYLE = HighlightStyle.BOTH;
	public static final int HIGHLIGHT_FILL_OPACITY = 100;
	public static final int HIGHLIGHT_FILL_OPACITY_MIN = 0;
	public static final int HIGHLIGHT_FILL_OPACITY_MAX = 100;
	public static final int HIGHLIGHT_OUTLINE_WIDTH = 1;
	public static final int HIGHLIGHT_OUTLINE_WIDTH_MIN = 1;
	public static final int HIGHLIGHT_OUTLINE_WIDTH_MAX = 4;

	// 渲染范围过滤（在“渲染范围”界面里调；只影响显示，不影响扫描）
	public static final RangeMode RANGE_MODE = RangeMode.ALL;
	public static final RangeAxis RANGE_AXIS = RangeAxis.Y;
	public static final int RANGE_LAYER = 64;
	public static final int RANGE_MIN = -64;
	public static final int RANGE_MAX = 320;
	public static final int RANGE_COORD_MIN = -30_000_000;
	public static final int RANGE_COORD_MAX = 30_000_000;
	public static final boolean RANGE_FOLLOW_PLAYER = false;
	/** 范围模式下热键调整最高层（true）还是最低层（false）。 */
	public static final boolean RANGE_HOTKEY_HIGH = false;

	// ------------------------------------------------------------------
	// 字符串 / 颜色 / 枚举默认值
	// ------------------------------------------------------------------
	public static final String HIGHLIGHT_COLOR = "#59F2FF59";
	public static final String BLOCK_IDS =
			"minecraft:diamond_ore,minecraft:deepslate_diamond_ore,minecraft:ancient_debris";
	public static final HudNameMode HUD_NAME_MODE = HudNameMode.ID;
	public static final LiquidScanMode LIQUID_SCAN_MODE = LiquidScanMode.OFF;
	public static final ScanMode SCAN_MODE = ScanMode.PLAYER;

	// ------------------------------------------------------------------
	// 扫描器内部调参（不暴露在配置界面里）
	// ------------------------------------------------------------------
	/** 玩家周围扫描模式下，玩家移动超过这么多格就重新以玩家为中心重扫。 */
	public static final int SCAN_PLAYER_RECENTER = 12;
	/** 区块级距离剔除时给最大距离额外留的余量（区块对角线一半多一点）。 */
	public static final double SCAN_SECTION_RADIUS = 14.0;
	/** 每轮扫描基础时间预算（纳秒），再加上 (扫描速度-1) * 每级增量。 */
	public static final long SCAN_DEADLINE_NS_BASE = 3_000_000L;
	public static final long SCAN_DEADLINE_NS_PER_SPEED = 300_000L;
	/** 每轮扫描基础方块预算 + 每级扫描速度增量。 */
	public static final int SCAN_BASE_BUDGET = 64_000;
	public static final int SCAN_BUDGET_PER_SPEED = 60_000;
}
