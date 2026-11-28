"""Sprites for the blood moveset, stage 3 (Animus): the Hematic Tide and Hematic Slab memory overlays.

Both keep to the frame the other memory overlays use (columns and rows 4 to 11, the four corner pixels clear) in the
Animus palette of the Blood Lash, Tendon Line and Living Land overlays (living_land_sprites.py).

    python tools/model_export/animus_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MEMORIES = ROOT / 'src/main/resources/assets/hemomancy/textures/item/memories'

# Animus palette (memory_tendon_line_overlay): pale flesh, clotted blood, blood, bright blood; plus earth for the ground.
ANIMUS = {'A': (255, 199, 166), 'B': (173, 52, 78), 'C': (234, 60, 60), 'D': (245, 108, 131),
          'E': (126, 98, 82), 'F': (88, 66, 58)}

GLYPHS = {
    # A crest of blood curling over and rolling along a level of earth.
    'memory_hematic_tide_overlay': [
        '.......CDA......',
        '......C..DA.....',
        '.....CB...A.....',
        '....CBB...D.....',
        '....BCCB.CD.....',
        '....BBCCCCB.....',
        '.....FFFFFF.....',
    ],
    # An upright slab of blood standing out of the floor, a bright seam down its face.
    'memory_hematic_slab_overlay': [
        '......DCCD......',
        '......CBBC......',
        '......CDBC......',
        '......CBDC......',
        '......CBBC......',
        '.....BCBBCB.....',
        '....FFEEEEFF....',
    ],
}


def overlays():
    for name, rows in GLYPHS.items():
        image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for dy, row in enumerate(rows):
            for x, key in enumerate(row):
                if key != '.':
                    image.putpixel((x, 4 + dy), ANIMUS[key] + (255,))
        image.save(MEMORIES / f'{name}.png')
        print('wrote', name)


if __name__ == '__main__':
    overlays()
