"""Export the Specimen Vat: a two-block glass cylinder in a hematic iron cage, where a kept creature stands.

A lone vat is the owner's painted Blockbench art (docs/art/stations/specimen_vat/), the north-facing block with the
iron maker plate toward the player at z = 0 and the living feed at the back. Its outliner holds "Venous stone footing
and lacquered iron plinth", "Rear living feed and intake", "Diagonal cage and scarlet strapping" (ribs, bands, rivets
and the fired vivianite lips), "Stepped iron crown, bone spurs and valve" and "Fired vivianite windows" (the octagon
of translucent glass). The vat is a living vessel, fed by Projection or a suture through the rear feed, never a tank.

The block is two tall. The whole body is one model on the lower half (elements reach y 32); the upper half shows
nothing of its own. The windows bake into their own translucent model so the creature drawn by SpecimenVatRenderer
shows through them; everything else is the cutout body. The item bakes body and glass together.

Vats join (VatAssembly): empty vats side by side or stacked become one vessel, up to three across and two high, and
the vessel is the same octagonal vat grown to its size, built here from the art's own painted cubes (Vessel, `grow`).
Worked in each cube's unrotated frame about the vat's middle: the plinth, floor and crown discs grow outward; the ring
sides (glass panes, lips, strap bands) move out and lengthen by their own side-to-radius share, so the octagon closes as
the art's does; ribs, rivets, spurs, the feed port and the maker plate move out unchanged; the crown vein lengthens at
its rim end. A vessel two high grows the column (glass, ribs, vein) a layer taller, lifts the crown and the top lips,
and repeats the bands, rivets and vein knots on each layer. Every lengthened face keeps its painted ends and repeats its
middle texels (`blockbench_art.stretch`), so the vessel keeps the art's look at one texel per unit. A vessel wider than
one vat is drawn a little inside its blocks (INSET) so its spurs and port stay within the model limits. One vat of each
layer carries that layer's slice of the vessel (the middle vat of a vessel three across, the corner vat otherwise: a
block model reaches a block past its own on every side, enough for three across); the others draw nothing. The
blockstate reads each vat's `part` (VatPart): `single` for a lone vat, `hidden`, or the size and layer it carries.

SpecimenVatBlock.FLOOR (3.3 px) is the art's floor top, and MenagerieRules' clear width and height are the column's.

Emits the lone vat's body, glass and item models and its atlas (textures/block/specimen_vat.png), the joined vessels'
slice models over the same atlas, and the blockstate. `stationArtReviewClient` and `menagerieReviewClient` show the
vessels in game. Python 3 + Pillow.
"""
import copy

import blockbench_art as art
import station_kit as kit

NAME = 'specimen_vat'
PROJECT = art.ART / 'stations' / NAME / (NAME + '.bbmodel')
WINDOWS = 'Fired vivianite windows'

PLINTH_TOP, STEP_TOP = 2.0, 3.2
GLASS_RADIUS, GLASS_THICK = 6.6, .35
GLASS_BOTTOM, GLASS_TOP = STEP_TOP, 27.4
CROWN_BOTTOM, CROWN_TOP = GLASS_TOP, 30.0

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.5, 0], 'scale': [.38, .38, .38]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.2, .2, .2]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, -4, 0], 'scale': [.38, .38, .38]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 10, 0], 'scale': [.5, .5, .5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.25, .25, .25]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.25, .25, .25]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -2, 0], 'scale': [.25, .25, .25]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -2, 0], 'scale': [.25, .25, .25]},
}


class Vessel:
    """A vat's outline: `width` vats across and `layers` high. A lone vat is Vessel(1, 1); its radii are the ones above,
    and a wider vessel keeps every part's distance from the vessel's edge (less INSET)."""

    def __init__(self, width=1, layers=1):
        self.width, self.layers = width, layers
        self.half = 8.0 * width
        self.centre = (self.half, self.half)
        self.c3 = (self.half, 0, self.half)
        self.inset = INSET if width > 1 else 0.0
        self.top = 32.0 * (layers - 1)

    def r(self, radius):
        """A lone vat's radius, moved out with the vessel's edge."""
        return self.half - (8.0 - radius) - self.inset


# How far inside its blocks a vessel wider than one vat is drawn, so the spurs and port stay in the model limits.
INSET = .95
# A centred piece at least this wide (its apothem, in px) is one of the vat's discs and grows with the vessel; the
# valve's smaller discs keep their size.
DISC = 5.0
# A ring side lengthens only when it is at least this wide for its distance out (the octagon's sides are about .41);
# the maker plate (.26) and the feed port stay their size.
SIDE = .3


def grow(cube, v):
    """The lone vat's painted cube as part of vessel `v`: grown in its own unrotated frame about the vat's middle,
    then moved to the vessel's middle, then (two high) lifted or lengthened by layer. Returns a list of cubes."""
    delta = v.half - 8.0 - v.inset
    cubes = [copy.deepcopy(cube)]
    lo, hi = list(cube['from']), list(cube['to'])
    off = [(lo[i] + hi[i]) / 2 - 8.0 for i in (0, 1, 2)]
    half = [(hi[i] - lo[i]) / 2 for i in (0, 1, 2)]
    span = {}
    if abs(off[0]) < .5 and abs(off[2]) < .5:
        apothem = max(half[0], half[2])
        if apothem >= DISC:
            for i in (0, 2):
                h = half[i] * (apothem + delta) / apothem
                span[i] = (8.0 - h, 8.0 + h)
    else:
        r = 0 if abs(off[0]) > abs(off[2]) else 2
        t = 2 - r
        sign = 1 if off[r] > 0 else -1
        inner, outer = (lo[r], hi[r]) if sign > 0 else (hi[r], lo[r])
        if abs(inner - 8.0) < 3.0 and abs(outer - 8.0) > 6.0:
            # The crown vein: from the valve out to the rim, so only its rim end moves.
            span[r] = (lo[r], hi[r] + delta) if sign > 0 else (lo[r] - delta, hi[r])
        else:
            span[r] = (lo[r] + sign * delta, hi[r] + sign * delta)
        if half[t] / abs(off[r]) > SIDE:
            g = half[t] * delta / abs(off[r])
            span[t] = (lo[t] - g, hi[t] + g)
    for axis, (a, b) in span.items():
        cubes = [piece for c in cubes for piece in grown(c, axis, a, b)]
    shift = v.half - 8.0
    for c in cubes:
        for i in (0, 2):
            c['from'][i] += shift
            c['to'][i] += shift
        c['origin'] = [c['origin'][0] + shift, c['origin'][1], c['origin'][2] + shift]
    if v.layers == 1:
        return cubes
    lift = 32.0 * (v.layers - 1)
    out = []
    for c in cubes:
        y0, y1 = c['from'][1], c['to'][1]
        if y0 < GLASS_BOTTOM + 1.3 and y1 > GLASS_TOP - 1.3:
            out += art.stretch(c, 1, y0, y1 + lift)
        elif y0 >= GLASS_TOP - 1.3:
            out.append(lifted(c, lift))
        elif y0 > GLASS_BOTTOM + 1.3:
            out += [c, lifted(c, lift)]
        else:
            out.append(c)
    return out


def grown(cube, axis, a, b):
    """`cube` moved or lengthened to a..b along `axis`: a plain move keeps every UV, a longer run repeats texels."""
    length = cube['to'][axis] - cube['from'][axis]
    if abs((b - a) - length) < 1e-6:
        c = copy.deepcopy(cube)
        c['from'][axis], c['to'][axis] = a, b
        return [c]
    return art.stretch(cube, axis, a, b)


def lifted(cube, dy):
    c = copy.deepcopy(cube)
    c['from'][1] += dy
    c['to'][1] += dy
    c['origin'] = [c['origin'][0], c['origin'][1] + dy, c['origin'][2]]
    return c


# -- Joined vessels --

# Every vessel of more than one vat: (width, layers). A vessel one across and one high is a lone vat.
VESSELS = [(width, layers) for width in (1, 2, 3) for layers in (1, 2) if (width, layers) != (1, 1)]


def part_name(width, layers, layer):
    """The VatPart a vessel's carrying vat shows: w2_only, w3_bottom, w1_top..."""
    role = 'only' if layers == 1 else ('bottom', 'top')[layer]
    return 'w%d_%s' % (width, role)


def carrier(width):
    """Which vat of a layer carries the layer's slice, from the vessel's corner: the middle of three, else the corner."""
    return 1 if width == 3 else 0


def layer_slice(cubes, layer, offset):
    """The vessel's cubes in one layer, cut at the layer's floor and ceiling (the cut ends draw no face) and placed in
    the carrying vat's block: returns (cubes, offset) for blockbench_art.block_model."""
    low = 32.0 * layer
    out = [c for c in (art.crop(cube, 1, low, low + 32.0) for cube in cubes) if c is not None]
    return out, (16.0 * offset, low, 16.0 * offset)


def blockstate():
    """Lower half: a lone vat's cutout body and translucent glass, turned by facing, or the slice of a joined vessel
    its vat carries. Upper half, and a joined vat carrying nothing: nothing of their own."""
    parts = []
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for model in (NAME, NAME + '_glass'):
            apply = {'model': 'hemomancy:block/' + model}
            if angle:
                apply['y'] = angle
            parts.append({'apply': apply, 'when': {'facing': facing, 'half': 'lower', 'part': 'single'}})
    for width, layers in VESSELS:
        for layer in range(layers):
            part = part_name(width, layers, layer)
            for model in (NAME + '_' + part, NAME + '_' + part + '_glass'):
                parts.append({'apply': {'model': 'hemomancy:block/' + model}, 'when': {'half': 'lower', 'part': part}})
    parts.append({'apply': {'model': 'hemomancy:block/' + NAME + '_upper'}, 'when': {'half': 'upper'}})
    return {'multipart': parts}


def check_alignment(project):
    """Fail when the art's lone vat no longer matches the measurements the joined vessels and the Java use."""
    def top(group, prefix):
        return max(c['to'][1] for c in project.elements(include=[group], names=lambda n: n.startswith(prefix)))
    plinth = 'Venous stone footing and lacquered iron plinth'
    found = {
        'plinth top': (top(plinth, 'Plinth 0'), PLINTH_TOP),
        'step top': (top(plinth, 'Plinth step'), STEP_TOP),
        'floor top (SpecimenVatBlock.FLOOR)': (top(plinth, 'Floor 01'), STEP_TOP + .1),
        'glass top': (top(WINDOWS, 'Glass'), GLASS_TOP),
        'crown top': (top('Stepped iron crown, bone spurs and valve', 'Crown step'), CROWN_TOP),
    }
    for what, (art_value, ours) in found.items():
        assert abs(art_value - ours) < 1e-3, f'{what}: the art has {art_value}, the vessels use {ours}'
    west = min(c['from'][0] for c in project.elements(include=[WINDOWS]) if not any(c.get('rotation', [0, 0, 0])))
    assert abs(8.0 - west - GLASS_RADIUS) < 1e-3, f'glass radius moved: the west pane starts at {west}'


def export():
    project = art.Project.load(PROJECT)
    check_alignment(project)
    texture = art.copy_atlas(project, NAME)
    art.block_model(NAME, project.elements(exclude=[WINDOWS]), project, texture, render_type='minecraft:cutout')
    art.block_model(NAME + '_glass', project.elements(include=[WINDOWS]), project, texture,
                    render_type='minecraft:translucent')
    art.block_model(NAME, project.elements(), project, texture, render_type='minecraft:translucent', display=DISPLAY,
                    folder='item')
    kit.write_json(kit.MODELS / (NAME + '_upper.json'), {'textures': {'particle': texture}, 'elements': []})
    for width, layers in VESSELS:
        vessel = Vessel(width, layers)
        solid = [p for c in project.elements(exclude=[WINDOWS]) for p in grow(c, vessel)]
        glass = [p for c in project.elements(include=[WINDOWS]) for p in grow(c, vessel)]
        for layer in range(layers):
            part = NAME + '_' + part_name(width, layers, layer)
            cubes, offset = layer_slice(solid, layer, carrier(width))
            art.block_model(part, cubes, project, texture, offset=offset, render_type='minecraft:cutout')
            cubes, offset = layer_slice(glass, layer, carrier(width))
            art.block_model(part + '_glass', cubes, project, texture, offset=offset,
                            render_type='minecraft:translucent')
    kit.write_json(kit.ASSETS / 'blockstates' / (NAME + '.json'), blockstate(), indent=2)
    return project


if __name__ == '__main__':
    project = export()
    print('Exported Specimen Vat: %d art cubes and %d joined vessel slices' % (len(project.elements()),
                                                                              sum(l for _, l in VESSELS)))
