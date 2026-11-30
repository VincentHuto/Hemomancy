"""Export the Somatic Loom from the owner's painted Blockbench project (docs/art/stations/somatic_loom/).

The art is one project over one atlas (`somatic_loom.png`, one texel per grid unit) carrying all three upgrade
stages: the visible groups are the base loom, the hidden "Ganglionic growth" and "Cortical crown and myelinated warp"
groups are what each upgrade grows. Every stage is a whole cutout body, chosen by the blockstate's `stage`:

- base: every visible group but the glass and the stocked thread and enzyme;
- Ganglionic (`somatic_loom_ganglionic`): the base without "Base ganglion and trim", plus "Ganglionic growth"
  (its larger ganglion encloses the base knot, so the base one is dropped rather than left z-fighting inside it);
- Cortical (`somatic_loom_cortical`): the Ganglionic body plus "Cortical crown and myelinated warp".

"Translucent enzyme vials" is the shared translucent `somatic_loom_glass` layer every stage applies. The eight
"Stocked <Temper>" groups are previews of a full loom, never baked into the block: their "Cop" cubes become the
`somatic_loom_cop_<temper>` parts SomaticLoomRenderer winds up from the pirn floor by spun thread, their "Vial" cubes
the `somatic_loom_vial_<temper>` liquids it fills by stored enzyme (both at full height; the renderer scales them by
fill about PIRN_FLOOR / VIAL_FLOOR). The item model is the base body, glass and every stocked group (pirns wound,
vials full).

The loom has no moving parts: the warp, shuttle, reed, heddles and treadles are baked. The renderer's effects (vein
fill, ganglion glow, feeler tips, warp glow, woven bands, the echo, items) follow SomaticLoomGeometry.java, written
here from the art's cubes. Model space is the north-facing main block: the weaver stands at -z (the front filler),
the warp roll sits in the back filler, and the castle rises into the filler above.

Also writes the atlas to textures/block/somatic_loom.png and an editable copy of the project (with the display
transforms) to models/block/bbmodel/somatic_loom.bbmodel. Python 3 + Pillow.
"""
import json

import blockbench_art as art

NAME = 'somatic_loom'
SOURCE = art.ART / 'stations' / NAME / (NAME + '.bbmodel')
TEMPERS = ('animus', 'flammeus', 'ductilis', 'lux', 'mortem', 'congeatio', 'ferric', 'tenebris')
GLASS = 'Translucent enzyme vials'
BASE_GANGLION = 'Base ganglion and trim'
GANGLIONIC = 'Ganglionic growth'
CORTICAL = 'Cortical crown and myelinated warp'
STOCKED = tuple('Stocked ' + t.capitalize() for t in TEMPERS)
STAGES = ('', '_ganglionic', '_cortical')

# Renderer anchors the art has no group for: the memory over the fell, catalysts laid on the fresh cloth, the
# pattern above the ganglion and the echo standing on the warp between the reed and the heddles.
MEMORY_Y = 18.5
CATALYST_ROW = (3.5, 12.5, 17.0, 2.2)        # x0, x1, y, z
PREVIEW_Y = 27.5
ECHO = (8.0, 15.0, 12.5)

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.5, 0], 'scale': [.32, .32, .32]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.15, .15, .15]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, -2, 0], 'scale': [.3, .3, .3]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 9, 0], 'scale': [.4, .4, .4]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2, 0], 'scale': [.12, .12, .12]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2, 0], 'scale': [.12, .12, .12]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [.13, .13, .13]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [.13, .13, .13]},
}


def body(project, stage):
    """The cutout body of one stage (0 base, 1 Ganglionic, 2 Cortical)."""
    cubes = project.elements(exclude=(GLASS, BASE_GANGLION if stage else GLASS) + STOCKED)
    if stage >= 1:
        cubes += project.elements([GANGLIONIC], hidden=True)
    if stage >= 2:
        cubes += project.elements([CORTICAL], hidden=True)
    return cubes


def stocked(project, temper, kind):
    """The cop ('Cop') or vial liquid ('Vial') cubes of one temper's stocked preview group."""
    return project.elements(['Stocked ' + temper.capitalize()], names=lambda n: n.startswith(kind + ' '))


def staged_blockstate():
    """Facing x stage multipart: each stage's cutout body, and the shared vial glass at every stage."""
    parts = []
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for stage, suffix in enumerate(STAGES):
            apply = {'model': 'hemomancy:block/' + NAME + suffix}
            if angle:
                apply['y'] = angle
            parts.append({'apply': apply, 'when': {'facing': facing, 'stage': str(stage)}})
        glass = {'model': 'hemomancy:block/' + NAME + '_glass'}
        if angle:
            glass['y'] = angle
        parts.append({'apply': glass, 'when': {'facing': facing}})
    return {'multipart': parts}


# ---------------------------------------------------------------- anchors for SomaticLoomGeometry.java

def named(project, group, prefix, hidden=False):
    cubes = project.elements([group], names=lambda n: n.startswith(prefix), hidden=hidden)
    assert cubes, f'no {prefix!r} cubes in {group!r}'
    return sorted(cubes, key=lambda c: (c['from'][0], c['from'][2]))


def centre(cube, axis):
    return (cube['from'][axis] + cube['to'][axis]) / 2


def anchors(project):
    a = {}
    threads = named(project, 'Nerve warp and shuttle', 'Warp thread')
    a['warp_x'] = [centre(c, 0) for c in threads]
    a['warp_top'] = [c['to'][1] for c in threads]
    a['thread_half'] = (threads[0]['to'][0] - threads[0]['from'][0]) / 2
    a['warp_end_z'] = threads[0]['to'][2]
    tapestry = named(project, 'Burgundy tapestry and woven fell', 'Tapestry 001')[0]
    a['fell_z'] = tapestry['to'][2]
    a['fell_y'] = centre(tapestry, 1)
    a['cloth'] = (tapestry['to'][1], tapestry['from'][0], tapestry['to'][0], tapestry['from'][2])
    a['veins'] = [c['from'] + c['to'] for c in named(project, 'Iron-bound bloodwood frame', 'Upright vein')]
    a['crossbar_vein'] = named(project, 'Heddles, pulleys and ganglion', 'Crossbar vein')[0]
    a['crossbar_vein'] = a['crossbar_vein']['from'] + a['crossbar_vein']['to']
    knots = [named(project, BASE_GANGLION, 'Ganglion 001')[0], named(project, GANGLIONIC, 'Ganglion 002', True)[0]]
    knots.append(knots[1])  # Cortical keeps the Ganglionic knot and crowns it
    a['ganglion_x'], a['ganglion_z'] = centre(knots[0], 0), centre(knots[0], 2)
    a['ganglion'] = [((k['to'][0] - k['from'][0]) / 2, k['from'][1], k['to'][1], (k['to'][2] - k['from'][2]) / 2)
                     for k in knots]
    a['feeler_tips'] = [(centre(c, 0), centre(c, 1), centre(c, 2)) for c in named(project, GANGLIONIC, 'Feeler tip', True)]
    pirns, cop_lo, cop_hi, vial_lo, vial_hi = [], [], [], [], []
    for t in TEMPERS:
        cops, vial = stocked(project, t, 'Cop'), stocked(project, t, 'Vial')
        lo, hi = project.bounds(cops)
        pirns.append(((lo[0] + hi[0]) / 2, (lo[2] + hi[2]) / 2))
        cop_lo.append(lo[1]); cop_hi.append(hi[1])
        vlo, vhi = project.bounds(vial)
        vial_lo.append(vlo[1]); vial_hi.append(vhi[1])
    a['pirns'] = pirns
    a['pirn_floor'], a['pirn_height'] = min(cop_lo), max(cop_hi) - min(cop_lo)
    a['vial_floor'], a['vial_depth'] = min(vial_lo), max(vial_hi) - min(vial_lo)
    return a


GEOMETRY = art.ROOT / 'src/main/java/com/vincenthuto/hemomancy/common/block/harbinger/crafting/SomaticLoomGeometry.java'


def fmt(v):
    v = round(v, 4)
    return ('%.4f' % v).rstrip('0').rstrip('.') + 'f' if v % 1 else '%.1ff' % v


def floats(values):
    return '{' + ', '.join(fmt(v) for v in values) + '}'


def geometry_java(a):
    indent = ',\n' + ' ' * 12
    veins = indent.join(floats(v) for v in a['veins'])
    pirns = indent.join(floats(p) for p in a['pirns'])
    feelers = indent.join(floats(t) for t in a['feeler_tips'])
    radii, feet, tops, depths = (floats(column) for column in zip(*a['ganglion']))
    top, x0, x1, front = a['cloth']
    cx0, cx1, cy, cz = CATALYST_ROW
    return f"""package com.vincenthuto.hemomancy.common.block.harbinger.crafting;

/**
 * Generated by tools/model_export/somatic_loom.py from docs/art/stations/somatic_loom/somatic_loom.bbmodel: pixels of
 * the north-facing loom the ritual effects follow. Each value names the art group it was read from.
 */
public final class SomaticLoomGeometry {{
    /** "Nerve warp and shuttle": warp thread centres across x and the top of each (the raised or lowered shed). */
    public static final float[] WARP_X = {floats(a['warp_x'])};
    public static final float[] WARP_TOP = {floats(a['warp_top'])};
    public static final float THREAD_HALF = {fmt(a['thread_half'])};
    /** Threads run from the fell back to the back rest. */
    public static final float FELL_Z = {fmt(a['fell_z'])}, WARP_END_Z = {fmt(a['warp_end_z'])};
    /** "Burgundy tapestry and woven fell": the tapestry's mid height, then its top surface from the breast beam to the fell. */
    public static final float FELL_Y = {fmt(a['fell_y'])};
    public static final float CLOTH_TOP = {fmt(top)}, CLOTH_X0 = {fmt(x0)}, CLOTH_X1 = {fmt(x1)}, CLOTH_FRONT_Z = {fmt(front)};
    /** "Iron-bound bloodwood frame" upright veins {{x0, y0, z0, x1, y1, z1}}, then the crossbar vein to the ganglion. */
    public static final float[][] UPRIGHT_VEINS = {{
            {veins}
    }};
    public static final float[] CROSSBAR_VEIN = {floats(a['crossbar_vein'])};
    /**
     * "Base ganglion and trim" / "Ganglionic growth": the knot's centre, then by stage its half width across x
     * (radius), foot, top and half depth along z. The knot is a box wider than deep.
     */
    public static final float GANGLION_X = {fmt(a['ganglion_x'])}, GANGLION_Z = {fmt(a['ganglion_z'])};
    public static final float[] GANGLION_RADII = {radii}, GANGLION_FEET = {feet}, GANGLION_TOPS = {tops};
    public static final float[] GANGLION_DEPTHS = {depths};
    /** "Ganglionic growth" feeler tips {{x, y, z}}, hooked toward the echo. */
    public static final float[][] FEELER_TIPS = {{
            {feelers}
    }};
    /** "Stocked <Temper>" cops: pirn (x, z) in EnumBloodTemper order, wound from PIRN_FLOOR up to PIRN_HEIGHT pixels. */
    public static final float[][] PIRNS = {{
            {pirns}
    }};
    public static final float PIRN_FLOOR = {fmt(a['pirn_floor'])}, PIRN_HEIGHT = {fmt(a['pirn_height'])};
    /** "Stocked <Temper>" vials share the pirn (x, z); liquid stands from VIAL_FLOOR up to VIAL_DEPTH pixels at full stock. */
    public static final float VIAL_FLOOR = {fmt(a['vial_floor'])}, VIAL_DEPTH = {fmt(a['vial_depth'])};
    /** Renderer anchors with no art group: the memory over the fell, the pattern over the ganglion. */
    public static final float MEMORY_Y = {fmt(MEMORY_Y)}, PREVIEW_Y = {fmt(PREVIEW_Y)};
    /** Catalysts lie in a row on the fresh cloth in front of the fell. */
    public static final float CATALYST_X0 = {fmt(cx0)}, CATALYST_X1 = {fmt(cx1)}, CATALYST_Y = {fmt(cy)}, CATALYST_Z = {fmt(cz)};
    /** Where the echo's feet stand on the warp, between the reed and the heddles. */
    public static final float ECHO_X = {fmt(ECHO[0])}, ECHO_Y = {fmt(ECHO[1])}, ECHO_Z = {fmt(ECHO[2])};

    private SomaticLoomGeometry() {{
    }}
}}
"""


def export():
    project = art.Project.load(SOURCE)
    texture = art.copy_atlas(project, NAME)
    bodies = [body(project, stage) for stage in range(len(STAGES))]
    art.block_model(NAME, bodies[0], project, texture, display=DISPLAY)
    for suffix, cubes in zip(STAGES[1:], bodies[1:]):
        art.block_model(NAME + suffix, cubes, project, texture)
    glass = project.elements([GLASS])
    art.block_model(NAME + '_glass', glass, project, texture, render_type='translucent')
    for t in TEMPERS:
        art.block_model(NAME + '_cop_' + t, stocked(project, t, 'Cop'), project, texture)
        art.block_model(NAME + '_vial_' + t, stocked(project, t, 'Vial'), project, texture, render_type='translucent')
    # The inventory loom carries its body, glass and every stocked group inline: pirns wound, vials full.
    item = bodies[0] + glass + project.elements(list(STOCKED))
    assert all(art.vanilla_legal(c) for c in item), 'item cubes need an OBJ'
    art.write_json(art.MODELS / 'item' / (NAME + '.json'),
                   art.json_model(item, project.size, texture, 'translucent', display=DISPLAY))
    blockstate = art.ASSETS / 'blockstates' / (NAME + '.json')
    blockstate.write_text(json.dumps(staged_blockstate(), indent=2) + '\n', encoding='utf-8')
    editable = json.loads(SOURCE.read_text(encoding='utf-8'))
    editable['display'] = DISPLAY
    (art.MODELS / 'block' / 'bbmodel').mkdir(parents=True, exist_ok=True)
    (art.MODELS / 'block' / 'bbmodel' / (NAME + '.bbmodel')).write_text(json.dumps(editable), encoding='utf-8')
    a = anchors(project)
    GEOMETRY.write_text(geometry_java(a), encoding='utf-8')
    return bodies


if __name__ == '__main__':
    stages = export()
    print('Exported Somatic Loom: ' + ', '.join('%s %d' % (s or 'base', len(c)) for s, c in zip(STAGES, stages)))
