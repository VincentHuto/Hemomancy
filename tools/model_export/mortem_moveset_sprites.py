"""Memory overlays for Mortem's two new moveset memories (blood moveset, stage 3).

Dead Pledge: a bone tally of four short strokes crossed by a red stroke, two dark knots under it.
Gravewalk: a pale hand hooked out of a dark furrow, two drops beside the wrist and bone clods below.

Mortem palette, as the Hemorrhage, Grave Debt and Fruiting Contagion overlays use it. Each glyph sits in the
8 by 8 well (pixels 4 to 11) with the four corners clear, alpha 0 or 255 only (MemoryOverlayResourceTest).

Run from the repository root:  python tools/model_export/mortem_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/hemomancy/textures/item/memories")

PALETTE = {
    "b": (221, 217, 177, 255),  # bone
    "r": (234, 60, 60, 255),    # blood
    "d": (101, 112, 71, 255),   # rot, dark
    "g": (165, 182, 116, 255),  # rot, pale
    "s": (86, 104, 70, 255),    # soil
}

GLYPHS = {
    # Four short bone strokes, one red stroke struck across them, two dark knots under the tally: as light a glyph as
    # Hemorrhage's and Grave Debt's, so the Summa frame does not crowd it.
    "memory_dead_pledge_overlay": [
        "........",
        ".......r",
        "b.b.b.r.",
        "b.b.brb.",
        "b.b.r.b.",
        "b.brb.b.",
        "..r.....",
        "....d.d.",
    ],
    # A pale hand hooked out of a dark furrow, its wrist through the soil, two drops beside it and bone clods below.
    "memory_gravewalk_overlay": [
        ".g...g..",
        ".g.g.g..",
        ".ggggg..",
        "..ggg...",
        "...g....",
        "r..g..r.",
        "sssgsss.",
        "..b..b..",
    ],
}


def draw(rows):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 8, row
        for x, key in enumerate(row):
            if key == ".":
                continue
            corner = x in (0, 7) and y in (0, 7)
            assert not corner, f"corner pixel set at {x},{y}"
            image.putpixel((4 + x, 4 + y), PALETTE[key])
    return image


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, rows in GLYPHS.items():
        draw(rows).save(OUT / f"{name}.png")
        print("wrote", OUT / f"{name}.png")


if __name__ == "__main__":
    main()
