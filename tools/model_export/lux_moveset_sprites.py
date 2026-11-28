"""Sprites for the blood moveset, stage 3 (Lux): the Specular Pane memory overlay.

The overlay keeps to the frame the other memory overlays use (columns and rows 4 to 11, the four corner pixels clear) in
the Lux palette of the Hematic Flare and Radiant Wake overlays: a hollow kite-shaped pane of light rimmed pale above and
rose below, one white glint on its face, held up on a red vein from the forearm below.

    python tools/model_export/lux_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MEMORIES = ROOT / 'src/main/resources/assets/hemomancy/textures/item/memories'

# Lux palette (memory_hematic_flare_overlay): rose rim, pale light, white core, and the red of the blood vein.
LUX = {'A': (230, 183, 203), 'B': (255, 240, 215), 'C': (255, 255, 255), 'R': (234, 60, 60)}

GLYPHS = {
    # A kite of light on its vein: a hollow pane rimmed pale above and rose below (a mirror, not a lamp), one white glint
    # on its face, and the red vein climbing out of the forearm into its base.
    'memory_specular_pane_overlay': [
        '...B....',
        '..BCB...',
        '.B.C.B..',
        'B.....B.',
        '.A.R.A..',
        '..ARA...',
        '...A....',
        '..R.....',
    ],
}


def overlays():
    for name, rows in GLYPHS.items():
        image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for dy, row in enumerate(rows):
            for dx, key in enumerate(row):
                if key != '.':
                    image.putpixel((4 + dx, 4 + dy), LUX[key] + (255,))
        image.save(MEMORIES / f'{name}.png')
        print('wrote', name)


if __name__ == '__main__':
    overlays()
