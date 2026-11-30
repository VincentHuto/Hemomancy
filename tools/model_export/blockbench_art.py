"""Read a painted Blockbench station project (docs/art/<name>/) and emit Minecraft models from it.

The art pass of 2026-11-28 painted each station as one free-format Blockbench project over one atlas, one texel per
grid unit (16 per block). This module is the one reader every station exporter uses, so regeneration keeps that art:

- `Project.load(path, atlas)` reads the project and the atlas PNG beside it (the PNG on disk wins over the copy
  embedded in the project, which Blockbench may hold stale).
- `project.elements(include=..., exclude=...)` picks cubes by outliner group name (a group's sub-groups come with it),
  skipping hidden cubes and groups unless asked: hidden parts in these projects are preview-only fills and effects,
  references for aligning the live renderer, never baked.
- `block_model(...)` writes a vanilla JSON model. Cubes vanilla cannot hold (a rotation off the 22.5 degree steps or on
  two axes, or reaching past -16..32) make the part an OBJ (`neoforge:obj`) instead, so no art is snapped or lost.
- `level_part(...)` turns a fill reference into the one-pixel part a renderer stretches by stored amount.
- `copy_atlas(...)` writes the atlas to textures/block/<name>.png unchanged, so the 1 texel per unit density holds.

Coordinates stay Blockbench's: model pixels of the north-facing block, the player at z = 0. A part a renderer turns
about a pivot can be written relative to that pivot with `offset`, so the renderer translates to the pivot and turns.
"""
from __future__ import annotations

import base64
import copy
import io
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'src/main/resources/assets/hemomancy'
MODELS = ASSETS / 'models'
TEXTURES = ASSETS / 'textures'
ART = ROOT / 'docs/art'

SIDES = ('north', 'east', 'south', 'west', 'up', 'down')
# Blockbench face corners in bottom-left / bottom-right / top-right / top-left order over the eight cube corners
# (index = x + 2y + 4z with each bit the high side).
CORNERS = {'north': (0, 1, 3, 2), 'south': (5, 4, 6, 7), 'west': (4, 0, 2, 6),
           'east': (1, 5, 7, 3), 'up': (2, 3, 7, 6), 'down': (4, 5, 1, 0)}
LEGAL_ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)
BRIGHT = {'block_light': 15, 'sky_light': 15}


class Project:
    def __init__(self, path: Path, data: dict, atlas: Image.Image):
        self.path = path
        self.data = data
        self.atlas = atlas
        self.size = (data['resolution']['width'], data['resolution']['height'])
        self.cubes = {c['uuid']: c for c in data['elements']}
        # Format 5 keeps group properties in a `groups` list and only uuid + children in the outliner.
        props = {g['uuid']: g for g in data.get('groups', [])}
        def merge(nodes):
            for node in nodes:
                if isinstance(node, dict):
                    for k, v in props.get(node.get('uuid'), {}).items():
                        if k != 'children':
                            node.setdefault(k, v)
                    merge(node.get('children', []))
        merge(data['outliner'])
        self._groups = {}
        self._index(data['outliner'], None)

    @classmethod
    def load(cls, path, atlas=None):
        path = Path(path)
        data = json.loads(path.read_text(encoding='utf-8'))
        if atlas is None:
            atlas = path.with_name(data['textures'][0]['name'])
        atlas = Path(atlas)
        if atlas.exists():
            image = Image.open(atlas).convert('RGBA')
        else:
            image = Image.open(io.BytesIO(base64.b64decode(data['textures'][0]['source'].split(',', 1)[1]))).convert('RGBA')
        res = (data['resolution']['width'], data['resolution']['height'])
        assert image.size == res, f'{path.name}: atlas {image.size} is not the project resolution {res}'
        return cls(path, data, image)

    def _index(self, nodes, parent):
        for node in nodes:
            if isinstance(node, dict):
                node['_parent'] = parent
                self._groups.setdefault(node['name'], []).append(node)
                self._index(node.get('children', []), node)

    def group_names(self):
        return list(self._groups)

    def group(self, name):
        found = self._groups.get(name)
        assert found, f'{self.path.name}: no group {name!r}; groups are {self.group_names()}'
        return found[0]

    def pivot(self, name):
        """A group's origin in model pixels: where a renderer turns that part."""
        return tuple(self.group(name)['origin'])

    def _walk(self, nodes, hidden):
        for node in nodes:
            if isinstance(node, dict):
                if node.get('visibility') is False and not hidden:
                    continue
                yield from self._walk(node.get('children', []), hidden)
            else:
                cube = self.cubes[node]
                if cube.get('visibility') is False and not hidden:
                    continue
                if cube.get('type', 'cube') != 'cube':
                    raise ValueError(f'{self.path.name}: {cube["name"]} is a {cube.get("type")}, not a cube')
                yield cube

    def elements(self, include=None, exclude=(), hidden=False, names=None):
        """Cubes under the named groups (all groups when `include` is None), minus `exclude` groups.

        `names` filters by cube name (a callable or a set). `hidden` keeps cubes and groups hidden in the editor.
        """
        exclude = set(exclude)
        roots = self.data['outliner'] if include is None else [self.group(n) for n in include]
        dropped = set()
        for name in exclude:
            for cube in self._walk([self.group(name)], True):
                dropped.add(cube['uuid'])
        out, seen = [], set()
        for cube in self._walk(roots, hidden):
            if cube['uuid'] in dropped or cube['uuid'] in seen:
                continue
            if names is not None and not (names(cube['name']) if callable(names) else cube['name'] in names):
                continue
            seen.add(cube['uuid'])
            out.append(cube)
        return out

    def bounds(self, cubes):
        lo = [min(c['from'][i] for c in cubes) for i in range(3)]
        hi = [max(c['to'][i] for c in cubes) for i in range(3)]
        return lo, hi


# ---------------------------------------------------------------- legality

def _rotation(cube):
    rot = [float(a) for a in cube.get('rotation', [0, 0, 0])]
    axes = [i for i, a in enumerate(rot) if abs(a) > 1e-6]
    return rot, axes


def vanilla_legal(cube, offset=(0, 0, 0)):
    rot, axes = _rotation(cube)
    if len(axes) > 1:
        return False
    if axes and not any(abs(rot[axes[0]] - a) < 1e-4 for a in LEGAL_ANGLES):
        return False
    for corner in (cube['from'], cube['to']):
        if any(not -16 <= v - o <= 32 for v, o in zip(corner, offset)):
            return False
    return True


# ---------------------------------------------------------------- JSON

def _uv16(uv, size):
    w, h = size
    return [round(uv[0] * 16 / w, 5), round(uv[1] * 16 / h, 5), round(uv[2] * 16 / w, 5), round(uv[3] * 16 / h, 5)]


def json_element(cube, size, offset=(0, 0, 0), texture='#atlas', bright=None, shade=None):
    rot, axes = _rotation(cube)
    el = {'name': cube['name'],
          'from': [round(v - o, 5) for v, o in zip(cube['from'], offset)],
          'to': [round(v - o, 5) for v, o in zip(cube['to'], offset)]}
    if axes:
        axis = axes[0]
        el['rotation'] = {'angle': rot[axis], 'axis': 'xyz'[axis],
                          'origin': [round(v - o, 5) for v, o in zip(cube['origin'], offset)]}
    faces = {}
    for side in SIDES:
        face = cube['faces'].get(side)
        if not face or face.get('texture') is None:
            continue
        out = {'uv': _uv16(face['uv'], size), 'texture': texture}
        if face.get('rotation'):
            out['rotation'] = int(face['rotation'])
        if face.get('cullface'):
            out['cullface'] = face['cullface']
        if 'tint' in face and face['tint'] is not None and face['tint'] >= 0:
            out['tintindex'] = face['tint']
        faces[side] = out
    el['faces'] = faces
    glow = cube.get('light_emission') or 0
    if bright is None and glow:
        bright = {'block_light': int(glow), 'sky_light': 15}
    if bright:
        el['neoforge_data'] = dict(bright)
        if shade is None:
            shade = False
    if shade is not None:
        el['shade'] = shade
    elif cube.get('shade') is False:
        el['shade'] = False
    return el


def json_model(cubes, size, texture, render_type='minecraft:cutout', offset=(0, 0, 0), display=None,
               parent='minecraft:block/block', bright=None, ambientocclusion=False):
    model = {'parent': parent}
    if render_type:
        model['render_type'] = render_type
    model['ambientocclusion'] = ambientocclusion
    if display:
        model['gui_light'] = 'front'
        model['display'] = display
    model['textures'] = {'particle': texture, 'atlas': texture}
    model['elements'] = [json_element(c, size, offset, bright=bright) for c in cubes]
    return model


# ---------------------------------------------------------------- OBJ

def _cube_vertices(cube, offset):
    origin = cube['origin']
    rot = cube.get('rotation', [0, 0, 0])
    lo, hi = cube['from'], cube['to']
    for z in (lo[2], hi[2]):
        for y in (lo[1], hi[1]):
            for x in (lo[0], hi[0]):
                p = [x - origin[0], y - origin[1], z - origin[2]]
                # Blockbench turns cubes in ZYX Euler order: X first, then Y, then Z.
                for axis, angle in enumerate(rot):
                    if angle:
                        u, v = (axis + 1) % 3, (axis + 2) % 3
                        a = math.radians(angle)
                        m, n = p[u], p[v]
                        p[u] = m * math.cos(a) - n * math.sin(a)
                        p[v] = m * math.sin(a) + n * math.cos(a)
                yield [(c + o - s) / 16 for c, o, s in zip(p, origin, offset)]


def obj_text(cubes, size, material):
    w, h = size
    lines = [f'mtllib {material}.mtl', f'usemtl {material}']
    vi, ti = 1, 1
    for cube in cubes:
        verts = list(_cube_vertices(cube, cube.get('_offset', (0, 0, 0))))
        for x, y, z in verts:
            lines.append(f'v {x:.6f} {y:.6f} {z:.6f}')
        for side in SIDES:
            face = cube['faces'].get(side)
            if not face or face.get('texture') is None:
                continue
            u0, v0, u1, v1 = face['uv']
            uvs = [(u0, v1), (u1, v1), (u1, v0), (u0, v0)]
            turns = int(face.get('rotation', 0) or 0) // 90
            uvs = uvs[-turns:] + uvs[:-turns] if turns else uvs
            for u, v in uvs:
                lines.append(f'vt {u / w:.6f} {1 - v / h:.6f}')
            idx = [f'{vi + c}/{ti + i}' for i, c in enumerate(CORNERS[side])]
            lines.append('f ' + ' '.join(reversed(idx)))
            ti += 4
        vi += 8
    return '\n'.join(lines) + '\n'


def obj_model(name, cubes, size, texture, offset=(0, 0, 0), render_type='minecraft:cutout', display=None):
    """Write models/block/<name>/<name>.obj + .mtl and return the `neoforge:obj` JSON model that loads them."""
    folder = MODELS / 'block' / name
    folder.mkdir(parents=True, exist_ok=True)
    staged = [dict(c, _offset=offset) for c in cubes]
    (folder / f'{name}.obj').write_text(obj_text(staged, size, name), encoding='utf-8')
    (folder / f'{name}.mtl').write_text(f'newmtl {name}\nKa 1 1 1\nKd 1 1 1\nmap_Kd {texture}\n', encoding='utf-8')
    model = {'parent': 'minecraft:block/block', 'loader': 'neoforge:obj',
             'model': f'hemomancy:models/block/{name}/{name}.obj', 'automatic_culling': False,
             'shade_quads': True, 'flip_v': True, 'emissive_ambient': False, 'ambientocclusion': False}
    if render_type:
        model['render_type'] = render_type
    if display:
        model['gui_light'] = 'front'
        model['display'] = display
    model['textures'] = {'particle': texture}
    return model


# ---------------------------------------------------------------- writing

def write_json(path, data):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8')


def block_model(name, cubes, project, texture, offset=(0, 0, 0), render_type='minecraft:cutout', display=None,
                bright=None, force_obj=False, folder='block'):
    """Write models/<folder>/<name>.json for these cubes: vanilla JSON when every cube fits, else an OBJ."""
    assert cubes, f'{name}: no cubes'
    legal = all(vanilla_legal(c, offset) for c in cubes)
    if legal and not force_obj:
        model = json_model(cubes, project.size, texture, render_type, offset, display, bright=bright)
    else:
        model = obj_model(name if folder == 'block' else f'{folder}_{name}', cubes, project.size, texture, offset,
                          render_type, display)
    stale = MODELS / 'block' / name
    if legal and not force_obj and stale.is_dir():
        for f in stale.glob(f'{name}.*'):
            f.unlink()
        if not any(stale.iterdir()):
            stale.rmdir()
    write_json(MODELS / folder / f'{name}.json', model)
    return model


def copy_atlas(project, name):
    """Write the atlas unchanged to textures/block/<name>.png and return its location."""
    out = TEXTURES / 'block' / f'{name}.png'
    out.parent.mkdir(parents=True, exist_ok=True)
    project.atlas.save(out, optimize=True)
    return f'hemomancy:block/{name}'


def item_model(name, parent_block, display):
    write_json(MODELS / 'item' / f'{name}.json', {'parent': f'hemomancy:block/{parent_block}', 'display': display})


def facing_blockstate(name, model=None, extra=None):
    """Plain four-way facing blockstate (north = 0) for `model` (default the block's own)."""
    model = model or f'hemomancy:block/{name}'
    variants = {}
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        v = {'model': model}
        if angle:
            v['y'] = angle
        variants[f'facing={facing}' + (',' + extra if extra else '')] = v
    write_json(ASSETS / 'blockstates' / f'{name}.json', {'variants': variants})


def face_centre(cube, side):
    """Centre of a cube face in model pixels (unrotated), for lining up a renderer's draw point."""
    lo, hi = cube['from'], cube['to']
    c = [(a + b) / 2 for a, b in zip(lo, hi)]
    axis, high = {'north': (2, False), 'south': (2, True), 'west': (0, False), 'east': (0, True),
                  'down': (1, False), 'up': (1, True)}[side]
    c[axis] = hi[axis] if high else lo[axis]
    return tuple(c)


def level_part(name, cubes, floor, texture, render_type='minecraft:cutout'):
    """Write models/block/<name>.json: a fill a renderer stretches by its stored amount.

    The art draws a fill reference at some sample level; this squeezes those cubes to one pixel tall above `floor`
    (the tallest reaches floor + 1), so the renderer scales y by depth * fill about the floor. Every face the art
    paints shows `texture` (a live sprite such as blood_still) over the face's own extent; blank faces stay out.
    """
    sample = max(c['to'][1] for c in cubes) - floor
    assert sample > 0, f'{name}: fill reference sits at or below its floor'
    squeeze = lambda v: round(floor + (v - floor) / sample, 5)
    elements = []
    for cube in cubes:
        lo = [cube['from'][0], squeeze(cube['from'][1]), cube['from'][2]]
        hi = [cube['to'][0], squeeze(cube['to'][1]), cube['to'][2]]
        el = {'name': cube['name'], 'from': [round(v, 5) for v in lo], 'to': [round(v, 5) for v in hi]}
        rot, axes = _rotation(cube)
        if axes:
            o = cube['origin']
            el['rotation'] = {'angle': rot[axes[0]], 'axis': 'xyz'[axes[0]],
                              'origin': [round(o[0], 5), squeeze(o[1]), round(o[2], 5)]}
        w, h, d = (hi[i] - lo[i] for i in range(3))
        spans = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
        faces = {}
        for side in SIDES:
            face = cube['faces'].get(side)
            if face and face.get('texture') is not None:
                u, v = spans[side]
                faces[side] = {'uv': [0, 0, round(min(16, u), 5), round(min(16, v), 5)], 'texture': '#fill'}
        el['faces'] = faces
        elements.append(el)
    model = {'parent': 'minecraft:block/block', 'render_type': render_type, 'ambientocclusion': False,
             'textures': {'particle': texture, 'fill': texture}, 'elements': elements}
    write_json(MODELS / 'block' / f'{name}.json', model)
    return model


# ---------------------------------------------------------------- resizing painted cubes

# For each face (UV rotation 0): (world axis of u, +1 when u grows with it), (world axis of v, sign).
FACE_UV_AXES = {'north': ((0, -1), (1, -1)), 'south': ((0, 1), (1, -1)), 'east': ((2, -1), (1, -1)),
                'west': ((2, 1), (1, -1)), 'up': ((0, 1), (2, 1)), 'down': ((0, 1), (2, -1))}
LOW_CAP = {0: 'west', 1: 'down', 2: 'north'}
HIGH_CAP = {0: 'east', 1: 'up', 2: 'south'}


def remap_axis(cube, axis, pieces):
    """Rebuild `cube` along `axis` from `pieces`, each (new_lo, new_hi, src_lo, src_hi): a run of the new cube showing
    that run of the painted cube, its UVs cut to match, so texels keep their size. The cube's own end caps are kept on
    the first and last piece only, and only where that piece still reaches the painted end."""
    lo, hi = cube['from'][axis], cube['to'][axis]
    length = hi - lo
    out = []
    for i, (s0, s1, t0, t1) in enumerate(pieces):
        c = copy.deepcopy(cube)
        c['from'][axis], c['to'][axis] = round(s0, 5), round(s1, 5)
        faces = {}
        for side, face in cube['faces'].items():
            if face.get('texture') is None:
                continue
            if side == LOW_CAP[axis] and not (i == 0 and abs(t0 - lo) < 1e-6):
                continue
            if side == HIGH_CAP[axis] and not (i == len(pieces) - 1 and abs(t1 - hi) < 1e-6):
                continue
            assert not face.get('rotation'), f'{cube["name"]}: rotated face UVs are not remapped'
            f = copy.deepcopy(face)
            for k, (uv_axis, sign) in enumerate(FACE_UV_AXES[side]):
                if uv_axis != axis or length <= 0:
                    continue
                a, b = face['uv'][k], face['uv'][k + 2]
                if sign > 0:
                    f['uv'][k], f['uv'][k + 2] = a + (t0 - lo) / length * (b - a), a + (t1 - lo) / length * (b - a)
                else:
                    f['uv'][k], f['uv'][k + 2] = a + (hi - t1) / length * (b - a), a + (hi - t0) / length * (b - a)
            faces[side] = f
        c['faces'] = faces
        out.append(c)
    return out


def stretch(cube, axis, new_lo, new_hi, margin=1.0):
    """`cube` lengthened along `axis` to new_lo..new_hi without stretching a texel: its painted ends (`margin` units
    each, at most a quarter of its length) stay at the ends, and its middle repeats to fill the rest."""
    lo, hi = cube['from'][axis], cube['to'][axis]
    length, target = hi - lo, new_hi - new_lo
    if target <= length + 1e-6:
        return remap_axis(cube, axis, [(new_lo, new_hi, lo, lo + target)])
    m = min(margin, length / 4)
    pieces = [(new_lo, new_lo + m, lo, lo + m)]
    middle = length - 2 * m
    at = new_lo + m
    while at < new_hi - m - 1e-6:
        run = min(middle, new_hi - m - at)
        pieces.append((at, at + run, lo + m, lo + m + run))
        at += run
    pieces.append((new_hi - m, new_hi, hi - m, hi))
    return remap_axis(cube, axis, pieces)


def crop(cube, axis, lo, hi):
    """The part of `cube` between lo and hi along `axis` (None when nothing is left), UVs cut to match; the cut ends
    draw no face."""
    a, b = max(cube['from'][axis], lo), min(cube['to'][axis], hi)
    if b - a <= 1e-6:
        return None
    return remap_axis(cube, axis, [(a, b, a, b)])[0]


def summary(project):
    """Print the outliner with pivots, cube counts and hidden flags: the first look at a handoff."""
    def walk(nodes, depth):
        for node in nodes:
            if isinstance(node, dict):
                n = sum(1 for _ in project._walk([node], True))
                flag = ' (hidden)' if node.get('visibility') is False else ''
                print('  ' * depth + f'{node["name"]}  origin={node.get("origin")}  cubes={n}{flag}')
                walk(node.get('children', []), depth + 1)
    walk(project.data['outliner'], 0)


if __name__ == '__main__':
    import sys
    for arg in sys.argv[1:]:
        p = Project.load(arg)
        print(f'== {arg}  {p.size}')
        summary(p)
