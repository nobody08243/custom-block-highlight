# Custom Block Highlight

> 🌐 **Language / 语言：** **English** | [**简体中文**](README.zh-CN.md)
>
> GitHub does not auto-switch README content based on the viewer's browser language (Markdown cannot run scripts or redirects), so please use the language links above. / GitHub 不会根据浏览器语言自动切换 README，请使用上面的语言入口。

Minecraft **1.20 – 26.4.1** Fabric client-side mod (15 multi-version builds): see-through highlight for chosen blocks inside a Litematica selection (or around the player when there is no selection), with a bottom-right HUD showing block names and coordinates. Configuration uses the MaLiLib config system.

![cover](docs/cover.png)

Author: **nobody08243 & AI** · License: MIT · Client-only

> ## ⚠️ Disclaimer
> - This mod was made **solely to simplify world-eater (世吞) perimeter maintenance and operation** — finding, counting, and checking target blocks in large world-eater clearing areas. It is a client-side visual aid, not an automation tool and not a PvP/cheat client.
> - It does **not** mine, place, move, or automate anything; it only reads local game/Litematica data and draws overlay boxes/HUD text.
> - Use it at your own risk. You are responsible for following the rules of any server or community you play on. The author is not affiliated with Mojang, Microsoft, Fabric, MaLiLib, Litematica, or Mod Menu.

> ## ⚠️ Testing status & bug reports
> - **Only Minecraft 1.21.11 and 26.4.1 have been tested in a real game instance so far.** All other builds (1.20.1, 1.20.2, 1.20.4, 1.20.6, 1.21, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 26.1.2, 26.2, 26.3) are **compile-verified only**; they may still have runtime/UI/rendering issues.
> - Found a bug? Please file a **GitHub Issue**: <https://github.com/nobody08243/custom-block-highlight/issues>
> - Please include: Minecraft version, exact jar filename, Fabric Loader / Fabric API / MaLiLib / Litematica / Mod Menu versions, steps to reproduce, expected vs. actual result, and `logs/latest.log` or the crash report (screenshots welcome). Issues without this information are much harder to reproduce and fix.

---

## Download (choose your Minecraft version)

Every file below is the **same mod version 2.5.9** with the same features; only the Minecraft version adapter differs.
Download the jar for your Minecraft version and put it into `.minecraft/mods/`.

**Required for every version:** Fabric Loader (1.20.x: ≥ 0.15.0; 1.21+: ≥ 0.18.0), **Fabric API**, **MaLiLib** (version in the table — 1.20.1–1.20.4 use MaLiLib alpha builds, they work fine).  
**Optional (same as Litematica):** **Mod Menu** (模组菜单) — only adds a "Config" button in the mod list; the mod works fine without it (press `F10` by default to open the config screen).  
**Optional:** **Litematica** (version in the table) — only needed for reading Litematica selections and the "Area Analysis" linkage; on 1.20.1–1.20.6 the mod loads fine without it.  
All 15 builds are attached to the [v2.5.9 all-versions release](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9) (one page, every version visible); the Releases page also has 9 version-specific releases (10 total, all on page 1).

| Minecraft | Required MaLiLib | Fabric API (tested) | Litematica (optional) | Java | Download |
|---|---|---|---|---|---|
| 1.20 – 1.20.1 | 0.16.4-alpha.1 | 0.92.13+1.20.1 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.1.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.1.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.2 | 0.17.1-alpha.1 | 0.91.6+1.20.2 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.2.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.3 – 1.20.4 | 0.18.4-alpha.2 | 0.97.3+1.20.4 | — (no sakura build) | 17+ | [**custom-block-highlight-2.5.9-mc1.20.4.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.4.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.20.5 – 1.20.6 | 0.19.2 | 0.100.8+1.20.6 | 0.18.3 | 21+ | [**custom-block-highlight-2.5.9-mc1.20.6.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.20.6.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21 – 1.21.1 | 0.21.10 | 0.102.0+1.21 | 0.19.61 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.21.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21.2 – 1.21.3 | 0.22.8 | 0.114.1+1.21.3 | 0.20.9 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.3.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.20-1.21.3/custom-block-highlight-2.5.9-mc1.21.3.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) |
| 1.21.4 | 0.23.5 | 0.119.4+1.21.4 | 0.21.7 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.4.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.4/custom-block-highlight-2.5.9-mc1.21.4.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.4) |
| 1.21.5 | 0.24.3 | 0.128.2+1.21.5 | 0.22.5 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.5.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.5/custom-block-highlight-2.5.9-mc1.21.5.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.5) |
| 1.21.6 – 1.21.8 | 0.25.7 | 0.136.1+1.21.8 | 0.23.7 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.8.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.8/custom-block-highlight-2.5.9-mc1.21.8.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.8) |
| 1.21.9 – 1.21.10 | 0.26.8 | 0.138.4+1.21.10 | 0.24.9 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.10.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.10/custom-block-highlight-2.5.9-mc1.21.10.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.10) |
| 1.21.11 | 0.27.20 | 0.141.7+1.21.11 | 0.26.16 | 21+ | [**custom-block-highlight-2.5.9-mc1.21.11.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc1.21.11/custom-block-highlight-2.5.9-mc1.21.11.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.11) |
| 26.1 – 26.1.2 | 0.28.13 | 0.155.5+26.1.2 | 0.27.15 | 25+ | [**custom-block-highlight-2.5.9-mc26.1.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.1.2/custom-block-highlight-2.5.9-mc26.1.2.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.1.2) |
| 26.2 | 0.29.7 | 0.161.2+26.2 | 0.28.9 | 25+ | [**custom-block-highlight-2.5.9-mc26.2.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.2-26.3/custom-block-highlight-2.5.9-mc26.2.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) |
| 26.3 | 0.30.3 | 0.170.0+26.3 | 0.29.2 | 25+ | [**custom-block-highlight-2.5.9-mc26.3.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.2-26.3/custom-block-highlight-2.5.9-mc26.3.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) |
| 26.4 – 26.4.1 (latest) | 0.31.1 | 0.170.0+26.4.1 | 0.30.2 | 25+ | [**custom-block-highlight-2.5.9-mc26.4.1.jar**](https://github.com/nobody08243/custom-block-highlight/releases/download/v2.5.9-mc26.4.1/custom-block-highlight-2.5.9-mc26.4.1.jar) · [release notes](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.4.1) |

> **26.4.2 does not exist**: as of 2026-12-20 the latest release in the 26.4 line is **26.4.1** (Mojang's version manifest has no 26.4.2). Use the `mc26.4.1` build for 26.4 and 26.4.1.
> Patches in the same row share one build: e.g. `mc1.21.8` works on 1.21.6, 1.21.7 and 1.21.8. `mc1.20.1` works on 1.20 and 1.20.1.

---

## Quick start

1. Install **Fabric Loader**, **Fabric API**, **MaLiLib** (and optionally Litematica / Mod Menu) for your Minecraft version.
2. Put the matching `custom-block-highlight-2.5.9-mc<version>.jar` into `.minecraft/mods/`.
3. Launch the game → press `F10` to open the config → add target blocks (or use the block picker) → press `F9` (or toggle `enabled`) to start highlighting. First install is **off by default**.

---

## Live validation: per-tick re-check of highlighted blocks

> **A small but very useful design:** after blocks are highlighted, the mod keeps checking the **currently highlighted positions** and removes boxes whose block has been broken or replaced — you do not need to rescan the whole area.

- Every `validateIntervalTicks` ticks (default **10 ticks = 0.5 s**, range **1–100 ticks**; set it to **1 tick** if you want a strict every-tick check), the scanner re-checks the highlighted positions and drops boxes that no longer match.
- It only validates the highlighted set, not the whole selection; this keeps the update lightweight while making broken/replaced blocks disappear almost immediately.
- In **Large selection mode**, validation is skipped while the scan queue is still being processed and starts automatically once the queue is empty, so huge scans are not slowed down by per-block checks.
- “Recorded” counts only decrease when the player's own dig/place action is confirmed by this validation.

---

## What it does and how it works

### 1. Three ways to decide what to scan

| Source | How it is implemented | Effect |
|---|---|---|
| **Litematica selection** | `SelectionSource` / `LitematicaLink` reads the current Litematica selection corners through Litematica's public API (with reflection fallback so the mod still loads without Litematica). The selection's min/max corners form the scan box. | Scans only the selected area. If Litematica is missing, there is no selection, or the two corners are incomplete, a message is shown and nothing is scanned. |
| **Around the player** | A cube centered on the player with adjustable radius (`playerScanRadius`, 8–384 blocks). Litematica selection is ignored. | Useful when you have no schematic/selection and just want to see nearby target blocks. Only loaded chunks are visited. |
| **Litematica "Area Analysis" linkage** | Hooks into Litematica's material list (`GuiMaterialList` / `MaterialListEntry` public classes) for left-click multi-selection. For selected block entries, `RegionFileSearch` reads the world's Anvil region files (`.mca`, NBT chunk sections + block palettes) and decodes the block coordinates directly. Linked blocks are also added to the target block list; changing the Litematica selection clears old linked entries. | You can click e.g. "ancient debris" in Litematica's material list and immediately see every matching block position in the region, even through walls, with coordinates listed in the HUD. |

### 2. Scan engine and large-selection optimization

- **Chunk-based scanning**: work is split per chunk/section; unloaded chunks are skipped until they load; chunk-section culling avoids visiting empty sections; `incrementalScan` keeps a cache of already-checked positions so only new positions are inspected.
- **Per-tick budget**: `scanSpeed` (1–20) scales the number of blocks and time budget per tick (`SCAN_DEADLINE_NS_BASE` + speed multiplier, `SCAN_BASE_BUDGET` + speed multiplier), keeping the client responsive.
- **Validation interval**: after scanning, already-highlighted positions are re-checked every `validateIntervalTicks` ticks (default 10 ticks = 0.5 s, range 1–100; 20 ticks = 1 s). This is much lighter than checking every tick, and a broken/replaced block disappears within one interval.
- **Large selection mode** (config `largeSelectionMode`, default **off**, only affects Litematica selection mode, experimental):
  - **Persistent chunk queue**: builds a pending set of chunk keys for the selection once (`largePending`) instead of rebuilding a player-centered window every 8 blocks. Chunks that are not loaded stay in the queue and are processed when you get close and they load.
  - **Per-chunk hit lists**: matches are stored per chunk (`largeChunkHits`), so rendering/publishing can pick only nearby hits instead of iterating/sorting the whole `found` list every tick.
  - **No validation during the scan**: while the queue is still being processed, periodic validation is skipped; once the queue is empty (status "done"), validation runs every `validateIntervalTicks`. This removes the main source of stutter on huge world-eater perimeters.
  - **Full hit counting**: `found` and "recorded" count all matches; `maxHits` only limits how many entries are published/rendered, so the HUD count is not silently capped by the display limit.
  - **Nearby publishing**: only hits within a small render radius around the player are published to the renderer; the top-right panel shows the nearest unscanned chunk coordinates from the persistent queue.
  - **Best for**: world-eater (世吞) perimeter clearing operations with very large Litematica selections. Turn it off if you need immediate validation while scanning.
- **Target removal optimization**: removing a target block with the looking-block hotkey clears only that block's hits/recorded entries (`removalOnly`) instead of rescanning the whole selection.
- **World/dimension change reset**: the scanner tracks the level instance and dimension; switching dimension, changing world, or returning to the title clears old progress automatically so stale coordinates from another world never linger.

### 3. Rendering pipeline (through walls, Iris/Sodium friendly)

- **MaLiLib `RenderContext` world-last path**: same rendering path Litematica/MiniHUD use for overlay boxes; this is why it works alongside Sodium and Iris shader packs.
- **Geometry**: each highlighted block is drawn as batched quads: a translucent fill cube plus a 12-edge outline built from thin quads (not GL line primitives), so outline thickness is consistent across versions and driver line-width limits do not apply.
- **Per-block colors**: each target block has its own ARGB color; 20 preset colors cycle when adding blocks; a new block's default color is chosen so it differs from the previous block's color (after 20 types it continues cycling).
- **Highlight style** (separate screen): `BOTH` (fill + outline), `OUTLINE` only, or `FILL` only; fill opacity 0–100%; outline width 1–4 (scaled into thin-box thickness). Near blocks are slightly expanded to avoid near-plane clipping.
- **Show-highlight toggle**: `showHighlight` (hotkey optional, default unbound) only stops drawing boxes. Scanning, validation, recorded counts and HUD keep running, so turning it back on restores highlights immediately without a rescan. The master `enabled` switch still stops everything and clears progress.
- **Robustness**: outline rendering is isolated from fill rendering with its own error guard, so a driver/pipeline failure in outline drawing does not blank the fill boxes.

### 4. HUD and top-right information

- **Bottom-right HUD**: first line `透视 N | range · status` (e.g. scanning / done / reading), followed by up to 8 lines of `block name x,y,z`. Names can be shown as IDs or localized names (`hudNameMode`).
- **Recorded line**: green `已记录: N` is shown **only in Litematica selection mode**. It counts matches that were found and confirmed; it decreases only when the player breaks/places a block and validation confirms it.
- **Top-right unscanned chunks panel**: shown **only in Litematica selection mode**. Title shows remaining unscanned chunk count; below it up to 3 nearest unscanned positions are listed as `chunk (cx, cz) → block (bx, bz)`, similar to Litematica's info HUD. In large-selection mode this count comes directly from the persistent queue. The panel is capped to a few lines so it does not block the view.
- **`showHud` controls both** the bottom-right HUD and the top-right panel: turning HUD off hides both, but scanning continues; turning it back on restores them immediately.
- **No fake progress**: the HUD no longer shows unreliable percentages or duplicated hit counts.

### 5. Separate settings screens (main config stays clean)

The main MaLiLib config screen keeps only three shortcut buttons below the option list (so they do not cover the MaLiLib title/search bar):

- **Target blocks · colors · delete** (`BlockPickerScreen`): search, grid click, manual block ID, add blast-proof, clear, remove/recolor; also toggles for waterlogged/liquid scanning.
- **Highlight settings** (`HighlightSettingsScreen`): style, fill opacity, outline width, live preview.
- **Render range** (`RenderRangeScreen`): choose axis **X / Y / Z**; mode **All / Single layer / Range / Below layer / Above layer**; layer/min/max input with ± buttons; **Set here**; **Follow player**; range hotkeys for moving top/bottom layer; 4 bindable hotkeys (mode next, layer up, layer down, set here). This is a **display filter only**: it filters world boxes and HUD entries without changing scan results or recorded counts, and applies immediately.

### 6. Target blocks, liquids, colors

- **Block picker**: searchable grid and manual ID input; add/remove/recolor; "add blast-proof" helper; clear all.
- **Looking-block hotkey** (`addLookingBlock`, default unbound): **toggle** — if the block you are looking at is not in the list, it is added and a scan is triggered; if it is already in the list, it is removed and only that block's hits/recorded entries are cleaned up (no full rescan).
- **Waterlogged detection** (`scanWaterlogged`): also highlights blocks currently waterlogged.
- **Water / Lava scan** (`waterScan` / `lavaScan`): `Off` / `Source only` (fluid level 0) / `Source + flowing`. Implemented by checking fluid state at candidate positions during scanning.
- **Display limits**: `maxHits` (1–800) limits published/displayed hits; `maxDistance` (0–2048, 0 = unlimited) limits displayed distance.

### 7. Player edit detection ("recorded" semantics)

- On all builds there is a small **client-side read-only Mixin**:
  - Yarn builds (1.20.1–1.21.10): `ClientPlayerInteractionManagerMixin` injects at `breakBlock`, `interactBlock`, `interactItem` heads.
  - 1.21.11 / 26.x builds: `MultiPlayerGameModeMixin` injects at `destroyBlock`, `useItemOn`, `useItem` heads.
- It calls `BlockScanner.onPlayerEdit(pos)` for the targeted block (and the adjacent block for item use), which records a short-lived player-edit entry (100 ticks). When validation confirms the block changed, "recorded" is decremented by 1. It never modifies game behavior or sends packets.

### 8. Compatibility and safety

- **Client-only, read-only**: no blocks/items/packets registered, no world writes; region files are only read; the only file written is this mod's own config.
- **No gameplay changes**: the Mixin only observes the player's own dig/place actions; all other logic is local rendering/HUD.
- **Sodium / Sodium Extra**: separate small render pass; does not hook chunk rendering.
- **Iris / Oculus shaders**: uses MaLiLib `RenderContext` + world-last renderer, the same path as Litematica/MiniHUD; shader packs have not been exhaustively tested by the author, so report issues with screenshots/logs.
- **Litematica**: selection and material-list linkage are optional; the mod loads and works without Litematica (selection mode then needs a selection to exist, of course).
- **MaLiLib**: provides the config screen and config persistence.
- **Server rules**: this is a visual overlay mod. Some servers treat any see-through/X-ray-like overlay as prohibited; check the rules before using it on a server.

---

## Installation

1. Install Fabric Loader (≥ 0.15.0 for 1.20.x, ≥ 0.18.0 for 1.21+), **Fabric API** and **MaLiLib** (see the table above).
2. Optional: **Mod Menu** — adds a "Config" button in the mod list; without it you can still open the config with `F10` by default.
3. Optional: **Litematica** — needed for reading selections and the Area Analysis linkage.
4. Download the matching jar from the table above (or [Releases](https://github.com/nobody08243/custom-block-highlight/releases)) and put it into `mods/`.

> Java: 1.20.x needs Java 17+, 1.21.x needs Java 21+, 26.x needs Java 25+. Client-side only; not needed on servers.

## Keybinds (defaults: toggle `F9`, open config `F10`; others unbound)

| Option | Default | Action |
|---|---|---|
| `enabled` | `F9` | Master toggle. **Off by default on first install**; turning it off stops scanning/rendering and clears progress |
| `openGui` | `F10` | Open this mod's config screen |
| `addLookingBlock` | unbound | Toggle the block you are looking at in/out of the target list |
| `resetScan` | unbound | Clear scan cache and force a fresh scan |
| `showHighlight` | unbound | Toggle only the world highlight boxes (does not clear scan progress) |
| `rangeModeNext` | unbound | Cycle render-range mode (All / Single / Range / Below / Above) |
| `rangeLayerUp` | unbound | Move the render-range layer up (or the high boundary when in Range mode) |
| `rangeLayerDown` | unbound | Move the render-range layer down (or the low boundary when in Range mode) |
| `rangeSetHere` | unbound | Set the render-range layer/range to the player's current coordinate |

## Configuration reference (all 34 options)

### General / scanning

| Option | Default | Description |
|---|---|---|
| `enabled` | off (`F9`) | Master switch; off = stop scanning/rendering and clear progress |
| `scanMode` | Around player | `Selection` (Litematica selection) / `Around player` |
| `playerScanRadius` | 32 | 8–384 blocks cube radius for Around player mode |
| `blockIds` | empty | Target block list (managed by the block picker; stored as IDs) |
| `maxHits` | 48 | 1–800; maximum published/displayed hits (does not limit internal found count in large-selection mode) |
| `maxDistance` | 64 | 0–2048; 0 = unlimited display distance |
| `incrementalScan` | on | Cache already-checked positions; scan only new areas |
| `largeSelectionMode` | off | Experimental huge-selection mode: persistent chunk queue, no validation during scan, full counting, nearby publishing |
| `scanWaterlogged` | off | Also detect waterlogged blocks |
| `showHud` | on | Show bottom-right HUD and top-right unscanned panel |
| `showHighlight` | on | Draw world highlight boxes (toggleable by hotkey; does not clear progress) |
| `hudNameMode` | ID | `ID` (`minecraft:diamond_ore`) / localized name |
| `waterScan` | off | Water detection: Off / Source only / Source + flowing |
| `lavaScan` | off | Lava detection: Off / Source only / Source + flowing |
| `scanSpeed` | 8 | 1–20; per-tick scan block/time budget |
| `validateIntervalTicks` | 10 | 1–100 ticks; validation interval (20 ticks = 1 second); large-selection mode validates only after scan completes |
| `highlightColor` | `#59F2FF59` | Default color for new target blocks (per-block override in picker) |

### Highlight style (separate "Highlight settings" screen)

| Option | Default | Description |
|---|---|---|
| `highlightStyle` | BOTH | `BOTH` (fill + outline) / `OUTLINE` / `FILL` |
| `highlightFillOpacity` | 100 | 0–100%; fill opacity multiplier |
| `highlightOutlineWidth` | 1 | 1–4; outline thickness |

### Render range (separate "Render range" screen; display filter only)

| Option | Default | Description |
|---|---|---|
| `rangeMode` | All | `All` / `Single` / `Range` / `Below` / `Above` |
| `rangeAxis` | Y | Filter axis: `X` / `Y` / `Z` |
| `rangeLayer` | 64 | Layer coordinate for Single/Below/Above |
| `rangeMin` | -64 | Low coordinate for Range mode |
| `rangeMax` | 320 | High coordinate for Range mode |
| `rangeFollowPlayer` | off | Follow the player's coordinate on the selected axis |
| `rangeHotkeyHigh` | off | When on, layer-up/down hotkeys move the high boundary in Range mode; otherwise they move the low boundary |

### Hotkeys (all configurable in MaLiLib)

| Option | Default | Description |
|---|---|---|
| `openGui` | `F10` | Open config screen |
| `addLookingBlock` | unbound | Toggle looking block in target list |
| `resetScan` | unbound | Reset scan progress |
| `rangeModeNext` | unbound | Cycle render-range mode |
| `rangeLayerUp` | unbound | Move render-range layer/boundary up |
| `rangeLayerDown` | unbound | Move render-range layer/boundary down |
| `rangeSetHere` | unbound | Set render-range layer/range to current coordinate |

Internal scan tuning constants (budgets, cache caps, etc.) live in `ConfigDefaults.java`.

## Known limitations

- **Only 1.21.11 and 26.4.1 have been tested in a real game instance**; other builds are compile-verified only. Please report any runtime/UI/render issue with logs.
- **Large selection mode is experimental**; it trades immediate per-block validation during scanning for speed. Test on a copy/small area first.
- **Iris shader packs** have not been exhaustively tested; the render path is the same as Litematica/MiniHUD but visual differences may exist.
- **Area Analysis linkage** needs readable region files and a matching Litematica material-list entry; modded blocks without region data cannot be located this way.
- **One selection at a time**: Litematica selection mode reads the current selection; multiple overlapping selections are not merged.
- **26.3 / 26.4.1 cloud CI has no GL/Vulkan device**, so their GUI cannot be automatically smoke-tested there.

## Bug reports

Please report issues via GitHub Issues: <https://github.com/nobody08243/custom-block-highlight/issues>

Please include:
1. Minecraft version + the mod jar filename (e.g. `custom-block-highlight-2.5.9-mc1.21.11.jar`)
2. Fabric Loader / Fabric API / MaLiLib / Litematica (optional) / Mod Menu versions
3. What happened, steps to reproduce, expected behaviour
4. `logs/latest.log`, the crash report in `crash-reports/`, or screenshots

## Building from source

```bash
./gradlew build
# output: build/libs/custom-block-highlight-<version>.jar
```

Requires JDK 21+ (the Loom 1.19 Gradle daemon needs JDK 25+). See `PORTING.md` for porting to other MC versions.

---

## Appendix

### Tested environments

Only these two versions have been tested in a real game instance; all other builds are compile-verified only.

| Minecraft | Real-game tested | Fabric Loader | Fabric API | MaLiLib | Litematica | Java |
|---|---|---|---|---|---|---|
| 1.21.11 | ✅ yes | 0.20.1 | 0.141.7+1.21.11 | 0.27.20 | 0.26.16 | 21 |
| 26.4.1 | ✅ yes | 0.20.1 | 0.170.0+26.4.1 | 0.31.1 | 0.30.2 | 25 |

### Changelog / release history

- [v2.5.9 — all versions (15 jars)](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9)
- Version-specific releases: [1.20–1.21.3](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.20-1.21.3) · [1.21.4](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.4) · [1.21.5](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.5) · [1.21.8](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.8) · [1.21.10](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.10) · [1.21.11](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc1.21.11) · [26.1.2](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.1.2) · [26.2–26.3](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.2-26.3) · [26.4.1](https://github.com/nobody08243/custom-block-highlight/releases/tag/v2.5.9-mc26.4.1)
- **2.5.9 highlights**: Large selection mode (persistent chunk queue, no validation during scan, full hit counting, nearby publishing); per-tick/interval validation of highlighted blocks; separate Highlight settings and Render range screens; X/Y/Z render range filter; validation interval 1–100 ticks; 20-color cycling presets; toggle looking-block hotkey; dimension/world change reset; player-edit Mixin on all versions.

### Screenshots / GIF

> Screenshots will be added here. Suggested shots: highlighted blocks + bottom-right HUD, top-right unscanned-chunk panel, Highlight settings screen, Render range screen. (Game screenshots/GIF need to be captured in-game; place them in `docs/screenshots/`.)

### FAQ

- **No highlight / nothing happens** — Check that the mod is enabled (`enabled` / `F9`), the correct jar for your Minecraft version is in `mods/`, and Fabric API + MaLiLib are installed. First install is off by default.
- **Config button missing** — Mod Menu is optional; press `F10` by default to open the config screen.
- **Wrong version / crash at startup** — Use the exact build for your Minecraft version from the download table; 1.20.x needs Java 17+, 1.21.x needs Java 21+, 26.x needs Java 25+.
- **F9 / F10 conflict with another mod** — Rebind `enabled` / `openGui` in the MaLiLib config screen.
- **Why is there no “recorded” line or unscanned panel in Around-player mode?** — They are intentionally shown only in Litematica selection mode.
- **Why does validation not run while Large selection mode is scanning?** — Large selection mode skips validation during scanning to avoid stutter; validation starts automatically after the queue finishes (every `validateIntervalTicks`).
- **Iris / shader issue** — Rendering uses the same MaLiLib world-last path as Litematica/MiniHUD, but shader packs are not exhaustively tested; report with screenshots + `logs/latest.log`.
- **Where is the log?** — `.minecraft/logs/latest.log`; crash reports are in `.minecraft/crash-reports/`.
- **How to report a bug?** — Open an Issue here: <https://github.com/nobody08243/custom-block-highlight/issues> and include the information listed under Bug reports above.

## License

MIT
