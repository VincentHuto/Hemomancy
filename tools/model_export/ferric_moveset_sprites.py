"""Sprites for the blood moveset, stage 3 (Ferric): the Ferric Recoil memory overlay.

The overlay keeps to the frame the other memory overlays use (columns and rows 4 to 11, the four corner pixels clear) in
the hematic iron palette of the Ferric memories (Iron Retort, Sanguine Magnetism): a face on the left as a dark iron
line, a boot-sole print (ball, arch, heel) pressed against it with two beads of bright blood at the contact, and a
pale chevron thrown off to the right, the push away from the face. Hematic iron and blood only, no copper.

    python tools/model_export/ferric_moveset_sprites.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MEMORIES = ROOT / 'src/main/resources/assets/hemomancy/textures/item/memories'

# Hematic iron (memory_iron_retort_overlay, memory_sanguine_magnetism_overlay): pale edge, iron, shadow; and the bright
# blood of memory_blood_needle_overlay, which reads on the red memory base where the dark clot does not.
FERRIC = {'A': (227, 235, 223), 'B': (161, 180, 188), 'C': (100, 115, 129), 'E': (245, 108, 131)}

GLYPHS = {
    # The face, the sole pressed to it with blood at the contact, and the push thrown off it.
    'memory_ferric_recoil_overlay': [
        '.....C.AB.......',
        '....C.ABBC......',
        '....CE.BC.A.....',
        '....C..BC..A....',
        '....C..C..A.....',
        '....CE.BC.......',
        '....C..BC.......',
        '.....C..........',
    ],
}


def overlays():
    for name, rows in GLYPHS.items():
        image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for dy, row in enumerate(rows):
            for x, key in enumerate(row):
                if key != '.':
                    image.putpixel((x, 4 + dy), FERRIC[key] + (255,))
        image.save(MEMORIES / f'{name}.png')
        print('wrote', name)


if __name__ == '__main__':
    overlays()
