"""Generate the Hollowhind and the Hollowhart (TI-9) from one source rig.

Both are deer killed and drained of their blood before the infection raised them: gaunt, not skeletal. The barrel and
neck are narrower than the old rig's, the belly is tucked up behind a deep chest, the flank sinks between ribcage and
croup, hip and shoulder points push through the hide and more rib shows. The hind is slighter and bare-headed; the hart
stands taller at the shoulder, with a heavier neck, a throat ruff and a rack of blood-crystal antlers.

The source rig (hollow_deer/source_rig.bbmodel, the old doe rig with its atlas embedded) is read, never written. For
each sex this writes the Blockbench model, the runtime mesh class, the atlas and the glow atlas. Every face is repacked
at its own size on the new atlas, so the models stay at 16 pixels a block whatever the geometry change; a face is
painted by resampling its source face (or the face of the part a new cube borrows its skin from).
"""

import base64
import copy
import io
import json
import math
import uuid
from collections import defaultdict
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
SOURCE = HERE / 'hollow_deer' / 'source_rig.bbmodel'
ASSETS = ROOT / 'src/main/resources/assets/hemomancy'
MODELS = ASSETS / 'models/entity/bbmodel'
TEXTURES = ASSETS / 'textures/entity/hollowhind'
JAVA = ROOT / 'src/main/java/com/vincenthuto/hemomancy/client/model/entity/mob/animal'
FACES = ('north', 'east', 'south', 'west', 'up', 'down')
ATLAS_WIDTH = 128
GAP = 1

# Parts whose bright pixels glow with the heartbeat (blood crystal), the raised vein, and the eye colour.
CRYSTAL = {'antler_beam', 'antler_tip', 'brow_tine', 'bez_tine', 'crown_tine', 'rear_tine', 'jagged_cheek_shard'}
VEIN = {'jugular', 'jugular_fork'}
EYE = (184, 90, 99)


# ── The rig ──

class Rig:
    def __init__(self, project, title, identifier):
        self.p = copy.deepcopy(project)
        self.p['name'] = title
        self.p['model_identifier'] = identifier
        self.elements = {e['uuid']: e for e in self.p['elements']}
        for element in self.p['elements']:
            for face in element['faces'].values():
                face['src'] = list(face['uv'])
        self.skins = {}
        for group in self.groups():
            for child in group['children']:
                if isinstance(child, str):
                    element = self.elements[child]
                    self.skins[(group['name'], element['name'])] = {
                        key: list(face['src']) for key, face in element['faces'].items()}

    def groups(self, node=None):
        nodes = [node] if node else self.p['outliner']
        for group in nodes:
            yield group
            for child in group['children']:
                if isinstance(child, dict):
                    yield from self.groups(child)

    def group(self, name):
        found = [g for g in self.groups() if g['name'] == name]
        assert len(found) == 1, f'{name}: {len(found)} groups'
        return found[0]

    def parent_of(self, name):
        for group in self.groups():
            if any(isinstance(c, dict) and c['name'] == name for c in group['children']):
                return group
        raise KeyError(name)

    def cube(self, group, name):
        found = [self.elements[c] for c in self.group(group)['children']
                 if isinstance(c, str) and self.elements[c]['name'] == name]
        assert len(found) == 1, f'{group}/{name}: {len(found)} cubes'
        return found[0]

    def box(self, group, name, frm, to):
        element = self.cube(group, name)
        element['from'], element['to'] = list(frm), list(to)

    def subtree(self, group):
        """Every group and element under a group, the group included."""
        groups = list(self.groups(group))
        elements = [self.elements[c] for g in groups for c in g['children'] if isinstance(c, str)]
        return groups, elements

    def shift(self, name, dx=0.0, dy=0.0, dz=0.0):
        groups, elements = self.subtree(self.group(name))
        d = (dx, dy, dz)
        for group in groups:
            group['origin'] = [a + b for a, b in zip(group['origin'], d)]
        for element in elements:
            for key in ('from', 'to', 'origin'):
                element[key] = [a + b for a, b in zip(element[key], d)]

    def add(self, group, name, frm, to, skin):
        parent = self.group(group)
        element = {
            'name': name, 'type': 'cube', 'uuid': self.uuid(group, name),
            'from': list(frm), 'to': list(to), 'origin': list(parent['origin']),
            'box_uv': False, 'rescale': False, 'locked': False, 'autouv': 0, 'color': 1,
            'faces': {key: {'uv': list(rect), 'texture': 0, 'src': list(rect)}
                      for key, rect in self.skins[skin].items()},
        }
        self.p['elements'].append(element)
        self.elements[element['uuid']] = element
        parent['children'].append(element['uuid'])
        return element

    def add_group(self, parent, name, origin, rotation=None):
        group = {'name': name, 'origin': list(origin), 'color': 0, 'uuid': self.uuid(parent, name), 'export': True,
                 'mirror_uv': False, 'isOpen': False, 'locked': False, 'visibility': True, 'autouv': 0,
                 'children': []}
        if rotation:
            group['rotation'] = list(rotation)
        self.group(parent)['children'].append(group)
        return group

    def remove(self, name):
        parent = self.parent_of(name)
        group = self.group(name)
        _, elements = self.subtree(group)
        gone = {e['uuid'] for e in elements}
        self.p['elements'] = [e for e in self.p['elements'] if e['uuid'] not in gone]
        for key in gone:
            del self.elements[key]
        parent['children'] = [c for c in parent['children'] if not (isinstance(c, dict) and c['name'] == name)]

    def map_y(self, f):
        for group in self.groups():
            group['origin'][1] = f(group['origin'][1])
        for element in self.p['elements']:
            for key in ('from', 'to', 'origin'):
                element[key][1] = f(element[key][1])

    def uuid(self, *path):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, 'hemomancy:hollow_deer/' + self.p['model_identifier'] + '/'
                              + '/'.join(path)))


def mirror(frm, to):
    return [-to[0], frm[1], frm[2]], [-frm[0], to[1], to[2]]


# ── Both sexes: drawn and gaunt ──

def gaunt(rig, w):
    """The shared drained build; w widens the trunk (0 for the hind, more for the hart)."""
    rig.box('body', 'barrel', (-2.0 - w, 12.75, -5.5 - w), (2.0 + w, 17.5 + w, 2.75))
    rig.box('body', 'chest', (-2.5 - w, 10.75 - w, -6.5 - w), (2.5 + w, 17.25 + w, -2.0))
    rig.box('body', 'croup', (-2.25 - w, 13.0, 3.75), (2.25 + w, 17.25 + w, 7.0 + w))
    # The sunk flank: narrower and tucked higher than the ribcage before it and the croup behind it.
    rig.add('body', 'hollow_flank', (-1.5 - w, 14.25, 2.5), (1.5 + w, 17.25 + w, 4.0), ('body', 'barrel'))
    rig.shift('exposed_flank', dx=-0.5 + w)
    # Ribs that show through the hide on the whole side, and the spine's points along the back and sacrum.
    edge = 2.0 + w
    # Hide-covered ridges, not bare bone: the skin lies on them, a shade lighter than the hollows between.
    for i, z in enumerate((-4.5, -3.0, -1.5, 0.0, 1.5)):
        low = 13.5 + abs(z + 1.5) * 0.15
        rig.add('body', f'left_rib_ridge_{i + 1}', (-edge - 0.25, low, z), (-edge, 16.5, z + 0.5), ('body', 'barrel'))
    for i, z in enumerate((-4.5, -3.25)):
        rig.add('body', f'right_rib_ridge_{i + 1}', (edge, 13.75, z), (edge + 0.25, 16.5, z + 0.5), ('body', 'barrel'))
    rig.add('body', 'exposed_vertebra_4', (-0.5, 17.25 + w, -2.75), (0.5, 18.0 + w, -1.75), ('body', 'exposed_vertebra_1'))
    rig.add('body', 'exposed_vertebra_5', (-0.5, 17.0 + w, 5.25), (0.5, 17.75 + w, 6.25), ('body', 'exposed_vertebra_1'))
    # Hip points at the croup's front corners and shoulder points over the chest.
    hip = ((1.5 + w, 16.75 + w, 3.75), (2.75 + w, 18.0 + w, 5.0))
    shoulder = ((2.0 + w, 16.25 + w, -5.5), (2.75 + w, 17.5 + w, -4.25))
    for side, (frm, to) in (('right', hip), ('left', mirror(*hip))):
        rig.add('body', f'{side}_hip_point', frm, to, ('body', 'exposed_vertebra_2'))
    for side, (frm, to) in (('right', shoulder), ('left', mirror(*shoulder))):
        rig.add('body', f'{side}_shoulder_point', frm, to, ('body', 'exposed_vertebra_3'))
    # Legs drawn in under the narrower trunk; a hind thigh with the muscle gone off it.
    for side, sign in (('left', 1), ('right', -1)):
        rig.shift(f'{side}_front_leg', dx=-sign * (0.5 - w))
        rig.shift(f'{side}_hind_leg', dx=-sign * (0.25 - w * 0.5))
        haunch = rig.cube(f'{side}_hind_leg', 'haunch')
        inner, outer = sorted((haunch['from'][0], haunch['to'][0]), key=abs)
        outer = math.copysign(abs(outer) - 0.5, outer)
        haunch['from'][0], haunch['to'][0] = sorted((inner, outer))
        haunch['from'][2], haunch['to'][2] = 3.0, 6.5


def hind(rig):
    gaunt(rig, 0.0)
    rig.box('neck', 'neck', (-1.25, 13.5, -6.25), (1.25, 21.75, -3.75))
    rig.shift('raised_jugular', dx=-0.5)
    rig.box('head', 'skull', (-2.0, 20.25, -9.75), (2.0, 23.75, -5.25))
    rig.box('head', 'tapered_snout', (-1.25, 20.5, -12.0), (1.25, 22.5, -9.5))
    rig.box('head', 'muzzle', (-1.0, 20.5, -12.75), (1.0, 21.75, -11.75))
    rig.remove('left_antler')
    rig.remove('right_antler')
    for side, sign in (('left', 1), ('right', -1)):
        rig.shift(f'{side}_ear', dx=-sign * 0.25, dy=-0.25)
    rig.shift('left_cheek_shard', dx=-0.25)


def hart(rig):
    gaunt(rig, 0.25)
    rig.box('neck', 'neck', (-2.0, 13.25, -7.0), (2.0, 21.75, -3.25))
    rig.add('neck', 'throat_ruff', (-1.75, 13.75, -7.5), (1.75, 18.5, -6.75), ('neck', 'neck'))
    rig.shift('raised_jugular', dx=0.25)
    rack(rig)
    # Taller at the shoulder: the legs lengthen below the trunk, the hooves stay where they were.
    foot, top, rise = 1.75, 13.0, 1.25

    def taller(y):
        if y <= foot:
            return y
        if y >= top:
            return y + rise
        return foot + (y - foot) * (top + rise - foot) / (top - foot)

    rig.map_y(taller)


def rack(rig):
    """Rebuilds both antlers as a branching blood-crystal rack, the right a near mirror of the left."""
    rig.remove('right_antler')
    left = rig.group('left_antler')
    rig.box('left_antler', 'antler_beam', (0.5, 24.5, -8.0), (1.75, 30.5, -7.0))
    rig.box('left_antler', 'antler_tip', (0.75, 30.25, -7.75), (1.5, 32.5, -7.25))
    rig.box('left_brow_tine', 'brow_tine', (0.75, 25.5, -7.75), (1.5, 28.0, -7.0))
    tines = (('left_bez_tine', 'bez_tine', (1.1, 27.25, -7.5), (-50, 0, -8), (0.75, 27.0, -7.75), (1.5, 29.5, -7.0)),
             ('left_rear_tine', 'rear_tine', (1.1, 28.5, -7.25), (38, 0, -14), (0.75, 28.25, -7.5), (1.5, 30.5, -6.75)),
             ('left_crown_tine', 'crown_tine', (1.1, 30.0, -7.5), (-22, 0, 28), (0.75, 29.75, -7.75), (1.5, 31.75, -7.0)))
    for group, name, origin, rotation, frm, to in tines:
        rig.add_group('left_antler', group, origin, rotation)
        rig.add(group, name, frm, to, ('left_antler', 'antler_beam'))
    # The right antler: the left mirrored, a half-pixel shorter so the pair is not a stamp.
    right = copy.deepcopy(left)
    rig.parent_of('left_antler')['children'].append(right)

    def flip(group):
        group['name'] = group['name'].replace('left', 'right')
        group['uuid'] = rig.uuid('mirror', group['name'])
        group['origin'][0] = -group['origin'][0]
        if 'rotation' in group:
            rx, ry, rz = group['rotation']
            group['rotation'] = [rx, -ry, -rz]
        children = []
        for child in group['children']:
            if isinstance(child, dict):
                flip(child)
                children.append(child)
            else:
                element = copy.deepcopy(rig.elements[child])
                element['uuid'] = rig.uuid('mirror', group['name'], element['name'])
                element['from'], element['to'] = mirror(element['from'], element['to'])
                element['origin'][0] = -element['origin'][0]
                if element['name'] in ('antler_beam', 'antler_tip'):
                    element['to'][1] -= 0.5
                    if element['name'] == 'antler_tip':
                        element['from'][1] -= 0.5
                rig.p['elements'].append(element)
                rig.elements[element['uuid']] = element
                children.append(element['uuid'])
        group['children'] = children

    flip(right)


# ── The atlas ──

def size(element, key):
    dx, dy, dz = (abs(b - a) for a, b in zip(element['from'], element['to']))
    w, h = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy),
            'up': (dx, dz), 'down': (dx, dz)}[key]
    return max(1, int(math.floor(w + 0.5))), max(1, int(math.floor(h + 0.5)))


def pack(rig):
    faces = [(element, key, *size(element, key)) for element in rig.p['elements'] for key in FACES
             if key in element['faces']]
    faces.sort(key=lambda f: (-f[3], -f[2], f[0]['name'], f[1]))
    x = y = shelf = GAP
    row = 0
    for element, key, w, h in faces:
        if x + w + GAP > ATLAS_WIDTH:
            x, y = GAP, y + row + GAP
            row = 0
        element['faces'][key]['uv'] = [x, y, x + w, y + h]
        x += w + GAP
        row = max(row, h)
        shelf = y + row
    height = 64
    while height < shelf + GAP:
        height *= 2
    return height


# The hide's parts: on these even the old red stains drain to a dull, dried brown.
HIDE = {'barrel', 'chest', 'croup', 'hollow_flank', 'neck', 'throat_ruff', 'forearm', 'haunch', 'gaskin', 'skull',
        'tapered_snout'}


def bloodless(rgb, ash, hide=False):
    """Hide and bone lose their flush; vein red, crystal and dark marks are kept, except on the hide itself."""
    r, g, b = rgb
    high, low = max(rgb), min(rgb)
    if high == 0:
        return rgb
    if (high - low) / high > 0.5:
        if not hide or rgb == EYE:
            return rgb
        lum = 0.299 * r + 0.587 * g + 0.114 * b
        dried = (lum * 1.15, lum * 0.95, lum * 0.88)
        return tuple(int(max(0, min(255, c * 0.45 + t * 0.55))) for c, t in zip(rgb, dried))
    lum = 0.299 * r + 0.587 * g + 0.114 * b
    grey = (lum * 1.0, lum * 0.96, lum * 0.9)
    return tuple(int(max(0, min(255, (c * (1 - ash) + t * ash) * 0.94))) for c, t in zip(rgb, grey))


def paint(rig, source, height, ash):
    atlas = Image.new('RGBA', (ATLAS_WIDTH, height))
    glow = Image.new('RGBA', (ATLAS_WIDTH, height))
    for element in rig.p['elements']:
        name = element['name']
        for key, face in element['faces'].items():
            sx0, sy0, sx1, sy1 = face['src']
            x0, y0, x1, y1 = face['uv']
            w, h = x1 - x0, y1 - y0
            for j in range(h):
                for i in range(w):
                    sx = sx0 + min(sx1 - sx0 - 1, int((i + 0.5) * (sx1 - sx0) / w))
                    sy = sy0 + min(sy1 - sy0 - 1, int((j + 0.5) * (sy1 - sy0) / h))
                    r, g, b, a = source.getpixel((sx, sy))
                    rgb = bloodless((r, g, b), ash, name in HIDE or 'rib_ridge' in name)
                    shade = 1.0
                    if name == 'barrel' and key in ('east', 'west') and j > 0 and i % 3 == 1 and i < w - 2:
                        shade = 0.82  # the hide sunk between ribs
                    elif name == 'hollow_flank' and key in ('east', 'west'):
                        shade = 0.78
                    elif 'rib_ridge' in name:
                        shade = 1.1
                    rgb = tuple(int(max(0, min(255, c * shade))) for c in rgb)
                    atlas.putpixel((x0 + i, y0 + j), (*rgb, a))
                    if name in CRYSTAL and r >= 150:
                        glow.putpixel((x0 + i, y0 + j), (r // 2, g // 4, b // 4, a))
                    elif name in VEIN and r >= 150:
                        glow.putpixel((x0 + i, y0 + j), (r // 3, g // 5, b // 5, a))
                    elif name == 'skull' and (r, g, b) == EYE:
                        glow.putpixel((x0 + i, y0 + j), (92, 23, 28, a))
    return atlas, glow


# ── Output ──

def xyz(point, origin):
    # Blockbench is Y-up, while entity model coordinates grow downward.
    return [sign * (value - pivot) for value, pivot, sign in zip(point, origin, (1, -1, 1))]


def vec(values):
    return ', '.join(f'{float(value)}F' for value in values)


def export_mesh(project, cls, bbmodel, width, height):
    elements = {element['uuid']: element for element in project['elements']}
    root, = project['outliner']
    lines = [
        'package com.vincenthuto.hemomancy.client.model.entity.mob.animal;', '',
        'import java.util.List;', 'import java.util.Map;', '',
        'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;',
        'import net.minecraft.util.Mth;', '',
        f'/** Generated by tools/model_export/hollow_deer.py; its editable rig is {bbmodel}.bbmodel. */',
        f'final class {cls} {{',
        f'    static final int TEXTURE_WIDTH = {width};',
        f'    static final int TEXTURE_HEIGHT = {height};',
        '',
        f'    private {cls}() {{}}', '',
        '    static ModelPart createRoot() {',
    ]
    variables = defaultdict(int)

    # Source groups must be constructed before their parents so ModelPart can keep its collections private.
    def write_node(node, parent_origin, name=None):
        origin = node['origin']
        position = xyz(origin, parent_origin)
        x, y, z = node.get('rotation', (0, 0, 0))
        name = name or node['name']
        variables[name] += 1
        local = f'{name}_{variables[name]}' if variables[name] > 1 else name
        kids, cubes = [], []
        for child in node.get('children', ()):
            if isinstance(child, dict):
                kids.append((child['name'], write_node(child, origin)))
            else:
                cube = elements[child]
                if any(cube.get('rotation', ())):
                    pivot = cube['name'] + '_pivot'
                    kids.append((pivot, write_node(dict(cube, pivot_only=True), origin, pivot)))
                else:
                    cubes.append(cube)
        if node.get('pivot_only'):
            cubes = [node]
            kids = []
        args = f'{vec(position)}, {vec((-x, y, -z))}'
        lines.append(f'        ModelPart {local} = part({args},')
        lines.append('                List.of(')
        for i, cube in enumerate(cubes):
            lo = xyz((cube['from'][0], cube['to'][1], cube['from'][2]), origin)
            hi = xyz((cube['to'][0], cube['from'][1], cube['to'][2]), origin)
            uv = ', '.join(', '.join(str(v) for v in cube['faces'][key]['uv']) for key in FACES)
            lines.append(f'                        cube({vec(lo)}, {vec(hi)},')
            lines.append(f'                                {uv})' + (',' if i + 1 < len(cubes) else ''))
        pairs = ', '.join(f'Map.entry("{key}", {var})' for key, var in kids)
        lines.append(f'                ), Map.ofEntries({pairs}));')
        return local

    # A rotated cube is represented by a fixed child at the cube's own pivot.
    root_name = write_node(root, (0, 24, 0))
    lines += [
        f'        return {root_name};', '    }', '',
        '    private static ModelPart.Cube cube(float x, float y, float z, float maxX, float maxY, float maxZ, int... uv) {',
        '        return new HollowDeerCube(TEXTURE_WIDTH, TEXTURE_HEIGHT, x, y, z, maxX, maxY, maxZ, uv);',
        '    }', '',
        '    private static ModelPart part(float x, float y, float z, float rx, float ry, float rz,',
        '            List<ModelPart.Cube> cubes, Map<String, ModelPart> children) {',
        '        ModelPart part = new ModelPart(cubes, children);',
        '        PartPose pose = PartPose.offsetAndRotation(x, y, z, rx * Mth.DEG_TO_RAD, ry * Mth.DEG_TO_RAD, rz * Mth.DEG_TO_RAD);',
        '        part.setInitialPose(pose);',
        '        part.loadPose(pose);',
        '        return part;', '    }', '}', '',
    ]
    return '\n'.join(lines)


def png_bytes(image):
    out = io.BytesIO()
    image.save(out, format='PNG')
    return out.getvalue()


def write(rig, source, cls, bbmodel, texture, ash):
    height = pack(rig)
    atlas, glow = paint(rig, source, height, ash)
    for element in rig.p['elements']:
        for face in element['faces'].values():
            face.pop('src', None)
    rig.p['resolution'] = {'width': ATLAS_WIDTH, 'height': height}
    image, = rig.p['textures']
    image.update({'name': texture + '.png', 'relative_path': f'../../../textures/entity/hollowhind/{texture}.png',
                  'folder': 'textures/entity/hollowhind', 'uv_width': ATLAS_WIDTH, 'uv_height': height,
                  'source': 'data:image/png;base64,' + base64.b64encode(png_bytes(atlas)).decode('ascii')})
    TEXTURES.mkdir(parents=True, exist_ok=True)
    atlas.save(TEXTURES / f'{texture}.png')
    glow.save(TEXTURES / f'{texture}_glow.png')
    (MODELS / f'{bbmodel}.bbmodel').write_text(json.dumps(rig.p, indent=1), encoding='utf-8')
    (JAVA / f'{cls}.java').write_text(export_mesh(rig.p, cls, bbmodel, ATLAS_WIDTH, height), encoding='utf-8')


def main():
    project = json.loads(SOURCE.read_text(encoding='utf-8'))
    data = project['textures'][0]['source'].split(',', 1)[1]
    source = Image.open(io.BytesIO(base64.b64decode(data))).convert('RGBA')
    for cls, bbmodel, texture, title, build, ash in (
            ('HollowhindMesh', 'HollowhindModel', 'model_hollowhind', 'Hollowhind', hind, 0.4),
            ('HollowhartMesh', 'HollowhartModel', 'model_hollowhart', 'Hollowhart', hart, 0.5)):
        rig = Rig(project, title, bbmodel)
        build(rig)
        write(rig, source, cls, bbmodel, texture, ash)


if __name__ == '__main__':
    main()
