"""Generate the 64x32 worn Crasis Gauge atlas for CrasisGaugeModel at 16 texels per block.

The three plate islands and two bands follow vanilla box UVs. The small facing pieces share
material swatches. The radar renderer samples the white texel at (63, 31).
"""
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/hemomancy/textures/entity/crasis_gauge.png"

BONE = "#d6cab0"
BONE_LIGHT = "#e2d7bd"
BONE_DARK = "#a8987c"
IRON = "#2a282c"
IRON_LIGHT = "#58545c"
IRON_EDGE = "#403844"
LACQUER = "#521131"
GLASS = "#102a23"
SINEW = "#987063"
SEEP = "#8e2239"
BLOOD = "#bb3745"


def texture():
    image = Image.new("RGBA", (64, 32))
    draw = ImageDraw.Draw(image)

    # Bone fronts, the outer plate, and their dark cut ends.
    draw.rectangle((0, 0, 7, 4), BONE_DARK)
    draw.rectangle((8, 0, 15, 4), BONE_DARK)
    draw.rectangle((16, 0, 23, 7), BONE_DARK)
    draw.rectangle((0, 1, 3, 4), BONE)
    draw.rectangle((12, 1, 15, 4), BONE)
    draw.rectangle((19, 3, 22, 7), BONE)
    draw.line((1, 1, 1, 2), BONE_LIGHT)
    draw.line((14, 2, 14, 3), BONE_LIGHT)
    draw.line((21, 4, 21, 6), BONE_LIGHT)

    # Elbow and flared wrist band. The cap and seam catch the red-violet cast of the iron.
    for u in (0, 24):
        draw.rectangle((u, 8, u + 20, 13), IRON)
        draw.line((u, 9, u + 10, 9), IRON_EDGE)
        draw.line((u + 2, 11, u + 7, 11), IRON_EDGE)
        for x in (6, 11, 16):
            draw.point((u + x, 13), IRON_LIGHT)

    # The channel crosses the front plate and feeds the gasket from the wrist end.
    draw.line((27, 13, 34, 13), SEEP)
    draw.line((0, 4, 2, 4), SEEP)
    draw.line((19, 7, 20, 7), SEEP)
    draw.line((20, 6, 20, 7), BLOOD)

    draw.rectangle((44, 0, 48, 2), SINEW)
    draw.point((46, 1), BONE_DARK)

    # The flat case tiers each share one swatch across their stepped bars.
    draw.rectangle((0, 16, 10, 22), IRON_EDGE)
    draw.rectangle((0, 21, 10, 22), IRON)
    draw.rectangle((12, 16, 21, 22), LACQUER)
    draw.rectangle((24, 16, 32, 22), GLASS)

    draw.rectangle((34, 16, 38, 18), IRON)
    draw.point((35, 17), IRON_LIGHT)
    draw.point((36, 17), SEEP)
    draw.rectangle((40, 16, 42, 18), BLOOD)
    draw.rectangle((48, 16, 50, 18), BONE_LIGHT)
    draw.point((63, 31), "#ffffff")
    return image


if __name__ == "__main__":
    texture().save(OUT)
    print("wrote", OUT.name)
