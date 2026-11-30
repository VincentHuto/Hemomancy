"""Export the Vial Centrifuge from the owner's painted Blockbench art (docs/art/stations/vial_centrifuge/).

The art pass of 2026-11-28 painted one free-format project per stage over one shared atlas
(vial_centrifuge_atlas.png, one texel per grid unit): the swing-bucket bench centrifuge over its splash
bowl, the Calibrated flywheel, flyball governor and dial, and the Fractionating rotor with its layered
receivers and grafted spleen. This script reads those projects through blockbench_art and writes the
three stage bodies, the sixteen animated part models VialCentrifugeRenderer draws
(block/vial_centrifuge_<part>), the twelve stage/facing blockstate variants, the atlas as
textures/block/vial_centrifuge.png and editable copies of the projects under models/block/bbmodel/.

Outliner groups map to parts one to one: rotor, rotor_calibrated, rotor_fractionating, crank, flywheel,
needle, governor, governor_crowned and spleen by name; the slot-0 bucket is "Swing bucket 1", the flyball
"Flyball arm 1" (the renderer turns it half a turn for the second arm). The "Vial reference" groups and
"Reservoir blood reference" are never baked into a body: they give the vial contents (filled in slot 0,
spent in slot 2, Hallowed in slot 3, each brought back to slot 0) and the reservoir fluid, which the
renderer scales by stored blood from a unit-height model. Parts keep the art's absolute coordinates; the
renderer turns each about its group origin, which these constants mirror (VialCentrifugeRenderer):

Model space is the north-facing block, the operator at z = 0 facing the dial. Rotor angles run from +x
toward -z, the direction a positive Y rotation turns in both block models and PoseStack, so slot k's
bucket hangs at k * 45 degrees and balanced pairs face each other. Buckets swing outward about the
tangent (Z) axis through PIVOT; `clearance()` sweeps them to MAX_SWING against the painted bowl, and the
flyballs to VialCentrifugeRotorRules.MAX_GOVERNOR_LIFT. Cube names are written in snake_case without
their numbering ("Bowl wall 01" -> bowl_wall).

`--preview` also writes textured renders of every stage to build/vial_centrifuge_preview.png.
Python 3 + Pillow + NumPy.
"""
from pathlib import Path
import argparse
import copy
import json
import math
import re

import blockbench_art as bb

ROOT = bb.ROOT
ASSETS = bb.ASSETS
MODELS = ASSETS / 'models/block'
BBMODEL = MODELS / 'bbmodel'
ART = bb.ART / 'stations/vial_centrifuge'
PREFIX = 'vial_centrifuge'
TEXTURE = 'hemomancy:block/' + PREFIX

# Shared with VialCentrifugeRenderer (model pixels); export() checks each against its group origin in the art.
CENTRE = (8.0, 8.0)
PIVOT = (12.0, 14.75, 8.0)         # Swing bucket 1: the slot-0 trunnion; buckets swing about Z through it
MAX_SWING = 50.0                   # VialCentrifugeRotorRules.MAX_SWING
MAX_GOVERNOR_LIFT = 40.0           # VialCentrifugeRotorRules.MAX_GOVERNOR_LIFT
CRANK_AXIS = (4.5, 8.0)            # crank / flywheel: y/z of the drive shaft (along X)
DIAL = (8.0, 4.75, 1.375)          # needle: the calibration needle pivot (about Z)
HINGE = (8.5, 22.0, 8.0)           # Flyball arm 1: the arm hinge at angle 0, swings about Z
JAR = (3.0, 3.0)                   # Reservoir blood reference: the jar axis
JAR_FLUID = (1.3, 2.4, 6.2)        # reservoir fluid radius, bottom and full height (under the Jar glass top)
SPLEEN = (8.0, 4.5, 14.125)        # spleen: the Fractionating spleen's pulse centre

STAGES = {'vial_centrifuge': 0, 'vial_centrifuge_calibrated': 1, 'vial_centrifuge_fractionating': 2}
MOVING = ('rotor', 'rotor_calibrated', 'rotor_fractionating', 'crank', 'flywheel', 'needle', 'governor',
          'governor_crowned', 'spleen')


def project(stage):
    return bb.Project.load(ART / (list(STAGES)[stage] + '.bbmodel'))


def snake(name):
    return re.sub(r'\s+\d+$', '', name).strip().lower().replace(' ', '_').replace('-', '_')


def named(cubes):
    return [dict(copy.deepcopy(c), name=snake(c['name'])) for c in cubes]


def unbaked(p):
    """Groups a stage body leaves out: its moving parts and the preview-only references."""
    return [g for g in p.group_names() if g in MOVING or g.startswith(('Swing bucket', 'Flyball arm'))
            or 'reference' in g.lower()]


# ---------------------------------------------------------------- slot turns

def quarter_back(cube, turns):
    """Turn a cube `turns` quarter turns back toward slot 0 about the rotor axis (-z toward +x per turn)."""
    c = copy.deepcopy(cube)
    for _ in range(turns):
        lo, hi = c['from'], c['to']
        c['from'] = [16 - hi[2], lo[1], lo[0]]
        c['to'] = [16 - lo[2], hi[1], hi[0]]
        o = c.get('origin', [8, 8, 8])
        c['origin'] = [16 - o[2], o[1], o[0]]
        faces = c['faces']
        c['faces'] = {'east': faces.get('north'), 'south': faces.get('east'), 'west': faces.get('south'),
                      'north': faces.get('west'), 'up': faces.get('up'), 'down': faces.get('down')}
        for side, step in (('up', 90), ('down', 270)):
            face = c['faces'][side]
            if face:
                face = dict(face)
                face['rotation'] = (int(face.get('rotation', 0) or 0) + step) % 360
                c['faces'][side] = face
        c['faces'] = {k: v for k, v in c['faces'].items() if v}
    return c


def unturned(cube):
    """Drop a slot's 45 degree Y turn about the rotor axis, leaving the cube on the quarter slot it was built on."""
    c = copy.deepcopy(cube)
    rot = c.get('rotation', [0, 0, 0])
    assert rot[0] == rot[2] == 0 and rot[1] == 45 and c['origin'][0] == 8 and c['origin'][2] == 8, c['name']
    c['rotation'] = [0, 0, 0]
    return c


def reference(p, slot, prefix):
    """Cubes of `Vial reference <slot+1>` whose names start with `prefix`, brought back to slot 0."""
    out = []
    for c in p.elements(include=[f'Vial reference {slot + 1}'], hidden=True):
        if not c['name'].startswith(prefix):
            continue
        if slot % 2:
            c = unturned(c)
        out.append(quarter_back(c, slot // 2))
    assert out, (slot, prefix)
    return out


def unit_height(cubes, bottom, height):
    """Squash the reservoir reference fill to one pixel tall from the jar floor; the renderer stretches it."""
    out = []
    for c in copy.deepcopy(cubes):
        for key in ('from', 'to'):
            c[key][1] = bottom + (c[key][1] - bottom) / height
        if 'origin' in c:
            c['origin'][1] = bottom + (c['origin'][1] - bottom) / height
        # Side faces keep the painted fill's top rows at one texel per unit of the unit-height model.
        for side in ('north', 'east', 'south', 'west'):
            face = c['faces'].get(side)
            if face and face.get('texture') is not None:
                u0, v0, u1, v1 = face['uv']
                span = (v1 - v0) / height
                face['uv'] = [u0, v0, u1, v0 + span]
        out.append(c)
    return out


# ---------------------------------------------------------------- reading the art

def parts(base, calibrated, fractionating):
    radius, bottom, _ = JAR_FLUID
    fill = base.elements(include=['Reservoir blood reference'], hidden=True)
    lo, hi = base.bounds(fill)
    return {
        'rotor': base.elements(include=['rotor']),
        'rotor_calibrated': calibrated.elements(include=['rotor_calibrated']),
        'rotor_fractionating': fractionating.elements(include=['rotor_fractionating']),
        'bucket': base.elements(include=['Swing bucket 1']),
        'vial_glass': reference(base, 0, 'Glass tube') + reference(base, 0, 'Bone vial stopper'),
        'vial_blood': reference(base, 0, 'Vial blood'),
        'vial_spent': reference(base, 2, 'Vial spent') + reference(base, 2, 'Vial smear'),
        'vial_hallowed': reference(base, 3, 'Vial hallowed'),
        'crank': base.elements(include=['crank']),
        'flywheel': calibrated.elements(include=['flywheel']),
        'governor': calibrated.elements(include=['governor']),
        'governor_crowned': fractionating.elements(include=['governor_crowned']),
        'flyball': calibrated.elements(include=['Flyball arm 1']),
        'needle': calibrated.elements(include=['needle']),
        'spleen': fractionating.elements(include=['spleen']),
        'reservoir_blood': unit_height(fill, bottom, hi[1] - lo[1]),
    }


def check_pivots(base, calibrated, fractionating):
    """The renderer's constants must be the art's group origins."""
    def near(a, b):
        return all(abs(x - y) < 1e-4 for x, y in zip(a, b))
    assert near(base.pivot('Swing bucket 1'), PIVOT), base.pivot('Swing bucket 1')
    for k in range(8):
        a = math.radians(45 * k)
        r = PIVOT[0] - CENTRE[0]
        assert near(base.pivot(f'Swing bucket {k + 1}'),
                    (CENTRE[0] + r * math.cos(a), PIVOT[1], CENTRE[1] - r * math.sin(a))), k
    assert near(base.pivot('crank'), (0, *CRANK_AXIS)) and near(calibrated.pivot('flywheel'), (0, *CRANK_AXIS))
    assert near(calibrated.pivot('needle'), DIAL) and near(fractionating.pivot('needle'), DIAL)
    assert near(calibrated.pivot('Flyball arm 1'), HINGE)
    assert near(fractionating.pivot('spleen'), SPLEEN)
    for p in (base, calibrated, fractionating):
        assert near(p.pivot('rotor' if p is base else ('rotor_calibrated' if p is calibrated else 'rotor_fractionating')),
                    (CENTRE[0], 0, CENTRE[1]))
    jar = base.pivot('Reservoir blood reference')
    assert near(jar, (JAR[0], JAR_FLUID[1], JAR[1])), jar
    fill = base.elements(include=['Reservoir blood reference'], hidden=True)
    lo, _ = base.bounds(fill)
    assert abs(JAR[0] - lo[0] - JAR_FLUID[0]) < 1e-4
    glass_top = max(c['to'][1] for c in base.elements(include=['Translucent vessel walls'])
                    if c['name'].startswith('Jar glass'))
    assert abs(glass_top - .05 - JAR_FLUID[2]) < 1e-4, glass_top


# ---------------------------------------------------------------- clearance

def corners(c):
    """World corners of a cube after its own Blockbench rotation."""
    pts = [[x, y, z] for x in (c['from'][0], c['to'][0]) for y in (c['from'][1], c['to'][1])
           for z in (c['from'][2], c['to'][2])]
    o = c.get('origin', [8, 8, 8])
    for axis, angle in enumerate(c.get('rotation', [0, 0, 0])):
        if angle:
            u, v = (axis + 1) % 3, (axis + 2) % 3
            a = math.radians(angle)
            for p in pts:
                m, n = p[u] - o[u], p[v] - o[v]
                p[u], p[v] = o[u] + m * math.cos(a) - n * math.sin(a), o[v] + m * math.sin(a) + n * math.cos(a)
    return pts


def clearance(p, swinging, bowl_group='Banded gear drum and splash bowl'):
    """Swinging buckets and vials stay over the painted bowl rim, off its floor and inside the block.

    Swept from rest to MAX_SWING about PIVOT's Z axis: a corner past the bowl wall's inner face must ride above the
    lip, every corner stays above the stained floor, and none leaves the block's footprint while spinning.
    """
    walls = p.elements(include=[bowl_group], names=lambda n: n.startswith('Bowl wall'))
    inner = min(CENTRE[0] - c['to'][0] for c in walls if c['name'] == 'Bowl wall 01')
    rim = max(c['to'][1] for c in p.elements(include=[bowl_group], names=lambda n: n.startswith('Bowl lip')))
    floor = max(c['to'][1] for c in p.elements(include=[bowl_group], names=lambda n: n.startswith('Bowl stain')))
    px, py, pz = PIVOT
    radius = px - CENTRE[0]
    worst, lowest_outside, lowest = 0, 99, 99
    for step in range(11):
        a = math.radians(MAX_SWING * step / 10)
        for c in swinging:
            for x, y, z in corners(c):
                dx, dy = x - px, y - py
                r = radius + dx * math.cos(a) - dy * math.sin(a)
                yy = py + dx * math.sin(a) + dy * math.cos(a)
                reach = math.hypot(r, z - pz)
                worst = max(worst, reach)
                lowest = min(lowest, yy)
                if reach > inner:
                    lowest_outside = min(lowest_outside, yy)
    assert worst < 8, ('a swung bucket leaves the block', worst)
    assert lowest_outside > rim, ('a swinging bucket clips the bowl rim', lowest_outside, rim)
    assert lowest > floor, ('a bucket drags on the bowl floor', lowest, floor)
    return worst, lowest_outside, rim


def flyball_clearance(flyball):
    """Flyballs lifted to the governor's full lift stay within the block's footprint."""
    hx, hy, _ = HINGE
    a = math.radians(MAX_GOVERNOR_LIFT)
    reach = 0
    for c in flyball:
        for x, y, z in corners(c):
            dx, dy = x - hx, y - hy
            reach = max(reach, abs(hx + dx * math.cos(a) - dy * math.sin(a) - CENTRE[0]))
    assert reach < 8, ('a lifted flyball leaves the block', reach)
    return reach


# ---------------------------------------------------------------- export

def blockstates():
    variants = {}
    for name, stage in STAGES.items():
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            entry = {'model': 'hemomancy:block/' + name}
            if angle:
                entry['y'] = angle
            variants['facing=%s,stage=%d' % (facing, stage)] = entry
    return {'variants': variants}


def export():
    projects = [project(t) for t in range(3)]
    base, calibrated, fractionating = projects
    for p in projects[1:]:
        assert p.atlas.tobytes() == base.atlas.tobytes(), f'{p.path.name} paints a different atlas'
    check_pivots(*projects)
    table = parts(*projects)
    for p in projects:
        clearance(p, table['bucket'] + table['vial_glass'])
    flyball_clearance(table['flyball'])
    assert bb.copy_atlas(base, PREFIX) == TEXTURE
    for name, t in STAGES.items():
        p = projects[t]
        model = bb.block_model(name, named(p.elements(exclude=unbaked(p))), base, TEXTURE, render_type='translucent')
        assert 'loader' not in model, name
    for part, cubes in table.items():
        glass = part == 'vial_glass'
        model = bb.block_model('%s_%s' % (PREFIX, part), named(cubes), base, TEXTURE,
                               render_type='translucent' if glass else 'minecraft:cutout')
        assert 'loader' not in model, part
    for name, t in STAGES.items():
        bb.write_json(BBMODEL / (name + '.bbmodel'), json.loads(projects[t].path.read_text(encoding='utf-8')))
    (ASSETS / 'blockstates/vial_centrifuge.json').write_text(json.dumps(blockstates(), indent=2) + '\n', encoding='utf-8')
    return table


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        export()
        print('Exported Vial Centrifuge stage bodies, animated parts, Blockbench copies, atlas and blockstate.')
    if args.preview:
        import vial_centrifuge_preview
        print(vial_centrifuge_preview.render())
