"""Draws the tooltip icon font (D-474): 8x8 white glyphs, tinted by the text colour in game.

    python3 tools/tooltip_icons.py      writes assets/typeomegalib/textures/font/tooltip_icons.png and font/tooltip_icons.json
"""
import json, pathlib
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/typeomegalib"
# name, glyph rows ('#' white, '+' half grey for shading)
GLYPHS = [
 ("parallels", ["..#.....", ".##.....", "########", ".##.....", ".....##.", "########", ".....##.", ".....#.."]),
 ("eu",        ["....###.", "...###..", "..###...", ".######.", "...###..", "..###...", ".##.....", ".#......"]),
 ("heat",      ["...#....", "...##...", "..###.#.", ".####.#.", ".######.", "###++###", "##++++##", ".######."]),
 ("time",      ["########", ".#++++#.", "..#++#..", "...##...", "...##...", "..#..#..", ".#.++.#.", "########"]),
 ("speed",     ["........", "#..#....", ".#..#...", "..#..#..", "..#..#..", ".#..#...", "#..#....", "........"]),
 ("fluid",     ["..###...", "..#.#...", "..#.#...", ".#...#..", "#+++++#.", "#+++++#.", "#+++++#.", ".#####.."]),
 ("bonus",     ["...#....", "..###...", ".#####..", "#######.", "..###...", "..###...", "..###...", "........"]),
 ("malus",     ["........", "..###...", "..###...", "..###...", "#######.", ".#####..", "..###...", "...#...."]),
 ("overclock", ["...#....", "...#....", "..#.#...", "##...##.", ".#...#..", "..#.#...", ".#.#.#..", "#.....#."]),
 ("perfect",   ["...#....", "...#....", "..###...", "#######.", ".#####..", "..###...", ".##.##..", "#.....#."]),
 ("mechanic",  ["...#....", "..#+#...", ".#+++#..", "#+++++#.", ".#+++#..", "..#+#...", "...#....", "........"]),
 ("scale",     ["..###...", ".#...#..", "#.#.#.#.", "#..#..#.", "#.#.#.#.", ".#...#..", "..###...", "........"]),
 ("item",      [".######.", "#+++++##", "#######.", "#.#..#..", "#.####..", "#.#..#..", "#######.", "........"]),
 ("pollution", ["..##....", ".#++#.#.", "#++++#+#", "#++++++#", ".######.", "...#....", "..#.....", ".#......"]),
 ("guide",     ["#######.", "#+#++++#", "#+#+##+#", "#+#++++#", "#+#+##+#", "#+#++++#", "#######.", "........"]),
 ("warning",   ["...#....", "..#+#...", "..#+#...", ".#+#+#..", ".#+#+#..", "#+++++#.", "#++#++#.", "#######."]),
]
img = Image.new("RGBA", (8 * len(GLYPHS), 8), (0, 0, 0, 0))
for i, (_, rows) in enumerate(GLYPHS):
    assert len(rows) == 8 and all(len(r) == 8 for r in rows), _
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "#": img.putpixel((8 * i + x, y), (255, 255, 255, 255))
            elif c == "+": img.putpixel((8 * i + x, y), (150, 150, 150, 255))
img.save(ROOT / "textures/font/tooltip_icons.png")
chars = "".join(chr(0xE000 + i) for i in range(len(GLYPHS)))
json.dump({"providers": [{"type": "bitmap", "file": "typeomegalib:font/tooltip_icons.png", "ascent": 7, "height": 8,
                          "chars": [chars]}]}, open(ROOT / "font/tooltip_icons.json", "w"), indent=1)
img.resize((img.width * 8, 64), Image.NEAREST).save("/tmp/claude-1000/tooltip_icons_x8.png")
print(len(GLYPHS), "glyphs:", ", ".join(g[0] for g in GLYPHS))
