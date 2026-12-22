# Custom Block Highlight（自定义方块高亮）

Minecraft **1.20 – 26.4.1** 的 Fabric 客户端模组（多版本构建）：在投影（Litematica）选区或玩家周围穿墙高亮你指定的方块，右下角 HUD 实时显示方块名称和坐标。基于 MaLiLib 配置界面。

[English](README.md) | **简体中文**

![cover](docs/cover.png)

作者：**nobody08243 & AI** · 许可：MIT · 仅客户端（client-only）

> ## ⚠️ 测试说明与问题反馈
> - **目前只有 Minecraft 1.21.11 和 26.4.1 在实际游戏实例中实测过**；其它版本只验证了编译通过（1.21.4 / 1.21.8 / 26.2 额外通过了云端无头客户端启动测试；26.3 / 26.4.1 云端无法建 GL 设备，界面只能本地实测）。
> - 遇到 bug 请在 **GitHub Issues** 反馈：<https://github.com/nobody08243/custom-block-highlight/issues>
> - 提交时请写清：游戏版本、使用的 jar 文件名、Fabric API / MaLiLib / Litematica 版本、复现步骤，并附 `logs/latest.log` 或崩溃报告（有截图更好）。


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

## 功能特性

### 三种扫描范围
| 模式 | 说明 |
|---|---|
| **投影选区** | 扫描范围选“投影选区”时，只扫描投影选区内部；没有选区或选区角点没设全时显示提示且不扫描。 |
| **玩家周围** | 扫描范围选“玩家周围”时，忽略投影选区，扫描以玩家为中心、半径可调（8~384 格）的立方体范围。 |
| **与投影「分析选区」联动** | 在 Litematica 的材料列表界面左键点击方块条目（可多选），本模组直接读取存档 region 文件解码坐标，在右下角列出坐标并穿墙高亮；提示显示在投影界面最上层。联动选中的方块会同时加入目标方块列表（选方块界面里可改色/删除），重新选取投影选区后会从目标列表自动移除。 |

### 穿墙高亮绘制
- 每个目标方块可单独配色（默认青色半透明，10 种预设颜色循环切换）；贴脸时框会略微外扩，避免被近裁剪面切掉。
- **超大选区**：按“玩家周围动态窗口”逐区块扫描（只扫已加载区块、按离玩家距离由近到远，随玩家移动自动切换附近区块，不一次性排序整个选区），可断点续扫；HUD 只显示简单状态（扫描中/已完成），不显示百分比。
- **渲染路径（兼容 Iris 光影 / Sodium）**：与投影(Litematica)的选区框完全相同的 MaLiLib `RenderContext` world-last 渲染路径。
- 区块节级剔除 + 增量扫描缓存 + 每 tick 方块数/时间双预算，扫描大范围不卡顿。开启增量扫描时每 tick 校验已高亮方块，被挖掉/替换的方块会立即消失，不需要重扫区域。
- **关闭模组后**（总开关关闭）停止扫描、不读取任何 region/选区文件、不渲染，没有任何后台工作；**第一次安装默认关闭**。

### 右下角 HUD
- 第一行：`透视 数量 | 状态/进度`；下面最多 8 行 `方块名  x,y,z`。
- 方块名称可切换显示 **ID**（`minecraft:diamond_ore`）或 **本地化名称**（`钻石矿石`）。

### 扫描规则
- **目标方块列表**：选方块界面（搜索、网格点选、手打 ID、添加防爆、清空目标、删除/改色）。
- **已含水检测**（选方块界面开关）：额外高亮被水填充（waterlogged）的方块。
- **水检测 / 岩浆检测**（配置界面）：`关闭` / `只扫水源(岩浆源)`（仅 fluid level=0）/ `水源+水流（岩浆源+流动岩浆）`。
- 最大显示数量（1~800）、最大显示距离（0~2048，0=不限）。

---

## 安装

1. 安装 Fabric Loader（≥ 0.18.0）与 **Fabric API**、**MaLiLib**（版本见上方下载表）。
2. 可选安装 **Mod Menu（模组菜单）**——装在模组列表里给本模组提供“配置”按钮；不装也能用，默认按 `F10` 打开配置界面。
3. 可选安装 **Litematica（投影）** 用于读取投影选区和「分析选区」联动。
3. 按上方表格下载对应 Minecraft 版本的 jar（或到 [Releases](https://github.com/nobody08243/custom-block-highlight/releases)）放入 `mods/`。

> 1.21.x 需要 Java 21+；26.x 需要 Java 25+；客户端模组，服务端无需安装。

## 热键（默认：启用透视 `F9`，打开配置 `F10`；其它默认留空）

在 MaLiLib 配置界面（模组菜单 → Custom Block Highlight → 配置，或按默认 `F10`）中：

| 配置项 | 作用 |
|---|---|
| `enabled` 启用透视（默认 `F9`） | 总开关（支持热键切换）。**第一次安装默认关闭** |
| `openGui` 打开配置界面（默认 `F10`） | 打开本模组配置界面 |
| `addLookingBlock` 添加准星方块 | 把准星指向的方块加入目标列表 |
| `resetScan` 重置扫描进度 | 清空扫描缓存强制重扫 |

## 配置项一览

| 配置项 | 默认 | 说明 |
|---|---|---|
| `scanMode` 扫描范围 | 玩家周围 | 投影选区 / 玩家周围 |
| `playerScanRadius` 玩家扫描半径 | 32 | 8~384 |
| `maxHits` 最大显示数量 | 48 | 1~800 |
| `maxDistance` 最大显示距离 | 64 | 0~2048，0=不限 |
| `incrementalScan` 仅扫描未检测区域 | 开 | 增量缓存 |
| `showHud` 显示右下角 HUD | 开 | |
| `hudNameMode` HUD 方块名称显示 | ID | ID / 中文名称 |
| `waterScan` 水检测 | 关闭 | 关闭 / 只扫水源 / 水源+水流 |
| `lavaScan` 岩浆检测 | 关闭 | 关闭 / 只扫岩浆源 / 岩浆源+流动岩浆 |
| `scanSpeed` 扫描速度 | 8 | 1~20 |
| `highlightColor` 高亮颜色 | #59F2FF59 | 默认颜色（每方块可在选方块界面单独改） |

扫描内部参数（体积/预算等）集中在 `ConfigDefaults.java`。

## 与其它模组的兼容性

- **不修改游戏内容**：纯客户端只读，不注册方块/物品/网络包，不写存档（只读取 region 文件），只写自己的配置文件；1.21.11 版仅有一个客户端只读 Mixin 用于监听玩家自身挖掘/放置操作，不影响游戏逻辑，其它版本无 Mixin。
- **Sodium / Sodium Extra**：使用独立的小型 RenderPass，不经手区块渲染管线，正常共存。
- **Iris / Oculus 光影**：使用 MaLiLib `RenderContext` + world-last 渲染器（和投影/MiniHUD 同一条路径），与光影包、Sodium 兼容。
- **Litematica**：通过官方 API 反射读取选区；分析选区联动使用 `GuiMaterialList`/`MaterialListEntry` 公开类，未安装 Litematica 时相关功能自动跳过。
- **MaLiLib**：配置界面由 MaLiLib 提供，退出游戏自动保存。

## 问题反馈

请统一到 GitHub Issues 反馈：<https://github.com/nobody08243/custom-block-highlight/issues>

提交时请尽量附上：
1. Minecraft 版本 + 使用的模组 jar 文件名（例如 `custom-block-highlight-2.5.9-mc1.21.11.jar`）
2. Fabric Loader / Fabric API / MaLiLib / Litematica（可选）版本
3. 问题现象、复现步骤、期望结果
4. `logs/latest.log`、`crash-reports/` 里的崩溃报告，或截图

## 从源码构建

```bash
./gradlew build
# 产物：build/libs/custom-block-highlight-<version>.jar
```

需要 JDK 21+（Loom 1.19 的 Gradle 守护进程需要 JDK 25+）。移植到其它 MC 版本见 `PORTING.md`。

## License

MIT
