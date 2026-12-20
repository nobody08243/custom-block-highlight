# Custom Block Highlight（自定义方块高亮）

Minecraft **1.21.11** 的 Fabric 客户端模组：在投影（Litematica）选区或玩家周围穿墙高亮你指定的方块，右下角 HUD 实时显示方块名称和坐标。基于 MaLiLib 配置界面。

![cover](docs/cover.png)

作者：**nobody08243 & AI** · 许可：MIT · 仅客户端（client-only）

---

## 功能特性

### 1. 三种扫描范围
| 模式 | 说明 |
|---|---|
| **投影选区（优先）** | 装了 [Litematica](https://modrinth.com/mod/litematica) 且当前有选区时，只扫描选区内部；选区角点没设全时不会乱扫到选区外（HUD 提示“投影选区无效”）。 |
| **玩家周围** | 没有投影选区时，自动扫描以玩家为中心、半径可调（8~384 格）的立方体范围。 |
| **与投影「分析选区」联动** | 在 Litematica 的材料列表界面左键点击方块条目（可多选），本模组直接读取存档 region 文件解码坐标，在右下角列出坐标并穿墙高亮；提示显示在投影界面最上层。 |

### 2. 穿墙高亮绘制
- 每个目标方块可单独配色（默认青色半透明，10 种预设颜色循环切换）；贴脸时框会略微外扩，避免被近裁剪面切掉。
- **超大选区**：超过 262144 个区块列时自动切换为不建大数组的流式逐区块扫描（从离玩家最近的角开始，可断点续扫），HUD 状态显示 `扫N% · 未扫区块N · 命中N`。
- **光影兼容（Iris / Oculus）**：检测到 shaderpack 启用时，自动改为在 HUD 层用 2D 投影绘制（不碰光影管线、不被后处理覆盖、无冲突）；未开光影时使用 3D 逐面渲染（原版 / Sodium 均正常）。
- 区块节级剔除 + 增量扫描缓存 + 每 tick 方块数/时间双预算，扫描大范围不卡顿。

### 3. 右下角 HUD
- 第一行：`透视 数量 | 状态/进度`；下面最多 8 行 `方块名  x,y,z`。
- 方块名称可切换显示 **ID**（`minecraft:diamond_ore`）或 **中文/当前语言名**（`钻石矿石`）。

### 4. 扫描规则
- **目标方块列表**：选方块界面（搜索、网格点选、手打 ID、添加防爆、清空目标、删除/改色）。
- **已含水检测**（选方块界面开关）：额外高亮被水填充（waterlogged）的方块。
- **水检测 / 岩浆检测**（配置界面）：`关闭` / `只扫水源(岩浆源)`（仅 fluid level=0）/ `水源+水流（岩浆源+流动岩浆）`。
- 最大显示数量（1~800）、最大显示距离（0~2048，0=不限）。

---

## 安装

1. 安装 Fabric Loader（≥ 0.18.0）与 **Fabric API**、**MaLiLib**（0.27.20 验证）。
2. 可选安装 **Litematica**（0.26.16 验证）用于读取投影选区和「分析选区」联动。
3. 从 [Releases](https://github.com/nobody08243/custom-block-highlight/releases) 下载 `custom-block-highlight-<版本>.jar` 放入 `mods/`。

> 需要 Java 21+，客户端模组，服务端无需安装。

## 热键（默认全部为空，需要自己绑定）

在 MaLiLib 配置界面（游戏内菜单/模组设置里打开，或给 `openGui` 绑定一个按键）中：

| 配置项 | 作用 |
|---|---|
| `enabled` 启用透视 | 总开关（支持热键切换） |
| `openGui` 打开配置界面 | 打开本模组配置界面 |
| `addLookingBlock` 添加准星方块 | 把准星指向的方块加入目标列表 |
| `resetScan` 重置扫描进度 | 清空扫描缓存强制重扫 |

## 配置项一览

| 配置项 | 默认 | 说明 |
|---|---|---|
| `preferLitematica` 优先使用投影选区 | 开 | 有 Litematica 选区时只扫选区 |
| `enablePlayerScan` 无选区时扫描玩家周围 | 开 | |
| `playerScanRadius` 玩家扫描半径 | 32 | 8~384 |
| `maxHits` 最大显示数量 | 48 | 1~800 |
| `maxDistance` 最大显示距离 | 64 | 0~2048，0=不限 |
| `incrementalScan` 仅扫描未检测区域 | 开 | 增量缓存 |
| `showHud` 显示右下角 HUD | 开 | |
| `hudNameMode` HUD 方块名称显示 | ID | ID / 中文名称 |
| `waterScan` 水检测 | 关闭 | 关闭 / 只扫水源 / 水源+水流 |
| `lavaScan` 岩浆检测 | 关闭 | 关闭 / 只扫岩浆源 / 岩浆源+流动岩浆 |
| `scanSpeed` 扫描速度 | 8 | 1~10 |
| `highlightColor` 高亮颜色 | #59F2FF59 | 默认颜色（每方块可在选方块界面单独改） |

扫描内部参数（体积/预算等）集中在 `ConfigDefaults.java`。

## 与其它模组的兼容性

- **不修改游戏内容**：纯客户端只读，不注册方块/物品/网络包，无 Mixin，不写存档（只读取 region 文件），只写自己的配置文件。
- **Sodium / Sodium Extra**：使用独立的小型 RenderPass，不经手区块渲染管线，正常共存。
- **Iris / Oculus 光影**：开启 shaderpack 时自动切换到 HUD 2D 投影绘制，不会与光影帧缓冲冲突，也不会被后处理覆盖。
- **Litematica**：通过官方 API 反射读取选区；分析选区联动使用 `GuiMaterialList`/`MaterialListEntry` 公开类，未安装 Litematica 时相关功能自动跳过。
- **MaLiLib**：配置界面由 MaLiLib 提供，退出游戏自动保存。

## 从源码构建

```bash
./gradlew build
# 产物：build/libs/custom-block-highlight-<version>.jar
```

需要 JDK 21+（Loom 1.19 的 Gradle 守护进程需要 JDK 25+）。移植到其它 MC 版本见 `PORTING.md`。

## English

**Custom Block Highlight** is a client-side Fabric mod for Minecraft 1.21.11 that draws see-through colored boxes around chosen blocks inside a Litematica selection (or around the player when there is no selection), with a bottom-right HUD showing block names/IDs and coordinates.

- **Selection sources**: Litematica area selection (priority), player-range scan, and Litematica *Area Analysis* (material list) linkage — click block entries (multi-select) to read coordinates directly from world region files and highlight them, with prompts rendered on top of Litematica's GUI.
- **Rendering**: 3D boxes (vanilla / Sodium) or automatic 2D HUD projection when an Iris/Oculus shaderpack is active, so it stays compatible with mainstream shaders.
- **Scanning**: chunk-section culling, incremental cache, per-tick budget, streaming chunk scan for huge selections, HUD progress with unscanned-chunk count.
- **Extras**: per-block colors, waterlogged detection, water/lava source-only vs. source+flowing modes, HUD ID/localized-name toggle.
- **Client-only, read-only**: no Mixins, no world writes, no gameplay changes.

Requires Fabric API and MaLiLib; Litematica is optional. All keybinds are unbound by default. Configuration defaults live in `ConfigDefaults.java`.

## License

MIT
