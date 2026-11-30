"""Export all three Enzymatic Scriptorium stages from the owner's painted Blockbench projects.

The art is three projects over one atlas (docs/art/stations/enzymatic_scriptorium/: `enzymatic_scriptorium`,
`eightfold_scriptorium`, `palimpsest_scriptorium` over `scriptorium_atlas.png`, one texel per grid unit), one whole
body per stage, chosen by the blockstate's `stage`. Each stage bakes every group but its references:

- "Floating Liber reference" stands where the renderer floats the Liber; it is baked only into the inventory model
  (the stand-in for the grimoire the block entity draws), never into a placed stage;
- "Stored enzyme 1..8" are preview fills: the renderer draws each jar's fluid by its stored count, from the fill's
  floor up to the jar glass top less the same margin, at the fill's width.

The baked glyphs ("Etched glyphs": Ground rune, Book script, Vellum ... scratch) carry their own light; the renderer
adds the pulsing emissive strokes over them from the quads written here: the rubric over each rune's and script's top
face from the Eightfold project, the scraped glyphs over each vellum scratch's outward face from the Palimpsest one.

Writes the three block models (translucent, as the jar windows and spine are glass), the inventory model, the
`monolithic_scriptorium` alias, the atlas (textures/block/enzymatic_scriptorium.png), editable copies of the three
projects with their display transforms in models/block/bbmodel/, and ScriptoriumGeometry.java (jar centres, fluid
column, glyph quads and the feed-line paths the bead effect runs, all read from the art's cubes). Coordinates are
model pixels for the north-facing block; the reader stands to the north (low z) and the eight jars arc around the
back. The texture helpers and `blockbench()` stay here for the other exporters that import them.
"""

import base64
import io
import json
import math
from pathlib import Path
import uuid
import zipfile

from PIL import Image

import blockbench_art as art

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/hemomancy"
MODELS = ASSETS / "models/block"
SOURCE = MODELS / "bbmodel"
GLOW_SOURCE = ROOT / 'src/main/java/com/vincenthuto/hemomancy/client/render/tile/harbinger/crafting/ScriptoriumGeometry.java'
VANILLA_JAR = ROOT / 'build/moddev/artifacts/neoforge-21.1.251-client-extra-aka-minecraft-resources.jar'
ART = art.ART / 'stations' / 'enzymatic_scriptorium'
STAGES = [('enzymatic_scriptorium', 0), ('eightfold_scriptorium', 1), ('palimpsest_scriptorium', 2)]
ATLAS = 'enzymatic_scriptorium'
BOOK = 'Floating Liber reference'
FILLS = tuple(f'Stored enzyme {i}' for i in range(1, 9))
DISPLAY = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -3, 0], 'scale': [.42, .42, .42]},
           'ground': {'translation': [0, 2, 0], 'scale': [.3, .3, .3]},
           'fixed': {'scale': [.45, .45, .45]}}


# ---------------------------------------------------------------- texture helpers shared with other exporters

def texture_path(resource):
    namespace, path = resource.split(':')
    return namespace, f'assets/{namespace}/textures/{path}.png'


def texture_bytes(resource):
    namespace, path = texture_path(resource)
    if namespace == 'hemomancy':
        return (ROOT / 'src/main/resources' / path).read_bytes()
    with zipfile.ZipFile(VANILLA_JAR) as jar:
        return jar.read(path)


def texture_image(resource):
    return Image.open(io.BytesIO(texture_bytes(resource)))


def texture_size(resource):
    """Atlas size plus one animation frame's size."""
    image = texture_image(resource)
    width, height = image.size
    namespace, path = texture_path(resource)
    meta = ROOT / 'src/main/resources' / (path + '.mcmeta')
    frame = width, height
    if namespace == 'hemomancy' and meta.exists():
        animation = json.loads(meta.read_text())['animation']
        frame = animation.get('width', min(width, height)), animation.get('height', animation.get('width', min(width, height)))
    return width, height, frame[0], frame[1]


def blockbench(name, model):
    textures, indices = [], {}
    for key, resource in model['textures'].items():
        if key == 'particle':
            continue
        namespace, path = texture_path(resource)
        width, height, _, _ = texture_size(resource)
        indices[key] = len(textures)
        textures.append({'name': Path(path).name, 'id': key,
                         'uuid': str(uuid.uuid5(uuid.NAMESPACE_URL, resource + '/' + key)),
                         'uv_width': width, 'uv_height': height,
                         'source': 'data:image/png;base64,' + base64.b64encode(texture_bytes(resource)).decode(),
                         'mode': 'bitmap', 'namespace': namespace,
                         'folder': str(Path(path).parent.relative_to(f'assets/{namespace}/textures')).replace('\\', '/')})
    elements = []
    for i, original in enumerate(model['elements']):
        e = copy.deepcopy(original)
        e['uuid'] = str(uuid.uuid5(uuid.NAMESPACE_URL, name + '/' + str(i)))
        e['type'] = 'cube'
        e['box_uv'] = False
        rotation = e.pop('rotation', None)
        e['origin'] = rotation['origin'] if rotation else [8, 8, 8]
        if rotation:
            e['rotation'] = [rotation['angle'] if a == rotation['axis'] else 0 for a in 'xyz']
        for face in e['faces'].values():
            key = face['texture'][1:]
            _, _, fw, fh = texture_size(model['textures'][key])
            face['uv'] = [v * (fw if j % 2 == 0 else fh) / 16 for j, v in enumerate(face['uv'])]
            face['texture'] = indices[key]
        elements.append(e)
    return {'meta': {'format_version': '4.10', 'model_format': 'java_block', 'box_uv': False},
            'name': name, 'ambientocclusion': model['ambientocclusion'],
            'resolution': {'width': 16, 'height': 16}, 'elements': elements,
            'outliner': [e['uuid'] for e in elements], 'textures': textures,
            'display': model.get('display', {})}



# ---------------------------------------------------------------- reading the art

def projects():
    return [art.Project.load(ART / (name + '.bbmodel')) for name, _ in STAGES]


def cube(project, name):
    found = [c for c in project.elements(hidden=True) if c['name'] == name]
    assert len(found) == 1, f'{project.path.name}: {len(found)} cubes named {name!r}'
    return found[0]


def centre(c):
    return [(a + b) / 2 for a, b in zip(c['from'], c['to'])]


def turned(c, point):
    """A point given in a cube's own frame, turned by its rotation about its origin (Blockbench's ZYX order)."""
    o = c['origin']
    p = [v - w for v, w in zip(point, o)]
    for axis, angle in enumerate(c.get('rotation', [0, 0, 0])):
        if angle:
            u, v = (axis + 1) % 3, (axis + 2) % 3
            a = math.radians(angle)
            p[u], p[v] = p[u] * math.cos(a) - p[v] * math.sin(a), p[u] * math.sin(a) + p[v] * math.cos(a)
    return [v + w for v, w in zip(p, o)]


def long_ends(c):
    """The two end centres of a bar along its longer horizontal axis, turned into place."""
    mid = centre(c)
    axis = 0 if c['to'][0] - c['from'][0] >= c['to'][2] - c['from'][2] else 2
    ends = []
    for side in ('from', 'to'):
        p = list(mid)
        p[axis] = c[side][axis]
        ends.append(turned(c, p))
    return ends


def jars(project):
    """Each jar's glass centre (x, z) in reservoir-slot order: "Eight reservoir windows"."""
    return [(centre(g)[0], centre(g)[2]) for g in (cube(project, f'Reservoir {i} glass') for i in range(8))]


def fluid(project):
    """Fluid column from the "Stored enzyme 1" fill: floor, full height (glass top less the floor margin), half width."""
    fill, glass = cube(project, 'Enzyme fill 1'), cube(project, 'Reservoir 0 glass')
    bottom = fill['from'][1]
    top = glass['to'][1] - (bottom - glass['from'][1])
    return bottom, top - bottom, (fill['to'][0] - fill['from'][0]) / 2


def feed_path(project, i):
    """Jar i down its capillary drop and along its glass line into the hub ("Hematic iron feed manifold")."""
    x, z = jars(project)[i]
    bottom = fluid(project)[0]
    drop, line = cube(project, f'Jar {i} drop'), cube(project, f'Jar {i} line')
    lx, _, lz = centre(drop)
    line_y = centre(line)[1]
    hub = centre(cube(project, 'Feed hub'))
    inner = min(long_ends(line), key=lambda p: math.hypot(p[0] - hub[0], p[2] - hub[2]))
    return [(x, bottom, z), (lx, drop['to'][1], lz), (lx, line_y, lz), (inner[0], line_y, inner[2])]


def tail_path(project, stage):
    """The merged feed from the hub along the riser line, up the riser glass and out to the spout or the quill nib."""
    riser, line = cube(project, 'Riser glass'), cube(project, 'Riser line')
    x, _, z = centre(riser)
    line_y = centre(line)[1]
    start = [(x, line_y, line['from'][2]), (x, line_y, z)]
    if stage == 0:
        # "Riser, spout and writing instruments": the plain spout's line, then the turned nib's far end.
        spout, nib = cube(project, 'Spout line'), cube(project, 'Spout nib')
        y = centre(spout)[1]
        tip = turned(nib, [centre(nib)[0], centre(nib)[1], nib['from'][2]])
        return start + [(x, y, z), (x, y, nib['origin'][2]), tuple(tip)]
    # The gooseneck's glass lines, then the quill barrel's top end and its nib, turned with the quill.
    rise, reach = cube(project, 'Gooseneck line rise'), cube(project, 'Gooseneck line reach')
    barrel, nib = cube(project, 'Quill barrel'), cube(project, 'Quill nib')
    top = turned(barrel, [centre(barrel)[0], centre(barrel)[1], barrel['to'][2]])
    point = turned(nib, centre(nib))
    ry, rz = centre(reach)[1], centre(rise)[2]
    return start + [(x, riser['to'][1] - .5, z), (x, rise['from'][1] - .75, rz), (x, ry, rz), (x, ry, top[2]),
                    tuple(top), tuple(point)]


def glyph_quads(project, prefixes, side_of):
    """Emissive quads lifted 1/16 px off one face of each named glyph cube, turned with the cube."""
    quads = []
    for c in project.elements(names=lambda n: n.startswith(prefixes)):
        side = side_of(c['name'])
        (x0, y0, z0), (x1, y1, z1) = c['from'], c['to']
        lift = .0625
        corners = {
            'up': [[x0, y1 + lift, z0], [x1, y1 + lift, z0], [x1, y1 + lift, z1], [x0, y1 + lift, z1]],
            'east': [[x1 + lift, y0, z0], [x1 + lift, y1, z0], [x1 + lift, y1, z1], [x1 + lift, y0, z1]],
            'west': [[x0 - lift, y0, z1], [x0 - lift, y1, z1], [x0 - lift, y1, z0], [x0 - lift, y0, z0]],
        }[side]
        quads.append([turned(c, p) for p in corners])
    assert quads, f'{project.path.name}: no glyphs {prefixes}'
    return quads


# ---------------------------------------------------------------- ScriptoriumGeometry.java

def java_floats(values):
    return '{' + ', '.join(f'{v / 16:.6f}F' for v in values) + '}'


def glow_source(built):
    base, eightfold, palimpsest = built
    rubric = glyph_quads(eightfold, ('Ground rune', 'Book script'), lambda n: 'up')
    scraped = glyph_quads(palimpsest, ('Vellum left scratch', 'Vellum right scratch'),
                          lambda n: 'west' if 'left' in n else 'east')
    positions = jars(base)
    for p in built[1:]:
        assert jars(p) == positions, f'{p.path.name}: jars moved between stages'
    bottom, height, half = fluid(base)
    # The Liber's covers turn about one point: where the renderer floats the grimoire.
    book = {tuple(c['origin']) for p in built for c in p.elements([BOOK])}
    assert len(book) == 1, f'the Liber reference moves between stages: {book}'
    book = book.pop()

    def quad_block(quads):
        return ',\n'.join('        ' + java_floats([c for corner in quad for c in corner]) for quad in quads)

    def path_block(paths):
        return ',\n'.join('        ' + java_floats([c for point in path for c in point]) for path in paths)

    return ('package com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting;\n\n'
            '// Generated by tools/model_export/export_scriptorium_upgrades.py from docs/art/stations/enzymatic_scriptorium/.\n'
            '// Block units, north-facing.\n'
            'final class ScriptoriumGeometry {\n'
            '    /** Jar centres in reservoir-slot order: "Eight reservoir windows". */\n'
            f'    static final float[] JAR_X = {java_floats([x for x, _ in positions])};\n'
            f'    static final float[] JAR_Z = {java_floats([z for _, z in positions])};\n'
            '    /** Fluid column from the "Stored enzyme" fills: floor, full height and half width. */\n'
            f'    static final float FLUID_BOTTOM = {bottom / 16:.6f}F;\n'
            f'    static final float FLUID_HEIGHT = {height / 16:.6f}F;\n'
            f'    static final float FLUID_HALF = {half / 16:.6f}F;\n'
            '    /** Where the renderer floats the grimoire: the pivot of the "Floating Liber reference" covers. */\n'
            f'    static final float BOOK_X = {book[0] / 16:.6f}F, BOOK_Y = {book[1] / 16:.6f}F, BOOK_Z = {book[2] / 16:.6f}F;\n'
            '    /** Emissive rubric strokes over the Eightfold "Etched glyphs" (ground runes, desk script), from stage 1. */\n'
            '    static final float[][] RUBRIC_QUADS = {\n' + quad_block(rubric) + '\n    };\n'
            '    /** Scratched vellum glyphs of the Palimpsest "Etched glyphs", shown at stage 2. */\n'
            '    static final float[][] PALIMPSEST_QUADS = {\n' + quad_block(scraped) + '\n    };\n'
            '    /** Polyline from each jar, down its capillary and along its arm into the stem hub. */\n'
            '    static final float[][] FEEDS = {\n' + path_block([feed_path(base, i) for i in range(8)]) + '\n    };\n'
            '    /** Merged feed from the hub, up the riser and into the grimoire, by stage. */\n'
            '    static final float[][] TAILS = {\n'
            + path_block([tail_path(p, s) for p, (_, s) in zip(built, STAGES)]) + '\n    };\n'
            '    private ScriptoriumGeometry() {}\n}\n')


# ---------------------------------------------------------------- export

def stage_cubes(project):
    return project.elements(exclude=(BOOK,) + FILLS)


def main():
    built = projects()
    texture = art.copy_atlas(built[0], ATLAS)
    for p in built[1:]:
        assert p.atlas.tobytes() == built[0].atlas.tobytes(), f'{p.path.name}: not painted on the shared atlas'
    SOURCE.mkdir(exist_ok=True)
    for (name, _), project in zip(STAGES, built):
        cubes = stage_cubes(project)
        art.block_model(name, cubes, project, texture, render_type='translucent', display=DISPLAY)
        editable = json.loads(project.path.read_text(encoding='utf-8'))
        editable['display'] = DISPLAY
        (SOURCE / (name + '.bbmodel')).write_text(json.dumps(editable), encoding='utf-8')
        print(f'Exported {name}: {len(cubes)} cubes')
    # The inventory model is the base stage with the floating Liber reference standing in for the drawn grimoire.
    item = stage_cubes(built[0]) + built[0].elements([BOOK])
    assert all(art.vanilla_legal(c) for c in item), 'inventory cubes need an OBJ'
    art.write_json(ASSETS / 'models/item/enzymatic_scriptorium.json',
                   art.json_model(item, built[0].size, texture, 'translucent', display=DISPLAY))
    # Keep the old internal resource name usable by saved model references/resource packs.
    (MODELS / 'monolithic_scriptorium.json').write_text(
        json.dumps({'parent': 'hemomancy:block/palimpsest_scriptorium'}, indent=2) + '\n')
    GLOW_SOURCE.write_text(glow_source(built))


if __name__ == '__main__':
    main()
