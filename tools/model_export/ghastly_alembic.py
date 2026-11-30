"""Export the Ghastly Alembic from the owner's painted Blockbench art (docs/art/stations/ghastly_alembic/).

The art pass of 2026-11-28 painted one free-format project per stage over one shared atlas
(ghastly_alembic_atlas.png, one texel per grid unit): the base sand-bath cucurbit under its ghast-pale
still head, the Hematic Condenser worm tub and the Athanor hearth, bellows and fuel tower that raise the
whole train. This script reads those projects through blockbench_art and writes:

- block/ghastly_alembic (base, cold sand) and block/ghastly_alembic_on (the hidden "Lit bath and coals"
  group in place of "Cold sand bed"): the blockstate's stage-0 models;
- block/ghastly_alembic_condenser and block/ghastly_alembic_athanor: the part models
  GhastlyAlembicRenderer draws for stages 1 and 2 (their blockstate model is the empty
  ghastly_alembic_upgraded). The Athanor art reaches 38 px up, so its JSON is lowered by LIFT and the
  renderer raises it back by AlembicGeometry.ATHANOR_LIFT;
- item/ghastly_alembic, the atlas as textures/block/ghastly_alembic.png, editable copies of the three
  projects under models/block/bbmodel/ (with the item display transforms), the pale
  ghastly_alembic_glass texture other stations still share, and the generated AlembicGeometry.java:
  collision boxes per stage plus the fluid column, firebox and effect anchors, all read from the art.

Hidden "Stored blood reference" groups are never baked: they place the renderer's fluid column.
Model space is the north-facing controller block, the operator at z = 0; the train runs west (low x) and
the Athanor's fuel tower stands east. Cube names are written in snake_case without their numbering
("Cucurbit glass 01" -> cucurbit_glass) so tests and tools can find parts.

`--preview` also writes textured renders of every stage to build/ghastly_alembic_preview.png.
Python 3 + Pillow + NumPy.
"""
from pathlib import Path
import argparse
import json
import math
import re

import blockbench_art as bb

ROOT = bb.ROOT
ASSETS = bb.ASSETS
MODELS = ASSETS / 'models/block'
BBMODEL = MODELS / 'bbmodel'
ART = bb.ART / 'stations/ghastly_alembic'
GEOMETRY = ROOT / 'src/main/java/com/vincenthuto/hemomancy/common/block/harbinger/crafting/AlembicGeometry.java'
ATLAS = 'ghastly_alembic'
TEXTURE = 'hemomancy:block/' + ATLAS

DISPLAY = {
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2, 0], 'scale': [0.22, 0.22, 0.22]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 1, 0], 'scale': [0.22, 0.22, 0.22]},
    'ground': {'translation': [0, 3, 0], 'scale': [0.2, 0.2, 0.2]},
    'gui': {'rotation': [30, 225, 0], 'translation': [1, -2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [1, -3.5, 0], 'scale': [0.24, 0.24, 0.24]},
}
COLD, LIT, BLOOD = 'Cold sand bed', 'Lit bath and coals', 'Stored blood reference'


def project(stage):
    return bb.Project.load(ART / (['ghastly_alembic', 'ghastly_alembic_condenser', 'ghastly_alembic_athanor'][stage]
                                  + '.bbmodel'))


def snake(name):
    return re.sub(r'\s+\d+$', '', name).strip().lower().replace(' ', '_').replace('-', '_')


def named(cubes):
    return [dict(c, name=snake(c['name'])) for c in cubes]


def cube(p, name):
    found = [c for c in p.data['elements'] if c['name'] == name]
    assert found, f'{p.path.name}: no cube {name!r}'
    return found[0]


def bounds(c):
    """Axis-aligned bounds of a cube after its rotation, in model pixels."""
    corners = [[x, y, z] for x in (c['from'][0], c['to'][0]) for y in (c['from'][1], c['to'][1])
               for z in (c['from'][2], c['to'][2])]
    origin = c.get('origin', [8, 8, 8])
    for axis, angle in enumerate(c.get('rotation', [0, 0, 0])):
        if not angle:
            continue
        u, v = (axis + 1) % 3, (axis + 2) % 3
        a = math.radians(angle)
        for p in corners:
            m, n = p[u] - origin[u], p[v] - origin[v]
            p[u] = origin[u] + m * math.cos(a) - n * math.sin(a)
            p[v] = origin[v] + m * math.sin(a) + n * math.cos(a)
    return [min(p[i] for p in corners) for i in range(3)], [max(p[i] for p in corners) for i in range(3)]


# ---------------------------------------------------------------- anchors read from the art

def anchors(base, condenser, athanor):
    """Every number the Java side reads, each taken from the group that places it."""
    lift = cube(athanor, 'Pan 01')['from'][1] - cube(base, 'Pan 01')['from'][1]
    assert lift == cube(athanor, 'Head gutter 01')['from'][1] - cube(condenser, 'Head gutter 01')['from'][1]
    # Stored blood reference: the column's floor and its octagon (pane 1 is the west flat).
    panes = [c for c in base.elements(include=[BLOOD], hidden=True) if c['name'].startswith('Blood volume pane')]
    bottom = min(c['from'][1] for c in panes)
    radius = 8 - cube(base, 'Blood volume pane 1')['from'][0]
    # The column fills to a quarter pixel under the glass top, where the shoulder sits.
    glass_top = max(c['to'][1] for c in base.elements(include=['Translucent glass vessels'])
                    if c['name'].startswith('Cucurbit glass'))
    top = glass_top - .25
    # Athanor firebox mouth (Firebox back), the glow plane just behind the grate bars.
    back = cube(athanor, 'Firebox back 01')
    bars = max(c['to'][2] for c in athanor.data['elements'] if c['name'].startswith('Firebox bar'))
    firebox = [back['from'][0], back['from'][1], back['to'][0], back['to'][1], round(bars + .05, 4)]
    # Weeping still head: the tears' tips, where the lit still drips onto the gutter (per stage, absolute).
    tears = []
    for p in (base, condenser, athanor):
        tips = [c for c in p.data['elements'] if c['name'].startswith('Ghast tear')]
        tears.append([[round((t['from'][0] + t['to'][0]) / 2, 4), t['from'][1], t['from'][2]] for t in tips])
    # Bath sand surface (Cold sand bed / the bath group's Sand): vapour rises off the ring outside the glass.
    sand = []
    for p in (base, condenser, athanor):
        s = cube(p, 'Sand 01')
        sand.append([8.0, s['to'][1], 8.0, 8 - s['from'][0]])
    glass_radius = 8 - cube(base, 'Cucurbit glass 03')['from'][0]
    # Coals glowing under the trivet (the hidden lit group), base and Condenser heat.
    coals = [c for c in base.elements(include=[LIT], hidden=True) if c['name'].startswith('Hot coal')]
    lo, hi = base.bounds(coals)
    coal = [lo[0], hi[1], lo[2], hi[0], hi[2]]
    # Condenser worm tub brine (steams faintly) and the Athanor flue cap top (its smoke).
    tubs = []
    for p in (condenser, athanor):
        b = cube(p, 'Tub brine 01')
        tubs.append([(b['from'][0] + b['to'][0]) / 2, b['to'][1], (b['from'][2] + b['to'][2]) / 2,
                     (b['to'][0] - b['from'][0]) / 2])
    flue = cube(athanor, 'Flue cap 01')
    flue = [(flue['from'][0] + flue['to'][0]) / 2, flue['to'][1], (flue['from'][2] + flue['to'][2]) / 2]
    return dict(lift=lift, fluid=(radius, bottom, top), firebox=firebox, tears=tears, sand=sand,
                glass_radius=glass_radius, coal=coal, tubs=tubs, flue=flue)


# ---------------------------------------------------------------- export

def stage_cubes(base, condenser, athanor):
    return {
        'ghastly_alembic': base.elements(),
        'ghastly_alembic_on': base.elements(exclude=[COLD]) + base.elements(include=[LIT], hidden=True),
        'ghastly_alembic_condenser': condenser.elements(),
        'ghastly_alembic_athanor': athanor.elements(),
    }


def editable(p, name):
    data = json.loads(p.path.read_text(encoding='utf-8'))
    data['display'] = DISPLAY
    bb.write_json(BBMODEL / (name + '.bbmodel'), data)


def glass_texture():
    """Pale, mostly clear pane with one highlight streak and soft edges (shared with other stations)."""
    from PIL import Image
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        colour, alpha = (226, 212, 218), 34
        if x in (3, 4):
            colour, alpha = (255, 242, 246), 118
        elif x in (2, 5):
            colour, alpha = (240, 226, 232), 64
        elif x in (0, 15):
            colour, alpha = (196, 176, 186), 82
        for y in range(16):
            speck = x == 11 and y % 6 == 1
            image.putpixel((x, y), colour + ((alpha + 50) if speck else alpha,))
    image.save(ASSETS / 'textures/block/ghastly_alembic_glass.png')


def geometry(cubes, a):
    rows = []
    for name in ('ghastly_alembic', 'ghastly_alembic_condenser', 'ghastly_alembic_athanor'):
        boxes = set()
        for c in cubes[name]:
            lo, hi = bounds(c)
            boxes.add(tuple([math.floor(round(v * 4, 3)) / 4 for v in lo] + [math.ceil(round(v * 4, 3)) / 4 for v in hi]))
        rows.append('        {\n' + ''.join('            {%s},\n' % ', '.join(repr(float(v)) for v in box)
                                         for box in sorted(boxes)) + '        },\n')

    def floats(values):
        return ', '.join('%sf' % round(float(v), 4) for v in values)

    def rows3(table):
        return ', '.join('{%s}' % ', '.join('{%s}' % floats(p) for p in stage) for stage in table)

    radius, bottom, top = a['fluid']
    java = GEOMETRY_TEMPLATE.format(
        lift=int(a['lift']), fluid_radius=round(radius, 4), fluid_bottom=bottom, fluid_top=top,
        firebox=floats(a['firebox']), tears=rows3(a['tears']),
        sand=', '.join('{%s}' % floats(s) for s in a['sand']), glass=round(a['glass_radius'], 4),
        coal=floats(a['coal']), tubs=', '.join('{%s}' % floats(t) for t in a['tubs']), flue=floats(a['flue']),
        boxes=''.join(rows))
    GEOMETRY.write_text(java, encoding='utf-8')


GEOMETRY_TEMPLATE = '''package com.vincenthuto.hemomancy.common.block.harbinger.crafting;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Generated by tools/model_export/ghastly_alembic.py from the painted stage art in docs/art/stations/ghastly_alembic/.
 * Every anchor is in model pixels of the north-facing controller (the operator at z = 0); {{@link #at}} turns one to
 * the placed facing.
 */
public final class AlembicGeometry {{
    /** The Athanor raises the Condenser train onto its hearth (Pan 01 between the Condenser and Athanor art). */
    public static final double ATHANOR_LIFT = {lift}.0 / 16.0;
    /** Octagonal fluid column inside the cucurbit (Stored blood reference), in pixels of the unlifted still. */
    public static final float FLUID_RADIUS = {fluid_radius}f, FLUID_BOTTOM = {fluid_bottom}f, FLUID_TOP = {fluid_top}f;
    /** Athanor firebox mouth (Firebox back): x0, y0, x1, y1 and the glow plane z behind the grate bars. */
    public static final float[] FIREBOX = {{{firebox}}};
    /** Per stage, the tips of the still head's two blood tears (Ghast tear), where the lit still weeps. */
    public static final float[][][] TEARS = {{{tears}}};
    /** Per stage, the bath sand surface (Sand): centre x, top y, centre z and outer radius. */
    public static final float[][] SAND = {{{sand}}};
    /** Outer radius of the cucurbit glass; vapour rises from the sand between it and the pan lip. */
    public static final float GLASS_RADIUS = {glass}f;
    /** Coals under the trivet (Lit bath and coals): x0, top y, z0, x1, z1. */
    public static final float[] COALS = {{{coal}}};
    /** Condenser and Athanor worm tub brine surface (Tub brine): centre x, y, centre z and half width. */
    public static final float[][] TUB = {{{tubs}}};
    /** Athanor flue cap top (Flue cap): x, y, z. */
    public static final float[] FLUE = {{{flue}}};
    private static final double[][][] BOXES = {{
{boxes}    }};
    private static final Map<BlockPos, VoxelShape>[][] CELLS = buildCells();

    private AlembicGeometry() {{}}

    public static Map<BlockPos, VoxelShape> cells(int stage, Direction facing) {{
        return CELLS[Math.clamp(stage, 0, 2)][facing.get2DDataValue()];
    }}

    public static VoxelShape shape(int stage, Direction facing, BlockPos offset) {{
        return cells(stage, facing).getOrDefault(offset, Shapes.empty());
    }}

    /** A north-frame model pixel turned to {{@code facing}} about the controller's centre, in world space. */
    public static Vec3 at(BlockPos pos, Direction facing, double x, double y, double z) {{
        double dx = x / 16 - .5, dz = z / 16 - .5;
        double rx = switch (facing) {{ case EAST -> -dz; case SOUTH -> -dx; case WEST -> dz; default -> dx; }};
        double rz = switch (facing) {{ case EAST -> dx; case SOUTH -> -dz; case WEST -> -dx; default -> dz; }};
        return new Vec3(pos.getX() + .5 + rx, pos.getY() + y / 16, pos.getZ() + .5 + rz);
    }}

    @SuppressWarnings("unchecked")
    private static Map<BlockPos, VoxelShape>[][] buildCells() {{
        Map<BlockPos, VoxelShape>[][] result = new Map[3][4];
        for (int stage = 0; stage < 3; stage++) {{
            for (Direction facing : Direction.Plane.HORIZONTAL) {{
                Map<BlockPos, VoxelShape> cells = new LinkedHashMap<>();
                for (double[] box : BOXES[stage]) {{
                    double x0=box[0], z0=box[2], x1=box[3], z1=box[5];
                    int turns = switch (facing) {{ case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; }};
                    for (int turn = 0; turn < turns; turn++) {{
                        double nextX0=16-z1, nextX1=16-z0;
                        z0=x0; z1=x1; x0=nextX0; x1=nextX1;
                    }}
                    VoxelShape shape = Block.box(x0, box[1], z0, x1, box[4], z1);
                    for (int x=(int)Math.floor(x0/16); x<(int)Math.ceil(x1/16); x++)
                        for (int y=(int)Math.floor(box[1]/16); y<(int)Math.ceil(box[4]/16); y++)
                            for (int z=(int)Math.floor(z0/16); z<(int)Math.ceil(z1/16); z++) {{
                                BlockPos offset = new BlockPos(x,y,z);
                                VoxelShape clipped = Shapes.join(shape.move(-x,-y,-z), Shapes.block(), BooleanOp.AND);
                                if (!clipped.isEmpty()) cells.merge(offset, clipped, Shapes::or);
                            }}
                }}
                // One box per cell keeps the hover outline readable over the glass; collision follows it.
                cells.replaceAll((offset, shape) -> Shapes.create(shape.bounds()));
                result[stage][facing.get2DDataValue()] = Map.copyOf(cells);
            }}
        }}
        return result;
    }}
}}
'''


def export():
    base, condenser, athanor = project(0), project(1), project(2)
    a = anchors(base, condenser, athanor)
    cubes = stage_cubes(base, condenser, athanor)
    atlas = bb.copy_atlas(base, ATLAS)
    assert atlas == TEXTURE
    for p in (condenser, athanor):
        assert p.atlas.tobytes() == base.atlas.tobytes(), f'{p.path.name} paints a different atlas'
    for name, stage_cubes_ in cubes.items():
        offset = (0, a['lift'], 0) if name.endswith('athanor') else (0, 0, 0)
        model = bb.block_model(name, named(stage_cubes_), base, TEXTURE, offset=offset, render_type='translucent',
                               display=DISPLAY)
        # Tall glass and the open frame read wrong with vanilla corner occlusion; the loader never needs OBJ here.
        assert 'loader' not in model, f'{name} needs a free rotation the JSON cannot hold'
    bb.write_json(ASSETS / 'models/item/ghastly_alembic.json', {'parent': 'hemomancy:block/ghastly_alembic'})
    for name, p in (('ghastly_alembic', base), ('ghastly_alembic_condenser', condenser),
                    ('ghastly_alembic_athanor', athanor)):
        editable(p, name)
    glass_texture()
    geometry(cubes, a)
    return a


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        export()
        print('Exported Ghastly Alembic stage models, Blockbench copies, atlas and AlembicGeometry.java.')
    if args.preview:
        import ghastly_alembic_preview
        print(ghastly_alembic_preview.render())
