"""Export the Mycelial Crucible from its painted Blockbench project (docs/art/stations/mycelial_crucible/).

A hematic iron culture basin on a bone-ribbed pedestal under a grafted erythrocytic cap on four posts, its stipe
clamped into a bone dropper over the pool; the west hyphal culture vat and the east blood cistern each reach an arm
over the basin and turn down into a nozzle; an enzyme rack stands under the basin's front, hyphal growth breaks out
over a stepped venous-stone plinth that runs the whole 3 x 2 x 1 footprint. The art is read through blockbench_art
and written as:

- block/mycelial_crucible: every painted group but the glazing, cutout (it bakes before the block entity, so the
  renderer's pool and cistern blood are not painted over);
- block/mycelial_crucible_glass: "Translucent vats and ampoules", translucent; one facing multipart applies both;
- item/mycelial_crucible: body and glass together;
- block/mycelial_crucible_blood: "Cistern blood reference" squeezed to one pixel above the vat floor, which
  MycelialCrucibleRenderer stretches by stored blood;
- textures/block/mycelial_crucible.png: the atlas, unchanged.

"Basin pool reference" is never baked: it places the renderer's shader pool (BASIN_RADIUS, BASIN_Y).

Model space is the north-facing main block (the lower centre of the footprint): the operator stands to the north
(low z), the culture vat at x -16..0 and the cistern at 16..32. Python 3 + Pillow.
"""
import json

import blockbench_art as bb

NAME = 'mycelial_crucible'
ART = bb.ART / 'stations' / NAME / (NAME + '.bbmodel')
GLASS = 'Translucent vats and ampoules'
POOL_REFERENCE = 'Basin pool reference'
BLOOD_REFERENCE = 'Cistern blood reference'
BLOOD_TEXTURE = 'hemomancy:block/blood_still'

# Shared with MycelialCrucibleRenderer and MycelialCrucibleBlock (model pixels); export() checks them against the art.
CENTRE = (8.0, 8.0)
BASIN_RADIUS, BASIN_Y = 5.8, 10.035            # "Basin pool reference": the shader pool's octagon apothem and surface
CISTERN = (24.0, 8.0)                          # "East blood cistern" group origin
CISTERN_FLOOR = 3.55                           # "Cistern blood reference": the fluid's floor, just over "Vat floor"
VAT_TOP = 19.5                                 # top of the cistern's "Vat glass"
BLOOD_DEPTH = 15.6                             # a full cistern stops 0.35 under the glass top
SPOUTS = {'culture': (2.6, 20.0, 8.0), 'blood': (13.4, 20.0, 8.0)}   # bottom of "Nozzle tip 01" / "Nozzle tip 05"
TARGETS = {'culture': (6.5, 9.75, 8.0), 'blood': (9.5, 9.75, 8.0)}  # where each stream meets the pool
ITEM_Y = 11.4                                  # the culture turns half-sunk in the pool, under "Dropper tip" (14.4)

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.75, 0], 'scale': [.34, .34, .34]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [.15, .15, .15]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -3, 0], 'scale': [.3, .3, .3]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 6, 0], 'scale': [.4, .4, .4]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.12, .12, .12]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.12, .12, .12]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [.12, .12, .12]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [.12, .12, .12]},
}


def close(a, b):
    return abs(a - b) < 1e-3


def check(project):
    """The Java constants above must still sit on the painted geometry."""
    pool = project.elements(include=[POOL_REFERENCE], names={'Pool 01'}, hidden=True)[0]
    assert close(pool['to'][0] - CENTRE[0], BASIN_RADIUS) and close(pool['to'][1], BASIN_Y), ('pool', pool)
    lo, _ = project.bounds(project.elements(include=[BLOOD_REFERENCE], hidden=True))
    assert close(lo[1], CISTERN_FLOOR), ('cistern floor', lo)
    assert tuple(project.pivot('East blood cistern')[::2]) == CISTERN
    _, glass = project.bounds(project.elements(include=[GLASS], names=lambda n: n.startswith('Vat glass')))
    assert close(glass[1], VAT_TOP) and close(VAT_TOP - CISTERN_FLOOR - .35, BLOOD_DEPTH), ('vat top', glass)
    for kind, tip in (('culture', 'Nozzle tip 01'), ('blood', 'Nozzle tip 05')):
        cube = project.elements(names={tip})[0]
        centre = bb.face_centre(cube, 'down')
        assert all(close(a, b) for a, b in zip(centre, SPOUTS[kind])), (kind, centre)
        assert TARGETS[kind][1] < BASIN_Y, (kind, 'stream ends under the pool surface')
    tip = project.elements(names={'Dropper tip 01'})[0]
    assert ITEM_Y < tip['from'][1] and ITEM_Y > BASIN_Y, ('item between pool and dropper', tip['from'])


def export():
    project = bb.Project.load(ART)
    check(project)
    texture = bb.copy_atlas(project, NAME)
    references = (POOL_REFERENCE, BLOOD_REFERENCE)
    body = project.elements(exclude=(GLASS,) + references)
    glass = project.elements(include=[GLASS])
    bb.block_model(NAME, body, project, texture, render_type='minecraft:cutout', display=DISPLAY)
    bb.block_model(NAME + '_glass', glass, project, texture, render_type='translucent')
    bb.block_model(NAME, body + glass, project, texture, render_type='translucent', display=DISPLAY, folder='item')
    bb.level_part(NAME + '_blood', project.elements(include=[BLOOD_REFERENCE], hidden=True), CISTERN_FLOOR,
                  BLOOD_TEXTURE)
    blockstate = {'multipart': [
        {'apply': dict({'model': 'hemomancy:block/' + model}, **({'y': angle} if angle else {})), 'when': {'facing': facing}}
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270))
        for model in (NAME, NAME + '_glass')]}
    # Indent 2, as station_kit wrote it, so the regenerated file matches the committed one.
    (bb.ASSETS / 'blockstates' / (NAME + '.json')).write_text(json.dumps(blockstate, indent=2) + '\n', encoding='utf-8')
    return len(body), len(glass)


if __name__ == '__main__':
    body, glass = export()
    print('Exported Mycelial Crucible: %d body cubes, %d glass cubes' % (body, glass))
