"""Cuts the reference sheets of the handoff into game textures and paints the ones the sheets do not have.

Writes into common/src/main/resources/assets/hollowcrust/textures. Run it again after changing a sheet; it overwrites what
it writes. Needs Pillow and numpy.
"""
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SHEETS = ROOT / "hollow_crust_mining_dimension_handoff" / "assets" / "reference_sheets"
TEX = ROOT / "common" / "src" / "main" / "resources" / "assets" / "hollowcrust" / "textures"
STRATA = ["fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag", "core_obsidian"]


def sheet(n):
    return np.array(Image.open(SHEETS / f"input_file_{n}.png").convert("RGB")).astype(np.int32)


def save(img, *path):
    out = TEX.joinpath(*path[:-1], path[-1] + ".png")
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)


def runs(flags, minimum):
    """The (start, end) stretches of True at least `minimum` long."""
    out, start = [], None
    for i, f in enumerate(list(flags) + [False]):
        if f and start is None:
            start = i
        elif not f and start is not None:
            if i - start >= minimum:
                out.append((start, i))
            start = None
    return out


def is_magenta(a):
    return (a[..., 0] > 180) & (a[..., 2] > 180) & (a[..., 1] < 110)


def sample(a, size, alpha=None):
    """Shrinks an RGB(A) block to size x size taking the median of the middle of each cell, which keeps hard pixel edges."""
    h, w = a.shape[:2]
    out = np.zeros((size, size, 4), np.uint8)
    for y in range(size):
        for x in range(size):
            x0, x1 = int((x + 0.25) * w / size), max(int((x + 0.75) * w / size), int((x + 0.25) * w / size) + 1)
            y0, y1 = int((y + 0.25) * h / size), max(int((y + 0.75) * h / size), int((y + 0.25) * h / size) + 1)
            cell = a[y0:y1, x0:x1].reshape(-1, 3)
            if alpha is not None:
                m = alpha[y0:y1, x0:x1].reshape(-1)
                if m.mean() < 0.5:
                    continue
                cell = cell[m]
            out[y, x, :3] = np.median(cell, axis=0)
            out[y, x, 3] = 255
    return Image.fromarray(out, "RGBA")


# ---- stone tiles ----------------------------------------------------------------------------------------------------

def magenta_tiles():
    """input_file_0: 5 columns x 4 rows of tiles on magenta."""
    a = sheet(0)
    solid = ~is_magenta(a)
    xs = runs(solid.mean(axis=0) > 0.3, 200)
    ys = runs(solid.mean(axis=1) > 0.3, 200)
    assert len(xs) == 5 and len(ys) == 4, (xs, ys)
    return [[sample(a[y0 + 3:y1 - 3, x0 + 3:x1 - 3], 16) for x0, x1 in xs] for y0, y1 in ys]


def grey_tiles():
    """input_file_10: 5 x 5 tiles on a soft grey background; the tile boxes are measured from the sheet."""
    a = sheet(10)
    xs = [(101, 388), (488, 778), (879, 1169), (1271, 1560), (1661, 1947)]
    ys = [(102, 390), (492, 780), (882, 1170), (1272, 1558), (1662, 1946)]
    return [[sample(a[y0 + 3:y1 - 3, x0 + 3:x1 - 3], 16) for x0, x1 in xs] for y0, y1 in ys]


def shade(img, factor):
    a = np.array(img).astype(np.float32)
    a[..., :3] = np.clip(a[..., :3] * factor, 0, 255)
    return Image.fromarray(a.astype(np.uint8), "RGBA")


def palette(img):
    """Dark, middle, light colors of a tile."""
    a = np.array(img)[..., :3].reshape(-1, 3).astype(np.float32)
    a = a[np.argsort(a.sum(axis=1))]
    n = len(a)
    return [tuple(int(v) for v in a[int(n * q)]) + (255,) for q in (0.08, 0.5, 0.92)]


def rivet(d, x, y, dark, light):
    d.point((x, y), fill=light)
    d.point((x + 1, y + 1), fill=dark)


def stone_textures():
    top = magenta_tiles()
    grey = grey_tiles()
    for i, s in enumerate(STRATA):
        save(top[0][i], "block", s)
        save(top[1][i], "block", f"cobbled_{s}")
        save(top[2][i], "block", f"{s}_bricks")
        save(grey[0][i], "block", f"polished_{s}")
        save(grey[1][i], "block", f"cracked_{s}_bricks")
        save(grey[2][i], "block", f"chiseled_{s}")
        pillar = grey[3][i]
        save(pillar, "block", f"{s}_pillar")
        cap = grey[0][i].copy()
        d = ImageDraw.Draw(cap)
        dark, mid, light = palette(pillar)
        d.rectangle((0, 0, 15, 15), outline=dark)
        d.rectangle((3, 3, 12, 12), outline=light)
        d.rectangle((5, 5, 10, 10), outline=dark)
        save(cap, "block", f"{s}_pillar_top")

    lime, basalt, gneiss, slag, core = STRATA
    save(top[3][0], "block", "carved_fossil")
    save(top[3][1], "block", "hex_tile")
    save(top[3][2], "block", "copper_inlaid_gneiss")
    save(top[3][3], "block", "caution_trim")
    save(top[3][4], "block", "fissured_glass")
    save(grey[4][0], "block", "limestone_shingles")
    save(grey[4][1], "block", "basalt_grating")
    save(grey[4][2], "block", "gneiss_vent")
    save(grey[4][3], "block", "catwalk_mesh")
    save(grey[4][4], "block", "void_polished_tiles")

    # Not on any sheet: painted from the stratum's own colors.
    dark, mid, light = palette(grey[0][0])
    trim = grey[0][0].copy()
    d = ImageDraw.Draw(trim)
    for y in (0, 12):
        d.rectangle((0, y, 15, y + 3), fill=mid)
        d.line((0, y, 15, y), fill=light)
        d.line((0, y + 3, 15, y + 3), fill=dark)
    for x in range(1, 16, 4):
        d.rectangle((x, 6, x + 1, 9), fill=dark)
    save(trim, "block", "mortar_trim")

    dark, mid, light = palette(grey[0][1])
    lining = grey[0][1].copy()
    d = ImageDraw.Draw(lining)
    for x in (2, 11):
        d.rectangle((x, 0, x + 2, 15), fill=mid)
        d.line((x, 0, x, 15), fill=light)
        d.line((x + 2, 0, x + 2, 15), fill=dark)
        for y in (2, 7, 12):
            rivet(d, x + 1, y, dark, light)
    d.line((0, 0, 15, 0), fill=dark)
    d.line((0, 15, 15, 15), fill=dark)
    save(lining, "block", "reinforced_shaft_lining")

    heat = top[2][2].copy()
    d = ImageDraw.Draw(heat)
    iron, iron_light = (88, 88, 94, 255), (150, 150, 158, 255)
    for x in (0, 13):
        d.rectangle((x, 0, x + 2, 15), fill=iron)
        d.line((x, 0, x, 15), fill=iron_light)
        for y in (2, 7, 12):
            rivet(d, x + 1, y, (40, 40, 44, 255), iron_light)
    save(heat, "block", "heat_shielded_gneiss_bricks")

    plate = top[3][3].copy()
    inner = plate.crop((2, 2, 14, 14)).resize((16, 16), Image.NEAREST)
    d = ImageDraw.Draw(inner)
    dark, mid, light = palette(inner)
    d.rectangle((0, 0, 15, 15), outline=dark)
    for x in (2, 12):
        for y in (2, 12):
            rivet(d, x, y, dark, light)
    save(inner, "block", "riveted_plating")

    dark, mid, light = palette(grey[0][4])
    pillar = grey[3][4].copy()
    d = ImageDraw.Draw(pillar)
    for y in (1, 12):
        d.rectangle((0, y, 15, y + 2), fill=(70, 62, 86, 255))
        d.line((0, y, 15, y), fill=(128, 116, 150, 255))
        d.line((0, y + 2, 15, y + 2), fill=dark)
    d.line((7, 4, 7, 11), fill=(214, 138, 38, 255))
    save(pillar, "block", "reinforced_core_pillar")
    cap = grey[2][4].copy()
    ImageDraw.Draw(cap).rectangle((0, 0, 15, 15), outline=(128, 116, 150, 255))
    save(cap, "block", "reinforced_core_pillar_top")


# ---- ore masks ------------------------------------------------------------------------------------------------------

def ore_masks():
    """input_file_1: six 20x20-cell panels on magenta; the art sits in cells 2..17 of each panel."""
    a = sheet(1)
    cell = a.shape[1] / 60
    names = ["nuggets", "metallic_streaks", "crystalline_shards", "central_cluster", "dusty_flecks", "rich_seam"]
    for i, name in enumerate(names):
        ox, oy = (i % 3) * 20 + 2, (i // 3) * 20 + 2
        out = np.zeros((16, 16, 4), np.uint8)
        for y in range(16):
            for x in range(16):
                px, py = int((ox + x + 0.5) * cell), int((oy + y + 0.5) * cell)
                block = a[py - 8:py + 8, px - 8:px + 8].reshape(-1, 3)
                c = np.median(block, axis=0)
                if not is_magenta(c):
                    grey = int(c.mean())
                    out[y, x] = (grey, grey, grey, 255)
        save(Image.fromarray(out, "RGBA"), "block", "ore_mask", name)


# ---- item icons -----------------------------------------------------------------------------------------------------

def fit(a, mask, size):
    """Crops to the masked pixels, pads to a square and shrinks to size."""
    ys, xs = np.nonzero(mask)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    side = max(y1 - y0, x1 - x0)
    rgb = np.zeros((side, side, 3), a.dtype)
    m = np.zeros((side, side), bool)
    oy, ox = (side - (y1 - y0)) // 2, (side - (x1 - x0)) // 2
    rgb[oy:oy + y1 - y0, ox:ox + x1 - x0] = a[y0:y1, x0:x1]
    m[oy:oy + y1 - y0, ox:ox + x1 - x0] = mask[y0:y1, x0:x1]
    return sample(rgb, size, m)


def magenta_cells(n, cols, rows):
    a = sheet(n)
    h, w = a.shape[:2]
    out = []
    for r in range(rows):
        for c in range(cols):
            cell = a[r * h // rows:(r + 1) * h // rows, c * w // cols:(c + 1) * w // cols]
            out.append((cell, ~is_magenta(cell)))
    return out


def grey_cells(n, cols, rows):
    """Cells of a sheet with a noisy grey background: the background is what can be reached from the cell border without
    crossing the dark outline every icon has."""
    a = sheet(n)
    h, w = a.shape[:2]
    out = []
    for r in range(rows):
        for c in range(cols):
            cell = a[r * h // rows:(r + 1) * h // rows, c * w // cols:(c + 1) * w // cols]
            lum = cell.mean(axis=2)
            chroma = cell.max(axis=2) - cell.min(axis=2)
            open_ = background(cell)
            ch, cw = lum.shape
            bg = np.zeros((ch, cw), bool)
            queue = deque()
            for x in range(cw):
                queue.extend([(0, x), (ch - 1, x)])
            for y in range(ch):
                queue.extend([(y, 0), (y, cw - 1)])
            while queue:
                y, x = queue.popleft()
                if 0 <= y < ch and 0 <= x < cw and not bg[y, x] and open_[y, x]:
                    bg[y, x] = True
                    queue.extend([(y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)])
            out.append((cell, largest_blob(~bg)))
    return out


def background(cell):
    """Pixels that look like the sheet's soft grey: low color and close to the brightness seen along the cell border."""
    lum = cell.mean(axis=2)
    chroma = cell.max(axis=2) - cell.min(axis=2)
    border = np.concatenate([lum[0], lum[-1], lum[:, 0], lum[:, -1]])
    return (np.abs(lum - np.median(border)) < 34) & (chroma < 45)


def largest_blob(mask):
    """Keeps the largest connected shape, dropping background specks."""
    h, w = mask.shape
    seen = np.zeros_like(mask)
    best = []
    for sy, sx in zip(*np.nonzero(mask)):
        if seen[sy, sx]:
            continue
        seen[sy, sx] = True
        blob, queue = [], deque([(sy, sx)])
        while queue:
            y, x = queue.popleft()
            blob.append((y, x))
            for ny, nx in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
                if 0 <= ny < h and 0 <= nx < w and mask[ny, nx] and not seen[ny, nx]:
                    seen[ny, nx] = True
                    queue.append((ny, nx))
        if len(blob) > len(best):
            best = blob
    out = np.zeros_like(mask)
    ys, xs = zip(*best)
    out[list(ys), list(xs)] = True
    return out


ARMOR_SETS = ["surveyor", "respirator", "thermal", "abyssal"]
ARMOR_PARTS = {"surveyor": ["helmet", "harness", "trousers", "boots"], "respirator": ["mask", "coat", "trousers", "boots"],
               "thermal": ["hood", "jacket", "trousers", "boots"], "abyssal": ["helm", "frame", "greaves", "boots"]}


def item_textures():
    cells = magenta_cells(2, 4, 4)
    for r, s in enumerate(ARMOR_SETS):
        for c, part in enumerate(ARMOR_PARTS[s]):
            save(fit(*cells[r * 4 + c], 32), "item", f"{s}_{part}")

    tools = ["flare_gun", "flare_shell", "cable_spool", "scaffolding_tool", "clean_filter", "clogged_filter", "coolant_pack",
             "pressure_tank", "mining_hammer", "bulkhead_key", "depth_gauge", "explosive_charge"]
    for name, cell in zip(tools, grey_cells(11, 4, 3)):
        save(fit(*cell, 32), "item", name)

    traversal = magenta_cells(3, 3, 2)
    save(fit(*traversal[0], 32), "item", "anchor_rope")

    # Block textures of the traversal pieces.
    rope = fit(*traversal[1], 16)
    save(rope, "block", "anchor_rope")
    grate = traversal[2]
    save(crop_square(*grate), "block", "scaffold_grate")
    save(crop_square(*traversal[5]), "block", "bulkhead_hatch")


def crop_square(a, mask):
    """A full-face block texture: the art's bounding box stretched over 16x16, holes kept transparent."""
    ys, xs = np.nonzero(mask)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    return sample(a[y0:y1, x0:x1], 16, mask[y0:y1, x0:x1])


# ---- machine textures painted here ----------------------------------------------------------------------------------

def machine_textures():
    rng = np.random.default_rng(7)

    def noisy(base, spread=8):
        a = np.zeros((16, 16, 4), np.uint8)
        jitter = rng.integers(-spread, spread + 1, (16, 16, 1))
        a[..., :3] = np.clip(np.array(base) + jitter, 0, 255)
        a[..., 3] = 255
        return Image.fromarray(a, "RGBA")

    iron = noisy((96, 92, 92))
    d = ImageDraw.Draw(iron)
    d.rectangle((0, 0, 15, 15), outline=(48, 44, 44, 255))
    for x in (2, 12):
        for y in (2, 12):
            rivet(d, x, y, (40, 36, 36, 255), (170, 166, 162, 255))
    save(iron, "block", "winch_iron")

    drum = noisy((112, 110, 104))
    d = ImageDraw.Draw(drum)
    for x in range(1, 16, 3):
        d.line((x, 0, x, 15), fill=(60, 58, 54, 255))
        d.line((x + 1, 0, x + 1, 15), fill=(158, 154, 144, 255))
    save(drum, "block", "winch_drum")

    wood = noisy((125, 84, 48), 10)
    d = ImageDraw.Draw(wood)
    for y in (3, 7, 11, 15):
        d.line((0, y, 15, y), fill=(72, 46, 26, 255))
    for y in (1, 5, 9, 13):
        rivet(d, 1, y, (50, 34, 20, 255), (150, 150, 150, 255))
        rivet(d, 13, y, (50, 34, 20, 255), (150, 150, 150, 255))
    save(wood, "block", "platform_planks")

    caution = Image.new("RGBA", (16, 16), (38, 34, 30, 255))
    for y in range(16):
        for x in range(16):
            if (x + y) % 8 < 4:
                caution.putpixel((x, y), (228, 170, 42, 255))
    save(caution, "block", "caution_stripes")

    cable = noisy((120, 116, 108), 6)
    d = ImageDraw.Draw(cable)
    for y in range(-16, 16, 4):
        d.line((0, y + 15, 15, y), fill=(66, 62, 56, 255))
    save(cable, "block", "winch_cable")


def camp_textures():
    lamp = Image.new("RGBA", (16, 16), (255, 206, 104, 255))
    d = ImageDraw.Draw(lamp)
    d.rectangle((4, 4, 11, 11), fill=(255, 236, 170, 255))
    d.rectangle((6, 6, 9, 9), fill=(255, 252, 226, 255))
    for x in (0, 5, 10, 15):
        d.line((x, 0, x, 15), fill=(70, 62, 56, 255))
    save(lamp, "block", "work_lamp")

    side = Image.new("RGBA", (16, 16), (104, 108, 116, 255))
    d = ImageDraw.Draw(side)
    d.rectangle((4, 0, 11, 15), fill=(70, 74, 82, 255))
    for x in (0, 12):
        d.line((x, 0, x, 15), fill=(156, 160, 168, 255))
        d.line((x + 3, 0, x + 3, 15), fill=(44, 46, 52, 255))
        for y in (2, 7, 12):
            rivet(d, x + 1, y, (40, 42, 46, 255), (190, 194, 200, 255))
    save(side, "block", "steel_beam")
    top = Image.new("RGBA", (16, 16), (44, 46, 52, 255))
    d = ImageDraw.Draw(top)
    for rect in ((1, 1, 14, 4), (6, 4, 9, 11), (1, 11, 14, 14)):
        d.rectangle(rect, fill=(128, 132, 140, 255))
    save(top, "block", "steel_beam_top")

    # The sign plate shows columns 2..13 and rows 0..11 of this texture.
    sign = Image.new("RGBA", (16, 16), (38, 34, 30, 255))
    d = ImageDraw.Draw(sign)
    d.rectangle((2, 0, 13, 11), fill=(232, 176, 40, 255))
    d.rectangle((3, 1, 12, 10), outline=(38, 34, 30, 255))
    d.rectangle((7, 3, 8, 6), fill=(38, 34, 30, 255))
    d.rectangle((7, 8, 8, 9), fill=(38, 34, 30, 255))
    save(sign, "block", "warning_sign")


# ---- worn armor -----------------------------------------------------------------------------------------------------

def faces(u, v, w, h, depth):
    """The six face rectangles of a player model box in the vanilla 64x32 armor layout."""
    return {"top": (u + depth, v, w, depth), "bottom": (u + depth + w, v, w, depth),
            "right": (u, v + depth, depth, h), "front": (u + depth, v + depth, w, h),
            "left": (u + depth + w, v + depth, depth, h), "back": (u + 2 * depth + w, v + depth, w, h)}


HEAD = faces(0, 0, 8, 8, 8)
BODY = faces(16, 16, 8, 12, 4)
ARM = faces(40, 16, 4, 12, 4)
LEG = faces(0, 16, 4, 12, 4)
SIDES = ("right", "front", "left", "back")

STYLE = {
    # base, shade, trim, glass or accent, glow
    "surveyor": ((168, 142, 98), (120, 98, 66), (112, 70, 40), (176, 124, 66), (255, 214, 110)),
    "respirator": ((66, 62, 60), (44, 42, 42), (108, 82, 56), (132, 110, 88), (170, 170, 176)),
    "thermal": ((198, 202, 208), (140, 146, 156), (190, 112, 62), (38, 46, 62), (90, 200, 255)),
    "abyssal": ((112, 118, 128), (66, 70, 80), (110, 76, 50), (34, 52, 64), (90, 236, 232)),
}


def worn(set_name):
    base, dim, trim, glass, glow = [c + (255,) for c in STYLE[set_name]]
    rng = np.random.default_rng(ARMOR_SETS.index(set_name) + 1)

    def speckle(img):
        a = np.array(img).astype(np.int32)
        j = rng.integers(-7, 8, a.shape[:2])
        a[..., :3] = np.clip(a[..., :3] + j[..., None], 0, 255)
        a[a[..., 3] == 0] = 0
        return Image.fromarray(a.astype(np.uint8), "RGBA")

    def rect(d, face, x0, y0, x1, y1, color):
        fx, fy, _, _ = face
        d.rectangle((fx + x0, fy + y0, fx + x1, fy + y1), fill=color)

    def box(d, f, rows=None, caps=("top",)):
        """Fills the sides of a box (optionally only some rows) with the base color and a shaded lower edge."""
        for name in SIDES:
            x, y, w, h = f[name]
            y0, y1 = rows if rows else (0, h - 1)
            d.rectangle((x, y + y0, x + w - 1, y + y1), fill=base)
            d.line((x, y + y1, x + w - 1, y + y1), fill=dim)
        for name in caps:
            x, y, w, h = f[name]
            d.rectangle((x, y, x + w - 1, y + h - 1), fill=base)

    upper = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(upper)
    # helmet
    if set_name == "surveyor":
        box(d, HEAD, rows=(0, 2))
        for name in SIDES:
            rect(d, HEAD[name], 0, 2, 7, 2, trim)
        rect(d, HEAD["front"], 3, 0, 4, 1, glow)
        rect(d, HEAD["front"], 2, 0, 2, 1, (120, 120, 124, 255))
        rect(d, HEAD["front"], 5, 0, 5, 1, (120, 120, 124, 255))
        for name in ("right", "left"):
            rect(d, HEAD[name], 3, 3, 3, 7, trim)
    else:
        box(d, HEAD)
        front = HEAD["front"]
        if set_name == "respirator":
            rect(d, front, 1, 3, 6, 4, glass)
            rect(d, front, 3, 3, 4, 4, dim)
            rect(d, front, 2, 5, 5, 7, dim)
            rect(d, front, 0, 6, 1, 7, glow)
            rect(d, front, 6, 6, 7, 7, glow)
        elif set_name == "thermal":
            rect(d, front, 0, 2, 7, 6, trim)
            rect(d, front, 1, 3, 6, 5, glass)
            rect(d, front, 2, 3, 2, 3, (170, 200, 230, 255))
            rect(d, front, 3, 7, 4, 7, dim)
        else:
            rect(d, front, 1, 2, 6, 6, dim)
            rect(d, front, 2, 3, 5, 5, glass)
            rect(d, front, 2, 3, 2, 3, (150, 190, 200, 255))
            rect(d, HEAD["right"], 2, 1, 3, 2, glow)
            for x in (0, 7):
                for y in (1, 6):
                    rect(d, front, x, y, x, y, (190, 194, 202, 255))
    # chest and arms
    box(d, BODY)
    box(d, ARM, rows=(0, 8 if set_name == "surveyor" else 11))
    front, back = BODY["front"], BODY["back"]
    for name in SIDES:
        rect(d, BODY[name], 0, 9, BODY[name][2] - 1, 9, trim)
    rect(d, front, 3, 9, 4, 9, (190, 180, 140, 255))
    if set_name == "surveyor":
        for i in range(8):
            rect(d, front, i, i, i, i + 1, trim)
            rect(d, front, 7 - i, i, 7 - i, i + 1, trim)
            rect(d, back, i, i, i, i + 1, trim)
    elif set_name == "respirator":
        for x in (1, 5):
            rect(d, front, x, 0, x, 8, trim)
            rect(d, front, x, 3, x + 1, 6, glow)
        for name in SIDES:
            rect(d, ARM[name], 0, 8, 3, 8, (150, 150, 140, 255))
    elif set_name == "thermal":
        for y in (2, 4, 6):
            rect(d, front, 1, y, 6, y, trim)
        rect(d, front, 0, 1, 0, 7, glow)
        rect(d, front, 7, 1, 7, 7, glow)
        rect(d, back, 2, 1, 5, 7, dim)
        for name in SIDES:
            rect(d, ARM[name], 0, 2, 3, 3, trim)
    else:
        rect(d, front, 2, 2, 5, 5, dim)
        rect(d, front, 3, 3, 4, 4, glow)
        rect(d, front, 1, 7, 6, 8, dim)
        rect(d, back, 1, 1, 6, 8, dim)
        rect(d, back, 3, 2, 4, 7, glow)
        for name in SIDES:
            rect(d, ARM[name], 0, 0, 3, 2, dim)
            rect(d, ARM[name], 1, 7, 2, 8, glow)
    # boots are the lower rows of the legs on the upper layer
    boot = trim if set_name == "surveyor" else dim
    for name in SIDES:
        x, y, w, h = LEG[name]
        d.rectangle((x, y + 7, x + w - 1, y + 11), fill=boot)
        d.line((x, y + 7, x + w - 1, y + 7), fill=trim if set_name != "surveyor" else base)
        d.line((x, y + 11, x + w - 1, y + 11), fill=(40, 34, 30, 255))
        if set_name == "thermal":
            d.line((x, y + 9, x + w - 1, y + 9), fill=glow)
    x, y, w, h = LEG["bottom"]
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=(40, 34, 30, 255))

    lower = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(lower)
    box(d, LEG, rows=(0, 9), caps=())
    for name in SIDES:
        x, y, w, h = BODY[name]
        d.rectangle((x, y + 8, x + w - 1, y + 11), fill=base)
        d.line((x, y + 8, x + w - 1, y + 8), fill=trim)
        lx, ly, lw, _ = LEG[name]
        d.rectangle((lx, ly + 5, lx + lw - 1, ly + 6), fill=trim if set_name != "respirator" else dim)
        if set_name == "thermal":
            d.line((lx, ly + 2, lx + lw - 1, ly + 2), fill=glow)
        if set_name == "abyssal":
            d.line((lx + 1, ly, lx + 1, ly + 9), fill=dim)
            d.point((lx + 2, ly + 3), fill=glow)

    save(speckle(upper), "entity", "equipment", "humanoid", set_name)
    save(speckle(lower), "entity", "equipment", "humanoid_leggings", set_name)


# ---- HUD art (drawn by nothing yet; the HUD is wired after Barely Core v2) -------------------------------------------

def hud_textures():
    """input_file_12: gauges, stratum badges and markers on grey."""
    a = sheet(12)
    h, w = a.shape[:2]
    scale = w / 2212  # boxes below were read from the sheet shown 2212 wide
    boxes = {
        "depth_scale": (105, 135, 305, 1525), "hazard_dust": (370, 135, 640, 545), "hazard_heat": (370, 630, 615, 1040),
        "hazard_pressure": (370, 1115, 615, 1525), "badge_fractured_limestone": (780, 135, 1175, 560),
        "badge_columnar_basalt": (1245, 135, 1640, 565), "badge_thermal_gneiss": (780, 630, 1175, 1045),
        "badge_compressed_slag": (1245, 630, 1640, 1045), "badge_core_obsidian": (780, 1110, 1175, 1540),
        "arrow_up": (1795, 135, 2075, 405), "arrow_down": (1795, 440, 2075, 710), "warning": (1835, 840, 2035, 1025),
        "flare_glow": (1825, 1080, 2040, 1285), "pressure_dial": (1835, 1325, 2035, 1525),
    }
    for name, (x0, y0, x1, y1) in boxes.items():
        cell = a[int(y0 * scale):int(y1 * scale), int(x0 * scale):int(x1 * scale)]
        lum = cell.mean(axis=2)
        chroma = cell.max(axis=2) - cell.min(axis=2)
        open_ = background(cell)
        if name == "flare_glow":
            open_ = chroma < 95
        ch, cw = lum.shape
        bg = np.zeros((ch, cw), bool)
        queue = deque([(0, x) for x in range(cw)] + [(ch - 1, x) for x in range(cw)]
                      + [(y, 0) for y in range(ch)] + [(y, cw - 1) for y in range(ch)])
        while queue:
            y, x = queue.popleft()
            if 0 <= y < ch and 0 <= x < cw and not bg[y, x] and open_[y, x]:
                bg[y, x] = True
                queue.extend([(y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)])
        mask = largest_blob(~bg)
        ys, xs = np.nonzero(mask)
        sub, m = cell[ys.min():ys.max() + 1, xs.min():xs.max() + 1], mask[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
        rgba = np.dstack([sub, m * 255]).astype(np.uint8)
        img = Image.fromarray(rgba, "RGBA")
        longest = 128 if name == "depth_scale" else 48 if name.startswith(("hazard", "badge")) else 24
        f = longest / max(img.size)
        save(img.resize((max(1, round(img.width * f)), max(1, round(img.height * f))), Image.NEAREST), "gui", "hud", name)


if __name__ == "__main__":
    stone_textures()
    ore_masks()
    item_textures()
    machine_textures()
    camp_textures()
    for s in ARMOR_SETS:
        worn(s)
    hud_textures()
    print("textures:", len(list(TEX.rglob("*.png"))))
