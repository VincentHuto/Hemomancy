"""Bake Annetta's authored Blockbench cuboids and 1 px/unit atlas for the encounter."""
import argparse
from base64 import b64decode
from io import BytesIO
import json
from pathlib import Path
import re

from PIL import Image

from annetta_kit import ASSETS, MODEL_DIR, ROOT, TEXTURE_DIR, Rig, entity_java_source
from annetta_pools import blood_creep

ART = ROOT / 'docs/art/annetta_npc_redesign'
PROJECT = ART / 'AnnettaKnowlesNPC.bbmodel'
PACKAGED_PROJECT = ASSETS / 'models/entity/bbmodel/bosses/AnnettaKnowlesModel.bbmodel'
JAVA = MODEL_DIR / 'AnnettaKnowlesModel.java'
RIG_NAMES = {
    'Torso': 'body',
    'Short clerical mantle': 'mantle',
    'Standing collar': 'collar',
    'Auburn hair': 'long_hair',
    'Back plait': 'back_braid',
    'Cropped white hair': 'short_hair',
    'Cassock and embroidered facings': 'robe_skirt',
    'Front of cassock': 'skirt_front',
    'Back of cassock': 'skirt_back',
    'Right elbow': 'right_forearm',
    'Left elbow': 'left_forearm',
}
EXTRA_IMPORTS = """import com.vincenthuto.hemomancy.client.render.entity.boss.annetta.AnnettaLooks;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaEncounterRules;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaKnowlesEntity.EncounterState;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import org.joml.Quaternionf;
"""
EXTRA_FIELDS = """

	private float tickSwell = 0.15F;
	private boolean bladeTrail;
	private static final float SHIELD_OUT = 3.3F;
	private static final float SHIELD_ALONG = 3.5F;
	private static final float SHIELD_SCALE = 0.75F;"""


def name_for(label):
    return RIG_NAMES.get(label, re.sub(r'[^a-z0-9]+', '_', label.lower()).strip('_'))


def offset(point, anchor):
    # Inverse of toBlockbenchOrigin in java_model_to_bbmodel.mjs.
    return (point[0] - anchor[0], anchor[1] - point[1], point[2] - anchor[2])


def rotation(angles):
    x, y, z = angles
    return (-x, y, -z)


def uv_bounds(face):
    u0, v0, u1, v1 = face['uv']
    return min(u0, u1), min(v0, v1), max(u0, u1), max(v0, v1)


def dimensions(cube):
    return tuple(high - low for low, high in zip(cube['from'], cube['to']))


def verify_uvs(cubes, size):
    occupied = set()
    for cube in cubes:
        w, h, d = dimensions(cube)
        u, v = cube['uv_offset']
        expected = {
            'east': [u, v+d, u+d, v+d+h], 'north': [u+d, v+d, u+d+w, v+d+h],
            'west': [u+d+w, v+d, u+2*d+w, v+d+h], 'south': [u+2*d+w, v+d, u+2*d+2*w, v+d+h],
            'up': [u+d+w, v+d, u+d, v], 'down': [u+d+w, v, u+d+2*w, v+d],
        }
        if (cube['type'] != 'cube' or not cube.get('box_uv') or cube.get('inflate') or cube.get('mirror_uv')
                or any(value <= 0 or int(value) != value for value in (w, h, d))
                or set(cube['faces']) != expected.keys()):
            raise ValueError(f"{cube['name']} needs a whole-texel box UV")
        for side, face in cube['faces'].items():
            x, y, right, bottom = uv_bounds(face)
            if (face.get('texture') != 0 or face['uv'] != expected[side]
                    or not (0 <= x < right <= size[0] and 0 <= y < bottom <= size[1])):
                raise ValueError(f"{cube['name']} has an invalid {side} UV")
            pixels = {(px, py) for py in range(y, bottom) for px in range(x, right)}
            if occupied.intersection(pixels):
                raise ValueError(f"{cube['name']} overlaps another UV")
            occupied.update(pixels)


def read_rig(project):
    rig = Rig('annetta_knowles', 'AnnettaKnowlesModel', 'annetta_knowles')
    cubes = {cube['uuid']: cube for cube in project['elements']}
    # v4 stores group properties in the outliner. v5 separates them on save.
    groups = {group['uuid']: group for group in project.get('groups', [])}

    def add_children(node, part, anchor):
        for child in node['children']:
            if isinstance(child, dict):
                group = groups.get(child['uuid'], child)
                pivot = group['origin']
                group_name = name_for(group['name'])
                rig.part(group_name, part, offset(pivot, anchor), rotation(group.get('rotation', (0, 0, 0))))
                add_children(child, group_name, pivot)
                continue
            cube = cubes.pop(child)
            cube_angles = cube.get('rotation', (0, 0, 0))
            cube_part, pivot = part, anchor
            if any(cube_angles):
                cube_part = name_for(cube['name'])
                pivot = cube['origin']
                rig.part(cube_part, part, offset(pivot, anchor), rotation(cube_angles))
            a, b = cube['from'], cube['to']
            corner = offset((a[0], b[1], a[2]), pivot)
            rig.cube(cube_part, (*corner, *dimensions(cube)), None, uv=cube['uv_offset'])

    root, = project['outliner']
    add_children(root, 'root', (0, 24, 0))
    if cubes:
        raise ValueError('Cuboids missing from the outliner')
    return rig


def other_atlases(base, elements):
    purged = base.copy()
    eyes = Image.new('RGBA', base.size)
    face = next(c for c in elements if c['name'] == 'Face')
    x, y, right, bottom = uv_bounds(face['faces']['north'])
    irises = {(240, 179, 62): (127, 175, 213), (215, 154, 56): (88, 138, 187)}
    for py in range(y, bottom):
        for px in range(x, right):
            rgba = base.getpixel((px, py))
            if rgba[:3] in irises and rgba[3]:
                eyes.putpixel((px, py), rgba)
                purged.putpixel((px, py), (*irises[rgba[:3]], rgba[3]))

    hems = {'Front cassock pleats', 'Back cassock pleats', 'Right hanging fold',
            'Left hanging fold', 'Rear central pleat'}
    for cube in elements:
        if cube['name'] not in hems:
            continue
        for side in ('north', 'east', 'south', 'west'):
            x, _, right, bottom = uv_bounds(cube['faces'][side])
            for px in range(x, right):
                r, g, b, a = purged.getpixel((px, bottom - 1))
                purged.putpixel((px, bottom - 1), (min(255, r+24), min(255, g+29), min(255, b+31), a))
    return purged, eyes, blood_creep(base)


def png(image):
    with BytesIO() as data:
        image.save(data, 'PNG', optimize=True)
        return data.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='Report stale output without writing files')
    args = parser.parse_args()
    project_bytes = PROJECT.read_bytes()
    project = json.loads(project_bytes)
    texture, = project['textures']
    atlas_bytes = (ART / texture['name']).read_bytes()
    if b64decode(texture['source'].split(',', 1)[1], validate=True) != atlas_bytes:
        raise ValueError('The Blockbench texture and the adjacent PNG differ')
    atlas = Image.open(BytesIO(atlas_bytes)).convert('RGBA')
    size = (project['resolution']['width'], project['resolution']['height'])
    if atlas.size != size or (texture['uv_width'], texture['uv_height']) != size:
        raise ValueError('Texture and project UV dimensions must match')
    verify_uvs(project['elements'], size)
    rig = read_rig(project)
    animation = Path(__file__).with_name('annetta_knowles_anim.java').read_text(encoding='utf-8')
    java = entity_java_source(rig, size, 'AnnettaKnowlesEntity', Path(__file__).name, armed=True,
                              extra_fields=EXTRA_FIELDS, extra_methods=animation, extra_imports=EXTRA_IMPORTS)
    purged, eyes, creep = other_atlases(atlas, project['elements'])
    outputs = {
        PACKAGED_PROJECT: project_bytes,
        JAVA: java.encode('utf-8'),
        TEXTURE_DIR / 'annetta_knowles.png': atlas_bytes,
        TEXTURE_DIR / 'annetta_knowles_purged.png': png(purged),
        TEXTURE_DIR / 'annetta_knowles_eyes.png': png(eyes),
        TEXTURE_DIR / 'annetta_blood_creep.png': png(creep),
    }
    for path, data in outputs.items():
        if args.check:
            current = path.read_bytes() if path.is_file() else None
            if path == JAVA and current is not None:
                current = current.replace(b'\r\n', b'\n')
            if current != data:
                raise SystemExit(f'Out of date: {path.relative_to(ROOT)}')
        else:
            path.write_bytes(data)
    print(f'Annetta: {len(project["elements"])} cuboids on the original {size[0]}x{size[1]} atlas')


if __name__ == '__main__':
    main()
