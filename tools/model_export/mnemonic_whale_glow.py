"""Repaint the Mnemonic Whale's emissive layer as engram script (2026-12-10).

The whale carries memory, so its glow is written in the Loom's engram glyphs (textures/block/engrams): upright stems,
forked or hooked at the head and ending in a small cross, standing side by side and joined by a faint thread, as a
weave is read. Glyphs are set in loose rows on every skin face of the whale's own texture (its opaque pixels), so the
UV layout is untouched and the script runs along the flanks, back and flukes; the eye glints already painted stay. The
colours are the layer's own violet with paler cores. A look only: MnemonicWhaleRenderer draws the sheet as before.

    python tools/model_export/mnemonic_whale_glow.py [--check]
"""

import argparse
import io
import zlib
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
DIR = ROOT / "src/main/resources/assets/hemomancy/textures/entity/mnemonic_whale"
BASE = DIR / "model_mnemonic_whale.png"
GLOW = DIR / "model_mnemonic_whale_glow.png"
# The pre-engram layer, kept beside the generator so a rerun starts from the same eye glints.
SOURCE = ROOT / "tools/model_export/mnemonic_whale_glow_source.png"

STROKE = (165, 92, 172, 168)
CORE = (214, 168, 232, 214)
THREAD = (130, 74, 160, 70)

# Engram glyphs, 5 wide and 7 tall, in the weave's own hand: stems, forks, hooks, and the cross at the foot.
GLYPHS = [
    ["..x..", "..x..", "..x..", "..x..", ".xxx.", "..x..", "....."],
    ["x...x", "x...x", "xxxxx", "x...x", "x...x", ".x.x.", "....."],
    ["x...x", ".x.x.", "..x..", "..x..", ".xxx.", "..x..", "....."],
    ["xx...", ".x...", ".x.x.", ".x.x.", ".xxxx", "...x.", "....."],
    ["..x..", ".x.x.", "x...x", "..x..", "..x..", ".xxx.", "..x.."],
    ["x.x..", "x.x..", "xxx.x", "..x.x", "..xxx", "..x..", "....."],
]


def faces(base):
    """Rectangles of solid skin: each row run of opaque pixels grown down while it stays opaque, merged by origin."""
    w, h = base.size
    alpha = [[base.getpixel((x, y))[3] > 200 for x in range(w)] for y in range(h)]
    used = [[False] * w for _ in range(h)]
    rects = []
    for y in range(h):
        x = 0
        while x < w:
            if not alpha[y][x] or used[y][x]:
                x += 1
                continue
            x1 = x
            while x1 < w and alpha[y][x1] and not used[y][x1]:
                x1 += 1
            y1 = y
            while y1 < h and all(alpha[y1][i] and not used[y1][i] for i in range(x, x1)):
                y1 += 1
            for yy in range(y, y1):
                for xx in range(x, x1):
                    used[yy][xx] = True
            rects.append((x, y, x1 - x, y1 - y))
            x = x1
    return rects


def paint(base, source):
    glow = Image.new("RGBA", base.size, (0, 0, 0, 0))
    # Keep the old layer's glints round the eyes (the darkest skin pixels); the rest is rewritten.
    w, h = base.size
    eyes = [(x, y) for y in range(h) for x in range(w)
            if base.getpixel((x, y))[3] > 200 and sum(base.getpixel((x, y))[:3]) < 90]
    for ex, ey in eyes:
        for y in range(max(0, ey - 2), min(h, ey + 3)):
            for x in range(max(0, ex - 2), min(w, ex + 3)):
                if source.getpixel((x, y))[3] > 0:
                    glow.putpixel((x, y), source.getpixel((x, y)))
    for fx, fy, fw, fh in faces(base):
        if fw < 9 or fh < 10:
            continue
        seed = zlib.crc32(f"{fx},{fy}".encode())
        row_gap = 11
        for row, gy in enumerate(range(fy + 2, fy + fh - 7, row_gap)):
            gx = fx + 2 + (seed >> (row % 8)) % 3
            placed = []
            index = seed + row * 7
            while gx + 5 <= fx + fw - 2:
                # About one place in three is left blank, so a row reads as script and not a frieze.
                if (index * 2654435761 >> 7) % 3:
                    glyph = GLYPHS[index % len(GLYPHS)]
                    for j, line in enumerate(glyph):
                        for i, cell in enumerate(line):
                            if cell == "x":
                                core = j in (2, 3) and i in (1, 2, 3)
                                glow.putpixel((gx + i, gy + j), CORE if core else STROKE)
                    placed.append(gx)
                gx += 7
                index += 1
            if len(placed) > 1:
                # The weave's thread, faint, along the glyphs' feet.
                for x in range(placed[0], placed[-1] + 5):
                    if glow.getpixel((x, gy + 6))[3] == 0:
                        glow.putpixel((x, gy + 6), THREAD)
    return glow


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if not SOURCE.exists():
        SOURCE.write_bytes(GLOW.read_bytes())
    image = paint(Image.open(BASE).convert("RGBA"), Image.open(SOURCE).convert("RGBA"))
    out = io.BytesIO()
    image.save(out, format="PNG")
    data = out.getvalue()
    if args.check:
        if GLOW.read_bytes() != data:
            parser.exit(1, "Stale Mnemonic Whale glow\n")
        print("Verified the Mnemonic Whale glow.")
        return
    GLOW.write_bytes(data)
    print("Wrote the Mnemonic Whale glow.")


if __name__ == "__main__":
    main()
