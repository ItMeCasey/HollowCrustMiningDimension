"""The textures no reference sheet has: built blocks, camp props, worn armor and the mod logo.

make_textures.py runs this after cutting the sheets, so the stone colors here follow the sheet tiles.
"""
import numpy as np
from PIL import Image, ImageDraw

ARMOR_SETS = ["surveyor", "respirator", "thermal", "abyssal"]


def rgb(*c):
    return tuple(int(max(0, min(255, v))) for v in c) + (255,)


def tone(c, k):
    return rgb(c[0] * k, c[1] * k, c[2] * k)


def grain(img, rng, amount, mottle=0):
    """Per pixel noise, plus soft blotches when mottle is set, on every solid pixel."""
    a = np.array(img).astype(np.float32)
    h, w = a.shape[:2]
    j = rng.uniform(-amount, amount, (h, w))
    if mottle:
        coarse = rng.uniform(-mottle, mottle, (h // 4 + 1, w // 4 + 1)).astype(np.float32)
        j = j + np.array(Image.fromarray(coarse).resize((w, h), Image.BILINEAR))
    a[..., :3] = np.clip(a[..., :3] + j[..., None], 0, 255)
    a[a[..., 3] == 0] = 0
    return Image.fromarray(a.astype(np.uint8), "RGBA")


def bevel(d, box, base, light=1.3, dark=0.62):
    """A raised plate: lit from the top left."""
    x0, y0, x1, y1 = box
    d.rectangle(box, fill=base)
    d.line((x0, y0, x1, y0), fill=tone(base, light))
    d.line((x0, y0, x0, y1), fill=tone(base, light * 0.9))
    d.line((x0, y1, x1, y1), fill=tone(base, dark))
    d.line((x1, y0, x1, y1), fill=tone(base, dark * 1.1))


def stud(d, x, y, base):
    d.point((x, y), fill=tone(base, 1.6))
    d.point((x + 1, y), fill=tone(base, 1.1))
    d.point((x, y + 1), fill=tone(base, 1.0))
    d.point((x + 1, y + 1), fill=tone(base, 0.45))


def palette(img):
    a = np.array(img)[..., :3].reshape(-1, 3).astype(np.float32)
    a = a[np.argsort(a.sum(axis=1))]
    return [rgb(*a[int(len(a) * q)]) for q in (0.08, 0.5, 0.92)]


def blank(color=(0, 0, 0, 0), size=(16, 16)):
    return Image.new("RGBA", size, color)


# ---- built blocks ---------------------------------------------------------------------------------------------------

def blocks(tex, save):
    def load(name):
        return Image.open(tex / "block" / f"{name}.png").convert("RGBA")

    rng = np.random.default_rng(11)

    # Mortar trim: a molded limestone course over a row of dentils.
    dark, mid, light = palette(load("polished_fractured_limestone"))
    img = load("polished_fractured_limestone")
    d = ImageDraw.Draw(img)
    bevel(d, (0, 0, 15, 3), mid, 1.18, 0.7)
    d.line((0, 4, 15, 4), fill=tone(dark, 0.72))
    for x in range(0, 16, 4):
        bevel(d, (x, 5, x + 2, 9), mid, 1.15, 0.7)
        d.line((x + 3, 5, x + 3, 9), fill=tone(dark, 0.8))
    d.line((0, 10, 15, 10), fill=tone(dark, 0.72))
    bevel(d, (0, 11, 15, 15), mid, 1.12, 0.7)
    for x, y in ((3, 13), (9, 12), (13, 14), (6, 1)):
        d.point((x, y), fill=tone(mid, 0.82))
    save(grain(img, rng, 5), "block", "mortar_trim")

    # Shaft lining: two cast panels between bolted ribs.
    dark, mid, light = palette(load("polished_columnar_basalt"))
    img = blank(tone(mid, 0.8))
    d = ImageDraw.Draw(img)
    bevel(d, (3, 0, 12, 7), mid, 1.2, 0.7)
    bevel(d, (3, 8, 12, 15), tone(mid, 0.94), 1.2, 0.7)
    for y in (3, 11):
        d.line((5, y, 10, y), fill=tone(mid, 0.66))
        d.line((5, y + 1, 10, y + 1), fill=tone(mid, 1.18))
    for x in (0, 13):
        bevel(d, (x, 0, x + 2, 15), tone(mid, 1.06), 1.35, 0.55)
        for y in (1, 6, 11):
            stud(d, x, y + 1, mid)
    save(grain(img, rng, 5, 5), "block", "reinforced_shaft_lining")

    # Heat shielded bricks: gneiss brick behind two bent copper straps.
    img = load("thermal_gneiss_bricks")
    d = ImageDraw.Draw(img)
    copper = rgb(172, 104, 66)
    for y in (2, 11):
        d.line((0, y - 1, 15, y - 1), fill=rgb(52, 30, 26))
        bevel(d, (0, y, 15, y + 2), copper, 1.35, 0.6)
        d.line((0, y + 3, 15, y + 3), fill=rgb(52, 30, 26))
        for x in (1, 7, 13):
            stud(d, x, y, copper)
    for x, y in ((4, 7), (10, 8)):
        d.point((x, y), fill=rgb(255, 150, 60))
    save(grain(img, rng, 4), "block", "heat_shielded_gneiss_bricks")

    # Riveted plating: two lapped steel sheets.
    steel = rgb(92, 94, 100)
    img = blank(steel)
    d = ImageDraw.Draw(img)
    bevel(d, (0, 0, 15, 8), steel, 1.3, 0.55)
    bevel(d, (0, 9, 15, 15), tone(steel, 0.9), 1.3, 0.55)
    for x in (1, 6, 11):
        stud(d, x + 1, 1, steel)
        stud(d, x + 1, 6, steel)
    for x in (2, 12):
        stud(d, x, 12, steel)
    d.line((5, 13, 9, 10), fill=tone(steel, 1.12))
    d.point((10, 3), fill=rgb(150, 92, 58))
    d.point((11, 4), fill=rgb(128, 78, 50))
    d.point((4, 14), fill=rgb(128, 78, 50))
    save(grain(img, rng, 6, 7), "block", "riveted_plating")

    # Core pillar: obsidian shaft, violet steel collars and a molten seam.
    core = rgb(30, 24, 40)
    band = rgb(104, 92, 128)
    img = blank(core)
    d = ImageDraw.Draw(img)
    for x, k in ((0, 0.7), (1, 1.0), (2, 1.45), (3, 1.2), (4, 0.8), (5, 1.0), (6, 0.65)):
        d.line((x, 0, x, 15), fill=tone(core, k))
        d.line((15 - x, 0, 15 - x, 15), fill=tone(core, k * 0.85))
    d.line((7, 3, 7, 12), fill=rgb(255, 170, 56))
    d.line((8, 3, 8, 12), fill=rgb(176, 84, 30))
    for y in (5, 9):
        d.point((7, y), fill=rgb(255, 226, 150))
        d.point((6, y + 1), fill=rgb(130, 62, 30))
        d.point((9, y - 1), fill=rgb(130, 62, 30))
    for y in (0, 13):
        bevel(d, (0, y, 15, y + 2), band, 1.35, 0.55)
        for x in (2, 12):
            stud(d, x, y, band)
    save(grain(img, rng, 3), "block", "reinforced_core_pillar")
    cap = blank(core)
    d = ImageDraw.Draw(cap)
    bevel(d, (0, 0, 15, 15), band, 1.3, 0.55)
    bevel(d, (3, 3, 12, 12), core, 0.6, 1.6)
    bevel(d, (5, 5, 10, 10), tone(band, 0.7), 1.3, 0.6)
    d.rectangle((7, 7, 8, 8), fill=rgb(255, 170, 56))
    for x in (1, 13):
        for y in (1, 13):
            stud(d, x, y, band)
    save(grain(cap, rng, 3), "block", "reinforced_core_pillar_top")

    # Steel I beam: two flanges with rivets and a recessed web.
    steel = rgb(100, 104, 114)
    img = blank(tone(steel, 0.58))
    d = ImageDraw.Draw(img)
    d.line((4, 0, 4, 15), fill=tone(steel, 0.38))
    d.line((11, 0, 11, 15), fill=tone(steel, 0.8))
    for x in (0, 12):
        bevel(d, (x, -1, x + 3, 16), steel, 1.4, 0.55)
        for y in (2, 10):
            stud(d, x + 1, y, steel)
    for y in (6, 14):
        d.line((6, y, 9, y), fill=tone(steel, 0.7))
    for x, y in ((8, 3), (7, 4), (13, 7), (2, 13), (9, 11)):
        d.point((x, y), fill=rgb(134, 84, 56))
    save(grain(img, rng, 6, 5), "block", "steel_beam")
    top = blank()
    d = ImageDraw.Draw(top)
    bevel(d, (0, 0, 15, 3), steel)
    bevel(d, (6, 3, 9, 12), tone(steel, 0.9))
    bevel(d, (0, 12, 15, 15), steel)
    full = blank(rgb(40, 42, 50))
    full.alpha_composite(top)
    save(grain(full, rng, 5), "block", "steel_beam_top")

    # Winch platform planks: four worn boards with iron straps.
    wood = rgb(128, 88, 52)
    img = blank(wood)
    d = ImageDraw.Draw(img)
    for i, y in enumerate(range(0, 16, 4)):
        board = tone(wood, (1.0, 0.9, 1.08, 0.95)[i])
        bevel(d, (0, y, 15, y + 3), board, 1.2, 0.55)
        for x in (3 + i * 2 % 5, 9 + i % 3):
            d.line((x, y + 1, x + 3, y + 1), fill=tone(board, 0.82))
        split = (10, 4, 12, 6)[i]
        d.line((split, y, split, y + 3), fill=tone(wood, 0.5))
    iron = rgb(82, 80, 82)
    for x in (0, 13):
        bevel(d, (x, 0, x + 2, 15), iron, 1.35, 0.6)
        for y in (1, 6, 9, 13):
            stud(d, x, y, iron)
    save(grain(img, rng, 7), "block", "platform_planks")

    # Lamp glass: hot in the middle, behind the bars of its cage.
    img = blank()
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5) * 1.1, abs(y - 9) * 0.9)
            k = max(0.0, 1 - r / 8)
            img.putpixel((x, y), rgb(232 + 23 * k, 150 + 100 * k, 56 + 170 * k * k))
    d = ImageDraw.Draw(img)
    for x in (5, 10):
        d.line((x, 0, x, 15), fill=rgb(86, 66, 48))
    d.line((0, 9, 15, 9), fill=rgb(120, 88, 52))
    save(img, "block", "work_lamp")

    # Warning sign. The plate shows columns 2..13 and rows 0..11.
    yellow = rgb(232, 176, 40)
    ink = rgb(38, 32, 26)
    img = blank(ink)
    d = ImageDraw.Draw(img)
    bevel(d, (2, 0, 13, 11), yellow, 1.25, 0.65)
    d.rectangle((7, 2, 8, 6), fill=ink)
    d.rectangle((7, 8, 8, 9), fill=ink)
    for x, y in ((3, 1), (12, 1), (3, 10), (12, 10)):
        d.point((x, y), fill=rgb(96, 82, 60))
    for x, y in ((4, 8), (5, 9), (11, 4)):
        d.point((x, y), fill=tone(yellow, 0.74))
    save(grain(img, rng, 4), "block", "warning_sign")


def pressure_cell(save):
    """The abyssal suit's power cell: a ribbed steel canister with a violet window."""
    steel = rgb(118, 122, 134)
    img = blank(size=(32, 32))
    d = ImageDraw.Draw(img)
    d.rectangle((10, 4, 21, 28), fill=rgb(20, 18, 24))
    bevel(d, (12, 2, 19, 5), rgb(196, 156, 78))
    bevel(d, (11, 6, 20, 27), steel)
    for y in (8, 24):
        bevel(d, (10, y, 21, y + 2), rgb(140, 100, 62))
    bevel(d, (13, 12, 18, 21), rgb(56, 34, 88), 0.6, 1.6)
    for y, k in ((14, 1.7), (17, 1.35), (19, 1.1)):
        d.line((14, y, 17, y), fill=tone((150, 100, 230), k / 1.2))
    d.point((14, 13), fill=rgb(240, 230, 255))
    save(img, "item", "pressure_cell")


# ---- worn armor -----------------------------------------------------------------------------------------------------
# Painted at twice the vanilla 64x32 layout, so a face has the same pixel size as the 32x32 item icons.

S = 2


def faces(u, v, w, h, depth):
    """The six face rectangles (x, y, width, height) of a player model box."""
    out = {"top": (u + depth, v, w, depth), "bottom": (u + depth + w, v, w, depth),
           "right": (u, v + depth, depth, h), "front": (u + depth, v + depth, w, h),
           "left": (u + depth + w, v + depth, depth, h), "back": (u + 2 * depth + w, v + depth, w, h)}
    return {k: tuple(n * S for n in r) for k, r in out.items()}


HEAD = faces(0, 0, 8, 8, 8)
BODY = faces(16, 16, 8, 12, 4)
ARM = faces(40, 16, 4, 12, 4)
LEG = faces(0, 16, 4, 12, 4)
SIDES = ("right", "front", "left", "back")

LEATHER = rgb(116, 74, 42)
BRASS = rgb(196, 156, 78)
STEEL = rgb(150, 156, 166)
RUBBER = rgb(44, 42, 44)


class Face:
    """Drawing in the coordinates of one face."""

    def __init__(self, d, rect):
        self.d = d
        self.x, self.y, self.w, self.h = rect

    def box(self, x0, y0, x1, y1):
        return (self.x + x0, self.y + y0, self.x + x1, self.y + y1)

    def fill(self, x0, y0, x1, y1, c):
        self.d.rectangle(self.box(x0, y0, x1, y1), fill=c)

    def plate(self, x0, y0, x1, y1, c, light=1.3, dark=0.62):
        bevel(self.d, self.box(x0, y0, x1, y1), c, light, dark)

    def line(self, x0, y0, x1, y1, c):
        self.d.line(self.box(x0, y0, x1, y1), fill=c)

    def dot(self, x, y, c):
        self.d.point((self.x + x, self.y + y), fill=c)

    def stud(self, x, y, c):
        stud(self.d, self.x + x, self.y + y, c)

    def cloth(self, c, y0=0, y1=None):
        """Fabric: lit at the top, darker towards the hem and the side edges, with a few creases."""
        y1 = self.h - 1 if y1 is None else y1
        for y in range(y0, y1 + 1):
            k = 1.12 - 0.26 * (y - y0) / max(1, y1 - y0)
            self.line(0, y, self.w - 1, y, tone(c, k))
        self.line(0, y0, 0, y1, tone(c, 0.82))
        self.line(self.w - 1, y0, self.w - 1, y1, tone(c, 0.78))
        self.line(0, y1, self.w - 1, y1, tone(c, 0.66))
        for i in range((y1 - y0) // 7):
            y = y0 + 4 + i * 7
            self.line(1 + i % 2, y, min(self.w - 2, 4 + i % 2), y + 1, tone(c, 0.82))


def worn(set_name, save):
    base = {"surveyor": rgb(176, 148, 102), "respirator": rgb(74, 70, 66), "thermal": rgb(206, 210, 216),
            "abyssal": rgb(108, 116, 128)}[set_name]
    upper = blank(size=(64 * S, 32 * S))
    d = ImageDraw.Draw(upper)
    head = {k: Face(d, r) for k, r in HEAD.items()}
    body = {k: Face(d, r) for k, r in BODY.items()}
    arm = {k: Face(d, r) for k, r in ARM.items()}
    leg = {k: Face(d, r) for k, r in LEG.items()}

    {"surveyor": surveyor, "respirator": respirator, "thermal": thermal, "abyssal": abyssal}[set_name](head, body, arm, base)
    boots(set_name, leg, base)

    lower = blank(size=(64 * S, 32 * S))
    d = ImageDraw.Draw(lower)
    body = {k: Face(d, r) for k, r in BODY.items()}
    leg = {k: Face(d, r) for k, r in LEG.items()}
    trousers(set_name, body, leg, base)

    rng = np.random.default_rng(ARMOR_SETS.index(set_name) + 1)
    rough = 4 if set_name in ("thermal", "abyssal") else 9
    save(grain(upper, rng, rough, rough), "entity", "equipment", "humanoid", set_name)
    save(grain(lower, rng, rough, rough), "entity", "equipment", "humanoid_leggings", set_name)


def surveyor(head, body, arm, canvas):
    # A brimmed brass hard hat with a lamp, leaving the face bare.
    hat = rgb(190, 150, 70)
    head["top"].plate(0, 0, 15, 15, hat)
    head["top"].plate(6, 0, 9, 15, tone(hat, 1.1))
    for name in SIDES:
        f = head[name]
        f.plate(0, 0, 15, 4, hat)
        f.plate(0, 4, 15, 5, tone(hat, 0.78))
        f.line(0, 6, 15, 6, tone(hat, 0.45))
        for x in (2, 12):
            f.stud(x, 2, hat)
    front = head["front"]
    front.plate(5, 0, 10, 5, STEEL)
    front.fill(6, 1, 9, 4, rgb(255, 216, 112))
    front.fill(7, 2, 8, 3, rgb(255, 250, 214))
    for name in ("right", "left"):
        head[name].line(6, 6, 9, 15, LEATHER)
        head[name].line(7, 6, 10, 15, tone(LEATHER, 0.7))
    # A canvas vest under a leather harness.
    for name in SIDES:
        body[name].cloth(canvas)
    body["top"].plate(0, 0, 15, 7, canvas)
    front, back = body["front"], body["back"]
    for f in (front, back):
        for x0, x1 in ((2, 4), (13, 11)):
            for off in range(3):
                f.line(x0 + off - 1, 0, x1 + off - 1, 17, tone(LEATHER, (1.3, 1.0, 0.65)[off]))
    front.plate(5, 8, 10, 12, BRASS)
    front.fill(7, 9, 8, 11, tone(BRASS, 0.55))
    for x in (1, 10):
        front.plate(x, 13, x + 4, 17, tone(canvas, 0.82))
        front.line(x, 14, x + 4, 14, tone(canvas, 0.55))
        front.dot(x + 2, 15, BRASS)
    back.plate(4, 3, 11, 13, tone(canvas, 0.86))
    back.line(4, 7, 11, 7, LEATHER)
    for name in SIDES:
        body[name].plate(0, 18, body[name].w - 1, 21, LEATHER)
        body[name].line(0, 22, body[name].w - 1, 23, tone(canvas, 0.6))
    front.plate(6, 18, 9, 21, BRASS)
    # Rolled sleeves and leather wrist wraps.
    for name in SIDES:
        f = arm[name]
        f.cloth(canvas, 0, 11)
        f.plate(0, 11, 7, 13, tone(canvas, 1.08))
        f.plate(0, 0, 7, 3, LEATHER)
        f.stud(3, 1, LEATHER)
    arm["top"].plate(0, 0, 7, 7, LEATHER)


def respirator(head, body, arm, cloth):
    # A hooded full mask with round lenses and two filter drums.
    head["top"].plate(0, 0, 15, 15, cloth)
    for name in SIDES:
        head[name].cloth(cloth)
    front = head["front"]
    front.plate(1, 3, 14, 15, tone(cloth, 0.72))
    for x in (2, 9):
        front.plate(x, 5, x + 4, 9, STEEL, 1.3, 0.5)
        front.fill(x + 1, 6, x + 3, 8, rgb(52, 68, 62))
        front.dot(x + 1, 6, rgb(190, 214, 200))
    front.plate(6, 9, 9, 13, RUBBER)
    for y in (10, 12):
        front.line(6, y, 9, y, tone(RUBBER, 0.55))
    for x in (0, 11):
        front.plate(x, 10, x + 4, 14, rgb(120, 112, 96))
        front.fill(x + 1, 11, x + 3, 13, rgb(78, 72, 62))
        front.dot(x + 2, 12, rgb(188, 178, 150))
    for name in ("right", "left"):
        head[name].line(0, 6, 15, 8, LEATHER)
        head[name].line(0, 7, 15, 9, tone(LEATHER, 0.65))
    head["back"].line(7, 0, 7, 15, tone(cloth, 0.65))
    # A long waxed coat with a high collar and webbing.
    for name in SIDES:
        body[name].cloth(cloth)
    body["top"].plate(0, 0, 15, 7, cloth)
    front, back = body["front"], body["back"]
    front.plate(2, 0, 13, 2, tone(cloth, 1.18))
    front.line(8, 3, 8, 23, tone(cloth, 0.5))
    front.line(7, 3, 7, 23, tone(cloth, 1.18))
    for y in (5, 9, 13):
        front.stud(9, y, BRASS)
    for x in (2, 12):
        front.line(x, 0, x, 17, LEATHER)
        front.line(x + 1, 0, x + 1, 17, tone(LEATHER, 0.65))
    front.plate(2, 7, 5, 12, rgb(120, 112, 96))
    front.line(3, 9, 4, 9, rgb(70, 64, 54))
    back.plate(3, 3, 12, 15, tone(cloth, 0.8))
    for x in (4, 9):
        back.plate(x, 5, x + 2, 13, rgb(120, 112, 96))
    for name in SIDES:
        body[name].plate(0, 17, body[name].w - 1, 20, LEATHER)
    front.plate(6, 17, 9, 20, BRASS)
    for name in SIDES:
        f = arm[name]
        f.cloth(cloth)
        f.plate(0, 18, 7, 20, LEATHER)
        f.fill(0, 21, 7, 23, tone(RUBBER, 0.9))
        f.line(0, 11, 7, 11, tone(cloth, 0.6))
    arm["top"].plate(0, 0, 7, 7, tone(cloth, 1.1))


def thermal(head, body, arm, suit):
    copper = rgb(196, 116, 64)
    coolant = rgb(96, 204, 255)
    # A sealed white hood with a dark visor in a copper bezel.
    head["top"].plate(0, 0, 15, 15, suit)
    head["top"].line(7, 0, 7, 15, tone(suit, 0.75))
    for name in SIDES:
        head[name].cloth(suit)
    front = head["front"]
    front.plate(1, 3, 14, 12, copper)
    front.plate(2, 4, 13, 11, rgb(40, 48, 66), 0.6, 1.4)
    front.line(3, 5, 6, 5, rgb(150, 190, 226))
    front.line(3, 6, 4, 6, rgb(110, 150, 196))
    front.plate(5, 13, 10, 15, tone(suit, 0.8))
    for x in (6, 8):
        front.line(x, 14, x, 14, tone(suit, 0.45))
    for name in ("right", "left"):
        head[name].plate(6, 6, 9, 10, copper)
        head[name].dot(7, 8, coolant)
    # A quilted jacket with coolant lines and a chest unit.
    for name in SIDES:
        f = body[name]
        f.cloth(suit)
        for y in (5, 11, 17):
            f.line(0, y, f.w - 1, y, tone(suit, 0.72))
            f.line(0, y + 1, f.w - 1, y + 1, tone(suit, 1.12))
    body["top"].plate(0, 0, 15, 7, suit)
    front, back = body["front"], body["back"]
    front.plate(4, 4, 11, 11, copper)
    front.plate(5, 5, 10, 10, rgb(44, 54, 72), 0.6, 1.4)
    front.line(6, 8, 9, 8, coolant)
    front.dot(6, 6, rgb(120, 255, 150))
    front.dot(9, 6, rgb(255, 120, 90))
    for x in (1, 14):
        front.line(x, 1, x, 17, coolant)
        front.dot(x, 4, rgb(214, 246, 255))
        front.dot(x, 12, rgb(214, 246, 255))
    for x in (3, 9):
        back.plate(x, 3, x + 3, 16, copper)
        back.line(x + 1, 4, x + 1, 15, tone(copper, 1.4))
        back.plate(x, 2, x + 3, 3, STEEL)
    for name in SIDES:
        body[name].plate(0, 19, body[name].w - 1, 22, copper)
    for name in SIDES:
        f = arm[name]
        f.cloth(suit)
        f.plate(0, 4, 7, 6, copper)
        f.line(0, 12, 7, 12, tone(suit, 0.72))
        f.plate(0, 17, 7, 19, copper)
        f.fill(0, 20, 7, 23, tone(suit, 0.55))
    arm["right"].line(3, 7, 3, 16, coolant)
    arm["top"].plate(0, 0, 7, 7, copper)


def abyssal(head, body, arm, iron):
    bronze = rgb(140, 100, 62)
    glow = rgb(90, 236, 232)
    under = rgb(46, 50, 60)
    # A riveted diving helm with a round port.
    head["top"].plate(0, 0, 15, 15, iron)
    head["top"].plate(4, 4, 11, 11, tone(iron, 1.1))
    for name in SIDES:
        f = head[name]
        f.plate(0, 0, 15, 15, iron)
        f.plate(0, 13, 15, 15, bronze)
        for x in (1, 7, 13):
            f.stud(x, 13, bronze)
    front = head["front"]
    front.plate(2, 2, 13, 12, bronze)
    front.plate(3, 3, 12, 11, rgb(24, 52, 64), 0.6, 1.5)
    front.line(4, 4, 7, 4, rgb(140, 214, 222))
    front.line(4, 5, 5, 5, rgb(100, 170, 184))
    front.line(8, 9, 11, 9, glow)
    for x in (2, 12):
        for y in (2, 11):
            front.stud(x, y, STEEL)
    for name in ("right", "left"):
        head[name].plate(4, 3, 11, 10, bronze)
        head[name].plate(6, 5, 9, 8, under)
        head[name].fill(7, 6, 8, 7, glow)
    # An exoskeleton: heavy plates over a dark under suit, with a glowing core and spine.
    for name in SIDES:
        body[name].cloth(under)
    body["top"].plate(0, 0, 15, 7, iron)
    front, back = body["front"], body["back"]
    front.plate(0, 0, 15, 4, iron)
    front.plate(1, 5, 6, 13, iron)
    front.plate(9, 5, 14, 13, iron)
    front.plate(5, 5, 10, 11, bronze)
    front.plate(6, 6, 9, 10, rgb(24, 52, 64), 0.6, 1.5)
    front.fill(7, 7, 8, 9, glow)
    front.dot(7, 7, rgb(220, 255, 252))
    for y in (14, 17):
        front.plate(4, y, 11, y + 2, tone(iron, 0.9))
    for x in (2, 12):
        front.stud(x, 1, iron)
        front.stud(x, 11, iron)
    back.plate(1, 1, 14, 14, iron)
    back.plate(6, 0, 9, 20, bronze)
    for y in range(2, 19, 4):
        back.fill(7, y, 8, y + 1, glow)
    for name in SIDES:
        body[name].plate(0, 20, body[name].w - 1, 23, bronze)
    for name in SIDES:
        f = arm[name]
        f.cloth(under)
        f.plate(0, 0, 7, 6, iron)
        f.stud(3, 2, iron)
        f.plate(1, 8, 6, 11, bronze)
        f.plate(0, 13, 7, 21, iron)
        f.line(3, 15, 3, 19, glow)
        f.plate(0, 21, 7, 23, tone(iron, 0.75))
    arm["top"].plate(0, 0, 7, 7, iron)
    arm["top"].plate(2, 2, 5, 5, bronze)


def boots(set_name, leg, base):
    color = {"surveyor": rgb(120, 76, 42), "respirator": rgb(52, 48, 46), "thermal": tone(base, 0.95),
             "abyssal": rgb(86, 92, 104)}[set_name]
    sole = rgb(38, 32, 28)
    for name in SIDES:
        f = leg[name]
        f.plate(0, 14, 7, 21, color)
        f.plate(0, 14, 7, 15, tone(color, 1.15))
        f.fill(0, 22, 7, 23, sole)
        for x in (1, 4, 6):
            f.dot(x, 23, tone(sole, 1.8))
        if set_name == "surveyor":
            f.line(0, 18, 7, 18, tone(color, 0.62))
            f.dot(3, 18, BRASS)
        elif set_name == "respirator":
            f.line(0, 17, 7, 17, RUBBER)
            f.line(0, 20, 7, 20, RUBBER)
        elif set_name == "thermal":
            f.line(0, 18, 7, 18, rgb(96, 204, 255))
            f.plate(0, 19, 7, 21, rgb(196, 116, 64))
        else:
            f.plate(0, 18, 7, 21, color)
            f.stud(1, 19, color)
            f.stud(5, 19, color)
    front = leg["front"]
    if set_name == "surveyor":
        for y in (16, 20):
            front.line(2, y, 5, y, rgb(214, 190, 140))
    else:
        front.plate(1, 19, 6, 21, tone(color, 1.15))
    leg["bottom"].fill(0, 0, 7, 7, sole)


def trousers(set_name, body, leg, base):
    color = {"surveyor": rgb(158, 130, 86), "respirator": rgb(66, 64, 60), "thermal": rgb(196, 200, 208),
             "abyssal": rgb(52, 58, 68)}[set_name]
    belt = {"surveyor": LEATHER, "respirator": LEATHER, "thermal": rgb(196, 116, 64), "abyssal": rgb(140, 100, 62)}[set_name]
    buckle = STEEL if set_name in ("thermal", "abyssal") else BRASS
    for name in SIDES:
        f = leg[name]
        f.cloth(color, 0, 19)
        if set_name == "surveyor":
            f.plate(1, 5, 6, 10, tone(color, 0.86))
            f.line(1, 6, 6, 6, tone(color, 0.6))
            f.plate(0, 12, 7, 15, LEATHER)
        elif set_name == "respirator":
            f.plate(1, 4, 6, 9, tone(color, 0.85))
            f.plate(0, 12, 7, 15, RUBBER)
            f.line(0, 18, 7, 18, LEATHER)
        elif set_name == "thermal":
            f.plate(0, 3, 7, 7, rgb(196, 116, 64))
            f.plate(0, 12, 7, 16, rgb(196, 116, 64))
            f.line(3, 8, 3, 11, rgb(96, 204, 255))
            f.line(0, 18, 7, 18, tone(color, 0.65))
        else:
            f.plate(0, 1, 7, 8, rgb(108, 116, 128))
            f.stud(3, 3, rgb(108, 116, 128))
            f.plate(1, 10, 6, 13, rgb(140, 100, 62))
            f.plate(0, 14, 7, 19, rgb(108, 116, 128))
            f.line(3, 15, 3, 18, rgb(90, 236, 232))
    for name in SIDES:
        f = body[name]
        f.cloth(color, 16, 23)
        f.plate(0, 16, f.w - 1, 19, belt)
    body["front"].plate(6, 16, 9, 19, buckle)
    body["front"].line(8, 20, 8, 23, tone(color, 0.55))
    body["back"].line(8, 20, 8, 23, tone(color, 0.55))


# ---- the mod logo ---------------------------------------------------------------------------------------------------

def logo(path):
    """A headframe over a shaft cut through the five layers of rock, down to a molten glow."""
    rng = np.random.default_rng(3)
    img = blank(rgb(22, 18, 30), (64, 64))
    d = ImageDraw.Draw(img)
    for y in range(20):
        d.line((0, y, 63, y), fill=rgb(22 + y * 4, 18 + y * 2, 34 + y))
    for x, y in ((6, 4), (14, 9), (52, 6), (58, 13), (44, 3), (9, 15)):
        d.point((x, y), fill=rgb(230, 226, 214))
    layers = [rgb(188, 172, 140), rgb(96, 98, 106), rgb(132, 82, 66), rgb(66, 62, 60), rgb(40, 30, 54)]
    top = 20
    for i, c in enumerate(layers):
        y0 = top + i * 9
        d.rectangle((0, y0, 63, 63), fill=c)
        for x in range(64):
            edge = int(rng.integers(0, 3))
            d.line((x, y0, x, y0 + edge), fill=tone(c, 1.25))
        for _ in range(26):
            x, y = int(rng.integers(0, 62)), int(rng.integers(y0 + 3, y0 + 9))
            d.line((x, y, x + int(rng.integers(1, 3)), y), fill=tone(c, float(rng.choice([0.7, 1.22]))))
    for x, y, c in ((8, 33, rgb(110, 220, 220)), (53, 41, rgb(255, 150, 60)), (12, 51, rgb(240, 200, 90)),
                    (50, 57, rgb(196, 130, 255))):
        d.rectangle((x, y, x + 1, y + 1), fill=c)
        d.point((x + 2, y - 1), fill=tone(c, 0.8))
    # The shaft, widening into the glow.
    for y in range(20, 64):
        half = 7 + (1 if y % 9 in (0, 1) else 0)
        heat = max(0.0, (y - 40) / 23)
        d.line((32 - half, y, 31 + half, y), fill=rgb(14 + 240 * heat * heat, 10 + 120 * heat ** 3, 16 + 20 * heat))
        d.point((31 - half, y), fill=rgb(20, 14, 18))
        d.point((32 + half, y), fill=rgb(20, 14, 18))
    for y in (27, 36, 45):
        d.point((27, y), fill=rgb(255, 220, 120))
        d.point((36, y + 4), fill=rgb(255, 220, 120))
    # The headframe.
    steel, lit = rgb(130, 136, 148), rgb(190, 196, 208)
    for x0, x1 in ((21, 27), (42, 36)):
        d.line((x0, 19, x1, 3), fill=steel, width=2)
    d.line((27, 3, 36, 3), fill=lit, width=2)
    d.line((23, 14, 40, 14), fill=steel)
    d.line((25, 9, 38, 14), fill=steel)
    d.line((38, 9, 25, 14), fill=steel)
    d.ellipse((28, 4, 35, 11), outline=lit)
    d.point((31, 7), fill=lit)
    d.point((32, 7), fill=lit)
    d.line((31, 11, 31, 27), fill=rgb(210, 200, 170))
    bevel(d, (28, 27, 35, 33), rgb(176, 132, 64))
    d.rectangle((30, 29, 33, 31), fill=rgb(255, 224, 130))
    d.rectangle((0, 63, 63, 63), fill=rgb(24, 16, 24))
    img.resize((256, 256), Image.NEAREST).save(path)
