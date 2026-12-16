"""The logo: a mine cage hanging in a shaft cut through the five layers, drawn as 32 x 32 pixel art on the studio's night tile.

Run from the repository root: python branding/source/make_icon.py
Writes branding/icon/icon_<size>.png and hollowcrust_logo.png. All art is original.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[1] / "icon"

# base, light, dark for each layer, top to bottom
LAYERS = [
    ((203, 190, 162), (229, 219, 194), (160, 146, 119)),  # fractured limestone
    ((95, 97, 108), (128, 131, 145), (62, 63, 74)),       # columnar basalt
    ((150, 100, 84), (187, 134, 112), (108, 68, 58)),     # thermal gneiss
    ((105, 54, 48), (145, 80, 66), (70, 34, 33)),         # compressed slag
    ((46, 28, 72), (76, 49, 112), (26, 15, 43)),          # core obsidian
]
TOPS = [6, 11, 16, 21, 25, 30]
SHAFT = [(10, 21), (10, 21), (9, 22), (9, 22), (8, 23)]


def draw():
    rng = random.Random(7)
    im = Image.new("RGBA", (32, 32))
    px = im.load()
    for y in range(32):
        t = y / 31
        for x in range(32):
            px[x, y] = tuple(int(a + (b - a) * t) for a, b in zip((26, 24, 48), (15, 14, 26))) + (255,)
    for i, (base, light, dark) in enumerate(LAYERS):
        lo, hi = SHAFT[i]
        for y in range(TOPS[i], TOPS[i + 1]):
            for x in range(2, 30):
                if lo <= x <= hi:
                    px[x, y] = (10, 8, 16, 255)
                    continue
                c = base
                r = rng.random()
                if y == TOPS[i]:
                    c = light
                elif y == TOPS[i + 1] - 1 or x in (lo - 1, hi + 1):
                    c = dark
                elif r < .16:
                    c = light
                elif r < .30:
                    c = dark
                px[x, y] = c + (255,)
    # ore glints in the walls, and lava seams in the obsidian
    for x, y, c in [(5, 8, (40, 38, 44)), (26, 9, (40, 38, 44)), (4, 13, (226, 150, 110)), (27, 14, (226, 150, 110)),
                    (6, 18, (255, 226, 140)), (25, 19, (255, 226, 140)), (4, 23, (224, 60, 50)), (27, 22, (224, 60, 50)),
                    (5, 27, (110, 226, 220)), (26, 28, (110, 226, 220))]:
        px[x, y] = c + (255,)
        px[x + 1, y] = c + (255,)
    for x, y in [(3, 29), (4, 28), (7, 26), (24, 26), (28, 26), (29, 27)]:
        px[x, y] = (242, 121, 38, 255)
    # headframe over the shaft
    gold, hi, lo = (242, 179, 61), (255, 226, 140), (178, 116, 32)
    for x in range(9, 23):
        px[x, 2] = hi + (255,)
    for y in range(3, 6):
        px[10, y] = gold + (255,)
        px[21, y] = lo + (255,)
    for x, y in [(11, 4), (12, 3), (20, 4), (19, 3), (15, 3), (16, 3)]:
        px[x, y] = gold + (255,)
    # cable
    for y in range(4, 14):
        px[15, y] = (169, 164, 200, 255)
        px[16, y] = (110, 105, 140, 255)
    # lamp glow in the shaft
    for y in range(11, 26):
        for x in range(10, 22):
            d = ((x - 15.5) ** 2 + (y - 18) ** 2) ** .5
            if d < 7.5 and px[x, y][:3] == (10, 8, 16):
                k = (1 - d / 7.5) * .55
                px[x, y] = (int(10 + 232 * k), int(8 + 160 * k), int(16 + 45 * k), 255)
    # the cage
    for x in range(12, 20):
        px[x, 14] = hi + (255,)
        px[x, 22] = lo + (255,)
    px[11, 15] = px[20, 15] = gold + (255,)
    for y in range(15, 22):
        for x in range(12, 20):
            px[x, y] = gold + (255,) if x in (12, 19) else (34, 26, 30, 255)
        px[14, y] = lo + (255,)
        px[17, y] = lo + (255,)
    for x, y in [(15, 16), (16, 16), (15, 17), (16, 17)]:
        px[x, y] = (255, 248, 210, 255)
    for x in range(13, 19):
        px[x, 20] = gold + (255,)
    # stepped corners
    for dx, dy in [(0, 0), (1, 0), (2, 0), (0, 1), (0, 2)]:
        for x, y in [(dx, dy), (31 - dx, dy), (dx, 31 - dy), (31 - dx, 31 - dy)]:
            px[x, y] = (0, 0, 0, 0)
    return im


OUT.mkdir(parents=True, exist_ok=True)
art = draw()
for size in (32, 64, 128, 256, 512, 1024):
    art.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png", optimize=True)
art.resize((512, 512), Image.NEAREST).save(OUT / "hollowcrust_logo.png", optimize=True)
print("wrote", OUT)
