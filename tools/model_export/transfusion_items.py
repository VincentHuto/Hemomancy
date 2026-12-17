"""Item icons for temperament transfusion: Hollow Hide, Insatiate Vellum, the Vellum Transfusion Sac (empty and
filled), the Titration Cannula and the Engorged Tick (empty and full).

Each icon is a 16 x 16 grid of material letters. A material is drawn light on a cell whose upper or left neighbour is
outside its shape and dark on a cell whose lower or right neighbour is, then every empty cell beside the shape takes
the dark outline. Detail letters (veins, creases, stitches, gloss) are drawn flat over that. The hide, the vellum and
the empty sac are drained and bloodless, the colour of the blood that is missing; the filled sac flushes through,
deepest where the blood sits. The empty tick is small, slack and opaque; the full one is a blood bag, its skin
stretched almost clear (drawn part-transparent) over the blood, the head and legs small against it. Legs are thin
letters that cast no outline. Hematic iron and bone only: no copper, brass or silver.

    python tools/model_export/transfusion_items.py            # write the icons
    python tools/model_export/transfusion_items.py --preview  # also build/transfusion_items_preview.png
"""
import argparse

from PIL import Image

from export_scriptorium_upgrades import ASSETS, ROOT

OUT = ASSETS / 'textures/item'
SIZE = 16
OUTLINE = (38, 24, 28, 255)

# Shaded materials: (light, base, dark).
MATERIALS = {
    # The hide: ash and dried grey-brown, the colour drained out of it.
    'h': ((196, 186, 170), (166, 154, 138), (122, 110, 98)),
    # Cured vellum: smoother and warmer, still bloodless.
    'w': ((230, 222, 204), (206, 196, 176), (166, 154, 134)),
    # The vellum's back, where a corner curls up.
    'u': ((188, 176, 154), (172, 160, 140), (138, 126, 106)),
    # The vellum of a full sac, flushed by the blood behind it.
    'p': ((232, 170, 164), (204, 128, 124), (158, 84, 86)),
    # Blood showing through, and where it sits deepest.
    'b': ((198, 48, 58), (164, 26, 40), (118, 14, 30)),
    'B': ((132, 18, 34), (104, 10, 28), (72, 6, 20)),
    # Hematic iron and bone.
    'i': ((150, 140, 150), (102, 90, 102), (60, 50, 62)),
    'e': ((236, 226, 202), (210, 196, 166), (152, 136, 110)),
    # Sinew cord: dried red-brown.
    's': ((150, 70, 60), (116, 48, 42), (80, 30, 28)),
    # The tick's chitin: the Lantern Tick's dark red-brown.
    't': ((96, 54, 52), (64, 34, 36), (40, 20, 24)),
    # A full tick's skin, stretched almost clear: part-transparent, faintly rose with the blood behind it.
    'q': ((246, 222, 222, 150), (226, 176, 180, 130), (190, 120, 128, 170)),
}

# Flat details drawn over the shaded shape.
DETAILS = {
    'v': (126, 106, 104),   # a drained vessel left in the hide, empty and grey
    'c': (190, 150, 148),   # a capillary in the vellum, faintly rose where it wants blood
    'k': (150, 138, 118),   # a crease in slack vellum
    'g': (248, 214, 208),   # gloss on a taut, full bladder
    'x': (96, 38, 36),      # a sinew stitch
    'r': (176, 24, 40),     # a bead of blood
    'n': (170, 156, 164),   # the needle, hematic iron drawn fine and bright
    'm': (120, 72, 70),     # a tick's mouthparts
    'z': (36, 16, 20),      # a fold in a slack, unfed tick
    'l': (150, 156, 96),    # the tick's lantern spot, dull when it has not fed
    'o': (238, 206, 208, 120),  # skin so stretched it is nearly clear
    'G': (255, 244, 244, 200),  # a hard shine on the stretched skin, like plastic
    'K': (222, 178, 184, 190),  # a stretch mark where the skin has thinned
    'S': (206, 58, 70),     # the blood's level, where it meets the clear skin above it
    'V': (96, 8, 24),       # a vessel of the tick's own, dark in the blood
}

# Thin letters: drawn flat, and cast no outline (a tick's legs).
THIN = {
    'L': (84, 46, 46),
}

ICONS = {
    # A flayed hide stretched out: neck at the top, four limb flaps, a short tail, empty vessels branching through it.
    'hollow_hide': [
        '................',
        '......hhhh......',
        '..hh..hhhh..hh..',
        '.hhhhhhhvhhhhhh.',
        '.hhhhhhhvhhhhhh.',
        '..hhhvhhvhhvhh..',
        '...hhhvhvhvhh...',
        '...hhhhvvvhhh...',
        '...hhhhhvhhhh...',
        '...hhhvhvhvhh...',
        '..hhhvhhvhhvhh..',
        '.hhhhhhhvhhhhhh.',
        '.hhhh.hhhhh.hhh.',
        '..hh...hhh...hh.',
        '.......hh.......',
        '................',
    ],
    # A cured sheet with its corner curling up, and faint capillaries that want filling.
    'insatiate_vellum': [
        '................',
        '................',
        '..wwwwwwwwwww...',
        '..wwwwwwwwcwww..',
        '..wwwwwwwcwwww..',
        '..wwwcwwcwwwww..',
        '..wwwwccwwwcww..',
        '..wwwwcwwwcwww..',
        '..wwwcwccccwww..',
        '..wwcwcwwwwwww..',
        '..wwwcwwwwwwww..',
        '..wwcwwwwwwkww..',
        '..wwwwwwwwkuuw..',
        '..wwwwwwwkuu....',
        '..wwwwwwww......',
        '................',
    ],
    # The empty sac: a slack, creased bladder hanging from a sinew tie, stitched down one side.
    'vellum_transfusion_sac': [
        '................',
        '.......ss.......',
        '.......ss.......',
        '.......ww.......',
        '......wwww......',
        '.....wwkwww.....',
        '.....wwkwwx.....',
        '....wwwkwwww....',
        '....wwkwwkwx....',
        '....wwkwwkww....',
        '...wwkwwwkwwx...',
        '...wwkwwwwkww...',
        '...wwwwwwwkwx...',
        '....wwwwwwww....',
        '.....wwwwww.....',
        '................',
    ],
    # The filled sac: round and taut, the vellum flushed through and the blood deepest at the bottom.
    'vellum_transfusion_sac_filled': [
        '.......ss.......',
        '.......ss.......',
        '.......ww.......',
        '......wppw......',
        '.....pgpppp.....',
        '....pgpppppx....',
        '...pgppppppbb...',
        '...pppppbbbbx...',
        '..ppbbbbbbbbbb..',
        '..pbbbbbbbbbBx..',
        '..bbbbbbbbbbBB..',
        '..bbbbbbbbbBBx..',
        '...bbbbbbbBBB...',
        '....bbbbbBBBx...',
        '.....BBBBBB.....',
        '................',
    ],
}


def cannula():
    """The cannula on the diagonal: a vellum-sheathed hub tied with sinew, a bone shaft, a hematic-iron collar and needle."""
    grid = [['.'] * SIZE for _ in range(SIZE)]

    def put(x, y, letter):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            grid[y][x] = letter

    # Step k walks from the hub (k = 0, lower left) to the needle's tip (k = 11, upper right).
    for k in range(12):
        x, y = 2 + k, 13 - k
        if k <= 2:
            for dx, dy in ((0, 0), (1, 0), (0, -1), (-1, 0), (0, 1)):
                put(x + dx, y + dy, 'w')
        elif k == 3:
            for dx, dy in ((0, 0), (1, 0), (0, -1), (-1, 0), (0, 1)):
                put(x + dx, y + dy, 's')
        elif k <= 6:
            put(x, y, 'e')
            put(x + 1, y, 'e')
        elif k == 7:
            for dx, dy in ((0, 0), (1, 0), (0, -1), (-1, 0), (0, 1)):
                put(x + dx, y + dy, 'i')
        else:
            put(x, y, 'n')
    put(14, 1, 'r')
    return [''.join(row) for row in grid]


ICONS['titration_cannula'] = cannula()

# The unfed tick: small, slack and opaque, its back folded where there is nothing in it.
ICONS['engorged_tick'] = [
    '................',
    '................',
    '................',
    '................',
    '.......mm.......',
    '......tttt......',
    '...L..tttt..L...',
    '..L..tttttt..L..',
    '...L.tzttzt.L...',
    '..L..ttltzt..L..',
    '....LtztttzL....',
    '.....tttztt.....',
    '......tttt......',
    '................',
    '................',
    '................',
]

# The engorged tick: the head and legs small at the top, the body a taut, pillowed bag of skin stretched almost clear,
# the blood sitting in the bottom of it under a level line, like a hung blood bag; a dark vessel shows through.
ICONS['engorged_tick_full'] = [
    '.......mm.......',
    '......tttt......',
    '.L..L.tttt.L..L.',
    '..LqqqqqqqqqqL..',
    '.L.qGooooooooq.L',
    '...qGoooooKoooq.',
    '..qoooooKooooq..',
    '..qSSSSSSSSSSq..',
    '..qbbbbbbbbbbq..',
    '.qbbbVVbbbbbbbq.',
    '.qbbbbbVVbbbBBq.',
    '.qbbbbbbbVbBBBq.',
    '..qBbbbbbbBBBq..',
    '...qBBBBBBBBq...',
    '....qqqqqqqq....',
    '................',
]


def render(rows):
    assert len(rows) == SIZE and all(len(row) == SIZE for row in rows), rows
    filled = lambda x, y: 0 <= x < SIZE and 0 <= y < SIZE and rows[y][x] != '.' and rows[y][x] not in THIN
    image = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    pixels = image.load()
    for y in range(SIZE):
        for x in range(SIZE):
            letter = rows[y][x]
            if letter == '.':
                if any(filled(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    pixels[x, y] = OUTLINE
                continue
            if letter in THIN:
                pixels[x, y] = THIN[letter] + (255,)
                continue
            if letter in DETAILS:
                pixels[x, y] = opaque(DETAILS[letter])
                continue
            light, base, dark = MATERIALS[letter]
            if not filled(x + 1, y) or not filled(x, y + 1):
                colour = dark
            elif not filled(x - 1, y) or not filled(x, y - 1):
                colour = light
            else:
                colour = base
            pixels[x, y] = opaque(colour)
    return image


def opaque(colour):
    """A colour with its own alpha, or fully opaque."""
    return colour if len(colour) == 4 else colour + (255,)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--preview', action='store_true')
    args = parser.parse_args()
    images = {}
    for name, rows in ICONS.items():
        image = render(rows)
        image.save(OUT / f'{name}.png')
        images[name] = image
        print('wrote', (OUT / f'{name}.png').relative_to(ROOT))
    if args.preview:
        scale = 16
        sheet = Image.new('RGBA', (len(images) * (SIZE * scale + 8) + 8, SIZE * scale + 16), (58, 58, 64, 255))
        for i, image in enumerate(images.values()):
            sheet.alpha_composite(image.resize((SIZE * scale, SIZE * scale), Image.NEAREST), (8 + i * (SIZE * scale + 8), 8))
        out = ROOT / 'build/transfusion_items_preview.png'
        out.parent.mkdir(exist_ok=True)
        sheet.save(out)
        print('wrote', out.relative_to(ROOT))


if __name__ == '__main__':
    main()
