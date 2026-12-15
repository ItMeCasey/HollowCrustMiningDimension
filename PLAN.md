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
- Unit tests: `gradlew test` in `neoforge-26.3`.
- Headless self test: `python scripts/server_check.py neoforge-26.3` (port 8776). Delete `neoforge-26.3/run/world` first.
  With every optional mod: set `HOLLOWCRUST_GRADLE_ARGS=-Pviewers=smwti,jade,jei,rei,architectury,cloth,bei`, and put the
  ModJS jar in `run/mods` for the scripting check.
- In a client, through `launch-isolated.ps1`, `runClient -PdevTools`: `HOLLOWCRUST_PLAY=1` plays every feature and logs
  `HOLLOWCRUST-CHECK PASS/FAIL`; `HOLLOWCRUST_SHOTS=1` rides the cage and photographs Top Camp.

## State (2026-12-14)
NeoForge 26.3 is feature complete. Forge 26.3 is not hooked up: its sources are shared but the loader class only registers
content, and it has not been built since the asset stage. The NeoForge build requires Barely Core 2026.12.3 (from the private Maven,
needs `IMC_MAVEN_USER` and `IMC_MAVEN_PASSWORD`) and draws its HUD icons from Core's glyph atlas.

Stratum ranges: limestone 256 to 512, basalt 0 to 256, gneiss -256 to 0, slag and core obsidian -512 to -256 (mixed, obsidian
dominant below -400).
