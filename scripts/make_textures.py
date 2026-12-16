"""Cuts the reference sheets of the handoff into game textures and has paint_textures.py paint the ones
the sheets do not have.

Writes into common/src/main/resources/assets/hollowcrust/textures. Run it again after changing a sheet; it overwrites what
it writes. Needs Pillow and numpy.
"""
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import paint_textures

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

def dense_masks():
    """Fuller copies of each vein mask for rich, dense and packed ore: the mask laid over itself, shifted."""
    folder = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/hollowcrust/textures/block/ore_mask"
    shifts = [(5, 9), (10, 3), (13, 12)]
    for name in ("nuggets", "metallic_streaks", "crystalline_shards", "central_cluster", "dusty_flecks", "rich_seam"):
        base = Image.open(folder / f"{name}.png").convert("RGBA")
        out = base.copy()
        for density, (dx, dy) in enumerate(shifts, start=1):
            moved = Image.new("RGBA", base.size)
            for x in range(base.width):
                for y in range(base.height):
                    moved.putpixel(((x + dx) % base.width, (y + dy) % base.height), base.getpixel((x, y)))
            out = Image.alpha_composite(moved, out)
            out.save(folder / f"{name}_d{density}.png", optimize=True)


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


# ---- HUD art (drawn by nothing yet; the HUD is wired after Barely Core v2) -------------------------------------------

def hud_textures():
    """input_file_12: gauges, stratum badges and markers on grey."""
    a = sheet(12)
    h, w = a.shape[:2]
    scale = w / 2212  # boxes below were read from the sheet shown 2212 wide
    boxes = {
        "arrow_up": (1795, 135, 2075, 405), "arrow_down": (1795, 440, 2075, 710),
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
        longest = 24
        f = longest / max(img.size)
        save(img.resize((max(1, round(img.width * f)), max(1, round(img.height * f))), Image.NEAREST), "gui", "hud", name)


if __name__ == "__main__":
    stone_textures()
    ore_masks()
    dense_masks()
    item_textures()
    machine_textures()
    paint_textures.blocks(TEX, save)
    paint_textures.pressure_cell(save)
    for s in ARMOR_SETS:
        paint_textures.worn(s, save)
    paint_textures.logo(TEX.parents[2] / "hollowcrust_logo.png")
    hud_textures()
    print("textures:", len(list(TEX.rglob("*.png"))))
