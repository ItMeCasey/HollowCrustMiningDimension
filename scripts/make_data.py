"""Writes every JSON file of the mod: blockstates, models, item definitions, equipment assets, language, loot tables,
recipes, tags and the Hollow Crust dimension. Textures come from make_textures.py.

Vanilla blockstates of stairs, slabs, walls, buttons and plates are copied from a Minecraft 26.3 jar and pointed at our
models. Pass the jar as the first argument, or set MC_JAR. Run again after changing a list; it overwrites what it writes.
"""
import glob
import json
import os
import shutil
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD = "hollowcrust"
RES = ROOT / "common" / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD
DATA = RES / "data" / MOD

CLASSIC = ["26.2", "26.1.2", "1.21.1", "1.20.1"]  # versions whose worldgen data is in the older format
STRATA = ["fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag", "core_obsidian"]
SIGNATURE = {  # block -> (stratum it is cut from, name)
    "carved_fossil": 0, "limestone_shingles": 0, "mortar_trim": 0,
    "hex_tile": 1, "basalt_grating": 1, "reinforced_shaft_lining": 1,
    "gneiss_vent": 2, "copper_inlaid_gneiss": 2, "heat_shielded_gneiss_bricks": 2,
    "riveted_plating": 3, "caution_trim": 3, "catwalk_mesh": 3,
    "fissured_glass": 4, "void_polished_tiles": 4,
}
CORE_PILLAR = "reinforced_core_pillar"
ARMOR = {"surveyor": ["helmet", "harness", "trousers", "boots"], "respirator": ["mask", "coat", "trousers", "boots"],
         "thermal": ["hood", "jacket", "trousers", "boots"], "abyssal": ["helm", "frame", "greaves", "boots"]}
ARMOR_NAMES = {"surveyor": "Surveyor's", "respirator": "Basalt Respirator", "thermal": "Thermal Insulated", "abyssal": "Abyssal Exoskeleton"}
TOOLS = ["flare_gun", "flare_shell", "cable_spool", "scaffolding_tool", "clean_filter", "clogged_filter", "coolant_pack",
         "pressure_tank", "mining_hammer", "bulkhead_key", "depth_gauge", "explosive_charge", "pressure_cell"]
TRAVERSAL = ["anchor_rope", "winch_cable", "scaffold_grate", "pulley_winch", "elevator_platform", "bulkhead_hatch",
             "work_lamp", "steel_beam", "warning_sign", "camp_hatch", "flare", "planted_charge",
             "loose_rubble", "pebbles", "broken_planks", "loose_tools", "rope_coil", "supply_crate", "cable_drum", "ore_crate"]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def bases(s):
    return [f"cobbled_{s}", f"polished_{s}", f"{s}_bricks"]


def shapes(base):
    stem = base[:-1] if base.endswith("_bricks") else base
    return [f"{stem}_stairs", f"{stem}_slab", f"{stem}_wall"]


def tex(name):
    return f"{MOD}:block/{name}"


def ref(name):
    return f"{MOD}:block/{name}"


def title(name):
    return " ".join(w.capitalize() for w in name.split("_"))


# ---- models ---------------------------------------------------------------------------------------------------------

VANILLA = None


def vanilla_state(name, swaps):
    data = VANILLA.read(f"assets/minecraft/blockstates/{name}.json").decode()
    for old, new in swaps:
        data = data.replace(f'"minecraft:block/{old}"', f'"{new}"')
    return json.loads(data)


def model(name, data):
    write(ASSETS / "models" / "block" / f"{name}.json", data)


def state(name, data):
    write(ASSETS / "blockstates" / f"{name}.json", data)


def item(name, model_ref):
    write(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": model_ref}})


def cube(name, texture=None):
    model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": tex(texture or name)}})
    state(name, {"variants": {"": {"model": ref(name)}}})
    item(name, ref(name))


def pillar(name):
    textures = {"end": tex(f"{name}_top"), "side": tex(name)}
    model(name, {"parent": "minecraft:block/cube_column", "textures": textures})
    model(f"{name}_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": textures})
    state(name, vanilla_state("quartz_pillar", [("quartz_pillar_horizontal", ref(f"{name}_horizontal")),
                                                ("quartz_pillar", ref(name))]))
    item(name, ref(name))


def shaped_family(base):
    stairs, slab, wall = shapes(base)
    sides = {"bottom": tex(base), "side": tex(base), "top": tex(base)}
    for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        model(stairs + suffix, {"parent": f"minecraft:block/{parent}", "textures": sides})
    state(stairs, vanilla_state("stone_stairs", [("stone_stairs_inner", ref(stairs + "_inner")),
                                                 ("stone_stairs_outer", ref(stairs + "_outer")), ("stone_stairs", ref(stairs))]))
    item(stairs, ref(stairs))
    model(slab, {"parent": "minecraft:block/slab", "textures": sides})
    model(slab + "_top", {"parent": "minecraft:block/slab_top", "textures": sides})
    state(slab, {"variants": {"type=bottom": {"model": ref(slab)}, "type=top": {"model": ref(slab + "_top")},
                              "type=double": {"model": ref(base)}}})
    item(slab, ref(slab))
    for suffix, parent in (("_post", "template_wall_post"), ("_side", "template_wall_side"),
                           ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
        model(wall + suffix, {"parent": f"minecraft:block/{parent}", "textures": {"wall": tex(base)}})
    state(wall, vanilla_state("cobblestone_wall", [("cobblestone_wall_post", ref(wall + "_post")),
                                                   ("cobblestone_wall_side_tall", ref(wall + "_side_tall")),
                                                   ("cobblestone_wall_side", ref(wall + "_side"))]))
    item(wall, ref(wall + "_inventory"))


def button_and_plate(s):
    b, p = f"{s}_button", f"{s}_pressure_plate"
    for suffix, parent in (("", "button"), ("_pressed", "button_pressed"), ("_inventory", "button_inventory")):
        model(b + suffix, {"parent": f"minecraft:block/{parent}", "textures": {"texture": tex(s)}})
    state(b, vanilla_state("stone_button", [("stone_button_pressed", ref(b + "_pressed")), ("stone_button", ref(b))]))
    item(b, ref(b + "_inventory"))
    model(p, {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": tex(s)}})
    model(p + "_down", {"parent": "minecraft:block/pressure_plate_down", "textures": {"texture": tex(s)}})
    state(p, vanilla_state("stone_pressure_plate", [("stone_pressure_plate_down", ref(p + "_down")),
                                                    ("stone_pressure_plate", ref(p))]))
    item(p, ref(p))


def box(x0, y0, z0, x1, y1, z1, texture, faces=None):
    """A model element; UVs follow the element's size so nothing is stretched."""
    uv = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
          "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
          "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    out = {side: {"uv": uv[side], "texture": f"#{(faces or {}).get(side, texture)}"} for side in uv}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": out}


def custom(name, textures, elements, particle):
    model(name, {"parent": "minecraft:block/block", "textures": dict(textures, particle=particle), "elements": elements})


def traversal_models():
    custom("anchor_rope", {"rope": tex("anchor_rope")},
           [{"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": angle},
             "faces": {f: {"uv": [0.8, 0, 15.2, 16], "texture": "#rope"} for f in ("north", "south")}} for angle in (45, -45)],
           tex("anchor_rope"))
    state("anchor_rope", {"variants": {"": {"model": ref("anchor_rope")}}})
    item("anchor_rope", f"{MOD}:item/anchor_rope")

    custom("winch_cable", {"cable": tex("winch_cable")}, [box(7, 0, 7, 9, 16, 9, "cable")], tex("winch_cable"))
    state("winch_cable", {"variants": {"": {"model": ref("winch_cable")}}})

    cube("scaffold_grate")

    # A sheave wheel over the winding drum, carried between two cheek plates.
    wheel = []
    for angle in (0, 22.5, 45, -22.5):
        for x0, y0, x1, y1 in ((7.0, 5.5, 9.0, 16.0),):
            spoke = box(7, 6, 7, 9, 16, 9, "iron")
            spoke["rotation"] = {"origin": [8, 11, 8], "axis": "z", "angle": angle}
            wheel.append(spoke)
            cross = box(3, 10, 7, 13, 12, 9, "iron")
            cross["rotation"] = {"origin": [8, 11, 8], "axis": "z", "angle": angle}
            wheel.append(cross)
    custom("pulley_winch", {"iron": tex("winch_iron"), "drum": tex("winch_drum"), "beam": tex("steel_beam")},
           [box(1, 0, 3, 15, 2, 13, "beam"), box(1, 2, 4, 3, 12, 6, "beam"), box(13, 2, 4, 15, 12, 6, "beam"),
            box(1, 2, 10, 3, 12, 12, "beam"), box(13, 2, 10, 15, 12, 12, "beam"),
            box(3, 3, 5, 13, 8, 11, "drum"), box(2, 2, 4, 3, 9, 12, "iron"), box(13, 2, 4, 14, 9, 12, "iron"),
            box(3, 10, 7, 13, 12, 9, "iron"), box(6, 9, 6, 10, 13, 10, "iron")] + wheel, tex("winch_iron"))
    state("pulley_winch", {"variants": {"": {"model": ref("pulley_winch")}}})
    item("pulley_winch", ref("pulley_winch"))

    corners = [(x, z) for x in (0, 14) for z in (0, 14)]
    rails = [box(x, 4, z, x + 2, 16, z + 2, "beam") for x, z in corners]
    rails += [box(0, 13, 2, 1, 15, 14, "iron"), box(15, 13, 2, 16, 15, 14, "iron"),
              box(0, 8, 2, 1, 9, 14, "iron"), box(15, 8, 2, 16, 9, 14, "iron")]
    custom("elevator_platform", {"planks": tex("platform_planks"), "caution": tex("caution_stripes"), "iron": tex("winch_iron"),
                                 "beam": tex("steel_beam")},
           [box(0, 0, 0, 16, 4, 16, "caution", {"up": "planks", "down": "iron"})] + rails, tex("platform_planks"))
    state("elevator_platform", {"variants": {"": {"model": ref("elevator_platform")}}})
    item("elevator_platform", ref("elevator_platform"))

    # A full block, flush with the ground, with a raised rim, two hinges and a hand wheel on top.
    body = box(0, 0, 0, 16, 16, 16, "iron", {"up": "lid"})
    top = [box(0, 16, 0, 16, 17, 2, "trim"), box(0, 16, 14, 16, 17, 16, "trim"), box(0, 16, 2, 2, 17, 14, "trim"),
           box(14, 16, 2, 16, 17, 14, "trim"), box(3, 16, 1, 6, 18, 3, "iron"), box(10, 16, 1, 13, 18, 3, "iron"),
           box(7, 16, 7, 9, 18, 9, "iron"), box(4, 18, 4, 12, 19, 5, "wheel"), box(4, 18, 11, 12, 19, 12, "wheel"),
           box(4, 18, 5, 5, 19, 11, "wheel"), box(11, 18, 5, 12, 19, 11, "wheel"), box(5, 18, 7, 11, 19, 9, "wheel")]
    custom("bulkhead_hatch", {"lid": tex("bulkhead_hatch"), "iron": tex("winch_iron"), "trim": tex("caution_stripes"),
                              "wheel": tex("winch_drum")}, [body] + top, tex("winch_iron"))
    state("bulkhead_hatch", {"variants": {"": {"model": ref("bulkhead_hatch")}}})
    item("bulkhead_hatch", ref("bulkhead_hatch"))


def camp_models():
    custom("work_lamp", {"glass": tex("work_lamp"), "iron": tex("winch_iron")},
           [box(4, 0, 4, 12, 2, 12, "iron"), box(5, 2, 5, 11, 10, 11, "glass"), box(4, 10, 4, 12, 12, 12, "iron"),
            box(7, 12, 7, 9, 14, 9, "iron")], tex("work_lamp"))
    state("work_lamp", {"variants": {"": {"model": ref("work_lamp")}}})
    item("work_lamp", ref("work_lamp"))
    pillar("steel_beam")
    custom("warning_sign", {"sign": tex("warning_sign"), "iron": tex("winch_iron")},
           [box(7, 0, 7, 9, 5, 9, "iron"), box(2, 4, 7, 14, 16, 9, "iron", {"north": "sign", "south": "sign"})],
           tex("warning_sign"))
    state("warning_sign", {"variants": {"": {"model": ref("warning_sign")}}})
    item("warning_sign", ref("warning_sign"))
    state("camp_hatch", {"variants": {"": {"model": ref("bulkhead_hatch")}}})


def turned(name, *models):
    """A blockstate that picks one of the models at one of four turns per position, so no two patches look alike."""
    out = []
    for m in models:
        for y in (0, 90, 180, 270):
            out.append({"model": ref(m)} if y == 0 else {"model": ref(m), "y": y})
    state(name, {"variants": {"": out}})
    item(name, ref(models[0]))


def tilted(element, angle):
    element["rotation"] = {"origin": [8, 0, 8], "axis": "y", "angle": angle}
    return element


def clutter_models():
    wood = "minecraft:block/spruce_planks"
    log = "minecraft:block/stripped_spruce_log"
    rock = {"a": tex("cobbled_fractured_limestone"), "b": tex("fractured_limestone")}
    custom("loose_rubble", rock, [box(2, 0, 3, 7, 4, 8, "a"), tilted(box(8, 0, 6, 14, 6, 11, "b"), 22.5),
                                  box(5, 0, 10, 8, 3, 13, "a"), tilted(box(9, 0, 1, 12, 2, 4, "b"), -22.5),
                                  box(1, 0, 11, 3, 2, 13, "a")], rock["a"])
    custom("loose_rubble_2", rock, [tilted(box(4, 0, 4, 11, 5, 10, "a"), 45), box(10, 0, 10, 15, 3, 14, "b"),
                                    box(1, 0, 2, 4, 2, 5, "b"), tilted(box(11, 0, 2, 13, 2, 5, "a"), 22.5)], rock["a"])
    turned("loose_rubble", "loose_rubble", "loose_rubble_2")
    custom("pebbles", rock, [box(2, 0, 3, 4, 1, 5, "a"), box(9, 0, 2, 12, 2, 4, "b"), tilted(box(6, 0, 8, 8, 1, 10, "a"), 45),
                             box(12, 0, 11, 14, 1, 13, "a"), box(3, 0, 12, 6, 1, 14, "b"), box(13, 0, 6, 14, 1, 7, "b")], rock["a"])
    turned("pebbles", "pebbles")
    custom("broken_planks", {"w": wood}, [tilted(box(0, 0, 3, 14, 1, 6, "w"), 22.5), tilted(box(3, 1, 8, 16, 2, 11, "w"), -22.5),
                                          box(2, 0, 12, 9, 1, 14, "w")], wood)
    turned("broken_planks", "broken_planks")
    custom("loose_tools", {"w": log, "i": tex("winch_iron")},
           [tilted(box(2, 0, 7, 13, 1, 8, "w"), 22.5), tilted(box(12, 0, 4, 14, 1, 11, "i"), 22.5),
            tilted(box(3, 0, 11, 11, 1, 12, "w"), -22.5), tilted(box(1, 0, 10, 4, 1, 14, "i"), -22.5)], tex("winch_iron"))
    turned("loose_tools", "loose_tools")
    rope = tex("anchor_rope")
    custom("rope_coil", {"r": "minecraft:block/hay_block_side", "e": "minecraft:block/hay_block_top"},
           [box(3, 0, 3, 13, 2, 6, "r"), box(3, 0, 10, 13, 2, 13, "r"), box(3, 0, 6, 6, 2, 10, "r"), box(10, 0, 6, 13, 2, 10, "r"),
            box(4, 2, 4, 12, 4, 6, "r"), box(4, 2, 10, 12, 4, 12, "r"), box(4, 2, 6, 6, 4, 10, "r"), box(10, 2, 6, 12, 4, 10, "r"),
            tilted(box(9, 4, 7, 15, 5, 9, "e"), 22.5)], "minecraft:block/hay_block_side")
    turned("rope_coil", "rope_coil")
    custom("supply_crate", {"w": wood, "f": log},
           [box(3, 0, 3, 13, 10, 13, "w"), box(2, 0, 2, 4, 11, 4, "f"), box(12, 0, 2, 14, 11, 4, "f"),
            box(2, 0, 12, 4, 11, 14, "f"), box(12, 0, 12, 14, 11, 14, "f"), box(4, 10, 2, 12, 11, 4, "f"),
            box(4, 10, 12, 12, 11, 14, "f"), box(2, 10, 4, 4, 11, 12, "f"), box(12, 10, 4, 14, 11, 12, "f")], wood)
    turned("supply_crate", "supply_crate")
    custom("cable_drum", {"w": wood, "c": tex("winch_cable"), "i": tex("winch_iron")},
           [box(1, 0, 1, 15, 2, 15, "w"), box(4, 2, 4, 12, 11, 12, "c"), box(1, 11, 1, 15, 13, 15, "w"),
            box(7, 13, 7, 9, 14, 9, "i")], wood)
    turned("cable_drum", "cable_drum")
    custom("ore_crate", {"w": wood, "a": "minecraft:block/raw_iron_block", "b": "minecraft:block/raw_copper_block",
                         "r": tex("cobbled_fractured_limestone")},
           [box(1, 0, 2, 15, 1, 14, "w"), box(1, 1, 2, 15, 8, 3, "w"), box(1, 1, 13, 15, 8, 14, "w"),
            box(1, 1, 3, 2, 8, 13, "w"), box(14, 1, 3, 15, 8, 13, "w"), box(2, 1, 3, 14, 7, 13, "r"),
            tilted(box(3, 7, 4, 7, 10, 8, "a"), 22.5), box(8, 7, 7, 12, 11, 11, "b"), box(4, 7, 9, 7, 9, 12, "r"),
            tilted(box(10, 7, 3, 13, 9, 6, "a"), -22.5)], wood)
    turned("ore_crate", "ore_crate")


def tool_block_models():
    custom("flare", {"red": "minecraft:block/red_terracotta", "brass": "minecraft:block/copper_block",
                     "hot": "minecraft:block/shroomlight"},
           [box(4, 0, 7, 12, 2, 9, "red"), box(3, 0, 7, 4, 2, 9, "brass"), box(12, 0, 7, 13, 2, 9, "hot")],
           "minecraft:block/red_terracotta")
    state("flare", {"variants": {"": {"model": ref("flare")}}})
    custom("planted_charge", {"pack": "minecraft:block/red_terracotta", "iron": tex("winch_iron"), "fuse": "minecraft:block/shroomlight"},
           [box(3, 0, 3, 13, 8, 13, "pack"), box(2, 2, 2, 14, 3, 14, "iron"), box(2, 5, 2, 14, 6, 14, "iron"),
            box(7, 8, 7, 9, 10, 9, "iron"), box(7, 10, 7, 9, 11, 9, "fuse")], "minecraft:block/red_terracotta")
    state("planted_charge", {"variants": {"": {"model": ref("planted_charge")}}})


def item_models():
    names = [f"{s}_{p}" for s, parts in ARMOR.items() for p in parts] + TOOLS + ["anchor_rope"]
    for name in names:
        write(ASSETS / "models" / "item" / f"{name}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})
        item(name, f"{MOD}:item/{name}")
    for s in ARMOR:
        write(ASSETS / "equipment" / f"{s}.json", {"layers": {
            "humanoid": [{"texture": f"{MOD}:{s}"}], "humanoid_leggings": [{"texture": f"{MOD}:{s}"}]}})


def models():
    for s in STRATA:
        cube(s)
        for base in bases(s):
            cube(base)
            shaped_family(base)
        cube(f"cracked_{s}_bricks")
        cube(f"chiseled_{s}")
        pillar(f"{s}_pillar")
        button_and_plate(s)
    for name in SIGNATURE:
        cube(name)
    pillar(CORE_PILLAR)
    traversal_models()
    camp_models()
    clutter_models()
    tool_block_models()
    item_models()


# ---- language -------------------------------------------------------------------------------------------------------

def blocks():
    out = [f"{s}_ore" for s in STRATA]
    for s in STRATA:
        out.append(s)
        for base in bases(s):
            out.append(base)
            out += shapes(base)
        out += [f"cracked_{s}_bricks", f"chiseled_{s}", f"{s}_pillar", f"{s}_button", f"{s}_pressure_plate"]
    return out + list(SIGNATURE) + [CORE_PILLAR] + TRAVERSAL


def light_tag():
    lights = ["torch", "wall_torch", "soul_torch", "soul_wall_torch", "redstone_torch", "redstone_wall_torch", "copper_torch",
              "copper_wall_torch", "lantern", "soul_lantern", "#minecraft:lanterns", "campfire", "soul_campfire", "jack_o_lantern",
              "glowstone", "sea_lantern", "shroomlight", "end_rod", "ochre_froglight", "verdant_froglight",
              "pearlescent_froglight", "redstone_lamp", "#minecraft:candles"]
    values = [{"id": v if v.startswith("#") else f"minecraft:{v}", "required": False} for v in lights]
    values.append(f"{MOD}:work_lamp")
    write(DATA / "tags" / "block" / "dims_with_depth.json", {"values": values})


# id, drop, tag, color, mask, hardness, tier, [(stratum, min, max, veins per chunk, size, yield)]
ORES = [
    ("minecraft:coal", "minecraft:coal", "", "#2E2B29", "rich_seam", 0.5, 0,
     [("fractured_limestone", 256, 500, 16, 12, 1.0), ("columnar_basalt", 64, 256, 6, 10, 1.25)]),
    ("minecraft:copper", "minecraft:raw_copper", "#c:raw_materials/copper", "#E0734D", "metallic_streaks", 1.0, 1,
     [("fractured_limestone", 256, 420, 10, 8, 2.0), ("columnar_basalt", 0, 256, 8, 8, 3.0)]),
    ("minecraft:iron", "minecraft:raw_iron", "#c:raw_materials/iron", "#D8AF93", "nuggets", 1.0, 1,
     [("fractured_limestone", 256, 460, 12, 8, 1.0), ("columnar_basalt", 0, 256, 16, 9, 1.25), ("thermal_gneiss", -256, 0, 8, 7, 1.5)]),
    ("minecraft:gold", "minecraft:raw_gold", "#c:raw_materials/gold", "#FFD84A", "nuggets", 1.5, 2,
     [("columnar_basalt", 0, 200, 4, 7, 1.0), ("thermal_gneiss", -256, 0, 10, 8, 1.5)]),
    ("minecraft:redstone", "minecraft:redstone", "", "#E01E1E", "dusty_flecks", 1.0, 2,
     [("thermal_gneiss", -256, 0, 10, 8, 4.0), ("compressed_slag", -400, -256, 8, 8, 5.0)]),
    ("minecraft:lapis", "minecraft:lapis_lazuli", "", "#2A55C8", "central_cluster", 1.0, 1,
     [("columnar_basalt", 0, 160, 4, 7, 4.0), ("thermal_gneiss", -200, 0, 5, 7, 6.0)]),
    ("minecraft:diamond", "minecraft:diamond", "", "#5CE6DA", "crystalline_shards", 2.0, 2,
     [("thermal_gneiss", -256, -128, 2, 5, 1.0), ("compressed_slag", -400, -256, 4, 7, 1.0), ("core_obsidian", -512, -256, 6, 8, 1.25)]),
    ("minecraft:emerald", "minecraft:emerald", "", "#2FD86B", "crystalline_shards", 1.5, 2,
     [("columnar_basalt", 0, 256, 3, 3, 1.0), ("core_obsidian", -512, -256, 2, 4, 1.5)]),
    ("minecraft:quartz", "minecraft:quartz", "", "#EDE6DD", "central_cluster", 0.5, 0,
     [("thermal_gneiss", -256, 0, 8, 10, 2.0)]),
    ("minecraft:netherite", "minecraft:ancient_debris", "", "#8A5A4A", "central_cluster", 4.0, 3,
     [("core_obsidian", -512, -440, 1, 3, 1.0)]),
    ("mekanism:osmium", "mekanism:raw_osmium", "#c:raw_materials/osmium", "#A9C8D9", "metallic_streaks", 1.5, 2,
     [("columnar_basalt", 0, 256, 18, 9, 1.5)]),
    ("c:tin", "", "#c:raw_materials/tin", "#D5E6EC", "nuggets", 1.0, 1, [("fractured_limestone", 256, 420, 10, 8, 1.0), ("columnar_basalt", 0, 256, 8, 8, 1.5)]),
    ("c:lead", "", "#c:raw_materials/lead", "#6C7590", "metallic_streaks", 1.5, 2, [("thermal_gneiss", -256, 0, 8, 8, 1.25)]),
    ("c:silver", "", "#c:raw_materials/silver", "#E3F1F6", "nuggets", 1.5, 2, [("thermal_gneiss", -256, 0, 6, 7, 1.25)]),
    ("c:nickel", "", "#c:raw_materials/nickel", "#C9C79B", "dusty_flecks", 1.5, 2, [("columnar_basalt", 0, 192, 6, 7, 1.25)]),
    ("c:zinc", "", "#c:raw_materials/zinc", "#BFCFB4", "dusty_flecks", 1.0, 1, [("fractured_limestone", 256, 400, 8, 7, 1.0)]),
    ("c:aluminum", "", "#c:raw_materials/aluminum", "#E8D9C8", "rich_seam", 1.0, 1, [("columnar_basalt", 0, 256, 8, 8, 1.25)]),
    ("c:uranium", "", "#c:raw_materials/uranium", "#86E04A", "central_cluster", 2.0, 2, [("compressed_slag", -400, -256, 4, 5, 1.0)]),
]


def ores():
    out = DATA / "hollow_crust" / "ores"
    shutil.rmtree(out, ignore_errors=True)
    for ore_id, drop, tag, tint, mask, hardness, tier, spawns in ORES:
        data = {"ore_id": ore_id, "tint_hex": tint, "vein_mask": f"{MOD}:block/ore_mask/{mask}", "hardness_bonus": hardness,
                "required_tool_tier": tier,
                "spawns": [{"stratum": s, "min_y": a, "max_y": b, "weight": w, "vein_size": v, "yield_multiplier": y}
                           for s, a, b, w, v, y in spawns]}
        if drop:
            data["target_drop"] = drop
        if tag:
            data["target_drop_tag_fallback"] = tag
        write(out / f"{ore_id.replace(':', '_')}.json", data)
    masks = ["nuggets", "metallic_streaks", "crystalline_shards", "central_cluster", "dusty_flecks", "rich_seam"]
    for stratum in STRATA:
        name = f"{stratum}_ore"
        variants = {}
        for i, mask in enumerate(masks):
            cube_from = {"from": [0, 0, 0], "to": [16, 16, 16]}
            sides = ["north", "south", "east", "west", "up", "down"]
            for density in range(4):
                suffix = f"_d{density}" if density else ""
                model(f"{name}_{i}{suffix}", {"parent": "minecraft:block/block",
                                      "textures": {"rock": tex(stratum), "vein": tex(f"ore_mask/{mask}{suffix}"), "particle": tex(stratum)},
                                      "elements": [dict(cube_from, faces={f: {"texture": "#rock", "cullface": f} for f in sides}),
                                                   dict(cube_from, faces={f: {"texture": "#vein", "cullface": f, "tintindex": 0}
                                                                          for f in sides})]})
                variants[f"density={density},mask={i}"] = {"model": ref(f"{name}_{i}{suffix}")}
        state(name, {"variants": variants})
        item(name, ref(f"{name}_0"))
    write(DATA / "worldgen" / "feature" / "ores.json", {"type": f"{MOD}:datapack_ores", "config": {}})
    write(DATA / "worldgen" / "placed_feature" / "ores.json", {"feature": f"{MOD}:ores", "placement": []})


def language():
    lang = {f"itemGroup.{MOD}": "Hollow Crust", f"biome.{MOD}.hollow_crust": "Hollow Crust"}
    for sound, text in {"breathing.light": "Breathing", "breathing.heavy": "Heavy breathing", "breathing.ragged": "Gasping",
                        "breathing.choking": "Choking", "breathing.refill": "Filter clicks in", "cage.gate": "Cage gate bangs",
                        "cage.winch": "Winch runs", "cage.rattle": "Cage rattles", "cage.creak": "Cable creaks",
                        "cage.arrive": "Cage lands"}.items():
        lang[f"subtitles.{MOD}.{sound}"] = text
    lang[f"death.attack.{MOD}.suffocation"] = "%1$s ran out of air"
    lang[f"death.attack.{MOD}.heatstroke"] = "%1$s cooked in the deep"
    lang[f"death.attack.{MOD}.crushed"] = "%1$s was crushed by the depths"
    for layer in ("fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag", "core_obsidian"):
        lang[f"layer.{MOD}.{layer}"] = title(layer)
    lang[f"key.{MOD}.hud"] = "Move the gauges"
    lang[f"key.category.{MOD}.keys"] = "Hollow Crust"
    lang[f"key.categories.{MOD}"] = "Hollow Crust"
    lang[f"gui.{MOD}.hud"] = "Gauges"
    lang[f"gui.{MOD}.hud.turn"] = "Turn"
    lang[f"gui.{MOD}.hud.reset"] = "Reset"
    lang[f"gui.{MOD}.hud.done"] = "Done"
    for density, word in enumerate(("Rich", "Dense", "Packed"), start=1):
        lang[f"ore.{MOD}.density.{density}"] = f"{word} %s"
    lang[f"viewer.{MOD}.ore_layers"] = "Ore Layers"
    lang[f"viewer.{MOD}.depth"] = "%s: Y %s to %s"
    for tier, tool in enumerate(("Wooden", "Stone", "Iron", "Diamond")):
        lang[f"viewer.{MOD}.tool.{tier}"] = f"{tool} pickaxe"
    lang[f"info.{MOD}.cable"] = "Cable %s m"
    lang[f"config.jade.plugin_{MOD}.block"] = "Hollow Crust"
    for name in blocks():
        lang[f"block.{MOD}.{name}"] = title(name)
    lang[f"item.{MOD}.anchor_rope"] = "Anchor Rope"
    lang[f"block.{MOD}.bulkhead_hatch"] = "Shaft Bulkhead Hatch"
    for s, parts in ARMOR.items():
        for part in parts:
            lang[f"item.{MOD}.{s}_{part}"] = f"{ARMOR_NAMES[s]} {title(part)}"
    for name in TOOLS:
        lang[f"item.{MOD}.{name}"] = title(name)
    write(ASSETS / "lang" / "en_us.json", lang)


# ---- loot, recipes, tags --------------------------------------------------------------------------------------------

def loot():
    cobbled = {s: f"{MOD}:cobbled_{s}" for s in STRATA}
    for name in blocks():
        if name in ("camp_hatch", "flare", "planted_charge") or name.endswith("_ore"):
            continue
        entry = {"type": "minecraft:item", "name": f"{MOD}:{name}"}
        if name == "winch_cable":
            entry["name"] = f"{MOD}:cable_spool"
        if name.endswith("_slab"):
            entry["modifier"] = [{"type": "minecraft:set_count", "count": 2, "condition": {
                "type": "minecraft:match_block", "blocks": f"{MOD}:{name}", "state": {"type": "double"}}},
                {"type": "minecraft:explosion_decay"}]
        if name in STRATA:
            entry = {"type": "minecraft:alternatives", "children": [
                dict(entry, condition="minecraft:tool/can_silk_touch"),
                {"type": "minecraft:item", "name": cobbled[name], "condition": {"type": "minecraft:survives_explosion"}}]}
        pool = {"rolls": 1, "entries": [entry]}
        if name not in STRATA and not name.endswith("_slab"):
            pool["condition"] = {"type": "minecraft:survives_explosion"}
        write(DATA / "loot_table" / "blocks" / f"{name}.json",
              {"type": "minecraft:block", "pools": [pool], "random_sequence": f"{MOD}:blocks/{name}"})


def recipes():
    out = DATA / "recipe"
    shutil.rmtree(out, ignore_errors=True)

    def shaped(name, pattern, key, count=1):
        write(out / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
                                     "key": {k: f"{MOD}:{v}" for k, v in key.items()},
                                     "result": {"count": count, "id": f"{MOD}:{name}"}})

    def cut(result, source, count=1):
        write(out / f"{result}_from_{source}_stonecutting.json", {
            "type": "minecraft:stonecutting", "ingredient": f"{MOD}:{source}",
            "result": {"count": count, "id": f"{MOD}:{result}"}})

    def smelt(result, source):
        write(out / f"{result}_from_smelting.json", {
            "type": "minecraft:smelting", "category": "blocks", "cookingtime": 200, "experience": 0.1,
            "ingredient": f"{MOD}:{source}", "result": {"id": f"{MOD}:{result}"}})

    for s in STRATA:
        smelt(s, f"cobbled_{s}")
        smelt(f"cracked_{s}_bricks", f"{s}_bricks")
        shaped(f"polished_{s}", ["##", "##"], {"#": s}, 4)
        shaped(f"{s}_bricks", ["##", "##"], {"#": f"polished_{s}"}, 4)
        cut(f"polished_{s}", s)
        cut(f"{s}_bricks", s)
        for base in bases(s):
            stairs, slab, wall = shapes(base)
            shaped(stairs, ["#  ", "## ", "###"], {"#": base}, 4)
            shaped(slab, ["###"], {"#": base}, 6)
            shaped(wall, ["###", "###"], {"#": base}, 6)
            cut(stairs, base)
            cut(slab, base, 2)
            cut(wall, base)
        brick_slab = shapes(f"{s}_bricks")[1]
        shaped(f"chiseled_{s}", ["#", "#"], {"#": brick_slab})
        cut(f"chiseled_{s}", s)
        shaped(f"{s}_pillar", ["#", "#"], {"#": f"{s}_bricks"}, 2)
        cut(f"{s}_pillar", s)
        shaped(f"{s}_button", ["#"], {"#": s})
        shaped(f"{s}_pressure_plate", ["##"], {"#": s})
    for name, stratum in SIGNATURE.items():
        cut(name, STRATA[stratum])
    cut(CORE_PILLAR, STRATA[4])

    def craft(name, pattern, key, count=1):
        write(out / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                     "key": {k: f"minecraft:{v}" for k, v in key.items()},
                                     "result": {"count": count, "id": f"{MOD}:{name}"}})

    craft("steel_beam", ["I", "I", "I"], {"I": "iron_ingot"}, 8)
    craft("bulkhead_hatch", ["III", "ITI", "III"], {"I": "iron_ingot", "T": "iron_trapdoor"})
    craft("pulley_winch", ["I I", "ICI", "I I"], {"I": "iron_ingot", "C": "copper_ingot"})
    craft("bulkhead_key", ["GG", "GI", " I"], {"G": "gold_ingot", "I": "iron_ingot"})
    craft("work_lamp", [" I ", "ITI", " I "], {"I": "iron_nugget", "T": "torch"}, 2)
    craft("warning_sign", ["IY", " I"], {"I": "iron_ingot", "Y": "yellow_dye"})

    # Air: the mask, its filters and the tank.
    def shapeless(file, result, ingredients, count=1):
        write(out / f"{file}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients,
                                     "result": {"count": count, "id": f"{MOD}:{result}"}})

    craft("respirator_mask", ["LLL", "GIG", " L "], {"L": "leather", "G": "glass_pane", "I": "iron_ingot"})
    craft("pressure_tank", [" N ", "I I", "III"], {"N": "iron_nugget", "I": "iron_ingot"})
    shapeless("clean_filter", "clean_filter", ["minecraft:iron_nugget", "minecraft:charcoal", "minecraft:paper"], 2)
    shapeless("clean_filter_from_clogged", "clean_filter", [f"{MOD}:clogged_filter", "minecraft:charcoal", "minecraft:paper"])
    causes = ["suffocation", "heatstroke", "crushed"]
    for cause in causes:
        write(DATA / "damage_type" / f"{cause}.json", {"message_id": f"{MOD}.{cause}", "scaling": "never", "exhaustion": 0.0})
    write(RES / "data" / "minecraft" / "tags" / "damage_type" / "bypasses_armor.json", {"values": [f"{MOD}:{c}" for c in causes]})

    # Every piece of gear and every tool.
    def mc(*names):
        return {n[0].upper(): f"minecraft:{n}" for n in names}

    craft("surveyor_helmet", ["CTC", "C C"], {"C": "copper_ingot", "T": "torch"})
    craft("surveyor_harness", ["L L", "LIL", "LLL"], {"L": "leather", "I": "iron_ingot"})
    craft("surveyor_trousers", ["LLL", "L L", "I I"], {"L": "leather", "I": "iron_nugget"})
    craft("surveyor_boots", ["L L", "I I"], {"L": "leather", "I": "iron_ingot"})
    craft("respirator_coat", ["L L", "LWL", "LLL"], {"L": "leather", "W": "black_wool"})
    craft("respirator_trousers", ["LWL", "L L", "L L"], {"L": "leather", "W": "black_wool"})
    craft("respirator_boots", ["L L", "W W"], {"L": "leather", "W": "black_wool"})
    craft("thermal_hood", ["WCW", "CGC"], {"W": "white_wool", "C": "copper_ingot", "G": "glass_pane"})
    craft("thermal_jacket", ["C C", "WCW", "WWW"], {"W": "white_wool", "C": "copper_ingot"})
    craft("thermal_trousers", ["CWC", "W W", "W W"], {"W": "white_wool", "C": "copper_ingot"})
    craft("thermal_boots", ["W W", "C C"], {"W": "white_wool", "C": "copper_ingot"})
    craft("abyssal_helm", ["OIO", "IGI"], {"O": "obsidian", "I": "iron_block", "G": "glass"})
    craft("abyssal_frame", ["I I", "ODO", "III"], {"I": "iron_block", "O": "obsidian", "D": "diamond"})
    craft("abyssal_greaves", ["ODO", "I I", "I I"], {"I": "iron_block", "O": "obsidian", "D": "diamond"})
    craft("abyssal_boots", ["O O", "I I"], {"I": "iron_block", "O": "obsidian"})
    craft("coolant_pack", [" I ", "ISI", " I "], {"I": "iron_nugget", "S": "snowball"}, 2)
    craft("pressure_cell", ["IRI", "IGI", "IRI"], {"I": "iron_ingot", "R": "redstone", "G": "glass"}, 2)
    craft("anchor_rope", ["S", "S", "I"], {"S": "string", "I": "iron_ingot"}, 2)
    craft("cable_spool", ["III", "ISI", "III"], {"I": "iron_nugget", "S": "stick"}, 4)
    craft("scaffold_grate", ["III", "I I", "III"], {"I": "iron_nugget"}, 8)
    craft("scaffolding_tool", [" II", "RSI", "S  "], {"I": "iron_ingot", "R": "redstone", "S": "stick"})
    craft("flare_gun", ["III", " RI", " S "], {"I": "iron_ingot", "R": "red_dye", "S": "stick"})
    craft("flare_shell", ["P", "G", "C"], {"P": "paper", "G": "gunpowder", "C": "iron_nugget"}, 4)
    craft("mining_hammer", ["IBI", " S ", " S "], {"I": "iron_ingot", "B": "iron_block", "S": "stick"})
    craft("depth_gauge", [" C ", "CRC", " C "], {"C": "copper_ingot", "R": "redstone"})
    craft("explosive_charge", ["PGP", "GSG", "PGP"], {"P": "paper", "G": "gunpowder", "S": "sand"})
    craft("elevator_platform", ["YYY", "III"], {"Y": "yellow_dye", "I": "iron_ingot"})


def tags():
    def tag(path, values):
        write(RES / "data" / "minecraft" / "tags" / f"{path}.json", {"values": [f"{MOD}:{v}" for v in values]})

    everything = blocks()
    tag("block/mineable/pickaxe", [n for n in everything if n != "anchor_rope"])
    for kind in ("stairs", "slab", "wall"):
        plural = {"stairs": "stairs", "slab": "slabs", "wall": "walls"}[kind]
        names = [n for n in everything if n.endswith("_" + kind)]
        tag(f"block/{plural}", names)
        tag(f"item/{plural}", names)
    tag("block/stone_buttons", [f"{s}_button" for s in STRATA])
    tag("block/stone_pressure_plates", [f"{s}_pressure_plate" for s in STRATA])
    tag("block/climbable", ["anchor_rope"])


# ---- the dimension --------------------------------------------------------------------------------------------------

def noise(name, xz, y):
    return {"type": "minecraft:noise", "noise": f"{MOD}:{name}", "xz_scale": xz, "y_scale": y}


def add(left, right):
    return {"type": "minecraft:add", "left": left, "right": right}


def opening(threshold, source, sharpness):
    """Positive (rock) below the threshold of a noise, negative (air) above it."""
    return {"type": "minecraft:mul", "left": sharpness, "right": add(threshold, {"type": "minecraft:mul", "left": -1.0, "right": source})}


def band_rule(block):
    return {"type": "minecraft:block", "result_state": f"{MOD}:{block}"}


def when(condition, then):
    return {"type": "minecraft:condition", "if_true": condition, "then_run": then}


def above(y):
    return {"type": "minecraft:y_above", "add_stone_depth": False, "anchor": {"absolute": y}, "surface_depth_multiplier": 0}


def patches(threshold):
    return {"type": "minecraft:noise_threshold", "noise": f"{MOD}:strata", "min_threshold": threshold,
            "max_threshold": 1000.0}


def dimension():
    write(DATA / "dimension_type" / "hollow_crust.json", {
        "ambient_light": 0.0,
        "attributes": {
            "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "destroy_on_use": True},
            "minecraft:gameplay/straw_bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "destroy_on_use": True},
            "minecraft:gameplay/can_start_raid": False,
            "minecraft:gameplay/respawn_anchor_works": False,
            "minecraft:gameplay/sky_light_level": 0.0,
            "minecraft:visual/ambient_light_color": "#141210",
            "minecraft:visual/fog_start_distance": 4.0,
            "minecraft:visual/fog_end_distance": 96.0,
            "minecraft:visual/sky_light_factor": 0.0,
        },
        "cardinal_light": "default", "coordinate_scale": 1.0, "has_ceiling": True, "has_ender_dragon_fight": False,
        "has_fixed_time": True, "has_skylight": False, "height": 1024, "min_y": -512, "logical_height": 1024,
        "infiniburn": "#minecraft:infiniburn_overworld", "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": 7, "skybox": "none",
    })
    write(DATA / "dimension" / "hollow_crust.json", {
        "type": f"{MOD}:hollow_crust",
        "generator": {"type": "minecraft:noise", "settings": f"{MOD}:hollow_crust",
                      "biome_source": {"type": "minecraft:fixed", "biome": f"{MOD}:hollow_crust"}},
    })
    write(DATA / "worldgen" / "biome" / "hollow_crust.json", {
        "attributes": {
            # Dust hanging in the air, and the far off knocks and groans of the rock.
            "minecraft:visual/ambient_particles": [{"particle": {"type": "minecraft:white_ash"}, "probability": 0.004}],
            "minecraft:audio/ambient_sounds": {"mood": {"block_search_extent": 8, "offset": 2.0,
                                                        "sound": "minecraft:ambient.cave", "tick_delay": 4000}},
        },
        "carvers": [], "downfall": 0.0, "effects": {"water_color": "#3f76e4"},
        "features": [[f"{MOD}:ores"] if step == 6 else [] for step in range(11)], "has_precipitation": False, "temperature": 0.5,
    })
    for name, octave, count in (("caves", -6, 3), ("tunnels", -5, 2), ("shafts", -5, 2), ("strata", -5, 2)):
        write(DATA / "worldgen" / "noise" / f"{name}.json", {"base_amplitude": 1.0, "base_octave": octave, "octave_count": count})

    caverns = opening(0.38, noise("caves", 1.0, 1.6), 1.0)
    # A thin sheet around the zero of a second noise: winding cracks that link the caverns.
    tunnels = add({"type": "minecraft:abs", "input": noise("tunnels", 1.0, 1.0)}, -0.04)
    # Hardly any change with height, so the openings run straight down: the sheer shafts.
    shafts = opening(0.55, noise("shafts", 1.6, 0.04), 1.0)
    solid = {"type": "minecraft:min", "left": caverns, "right": {"type": "minecraft:min", "left": tunnels, "right": shafts}}
    # The Maw: an eight sided shaft through every layer under Top Camp.
    def axis(a):
        return {"type": "minecraft:abs", "input": {"type": "minecraft:gradient", "axis": a, "from_coordinate": -512,
                                                   "from_value": -512.0, "to_coordinate": 512, "to_value": 512.0}}

    def larger(left, right):
        return {"type": "minecraft:max", "left": left, "right": right}

    octagon = larger(larger(add(axis("x"), -12.5), add(axis("z"), -12.5)), add(add(axis("x"), axis("z")), -17.5))
    solid = {"type": "minecraft:min", "left": solid, "right": {"type": "minecraft:mul", "left": 0.5, "right": octagon}}
    # Rock all the way across the floor and the roof, so the bedrock layers have something to replace.
    for low, high, low_value, high_value in ((-512, -488, 1.5, -1.5), (488, 511, -1.5, 1.5)):
        solid = {"type": "minecraft:max", "left": solid, "right": {
            "type": "minecraft:gradient", "axis": "y", "from_coordinate": low, "from_value": low_value,
            "to_coordinate": high, "to_value": high_value}}
    final = {"type": "minecraft:interpolated", "cell_size_xz": 4, "cell_size_y": 4, "input": solid}

    lime, basalt, gneiss, slag, core = STRATA
    rule = {"type": "minecraft:sequence", "sequence": [
        "minecraft:bedrock_floor", "minecraft:bedrock_roof",
        when(above(256), band_rule(lime)),
        when(above(0), band_rule(basalt)),
        when(above(-256), band_rule(gneiss)),
        when(above(-400), when(patches(0.45), band_rule(core))),
        when(above(-400), band_rule(slag)),
        when(patches(0.35), band_rule(slag)),
        band_rule(core),
    ]}
    router = {k: 0.0 for k in ("chunk_surface_level", "continents", "depth", "erosion", "ridges", "temperature", "vegetation")}
    router["final_density"] = final
    write(DATA / "worldgen" / "noise_settings" / "hollow_crust.json", {
        "default_block": f"{MOD}:{slag}", "default_fluid": "minecraft:air",
        "disable_mob_generation": False, "legacy_random_source": False, "material_rule": rule,
        "noise": {"height": 1024, "min_y": -512}, "noise_router": router, "sea_level": -512, "spawn_target": [],
    })


# ---- the dimension in the older data format (26.2 and the versions before it) --------------------------------------------

def classic_dimension(mc, legacy=False):
    """The same dimension in the data format of Minecraft before 26.3: argument1 and argument2 density functions, noise
    parameters with amplitudes, a surface rule instead of a material rule, and no coordinate gradients, so the Maw is carved by
    the hollowcrust:maw feature instead of a density function. Written into version-<mc>, which overrides common."""
    root = ROOT / f"version-{mc}" / "src" / "main" / "resources" / "data" / MOD

    def w(path, data):
        write(root / path, data)

    def cadd(a, b):
        return {"type": "minecraft:add", "argument1": a, "argument2": b}

    def cmul(a, b):
        return {"type": "minecraft:mul", "argument1": a, "argument2": b}

    def cmin(a, b):
        return {"type": "minecraft:min", "argument1": a, "argument2": b}

    def cmax(a, b):
        return {"type": "minecraft:max", "argument1": a, "argument2": b}

    def copening(threshold, source):
        return cmul(1.0, cadd(threshold, cmul(-1.0, source)))

    def ygrad(low, high, low_value, high_value):
        return {"type": "minecraft:y_clamped_gradient", "from_y": low, "to_y": high, "from_value": low_value, "to_value": high_value}

    def block(name):
        return {"type": "minecraft:block", "result_state": {"Name": f"{MOD}:{name}"}}

    dim = json.loads((DATA / "dimension_type" / "hollow_crust.json").read_text(encoding="utf-8"))
    for key in list(dim["attributes"]):
        if key in ("minecraft:gameplay/straw_bed_rule",):
            del dim["attributes"][key]
    if legacy:
        dim = {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False, "has_ceiling": True,
               "ambient_light": 0.0, "fixed_time": 6000, "monster_spawn_light_level": 7, "monster_spawn_block_light_limit": 0,
               "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False,
               "logical_height": 1024, "min_y": -512, "height": 1024, "infiniburn": "#minecraft:infiniburn_overworld",
               "effects": "minecraft:the_nether"}
    w("dimension_type/hollow_crust.json", dim)
    spawners = {k: [] for k in ("ambient", "axolotls", "creature", "misc", "monster", "underground_water_creature",
                                "water_ambient", "water_creature")}
    biome = json.loads((DATA / "worldgen" / "biome" / "hollow_crust.json").read_text(encoding="utf-8"))
    biome["spawners"] = spawners
    biome["spawn_costs"] = {}
    if legacy:
        del biome["attributes"]
        biome["carvers"] = {}
        biome["effects"] = {"sky_color": 0x141210, "fog_color": 0x141210, "water_color": 0x3f76e4, "water_fog_color": 0x050533,
                            "particle": {"probability": 0.004, "options": {"type": "minecraft:white_ash"}},
                            "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 4000}}
    biome["features"] = [[f"{MOD}:maw"] if step == 0 else [f"{MOD}:ores"] if step == 6 else [] for step in range(11)]
    w("worldgen/biome/hollow_crust.json", biome)
    w("worldgen/configured_feature/maw.json", {"type": f"{MOD}:maw", "config": {}})
    w("worldgen/configured_feature/ores.json", {"type": f"{MOD}:datapack_ores", "config": {}})
    w("worldgen/placed_feature/maw.json", {"feature": f"{MOD}:maw", "placement": []})
    for name, octave, count in (("caves", -6, 3), ("tunnels", -5, 2), ("shafts", -5, 2), ("strata", -5, 2)):
        w(f"worldgen/noise/{name}.json", {"firstOctave": octave, "amplitudes": [1.0] * count})

    caverns = copening(0.38, noise("caves", 1.0, 1.6))
    tunnels = cadd({"type": "minecraft:abs", "argument": noise("tunnels", 1.0, 1.0)}, -0.04)
    shafts = copening(0.55, noise("shafts", 1.6, 0.04))
    solid = cmin(caverns, cmin(tunnels, shafts))
    for low, high, low_value, high_value in ((-512, -488, 1.5, -1.5), (488, 511, -1.5, 1.5)):
        solid = cmax(solid, ygrad(low, high, low_value, high_value))
    final = {"type": "minecraft:interpolated", "argument": solid}

    lime, basalt, gneiss, slag, core = STRATA
    floor = {"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
             "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, "then_run": block_name("bedrock")}
    roof = {"type": "minecraft:condition", "if_true": {"type": "minecraft:not", "invert": {
            "type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_roof",
            "true_at_and_below": {"below_top": 5}, "false_at_and_above": {"below_top": 0}}}, "then_run": block_name("bedrock")}

    def band(name):
        return {"type": "minecraft:block", "result_state": {"Name": f"{MOD}:{name}"}}

    rule = {"type": "minecraft:sequence", "sequence": [
        floor, roof,
        when(above(256), band(lime)),
        when(above(0), band(basalt)),
        when(above(-256), band(gneiss)),
        when(above(-400), when(patches(0.45), band(core))),
        when(above(-400), band(slag)),
        when(patches(0.35), band(slag)),
        band(core),
    ]}
    router = {k: 0.0 for k in ("barrier", "continents", "depth", "erosion", "fluid_level_floodedness", "fluid_level_spread", "lava",
                               "ridges", "temperature", "vegetation", "vein_gap", "vein_ridged", "vein_toggle")}
    router["final_density"] = final
    if legacy:
        router["initial_density_without_jaggedness"] = 0.0
    else:
        router["preliminary_surface_level"] = 0.0
    w("worldgen/noise_settings/hollow_crust.json", {
        "aquifers_enabled": False, "ore_veins_enabled": False,
        "default_block": {"Name": f"{MOD}:{slag}"}, "default_fluid": {"Name": "minecraft:air"},
        "disable_mob_generation": False, "legacy_random_source": False, "surface_rule": rule,
        "noise": {"height": 1024, "min_y": -512, "size_horizontal": 1, "size_vertical": 1}, "noise_router": router,
        "sea_level": -512, "spawn_target": [],
    })


def legacy_assets(mc):
    """Assets and recipes in the format of Minecraft 1.21.1: ingredients as objects, a model file for every item, armor
    textures in textures/models/armor. Written into version-<mc>, which overrides common."""
    base = ROOT / f"version-{mc}" / "src" / "main" / "resources"

    def ingredient(value):
        if isinstance(value, str):
            return {"tag": value[1:]} if value.startswith("#") else {"item": value}
        return value

    plural = mc.startswith("1.20")
    for path in sorted((DATA / "recipe").glob("*.json")):
        recipe = json.loads(path.read_text(encoding="utf-8"))
        if "key" in recipe:
            recipe["key"] = {k: ingredient(v) for k, v in recipe["key"].items()}
        if "ingredients" in recipe:
            recipe["ingredients"] = [ingredient(v) for v in recipe["ingredients"]]
        if "ingredient" in recipe:
            recipe["ingredient"] = ingredient(recipe["ingredient"])
        if plural:  # 1.20.1: results name an item, and a stonecutter or furnace result sits next to the recipe
            result = recipe["result"]
            kind = recipe["type"]
            if kind in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
                recipe["result"] = {"item": result["id"], "count": result.get("count", 1)}
            elif kind == "minecraft:stonecutting":
                recipe["result"] = result["id"]
                recipe["count"] = result.get("count", 1)
            else:
                recipe["result"] = result["id"]
            recipe.pop("category", None) if kind == "minecraft:stonecutting" else None
        write(base / "data" / MOD / ("recipes" if plural else "recipe") / path.name, recipe)
    if plural:  # 1.20.1 names these folders in the plural
        for kind, plural_name in (("loot_table", "loot_tables"),):
            src = DATA / kind
            for path in src.rglob("*.json"):
                write(base / "data" / MOD / plural_name / path.relative_to(src), json.loads(path.read_text(encoding="utf-8")))
        for folder in ("tags",):
            for path in (DATA / folder).rglob("*.json"):
                rel = path.relative_to(DATA / folder)
                parts = list(rel.parts)
                parts[0] = {"block": "blocks", "item": "items"}.get(parts[0], parts[0])
                write(base / "data" / MOD / folder / Path(*parts), json.loads(path.read_text(encoding="utf-8")))
        for path in (RES / "data" / "minecraft" / "tags").rglob("*.json"):
            rel = path.relative_to(RES / "data" / "minecraft" / "tags")
            parts = list(rel.parts)
            parts[0] = {"block": "blocks", "item": "items"}.get(parts[0], parts[0])
            write(base / "data" / "minecraft" / "tags" / Path(*parts), json.loads(path.read_text(encoding="utf-8")))
    for path in sorted((ASSETS / "items").glob("*.json")):
        name = path.stem
        if (ASSETS / "models" / "item" / f"{name}.json").exists():
            continue
        model = json.loads(path.read_text(encoding="utf-8"))["model"]["model"]
        write(base / "assets" / MOD / "models" / "item" / f"{name}.json", {"parent": model})
    armor = base / "assets" / MOD / "textures" / "models" / "armor"
    armor.mkdir(parents=True, exist_ok=True)
    for setname in ARMOR:
        shutil.copy(ASSETS / "textures" / "entity" / "equipment" / "humanoid" / f"{setname}.png", armor / f"{setname}_layer_1.png")
        shutil.copy(ASSETS / "textures" / "entity" / "equipment" / "humanoid_leggings" / f"{setname}.png", armor / f"{setname}_layer_2.png")


def block_name(name):
    return {"type": "minecraft:block", "result_state": {"Name": f"minecraft:{name}"}}


def main():
    global VANILLA
    jar = (sys.argv[1] if len(sys.argv) > 1 else os.environ.get("MC_JAR"))
    if not jar:
        found = sorted(glob.glob(str(ROOT / "neoforge-26.3" / "build" / "moddev" / "artifacts" / "minecraft-patched-*-merged.jar")))
        jar = found[-1] if found else sys.exit("pass a Minecraft 26.3 jar, or build neoforge-26.3 first")
    VANILLA = zipfile.ZipFile(jar)
    models()
    ores()
    light_tag()
    write(RES / "data" / "minecraft" / "tags" / "block" / "climbable.json", {"values": [f"{MOD}:anchor_rope"]})
    language()
    loot()
    recipes()
    tags()
    dimension()
    for mc in CLASSIC:
        if (ROOT / f"version-{mc}").exists():
            classic_dimension(mc, mc.startswith("1."))
            if mc.startswith("1."):
                legacy_assets(mc)
    # The ids CoreSetup registers, read from the assets written above.
    assets = ROOT / "common/src/main/resources/assets" / MOD
    lists = ROOT / "common/src/main/resources/hollowcrust-registry"
    lists.mkdir(exist_ok=True)
    for kind, folder in (("blocks", "blockstates"), ("items", "items")):
        names = sorted(f.stem for f in (assets / folder).glob("*.json"))
        (lists / f"{kind}.txt").write_text("\n".join(names) + "\n", encoding="utf-8", newline="\n")
    print("blocks:", len(blocks()))


if __name__ == "__main__":
    main()
