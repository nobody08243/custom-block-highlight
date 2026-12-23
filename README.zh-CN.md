# Custom Block Highlight（自定义方块高亮）

> 🌐 **Language / 语言：** [**English**](README.md) | **简体中文**
>
> GitHub 不会根据浏览器语言自动切换 README 内容（Markdown 不能运行脚本或跳转），请使用上面的语言入口。 / GitHub does not auto-switch README content based on the viewer's browser language, so please use the language links above.

Minecraft **1.20 – 26.4.1** 的 Fabric 客户端模组（15 个多版本构建）：在投影（Litematica）选区或玩家周围穿墙高亮你指定的方块，右下角 HUD 实时显示方块名称和坐标；配置界面基于 MaLiLib。

![cover](docs/cover.png)

作者：**nobody08243 & AI** · 许可：MIT · 仅客户端（client-only）

> ## ⚠️ 免责声明
> - 本模组**只是为了简化世吞（world eater）的运维**：在大范围世吞清理区域里找目标方块、核对数量、确认残留位置。它是客户端视觉辅助工具，不是自动挖矿/自动放置工具，也不是 PvP/作弊客户端。
> - 它**不会**自动挖掘、放置、移动方块或替你操作；只读取本地游戏/投影数据，并绘制高亮框和 HUD 文字。
> - 使用风险由你自行承担；请自行遵守所在服务器/社区规则。作者与 Mojang、Microsoft、Fabric、MaLiLib、Litematica、Mod Menu 均无关联。

> ## ⚠️ 测试说明与问题反馈
> - **目前只有 Minecraft 1.21.11 和 26.4.1 在实际游戏实例中真实测试过。** 其它构建（1.20.1、1.20.2、1.20.4、1.20.6、1.21、1.21.3、1.21.4、1.21.5、1.21.8、1.21.10、26.1.2、26.2、26.3）**仅验证编译通过**，仍可能存在运行/界面/渲染问题。
> - 遇到 bug 请在 **GitHub Issues** 反馈：<https://github.com/nobody08243/custom-block-highlight/issues>
> - 提交时请写清：Minecraft 版本、准确的 jar 文件名、Fabric Loader / Fabric API / MaLiLib / Litematica / Mod Menu 版本、复现步骤、期望结果与实际结果，并附 `logs/latest.log` 或崩溃报告（有截图更好）。缺少这些信息会非常难复现和修复。

---

## 下载（按你的 Minecraft 版本选择）

下面每个文件都是**同一个模组版本 2.5.9**，功能完全相同，只是适配的 Minecraft 版本不同。
下载对应版本的 jar 放进 `.minecraft/mods/` 即可。

**每个版本都需要：** Fabric Loader（1.20.x：≥ 0.15.0；1.21+：≥ 0.18.0）、**Fabric API**、**MaLiLib**（版本见表格，1.20.1–1.20.4 是 alpha 构建但可正常用）。  
**可选（和 Litematica 一样）：** **Mod Menu（模组菜单）**——只是在模组列表里提供一个“配置”按钮；不装也能正常用本模组（默认按 `F10` 打开配置界面）。  
**可选：** **Litematica（投影）**（版本见表格）——只有读取投影选区和「分析选区」联动才需要；1.20.1–1.20.6 不装也能正常用本模组。  
全部 15 个构建汇总在 [v2.5.9 全版本发布页](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9)（一页看全）；Releases 页面另有 9 个按版本划分的发布页（共 10 个发布，全部在第一页显示）。

| Minecraft 版本 | 需要的 MaLiLib | Fabric API（验证版本） | Litematica（可选） | Java | 下载 |
|---|---|---|---|---|---|
| 1.20 – 1.20.1 | 0.16.4-alpha.1 | 0.92.13+1.20.1 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.1.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.1.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.2 | 0.17.1-alpha.1 | 0.91.6+1.20.2 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.2.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.3 – 1.20.4 | 0.18.4-alpha.2 | 0.97.3+1.20.4 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.4.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.4.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.5 – 1.20.6 | 0.19.2 | 0.100.8+1.20.6 | 0.18.3 | 21+ | [**custom-block-highlight-2.5.9-mc1.20.6.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.6.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21 – 1.21.1 | 0.21.10 | 0.102.0+1.21 | 0.19.61 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.21.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21.2 – 1.21.3 | 0.22.8 | 0.114.1+1.21.3 | 0.20.9 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.3.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.21.3.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21.4 | 0.23.5 | 0.119.4+1.21.4 | 0.21.7 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.4.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.4/custom-block-highlight-2.5.9-mc1.21.4.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.4) |
| 1.21.5 | 0.24.3 | 0.128.2+1.21.5 | 0.22.5 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.5.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.5/custom-block-highlight-2.5.9-mc1.21.5.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.5) |
| 1.21.6 – 1.21.8 | 0.25.7 | 0.136.1+1.21.8 | 0.23.7 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.8.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.8/custom-block-highlight-2.5.9-mc1.21.8.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.8) |
| 1.21.9 – 1.21.10 | 0.26.8 | 0.138.4+1.21.10 | 0.24.9 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.10.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.10/custom-block-highlight-2.5.9-mc1.21.10.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.10) |
| 1.21.11 | 0.27.20 | 0.141.7+1.21.11 | 0.26.16 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.11.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.11/custom-block-highlight-2.5.9-mc1.21.11.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.11) |
| 26.1 – 26.1.2 | 0.28.13 | 0.155.5+26.1.2 | 0.27.15 | 25+ | [**custom-block-highlight-2.5.9-mc26.1.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.1.2/custom-block-highlight-2.5.9-mc26.1.2.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.1.2) |
| 26.2 | 0.29.7 | 0.161.2+26.2 | 0.28.9 | 25+ | [**custom-block-highlight-2.5.9-mc26.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.2-26.3/custom-block-highlight-2.5.9-mc26.2.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) |
| 26.3 | 0.30.3 | 0.170.0+26.3 | 0.29.2 | 25+ | [**custom-block-highlight-2.5.9-mc26.3.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.2-26.3/custom-block-highlight-2.5.9-mc26.3.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) |
| 26.4 – 26.4.1 (latest) | 0.31.1 | 0.170.0+26.4.1 | 0.30.2 | 25+ | [**custom-block-highlight-2.5.9-mc26.4.1.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.4.1/custom-block-highlight-2.5.9-mc26.4.1.jar) · [更新说明](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.4.1) |

> **26.4.2 还不存在**：截至 2026-12-20，26.4 系列最新版本是 **26.4.1**（Mojang 版本清单里没有 26.4.2）。26.4 / 26.4.1 请用 `mc26.4.1` 构建。
> 同一行的多个补丁版本共用同一个构建，例如 `mc1.21.8` 可用于 1.21.6、1.21.7、1.21.8；`mc1.20.1` 可用于 1.20 和 1.20.1。

---

## 快速开始

1. 安装对应 Minecraft 版本的 **Fabric Loader**、**Fabric API**、**MaLiLib**（可选 Litematica / Mod Menu）。
2. 把匹配版本的 `custom-block-highlight-2.5.9-mc<版本>.jar` 放进 `.minecraft/mods/`。
3. 启动游戏 → 按 `F10` 打开配置 → 添加目标方块（或进选方块界面）→ 按 `F9`（或打开 `enabled`）开始高亮。第一次安装**默认关闭**。

---

## 实时校验：逐 tick 检查已高亮方块

> **一个小巧但很好用的设计：** 方块被高亮后，模组会持续检查**当前已高亮的位置**；方块被挖掉或替换后高亮框会自动消失，不需要重新扫描整个区域。

- 每隔 `validateIntervalTicks` tick（默认 **10 tick = 0.5 秒**，可调 **1–100 tick**；设为 **1 tick** 就是严格的每 tick 校验），扫描器重新检查已高亮的位置，移除不再匹配的方块框。
- 它只校验已高亮集合，不重扫整个选区；开销很小，但被挖掉/替换的方块几乎立刻消失，不会留下幽灵高亮。
- **大选区优化模式**下，扫描队列还在处理时跳过校验；队列清空后自动按 `validateIntervalTicks` 开始校验，避免超大选区扫描被逐方块校验拖慢。
- 「已记录」只有在玩家自己挖/放并且这次校验确认后才减 1。

---

## 功能说明：用什么方法实现什么效果

### 1. 三种决定扫描范围的方式

| 方式 | 实现方法 | 效果 |
|---|---|---|
| **投影选区** | `SelectionSource` / `LitematicaLink` 通过 Litematica 公开 API（带反射回退，未装投影也能加载模组）读取当前选区两个角点，用最小/最大角点组成扫描包围盒。 | 只扫描投影选区内部；没有 Litematica、没有选区或选区两个角点没设全时，显示提示并且不扫描。 |
| **玩家周围** | 以玩家为中心、半径可调（`playerScanRadius`，8–384 格）的立方体范围，忽略投影选区。 | 没有投影/选区时快速查看附近目标方块；只访问已加载区块。 |
| **与投影「分析选区」联动** | 挂接 Litematica 材料列表的公开类 `GuiMaterialList` / `MaterialListEntry`，支持左键多选；对选中的方块条目，`RegionFileSearch` 直接读取存档 Anvil region 文件（`.mca` 的 NBT 区块 section + 方块调色板）解码坐标。联动方块同时加入目标方块列表；重新选取投影选区时自动移除旧的联动项。 | 在投影材料列表点一下“远古残骸”等方块，就能立刻看到该区域所有匹配方块坐标并穿墙高亮，坐标同时列在右下角 HUD。 |

### 2. 扫描引擎与超大选区优化

- **按区块/区块节扫描**：工作量按区块拆分；未加载区块跳过，等加载后再处理；空 section 直接剔除；`incrementalScan` 缓存已检查过的位置，只检查新位置。
- **每 tick 预算**：`scanSpeed`（1–20）同时缩放每 tick 的方块数和时间预算（`SCAN_DEADLINE_NS_BASE` + 速度倍率、`SCAN_BASE_BUDGET` + 速度倍率），避免卡顿。
- **校验间隔**：扫描完成后，已高亮位置每隔 `validateIntervalTicks` tick 重新校验一次（默认 10 tick = 0.5 秒，可调 1–100；20 tick = 1 秒）。比每 tick 校验轻得多，被挖掉/替换的方块最多延迟一个间隔消失。
- **大选区优化模式**（配置 `largeSelectionMode`，默认**关闭**，只对投影选区生效，实验性功能）：
  - **持久区块队列**：为投影选区一次性建立待处理区块集合（`largePending`），不再每移动 8 格重建玩家周围窗口队列；未加载/超出视距的区块留在队列里，走近加载后继续处理。
  - **按区块存命中**：命中按区块存进 `largeChunkHits`，渲染/HUD 发布时只从玩家附近区块挑选最近条目，不用每 tick 遍历/排序整个超大 `found` 列表。
  - **扫描期间不校验**：队列还在处理时跳过周期校验；队列清空（状态「已完成」）后才按 `validateIntervalTicks` 周期校验。这是大选区扫描卡顿的主要来源，去掉后大范围扫描更顺滑。
  - **命中全量累计**：`found` 和「已记录」累计所有命中；`maxHits` 只限制发布/渲染显示条数，不会把 HUD 数量截断。
  - **局部发布**：只把玩家附近渲染半径内的命中交给渲染器；右上角面板直接显示持久队列里最近的未扫描区块位置。
  - **适用场景**：世吞（world eater）清理区/超大型投影选区运维；如果需要在扫描过程中实时校验，请关闭该模式。
- **移除目标优化**：用准星热键移除已在列表的方块时，只清理该方块的命中和已记录（`removalOnly`），不重扫其它方块。
- **切换维度/换世界重置**：扫描器跟踪当前 level 实例和维度；切维度、换世界、回标题都会自动清空旧进度，避免残留另一个世界的坐标。

### 3. 穿墙渲染管线（兼容 Iris 光影 / Sodium）

- **MaLiLib `RenderContext` world-last 路径**：与投影（Litematica）/MiniHUD 绘制覆盖框完全相同的渲染路径，因此能与 Sodium、Iris 光影包共存。
- **几何实现**：每个高亮方块用批量四边形绘制：半透明填充立方体 + 用 12 条细长方体拼成的边框（不用 GL 线段图元），所以边框粗细在各版本一致，也不受驱动线宽限制。
- **逐方块颜色**：每个目标方块有独立 ARGB 颜色；添加方块时 20 种预设颜色循环；新方块默认颜色会自动与上一个方块不同（超过 20 种继续循环）。
- **高亮样式**（独立界面）：`边框+填充`、`仅边框`、`仅填充`；填充透明度 0–100%；边框粗细 1–4（映射成细长方体厚度）。贴脸时框会略微外扩，避免被近裁剪面切掉。
- **显示高亮开关**：`showHighlight`（可绑热键，默认空）只停止绘制方块框；扫描、校验、已记录、HUD 继续运行，重新打开立即恢复已有高亮，不需要重扫。总开关 `enabled` 仍会停止全部工作并清空进度。
- **健壮性**：轮廓绘制与填充绘制分开捕获异常，轮廓管线/驱动出错不会导致填充框也消失。

### 4. HUD 与右上角信息

- **右下角 HUD**：第一行 `透视 N | 范围 · 状态`（扫描中/已完成/读取中等），下面最多 8 行 `方块名 x,y,z`；方块名可显示 ID 或本地化名称（`hudNameMode`）。
- **已记录行**：绿色 `已记录: N` **只在投影选区模式显示**；累计已找到且确认的命中，只有玩家自己挖/放并且校验确认后才减 1。
- **右上角未扫描区块面板**：**只在投影选区模式显示**；标题显示剩余未扫描区块数，下面最多列出最近 3 个未扫描位置（`区块 (cx, cz) → 方块 (bx, bz)`），类似投影信息 HUD；大选区模式下数字直接等于持久队列剩余数。限制行数避免挡视野。
- **`showHud` 同时控制**右下角 HUD 和右上角面板：关闭 HUD 两处一起隐藏，但扫描继续；重新打开立即恢复。
- **不显示伪进度**：不再显示算不准的百分比和重复命中数。

### 5. 独立设置界面（主配置保持干净）

主 MaLiLib 配置界面只在配置列表下方保留三个快捷按钮（不再遮挡 MaLiLib 标题/搜索框）：

- **目标方块 · 颜色 · 删除**（`BlockPickerScreen`）：搜索、网格点选、手打方块 ID、添加防爆、清空、删除/改色；含已含水/液体检测开关。
- **高亮设置**（`HighlightSettingsScreen`）：样式、填充透明度、边框粗细，带实时预览。
- **渲染范围**（`RenderRangeScreen`）：轴可选 **X / Y / Z**；模式 **全部 / 单层 / 范围 / 此层以下 / 此层以上**；层/最低/最高输入与 ± 按钮；**设为此处**；**跟随玩家**；范围模式热键调整最高/最低层；4 个可绑定热键（模式切换、层上移、层下移、设为此处）。它只是**显示过滤**：只过滤世界高亮框和 HUD 列表，不改变扫描结果和已记录，切换后立即生效、不触发重扫。

### 6. 目标方块、液体、颜色

- **选方块界面**：可搜索网格 + 手打 ID；添加/删除/改色；“添加防爆”快捷；清空目标。
- **准星方块热键**（`addLookingBlock`，默认空）：**切换**——准星指向的方块不在列表就添加并触发扫描；已在列表就移除，只清理该方块的命中/已记录，不重扫其它。
- **已含水检测**（`scanWaterlogged`）：额外高亮当前被水填充（waterlogged）的方块。
- **水检测 / 岩浆检测**（`waterScan` / `lavaScan`）：`关闭` / `只扫水源(岩浆源)`（fluid level=0）/ `水源+水流（岩浆源+流动岩浆）`；扫描候选位置时检查流体状态实现。
- **显示限制**：`maxHits`（1–800）限制发布/显示条数；`maxDistance`（0–2048，0=不限）限制显示距离。

### 7. 玩家操作检测（「已记录」语义）

- 所有版本都有一个小型**客户端只读 Mixin**：
  - Yarn 版本（1.20.1–1.21.10）：`ClientPlayerInteractionManagerMixin` 注入 `breakBlock`、`interactBlock`、`interactItem` 方法开头。
  - 1.21.11 / 26.x：`MultiPlayerGameModeMixin` 注入 `destroyBlock`、`useItemOn`、`useItem` 方法开头。
- 回调调用 `BlockScanner.onPlayerEdit(pos)`（记录被操作方块及使用物品时的相邻方块），写入一个短时（100 tick）的玩家操作记录；校验确认方块确实变化后，「已记录」减 1。它不改变游戏逻辑、不发网络包。

### 8. 兼容性与安全性

- **纯客户端只读**：不注册方块/物品/网络包，不写存档；region 文件只读；只写自己的配置文件。
- **不修改游戏内容**：Mixin 只监听玩家自己的挖/放操作，其余都是本地渲染/HUD。
- **Sodium / Sodium Extra**：独立小型渲染 pass，不接管区块渲染。
- **Iris / Oculus 光影**：使用 MaLiLib `RenderContext` + world-last 渲染器（与投影/MiniHUD 同一路径）；作者未逐一测试所有光影包，遇到显示问题请附截图和日志反馈。
- **Litematica**：选区和材料列表联动都是可选的；不装投影模组也能加载运行（当然选区模式需要有选区）。
- **MaLiLib**：提供配置界面和配置保存。
- **服务器规则**：这是视觉覆盖类模组，部分服务器把任何透视/类 X 光覆盖层视为违规；在服务器使用前请先确认规则。

---

## 安装

1. 安装 Fabric Loader（1.20.x ≥ 0.15.0，1.21+ ≥ 0.18.0）、**Fabric API**、**MaLiLib**（版本见上方表格）。
2. 可选安装 **Mod Menu（模组菜单）**——在模组列表提供“配置”按钮；不装也能默认按 `F10` 打开配置。
3. 可选安装 **Litematica（投影）**——读取选区和「分析选区」联动需要。
4. 按上方表格（或 [Releases](https://github.com/nobody08243/custom-block-highlight/releases)）下载对应 jar 放入 `mods/`。

> Java：1.20.x 需要 Java 17+，1.21.x 需要 Java 21+，26.x 需要 Java 25+。客户端模组，服务端无需安装。

## 热键（默认：启用透视 `F9`，打开配置 `F10`；其它默认留空）

| 配置项 | 默认 | 作用 |
|---|---|---|
| `enabled` | `F9` | 总开关。**第一次安装默认关闭**；关闭会停止扫描/渲染并清空进度 |
| `openGui` | `F10` | 打开本模组配置界面 |
| `addLookingBlock` | 空 | 把准星指向的方块在目标列表中切换添加/移除 |
| `resetScan` | 空 | 清空扫描缓存强制重扫 |
| `showHighlight` | 空 | 只开关世界里的高亮框（不清空扫描进度） |
| `rangeModeNext` | 空 | 切换渲染范围模式（全部/单层/范围/此层以下/此层以上） |
| `rangeLayerUp` | 空 | 渲染范围层上移（范围模式下移动最高边界） |
| `rangeLayerDown` | 空 | 渲染范围层下移（范围模式下移动最低边界） |
| `rangeSetHere` | 空 | 把渲染范围层/范围设为玩家当前坐标 |

## 配置项一览（全部 34 项）

### 通用 / 扫描

| 配置项 | 默认 | 说明 |
|---|---|---|
| `enabled` | 关（`F9`） | 总开关；关闭=停止扫描/渲染并清空进度 |
| `scanMode` | 玩家周围 | `投影选区` / `玩家周围` |
| `playerScanRadius` | 32 | 玩家周围模式立方体半径 8–384 格 |
| `blockIds` | 空 | 目标方块列表（由选方块界面管理，保存方块 ID） |
| `maxHits` | 48 | 1–800；发布/显示的最大条数（大选区模式下不限制内部 found 总数） |
| `maxDistance` | 64 | 0–2048；0=不限显示距离 |
| `incrementalScan` | 开 | 缓存已检查位置，只扫新区域 |
| `largeSelectionMode` | 关 | 实验性大选区模式：持久区块队列、扫描中不校验、全量计数、局部发布 |
| `scanWaterlogged` | 关 | 同时检测已含水（waterlogged）方块 |
| `showHud` | 开 | 显示右下角 HUD 与右上角未扫描区块面板 |
| `showHighlight` | 开 | 绘制世界高亮框（可热键切换，不清空进度） |
| `hudNameMode` | ID | `ID`（`minecraft:diamond_ore`）/ 本地化名称 |
| `waterScan` | 关 | 水检测：关闭 / 只扫水源 / 水源+水流 |
| `lavaScan` | 关 | 岩浆检测：关闭 / 只扫岩浆源 / 岩浆源+流动岩浆 |
| `scanSpeed` | 8 | 1–20；每 tick 扫描方块/时间预算 |
| `validateIntervalTicks` | 10 | 1–100 tick；校验间隔（20 tick = 1 秒）；大选区模式扫完后才校验 |
| `highlightColor` | `#59F2FF59` | 新目标方块默认颜色（可在选方块界面逐方块覆盖） |

### 高亮样式（独立「高亮设置」界面）

| 配置项 | 默认 | 说明 |
|---|---|---|
| `highlightStyle` | 边框+填充 | `边框+填充` / `仅边框` / `仅填充` |
| `highlightFillOpacity` | 100 | 0–100%；填充透明度倍率 |
| `highlightOutlineWidth` | 1 | 1–4；边框粗细 |

### 渲染范围（独立「渲染范围」界面；只做显示过滤）

| 配置项 | 默认 | 说明 |
|---|---|---|
| `rangeMode` | 全部 | `全部` / `单层` / `范围` / `此层以下` / `此层以上` |
| `rangeAxis` | Y | 过滤轴：`X` / `Y` / `Z` |
| `rangeLayer` | 64 | 单层/此层以下/此层以上使用的层坐标 |
| `rangeMin` | -64 | 范围模式最低坐标 |
| `rangeMax` | 320 | 范围模式最高坐标 |
| `rangeFollowPlayer` | 关 | 跟随玩家在所选轴上的坐标 |
| `rangeHotkeyHigh` | 关 | 开启后范围模式下层上移/下移热键调整最高边界；否则调整最低边界 |

### 热键（均可在 MaLiLib 中绑定）

| 配置项 | 默认 | 说明 |
|---|---|---|
| `openGui` | `F10` | 打开配置界面 |
| `addLookingBlock` | 空 | 切换准星方块是否在目标列表 |
| `resetScan` | 空 | 重置扫描进度 |
| `rangeModeNext` | 空 | 切换渲染范围模式 |
| `rangeLayerUp` | 空 | 渲染范围层/边界上移 |
| `rangeLayerDown` | 空 | 渲染范围层/边界下移 |
| `rangeSetHere` | 空 | 渲染范围层/范围设为当前位置 |

扫描内部参数（预算、缓存上限等）集中在 `ConfigDefaults.java`。

## 已知限制

- **只有 1.21.11 和 26.4.1 在实际游戏实例中真实测试过**；其它构建仅编译验证。遇到运行/界面/渲染问题请附日志反馈。
- **大选区优化模式是实验性功能**：用扫描期间不逐方块校验换取速度；建议先在副本/小范围测试。
- **Iris 光影包**未逐一充分测试；渲染路径与投影/MiniHUD 相同，但可能有视觉差异。
- **分析选区联动**需要可读取的 region 文件以及对应的 Litematica 材料列表条目；没有 region 数据的模组方块无法用此方式定位。
- **一次一个选区**：投影选区模式只读取当前选区，不合并多个重叠选区。
- **26.3 / 26.4.1 云端 CI 没有 GL/Vulkan 设备**，界面无法在云端自动冒烟测试。

## 问题反馈

请统一到 GitHub Issues 反馈：<https://github.com/nobody08243/custom-block-highlight/issues>

提交时请尽量附上：
1. Minecraft 版本 + 使用的模组 jar 文件名（例如 `custom-block-highlight-2.5.9-mc1.21.11.jar`）
2. Fabric Loader / Fabric API / MaLiLib / Litematica（可选）/ Mod Menu 版本
3. 问题现象、复现步骤、期望结果
4. `logs/latest.log`、`crash-reports/` 里的崩溃报告，或截图

## 从源码构建

```bash
./gradlew build
# 产物：build/libs/custom-block-highlight-<version>.jar
```

需要 JDK 21+（Loom 1.19 的 Gradle 守护进程需要 JDK 25+）。移植到其它 MC 版本见 `PORTING.md`。

---

## 附录（不太重要，放最下面）

### 测试环境

只有下面两个版本在实际游戏实例中真实测试过；其它构建仅验证编译通过。

| Minecraft | 实机测试 | Fabric Loader | Fabric API | MaLiLib | Litematica | Java |
|---|---|---|---|---|---|---|
| 1.21.11 | ✅ 是 | 0.20.1 | 0.141.7+1.21.11 | 0.27.20 | 0.26.16 | 21 |
| 26.4.1 | ✅ 是 | 0.20.1 | 0.170.0+26.4.1 | 0.31.1 | 0.30.2 | 25 |

### 更新记录 / Changelog

- [v2.5.9 全版本合集（15 个 jar）](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9)
- 分版本发布页：[1.20–1.21.3](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) · [1.21.4](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.4) · [1.21.5](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.5) · [1.21.8](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.8) · [1.21.10](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.10) · [1.21.11](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.11) · [26.1.2](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.1.2) · [26.2–26.3](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) · [26.4.1](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.4.1)
- **2.5.9 主要更新**：大选区优化模式（持久区块队列、扫描中不校验、命中全量计数、局部发布）；逐 tick/按间隔校验已高亮方块；独立高亮设置与渲染范围界面；X/Y/Z 渲染范围过滤；校验间隔 1–100 tick；20 色循环预设；准星方块热键切换添加/移除；切换维度/世界重置；全版本玩家操作 Mixin。

### 截图 / GIF

> 截图区先留在这里，建议放：高亮效果 + 右下角 HUD、右上角未扫描区块面板、高亮设置界面、渲染范围界面。（游戏内截图/GIF 需要实机截取，放到 `docs/screenshots/` 后替换这里。）

### 常见问题 / FAQ

- **没有高亮 / 没反应** — 检查 `enabled`（默认 `F9`）是否打开、对应 Minecraft 版本的 jar 是否放进 `mods/`、Fabric API 与 MaLiLib 是否安装。第一次安装默认关闭。
- **没有“配置”按钮** — Mod Menu 是可选的；默认按 `F10` 也能打开配置界面。
- **版本不对 / 启动崩溃** — 按下载表选择对应构建；1.20.x 需要 Java 17+，1.21.x 需要 Java 21+，26.x 需要 Java 25+。
- **F9 / F10 和其它模组冲突** — 在 MaLiLib 配置界面里重新绑定 `enabled` / `openGui`。
- **为什么玩家周围模式没有「已记录」和未扫描区块面板？** — 这两项只在投影选区模式显示，是刻意设计。
- **为什么大选区模式扫描中不校验？** — 为了扫描流畅；队列扫完后会自动按 `validateIntervalTicks` 开始校验。
- **Iris 光影显示异常** — 渲染路径与投影/MiniHUD 相同，但没有逐一测试所有光影包；请附截图和 `logs/latest.log` 反馈。
- **日志在哪？** — `.minecraft/logs/latest.log`；崩溃报告在 `.minecraft/crash-reports/`。
- **怎么反馈 bug？** — 到 <https://github.com/nobody08243/custom-block-highlight/issues> 提交，并按上方「问题反馈」附上信息。

## License

MIT
