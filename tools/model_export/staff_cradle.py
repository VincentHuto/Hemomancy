"""Export the Staff Cradle from the owner's painted art: docs/art/stations/staff_cradle/.

The bench where a Harbinger seats their Living Staff to set its ring and its fitting: a lacquered plinth on hematic
iron feet, an open iron foot socket the Staff stands in, two bone uprights reaching in to an open iron collar round the
shaft, and three bone ribs raked back behind it, so the seated Staff stands in a cage of bone. Hematic iron, bone and
lacquer only (no copper, brass or bronze).

The art project is the source; this script reads it through blockbench_art and writes:
- block/staff_cradle: the whole body. The ribs lean back 19 degrees, off vanilla's 22.5 degree steps, so the model is
  an OBJ (models/block/staff_cradle/staff_cradle.obj) rather than snapping them;
- item/staff_cradle: the same OBJ with held and inventory transforms;
- the four-way facing blockstate and textures/block/staff_cradle.png, the atlas unchanged.

StaffCradleRenderer draws the seated Staff upright with its foot at SOCKET, scaled by STAFF_SCALE, so keep its
constants in step; `check_anchors` reads SOCKET and COLLAR from the art and proves the scaled Staff's foot fits the
socket and its shaft the collar. `--preview` writes build/staff_cradle_preview.png with the real Living Staff model
standing in.

Model space is the north-facing block: the player stands at z = 0.
"""
import argparse
import json

import numpy as np
from PIL import Image, ImageDraw

import blockbench_art as bb

ART = bb.ART / 'stations/staff_cradle/staff_cradle.bbmodel'
NAME = 'staff_cradle'
SOCKET_GROUP = 'Open foot socket'
COLLAR_GROUP = 'Open upper collar'

# Shared with StaffCradleRenderer (model pixels, north-facing).
SOCKET = (8.0, 4.5, 8.0)     # "Open foot socket" origin: the bone floor the shaft's foot stands on
STAFF_SCALE = 0.8            # the seated Staff is drawn at four fifths of its held size
COLLAR = (10.75, 12.5)       # "Open upper collar" walls' height, round the shaft under its grip
STAFF_AXIS = (8.0, 8.5)      # the Living Staff model's own shaft axis (x, z), in its item model

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -0.5, 0], 'scale': [.6, .6, .6]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.25, .25, .25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [.5, .5, .5]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 8, 0], 'scale': [.7, .7, .7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375, .375, .375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375, .375, .375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [.4, .4, .4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [.4, .4, .4]},
}


def staff_elements():
    return json.loads((bb.MODELS / 'item/living_staff.json').read_text(encoding='utf-8'))


def check_anchors(project):
    """SOCKET and COLLAR are the art's; the Staff at STAFF_SCALE must stand in the socket and pass the collar."""
    assert tuple(project.pivot(SOCKET_GROUP)) == SOCKET, project.pivot(SOCKET_GROUP)
    floor = next(c for c in project.elements([SOCKET_GROUP]) if c['name'].startswith('Bone floor'))
    assert floor['to'][1] == SOCKET[1], floor
    walls = project.elements([COLLAR_GROUP], names=lambda n: 'collar wall' in n)
    assert (min(c['from'][1] for c in walls), max(c['to'][1] for c in walls)) == COLLAR, walls
    ax, az = STAFF_AXIS
    staff = staff_elements()['elements']

    def half_width(y_lo, y_hi):
        """Widest half-extent from the shaft axis of the Staff's parts between two of its own heights."""
        parts = [e for e in staff if e['from'][1] < y_hi and e['to'][1] > y_lo]
        return max(max(abs(e['from'][0] - ax), abs(e['to'][0] - ax), abs(e['from'][2] - az), abs(e['to'][2] - az))
                   for e in parts) * STAFF_SCALE

    sx, sy, _ = SOCKET

    def opening(cubes):
        """Half-width of the square opening between a part's left and right walls, about the socket axis."""
        left = next(c for c in cubes if c['name'].startswith('Left'))
        right = next(c for c in cubes if c['name'].startswith('Right'))
        return min(sx - left['to'][0], right['from'][0] - sx)

    socket = project.elements([SOCKET_GROUP])
    wall_top = max(c['to'][1] for c in socket)
    foot = half_width(0, (wall_top - sy) / STAFF_SCALE)
    assert foot <= opening(socket), f'the Staff foot ({foot:.2f}) is wider than the socket ({opening(socket):.2f})'
    hole = opening(walls)
    shaft = half_width((COLLAR[0] - sy) / STAFF_SCALE, (COLLAR[1] - sy) / STAFF_SCALE)
    assert shaft <= hole, f'the Staff shaft ({shaft:.2f}) is wider than the collar ({hole:.2f})'


def export(project):
    check_anchors(project)
    texture = bb.copy_atlas(project, NAME)
    cubes = project.elements()
    model = bb.block_model(NAME, cubes, project, texture)
    model['textures']['particle'] = 'hemomancy:block/dark_lacquer_planks'
    bb.write_json(bb.MODELS / 'block' / f'{NAME}.json', model)
    item = dict(model, gui_light='front', display=DISPLAY)
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', item)
    bb.facing_blockstate(NAME)
    return cubes


# ---------------------------------------------------------------- preview

def preview(project):
    from clairaudiograph import render

    textures = {'atlas': np.array(project.atlas)}
    body = bb.json_model(project.elements(), project.size, '#atlas')['elements']
    source = staff_elements()
    for key, location in source['textures'].items():
        ns, path = location.split(':')
        image = Image.open(bb.ROOT / f'src/main/resources/assets/{ns}/textures/{path}.png').convert('RGBA')
        textures['staff_' + key] = np.array(image.crop((0, 0, image.width, image.width)))
    ax, az = STAFF_AXIS
    sx, sy, sz = SOCKET

    def place(p):
        return [(p[0] - ax) * STAFF_SCALE + sx, p[1] * STAFF_SCALE + sy, (p[2] - az) * STAFF_SCALE + sz]
    staff = []
    for e in source['elements']:
        faces = {side: {'uv': f['uv'], 'texture': '#staff_' + f['texture'].lstrip('#')} for side, f in e['faces'].items()}
        staff.append({'from': place(e['from']), 'to': place(e['to']), 'faces': faces})
    panels = [('Seated, front', 20, 24, body + staff), ('Empty, front', 20, 24, body),
              ('East flank', 110, 14, body + staff), ('Behind', 200, 20, body + staff)]
    sheet = Image.new('RGBA', (360 * len(panels), 390), (30, 24, 28, 255))
    for i, (label, yaw, pitch, model) in enumerate(panels):
        sheet.paste(render(model, textures, yaw, pitch, scale=13), (360 * i, 30))
        ImageDraw.Draw(sheet).text((360 * i + 10, 8), label, fill=(220, 200, 200))
    out = bb.ROOT / 'build/staff_cradle_preview.png'
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert('RGB').save(out)
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    art = bb.Project.load(ART)
    if not args.no_export:
        print('Exported Staff Cradle: %d cubes' % len(export(art)))
    if args.preview:
        print(preview(art))
