# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-15
Summary: Nine builds (26.3, 26.2, 26.1.2 and 1.21.1 on NeoForge and Forge, 1.20.1 on Forge) are tested on a server and in a client and require Barely Core 2026.12.3; the Ore Layers viewer plugins (BEI and JEI on every build, REI on NeoForge) load without errors, SMWTI plugins (every build) and Jade plugins (the four NeoForge builds) are in too, and release setup remains.
Spend: none

## Foundation
- [x] NeoForge 26.3 build, unit tests and headless self test (w:2)
- [x] Forge 26.3 build (w:2)

## Assets
- [x] Stone family textures, models, blockstates, loot, recipes, tags (w:4)
- [x] Traversal blocks, items, worn armor, ore mask and HUD art (w:3)
- [x] Art polish: repainted built blocks and worn armor, machine models and mod logo (w:2)
- [x] Cage ride and breathing sounds; not yet listened to in-game (w:2)

## Dimension (NeoForge 26.3)
- [x] Dimension, strata, caverns, shafts and the Maw (w:4)
- [x] Headframe cage ride to Top Camp and back (w:2)
- [x] Top Camp arrival cavern with clutter and atmosphere (w:3)

## Gameplay (NeoForge 26.3)
- [x] Lights dim with depth (w:2)
- [x] Screen gauges: depth, layer, air, heat, pressure and supplies (w:3)
- [x] Thin air, heat and pressure; the four gear sets, consumables and recipes (w:5)
- [x] Anchor rope, scaffolding tool, winch lift, flare gun, charge and hammer (w:5)
- [x] Datapack ores with tinted masks (w:5)

## Compatibility (NeoForge 26.3)
- [x] BEI, JEI and REI Ore Layers page, opened and checked in a NeoForge 26.3 client (w:3)
- [x] EMI: no 26.3 build exists (w:1)
- [x] SMWTI and Jade ore and winch lines, seen in a NeoForge 26.3 client (w:2)
- [x] ModJS global, run from a test script (w:4)
- [x] KubeJS helper and datapack JSON; no KubeJS build for 26.3 to try it on (w:2)

## Other versions
- [x] 26.2 NeoForge and Forge: 40-check server self test and 25-check client play test pass on both (w:3)
- [x] 26.1.2 NeoForge and Forge: 40-check server self test and 25-check client play test pass on both (w:3)
- [x] 1.21.1 NeoForge and Forge: 40-check server self test and 25-check client play test pass on both (w:5)
- [x] 1.20.1 Forge: 40-check server self test and 25-check client play test pass; no NeoForge 1.20.1 build, that version uses the Forge jar (w:4)

## Other loaders
- [x] Hook the gameplay into Forge 26.3 and check it: 40-check server self test and 25-check client play test pass (w:4)
- [~] Ore Layers viewer plugins on the other builds: BEI and JEI on all nine, REI on the four NeoForge builds; compiled, in the jars and loaded in a client on the NeoForge builds, no Ore Layers page opened, no viewer client run on Forge (w:3)
- [~] SMWTI plugins on every build and Jade plugins on the four NeoForge builds: compiled, in the jars, loaded in a client on NeoForge 26.2 and 1.21.1; the tooltip lines never looked at, no client run on Forge or NeoForge 26.1.2 (w:3)

## Release
- [x] Public GitHub repository, ItMeCasey/HollowCrustMiningDimension (w:1)
- [x] Barely Core 2026.12.3 dependency and glyph HUD, NeoForge 26.3 (w:2)
- [x] CI build and release workflows; all nine builds pass on GitHub; no release run yet (w:2)
- [x] Registration, creative tab, networking and key mapping on Barely Core; check_core_usage.py passes on all nine builds and runs in CI (w:5)
- [~] Branding and CurseForge page: icon, banners, description and listing made; the CurseForge project does not exist yet (w:2)
- [ ] Wiki (w:3)
