# Custom Block Highlight

Minecraft **1.20 – 26.4.1** Fabric client mod (multi-version builds): see-through highlight for chosen blocks inside a Litematica selection (or around the player when there is no selection), with a bottom-right HUD showing coordinates. Configured via MaLiLib.

**English** | [简体中文](README.zh-CN.md)

![cover](docs/cover.png)

Author: **nobody08243 & AI** · License: MIT · Client-only

> ## ⚠️ Testing status & bug reports
> - **Only Minecraft 1.21.11 and 26.4.1 have been tested in an actual game instance so far.** Other builds are compile-verified only (1.21.4 / 1.21.8 / 26.2 also passed the cloud headless-client startup smoke test; 26.3 / 26.4.1 cannot create a GL device in CI, so their GUI needs local testing).
> - Found a bug? Please file a **GitHub Issue**: <https://github.com/nobody08243/custom-block-highlight/issues>
> - Please include: Minecraft version, jar filename, Fabric API / MaLiLib / Litematica versions, steps to reproduce, and `logs/latest.log` or the crash report (screenshots welcome).


---

## Download (choose your Minecraft version)

Every file below is the **same mod version 2.5.9** with the same features; only the Minecraft version adapter differs.
Download the jar for your Minecraft version and drop it into `.minecraft/mods/`.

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

## Features

### Three selection sources
| Mode | Description |
|---|---|
| **Litematica selection** | When scan mode is "Selection", only the inside of the Litematica selection is scanned; if there is no selection or corners are incomplete it shows a message and scans nothing. |
| **Around the player** | When scan mode is "Around player", ignores the Litematica selection and scans a cube around the player with adjustable radius (8–384 blocks). |
| **Litematica Area Analysis linkage** | Left-click block entries in Litematica's material list (multi-select). The mod reads world region files to decode the coordinates, lists them in the bottom-right HUD and highlights them through walls; prompts are drawn on top of Litematica's GUI. Linked blocks are also added to the target block list (so they appear in the picker screen where you can recolor or delete them), and they are removed automatically when you re-select a different Litematica area. |

### See-through rendering
- Per-block colors (default translucent cyan, 10 preset colors cycling); boxes slightly expand when you are very close to avoid near-plane clipping.
- **Huge selections**: scans per-chunk inside a dynamic window around the player (loaded chunks only, nearest first, window follows the player as they move instead of sorting the whole selection); resumable; HUD shows simple status (scanning/done) without percentages.
- **Rendering path (Iris / Sodium compatible)**: uses MaLiLib's `RenderContext` in world-last stage, the same path as Litematica's own overlay boxes.
- Chunk-section culling, incremental scan cache, and a per-tick cell + time budget keep large scans smooth. With incremental scan on, highlighted blocks are validated every tick, so a broken/replaced block disappears immediately without rescanning the area.
- **When disabled** (master toggle off) the mod stops scanning, reads no region/selection files and renders nothing — zero background work. It is **off by default on first install**.

### Bottom-right HUD
- First line: `透视 count | status/progress`; up to 8 lines of `name  x,y,z` below.
- Block names can be shown as **ID** (`minecraft:diamond_ore`) or **localized name** (e.g. `Diamond Ore` / `钻石矿石`).

### Scan rules
- **Target block list**: block picker screen (search, grid click, manual ID, add blast-proof, clear, remove / recolor).
- **Waterlogged detection** (toggle in the block picker): also highlight blocks that are currently waterlogged.
- **Water / Lava scan** (config screen): `Off` / `Source only` (fluid level = 0) / `Source + flowing`.
- Max hits (1–800), max display distance (0–2048, 0 = unlimited).

---

## Installation

1. Install Fabric Loader (≥ 0.18.0), **Fabric API** and **MaLiLib** (tested with 0.27.20).
2. Optional: **Mod Menu** (模组菜单) — adds a "Config" button in the mod list; without it you can still open the config screen with `F10` by default.
3. Optional: **Litematica** (tested with 0.26.16) for reading selections and the Area Analysis linkage.
3. Download `custom-block-highlight-<version>.jar` from [Releases](https://github.com/nobody08243/custom-block-highlight/releases) and put it into `mods/`.

> Requires Java 21+. Client-side only; not needed on servers.

## Keybinds (default: toggle `F9`, open config `F10`; others unbound)

In the MaLiLib config screen (open via Mod Menu → Custom Block Highlight → Config, or press `F10` by default):

| Option | Action |
|---|---|
| `enabled` (default `F9`) | Master toggle (hotkey toggle supported). **Disabled by default on first install** |
| `openGui` (default `F10`) | Open this mod's config screen |
| `addLookingBlock` | Add the block you are looking at to the target list |
| `resetScan` | Clear scan cache and force a fresh scan |

## Configuration

| Option | Default | Description |
|---|---|---|
| `scanMode` | Around player | Selection / Around player |
| `playerScanRadius` | 32 | 8–384 |
| `maxHits` | 48 | 1–800 |
| `maxDistance` | 64 | 0–2048, 0 = unlimited |
| `incrementalScan` | on | Only inspect positions not yet checked |
| `showHud` | on | Show the bottom-right HUD |
| `hudNameMode` | ID | ID / localized name |
| `waterScan` | off | Off / source only / source + flowing |
| `lavaScan` | off | Off / source only / source + flowing |
| `scanSpeed` | 8 | 1–20 |
| `highlightColor` | #59F2FF59 | Default color (per-block overridable in the picker) |

Internal scan tuning (volume, budgets, etc.) lives in `ConfigDefaults.java`.

## Mod compatibility

- **No gameplay changes**: client-side, read-only; no blocks/items/packets registered, no world writes (region files are only read), only writes its own config file. On 1.21.11 only there is one client-side read-only Mixin that observes the player's own dig/place actions without changing gameplay; other builds have no Mixins.
- **Sodium / Sodium Extra**: uses its own small RenderPass independent of chunk rendering, coexists normally.
- **Iris / Oculus shaders**: rendering uses MaLiLib's `RenderContext` + world-last renderer, the exact same path Litematica / MiniHUD use, so it works with shaderpacks and Sodium.
- **Litematica**: selections read through its public API via reflection; Area Analysis linkage uses public `GuiMaterialList` / `MaterialListEntry` classes and is skipped automatically when Litematica is absent.
- **MaLiLib**: config screen provided by MaLiLib; saved automatically on exit.

## Bug reports

Please report issues via GitHub Issues: <https://github.com/nobody08243/custom-block-highlight/issues>

Please include:
1. Minecraft version + the mod jar filename (e.g. `custom-block-highlight-2.5.9-mc1.21.11.jar`)
2. Fabric Loader / Fabric API / MaLiLib / Litematica (optional) versions
3. What happened, steps to reproduce, expected behaviour
4. `logs/latest.log`, the crash report in `crash-reports/`, or screenshots

## Building from source

```bash
./gradlew build
# output: build/libs/custom-block-highlight-<version>.jar
```

Requires JDK 21+ (the Loom 1.19 Gradle daemon needs JDK 25+). See `PORTING.md` for porting to other MC versions.

## License

MIT
