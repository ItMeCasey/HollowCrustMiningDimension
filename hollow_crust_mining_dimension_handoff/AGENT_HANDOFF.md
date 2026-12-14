# The Hollow Crust — Agent Handoff & Implementation Specification

## 1. Core Concept & Dimension Architecture
- **Mod / Dimension Concept:** **The Hollow Crust** — a deep vertical mining dimension designed to avoid flat, passive quarry boxes by pairing vertical depth progression with environmental hazards, traversal gear, unique geological strata, and a datapack-driven ore system.
- **Vertical Height & Depth Bands:**
  - Modern Minecraft (`dimension_type` JSON) supports up to 4,064 blocks (`min_y: -2032` to `max_y: 2031` in multiples of 16), though **512 to 1,024 blocks** is recommended for balanced chunk-syncing and lighting performance.
  - Example 1,024-block depth layout across 4 primary depth bands:
    - **Y = 512 to 256 (Upper Shaft):** *Fractured Limestone* — darkness and sheer drops; *Surveyor's Rig* (amber headlamp), flare gun/flares, anchor rope.
    - **Y = 256 to 0 (Basalt Cut):** *Columnar Basalt* — thin air / dust hazard; *Basalt Respirator Kit* (replaceable filter cartridges).
    - **Y = 0 to -256 (Thermal Band):** *Thermal Gneiss* — heat hazard (slower mining/regen); *Thermal Insulated Suit* (coolant packs).
    - **Y = -256 to -512 (Abyssal Core):** *Core Obsidian / Slag* — crushing pressure hazard; *Abyssal Exoskeleton* (pressure cells / gauges).
- **Traversal & Industrial Mechanics:**
  - **Anchor Rope & Piton:** Shoot/anchor a piton to drop a climbable rope (up to 64 blocks) and reel back when right-clicked empty-handed.
  - **Auto-Scaffolding Tool & Grate Frame:** Deploys open-lattice cross-braced platforms/grates from inventory materials to build staging decks over shafts.
  - **Pulley Lift / Winch, Cable & Platform:** Hoist system with winch drum, vertical cable segments, and caution-trimmed elevator platform deck to haul cargo/entities up and down shafts.
  - **Surface Bulkhead / Portal Frame:** Industrial mine shaft bulkhead hatch entrance rather than a standard glowing portal rectangle.

## 2. Procedural Generation & Datapack Architecture
- **Build-Time / Code Generation:**
  - Generate repetitive recipes, blockstates, models, and loot tables procedurally via mod Datagen providers or build scripts from centralized definitions rather than hand-authoring hundreds of JSON files.
  - Universal stone block family per stratum: Raw Block, Cobbled/Rubble + Stairs/Slab/Wall, Cracked variant, Polished + Stairs/Slab/Wall, Bricks + Stairs/Slab/Wall, Chiseled block, Pillar/Column, Button, Pressure Plate, plus signature stratum blocks.
- **Runtime & Datapack-Driven Modded Ores:**
  - Expose datapack ore definitions (e.g., `data/<modid>/hollow_crust/ores/*.json`) specifying `ore_id`, `target_drop` (or tag fallback), `tint_hex`, `vein_mask`, `hardness_bonus`, `required_tool_tier`, and `spawns` (`stratum`, `min_y`, `max_y`, `weight`, `vein_size`, `yield_multiplier`).
  - Silently skip entries if a referenced mod target item is absent in the modpack.
  - Composite 16x16 stratum stone base textures with 16x16 greyscale ore-vein alpha masks tinted at runtime (`BakedModel` / dynamic sprite synthesis) so modded ores match each stone stratum without hand-authoring per-mod textures.

## 3. Visual Assets & Sprite Sheet Manifest
Inspect `assets/reference_sheets/` for the generated reference sheets in this workspace:
- **16x16 Stone Strata & Variants:** Raw stones (`Fractured Limestone`, `Columnar Basalt`, `Thermal Gneiss`, `Compressed Slag`, `Core Obsidian`), cobbled variants, brick variants, chiseled/engraved blocks, pillars/columns, and signature blocks (shingles, grating, emissive thermal cracks, slag mesh/catwalk, tiles).
- **16x16 Greyscale Ore-Vein Alpha Masks:** Nuggets, jagged streaks, crystalline shards, central cluster pocket, dusty flecks, and dense/rich seam.
- **32x32 Tiered Armor Sets & In-World Armor Sheets:** `Surveyor's Rig`, `Basalt Respirator Kit`, `Thermal Insulated Suit`, and `Abyssal Exoskeleton` (item icons plus front/side/UV armor sheets).
- **32x32 Traversal Tools, Consumables & HUD/UI Assets:** Anchor rope, knotted rope segment, scaffolding grate frame, pulley winch, elevator platform, shaft bulkhead hatch, flare gun & flare shell, clean/clogged filter cartridges, coolant pack, pressure tank, hammer, bulkhead key, depth gauge/compass, explosive charge, and vertical depth/hazard HUD gauges.

> **Note on Image Files:** Any image files currently in `assets/reference_sheets/` are included directly in the zip; if any visual sheet was not exported as a local file in this session, check the conversation image outputs or regenerate using the prompts in `spec/asset_prompts.json`.
