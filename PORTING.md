# 移植指南（从 1.21.11 到更高版本）

这份文档说明代码里哪些地方跟 MC 版本绑定，以及升版本时按什么顺序改。
原则只有一条：**版本敏感的 API 尽量关在少数几个文件里，业务逻辑（扫描、配置、选方块界面）不直接依赖它们。**

## 一、目录结构与分层

```
com.customblockhighlight
├─ CustomBlockHighlightClient   入口，只做事件接线（Fabric API 事件）
├─ InitHandler                  MaLiLib 初始化：注册配置、配置界面、热键回调
├─ InputHandler                 把 6 个热键注册进 MaLiLib
├─ Configs                      MaLiLib 配置项定义
├─ ConfigDefaults               ★ 所有默认值（含默认热键，现全部留空）
├─ Targets / BlockScanner / SelectionSource    纯业务逻辑（扫描、目标列表、选区来源：投影选区/玩家周围）
├─ GuiConfigs / BlockPickerScreen              界面
├─ hud/HudOverlay               HUD 绘制
├─ render/RenderBox             纯数据 record
├─ render/ThroughWallRenderer   收集命中 → 交给后端（不含 GPU 代码）
└─ compat/                      ★ 移植边界：版本敏感代码都在这
   ├─ BlockCompat               方块注册表 / 方块状态查询
   ├─ RenderBackend             渲染后端接口
   └─ VanillaRenderBackend      GPU 管线 + 缓冲 + 绘制（最可能需要重写的文件）
```

## 二、升级步骤

1. **先只改版本号**（`gradle.properties`）：
   - `minecraft_version`、`minecraft_version_out`（sakura-ryoko 仓库按 MC 版本分目录）
   - `loader_version`、`fabric_api_version`、`malilib_version`、`loom_version`
   - `mod_version` 顺便 +1
   - `fabric.mod.json` 里的 `"minecraft": "~1.21.11"` 和 `"java"` 约束
   - 版本号从哪查：Fabric maven（yarn / loader / fabric-api）、`https://masa.dy.fi/maven/sakura-ryoko/fi/dy/masa/malilib/malilib-fabric-<mc>/maven-metadata.xml`
2. 直接 `gradle build`，看编译错误落在哪些文件。绝大多数错误只会出现在下表“风险”列里。
3. 按下面的风险表逐个文件改；改完再 build。

## 三、各文件与版本敏感 API

| 文件 | 依赖的版本敏感 API | 风险 | 升版本时改什么 |
|---|---|---|---|
| `compat/VanillaRenderBackend.java` | `RenderPipelines.register`、`RenderPipeline.builder(...).withLocation/.withDepthTestFunction/.withCull/.withDepthWrite`、`BufferBuilder.addVertex(pose, x,y,z).setColor`、`MeshData`、`MappableRingBuffer`、`RenderPass`、`RenderSystem.getDynamicUniforms`、`WorldRenderContext.matrices()/worldState().cameraRenderState.pos` | **最高** | 1.21.11 用的是 Blaze3D 新管线（自建 pipeline + 手动 buffer upload + RenderPass）。下个大版本如果改管线/着色器/顶点格式，**只重写这一个类**，保持 `RenderBackend.render(context, boxes)` 签名不变即可。 |
| `CustomBlockHighlightClient.java` | `WorldRenderEvents.BEFORE_TRANSLUCENT`（0.141+ 在 `...rendering.v1.world` 包）、`ClientTickEvents.END_CLIENT_TICK`、`HudElementRegistry.attachElementAfter`、`VanillaHudElements.CHAT`、`Identifier.fromNamespaceAndPath` | 中 | Fabric API 事件换包/改名时改这里；`Identifier` 若回到 `ResourceLocation`，全局搜 `Identifier` 替换。 |
| `compat/BlockCompat.java` | `BuiltInRegistries.BLOCK.getOptional(Identifier)`、`getKey(Block)`、`BlockStateProperties.WATERLOGGED`、`Block.getExplosionResistance()/asItem()/getName()` | 中 | 注册表查询签名（`getValue`/`get`/`getOptional`、返回值是否为 `Holder`/`Optional`）、`ResourceLocation` 改名都在这里收口。 |
| `BlockScanner.java` | `ClientLevel.getMinY()/getMaxY()/hasChunk()/getChunk()`、`LevelChunk.getSections()`、`LevelChunkSection.hasOnlyAir()/maybeHas()/getStates()`、`PalettedContainer.get(x,y,z)`、`BlockPos.asLong/getX/getY/getZ`、`Player.blockPosition()` | 中 | 区块读取接口较稳；若 section 空值语义或 `PalettedContainer` 改了，只需改 `pass()` 里的取方块部分。主扫描逻辑（预算、增量、近距优先）与版本无关。 |
| `BlockPickerScreen.java` | `Screen`、`mouseClicked(MouseButtonEvent, boolean)`、`mouseScrolled(double,double,double,double)`、`EditBox`、`Button.builder(...).bounds(...)`、`GuiGraphics.fill/renderItem/drawString/drawCenteredString/plainSubstrByWidth/setTooltipForNextFrame` | 中 | 1.20.5+ 起鼠标事件改成了 record（`MouseButtonEvent` 带 `x()/y()/button()`）。再变就照着改两个重写方法。 |
| `hud/HudOverlay.java` | `GuiGraphics.fill/drawString(Font, String, x, y, color, shadow)`、`Font.width/lineHeight`、`DeltaTracker`、`Options.hideGui`、`Window.getGuiScaledWidth/Height` | 中低 | 文本绘制签名变化时改这里。 |
| `Configs.java` / `InitHandler.java` / `InputHandler.java` / `GuiConfigs.java` | MaLiLib：`ConfigHotkey(name, defaultKey)`、`ConfigBooleanHotkeyed(name, default, key)`、`ConfigManager`、`Registry.CONFIG_SCREEN`、`IInitializationHandler`、`IKeybindProvider`、`GuiConfigsBase`、`KeybindSettings`、`InputEventHandler` | 低（跟 MaLiLib 走） | 只要换上匹配新 MC 的 MaLiLib，一般不用改。常见坑：`ConfigHotkey` 构造参数顺序（新版是 `(name, defaultKey, ...)`，`KeybindSettings` 放第三个位置）。 |
| `SelectionSource.java` | 全部通过反射调用 Litematica：`DataManager.getSelectionManager()`、`getCurrentSelection()/getSimpleSelection()/getSimpleArea()`、`getAllSubRegionBoxes()`、`getSelectedSubRegionBox()`、`getPos1()/getPos2()` | 低（反射容错） | Litematica 方法改名时，在 `first(box, "getPos1", "getCorner1", "新名字")` 里加备选名即可；不会因为 Litematica 升级而编译失败。 |
| `Targets.java` / `ConfigDefaults.java` / `render/RenderBox.java` / `render/ThroughWallRenderer.java` | 纯 Java + Gson + `Identifier` | 基本不变 | 不用管。 |

## 四、当前版本事实（1.21.11，供对照）

- 映射：`loom.officialMojangMappings()`。此版本 Mojang 映射里 `net.minecraft.resources.Identifier` 就是以前的 `ResourceLocation`；`BlockPos` 在 `net.minecraft.core`。
- 依赖：Yarn `1.21.11+build.6`（未用，仅备查）、Fabric Loader `0.20.1`、Fabric API `0.141.7+1.21.11`、MaLiLib `0.27.20`（sakura-ryoko）。
- 关键类名对照（Yarn ↔ Mojang）见 `fabric-mod-build` 技能里的 `references/mc-1.21.11-mappings-and-mod-apis.md`。

## 五、已踩过的坑（别改回去）

- **1.21.11 索引缓冲**：`BufferBuilder.build()` 出来的 QUADS `MeshData.indexBuffer()` 是 `null`（只有调过 `sortQuads` 才有），
  直接 `uploadImmediateIndexBuffer(mesh.indexBuffer())` 会在进世界渲染第一帧时 NPE 崩游戏
  （`class_10865.createBuffer` ... `VertexFormat.uploadImmediateIndexBuffer`）。正确做法照 `RenderType.draw(MeshData)`：
  顶点用 `format.uploadImmediateVertexBuffer(...)`，索引用 `RenderSystem.getSequentialBuffer(drawState.mode())` 的公共顺序索引缓冲。
- 渲染 pipeline 必须 `NO_DEPTH_TEST + cull(false) + depthWrite(false)`，贴脸时把盒子外扩（0.08 / 0.04 / 0.01），否则会被近裁剪面切掉。
- MaLiLib 的配置注册必须在 `IInitializationHandler.registerModHandlers()` 里完成，MaLiLib 会在所有初始化处理器跑完后才 `loadAllConfigs()`。
- 构建环境：Gradle 9.8.2 + Gradle 守护进程用 JDK 25/27，编译 toolchain 仍是 21（`options.release = 21`）。
- 改选区、改目标列表、开关“已含水”后都要 `Configs.saveToFile()` + `BlockScanner.resetProgress()`。

## 六、加新配置项的套路

1. 默认值加到 `ConfigDefaults.java`；
2. 在 `Configs.Generic` 里 `new ConfigXxx("名字", ConfigDefaults.XXX)...` 并加入 `OPTIONS`；
3. 如果是热键：默认传 `""`（保持“默认留空”的约定），并在 `InputHandler` 的两个列表里注册；
4. 中文/英文说明加到 `lang/zh_cn.json`、`lang/en_us.json`（key 格式 `customblockhighlight.config.generic.*`）。
