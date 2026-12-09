<img src="src/main/resources/assets/cleanmirror/icon.png" alt="CleanMirror icon" width="128" align="right">

# CleanMirror — Fabric 1.21.11

[![Build & Release](https://github.com/Eabusham2/CleanMirror/actions/workflows/build.yml/badge.svg)](https://github.com/Eabusham2/CleanMirror/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/Eabusham2/CleanMirror?label=download)](https://github.com/Eabusham2/CleanMirror/releases/latest)
![Minecraft 1.21.11](https://img.shields.io/badge/Minecraft-1.21.11-62B47A)
![Fabric](https://img.shields.io/badge/loader-Fabric-DBD0B4)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

A second Minecraft window that shows your game **without your mods on it**, for streaming a clean, vanilla-looking feed while you play with a full mod list.

**F6** opens/closes it. Point OBS's *Window Capture* at the window titled **Clean Feed**.

![Your window (top) with fake mod overlays vs. the clean window (bottom)](test-screenshots/03_redraw_screen.png)
<sub>Top: your window, with four fake mod overlays, a mod toast and a health-nametag mod. Bottom: the clean window, with only the whitelisted Simple Voice Chat slot (yellow) and plain vanilla names.</sub>

## Download

Grab **`cleanmirror-<version>.jar`** from the [**latest release**](https://github.com/Eabusham2/CleanMirror/releases/latest) and put it in `.minecraft/mods` with:

| Mod | Needed? |
|---|---|
| [Fabric API](https://modrinth.com/mod/fabric-api) | **yes** |
| [Mod Menu](https://modrinth.com/mod/modmenu) | for the settings screen |
| [Cloth Config](https://modrinth.com/mod/cloth-config) | for the settings screen |

---

## How it works

### The HUD: rebuilt, not filtered after the fact

In 1.21.11, Minecraft's `InGameHud.render()` draws the HUD one piece at a time. Clients like Meteor also **inject their own HUD into that method**. So the clean feed never calls it. CleanMirror rebuilds the same steps in the same order from the 1.21.11 source, and sends every piece through Fabric's named HUD layers:

```
minecraft:hotbar      vanilla        -> shown unless you untick it
voicechat:hud         Simple Voice Chat -> shown because "voicechat" is ticked
anything:else         any other mod  -> hidden until you tick it
```

Anything hooked onto `render()` itself never runs on the feed. A mod you install next month starts out hidden.

### The world: two modes

| | **REUSE** (default) | **REDRAW** |
|---|---|---|
| Cost | almost nothing (copies your finished world) | a second world render per clean frame |
| Mod HUD overlays | gone | gone |
| Nametag cleaning | applies to **both** windows | applies to the **stream only** (you keep health bars) |
| Freecam | shows on the feed | **feed stays at your body** |
| Own FOV / hide hand | no | yes |

The frame-rate limit is checked before any work, so skipped frames cost nothing. At 30 FPS, REDRAW pays for its extra render 30 times a second.

### Nametags

Health-bar mods change the **name text itself**, and many also force names onto every mob. CleanMirror lets everything run, then overwrites the result with what vanilla would show: the entity's real name (team colours kept), visible only where vanilla's own rules show it. Those rules are copied from the 1.21.11 source rather than called, so a mod that changes them can't change ours.

**Strict labels** (off by default) also skips anything mods add *while drawing* a label. It's off because that's also where Simple Voice Chat draws its speaker icon above heads.

### Freecam (REDRAW)

In 1.21.11 the camera is placed once per frame, then the world reads it. For the clean redraw, CleanMirror snapshots the camera, re-poses it the way vanilla would from your body, writing directly into its fields (freecam mods hook the camera's *methods*), draws, then restores everything. That includes what you're aiming at, so your clicks never depend on the clean view. F5 third-person and real spectating (spectator mode, following a mob) still mirror, because those are vanilla.

### F3 and the pie chart

F3 is drawn on the feed whenever you have it open, charts included. The clean pass runs inside its own profiler section, **`cleanmirror`**, so every vanilla slice of the pie chart (block entities included) reads exactly as it would without the mod, and the feed's cost appears as its own slice.

Every F3 key combo is vanilla's own and changes the game for both windows at once: F3+B hitboxes, F3+G chunk borders, F3+A reload chunks, F3+H advanced tooltips, F3+D clear chat, F3+T reload resources, F3+F6 debug options, F3+1/2/3 charts, F3+N/F4 game modes. Their messages go to chat, which the feed shows.

**F3 always on** (Vanilla HUD tab) keeps F3 on the clean window even while it's closed on yours. Nothing is copied: the clean window reads *your* F3 options as if F3 were open, so your F3+F6 settings, your chart toggles (F3+1 pie chart, F3+2 FPS/TPS, F3+3 ping) and the pie chart's selected slice are the same ones in both places. The data those charts need, which vanilla only collects while F3 is open, keeps being collected while the clean window shows it. Your own window draws exactly what it would without the setting.

To put charts on the stream without F3 on your screen: press F3+1 (pie chart), F3+2 (FPS/TPS) or F3+3 (ping). Vanilla opens F3 when you do that, so tap F3 once to close it on yours; the clean window keeps showing them.

---

## Keys

| Key | |
|---|---|
| **F6** | open / close the clean window |
| **F7** | list every HUD piece the game has drawn in chat, green = on the feed, grey = hidden |
| *(unbound)* | toggle **F3 always on** for the clean window; set it in Options → Controls → Key Binds |

Use F7 to find a piece's name, then tick or untick it in settings.

---

## Settings (Mod Menu → CleanMirror → gear)

- **Mode**: REUSE / REDRAW, freecam-proofing, stream FOV, hide hand
- **Window**: title (what OBS shows), size, frame-rate limit, fit (letterbox / crop / stretch), borderless, always on top, vsync, open at startup
- **Nametags**: VANILLA / OFF / AS IS, team colours, strict labels
- **Vanilla HUD**: every vanilla HUD piece as its own checkbox, plus F3/charts and **F3 always on**
- **Mods**: fills itself in with every mod that has drawn on your HUD; plus exact-piece list and the nameless-callback switch
- **Menus & popups**: vanilla menus, mod menus, connection screens, toasts, mod toasts

Without Cloth Config, the gear shows a note instead of crashing; edit `config/cleanmirror.json` by hand. Changing window size or border re-creates the window immediately.

---

## Tips

- Use **REUSE** with shader packs.
- OBS doesn't need the clean window focused. Clicking it takes focus from the game, which pauses it if *Pause on Lost Focus* is on.
- Mods that change a vanilla HUD piece from the inside (AppleSkin's hunger preview in the food bar, for example) are part of that piece. Untick the piece to hide both.

CleanMirror is purely visual: it changes what is drawn, nothing else.

---

## Building

See **[BUILD.md](BUILD.md)**. Short version: Java 21, then `./gradlew build` (Windows: `gradlew.bat build`). The mod is `build/libs/cleanmirror-<version>.jar`.

Every push is built by GitHub Actions, and pushing a tag like `v1.0.1` publishes a release with the jar attached. `./gradlew runAutopilot` runs the automated in-game test.
