"""Export the Specimen Jar from the owner's painted Blockbench art (docs/art/stations/specimen_jar/).

The project is the north-facing block, its iron maker plate toward the player at z = 0. Its outliner holds
"Stepped bloodwood plinth", "Bloodwood cage and iron fittings" (posts, collars, sockets and the vivianite seals at the
panes' ends), "Lacquered cap and bone sealed handle" and "Fired vivianite windows" (the four translucent panes).

The jar bakes in two layers so the kept creature SpecimenJarRenderer draws reads through the glass: the body (every
group but the windows) in the cutout layer, and the windows alone in the translucent layer, applied together by a
multipart blockstate turned by facing. The jar item keeps its contents-aware renderer (SpecimenJarItemRenderer draws
the block state and then the creature), so its item model stays `builtin/entity`.

SpecimenJarRenderer stands the creature on the plinth (FLOOR) and fits it between the panes (INNER_JAR_FIT);
`check_alignment` holds the art to those numbers, so a repaint that moves the floor or the glass fails the export.

Writes models/block/specimen_jar.json, specimen_jar_glass.json, models/item/specimen_jar.json, the blockstate and the
atlas as textures/block/specimen_jar.png. Python 3 + Pillow.
"""
import blockbench_art as art

NAME = 'specimen_jar'
PROJECT = art.ART / 'stations' / NAME / (NAME + '.bbmodel')
GLASS = 'Fired vivianite windows'

# SpecimenJarRenderer, in model pixels.
FLOOR = 2.0          # FLOOR: top of "Stepped bloodwood plinth" (Lacquered bloodwood base)
CLEAR_WIDTH = 8.0    # INNER_JAR_FIT (0.5 blocks): between the inner faces of the "Fired vivianite windows" panes

# The block model's display mirrors SpecimenJarItemRenderer's own transforms, for Blockbench and the inventory preview.
DISPLAY = {
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2, 0], 'scale': [.38, .38, .38]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 1, 0], 'scale': [.38, .38, .38]},
    'ground': {'translation': [0, 3, 0], 'scale': [.4, .4, .4]},
    'gui': {'rotation': [30, 45, 0], 'scale': [.68, .68, .68]},
    'fixed': {'rotation': [0, -180, 0], 'translation': [0, -1, 0], 'scale': [.5, .5, .5]},
}


def check_alignment(project):
    plinth = project.elements(include=['Stepped bloodwood plinth'])
    top = max(c['to'][1] for c in plinth)
    assert abs(top - FLOOR) < 1e-3, f'plinth top {top} is not SpecimenJarRenderer.FLOOR ({FLOOR} px)'
    panes = project.elements(include=[GLASS])
    west = max(c['to'][0] for c in panes if c['name'].startswith('West'))
    east = min(c['from'][0] for c in panes if c['name'].startswith('East'))
    assert abs(east - west - CLEAR_WIDTH) < 1e-3, f'panes {west}..{east} no longer match INNER_JAR_FIT'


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
    body = project.elements(exclude=[GLASS])
    glass = project.elements(include=[GLASS])
    art.block_model(NAME, body, project, texture, render_type='minecraft:cutout', display=DISPLAY)
    art.block_model(NAME + '_glass', glass, project, texture, render_type='minecraft:translucent')
    art.write_json(art.MODELS / 'item' / (NAME + '.json'), {'parent': 'builtin/entity'})
    art.write_json(art.ASSETS / 'blockstates' / (NAME + '.json'), blockstate())
    return len(body), len(glass)


if __name__ == '__main__':
    print('Exported Specimen Jar: %d body cubes, %d panes' % export())
