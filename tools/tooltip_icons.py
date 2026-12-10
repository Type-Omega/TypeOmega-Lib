"""Draws the tooltip icon font (D-474): 32x32 coloured glyphs shown 8 pixels tall, sharp at GUI scale 2-4.

The icons carry their own colours (like the new GTNH tooltips); TooltipArg draws them white so the text colour does not
tint them. FLUID_TINT has a white liquid and is tinted on purpose with a fluid's own colour.

    python3 tools/tooltip_icons.py [preview.png]
writes assets/typeomegalib/textures/font/tooltip_icons.png and font/tooltip_icons.json; with an argument also a
large preview sheet.
"""
import json, math, pathlib, sys
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/typeomegalib"
S = 32          # glyph size in the texture
K = 8           # supersampling
W = S * K       # drawing canvas
OUT = (14, 14, 18, 255)  # outline: reads on the dark tooltip background and on light EMI panels


def P(*pts):
    """Points from a 0..32 grid to the canvas."""
    return [(x * K, y * K) for x, y in pts]


def outlined(d, kind, pts, fill, width=2.2):
    """Shape with a dark outline drawn first, slightly larger."""
    w = int(width * K)
    if kind == "poly":
        d.polygon(pts, fill=OUT)
        d.line(pts + [pts[0]], fill=OUT, width=w * 2, joint="curve")
        d.polygon(pts, fill=fill)
    elif kind == "ellipse":
        (x0, y0), (x1, y1) = pts
        d.ellipse([x0 - w, y0 - w, x1 + w, y1 + w], fill=OUT)
        d.ellipse([x0, y0, x1, y1], fill=fill)


def star_pts(cx, cy, r0, r1, n=5, rot=-90):
    pts = []
    for i in range(n * 2):
        r = r0 if i % 2 == 0 else r1
        a = math.radians(rot + i * 180 / n)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return P(*pts)


def arrow(d, y, left, colour, light):
    """Horizontal arrow at row y pointing left or right."""
    if left:
        pts = P((3, y), (11, y - 6), (11, y - 2.5), (28, y - 2.5), (28, y + 2.5), (11, y + 2.5), (11, y + 6))
    else:
        pts = P((29, y), (21, y - 6), (21, y - 2.5), (4, y - 2.5), (4, y + 2.5), (21, y + 2.5), (21, y + 6))
    outlined(d, "poly", pts, colour)
    d.line(P((8 if left else 6, y - 1), (26 if left else 22, y - 1)), fill=light, width=K)


def parallels(d):
    arrow(d, 10, False, (255, 178, 30), (255, 230, 140))
    arrow(d, 22, True, (230, 140, 10), (255, 210, 110))


def eu(d):
    pts = P((19, 2), (6, 18), (15, 18), (11, 30), (26, 12), (17, 12), (22, 2))
    outlined(d, "poly", pts, (80, 225, 255))
    d.polygon(P((19, 5), (10, 16.5), (16.5, 16.5), (14, 24), (22, 13.5), (15.5, 13.5)), fill=(200, 250, 255))


def heat(d):
    outer = P((16, 2), (21, 9), (26, 14), (27, 21), (23, 28), (16, 30), (9, 28), (5, 21), (6, 14), (10, 10), (12, 15),
              (14, 8))
    outlined(d, "poly", outer, (230, 50, 30))
    d.polygon(P((16, 9), (21, 16), (22, 22), (19, 27), (13, 27), (10, 22), (11, 17), (13, 19)), fill=(255, 140, 20))
    d.polygon(P((16, 17), (19, 22), (17.5, 26), (14.5, 26), (13, 22)), fill=(255, 235, 120))


def time(d):
    frame = (150, 120, 80)
    outlined(d, "poly", P((7, 5), (25, 5), (17.5, 16), (25, 27), (7, 27), (14.5, 16)), (215, 235, 245))
    d.polygon(P((10, 7.5), (22, 7.5), (16, 14)), fill=(255, 205, 50))
    d.polygon(P((16, 20), (22.5, 25.5), (9.5, 25.5)), fill=(255, 205, 50))
    d.line(P((16, 14), (16, 25)), fill=(255, 220, 90), width=K)
    for y in (3, 27):
        outlined(d, "poly", P((5, y), (27, y), (27, y + 3), (5, y + 3)), frame)


def speed(d):
    for x0, c in ((3, (40, 190, 200)), (14, (110, 235, 240))):
        outlined(d, "poly", P((x0, 4), (x0 + 6, 4), (x0 + 15, 16), (x0 + 6, 28), (x0, 28), (x0 + 9, 16)), c)


def flask(d, liquid, foam):
    outlined(d, "poly", P((12, 3), (20, 3), (20, 11), (28, 26), (26, 30), (6, 30), (4, 26), (12, 11)), (200, 225, 240))
    d.polygon(P((8.5, 19), (23.5, 19), (26.5, 26), (25, 28.5), (7, 28.5), (5.5, 26)), fill=liquid)
    d.line(P((8.5, 19), (23.5, 19)), fill=foam, width=K)
    d.rectangle([11 * K, 2 * K, 21 * K, 4.5 * K], fill=(110, 90, 70))
    d.line(P((13.5, 6), (13.5, 11)), fill=(255, 255, 255), width=K)


def fluid(d):
    flask(d, (40, 110, 255), (130, 190, 255))


def fluid_tint(d):
    flask(d, (255, 255, 255), (235, 235, 235))


def bonus(d):
    outlined(d, "poly", P((16, 2), (29, 16), (21, 16), (21, 30), (11, 30), (11, 16), (3, 16)), (80, 230, 90))
    d.line(P((16, 6), (16, 26)), fill=(190, 255, 190), width=int(1.5 * K))


def malus(d):
    outlined(d, "poly", P((16, 30), (29, 16), (21, 16), (21, 2), (11, 2), (11, 16), (3, 16)), (200, 30, 40))
    d.line(P((16, 6), (16, 26)), fill=(255, 120, 120), width=int(1.5 * K))


def overclock(d):
    outlined(d, "poly", star_pts(16, 17, 14, 6), (255, 215, 40))
    d.polygon(star_pts(16, 17, 8, 3.5), fill=(255, 245, 170))


def perfect(d):
    outlined(d, "poly", star_pts(16, 17, 14, 6), (70, 220, 90))
    d.polygon(star_pts(16, 17, 8, 3.5), fill=(200, 255, 200))


def mechanic(d):
    outlined(d, "poly", P((16, 2), (29, 16), (16, 30), (3, 16)), (235, 90, 220))
    d.polygon(P((16, 2), (29, 16), (16, 16)), fill=(255, 160, 245))
    d.polygon(P((16, 30), (3, 16), (16, 16)), fill=(170, 40, 160))
    d.polygon(P((16, 9), (23, 16), (16, 23), (9, 16)), fill=(255, 210, 250))


def scale(d):
    outlined(d, "ellipse", P((11, 11), (21, 21)), (190, 120, 255))
    for rot in (0, 60, 120):
        pts = []
        for i in range(48):
            a = 2 * math.pi * i / 48
            x, y = 13 * math.cos(a), 5 * math.sin(a)
            r = math.radians(rot)
            pts.append((16 + x * math.cos(r) - y * math.sin(r), 16 + x * math.sin(r) + y * math.cos(r)))
        d.line(P(*pts) + P(pts[0]), fill=(150, 80, 230), width=int(1.6 * K))
    d.ellipse([13.5 * K, 13.5 * K, 18.5 * K, 18.5 * K], fill=(240, 220, 255))


def item(d):
    outlined(d, "poly", P((16, 3), (29, 9), (29, 23), (16, 29), (3, 23), (3, 9)), (170, 170, 180))
    d.polygon(P((16, 3), (29, 9), (16, 15), (3, 9)), fill=(235, 235, 240))
    d.polygon(P((16, 15), (29, 9), (29, 23), (16, 29)), fill=(130, 130, 145))
    d.line(P((16, 15), (16, 29)), fill=OUT, width=K)


def pollution(d):
    for (x, y, r), c in (((10, 19, 7), (110, 100, 90)), ((20, 18, 8), (130, 120, 105)), ((15, 11, 7), (150, 140, 125)),
                         ((22, 25, 5), (95, 88, 80))):
        outlined(d, "ellipse", P((x - r, y - r), (x + r, y + r)), c)
    d.ellipse([12 * K, 8 * K, 16 * K, 11 * K], fill=(185, 175, 160))


def guide(d):
    outlined(d, "poly", P((4, 4), (27, 4), (27, 28), (4, 28)), (170, 90, 40))
    d.rectangle([8 * K, 6 * K, 25 * K, 26 * K], fill=(245, 238, 215))
    d.rectangle([4 * K, 4 * K, 8 * K, 28 * K], fill=(130, 60, 25))
    for y in (10, 14, 18, 22):
        d.line(P((11, y), (22, y)), fill=(140, 130, 110), width=K)


def warning(d):
    outlined(d, "poly", P((16, 2), (30, 28), (2, 28)), (255, 205, 30))
    d.rectangle([14.5 * K, 10 * K, 17.5 * K, 20 * K], fill=OUT)
    d.rectangle([14.5 * K, 22 * K, 17.5 * K, 25 * K], fill=OUT)


def steam(d):
    for (x, y, r), c in (((10, 22, 6), (210, 220, 232)), ((22, 22, 6), (210, 220, 232)),
                         ((16, 17, 7.5), (226, 232, 240))):
        outlined(d, "ellipse", P((x - r, y - r), (x + r, y + r)), c)
    d.rectangle([10 * K, 20 * K, 22 * K, 28 * K], fill=(226, 232, 240))
    d.line(P((10, 28), (22, 28)), fill=OUT, width=int(2.2 * K))
    d.line(P((12, 11), (10, 7), (14, 4), (17, 2)), fill=OUT, width=int(4.5 * K), joint="curve")
    d.line(P((12, 11), (10, 7), (14, 4), (17, 2)), fill=(245, 158, 11), width=int(2.4 * K), joint="curve")


def wireless(d):
    for box, w, c in ((((4, 6), (28, 30)), 3.2, (56, 189, 248)),
                      (((9, 12), (23, 26)), 3.0, (125, 211, 252))):
        (x0, y0), (x1, y1) = P(*box)
        d.arc([x0, y0, x1, y1], 215, 325, fill=OUT, width=int((w + 2.2) * K))
        d.arc([x0, y0, x1, y1], 215, 325, fill=c, width=int(w * K))
    outlined(d, "ellipse", P((12.5, 20.5), (19.5, 27.5)), (80, 225, 255))


def laser(d):
    d.line(P((3, 27), (22, 8)), fill=OUT, width=int(6.8 * K))
    d.line(P((3, 27), (22, 8)), fill=(239, 68, 68), width=int(4.2 * K))
    d.line(P((3, 27), (22, 8)), fill=(254, 202, 202), width=int(1.6 * K))
    outlined(d, "poly", star_pts(24, 8, 7.5, 2.8, n=4, rot=0), (253, 224, 71))


def multi_amp(d):
    pts1 = P((14, 3), (4, 17), (11, 17), (8, 29), (19, 14), (12, 14))
    pts2 = P((24, 3), (14, 17), (21, 17), (18, 29), (29, 14), (22, 14))
    outlined(d, "poly", pts1, (80, 225, 255), width=1.9)
    outlined(d, "poly", pts2, (251, 191, 36), width=1.9)


def coil(d):
    for y, c in ((4, (249, 115, 22)), (13.5, (251, 146, 60)), (23, (234, 88, 12))):
        outlined(d, "poly", P((6, y), (26, y), (26, y + 5), (6, y + 5)), c, width=1.8)
        d.line(P((8, y + 1.5), (24, y + 1.5)), fill=(255, 220, 170), width=K)


def casing(d):
    outlined(d, "poly", P((4, 4), (28, 4), (28, 28), (4, 28)), (148, 163, 184))
    d.rectangle([8 * K, 8 * K, 24 * K, 24 * K], fill=(100, 116, 139), outline=OUT, width=int(1.4 * K))
    for cx, cy in ((7, 7), (25, 7), (7, 25), (25, 25)):
        d.ellipse([cx * K - 1.6 * K, cy * K - 1.6 * K, cx * K + 1.6 * K, cy * K + 1.6 * K], fill=(226, 232, 240))


def thread(d):
    outlined(d, "poly", P((4, 4), (28, 4), (28, 28), (4, 28)), (51, 65, 85))
    for (x, y), c in (((7.5, 7.5), (56, 189, 248)), ((17.5, 7.5), (192, 132, 252)),
                      ((7.5, 17.5), (74, 222, 128)), ((17.5, 17.5), (251, 191, 36))):
        outlined(d, "poly", P((x, y), (x + 7, y), (x + 7, y + 7), (x, y + 7)), c, width=1.4)


def mode(d):
    outlined(d, "poly", P((5, 13), (5, 7), (19, 7), (19, 3), (28, 9.5), (19, 16), (19, 12), (9, 12), (9, 13)),
             (251, 191, 36), width=1.8)
    outlined(d, "poly", P((27, 19), (27, 25), (13, 25), (13, 29), (4, 22.5), (13, 16), (13, 20), (23, 20), (23, 19)),
             (56, 189, 248), width=1.8)


def efficiency(d):
    outlined(d, "ellipse", P((4.5, 4.5), (13.5, 13.5)), (74, 222, 128), width=1.8)
    outlined(d, "ellipse", P((18.5, 18.5), (27.5, 27.5)), (74, 222, 128), width=1.8)
    d.line(P((25, 7), (7, 25)), fill=OUT, width=int(6.0 * K))
    d.line(P((25, 7), (7, 25)), fill=(134, 239, 172), width=int(3.2 * K))


def lock(d):
    (x0, y0), (x1, y1) = P((9, 3), (23, 19))
    d.arc([x0, y0, x1, y1], 180, 360, fill=OUT, width=int(5.4 * K))
    d.arc([x0, y0, x1, y1], 180, 360, fill=(203, 213, 225), width=int(3.0 * K))
    outlined(d, "poly", P((6, 13), (26, 13), (26, 28), (6, 28)), (245, 158, 11))
    d.ellipse([13.5 * K, 18 * K, 18.5 * K, 23 * K], fill=OUT)


def star(d):
    outlined(d, "poly", star_pts(16, 16, 14, 4.5, n=4, rot=-90), (253, 224, 71))
    d.ellipse([13 * K, 13 * K, 19 * K, 19 * K], fill=(255, 255, 255))


def bio(d):
    outlined(d, "poly", P((6, 26), (7, 17), (12, 10), (19, 6), (26, 6), (25, 14), (20, 21), (13, 25)),
             (74, 222, 128))
    d.line(P((8, 24), (21, 11)), fill=(22, 101, 52), width=int(2.2 * K))


# Order = TooltipIcon ordinals; FLUID_TINT was added after 0.9.0, so it goes last.
GLYPHS = [("parallels", parallels), ("eu", eu), ("heat", heat), ("time", time), ("speed", speed), ("fluid", fluid),
          ("bonus", bonus), ("malus", malus), ("overclock", overclock), ("perfect", perfect), ("mechanic", mechanic),
          ("scale", scale), ("item", item), ("pollution", pollution), ("guide", guide), ("warning", warning),
          ("fluid_tint", fluid_tint), ("steam", steam), ("wireless", wireless), ("laser", laser),
          ("multi_amp", multi_amp), ("coil", coil), ("casing", casing), ("thread", thread), ("mode", mode),
          ("efficiency", efficiency), ("lock", lock), ("star", star), ("bio", bio)]

sheet = Image.new("RGBA", (S * len(GLYPHS), S), (0, 0, 0, 0))
for i, (_, draw) in enumerate(GLYPHS):
    big = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    draw(ImageDraw.Draw(big))
    sheet.paste(big.resize((S, S), Image.LANCZOS), (S * i, 0))
sheet.save(ROOT / "textures/font/tooltip_icons.png")
chars = "".join(chr(0xE000 + i) for i in range(len(GLYPHS)))
json.dump({"providers": [{"type": "bitmap", "file": "typeomegalib:font/tooltip_icons.png", "ascent": 7, "height": 8,
                          "chars": [chars]}]}, open(ROOT / "font/tooltip_icons.json", "w"), indent=1)
if len(sys.argv) > 1:
    prev = Image.new("RGBA", (sheet.width * 4, S * 4 * 2), (16, 0, 16, 255))
    prev.paste(sheet.resize((sheet.width * 4, S * 4), Image.NEAREST), (0, 0))
    small = sheet.resize((sheet.width // 2, S // 2), Image.LANCZOS)  # GUI scale 2
    prev.paste(small.resize((sheet.width * 4, S * 4), Image.NEAREST), (0, S * 4))
    prev.save(sys.argv[1])
print(len(GLYPHS), "glyphs:", ", ".join(g[0] for g in GLYPHS))
