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

## Waiting for Barely Core v2
- Barely Core dependency; HUD (depth gauge, hazard meters; art is in `textures/gui/hud`).
- Hazards and the four gear sets, consumables, gear recipes and armor stats.
- Anchor rope and piton, scaffolding tool, winch lift, bulkhead portal into the dimension.
- Datapack ores with tinted masks (art is in `textures/block/ore_mask`).
- BEI, JEI, REI, EMI, SMWTI or Jade, ModJS, KubeJS.

Stratum ranges: limestone 256 to 512, basalt 0 to 256, gneiss -256 to 0, slag and core obsidian -512 to -256 (mixed, obsidian
dominant below -400).
