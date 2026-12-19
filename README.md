# Custom Block Highlight (自定义方块高亮) 2.3.3

**Authors:** nobody08243 & AI  
**Version:** 2.3.3  
**Game:** Minecraft 1.21.11 (Fabric, client-only)

Through-wall highlight for chosen blocks inside a Litematica selection, or around the player when there is no selection. Per-block colors, waterlogged detection, HUD with block name/ID + coordinates. Config screen via MaLiLib.

## 2.3.3 变更
- 联动提示改为同时用 MaLiLib 的 GUI 消息显示在投影界面最上层（GuiBase 每帧最后一步画消息，不会被界面盖住），5 秒后自动消失；动作栏提示保留。

## 2.3.2 变更
- 分析选区联动支持**多选**：点多个方块条目各自加入/移出焦点集合，一次读档同时找这些方块、全部高亮并显示坐标。
- 配置界面去掉重复的 `已含水检测`（只在选方块界面保留开关；该值仍照常持久化）。

## 2.3.1 变更
- **联动时不再重新扫描**：点击分析选区里的方块后，改为在后台线程用原版 RegionFile/NbtIo 直接读取存档的 region 文件（*.mca）里区块的 block_states 调色板来解码坐标（单人/内置服务器、且选区覆盖区域文件 ≤ 65536 个时启用；否则回退内存扫描）。HUD 显示 `读档 x/y 区域 · 区块N · 命中N`。
- 已保存到磁盘的区块才有数据；region 文件读取在哈希映射里按距离排序、只保留最近的若干命中。

## 2.3.0 变更
- **超大选区流式分区块扫描**：不再按体积跳过整盒。区块列数 ≤ 262144 时按离玩家距离排序扫描；更大的选区改为不建大数组的流式逐区块扫描（从最近的角开始，可断点续扫），HUD 状态显示 `扫N% · 未扫区块N · 命中N`。
- **与 Litematica「分析选区」（材料列表 GuiMaterialList）联动**：在分析选区界面左键点击某个方块条目 → 只扫描并穿墙高亮该方块，右下角 HUD 显示它的坐标；再点同一个条目取消联动（动作栏有提示）。实现为纯轮询 + 反射读 MaLiLib 字段，无 Mixin；litematica 仅为编译期依赖（modCompileOnly）。
- 清理：移除体积上限配置与 Box.volume()。

## 2.2.0 变更
- **去掉模组自带的手动选区**：删除 manualBoxEnabled / manualMin/Max X,Y,Z / setCorner1 / setCorner2 配置与热键及相关代码。
- 扫描范围只来自：**Litematica 投影选区**（有选区就只扫选区内部），没有选区时扫描**玩家周围**（可关闭）。

## 2.1.0 变更
- **投影选区只扫选区**：只要 Litematica 有选区，就只扫描选区内部；选区角点没设全时也不回退到玩家周围（HUD 会提示“投影选区无效(…)”），并把选区读取失败原因写进日志（logger `customblockhighlight`）。
- **修复配置界面右侧被挡住**：补全 `scanWaterlogged` / `showHud` / `scanSpeed` 缺少的语言键（之前显示名回退成很长的配置键名，把右侧控件挤出屏幕）。
- **HUD 方块名称可配置**：新增 `hudNameMode` 选项（`ID` / `中文名称`），右下角 HUD 可按 ID（minecraft:xxx）或当前语言的方块名显示。
- **扫描提速**：内层循环按行预计算距离、整行剪枝；恢复扫描位置不再逐格判断；命中已满时按距离阈值提前结束剩余区块；目标列表用版本号判断变化，不再每 tick 拼字符串；默认扫描速度 6→8，每 tick 方块/时间预算提高（可在配置里调 1~10）。
- 清理：移除无用方法/导入、HudNameMode 枚举、Targets 不可变快照缓存、InputHandler 去重。

## 2.0.0 变更
- **所有默认热键留空（未绑定）**：enabled / openGui / addLookingBlock / setCorner1 / setCorner2 / resetScan 默认都不绑定按键，进游戏后到 MaLiLib 配置界面（或按键设置里的 MaLiLib 分类）自行绑定。默认值集中在 `ConfigDefaults.java`。
- 为方便以后移植到更高 MC 版本做了分层：版本敏感代码集中到 `compat/` 包；渲染后端抽成 `RenderBackend` 接口；HUD 抽到 `hud/HudOverlay`；入口只做事件接线。移植说明见 `PORTING.md`。
- 移除 `RegistryUtil` 的反射式方块查询，改为 `compat/BlockCompat` 里直接调用当前版本的注册表 API。

## 功能（与截图一致）
- 范围来源：Litematica 投影选区（优先，存在时只扫选区内部）；无选区时扫描玩家周围。
- 穿墙彩色框（每方块可单独配色）、贴脸略放大；右下角 HUD（数量、状态、最多 8 行 名称+坐标）。
- 区块节级剔除与增量扫描；单次体积超过 1600 万的选区会跳过并提示。
- 配置界面顶部「目标方块 · 颜色 · 删除」进入选方块界面：搜索、网格点选、手打 ID、添加防爆、清空目标、已含水开关、HUD 开关、10 种预设颜色循环。

## 依赖
- Fabric API
- MaLiLib（配置界面/热键，0.27.20 验证）
- 可选：Litematica（读取投影选区，0.26.16 验证）

## 构建
需要 JDK 21+（Loom 1.19 运行 Gradle 的守护进程需要 JDK 25+）。

```bash
./gradlew build
```

输出：`build/libs/custom-block-highlight-2.3.3.jar`
