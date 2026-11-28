"""Author the Staff Cradle: the bench where a Harbinger seats their Living Staff to set its ring and its fitting.

A dark lacquer plinth on hematic iron cleats carries an iron bed. In the bed's middle is the foot socket, an iron cup
the Staff stands in. Two bone uprights rise either side, strapped in iron, and reach in with bone arms to an iron
collar that holds the shaft upright below its grip. Behind the Staff three bone ribs lean back from the plinth like
the ribs of a chest, so the seated Staff stands in a cage of bone; an empty Cradle reads as that cage round nothing.
The front carries a bone sill with an iron ring-plate, the ring of families the Cradle sets.

Hematic iron, bone and lacquer only: copper and its alloys are Unstained, so no brass, bronze or copper tones.

Emits:
- `staff_cradle`, the cutout body, and its item model;
- the facing blockstate and an editable Blockbench project.

StaffCradleRenderer draws the seated Staff upright with its foot at SOCKET, scaled by STAFF_SCALE, so keep its
constants in step. `--preview` writes build/staff_cradle_preview.png with the real Living Staff model standing in.

Model space is the north-facing block: the player stands at z = 0. Python 3 + Pillow + NumPy.
"""
import argparse
import json

import station_kit as kit
from station_kit import Model

TEXTURES = {
    'lacquer': 'hemomancy:block/dark_lacquer_planks',
    'plating': 'hemomancy:block/hematic_iron_plating',
    'iron': 'hemomancy:block/hematic_iron_block',
    'chisel': 'hemomancy:block/chiseled_hematic_iron_block',
    'bold': 'hemomancy:block/bold_chiseled_hematic_iron_block',
    'pillar': 'hemomancy:block/hematic_iron_pillar',
    'pillartop': 'hemomancy:block/hematic_iron_pillar_top',
    'bone': 'minecraft:block/bone_block_side',
    'bonecap': 'minecraft:block/bone_block_top',
    'bonebrick': 'hemomancy:block/chiseled_bone_bricks',
}
CAPS = {'bone': 'bonecap', 'pillar': 'pillartop'}
NAME = 'staff_cradle'

# Shared with StaffCradleRenderer (model pixels, north-facing).
SOCKET = (8.0, 4.5, 8.0)     # the Staff's foot: the shaft's axis stands on this point
STAFF_SCALE = 0.8            # the seated Staff is drawn at four fifths of its held size
COLLAR = (10.8, 12.4)        # the collar's height, round the shaft under its grip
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


# ---------------------------------------------------------------- body

def plinth(m):
    """Lacquer plinth on four iron cleats, an iron bed on it, and a bone sill with the ring-plate at the front."""
    m.box('plinth', (1.0, 0, 2.0), (15.0, 2.0, 14.0), 'lacquer')
    for x0, z0 in ((.6, 1.6), (12.6, 1.6), (.6, 11.6), (12.6, 11.6)):
        m.box('corner_cleat', (x0, 0, z0), (x0 + 2.8, 2.6, z0 + 2.8), 'bold')
    m.box('bed', (3.6, 2.0, 3.0), (12.4, 3.0, 13.0), 'plating')
    m.box('bed_lip', (3.4, 2.0, 2.6), (12.6, 3.3, 3.0), 'chisel')
    m.box('sill', (3.0, 0, .8), (13.0, 1.4, 2.0), 'bone')
    m.box('ring_plate', (6.6, .4, .5), (9.4, 2.6, .8), 'chisel', faces=('north', 'up', 'east', 'west'))
    m.box('ring_boss', (7.5, 1.1, .3), (8.5, 2.0, .5), 'bonecap', faces=('north', 'up', 'east', 'west'))


def socket(m):
    """The iron cup the Staff's foot stands in: a bold-chiselled collar round a bone floor."""
    cx, cy, cz = SOCKET
    m.octo('socket_floor', 'y', (cx, 0, cz), 1.2, 3.0, cy, 'bonebrick')
    m.shell('socket_cup', (cx, cz), 1.75, 3.0, cy + .9, .55, 'bold', ends=True)
    m.shell('socket_band', (cx, cz), 2.0, 3.0, 3.8, .3, 'chisel', ends=True)


def uprights(m):
    """Two bone uprights strapped in iron, reaching in with bone arms to the collar round the shaft."""
    cx, cy, cz = SOCKET
    low, high = COLLAR
    for x0, x1, inward in ((2.4, 4.2, 1), (11.8, 13.6, -1)):
        m.box('upright', (x0, 3.0, cz - .9), (x1, high + .6, cz + .9), 'bone')
        for y in (4.6, 9.2):
            m.box('upright_strap', (x0 - .2, y, cz - 1.1), (x1 + .2, y + .8, cz + 1.1), 'chisel')
        m.box('upright_cap', (x0 - .25, high + .6, cz - 1.15), (x1 + .25, high + 1.2, cz + 1.15), 'bold')
        # The arm reaches from the upright's inner face to the collar's rim.
        inner, rim = (x1, cx - 1.7) if inward > 0 else (cx + 1.7, x0)
        m.box('arm', (min(inner, rim), low + .25, cz - .45), (max(inner, rim), high - .25, cz + .45), 'bone')
        knuckle = x1 + .5 if inward > 0 else x0 - .5
        m.box('arm_knuckle', (knuckle - .55, low - .1, cz - .7), (knuckle + .55, high + .1, cz + .7), 'bonecap')
    m.shell('collar', (cx, cz), 1.6, low, high, .55, 'iron', ends=True)
    m.shell('collar_band', (cx, cz), 1.9, low + .5, high - .5, .35, 'chisel', ends=True)


def ribs(m):
    """Three bone ribs leaning back from the plinth behind the Staff, the outer two lower, tied by an iron spine."""
    lean = ('x', 22.5, [8.0, 2.6, 10.0])
    for x, top in ((5.0, 11.5), (8.0, 14.0), (11.0, 11.5)):
        m.box('rib', (x - .6, 2.6, 10.0), (x + .6, top, 11.1), 'bone', rot=lean)
        m.box('rib_tip', (x - .8, top, 9.8), (x + .8, top + .9, 11.3), 'bonecap', rot=lean)
    m.box('rib_spine', (4.2, 7.0, 11.1), (11.8, 7.8, 11.9), 'iron', rot=lean)
    m.box('rib_foot', (4.0, 2.0, 9.6), (12.0, 3.4, 11.6), 'chisel')


def cradle():
    m = Model((), CAPS)
    plinth(m)
    socket(m)
    uprights(m)
    ribs(m)
    return m


# ---------------------------------------------------------------- export

def export():
    body = cradle()
    kit.separate([body], TEXTURES, set(), 'Staff Cradle')
    kit.write_json(kit.MODELS / (NAME + '.json'), kit.to_json(body, TEXTURES, 'plating'))
    kit.write_json(kit.ASSETS / 'models/item' / (NAME + '.json'), kit.to_json(body, TEXTURES, 'plating', DISPLAY))
    states = {'variants': {}}
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        variant = {'model': 'hemomancy:block/' + NAME}
        if angle:
            variant['y'] = angle
        states['variants']['facing=' + facing] = variant
    kit.write_json(kit.ASSETS / 'blockstates' / (NAME + '.json'), states, indent=2)
    kit.BBMODEL.mkdir(parents=True, exist_ok=True)
    (kit.BBMODEL / (NAME + '.bbmodel')).write_text(
        json.dumps(kit.bbmodel(NAME, [('cradle', body)], TEXTURES, DISPLAY)), encoding='utf-8')
    return body


def seated_staff(textures):
    """The real Living Staff item model, scaled and stood on the socket as StaffCradleRenderer draws it."""
    source = json.loads((kit.ASSETS / 'models/item/living_staff.json').read_text(encoding='utf-8'))
    for key, location in source['textures'].items():
        textures['staff_' + key] = location
    m = Model()
    for e in source['elements']:
        faces = {side: ('staff_' + face['texture'].lstrip('#'), face['uv']) for side, face in e['faces'].items()}
        rot = None
        if e.get('rotation') and e['rotation'].get('angle'):
            r = e['rotation']
            rot = (r['axis'], r['angle'], r['origin'])
        m.elements.append(dict(name='staff', a=e['from'], b=e['to'], rot=rot, faces=faces, extra=None))
    ax, az = STAFF_AXIS
    sx, sy, sz = SOCKET

    def place(p, n):
        out = p.copy()
        out[:, 0] = (p[:, 0] - ax) * STAFF_SCALE + sx
        out[:, 1] = p[:, 1] * STAFF_SCALE + sy
        out[:, 2] = (p[:, 2] - az) * STAFF_SCALE + sz
        return out, n
    return m, place


def preview():
    textures = dict(TEXTURES)
    body = cradle()
    staff, place = seated_staff(textures)
    seated = [(body, kit.identity), (staff, place)]
    panels = [('Seated', 200, 20, seated), ('Empty', 200, 20, [(body, kit.identity)]),
              ('East flank', 110, 14, seated), ('Behind', 20, 24, seated)]
    return kit.preview(panels, 4, kit.ROOT / 'build/staff_cradle_preview.png', (420, 640), 16, (8, 13, 8), textures)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        model = export()
        print('Exported Staff Cradle: %d elements' % len(model.elements))
    if args.preview:
        print(preview())
