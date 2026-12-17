"""Author the Transfusion Chair: a reclined blood-wood and hematic-iron chair with a bone Drip Stand at its right hand.

Scripted through station_kit until the owner paints docs/art/stations/transfusion_chair/. Model space is the
north-facing chair: the sitter faces north (z = 0), reclined toward the back (+z), and the Drip Stand stands in the
next cell to the sitter's right, x 16 to 32 (TransfusionChairBlock.standPos, the chair's clockwise side). The stand is
a filler block that draws nothing, so the chair's model carries it.

- The chair: an iron pedestal on a footed plate, a blood-wood seat frame with an upholstered seat, a backrest reclined
  a quarter of a right angle with its headrest, a leg rest dropped forward, and two armrests; the right one is widened
  into an arm board, where the Titration Cannula lies and the line meets the arm.
- The stand: a bone post on four iron-shod bone feet, an iron arm at its head with a bone hook, and below the hook a
  fired-vivianite drip chamber in iron caps, clipped to the post.
- The hung bags, drawn by TransfusionChairRenderer at HOOK (model pixels), each authored with its hang point at
  (8, 16, 8) of its own model: the Vellum Transfusion Sac (a bladder of insatiate vellum, translucent, so the blood
  inside flushes it) and the Engorged Tick (hung by its mouthparts, the abdomen a taut, almost clear skin, the head and
  legs small against it; a slack, opaque abdomen when it is empty). Each blood volume is one pixel tall above its floor
  and the renderer stretches it by what is left.

Hollow hide is drained and bloodless. Harbinger materials only: no copper, brass or
silver. Emits the body and glass block models, the four-way blockstate, the item model, the bag models, the bags'
and upholstery textures and an editable Blockbench project. `--preview` writes build/transfusion_chair_preview.png.
Python 3 + Pillow + NumPy.
"""
import argparse
import copy
import json

import numpy as np
from PIL import Image

import station_kit as kit
from station_kit import Model

NAME = 'transfusion_chair'

TEXTURES = {
    'planks': 'hemomancy:block/blood_wood_planks',
    'log': 'hemomancy:block/stripped_blood_wood_log',
    'logtop': 'hemomancy:block/stripped_blood_wood_log_top',
    'iron': 'hemomancy:block/hematic_iron_block',
    'chisel': 'hemomancy:block/chiseled_hematic_iron_block',
    'pillar': 'hemomancy:block/hematic_iron_pillar',
    'pillartop': 'hemomancy:block/hematic_iron_pillar_top',
    'bone': 'minecraft:block/bone_block_side',
    'bonecap': 'minecraft:block/bone_block_top',
    'glass': 'hemomancy:block/vivianite_glass',
    'hide': 'hemomancy:block/transfusion_vellum',
    'sac': 'hemomancy:block/transfusion_sac_skin',
    'skin': 'hemomancy:block/transfusion_tick_skin',
    'chitin': 'hemomancy:block/transfusion_tick_chitin',
    'blood': 'hemomancy:block/blood_still',
}
CAPS = {'bone': 'bonecap', 'pillar': 'pillartop', 'log': 'logtop'}
TRANSLUCENT = {'glass', 'sac', 'skin'}

# Shared with TransfusionChairRenderer (model pixels, north-facing chair).
HOOK = (20.5, 26.5, 8.0)              # where a hung bag's hang point sits: under the bone hook
CANNULA = (14.6, 11.55, 7.0)          # the cannula lies along the arm board
BAG_TOP = 16.0                        # each bag model hangs from (8, BAG_TOP, 8)
SAC_FLOOR, SAC_DEPTH = 8.2, 5.6       # the sac's blood: floor and full height (to the shoulder)
TICK_FLOOR, TICK_DEPTH = 7.7, 4.8     # the tick's blood: floor and full height (inside the abdomen)

STAND = (24.0, 8.0)                   # the post's centre (x, z)
SEAT_TOP = 8.0

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [.36, .36, .36]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.18, .18, .18]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [.36, .36, .36]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 10, 0], 'scale': [.5, .5, .5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.22, .22, .22]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.22, .22, .22]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [.25, .25, .25]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [.25, .25, .25]},
}


# ---------------------------------------------------------------- textures

def _noise(seed, size=16):
    return np.random.default_rng(seed).random((size, size))


def _vessel(canvas, seed, colour, count, alpha=None):
    """A few branching capillaries, one pixel wide, drawn as a random walk from the edges."""
    rng = np.random.default_rng(seed)
    for _ in range(count):
        x, y = int(rng.integers(0, 16)), int(rng.integers(0, 16))
        dx, dy = (1, 0) if rng.random() < .5 else (0, 1)
        for _ in range(int(rng.integers(5, 10))):
            canvas[y % 16, x % 16, :3] = colour
            if alpha is not None:
                canvas[y % 16, x % 16, 3] = alpha
            if rng.random() < .35:
                dx, dy = dy, dx
            x, y = x + dx, y + dy


def textures():
    """The upholstery hide, the sac's vellum skin, and the tick's taut skin and chitin, each 16 x 16 at 16 px a block."""
    out = {}
    # Insatiate vellum upholstery: drained, ashen, bloodless hide, its pores dark, a dry capillary or two.
    n = _noise(11)
    base = np.array([168, 152, 133]) / 255
    hide = np.ones((16, 16, 4))
    hide[..., :3] = base[None, None] * (.86 + .2 * n[..., None])
    hide[(n > .9)] *= np.array([.78, .76, .76, 1])
    _vessel(hide, 12, np.array([112, 86, 80]) / 255, 3)
    out['transfusion_vellum'] = hide
    # The sac's vellum, thinned to a bladder: translucent, ashen, a stitched seam down one side.
    n = _noise(21)
    sac = np.ones((16, 16, 4))
    sac[..., :3] = np.array([196, 180, 160])[None, None] / 255 * (.9 + .14 * n[..., None])
    sac[..., 3] = .52 + .12 * n
    sac[:, 7, :3] = np.array([120, 92, 82]) / 255
    sac[::2, 7, 3] = .9
    _vessel(sac, 22, np.array([140, 92, 88]) / 255, 3, alpha=.7)
    out['transfusion_sac_skin'] = sac
    # The tick's skin stretched taut: almost clear, a faint amber film with stretch marks and a dark vessel.
    n = _noise(31)
    skin = np.ones((16, 16, 4))
    skin[..., :3] = np.array([226, 214, 190])[None, None] / 255 * (.94 + .08 * n[..., None])
    skin[..., 3] = .2 + .1 * n
    for row in (2, 6, 11, 14):
        skin[row, :, 3] = .42
        skin[row, :, :3] = np.array([200, 176, 150]) / 255
    _vessel(skin, 32, np.array([92, 30, 34]) / 255, 2, alpha=.75)
    out['transfusion_tick_skin'] = skin
    # Chitin: the head, legs and a slack empty abdomen, opaque and dark.
    n = _noise(41)
    chitin = np.ones((16, 16, 4))
    chitin[..., :3] = np.array([74, 44, 40])[None, None] / 255 * (.8 + .35 * n[..., None])
    chitin[(n > .85), :3] = np.array([120, 78, 62]) / 255
    out['transfusion_tick_chitin'] = chitin
    for name, pixels in out.items():
        path = kit.ASSETS / 'textures/block' / (name + '.png')
        Image.fromarray((np.clip(pixels, 0, 1) * 255).round().astype(np.uint8), 'RGBA').save(path)
        kit.raster._textures.pop('hemomancy:block/' + name, None)


# ---------------------------------------------------------------- the chair

def chair(m):
    """Iron pedestal, blood-wood frame, upholstered seat, reclined back and headrest, dropped leg rest, armrests."""
    # Footed iron plate and pedestal.
    m.box('foot_plate', (3, 0, 3.5), (13, 1, 13.5), 'iron')
    for x0, x1 in ((2.2, 4.2), (11.8, 13.8)):
        m.box('foot_claw', (x0, 0, 2.6), (x1, .8, 4.2), 'chisel')
        m.box('foot_claw', (x0, 0, 12.8), (x1, .8, 14.4), 'chisel')
    m.octo('pedestal', 'y', (8, 0, 8.5), 1.6, 1, 4.4, 'pillar')
    m.octo('pedestal_collar', 'y', (8, 0, 8.5), 2.3, 3.6, 4.4, 'chisel')
    # Seat frame: a blood-wood tray on two iron runners.
    m.box('seat_runner', (3.2, 4.4, 3.6), (4.6, 5.2, 13.2), 'iron')
    m.box('seat_runner', (11.4, 4.4, 3.6), (12.8, 5.2, 13.2), 'iron')
    m.box('seat_frame', (2, 5.2, 3.4), (14, 6.8, 13.4), 'planks')
    m.box('seat_cushion', (2.6, 6.8, 3.8), (13.4, SEAT_TOP, 12.8), 'hide')
    for x in (4.5, 8, 11.5):
        m.box('seat_tuft', (x - .3, SEAT_TOP, 6.0), (x + .3, SEAT_TOP + .15, 6.6), 'chisel', faces=('up',))
        m.box('seat_tuft', (x - .3, SEAT_TOP, 10.0), (x + .3, SEAT_TOP + .15, 10.6), 'chisel', faces=('up',))
    # Backrest, reclined a quarter right angle back from its hinge at the seat's rear edge.
    hinge = ('x', 22.5, [8, 6.8, 13.2])
    m.box('back_frame', (2, 6.8, 12.6), (14, 22.4, 14.2), 'planks', rot=hinge)
    m.box('back_cushion', (2.6, 7.6, 11.8), (13.4, 21.6, 12.6), 'hide', rot=hinge)
    for x0, x1 in ((1.4, 2.4), (13.6, 14.6)):
        m.box('back_strap', (x0, 7.2, 12.4), (x1, 22.0, 14.4), 'iron', rot=hinge)
    m.box('back_rail', (1.4, 22.0, 12.2), (14.6, 23.0, 14.6), 'iron', rot=hinge)
    m.box('headrest', (5, 22.6, 11.4), (11, 25.6, 13.4), 'hide', rot=hinge)
    m.box('headrest_frame', (4.6, 22.4, 13.4), (11.4, 25.9, 14.2), 'planks', rot=hinge)
    # Leg rest, dropped forward from the seat's front edge.
    knee = ('x', -22.5, [8, 6.8, 3.4])
    m.box('leg_frame', (3, 5.4, -4.6), (13, 6.8, 3.4), 'planks', rot=knee)
    m.box('leg_cushion', (3.6, 6.8, -4.2), (12.4, 7.6, 3.4), 'hide', rot=knee)
    m.box('foot_bar', (2.6, 4.6, -5.4), (13.4, 5.8, -4.4), 'iron', rot=knee)
    # Armrests: an iron post and a padded rail each side; the right one widens into the arm board.
    for x0, x1 in ((.6, 2.2), (13.8, 15.4)):
        m.box('arm_post', (x0, 5.2, 5.2), (x1, 10.6, 6.6), 'iron')
        m.box('arm_post', (x0, 5.2, 10.6), (x1, 10.6, 12.0), 'iron')
    m.box('arm_rail', (.4, 10.6, 3.6), (2.4, 11.6, 12.8), 'planks')
    m.box('arm_pad', (.6, 11.6, 4.0), (2.2, 12.2, 12.2), 'hide')
    m.box('arm_board', (13.4, 10.6, 2.6), (16.4, 11.4, 12.8), 'planks')
    m.box('arm_board_pad', (13.6, 11.4, 3.0), (16.0, 11.5, 12.4), 'hide', faces=('up', 'north', 'south', 'east', 'west'))
    m.box('arm_strap', (13.4, 11.3, 4.4), (16.4, 11.9, 5.2), 'chisel')
    m.box('arm_strap', (13.4, 11.3, 9.8), (16.4, 11.9, 10.6), 'chisel')


def stand(m):
    """Bone post on iron-shod bone feet, an iron arm with a bone hook at its head, a vivianite drip chamber below."""
    cx, cz = STAND
    centre = (cx, 0, cz)
    for deg in (45, 135, 225, 315):
        m.radial('stand_foot', STAND, deg, .8, 5.4, -.6, .6, .6, 1.6, 'bone')
        m.radial('stand_shoe', STAND, deg, 4.6, 5.8, -.75, .75, 0, .8, 'iron')
    m.octo('stand_boss', 'y', centre, 1.6, 0, 2.4, 'chisel')
    m.octo('stand_post', 'y', centre, .75, 2.4, 29.2, 'bone')
    for y in (9.0, 18.4):
        m.octo('stand_band', 'y', centre, 1.0, y, y + .8, 'iron')
    m.octo('stand_cap', 'y', centre, 1.1, 29.2, 30.2, 'chisel')
    # The arm reaches back over the gap toward the chair; the hook hangs from its end.
    hx, hy, hz = HOOK
    m.box('hook_arm', (hx - .6, 28.4, cz - .5), (cx, 29.4, cz + .5), 'iron')
    m.box('hook_arm_brace', (cx - 2.6, 26.8, cz - .35), (cx - .6, 27.5, cz + .35), 'iron', rot=('z', 45, [cx - 1.6, 27.15, cz]))
    m.box('hook_shank', (hx - .3, hy + .8, hz - .3), (hx + .3, 28.4, hz + .3), 'bone')
    m.box('hook_bend', (hx - .3, hy + .2, hz - .3), (hx + 1.2, hy + .8, hz + .3), 'bone')
    m.box('hook_point', (hx + .6, hy + .8, hz - .25), (hx + 1.2, hy + 1.5, hz + .25), 'bonecap')
    # The drip chamber, clipped to the post on a bracket below the hanging bag.
    m.box('chamber_bracket', (hx + .5, 15.8, cz - .4), (cx - .6, 16.6, cz + .4), 'iron')
    m.octo('chamber_cap', 'y', (hx, 0, hz), 1.05, 17.4, 18.2, 'chisel')
    m.octo('chamber_cap', 'y', (hx, 0, hz), 1.05, 14.2, 15.0, 'chisel')
    m.shell('chamber_glass', (hx, hz), 1.0, 15.0, 17.4, .25, 'glass')
    m.octo('chamber_drop', 'y', (hx, 0, hz), .45, 15.0, 15.7, 'blood')
    m.octo('chamber_spike', 'y', (hx, 0, hz), .2, 18.2, 19.4, 'iron')
    m.octo('chamber_port', 'y', (hx, 0, hz), .3, 13.4, 14.2, 'iron')


def body():
    m = Model(translucent=TRANSLUCENT, caps=CAPS)
    chair(m)
    stand(m)
    return m


# ---------------------------------------------------------------- the hung bags

def sac():
    """A stitched vellum bladder tied at the neck with sinew under a bone ring, a port at its foot."""
    m = Model(translucent=TRANSLUCENT, caps=CAPS)
    m.octo('sac_tie', 'y', (8, 0, 8), .55, 14.6, BAG_TOP, 'hide')
    m.octo('sac_ring', 'y', (8, 0, 8), .8, 14.9, 15.4, 'bone')
    m.octo('sac_shoulder', 'y', (8, 0, 8), 1.7, 13.9, 14.6, 'sac')
    m.octo('sac_body', 'y', (8, 0, 8), 2.4, 8.0, 13.9, 'sac')
    m.octo('sac_heel', 'y', (8, 0, 8), 1.6, 7.3, 8.0, 'sac')
    m.octo('sac_port', 'y', (8, 0, 8), .4, 6.3, 7.3, 'bone')
    return m


def tick(slack=False):
    """Hung by its mouthparts, abdomen down; the legs and head small against the bag of its body."""
    m = Model(translucent=TRANSLUCENT, caps=CAPS)
    m.octo('mouthparts', 'y', (8, 0, 8), .35, 14.9, BAG_TOP, 'chitin')
    m.octo('capitulum', 'y', (8, 0, 8), .6, 14.2, 14.9, 'chitin')
    m.octo('scutum', 'y', (8, 0, 8), 1.0, 13.4, 14.2, 'chitin')
    for deg in (22.5, 67.5, 112.5, 157.5, 202.5, 247.5, 292.5, 337.5):
        m.radial('leg', (8, 8), deg, .9, 2.0, -.12, .12, 13.6, 13.85, 'chitin')
        m.radial('leg_tip', (8, 8), deg, 1.8, 2.2, -.12, .12, 12.9, 13.85, 'chitin')
    if slack:
        m.octo('abdomen_slack', 'y', (8, 0, 8), 1.3, 11.2, 13.4, 'chitin')
        m.octo('abdomen_fold', 'y', (8, 0, 8), .9, 10.6, 11.2, 'chitin')
    else:
        m.octo('abdomen_neck', 'y', (8, 0, 8), 1.8, 12.6, 13.4, 'skin')
        m.octo('abdomen', 'y', (8, 0, 8), 2.7, 7.6, 12.6, 'skin')
        m.octo('abdomen_sag', 'y', (8, 0, 8), 2.1, 6.7, 7.6, 'skin')
    return m


def level_part(name, radius, floor):
    """A blood volume one pixel tall above `floor`, which the renderer stretches by what is left."""
    m = Model(caps={})
    m.octo(name, 'y', (8, 0, 8), radius, floor, floor + 1, 'blood')
    return m


def shifted(model, dx, dy, dz):
    out = copy.deepcopy(model)
    for e in out.elements:
        e['a'] = [round(e['a'][0] + dx, 4), round(e['a'][1] + dy, 4), round(e['a'][2] + dz, 4)]
        e['b'] = [round(e['b'][0] + dx, 4), round(e['b'][1] + dy, 4), round(e['b'][2] + dz, 4)]
        if e['rot']:
            axis, angle, o = e['rot']
            e['rot'] = (axis, angle, [o[0] + dx, o[1] + dy, o[2] + dz])
    return out


def merged(*models):
    out = Model(TRANSLUCENT, CAPS)
    for model in models:
        out.elements.extend(model.elements)
    return out


# ---------------------------------------------------------------- export

def part_json(model, particle):
    data = kit.to_json(model, TEXTURES, particle)
    data['render_type'] = 'translucent' if any(m in TRANSLUCENT for e in model.elements for m, _ in e['faces'].values()) \
        else 'minecraft:cutout'
    return data


def export():
    textures()
    solid = body()
    kit.separate([solid], TEXTURES, TRANSLUCENT, 'Transfusion Chair')
    frame, glass = kit.split_glass(solid)
    kit.write_json(kit.MODELS / (NAME + '.json'), kit.to_json(frame, TEXTURES, 'planks'))
    kit.write_json(kit.MODELS / (NAME + '_glass.json'), kit.to_json(glass, TEXTURES, 'planks'))
    # The item is centred on the pair: the chair and stand together run x 0 to 32 and y 0 to 30.
    kit.write_json(kit.ASSETS / 'models/item' / (NAME + '.json'),
                   kit.to_json(shifted(solid, -8, -7, 0), TEXTURES, 'planks', DISPLAY))
    kit.write_json(kit.ASSETS / 'blockstates' / (NAME + '.json'), kit.two_layer_blockstate(NAME), indent=2)
    bags = {'sac': sac(), 'tick': tick(), 'tick_slack': tick(slack=True)}
    for part, model in bags.items():
        kit.separate([model], TEXTURES, TRANSLUCENT, part)
        kit.write_json(kit.MODELS / (NAME + '_' + part + '.json'), part_json(model, 'hide'))
    levels = {'sac_blood': level_part('sac_blood', 2.15, SAC_FLOOR),
              'tick_blood': level_part('tick_blood', 2.45, TICK_FLOOR)}
    for part, model in levels.items():
        kit.write_json(kit.MODELS / (NAME + '_' + part + '.json'), part_json(model, 'blood'))
    project = kit.bbmodel(NAME, [('chair and stand', solid)] + [(p, m) for p, m in bags.items()]
                          + [(p, m) for p, m in levels.items()], TEXTURES, DISPLAY)
    (kit.BBMODEL / (NAME + '.bbmodel')).write_text(json.dumps(project), encoding='utf-8')
    return solid


def hung(model, scale=1.0):
    """A bag model moved so its hang point sits under the hook."""
    def transform(p, n):
        q = (p - np.array([8.0, BAG_TOP, 8.0])) * scale + np.array(HOOK)
        return q, n
    return model, transform


def filled(level, depth, fill, scale=1.0):
    floor = level.elements[0]['a'][1]
    def transform(p, n):
        q = p.copy()
        q[:, 1] = floor + (q[:, 1] - floor) * depth * fill
        q = (q - np.array([8.0, BAG_TOP, 8.0])) * scale + np.array(HOOK)
        return q, n
    return level, transform


def preview():
    solid = body()
    with_sac = [(solid, kit.identity), hung(sac()), filled(level_part('b', 2.15, SAC_FLOOR), SAC_DEPTH, .7)]
    with_tick = [(solid, kit.identity), hung(tick()), filled(level_part('b', 2.45, TICK_FLOOR), TICK_DEPTH, .85)]
    slack = [(solid, kit.identity), hung(tick(slack=True))]
    panels = [('Front, sac', 200, 16, with_sac), ('Three-quarter, tick', 235, 24, with_tick),
              ('Side', 270, 10, with_sac), ('Behind, slack tick', 30, 22, slack),
              ('Above', 210, 60, with_tick), ('Sitter\'s right', 120, 14, with_tick)]
    return kit.preview(panels, 3, kit.ROOT / 'build/transfusion_chair_preview.png', (520, 560), 15, (15, 13, 8),
                       TEXTURES)


def bag_preview():
    bags = [('Sac, full', [hung(sac()), filled(level_part('b', 2.15, SAC_FLOOR), SAC_DEPTH, 1.0)]),
            ('Sac, a third', [hung(sac()), filled(level_part('b', 2.15, SAC_FLOOR), SAC_DEPTH, .33)]),
            ('Tick, full', [hung(tick()), filled(level_part('b', 2.45, TICK_FLOOR), TICK_DEPTH, 1.0)]),
            ('Tick, half', [hung(tick(), .85), filled(level_part('b', 2.45, TICK_FLOOR), TICK_DEPTH, .5, .85)]),
            ('Tick, empty', [hung(tick(slack=True))])]
    panels = [(t, 210, 12, parts) for t, parts in bags]
    return kit.preview(panels, 5, kit.ROOT / 'build/transfusion_chair_bags_preview.png', (300, 420), 40,
                       (HOOK[0], HOOK[1] - 5, HOOK[2]), TEXTURES)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    parser.add_argument('--no-export', action='store_true')
    args = parser.parse_args()
    if not args.no_export:
        model = export()
        print('Exported Transfusion Chair: %d elements' % len(model.elements))
    if args.preview:
        print(preview())
        print(bag_preview())
