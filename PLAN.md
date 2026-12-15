# Hollow Crust Mining Dimension

Mod id `hollowcrust`. Source design: `hollow_crust_mining_dimension_handoff/AGENT_HANDOFF.md`.

## Decisions (Casey, 2026-12-14)
- First targets: NeoForge and Forge 26.3.
- Barely Core is a required dependency.
- Now: all assets and the dimension. Gameplay wiring waits for Barely Core v2 to be complete.

## Layout
`common/` (names, assets, data), `version-26.3/` (Minecraft code), `<loader>-26.3/` (one Gradle build each).

## Regenerating
`python scripts/make_textures.py`, then `python scripts/make_data.py` (needs a built `neoforge-26.3` or a 26.3 jar as argument).

## Checks
`python scripts/server_check.py all` (ports 8776, 8777).

## Finishing NeoForge 26.3 (Casey, 2026-12-14, overnight: "complete this one loader and version completely with full tests")
Gameplay is wired now. Barely Core v2 is not published, so there is no Core dependency yet; the HUD is drawn with NeoForge.
Commit after each phase. Do not push, release or build other loaders without Casey.

1. Light dims with depth: mixin on the block light engine, block tag `hollowcrust:dims_with_depth`.
2. Screen HUD (art in `textures/gui/hud`): depth, layer badge, air, filter, heat, pressure, warnings; synced payload; replaces
   the air boss bar.
3. Hazards and gear: heat (gneiss; thermal suit and coolant packs), crushing pressure (below -256; abyssal suit and pressure
   cells), surveyor headlamp and fall protection, armor stats, recipes for every item and gear piece.
4. Tools: anchor rope (climbable, reels back), scaffolding tool, winch lift with cable and platform, flare gun and flares,
   mining hammer, explosive charge.
5. Datapack ores (`data/<ns>/hollow_crust/ores/*.json`): tinted mask per stratum, tool tier, hardness, yield, worldgen,
   silently skipped when the drop is absent.
6. Compatibility: recipe viewers (BEI, then JEI, REI, EMI where 26.3 has them), in-world info (SMWTI, Jade), ModJS first, then
   KubeJS.
7. Tests: unit tests, headless self test, client tour; wiki-free docs (README), PROJECT_STATUS.

Stratum ranges: limestone 256 to 512, basalt 0 to 256, gneiss -256 to 0, slag and core obsidian -512 to -256 (mixed, obsidian
dominant below -400).
