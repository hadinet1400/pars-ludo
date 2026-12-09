"""Renders the board layout with the same geometry the app uses, for review."""
from PIL import Image, ImageDraw
import math

N, CELL = 15, 56
S = N * CELL
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

GOLD, GOLD_D, GOLD_L = (224, 180, 74), (161, 116, 28), (246, 218, 140)
CREAM, WOOD = (253, 241, 216), (94, 51, 32)
RED, GREEN, YELLOW, BLUE = (216, 69, 58), (62, 155, 87), (232, 185, 60), (53, 112, 184)

d.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(CELL * 0.65), fill=WOOD)
d.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(CELL * 0.65), outline=GOLD_D, width=int(CELL * 0.10))
ins = int(CELL * 0.18)
d.rounded_rectangle([ins, ins, S - 1 - ins, S - 1 - ins], radius=int(CELL * 0.5), fill=CREAM, outline=GOLD_D, width=2)

ring = [
    (6, 1), (6, 2), (6, 3), (6, 4), (6, 5),
    (5, 6), (4, 6), (3, 6), (2, 6), (1, 6), (0, 6),
    (0, 7), (0, 8),
    (1, 8), (2, 8), (3, 8), (4, 8), (5, 8),
    (6, 9), (6, 10), (6, 11), (6, 12), (6, 13), (6, 14),
    (7, 14), (8, 14),
    (8, 13), (8, 12), (8, 11), (8, 10), (8, 9),
    (9, 8), (10, 8), (11, 8), (12, 8), (13, 8), (14, 8),
    (14, 7), (14, 6),
    (13, 6), (12, 6), (11, 6), (10, 6), (9, 6),
    (8, 5), (8, 4), (8, 3), (8, 2), (8, 1), (8, 0),
    (7, 0), (6, 0),
]


def tile(x, y, fill, outline, width=2):
    o = int(CELL * 0.05)
    d.rounded_rectangle([x + o, y + o, x + CELL - o - 1, y + CELL - o - 1],
                        radius=int(CELL * 0.22), fill=fill, outline=outline, width=width)


for color, row, col in [(RED, 0, 0), (GREEN, 0, 9), (YELLOW, 9, 9), (BLUE, 9, 0)]:
    o = int(CELL * 0.18)
    box = [col * CELL + o, row * CELL + o, col * CELL + 6 * CELL - o, row * CELL + 6 * CELL - o]
    d.rounded_rectangle(box, radius=int(CELL * 0.62),
                        fill=tuple(int(c * 0.22 + 253 * 0.78) for c in color), outline=GOLD_D, width=2)
    cx, cy = (box[0] + box[2]) // 2, (box[1] + box[3]) // 2
    rad = int((box[2] - box[0]) * 0.39)
    d.ellipse([cx - rad, cy - rad, cx + rad, cy + rad], outline=color, width=3)
    for i in range(12):
        a = math.radians(i * 30)
        dx, dy = math.cos(a) * rad * 0.9, math.sin(a) * rad * 0.9
        d.ellipse([cx + dx - CELL * 0.045, cy + dy - CELL * 0.045,
                   cx + dx + CELL * 0.045, cy + dy + CELL * 0.045], fill=color)
    for (sr, sc) in [(row + 1, col + 1), (row + 1, col + 4), (row + 4, col + 1), (row + 4, col + 4)]:
        px, py, rr = (sc + 0.5) * CELL, (sr + 0.5) * CELL, CELL * 0.40
        d.ellipse([px - rr, py - rr, px + rr, py + rr], fill=(40, 25, 15), outline=GOLD, width=3)

for i, (c, r) in enumerate(ring):
    seat = [RED, GREEN, YELLOW, BLUE][i // 13]
    if i % 13 == 0:
        tile(c * CELL, r * CELL, seat, GOLD_D)
        nxt = ring[(i + 1) % 52]
        ang = math.atan2(nxt[1] - r, nxt[0] - c)
        cx, cy, L = (c + 0.5) * CELL, (r + 0.5) * CELL, CELL * 0.24
        pts = [(cx + math.cos(ang) * L * dd - math.sin(ang) * L * off,
                cy + math.sin(ang) * L * dd + math.cos(ang) * L * off)
               for dd, off in [(1, 0), (-0.35, -0.85), (0.05, 0), (-0.35, 0.85)]]
        d.polygon(pts, fill=(255, 255, 255))
    else:
        tile(c * CELL, r * CELL, (255, 255, 255), (190, 150, 90))

homes = {
    RED: [(7, c) for c in range(1, 5)],
    GREEN: [(r, 7) for r in range(1, 5)],
    YELLOW: [(7, c) for c in range(13, 9, -1)],
    BLUE: [(r, 7) for r in range(13, 9, -1)],
}
for color, cells in homes.items():
    for idx, (c, r) in enumerate(cells):
        a = 0.22 + idx * 0.10
        tile(c * CELL, r * CELL, tuple(int(CREAM[j] * (1 - a) + color[j] * a) for j in range(3)), GOLD_D)

L, T, side = 6 * CELL, 6 * CELL, 3 * CELL
mid = (L + side // 2, T + side // 2)
d.polygon([(L, T), (L + side, T), mid], fill=GREEN)
d.polygon([(L + side, T), (L + side, T + side), mid], fill=YELLOW)
d.polygon([(L + side, T + side), (L, T + side), mid], fill=BLUE)
d.polygon([(L, T + side), (L, T), mid], fill=RED)

r = int(CELL * 1.12)
d.ellipse([mid[0] - r, mid[1] - r, mid[0] + r, mid[1] + r], fill=(30, 15, 7), outline=GOLD, width=4)

doors = {RED: (7, 4), GREEN: (4, 7), YELLOW: (7, 10), BLUE: (10, 7)}
for color, (dr, dc) in doors.items():
    cx, cy = dc + 0.5, dr + 0.5
    for slot in range(4):
        dx, dy = (slot % 2 - 0.5) * 0.38, (slot // 2 - 0.5) * 0.38
        px, py, rr = (cx + dx) * CELL, (cy + dy) * CELL, CELL * 0.185
        d.ellipse([px - rr, py - rr, px + rr, py + rr], fill=color, outline=GOLD_L, width=2)

# die placeholder
r = int(CELL * 1.05)
d.ellipse([mid[0] - r, mid[1] - r, mid[0] + r, mid[1] + r], fill=(250, 245, 232), outline=GOLD_D, width=3)

img.convert("RGB").save("/project/docs/board-preview.png")
print("saved")
