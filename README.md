# Skyblock Client (to be named)

All-in-one Hypixel Skyblock client mod. Fabric, Minecraft Java 26.2, needs Fabric API.

## Build
`./gradlew build` (Java 25). Jar lands in `build/libs/`. Every push is also built by GitHub Actions (download the jar from the run's artifacts).

## Commands
- `/sbc` lists every feature and whether it's on. `/sbc toggle <id>` flips one.

## Features
| Feature | Category | What it does |
|---|---|---|
| Galaxy Hand (`galaxyhand`) | Cosmetic | Animated galaxy texture on your hand and held items. `/galaxy` for settings, keybinds in Controls > Skyblock Client. |

## Layout
- `com.skyblockclient.core` - feature system: `Feature`, `Category`, `FeatureManager`, `FeatureConfig` (on/off state in `config/skyblockclient/features.json`).
- `com.skyblockclient.features.<id>` - one package per feature.
- `com.skyblockclient.mixin.<id>` - that feature's mixins (listed in `skyblockclient.mixins.json`).

Adding a feature: make a `Feature` subclass in its own package, register it in `SkyblockClient.onInitializeClient`, and check `isEnabled()` in its hooks.

## Standalone Galaxy Hand
`galaxy hand/` still holds the standalone Galaxy Hand jar for existing installs. Don't run it alongside this mod (Fabric will refuse to load both). Settings from the standalone mod are imported automatically.
