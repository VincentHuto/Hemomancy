"""Paint the Whale Song's two small icons (2026-12-10), pixel by pixel.

- textures/mob_effect/mnemonic_drowning.png, 18x18: the mark of the whale sin in the effect icons' own manner (a bold
  dark-outlined token, two or three tones, filling the frame): a disc of deep, lightless water closing over a carved
  ambergris whale going down tail last, its red runes still lit, a thread of bubbles rising from it.
- textures/item/memories/memory_living_harpoon_overlay.png, 16x16: the harpoon as the memory overlays draw their
  forms (a small pale pictogram on the ring): a diagonal shaft with its one-sided bearded head (the hole by its back,
  the beard and lug hanging below), its chain looped off the socket.

    python tools/model_export/harpoon_icons.py [--check]
"""

import argparse
import io
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/hemomancy/textures"
EFFECT = TEXTURES / "mob_effect/mnemonic_drowning.png"
OVERLAY = TEXTURES / "item/memories/memory_living_harpoon_overlay.png"

WHALE = [
    "...........AA.",
    ".AAAAAA...AaA.",
    "AeaaaaaAA.AaA.",
    "AaarararaAAA..",
    "AaaaaaaaaaA...",
    ".AAAAAAAAA....",
]


# Drawn inside the ring's eight-pixel window (x and y 4 to 11, its four corners left clear), as every overlay is.
OVERLAY_ROWS = """
................
................
................
................
..........P.....
.........PPP....
........PhPP....
.......pP.P.....
......p.P.......
.....p..........
....c.c.........
.....cc.........
................
................
................
................
"""


def paint(rows, size, palette):
    image = Image.new("RGBA", size, (0, 0, 0, 0))
    lines = [line for line in rows.strip("\n").splitlines()]
    for y, line in enumerate(lines[:size[1]]):
        for x, cell in enumerate(line[:size[0]]):
            if cell in palette:
                image.putpixel((x, y), palette[cell] + (255,))
    return image


def drowning():
    """A disc of lightless water, a wavering surface line near its top, the whale sunk below it and bubbles rising."""
    image = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    outline, deep, deeper, surface, bubble = (14, 16, 26), (28, 40, 66), (18, 26, 46), (70, 96, 134), (132, 162, 196)
    whale = {"A": (118, 108, 94), "a": (224, 212, 184), "r": (236, 50, 40), "e": (40, 30, 28)}
    for y in range(18):
        for x in range(18):
            d = ((x - 8.5) ** 2 + (y - 8.5) ** 2) ** 0.5
            if d > 8.6:
                continue
            if d > 7.6:
                image.putpixel((x, y), outline + (255,))
            else:
                image.putpixel((x, y), (deep if y < 11 else deeper) + (255,))
    for x in range(3, 15):
        image.putpixel((x, 3 + (x // 2) % 2), surface + (255,))
    for x, y in ((4, 7), (5, 5)):
        image.putpixel((x, y), bubble + (255,))
    for j, line in enumerate(WHALE):
        for i, cell in enumerate(line):
            if cell in whale:
                image.putpixel((2 + i, 8 + j), whale[cell] + (255,))
    return image


def overlay():
    return paint(OVERLAY_ROWS, (16, 16), {
        "h": (96, 26, 34),        # the hole pierced by the back
        "P": (244, 196, 188),     # the bearded head
        "p": (226, 150, 150),     # the shaft
        "c": (236, 168, 168),     # the chain, looped off the socket
    })


def png(image):
    out = io.BytesIO()
    image.save(out, format="PNG")
    return out.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    stale = []
    for path, data in ((EFFECT, png(drowning())), (OVERLAY, png(overlay()))):
        if not path.is_file() or path.read_bytes() != data:
            if args.check:
                stale.append(str(path.relative_to(ROOT)))
            else:
                path.write_bytes(data)
    if stale:
        parser.exit(1, "Stale harpoon icons:\n" + "\n".join(stale) + "\n")
    print("Verified" if args.check else "Painted", "the harpoon icons.")


if __name__ == "__main__":
    main()
