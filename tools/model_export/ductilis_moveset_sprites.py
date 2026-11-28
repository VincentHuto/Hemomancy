"""Sprites for the blood moveset, stage 3 (Ductilis): the Saltatory Conduction memory overlay.

The overlay keeps to the frame the other memory overlays use (columns and rows 4 to 11, the four corner pixels clear) in
the Ductilis palette of the Synaptic Jolt overlay: two nodes of a nerve, each a small cross of signal gold, the pale
arc the signal leaps between them, rising from the lower left to the upper right, and the nerve's broken sheath in the
shadow gold beneath. The same PNG is the manipulation icon (`ManipulationIconResolver` reads the overlay).

    python tools/model_export/ductilis_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MEMORIES = ROOT / 'src/main/resources/assets/hemomancy/textures/item/memories'

# Ductilis palette (memory_synaptic_jolt_overlay): pale signal, signal gold, and its shadow.
DUCTILIS = {'A': (255, 240, 172), 'B': (222, 184, 78), 'C': (159, 120, 60)}

GLYPHS = {
    # The signal run: a pale arc leaping from a node at the lower left to a node at the upper right, over the dark
    # nerve it rides (its sheath, in the shadow gold, broken at the nodes). Bolder than the first cut, to sit beside
    # Synaptic Jolt and Synaptic Storm at their weight.
    'memory_saltatory_conduction_overlay': [
        '......B.',
        '.....BAB',
        '...AA.B.',
        '..A.....',
        '.B......',
        'BAB.....',
        '.B......',
        '..C.C.C.',
    ],
}


def overlays():
    for name, rows in GLYPHS.items():
        image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for dy, row in enumerate(rows):
            for dx, key in enumerate(row):
                if key != '.':
                    image.putpixel((4 + dx, 4 + dy), DUCTILIS[key] + (255,))
        image.save(MEMORIES / f'{name}.png')
        print('wrote', name)


if __name__ == '__main__':
    overlays()
