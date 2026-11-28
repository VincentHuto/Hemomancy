"""Sprites for the blood moveset, stage 3 (Congeatio): the Glacial Course memory overlay.

The overlay keeps to the frame the other memory overlays use (columns and rows 4 to 11, the four corner pixels clear) in
the Congeatio palette of the Glacial Grasp overlay: a skate's runner laid on the slant, its toe curled up at the top
right, and the scored track it leaves trailing off to the bottom left. Pale rime and cold blue only.

    python tools/model_export/congeatio_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MEMORIES = ROOT / 'src/main/resources/assets/hemomancy/textures/item/memories'

# Congeatio palette (memory_glacial_grasp_overlay): pale rime and cold blue.
CONGEATIO = {'A': (213, 242, 250), 'B': (134, 201, 227)}

GLYPHS = {
    # A skate runner on the slant, toe curled, and its scored track behind it.
    'memory_glacial_course_overlay': [
        '.....AA.',
        '....ABBA',
        '...ABBA.',
        '..ABBA..',
        '.ABBA...',
        'B.AA....',
        '.B......',
        '..B.....',
    ],
}


def overlays():
    for name, rows in GLYPHS.items():
        image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for dy, row in enumerate(rows):
            for dx, key in enumerate(row):
                if key != '.':
                    image.putpixel((4 + dx, 4 + dy), CONGEATIO[key] + (255,))
        image.save(MEMORIES / f'{name}.png')
        print('wrote', name)


if __name__ == '__main__':
    overlays()
