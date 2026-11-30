"""Export the Resonant Forge from the owner's painted Blockbench art: a cam-read trip hammer, a quench basin and a
recording grindstone.

The art (2026-11-28) lives in docs/art/stations/resonant_forge/: one free-format project per stage
(`resonant_forge`, `_precision`, `_masterwork`) over the shared 512x256 `resonant_forge_atlas.png`, one texel per
model unit. This script reads them through `blockbench_art` and writes every Resonant Forge model:

- the three stage bodies (`block/resonant_forge`, `_precision`, `_masterwork`), each project minus its moving groups
  and its references;
- `block/resonant_forge_item`, the base body with its moving parts at rest (the parent of `item/resonant_forge`);
- the moving parts ResonantForgeRenderer draws (`block/resonant_forge_<part>`), each written relative to its
  outliner group's origin, so the renderer translates to that pivot and turns;
- the atlas, unchanged, as `textures/block/resonant_forge.png`.

The art is edited in Blockbench, never here; run this script after an edit. `--preview` also writes textured renders
of all three stages to build/resonant_forge_preview.png (resonant_forge_preview.py).

Model space is the north-facing controller block: x runs from the hammer bay (-16..0) through the basin (0..16) to
the grinder bay (16..32); z runs from the back row (0..16, the controller cell) to the front row (16..32, the
worker's side). The side bays are two blocks tall; the basin column stays one block tall so its headroom is open.

Reference groups are never baked: `Hammer pattern cylinder` and `Recording cylinder` show where CylinderRenderer
draws an inserted cylinder (HAMMER_AXIS, RECORD_AXIS), and `Quench blood reference` is the quench fill the renderer
draws live from the stored blood.

Python 3 + Pillow (+ NumPy for the preview).
"""
from pathlib import Path
import argparse
import json

import blockbench_art as ba

ROOT = ba.ROOT
ASSETS = ba.ASSETS
MODELS = ba.MODELS / 'block'
ART = ba.ART / 'stations/resonant_forge'
NAME = 'resonant_forge'
TEXTURE = f'hemomancy:block/{NAME}'

# Pivots shared with ResonantForgeRenderer (model pixels); each is its art group's origin, asserted on export.
HELVE_PIVOT = (-6.5, 18.0, 12.0)        # helve / helve_iron (and head / head_iron ride it), rotates about X
SPRING_ANCHOR = (-6.5, 28.75, 1.0)      # spring_pole: flexes about its lash on the mast, about X
SPRING_BEND = (-6.5, 28.5, 14.0)        # spring_tip: flexes again about the bend, about X
HAMMER_AXIS = (-6.5, 12.5, 5.5)         # crank, and the Hammer pattern cylinder reference (axis along X)
CRANK_RADIUS = 2.5                      # crank: pin centre above the axis
PITMAN_PIN = (-15.5, 15.0, 5.5)         # pitman: its crank-pin eye at rest
TREADLE_PIVOT = (-14.0, 8.0, 24.0)      # treadle rocks about X
WHEEL_AXIS = (24.0, 10.0, 22.0)         # wheel: grindstone axis (along Z), the stone faces the worker
RECORD_AXIS = (22.5, 19.5, 8.5)         # carriage, and the Recording cylinder reference (axis along X)
STYLUS_PIVOT = (22.5, 27.0, 3.75)       # stylus: base sound-box arm hinge, rotates about X
CARRIAGE_TRAVEL = 4.0                   # Precision carriage travel either side of centre (renderer only)
GOVERNOR_AXIS = (27.0, 0.0, 12.5)       # governor: flyball spindle, rotates about Y
HEART_CENTER = (8.0, 9.0, 7.5)          # heart: Masterwork pulse centre
QUENCH = ((3.0, 16.5), (13.0, 28.5))    # Quench blood reference: the fill's x/z extent inside the trough walls

# Part model name -> (art group, pivot it is written relative to).
PARTS = {
    'helve': ('helve', HELVE_PIVOT), 'helve_iron': ('helve_iron', HELVE_PIVOT),
    'head': ('head', HELVE_PIVOT), 'head_iron': ('head_iron', HELVE_PIVOT),
    'spring_pole': ('spring_pole', SPRING_ANCHOR), 'spring_tip': ('spring_tip', SPRING_BEND),
    'crank': ('crank', HAMMER_AXIS), 'pitman': ('pitman', PITMAN_PIN), 'treadle': ('treadle', TREADLE_PIVOT),
    'wheel': ('wheel', WHEEL_AXIS), 'stylus': ('stylus', STYLUS_PIVOT), 'carriage': ('carriage', RECORD_AXIS),
    'governor': ('governor', GOVERNOR_AXIS), 'heart': ('heart', HEART_CENTER),
}
REFERENCES = ('Hammer pattern cylinder', 'Recording cylinder', 'Quench blood reference')
REFERENCE_AXES = {'Hammer pattern cylinder': HAMMER_AXIS, 'Recording cylinder': RECORD_AXIS}
STAGES = {'resonant_forge': 0, 'resonant_forge_precision': 1, 'resonant_forge_masterwork': 2}


def project(name):
    return ba.Project.load(ART / f'{name}.bbmodel')


def stage_parts(t):
    """The moving parts each stage shows, in ResonantForgeRenderer's terms."""
    parts = ['crank', 'pitman', 'treadle', 'wheel', 'helve_iron' if t else 'helve', 'head_iron' if t else 'head']
    parts += ['carriage', 'governor'] if t else ['stylus', 'spring_pole', 'spring_tip']
    if t == 2:
        parts.append('heart')
    return parts


def body(p, t):
    """The stage's static cubes: everything but its moving groups and the preview references."""
    return p.elements(exclude=[PARTS[part][0] for part in stage_parts(t)] + list(REFERENCES))


def _signature(p, group):
    return json.dumps([(c['from'], c['to'], c.get('rotation'), c.get('origin'),
                        {s: f for s, f in c['faces'].items() if f.get('texture') is not None})
                       for c in p.elements(include=[group])], sort_keys=True)


def check(projects):
    """The art keeps the renderer's pivots, and a part shared by several stages is painted the same in each."""
    for name, p in projects.items():
        t = STAGES[name]
        groups = set(p.group_names())
        expected = {PARTS[part][0] for part in stage_parts(t)} | set(REFERENCES)
        assert expected <= groups, f'{name}: missing groups {sorted(expected - groups)}'
        for part in stage_parts(t):
            group, pivot = PARTS[part]
            assert p.pivot(group) == pivot, f'{name}: {group} pivots at {p.pivot(group)}, renderer uses {pivot}'
        for group, axis in REFERENCE_AXES.items():
            assert p.pivot(group) == axis, f'{name}: {group} sits at {p.pivot(group)}, cylinders draw at {axis}'
        pool = p.elements(include=['Quench blood reference'])
        lo, hi = p.bounds(pool)
        assert ((lo[0], lo[2]), (hi[0], hi[2])) == QUENCH, f'{name}: quench fill moved to {lo} {hi}'
        pin = next(c for c in p.elements(include=['crank']) if c['name'].startswith('Crank pin'))
        assert abs((pin['from'][1] + pin['to'][1]) / 2 - HAMMER_AXIS[1] - CRANK_RADIUS) < .05, 'crank radius moved'
    for part, (group, _) in PARTS.items():
        owners = [p for p in projects.values() if group in p.group_names()]
        assert owners, f'no stage paints {group}'
        first = _signature(owners[0], group)
        assert all(_signature(p, group) == first for p in owners[1:]), \
            f'{group} differs between stages: give each stage its own part model'


def export():
    projects = {name: project(name) for name in STAGES}
    check(projects)
    base = projects['resonant_forge']
    ba.copy_atlas(base, NAME)
    for name, t in STAGES.items():
        ba.block_model(name, body(projects[name], t), projects[name], TEXTURE)
    for part, (group, pivot) in PARTS.items():
        owner = next(p for p in projects.values() if group in p.group_names())
        ba.block_model(f'{NAME}_{part}', owner.elements(include=[group]), owner, TEXTURE, offset=pivot)
    # The inventory model: the base forge with its parts at rest (item/resonant_forge keeps the display).
    at_rest = body(base, 0) + base.elements(include=[PARTS[part][0] for part in stage_parts(0)])
    ba.block_model(f'{NAME}_item', at_rest, base, TEXTURE)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        export()
        print('Exported Resonant Forge stage, part and inventory models from docs/art/stations/resonant_forge.')
    if args.preview:
        import resonant_forge_preview
        print(resonant_forge_preview.render())
