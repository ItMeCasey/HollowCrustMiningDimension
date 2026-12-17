# Hollow Crust Mining Dimension

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/kN5xyUfFwe)

A deep mining dimension of layered rock. Ride a mine cage down from a headframe into Top Camp, then work your way down through
fractured limestone, columnar basalt, thermal gneiss, compressed slag and core obsidian.

For Minecraft 26.3, 26.2, 26.1.2 and 1.21.1 on NeoForge and Forge, and 1.20.1 on Forge. Requires Barely Core. MIT licensed.

## Features

- A dimension 1,024 blocks tall, with caverns, sheer shafts and one great shaft under the arrival camp.
- Light sources burn weaker the deeper they are.
- Thin air, heat and crushing pressure, with four gear sets and their filters, coolant packs and pressure cells.
- Screen gauges for depth, layer, air, heat and pressure, in one window with no background that shows only inside the dimension. Press H to move it by dragging, turn it between vertical and horizontal, or put it back.
- Anchor ropes, a scaffolding tool, a winch lift, flares, explosive charges and a mining hammer.
- Datapack ores that grow in every layer's rock.
- Optional: BEI, JEI and REI ore pages, SMWTI and Jade info (BEI, JEI and REI on every build that has them; SMWTI on every build, Jade on NeoForge), ModJS and KubeJS scripting.

## Datapack ores

`data/<namespace>/hollow_crust/ores/<name>.json`:

```json
{
  "ore_id": "mekanism:osmium",
  "target_drop": "mekanism:raw_osmium",
  "target_drop_tag_fallback": "#c:raw_materials/osmium",
  "tint_hex": "#A9C8D9",
  "vein_mask": "metallic_streaks",
  "hardness_bonus": 1.5,
  "required_tool_tier": 2,
  "spawns": [
    { "stratum": "columnar_basalt", "min_y": 0, "max_y": 256, "weight": 18, "vein_size": 9, "yield_multiplier": 1.5 }
  ]
}
```

`vein_mask` is one of nuggets, metallic_streaks, crystalline_shards, central_cluster, dusty_flecks or rich_seam. Tool tiers are
0 wood, 1 stone, 2 iron, 3 diamond. An ore whose item does not exist is left out. Up to 32 ores.

Which lights dim is the block tag `hollowcrust:dims_with_depth`.

## Scripting

The `HollowCrust` global in ModJS (and `global.HollowCrust` in KubeJS):

| Call | Does |
|---|---|
| `layer(y)` | the layer's name at a height |
| `lightAt(level, y)` | how bright a light of that level burns there |
| `vitals(player)` | air, heat, pressure and the seconds left in filter, coolant and cell |
| `set(player, name, percent)` | sets `air`, `heat` or `pressure` |
| `ores()` | ids of the ores in play |
| `addOre(json)`, `removeOre(id)` | the same JSON as an ore file |
| `on(event, fn)` | `arrive`, `return`, `filter`, `coolant`, `cell`, `hazard` |
