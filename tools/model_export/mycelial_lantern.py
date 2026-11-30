"""Export the Mycelial Lantern from its painted Blockbench project (docs/art/stations/mycelial_lantern/).

A blood-fed glass cloche over a fruiting mycelial bed: an iron-hooped blood-wood crock on stepped feet holds the
Lantern's blood behind a front sight gauge, its rim cradles the planting bed and a ring of fruiting bodies glowing
from the gills round a flesh wick, and the glass bell stands in a hematic iron cage under a vent and a bone-gripped
carry bail. The art is read through blockbench_art and written as:

- block/mycelial_lantern: every painted group but the glazing, cutout (it bakes before the block entity, so the
  renderer's gauge blood is not painted over);
- block/mycelial_lantern_glass: the "Cloche and gauge glazing" group, translucent; one facing multipart applies both;
- item/mycelial_lantern: body and glass together;
- block/mycelial_lantern_blood: the "Blood level reference" group squeezed to one pixel above the gauge floor, which
  MycelialLanternRenderer stretches by stored blood (the reference itself is never baked);
- textures/block/mycelial_lantern.png: the atlas, unchanged.

Model space is the north-facing main block, the gauge toward the player at z = 0; the bell rises into the filler
block above. Python 3 + Pillow.
"""
import json

import blockbench_art as bb

NAME = 'mycelial_lantern'
ART = bb.ART / 'stations' / NAME / (NAME + '.bbmodel')
GLASS = 'Cloche and gauge glazing'
BLOOD_REFERENCE = 'Blood level reference'
BLOOD_TEXTURE = 'hemomancy:block/blood_still'

# Shared with MycelialLanternRenderer (model pixels); export() checks them against the art.
GAUGE_FLOOR = 1.95                   # "Blood level reference": the gauge blood's floor (on the gauge sill)
GAUGE_DEPTH = 3.2                    # floor to the underside of "Gauge lintel 01": a full gauge
BED_Y = 6.75                         # "Planting bed": the soil's top, where a planted crop stands
ITEM_Y = 13.25                       # the culture turns in the bell above "Wick cup lip" (top 10.35)

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [.5, .5, .5]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.25, .25, .25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -2, 0], 'scale': [.5, .5, .5]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 9, 0], 'scale': [.8, .8, .8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.3, .3, .3]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [.3, .3, .3]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1, 0], 'scale': [.32, .32, .32]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.32, .32, .32]},
}


def check(project):
    """The Java constants above must still sit on the painted geometry."""
    blood = project.elements(include=[BLOOD_REFERENCE], hidden=True)
    lo, _ = project.bounds(blood)
    assert abs(lo[1] - GAUGE_FLOOR) < 1e-4, ('gauge floor', lo[1])
    lintel = project.elements(include=['Front sight gauge'], names={'Gauge lintel 01'})[0]
    assert abs(lintel['from'][1] - GAUGE_FLOOR - GAUGE_DEPTH) < 1e-4, ('gauge depth', lintel['from'][1])
    bed = project.elements(include=['Planting bed'], names={'Soil bed 01'})[0]
    assert abs(bed['to'][1] - BED_Y) < 1e-4, ('bed', bed['to'][1])
    _, cup = project.bounds(project.elements(include=['Fruiting culture and wick'], names=lambda n: n.startswith('Wick cup lip')))
    assert cup[1] < ITEM_Y - 2, ('item clears the wick cup', cup[1])


def export():
    project = bb.Project.load(ART)
    check(project)
    texture = bb.copy_atlas(project, NAME)
    references = (BLOOD_REFERENCE,)
    body = project.elements(exclude=(GLASS,) + references)
    glass = project.elements(include=[GLASS])
    bb.block_model(NAME, body, project, texture, render_type='minecraft:cutout', display=DISPLAY)
    bb.block_model(NAME + '_glass', glass, project, texture, render_type='translucent')
    bb.block_model(NAME, body + glass, project, texture, render_type='translucent', display=DISPLAY, folder='item')
    bb.level_part(NAME + '_blood', project.elements(include=[BLOOD_REFERENCE], hidden=True), GAUGE_FLOOR, BLOOD_TEXTURE)
    blockstate = {'multipart': [
        {'apply': dict({'model': 'hemomancy:block/' + model}, **({'y': angle} if angle else {})), 'when': {'facing': facing}}
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270))
        for model in (NAME, NAME + '_glass')]}
    # Indent 2, as station_kit wrote it, so the regenerated file matches the committed one.
    (bb.ASSETS / 'blockstates' / (NAME + '.json')).write_text(json.dumps(blockstate, indent=2) + '\n', encoding='utf-8')
    return len(body), len(glass)


if __name__ == '__main__':
    body, glass = export()
    print('Exported Mycelial Lantern: %d body cubes, %d glass cubes' % (body, glass))
