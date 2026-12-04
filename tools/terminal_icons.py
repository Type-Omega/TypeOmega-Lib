"""Builds the Omega Terminal icon atlas (D-479) from Majesticons line SVGs (MIT, tools/icons/majesticons/LICENSE).

Each SVG is rasterized white at 128 px with rsvg-convert and scaled to 32x32; the game tints it.

    python3 tools/terminal_icons.py [preview.png]
writes assets/typeomegalib/textures/gui/terminal_icons.png (one row; the order is TerminalIcon's).
"""
import io, pathlib, subprocess, sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[1]
SRC = ROOT / "tools/icons/majesticons"
OUT = ROOT / "src/main/resources/assets/typeomegalib/textures/gui/terminal_icons.png"
S = 32
# TerminalIcon order -> Majesticons line icon
ICONS = [("operation", "monitor"), ("telemetry", "pulse"), ("manual", "book-open"), ("star", "shooting-star"),
         ("links", "link"), ("fullscreen", "maximize"), ("dossier", "folder"), ("power", "lightning-bolt"),
         ("warning", "alert-circle"), ("structure", "box"), ("budget", "scale-light"), ("chart", "analytics"),
         ("settings", "settings-cog"), ("back", "chevron-left"), ("orbit", "planet-ring-2")]

sheet = Image.new("RGBA", (S * len(ICONS), S), (0, 0, 0, 0))
for i, (_, name) in enumerate(ICONS):
    svg = (SRC / f"{name}-line.svg").read_text().replace("currentColor", "#ffffff")
    png = subprocess.run(["rsvg-convert", "-w", "128", "-h", "128"], input=svg.encode(), capture_output=True,
                         check=True).stdout
    sheet.paste(Image.open(io.BytesIO(png)).convert("RGBA").resize((S, S), Image.LANCZOS), (S * i, 0))
OUT.parent.mkdir(parents=True, exist_ok=True)
sheet.save(OUT)
if len(sys.argv) > 1:
    prev = Image.new("RGBA", (sheet.width * 3, S * 3), (14, 22, 38, 255))
    prev.alpha_composite(sheet.resize((sheet.width * 3, S * 3), Image.LANCZOS))
    prev.save(sys.argv[1])
print(len(ICONS), "icons:", ", ".join(f"{a}={b}" for a, b in ICONS))
