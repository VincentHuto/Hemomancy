"""Texture for the worn Titration Bandolier (TitrationBandolierModel, 32 x 32).

A lacquered oxblood strap with stitched edges, a hematic iron buckle, bone stoppers, a pale
liquid the layer tints with each Temper's colour, and thin glass. No brass or copper: this is
blood-side gear.

Box UV regions match TitrationBandolierModel.createBodyLayer:
  strap    box(2,16,1) at (0,0)   -> 6 x 17
  shoulder box(2,1,6)  at (8,0)   -> 16 x 7
  buckle   box(3,3,1)  at (8,8)   -> 8 x 4
  loop     box(1,1,1)  at (8,13)  -> 4 x 2
  stopper  box(1,1,1)  at (12,13) -> 4 x 2
  liquid   box(1,2,1)  at (16,13) -> 4 x 3
  glass    box(1,3,1)  at (20,13) -> 4 x 4

Run: python tools/model_export/titration_bandolier.py
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/hemomancy/textures/entity/titration_bandolier.png"

LEATHER = (58, 20, 22)
LEATHER_DARK = (40, 13, 15)
STITCH = (112, 52, 50)
IRON = (43, 36, 38)
IRON_LIGHT = (91, 74, 76)
BONE = (216, 204, 176)
BONE_DARK = (176, 160, 130)


def jitter(rng, colour, amount):
    return tuple(max(0, min(255, c + rng.randint(-amount, amount))) for c in colour)


def fill(img, rng, x0, y0, w, h, colour, amount=0, alpha=255):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            img.putpixel((x, y), jitter(rng, colour, amount) + (alpha,))


def main():
    rng = random.Random(1128)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))

    # Strap: leather with a stitch line down both long edges of every face.
    fill(img, rng, 0, 0, 6, 17, LEATHER, 5)
    for y in range(1, 17):
        if y % 2 == 0:  # the front face is columns u+1..u+2
            img.putpixel((1, y), STITCH + (255,))
            img.putpixel((2, y), jitter(rng, LEATHER_DARK, 3) + (255,))
    # Shoulder pad: same leather, darker where it bends over the shoulder.
    fill(img, rng, 8, 0, 16, 7, LEATHER, 5)
    for x in range(8, 24):
        img.putpixel((x, 6), jitter(rng, LEATHER_DARK, 3) + (255,))
        if x % 2 == 0:
            img.putpixel((x, 1), STITCH + (255,))
    # Buckle: hematic iron frame with a lit upper edge and a dark tongue.
    fill(img, rng, 8, 8, 8, 4, IRON, 4)
    for x in range(8, 16):
        img.putpixel((x, 9), jitter(rng, IRON_LIGHT, 4) + (255,))
    img.putpixel((10, 10), LEATHER_DARK + (255,))
    img.putpixel((11, 10), LEATHER_DARK + (255,))
    # Loops: a darker band of leather round each vial.
    fill(img, rng, 8, 13, 4, 2, LEATHER_DARK, 3)
    # Stoppers: bone, worn darker at the sides.
    fill(img, rng, 12, 13, 4, 2, BONE, 6)
    for x in range(12, 16):
        img.putpixel((x, 14), jitter(rng, BONE_DARK, 4) + (255,))
    # Liquid: pale and near-grey so the layer's Temper tint reads true; the top face is the meniscus.
    fill(img, rng, 16, 13, 4, 3, (205, 205, 205), 6)
    for x in range(17, 18):
        img.putpixel((x, 13), (240, 240, 240, 255))
    for x in range(16, 20):
        img.putpixel((x, 15), (170, 170, 170, 255))
    # Glass: mostly clear, a lit edge and a rim at the neck.
    fill(img, rng, 20, 13, 4, 4, (214, 226, 230), 4, alpha=70)
    for y in range(14, 17):
        img.putpixel((21, y), (245, 250, 252, 150))
    for x in range(20, 24):
        img.putpixel((x, 14), (230, 238, 242, 120))

    OUT.parent.mkdir(parents=True, exist_ok=True)
    img.save(OUT)
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
