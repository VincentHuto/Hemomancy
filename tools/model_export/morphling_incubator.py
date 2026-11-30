"""Export the Morphling Incubator from the owner's painted Blockbench art (docs/art/stations/morphling_incubator/).

The project is the north-facing block, the brood hearth toward the player at z = 0. Its outliner holds "Venous stone
plinth and brood hearth" (claw feet, plinth and the hearth, whose coals glow at light 11), "Banded tank frame and bone
crown", "Placenta, cord and brood bed", "Side blood ampoule and feed" (the east feed), "Four catalyst ampoules" and
the two glass groups, "Clear incubation tank" and "Catalyst and blood-feed glazing". Two hidden groups are references
only, never baked: "Incubation blood reference" (the blood MorphlingIncubatorRenderer draws, shown part full) and
"Suspended polyp reference" (where the incubated item floats).

Body and glass bake into separate layers: the cutout body draws before the renderer's blood, so the tank's floor and
cord are tinted by it instead of painted over it, and the glass is translucent over both. The item bakes them together.

MorphlingIncubatorRenderer draws the blood as an octagon of FLUID_* below, filled by stored volume, and the incubated
item at ITEM_Y (MorphlingIncubatorBlockEntity.incubatedItemY, which also places its spores); `check_alignment` holds
the art's references to those numbers, so a repaint that moves the tank fails the export.

Writes models/block/morphling_incubator.json, morphling_incubator_glass.json, models/item/morphling_incubator.json,
the two-layer blockstate and the atlas as textures/block/morphling_incubator.png. Python 3 + Pillow.
"""
import blockbench_art as art

NAME = 'morphling_incubator'
PROJECT = art.ART / 'stations' / NAME / (NAME + '.bbmodel')
GLASS = ('Clear incubation tank', 'Catalyst and blood-feed glazing')
BLOOD, POLYP = 'Incubation blood reference', 'Suspended polyp reference'

# Shared with MorphlingIncubatorRenderer and MorphlingIncubatorBlockEntity (model pixels).
CENTRE = (8.0, 8.0)
TANK_RADIUS, TANK_BOTTOM, TANK_TOP = 4.75, 5.5, 19.0   # "Clear incubation tank": outer apothem and height
FLUID_RADIUS, FLUID_BOTTOM, FLUID_TOP = 4.4, 5.55, 18.4  # "Incubation blood reference" apothem and floor; full top
ITEM_Y = 11.0                       # "Suspended polyp reference" body centre; its top clears the cord's bulb
CORD_TIP = 14.6                     # "Placenta, cord and brood bed" Cord bulb bottom

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.5, 0], 'scale': [.5, .5, .5]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.25, .25, .25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -1.5, 0], 'scale': [.5, .5, .5]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 9, 0], 'scale': [.8, .8, .8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.3, .3, .3]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.3, .3, .3]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1, 0], 'scale': [.32, .32, .32]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.32, .32, .32]},
}


def _square(cubes):
    """The cubes not turned about y: the octagon's axis-aligned faces."""
    return [c for c in cubes if not any(c.get('rotation', [0, 0, 0]))]


def check_alignment(project):
    tank = _square(project.elements(include=['Clear incubation tank']))
    found = {
        'tank radius': (CENTRE[0] - min(c['from'][0] for c in tank), TANK_RADIUS),
        'tank bottom': (min(c['from'][1] for c in tank), TANK_BOTTOM),
        'tank top': (max(c['to'][1] for c in tank), TANK_TOP),
    }
    blood = _square(project.elements(include=[BLOOD], hidden=True, names=lambda n: n.startswith('Blood reference')))
    found['fluid radius'] = (CENTRE[0] - min(c['from'][0] for c in blood), FLUID_RADIUS)
    found['fluid bottom'] = (min(c['from'][1] for c in blood), FLUID_BOTTOM)
    polyp = project.elements(include=[POLYP], hidden=True, names={'Polyp body'})[0]
    found['item centre'] = ((polyp['from'][1] + polyp['to'][1]) / 2, ITEM_Y)
    bulb = project.elements(include=['Placenta, cord and brood bed'], names=lambda n: n.startswith('Cord bulb'))
    found['cord tip'] = (min(c['from'][1] for c in bulb), CORD_TIP)
    for what, (art_value, ours) in found.items():
        assert abs(art_value - ours) < 0.06, f'{what}: the art has {art_value}, the renderer uses {ours}'
    assert ITEM_Y + 1.0 < CORD_TIP, 'the incubated item would rise into the cord'


def blockstate():
    parts = []
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for model in (NAME, NAME + '_glass'):
            apply = {'model': 'hemomancy:block/' + model}
            if angle:
                apply['y'] = angle
            parts.append({'apply': apply, 'when': {'facing': facing}})
    return {'multipart': parts}


def export():
    project = art.Project.load(PROJECT)
    check_alignment(project)
    texture = art.copy_atlas(project, NAME)
    body = project.elements(exclude=GLASS)
    glass = project.elements(include=GLASS)
    art.block_model(NAME, body, project, texture, render_type='minecraft:cutout', display=DISPLAY)
    art.block_model(NAME + '_glass', glass, project, texture, render_type='minecraft:translucent')
    art.block_model(NAME, body + glass, project, texture, render_type='minecraft:translucent', display=DISPLAY,
                    folder='item')
    art.write_json(art.ASSETS / 'blockstates' / (NAME + '.json'), blockstate())
    return len(body), len(glass)


if __name__ == '__main__':
    print('Exported Morphling Incubator: %d body cubes, %d glass cubes' % export())
