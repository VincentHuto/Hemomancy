"""Export the Hematic Armature from the owner's painted Blockbench art: a restraint frame the subject stands in while
armor is remade on the body, four reagent bowls, its Consecrated chains, candles and banners, and the Monolithic
cornerstone with its heart reservoir and calcified spine.

The art (2026-11-28) lives in docs/art/stations/hematic_armature/: one free-format project per stage
(`hematic_armature`, `_consecrated`, `_monolithic`) over the shared 512x256 `hematic_armature_atlas.png`, one texel
per model unit. This script reads them through `blockbench_art` and writes:

- the three stage bodies, split into sections (below);
- the parts HematicArmatureRenderer draws: both banners per stage (`banner`, `banner_east`, `banner_monolithic`,
  `banner_monolithic_east`, written relative to their hinge, the group origin), the stored blood in each side vial
  (`vial_blood`, `vial_blood_east`) and in the Monolithic heart (`heart_blood`), and the heart's glass
  (`heart_glass`), each written relative to its reference group's origin;
- the atlas, unchanged, as `textures/block/hematic_armature.png`;
- the blockstate, the builtin item model and the generated ArmatureGeometry.java (collision cells, the footprint,
  bowl anchors, the dais the subject stands on, fluid boxes and banner hinges), every number read from the art.

The art is edited in Blockbench, never here; run this script after an edit. `--preview` also writes textured renders
of every stage to build/hematic_armature_preview.png (hematic_armature_preview.py).

Model space is the north-facing controller block: the subject stands on the dais at its centre facing north (low z),
where the viewer and the two low front bowls are. The frame is five cells wide (x -32..48) and five tall; vanilla
model elements must stay inside -16..32, so each stage is split on export. The controller's blockstate model keeps
everything inside those bounds; the west and east bowl wings (shifted 16 px) and the upper frame (lowered 48 px)
become standalone sections the renderer draws back in place. A cube taller than its section (the posts, their
plates, the spinal cord) is cut at y = 32 with its side UVs split to match, so no art is lost.

Reference groups are never baked: `West/East vial fill reference` and `Heart fill reference` are fluid previews whose
origins are the fluid floors the renderer fills from.

Python 3 + Pillow (+ NumPy for the preview).
"""
import argparse
import copy
import json
import math

import blockbench_art as ba

ROOT = ba.ROOT
ASSETS = ba.ASSETS
MODELS = ba.MODELS / 'block'
ART = ba.ART / 'stations/hematic_armature'
GEOMETRY = ROOT / 'src/main/java/com/vincenthuto/hemomancy/common/block/harbinger/crafting/ArmatureGeometry.java'
PREFIX = 'hematic_armature'
TEXTURE = f'hemomancy:block/{PREFIX}'

STAGES = {'hematic_armature': 0, 'hematic_armature_consecrated': 1, 'hematic_armature_monolithic': 2}
# Sections: name -> (dx, dy) subtracted on export so the section fits vanilla's element bounds.
SECTIONS = {'body': (0, 0), 'west': (-16, 0), 'east': (16, 0), 'upper': (0, 48)}
# Cells relative to the controller, north-facing; the subject's column needs no geometry.
FOOTPRINT = sorted([(x, 0, 0) for x in range(-2, 3)] + [(-1, 0, -1), (1, 0, -1)]
                   + [(x, 1, 0) for x in range(-2, 3)] + [(x, 2, 0) for x in range(-1, 2)]
                   + [(x, 3, 0) for x in range(-1, 2)] + [(0, 4, 0)])
SUBJECT_CELLS = [(0, 1, 0), (0, 2, 0)]

BANNERS = ('West banner', 'East banner')
VIALS = ('West vial fill reference', 'East vial fill reference')
HEART_FILL = 'Heart fill reference'
REFERENCES = VIALS + (HEART_FILL,)
ITEM_LIFT = 3.25                   # a held reagent floats this far over its bowl's stain
VIAL_HEADROOM = .2                 # the vial fluid stops this far under its glass top
HEART_HEADROOM = .1                # and the heart's under its glass top

# Part model name -> (stage project, group or cube-name prefix, origin group). Written relative to the origin.
PARTS = {
    'banner': ('hematic_armature_consecrated', 'West banner', 'West banner'),
    'banner_east': ('hematic_armature_consecrated', 'East banner', 'East banner'),
    'banner_monolithic': ('hematic_armature_monolithic', 'West banner', 'West banner'),
    'banner_monolithic_east': ('hematic_armature_monolithic', 'East banner', 'East banner'),
    'vial_blood': ('hematic_armature', 'West vial fill reference', 'West vial fill reference'),
    'vial_blood_east': ('hematic_armature', 'East vial fill reference', 'East vial fill reference'),
    'heart_blood': ('hematic_armature_monolithic', HEART_FILL, HEART_FILL),
    'heart_glass': ('hematic_armature_monolithic', 'Heart glass', HEART_FILL),
}
FLUIDS = {'vial_blood', 'vial_blood_east', 'heart_blood'}

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
    'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'rotation': [0, 180, 0], 'scale': [0.5, 0.5, 0.5]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 4, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [0.4, 0.4, 0.4]},
}


def project(name):
    return ba.Project.load(ART / f'{name}.bbmodel')


def base_name(cube):
    """'Restraint chain 03' -> 'Restraint chain'."""
    head, _, tail = cube['name'].rpartition(' ')
    return head if tail.isdigit() else cube['name']


def named(p, prefix):
    return p.elements(names=lambda n: n.rpartition(' ')[0] == prefix)


# Cubes that never collide: restraint hardware the subject steps in among, the calcified spine, chains and flames.
PASSABLE = {'Cuff', 'Cuff binding', 'Restraint chain', 'Candle flame core', 'Candle flame tip'}
PASSABLE_GROUPS = ('Calcified spine',)


def static_cubes(p):
    """The stage's baked cubes: everything but the banners, the references and the heart glass (drawn translucent)."""
    exclude = [g for g in BANNERS + REFERENCES if g in p.group_names()]
    return [c for c in p.elements(exclude=exclude) if base_name(c) != 'Heart glass']


# ---------------------------------------------------------------- geometry from the art

def corners(cube):
    return [tuple(v * 16 for v in corner) for corner in ba._cube_vertices(cube, (0, 0, 0))]


def bounds(cube):
    pts = corners(cube)
    return [min(p[i] for p in pts) for i in range(3)], [max(p[i] for p in pts) for i in range(3)]


def anchors(projects):
    """Every number ArmatureGeometry publishes, read from the art (all stages must agree)."""
    out = None
    for name, p in projects.items():
        t = STAGES[name]
        dais = max(c['to'][1] for c in named(p, 'Dais'))
        posts = sorted((c['from'][0] + c['to'][0]) / 2 for c in named(p, 'Post'))
        stains = {}
        for kind in ('Outer', 'Inner'):
            for c in named(p, f'{kind} stain'):
                key = (round((c['from'][0] + c['to'][0]) / 2, 3), round((c['from'][2] + c['to'][2]) / 2, 3))
                stains[key] = max(stains.get(key, 0), c['to'][1])
        vials = [p.pivot(g) for g in VIALS]
        fill = p.elements(include=[VIALS[0]])
        radius = round((fill[0]['to'][0] - fill[0]['from'][0]) / 2, 4)
        glass_top = max(c['to'][1] for c in named(p, 'Vial glass'))
        here = dict(dais=dais, posts=tuple(posts), stains=stains, vial_x=tuple(v[0] for v in vials),
                    vial_z=vials[0][2], vial=(radius, vials[0][1], round(glass_top - VIAL_HEADROOM, 4)))
        assert vials[0][1:] == vials[1][1:], f'{name}: the side vials sit at different heights'
        if t:
            hinges = [p.pivot(g) for g in BANNERS]
            assert hinges[0][1:] == hinges[1][1:], f'{name}: the banners hang from different hinges'
            here['banners'] = (tuple(h[0] for h in hinges), hinges[0][1:])
        if t == 2:
            hx, hb, hz = p.pivot(HEART_FILL)
            heart_fill = p.elements(include=[HEART_FILL])
            h_radius = round((heart_fill[0]['to'][0] - heart_fill[0]['from'][0]) / 2, 4)
            heart_top = max(c['to'][1] for c in named(p, 'Heart glass'))
            here['heart'] = (hx, hz, h_radius, hb, round(heart_top - HEART_HEADROOM, 4))
        if out is None:
            out = here
        else:
            for k in ('dais', 'posts', 'stains', 'vial_x', 'vial_z', 'vial'):
                assert out[k] == here[k], f'{name}: {k} differs from the base stage ({here[k]} vs {out[k]})'
            for k in ('banners', 'heart'):
                if k in here:
                    assert out.setdefault(k, here[k]) == here[k], f'{name}: {k} differs between stages'
    return out


def bowls(a):
    """Head, chest, legs and feet: the two outer (high) stands, then the two inner (low) front cups."""
    outer = sorted((k for k in a['stains'] if k[1] >= 0), key=lambda k: -k[0])
    inner = sorted((k for k in a['stains'] if k[1] < 0), key=lambda k: -k[0])
    assert len(outer) == 2 and len(inner) == 2, a['stains']
    return [(x, a['stains'][(x, z)] + ITEM_LIFT, z) for x, z in outer + inner]


# ---------------------------------------------------------------- sections

def fits(cube, dx, dy):
    lo, hi = bounds(cube)
    return (all(lo[i] - d >= -16 - 1e-6 and hi[i] - d <= 32 + 1e-6 for i, d in ((0, dx), (1, dy)))
            and lo[2] >= -16 - 1e-6 and hi[2] <= 32 + 1e-6)


def cut(cube, y):
    """Split an unrotated cube at height y, slicing its side UVs; the two hidden faces at the cut are dropped."""
    assert not any(cube.get('rotation', [0, 0, 0])), f'cannot cut {cube["name"]}: it is rotated'
    lo, hi = cube['from'][1], cube['to'][1]
    below, above = copy.deepcopy(cube), copy.deepcopy(cube)
    below['to'][1] = above['from'][1] = y
    below['faces'].pop('up', None)
    above['faces'].pop('down', None)
    for side in ('north', 'south', 'east', 'west'):
        face = cube['faces'].get(side)
        if not face or face.get('texture') is None:
            continue
        assert not face.get('rotation'), f'cannot cut {cube["name"]}: its {side} face is rotated'
        u0, v0, u1, v1 = face['uv']
        v_cut = v0 + (v1 - v0) * (hi - y) / (hi - lo)      # v0 is the face's top edge
        below['faces'][side] = dict(face, uv=[u0, v_cut, u1, v1])
        above['faces'][side] = dict(face, uv=[u0, v0, u1, v_cut])
    return below, above


def sections(cubes):
    """Assign every cube to the first section whose bounds hold it, cutting tall ones at y = 32."""
    out = {name: [] for name in SECTIONS}
    pending = list(cubes)
    while pending:
        cube = pending.pop(0)
        home = next((name for name, (dx, dy) in SECTIONS.items() if fits(cube, dx, dy)), None)
        if home:
            out[home].append(cube)
            continue
        lo, hi = bounds(cube)
        if lo[1] < 32 < hi[1]:
            pending[:0] = cut(cube, 32)
            continue
        raise ValueError('%s fits no section: %s %s' % (cube['name'], lo, hi))
    return out


def translucent(p, cube):
    """Whether any face of the cube samples partly transparent atlas texels (glass)."""
    alpha = p.atlas.getchannel('A')
    for face in cube['faces'].values():
        if face.get('texture') is None:
            continue
        u0, v0, u1, v1 = face['uv']
        x0, y0 = int(min(u0, u1)), int(min(v0, v1))
        box = (x0, y0, max(int(math.ceil(max(u0, u1))), x0 + 1), max(int(math.ceil(max(v0, v1))), y0 + 1))
        if any(0 < a < 255 for a in alpha.crop(box).tobytes()):
            return True
    return False


# ---------------------------------------------------------------- collision

def cells(p, cubes):
    """Collision boxes clipped into the cells they cross, north-facing, in model pixels."""
    passable = {c['uuid'] for g in PASSABLE_GROUPS if g in p.group_names() for c in p.elements(include=[g])}
    boxes = set()
    for c in cubes:
        if c['uuid'] in passable or base_name(c) in PASSABLE:
            continue
        lo, hi = bounds(c)
        # Snap to quarter pixels, forgiving the hundredths the art separates coplanar faces by.
        lo = [math.floor(v * 4 + .2) / 4 for v in lo]
        hi = [math.ceil(v * 4 - .2) / 4 for v in hi]
        boxes.add(tuple(lo + hi))
    covered = set()
    for box in boxes:
        for x in range(math.floor(box[0] / 16), math.ceil(box[3] / 16)):
            for y in range(math.floor(box[1] / 16), math.ceil(box[4] / 16)):
                for z in range(math.floor(box[2] / 16), math.ceil(box[5] / 16)):
                    covered.add((x, y, z))
    return sorted(boxes), covered


def check_footprint(name, covered):
    """Every filler cell carries geometry at every stage, and nothing spills past the footprint."""
    allowed = set(FOOTPRINT)
    stray = covered - allowed
    assert not stray, (f'{name} spills outside the footprint', sorted(stray))
    bare = allowed - covered - set(SUBJECT_CELLS)
    assert not bare, (f'{name} leaves filler cells empty', sorted(bare))


# ---------------------------------------------------------------- parts

def unit_fluid(cubes, floor):
    """Squash a fluid preview to unit height over its floor; the renderer stretches it to the stored level."""
    top = max(c['to'][1] for c in cubes)
    depth = top - floor
    out = []
    for c in cubes:
        c = copy.deepcopy(c)
        for key in ('from', 'to', 'origin'):
            if key in c:
                c[key][1] = floor + (c[key][1] - floor) / depth
        # Side faces keep their top rows at the art's density; the renderer stretches them with the level.
        for side in ('north', 'south', 'east', 'west'):
            face = c['faces'].get(side)
            if face and face.get('texture') is not None:
                assert not face.get('rotation'), f'{c["name"]}: rotated fluid face'
                u0, v0, u1, v1 = face['uv']
                face['uv'] = [u0, v0, u1, v0 + (v1 - v0) / depth]
        out.append(c)
    return out


def part_cubes(projects, part):
    stage, source, origin = PARTS[part]
    p = projects[stage]
    cubes = p.elements(include=[source]) if source in p.group_names() else named(p, source)
    assert cubes, f'{stage}: no cubes for {part}'
    pivot = p.pivot(origin)
    if part in FLUIDS:
        cubes = unit_fluid(cubes, pivot[1])
    return p, cubes, pivot


# ---------------------------------------------------------------- export

def blockstates():
    """Multipart, so waterlogging never multiplies the facing and stage cases."""
    parts = []
    for name, stage in STAGES.items():
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            apply = {'model': 'hemomancy:block/' + name}
            if angle:
                apply['y'] = angle
            parts.append({'when': {'facing': facing, 'stage': str(stage)}, 'apply': apply})
    return {'multipart': parts}


def write(name, cubes, p, offset=(0, 0, 0), render_type='minecraft:cutout', obj_allowed=False):
    """A section must stay vanilla JSON; a part may become an OBJ (a banner hangs 19 px below its hinge)."""
    if not obj_allowed:
        assert all(ba.vanilla_legal(c, offset) for c in cubes), f'{name}: a cube leaves vanilla element bounds'
    ba.block_model(name, cubes, p, TEXTURE, offset=offset, render_type=render_type)


def geometry(a, stage_boxes):
    rows = []
    for boxes in stage_boxes:
        rows.append('        {\n' + ''.join('            {%s},\n' % ', '.join(repr(float(v)) for v in box)
                                         for box in boxes) + '        },\n')
    cells_src = ', '.join('{%d, %d, %d}' % c for c in FOOTPRINT)
    # Bowl anchors are published in the south-facing frame, in blocks from the controller centre.
    bowl_src = ', '.join('{%sD, %sD, %sD}' % (_num((8 - x) / 16), _num(y / 16), _num((8 - z) / 16))
                         for x, y, z in bowls(a))
    banner_x, banner_pivot = a['banners']
    java = GEOMETRY_TEMPLATE.format(
        dais=_num(a['dais']), boxes=''.join(rows), cells=cells_src, bowls=bowl_src,
        vial_x=', '.join('%sf' % _num(x) for x in a['vial_x']), vial_z=_num(a['vial_z']),
        vial=', '.join('%sf' % _num(v) for v in a['vial']), heart=', '.join('%sf' % _num(v) for v in a['heart']),
        banner_x=', '.join('%sf' % _num(x) for x in banner_x),
        banner_pivot=', '.join('%sf' % _num(v) for v in banner_pivot))
    GEOMETRY.write_text(java, encoding='utf-8')


def _num(v):
    return repr(round(float(v), 6))


GEOMETRY_TEMPLATE = '''package com.vincenthuto.hemomancy.common.block.harbinger.crafting;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Generated by tools/model_export/hematic_armature.py from the owner's art in docs/art/stations/hematic_armature. */
public final class ArmatureGeometry {{
    /** Height of the dais the restrained subject stands on (the Dais cubes' top), in model pixels. */
    public static final float DAIS_TOP = {dais}f;
    /** Head, chest, legs and feet reagent anchors over each bowl's stain: south-facing block offsets from the controller centre. */
    public static final double[][] BOWLS = {{{bowls}}};
    /** Side vial axes along x and their shared z (the vial fill references' origins), then fluid radius, bottom and full top (north-facing pixels). */
    public static final float[] VIAL_X = {{{vial_x}}};
    public static final float VIAL_Z = {vial_z}f;
    public static final float[] VIAL_FLUID = {{{vial}}};
    /** Monolithic heart axis x/z (the Heart fill reference's origin), then fluid radius, bottom and full top. */
    public static final float[] HEART = {{{heart}}};
    /** Consecrated banner hinges (the banner groups' origins): centres along x, then their shared y/z. */
    public static final float[] BANNER_X = {{{banner_x}}};
    public static final float[] BANNER_PIVOT = {{{banner_pivot}}};
    /** Filler cells relative to the controller, north-facing; the two above it hold the subject. */
    private static final int[][] FOOTPRINT = {{{cells}}};
    private static final double[][][] BOXES = {{
{boxes}    }};
    private static final BlockPos[][] FILLERS = buildFillers();
    private static final Map<BlockPos, VoxelShape>[][] CELLS = buildCells();

    private ArmatureGeometry() {{}}

    /** Every cell besides the controller that the Armature occupies at the given facing. */
    public static BlockPos[] fillers(Direction facing) {{
        return FILLERS[facing.get2DDataValue()].clone();
    }}

    public static boolean holdsSubject(BlockPos offset) {{
        return offset.getX() == 0 && offset.getZ() == 0 && (offset.getY() == 1 || offset.getY() == 2);
    }}

    public static VoxelShape shape(int stage, Direction facing, BlockPos offset) {{
        return CELLS[Math.clamp(stage, 0, 2)][facing.get2DDataValue()].getOrDefault(offset, Shapes.empty());
    }}

    private static int turns(Direction facing) {{
        return switch (facing) {{ case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; }};
    }}

    private static BlockPos[][] buildFillers() {{
        BlockPos[][] result = new BlockPos[4][];
        for (Direction facing : Direction.Plane.HORIZONTAL) {{
            BlockPos[] offsets = new BlockPos[FOOTPRINT.length - 1];
            int n = 0;
            for (int[] cell : FOOTPRINT) {{
                if (cell[0] == 0 && cell[1] == 0 && cell[2] == 0) continue;
                int x = cell[0], z = cell[2];
                for (int turn = 0; turn < turns(facing); turn++) {{
                    int nextX = -z;
                    z = x;
                    x = nextX;
                }}
                offsets[n++] = new BlockPos(x, cell[1], z);
            }}
            result[facing.get2DDataValue()] = offsets;
        }}
        return result;
    }}

    @SuppressWarnings("unchecked")
    private static Map<BlockPos, VoxelShape>[][] buildCells() {{
        Map<BlockPos, VoxelShape>[][] result = new Map[3][4];
        for (int stage = 0; stage < 3; stage++) {{
            for (Direction facing : Direction.Plane.HORIZONTAL) {{
                Map<BlockPos, VoxelShape> cells = new LinkedHashMap<>();
                for (double[] box : BOXES[stage]) {{
                    double x0=box[0], z0=box[2], x1=box[3], z1=box[5];
                    for (int turn = 0; turn < turns(facing); turn++) {{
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
                cells.replaceAll((offset, shape) -> shape.optimize());
                result[stage][facing.get2DDataValue()] = Map.copyOf(cells);
            }}
        }}
        return result;
    }}
}}
'''


def export():
    projects = {name: project(name) for name in STAGES}
    a = anchors(projects)
    ba.copy_atlas(projects['hematic_armature'], PREFIX)
    stage_boxes = []
    for name, t in STAGES.items():
        p = projects[name]
        cubes = static_cubes(p)
        boxes, covered = cells(p, cubes)
        check_footprint(name, covered)
        stage_boxes.append(boxes)
        split = sections(cubes)
        glass = [c['name'] for s in ('west', 'east', 'upper') for c in split[s] if translucent(p, c)]
        assert not glass, f'{name}: glass outside the body section must be a part: {glass}'
        # The body holds the side vials' glass, so it renders translucent.
        write(name, split['body'], p, render_type='minecraft:translucent')
        for section in ('west', 'east', 'upper'):
            dx, dy = SECTIONS[section]
            write(f'{name}_{section}', split[section], p, offset=(dx, dy, 0))
    for part in PARTS:
        p, cubes, pivot = part_cubes(projects, part)
        write(f'{PREFIX}_{part}', cubes, p, offset=pivot,
              render_type='minecraft:translucent' if any(translucent(p, c) for c in cubes) else 'minecraft:cutout',
              obj_allowed=True)
    item = {'parent': 'builtin/entity', 'gui_light': 'side', 'display': DISPLAY}
    (ASSETS / 'models/item/hematic_armature.json').write_text(json.dumps(item, indent=2) + '\n', encoding='utf-8')
    (ASSETS / 'blockstates/hematic_armature.json').write_text(json.dumps(blockstates(), indent=2) + '\n',
                                                               encoding='utf-8')
    geometry(a, stage_boxes)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        export()
        print('Exported Hematic Armature stage sections, parts and ArmatureGeometry.java '
              'from docs/art/stations/hematic_armature.')
    if args.preview:
        import hematic_armature_preview
        print(hematic_armature_preview.render())
