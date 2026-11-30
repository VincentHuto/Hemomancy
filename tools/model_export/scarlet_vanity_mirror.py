"""Export the Scarlet Vanity from its painted Blockbench art (docs/art/stations/scarlet_vanity/).

The vanity is two cells tall: the desk (the bloodwood cabinet, drawers, dressing counter and mirror sill) is the lower
cell, models/block/scarlet_vanity.json; the hematic iron frame standing on the sill is the upper cell,
models/block/scarlet_vanity_mirror.json, written 16 pixels down. A cube goes to the cell it starts in, so the frame's
stepped toes (y 15..18) stay with the desk. Coordinates are the north-facing block's model pixels, the player at z = 0
(the front), the mirror at the back.

The art paints the glass ("Sanguine mirror": five columns, x 3..13, from y 16 up to an arch, front face z 13). The block
models leave it out: ScarletVanityRenderer draws the glass as one quad at that face, and the vanity_mirror shader cuts
the quad to the arch and draws the players in front of it. So VanityMirrorRules (GLASS_X0/X1/Y0/Y1/Z) and the shader's
GLASS_TOP and origin must match the art; this script reads them from the art, prints them, and fails if the Java or
shader numbers drift. The item has no renderer, so the item model keeps the painted glass.

Writes the two block models, models/item/scarlet_vanity.json and textures/block/scarlet_vanity.png.
Run from the repository root:
    python tools/model_export/scarlet_vanity_mirror.py
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blockbench_art as bb  # noqa: E402

NAME = 'scarlet_vanity'
ART = bb.ART / 'stations' / NAME / f'{NAME}.bbmodel'
GLASS_GROUP = 'Sanguine mirror'
RULES = bb.ROOT / 'src/main/java/com/vincenthuto/hemomancy/client/render/world/VanityMirrorRules.java'
SHADER = bb.ASSETS / 'shaders/core/world/vanity_mirror.fsh'

DISPLAY = {
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1.5, 0], 'scale': [0.3, 0.3, 0.3]},
    'ground': {'translation': [0, 2, 0], 'scale': [0.18, 0.18, 0.18]},
    'gui': {'rotation': [30, -135, 0], 'translation': [0, -3, 0], 'scale': [0.36, 0.36, 0.36]},
    'fixed': {'translation': [0, -4, 0], 'scale': [0.4, 0.4, 0.4]},
}


def glass(project):
    """The glass rectangle and the top of each pixel column of it, read off the art."""
    cubes = project.elements(include=[GLASS_GROUP])
    lo, hi = project.bounds(cubes)
    tops = []
    for x in range(int(lo[0]), int(hi[0])):
        tops.append(max(c['to'][1] for c in cubes if c['from'][0] <= x and c['to'][0] >= x + 1))
    return {'x0': lo[0], 'x1': hi[0], 'y0': lo[1], 'y1': hi[1], 'z': lo[2], 'tops': tops}


def _num(value):
    return f'{float(value):.1f}'


def check_renderer(g):
    """Fail when VanityMirrorRules or the shader no longer match the painted glass."""
    rules = RULES.read_text(encoding='utf-8')
    for field, value in (('GLASS_X0', g['x0']), ('GLASS_X1', g['x1']), ('GLASS_Y0', g['y0']),
                         ('GLASS_Y1', g['y1']), ('GLASS_Z', g['z'])):
        found = re.search(rf'{field}\s*=\s*([-\d.]+)F', rules)
        assert found and float(found.group(1)) == float(value), \
            f'VanityMirrorRules.{field} should be {value}F (art {GLASS_GROUP})'
    shader = SHADER.read_text(encoding='utf-8')
    tops = ', '.join(_num(t) for t in g['tops'])
    assert f'float[{len(g["tops"])}]({tops})' in shader, f'vanity_mirror.fsh GLASS_TOP should be ({tops})'


def main():
    project = bb.Project.load(ART)
    texture = bb.copy_atlas(project, NAME)
    frame = project.elements(exclude=[GLASS_GROUP])
    lower = [c for c in frame if c['from'][1] < 16]
    upper = [c for c in frame if c['from'][1] >= 16]
    bb.block_model(NAME, lower, project, texture, display=DISPLAY)
    bb.block_model(f'{NAME}_mirror', upper, project, texture, offset=(0, 16, 0))
    item = bb.block_model(NAME, project.elements(), project, texture, display=DISPLAY, folder='item')
    assert 'elements' in item, 'the item model should stay vanilla JSON'
    g = glass(project)
    print(f'{NAME}: desk {len(lower)} cubes, frame {len(upper)} cubes; glass x {g["x0"]}..{g["x1"]}, '
          f'y {g["y0"]}..{g["y1"]}, front z {g["z"]}, column tops {g["tops"]}')
    check_renderer(g)


if __name__ == '__main__':
    main()
