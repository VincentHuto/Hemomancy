"""Export the Iron Brazier from the owner's painted Blockbench art (docs/art/stations/iron_brazier/).

Three art projects share one atlas, one per mount, each the north-facing block with the spout toward the player at
z = 0 (a sconce's wall at z = 16):
- `iron_brazier.bbmodel`, standing: the venous stone dais and stem under the bowl;
- `iron_brazier_wall.bbmodel`, a sconce: the same bowl a quarter-block lower on a bracket arm from a wall plate;
- `iron_brazier_hanging.bbmodel`, hanging: the bowl lower still on four chains from a ceiling plate.

Each project's outliner holds the mount ("Venous stone dais and stem" or "Mount hardware"), "Iron bowl and pour
gutter", "Cold coal bed" and "Offering talons" (the body, drawn in every phase), and two hidden state groups:
"Hot ember bed" (the `_lit` part, shown once lit, phases 1 and 2) and "Sanguine vein glow" (the `_sanguine` part,
shown while sanguine flames await the echo, phase 2). Both state parts are written full-bright.

The fire itself is not baked: IronBrazierRenderer calls BrazierFlames, which pools blood over the embers and burns
shader flame tongues on it, and floats the offering between the talons. Their heights live in BrazierFlames,
IronBrazierRenderer and BrazierMount; `check_alignment` holds the art to them, so a repaint that moves the bowl fails
the export instead of leaving the fire hanging in the air. This script also authors the hot-cored crimson fire strip
that the Crimson Flames fire block burns as `crimson_fire`.

Writes, per mount (standing, `_wall`, `_hanging`): the body, `_lit` and `_sanguine` block models; the item model (the
standing body baked, not a parent reference); the mount/facing/ritual-phase multipart blockstate; the atlas as
textures/block/iron_brazier.png; and textures/block/crimson_fire.png.
Python 3 + Pillow + NumPy.
"""
import json
import math

import numpy as np
from PIL import Image

import blockbench_art as art

NAME = 'iron_brazier'
ART = art.ART / 'stations' / NAME
PROJECTS = (('floor', '', NAME), ('wall', '_wall', NAME + '_wall'), ('ceiling', '_hanging', NAME + '_hanging'))
MOUNTS = tuple((face, suffix) for face, suffix, _ in PROJECTS)
LIT, SANGUINE = 'Hot ember bed', 'Sanguine vein glow'

# How far each mount holds the bowl below the standing one's, in sixteenths (BrazierMount.WALL_DROP, CEILING_DROP):
# where each project's "Iron bowl and pour gutter" collar starts, against the standing one's 8.4.
DROPS = {'floor': 0.0, 'wall': -4.0, 'ceiling': -6.0}
COLLAR = 8.4
# Heights over the standing block's base, in sixteenths, that the Java fire and offering use.
EMBER_BED_TOP = 11.5     # "Hot ember bed" Ember bed 01 top: BrazierFlames.POOL_EMPTY_Y (11.55) sits just over it
EMBERS_TOP = 12.25       # "Hot ember bed" tallest Ember: BrazierFlames.POOL_Y (12.3) covers it
BOWL_INNER = 5.0         # "Iron bowl and pour gutter" Bowl wall inner face: BrazierFlames.POOL_RADIUS (5.4) meets it
TALON_TIPS = 18.5        # "Offering talons" Talon tip top: IronBrazierRenderer floats the offering at 16.8 under them

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.5, 0], 'scale': [.55, .55, .55]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.25, .25, .25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -1, 0], 'scale': [.5, .5, .5]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 10, 0], 'scale': [.8, .8, .8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375, .375, .375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375, .375, .375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [.4, .4, .4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [.4, .4, .4]},
}


def check_alignment(face, project):
    """Fail when the art's bowl no longer sits where the Java pool, fire and offering expect it for this mount."""
    drop = DROPS[face]

    def cubes(group, prefix, hidden=False):
        return project.elements(include=[group], hidden=hidden, names=lambda n: n.startswith(prefix))

    found = {
        'bowl collar': min(c['from'][1] for c in cubes('Iron bowl and pour gutter', 'Bowl collar')) - COLLAR,
        'ember bed': max(c['to'][1] for c in cubes(LIT, 'Ember bed', True)) - EMBER_BED_TOP,
        'embers': max(c['to'][1] for c in cubes(LIT, 'Ember 0', True)) - EMBERS_TOP,
        'talon tips': max(c['to'][1] for c in cubes('Offering talons', 'Talon tip')) - TALON_TIPS,
    }
    for what, dy in found.items():
        assert abs(dy - drop) < 1e-3, f'{project.path.name}: {what} sits {dy - drop:+.3f} px off the Java constants'
    inner = min(c['from'][0] for c in cubes('Iron bowl and pour gutter', 'Bowl wall')
                if not any(c.get('rotation', [0, 0, 0])))
    assert abs(8.0 - (inner + 1.0) - BOWL_INNER) < 1e-3, f'{project.path.name}: the bowl wall moved ({inner})'


# ---------------------------------------------------------------- textures

FLAME_FRAMES = 32
# Intensity thresholds from the guttering edge to the hot core; below the first is clear (cutout).
FLAME_RAMP = ((.16, (74, 0, 14)), (.32, (138, 6, 24)), (.5, (196, 22, 34)), (.68, (236, 64, 52)),
              (.84, (255, 132, 104)), (1.0, (255, 214, 196)))


def _lattice(seed, rows):
    """Value-noise lattice of 10 columns by `rows`, wrapping vertically so a scroll loops."""
    return np.random.default_rng(seed).random((rows, 10))


def _sample(lattice, x, y):
    rows, cols = lattice.shape
    x0, y0 = int(math.floor(x)), int(math.floor(y))
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)

    def at(i, j):
        return lattice[j % rows, min(max(i, 0), cols - 1)]

    top = at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx
    bottom = at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx
    return top * (1 - fy) + bottom * fy


def flame_strip():
    """32-frame crimson fire for the Crimson Flames block: tongues rise through noise that wraps after one loop."""
    coarse, fine = _lattice(7, 8), _lattice(11, 16)
    strip = Image.new('RGBA', (16, 16 * FLAME_FRAMES), (0, 0, 0, 0))
    px = strip.load()
    for frame in range(FLAME_FRAMES):
        t = frame / FLAME_FRAMES
        for y in range(16):
            rise = 15 - y                                   # 0 at the coal bed
            for x in range(16):
                n = (.65 * _sample(coarse, x / 2, (rise / 4 - t * 8) % 8)
                     + .35 * _sample(fine, x / 2, (rise / 2 - t * 16) % 16))
                v = 1.2 - rise / 17 - abs(x - 7.5) / 9.5 + (n - .5) * 1.1
                if v < FLAME_RAMP[0][0]:
                    continue
                colour = [c for edge, c in FLAME_RAMP if v >= edge][-1]
                px[x, frame * 16 + y] = colour + (255,)
    return strip


def write_textures():
    folder = art.TEXTURES / 'block'
    flame_strip().save(folder / 'crimson_fire.png')
    meta = {'animation': {'frametime': 2}}
    (folder / 'crimson_fire.png.mcmeta').write_text(json.dumps(meta, indent=2) + '\n', encoding='utf-8')


def blockstate():
    """Per mount and facing: the body in every phase, lit embers in phases 1 and 2, sanguine veins only in phase 2."""
    parts = []
    for face, suffix in MOUNTS:
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for model, phase in ((NAME + suffix, None), (NAME + suffix + '_lit', '1|2'),
                                 (NAME + suffix + '_sanguine', '2')):
                apply = {'model': 'hemomancy:block/' + model}
                if angle:
                    apply['y'] = angle
                when = {'face': face, 'facing': facing}
                if phase:
                    when['ritual_phase'] = phase
                parts.append({'apply': apply, 'when': when})
    return {'multipart': parts}


def export():
    write_textures()
    texture = None
    counts = {}
    for face, suffix, source in PROJECTS:
        project = art.Project.load(ART / f'{source}.bbmodel', ART / f'{NAME}_atlas.png')
        check_alignment(face, project)
        if texture is None:
            texture = art.copy_atlas(project, NAME)
        body = project.elements()                       # every visible group: mount, bowl, cold coals, talons
        lit = project.elements(include=[LIT], hidden=True)
        veins = project.elements(include=[SANGUINE], hidden=True)
        art.block_model(NAME + suffix, body, project, texture, display=DISPLAY if face == 'floor' else None)
        art.block_model(NAME + suffix + '_lit', lit, project, texture, bright=art.BRIGHT)
        art.block_model(NAME + suffix + '_sanguine', veins, project, texture, bright=art.BRIGHT)
        if face == 'floor':
            # The item carries the standing body baked, not a parent reference, so its display stays its own.
            art.write_json(art.MODELS / 'item' / f'{NAME}.json',
                           art.json_model(body, project.size, texture, display=DISPLAY))
        counts[face] = len(body)
    (art.ASSETS / 'blockstates' / f'{NAME}.json').write_text(json.dumps(blockstate(), indent=2) + '\n',
                                                              encoding='utf-8')
    return counts


if __name__ == '__main__':
    print('Exported Iron Brazier body cubes per mount: %s' % export())
