# Vibe Addons (to be named)

All-in-one Hypixel Skyblock client mod. Fabric, Minecraft Java 26.2, needs Fabric API.

## Build
`./gradlew build` (Java 25). Jar lands in `build/libs/`. Every push is also built by GitHub Actions (download the jar from the run's artifacts).

## Install
Download the jar from [`vibe addons/`](vibe%20addons/) into your `mods` folder (needs Fabric API). One jar has every module.

## Updates
The mod checks `vibe addons/version.json` on start and every 5-10 minutes. When a newer version is listed, a popup with an Update button shows in the bottom-right of menus (or run `/vibe update`).

To release: bump `version` in `gradle.properties` and push to `main`. The `release` workflow builds the jar, puts it in `vibe addons/` and updates `version.json`.

## Commands
- `/vibe` (or Right Shift) opens the menu: every module, grouped by category. Click a module for its settings, click its box to turn it on or off.
- `/vibe list` prints modules in chat. `/vibe toggle <id>` flips one. `/vibe update` checks for and installs updates.

## Features
| Feature | Category | What it does |
|---|---|---|
| Galaxy Hand (`galaxyhand`) | Cosmetic | Animated galaxy texture on your hand and held items. `/galaxy` for settings. |
| Tunnel Maps (`tunnelmaps`) | Mining | Glacite Tunnels navigation. Open your inventory in the tunnels to pick a destination, then follow the path. `/tunnelmaps` for settings. Port of SkyHanni's Tunnel Maps (Thunderblade73 and the SkyHanni contributors), LGPL-2.1: see `features/tunnelmaps/LICENSE-LGPL-2.1.txt`. |

Keybinds for all modules are in Controls > Vibe Addons.

## Layout
- `com.vibeaddons.core.ui` - `VibeScreen` (shared look for every settings screen), `VibeMenuScreen` (main menu), `Draw`.
- `com.vibeaddons.core.update` - self-updater.
- `com.vibeaddons.core` - feature system: `Feature`, `Category`, `FeatureManager`, `FeatureConfig` (on/off state in `config/vibeaddons/features.json`).
- `com.vibeaddons.features.<id>` - one package per feature.
- `com.vibeaddons.mixin.<id>` - that feature's mixins (listed in `vibeaddons.mixins.json`).

Adding a feature: make a `Feature` subclass in its own package, register it in `VibeAddons.onInitializeClient`, check `isEnabled()` in its hooks, and give it a settings screen that extends `VibeScreen`. It shows up in `/vibe` automatically.

## Standalone mods
`galaxy hand/` still holds the standalone Galaxy Hand jar for existing installs. Remove standalone Galaxy Hand or Tunnel Maps jars before installing Vibe Addons (Fabric refuses to load both). Their settings are imported automatically.
