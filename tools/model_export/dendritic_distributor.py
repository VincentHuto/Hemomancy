'''Export the Dendritic Distributor Blockbench project as a NeoForge OBJ and selection parts.'''

import base64
import io
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'src/main/resources/assets/hemomancy'
MODELS = ASSETS / 'models'
NAME = 'dendritic_distributor'
TEXTURE = f'hemomancy:block/{NAME}'

# The four face corners in bottom-left / bottom-right / top-right / top-left UV order.
CORNERS = {'north': (0, 1, 3, 2), 'south': (5, 4, 6, 7), 'west': (4, 0, 2, 6),
           'east': (1, 5, 7, 3), 'up': (2, 3, 7, 6), 'down': (4, 5, 1, 0)}


def vertices(cube):
    origin = cube['origin']
    rotation = cube.get('rotation', [0, 0, 0])
    lo, hi = cube['from'], cube['to']
    for z in (lo[2], hi[2]):
        for y in (lo[1], hi[1]):
            for x in (lo[0], hi[0]):
                point = [x - origin[0], y - origin[1], z - origin[2]]
                for axis, angle in enumerate(rotation):
                    if angle:
                        u, v = (axis + 1) % 3, (axis + 2) % 3
                        a = math.radians(angle)
                        m, n = point[u], point[v]
                        point[u] = m * math.cos(a) - n * math.sin(a)
                        point[v] = m * math.sin(a) + n * math.cos(a)
                yield [(component + offset) / 16 for component, offset in zip(point, origin)]


def export_mesh(elements, size):
    width, height = size
    lines = [f'mtllib {NAME}.mtl', 'usemtl distributor']
    vertex, texel = 1, 1
    for cube in elements:
        for x, y, z in vertices(cube):
            lines.append(f'v {x:.8f} {y:.8f} {z:.8f}')
        for side, face in cube['faces'].items():
            if face['texture'] is None:
                continue
            u0, v0, u1, v1 = face['uv']
            for u, v in ((u0, v1), (u1, v1), (u1, v0), (u0, v0)):
                lines.append(f'vt {u / width:.8f} {1 - v / height:.8f}')
            indices = [f'{vertex + offset}/{texel + i}' for i, offset in enumerate(CORNERS[side])]
            # Blockbench lists the corners clockwise viewed from outside. OBJ faces wind outward.
            lines.append('f ' + ' '.join(reversed(indices)))
            texel += 4
        vertex += 8
    return '\n'.join(lines) + '\n'


def cube_model(lower, upper, mapped_faces, size):
    return {'ambientocclusion': False, 'textures': {'atlas': TEXTURE, 'particle': TEXTURE},
            'elements': [{'from': lower, 'to': upper, 'shade': False, 'faces': {
                side: {'uv': [p * 16 / size[i % 2] for i, p in enumerate(uv)], 'texture': '#atlas'}
                for side, uv in mapped_faces.items()
            }}]}


def write_json(path, data):
    path.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def main():
    source = MODELS / 'block/bbmodel' / f'{NAME}.bbmodel'
    project = json.loads(source.read_text(encoding='utf-8'))
    atlas_data = base64.b64decode(project['textures'][0]['source'].split(',', 1)[1])
    atlas = Image.open(io.BytesIO(atlas_data)).convert('RGBA')
    elements = {cube['uuid']: cube for cube in project['elements']}
    buds = {}
    for group in project['outliner']:
        if group['name'].startswith('Socket '):
            bud, = (elements[key] for key in group['children'] if elements[key]['name'] == 'Mnemonic Ambergris')
            buds[group['name']] = bud

    # The bright crown in the editable project is a selection preview. Keep those
    # islands for the overlay and reuse the adjacent dormant bud on the static mesh.
    selected = buds['Socket 04']
    lit_faces = {side: face['uv'] for side, face in selected['faces'].items() if face['texture'] is not None}
    selected['faces'] = buds['Socket 03']['faces']
    mesh = MODELS / 'block' / NAME
    mesh.mkdir(exist_ok=True)
    (mesh / f'{NAME}.obj').write_text(export_mesh(elements.values(), atlas.size), encoding='utf-8')
    (mesh / f'{NAME}.mtl').write_text(f'newmtl distributor\nKa 1 1 1\nKd 1 1 1\nmap_Kd {TEXTURE}\n', encoding='utf-8')

    model = {'parent': 'minecraft:block/block', 'loader': 'neoforge:obj',
             'model': f'hemomancy:models/block/{NAME}/{NAME}.obj', 'automatic_culling': False,
             'shade_quads': True, 'flip_v': True, 'emissive_ambient': False,
             'ambientocclusion': False, 'textures': {'particle': TEXTURE}}
    write_json(MODELS / 'block' / f'{NAME}.json', model)
    write_json(MODELS / 'item' / f'{NAME}.json', {
        **model, 'parent': 'minecraft:block/block',
        'display': {'gui': {'rotation': [20, 209, 0], 'translation': [0, -1.75, 0], 'scale': [.72] * 3}}})

    # Extend only toward the visible surfaces so the unlit bud cannot z-fight.
    offset = 1 / 64
    write_json(MODELS / 'block' / f'{NAME}_bouton_lit.json',
               cube_model([-offset] * 3, [2 + offset, 2 + offset, 1], lit_faces, atlas.size))
    # Both pulse surfaces read the lightest atlas texel of the selected bud.
    x, y, _, _ = lit_faces['north']
    pulse_faces = dict.fromkeys(CORNERS, (x + .125, y + .125, x + .875, y + .875))
    write_json(MODELS / 'block' / f'{NAME}_impulse.json',
               cube_model([-.5] * 3, [.5] * 3, pulse_faces, atlas.size))
    atlas.save(ASSETS / 'textures/block' / f'{NAME}.png', optimize=True)


if __name__ == '__main__':
    main()
