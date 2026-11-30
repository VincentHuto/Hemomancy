"""Export the Clairaudiograph from the owner's painted art: docs/art/stations/clairaudiograph/.

A cylinder phonograph-lathe married to a clinical blood sampler, in Harbinger materials only (blood-wood, hematic
iron, bone, Crimson Lacquer; no copper, brass, bronze or silver). The art project is the source; this script reads
it through blockbench_art and writes:

- block/clairaudiograph: a `neoforge:composite` of the cutout body and the translucent sampler glass (the glass is
  the one part of the atlas painted half-clear, so it gets its own child and render type);
- block/clairaudiograph_stylus: the carving carriage (group "Carving carriage and bone needle") at the block pixels
  where it rests; ClairaudiographRenderer slides it along +x by STYLUS_TRAVEL while carving;
- block/clairaudiograph_feed: the blood bolus that runs down the feed line, centred on its own origin and painted
  with the feed line's own blood texels;
- item/clairaudiograph: body, carriage and glass;
- textures/block/clairaudiograph.png: the atlas, unchanged.

"Loaded blood vial" and "Mounted wax cylinder" are references for the renderer's live sample and cylinder, never
baked. Coordinates are block pixels of the north-facing state, the front (player side) at z = 0.
ClairaudiographRenderer reads the anchors below; `check_anchors` fails the export if the art moves under them.
`--preview` writes a textured turnaround to build/model-previews/clairaudiograph.png.

`noise`, `clamp` and `render` stay here because many other generators import them.
"""
import argparse
import hashlib
import math

import numpy as np
from PIL import Image, ImageDraw

import blockbench_art as bb

ROOT = bb.ROOT
ASSETS = bb.ASSETS
ART = bb.ART / 'stations/clairaudiograph/clairaudiograph.bbmodel'
NAME = 'clairaudiograph'

BODY = ('Footed bloodwood instrument case', 'Mandrel, gantry and crank', 'Crimson listening horn',
        'Blood sampler, plunger and feed', 'Cylinder case')
SAMPLER = 'Blood sampler, plunger and feed'
GANTRY = 'Mandrel, gantry and crank'
GLASS = 'Sampler glass'
STYLUS = 'Carving carriage and bone needle'
VIAL_REF = 'Loaded blood vial'
CYLINDER_REF = 'Mounted wax cylinder'

# Renderer anchors (block pixels). Mirror these in ClairaudiographRenderer; check_anchors holds them to the art.
CYLINDER = (8, 7.25, 5.5)            # "Mounted wax cylinder" origin: the axis the cylinder spins about (+x)
STYLUS_REST_X, STYLUS_TRAVEL = 4, 8  # "Carving carriage and bone needle" origin x, and how far it walks
SAMPLE = (3.25, 10.25, 11.75)        # "Loaded blood vial" origin: where the sample hangs on the lancet
FEED = ((1, 7.875, 10.5), (1, 7.875, 6.25))  # "Feed line" axis, from the sampler to the left bearing


def noise(*values):
    digest = hashlib.blake2s(repr(values).encode(), digest_size=2).digest()
    return int.from_bytes(digest, 'big') / 65535


def clamp(rgb, shift=0):
    return tuple(max(0, min(255, int(c + shift))) for c in rgb)


def cube(project, group, name):
    return next(c for c in project.elements([group]) if c['name'] == name)


def check_anchors(project):
    assert tuple(project.pivot(CYLINDER_REF)) == CYLINDER, project.pivot(CYLINDER_REF)
    assert tuple(project.pivot(VIAL_REF)) == SAMPLE, project.pivot(VIAL_REF)
    assert project.pivot(STYLUS)[0] == STYLUS_REST_X, project.pivot(STYLUS)
    line = cube(project, SAMPLER, 'Feed line')
    centre = [(a + b) / 2 for a, b in zip(line['from'], line['to'])]
    assert (centre[0], centre[1], line['to'][2], line['from'][2]) == (*FEED[0], FEED[1][2]), line
    # At full travel the carriage stays clear of the right rail cap and its needle stays on the wax.
    carriage = project.elements([STYLUS])
    assert max(c['to'][0] for c in carriage) + STYLUS_TRAVEL < cube(project, GANTRY, 'Right rail cap')['from'][0]
    wax = project.elements([CYLINDER_REF], names=lambda n: n.startswith('Beeswax'))
    needle = cube(project, STYLUS, 'Needle')
    assert max(c['to'][0] for c in wax) >= needle['to'][0] + STYLUS_TRAVEL


def bolus(project):
    """A 0.75 px blood bolus about its own origin, every face on the feed line's end texels."""
    u, v = cube(project, SAMPLER, 'Feed line')['faces']['north']['uv'][:2]
    face = {'texture': 0, 'uv': [u, v, u + .75, v + .75]}
    return {'name': 'Blood bolus', 'from': [-.375] * 3, 'to': [.375] * 3, 'origin': [0, 0, 0],
            'faces': {side: dict(face) for side in bb.SIDES}}


def child(cubes, project, texture, render_type):
    assert all(bb.vanilla_legal(c) for c in cubes), 'Clairaudiograph art left the vanilla model limits'
    model = bb.json_model(cubes, project.size, texture, render_type)
    model.pop('parent')
    return model


def composite(children, particle):
    return {'parent': 'minecraft:block/block', 'loader': 'neoforge:composite', 'ambientocclusion': False,
            'textures': {'particle': particle}, 'children': children}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    args = parser.parse_args()
    project = bb.Project.load(ART)
    check_anchors(project)
    texture = bb.copy_atlas(project, NAME)
    particle = 'hemomancy:block/hematic_iron_block'
    body = project.elements(list(BODY))
    glass = project.elements([GLASS])
    stylus = project.elements([STYLUS])
    bb.write_json(bb.MODELS / 'block' / f'{NAME}.json', composite({
        'body': child(body, project, texture, 'minecraft:cutout'),
        'glass': child(glass, project, texture, 'minecraft:translucent')}, particle))
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', composite({
        'body': child(body + stylus, project, texture, 'minecraft:cutout'),
        'glass': child(glass, project, texture, 'minecraft:translucent')}, particle))
    for name, cubes in ((f'{NAME}_stylus', stylus), (f'{NAME}_feed', [bolus(project)])):
        bb.block_model(name, cubes, project, texture)
    print(f'Exported Clairaudiograph: {len(body)} body cubes, {len(glass)} glass, {len(stylus)} stylus cubes, '
          f'{project.size[0]}x{project.size[1]} atlas')
    if args.preview:
        preview(project, body + glass + stylus)


# --- preview ------------------------------------------------------------------------------

def render(model, textures, yaw, pitch=32, size=360, scale=15):
    canvas = np.zeros((size, size, 4), dtype=float)
    canvas[:] = [30, 24, 28, 255]
    depth = np.full((size, size), -np.inf)
    a, p = math.radians(yaw), math.radians(pitch)
    eye = np.array([math.sin(a) * math.cos(p), math.sin(p), -math.cos(a) * math.cos(p)])
    right = np.cross([0, 1, 0], eye); right /= np.linalg.norm(right)
    up = np.cross(eye, right)
    faces_idx = {'north': [0, 1, 3, 2], 'south': [5, 4, 6, 7], 'west': [4, 0, 2, 6],
                 'east': [1, 5, 7, 3], 'up': [2, 3, 7, 6], 'down': [4, 5, 1, 0]}
    shades = {'north': .8, 'south': .8, 'west': .6, 'east': .6, 'up': 1, 'down': .5}
    for e in model:
        lo, hi = e['from'], e['to']
        pts = np.array([[x, y, z] for z in (lo[2], hi[2]) for y in (lo[1], hi[1]) for x in (lo[0], hi[0])], dtype=float)
        if 'rotation' in e:
            rot = e['rotation']; origin = np.array(rot['origin'])
            ax = [(1, 2), (2, 0), (0, 1)]['xyz'.index(rot['axis'])]
            ang = math.radians(rot['angle'])
            pts -= origin
            v, w = pts[:, ax[0]].copy(), pts[:, ax[1]].copy()
            pts[:, ax[0]] = v * math.cos(ang) - w * math.sin(ang)
            pts[:, ax[1]] = v * math.sin(ang) + w * math.cos(ang)
            pts += origin
        c = pts - [8, 8, 8]
        proj = np.stack([size / 2 + c @ right * scale, size / 2 - c @ up * scale, c @ eye], axis=1)
        for face, f in e['faces'].items():
            q = proj[faces_idx[face]]
            tex = textures[f['texture'][1:]]
            u0, v0, u1, v1 = f['uv']
            uv = np.array([[u0, v1], [u1, v1], [u1, v0], [u0, v0]]) / 16
            for ids in ([0, 1, 2], [0, 2, 3]):
                t, tuv = q[ids], uv[ids]
                xmin, ymin = np.maximum(np.floor(t[:, :2].min(0)).astype(int), 0)
                xmax, ymax = np.minimum(np.ceil(t[:, :2].max(0)).astype(int), size - 1)
                if xmax < xmin or ymax < ymin:
                    continue
                xx, yy = np.meshgrid(np.arange(xmin, xmax + 1) + .5, np.arange(ymin, ymax + 1) + .5)
                den = (t[1, 1] - t[2, 1]) * (t[0, 0] - t[2, 0]) + (t[2, 0] - t[1, 0]) * (t[0, 1] - t[2, 1])
                if abs(den) < 1e-8:
                    continue
                b0 = ((t[1, 1] - t[2, 1]) * (xx - t[2, 0]) + (t[2, 0] - t[1, 0]) * (yy - t[2, 1])) / den
                b1 = ((t[2, 1] - t[0, 1]) * (xx - t[2, 0]) + (t[0, 0] - t[2, 0]) * (yy - t[2, 1])) / den
                b2 = 1 - b0 - b1
                z = b0 * t[0, 2] + b1 * t[1, 2] + b2 * t[2, 2]
                u = b0 * tuv[0, 0] + b1 * tuv[1, 0] + b2 * tuv[2, 0]
                v = b0 * tuv[0, 1] + b1 * tuv[1, 1] + b2 * tuv[2, 1]
                px = tex[np.clip((v * tex.shape[0]).astype(int), 0, tex.shape[0] - 1),
                         np.clip((u * tex.shape[1]).astype(int), 0, tex.shape[1] - 1)].astype(float)
                region = np.s_[ymin:ymax + 1, xmin:xmax + 1]
                eps = 1e-6
                mask = (b0 >= -eps) & (b1 >= -eps) & (b2 >= -eps) & (z > depth[region]) & (px[:, :, 3] > 0)
                px[:, :, :3] *= shades[face]
                canvas[region][mask] = px[mask]
                depth[region][mask] = z[mask]
    return Image.fromarray(canvas.astype('uint8'), 'RGBA')


def preview(project, cubes):
    """The exported geometry with the art's own vial and the real mounted-cylinder mesh."""
    from cylinders import geometry

    cylinder = geometry('wax_cylinder')
    for element in cylinder:
        for corner in ('from', 'to'):
            element[corner] = [p + center - 8 for p, center in zip(element[corner], CYLINDER)]
    model = bb.json_model(cubes + project.elements([VIAL_REF]), project.size, '#atlas')['elements'] + cylinder
    textures = {'atlas': np.array(project.atlas),
                'skin': np.array(Image.open(ASSETS / 'textures/item/wax_cylinder_recorded.png').convert('RGBA'))}
    views = [(0, 25), (35, 30), (-40, 30), (90, 15), (180, 30), (140, 35), (-120, 30), (20, 70)]
    tiles = [render(model, textures, yaw, pitch) for yaw, pitch in views]
    sheet = Image.new('RGBA', (360 * 4, 360 * 2 + 30), (30, 24, 28, 255))
    for i, t in enumerate(tiles):
        sheet.paste(t, (360 * (i % 4), 30 + 360 * (i // 4)))
    ImageDraw.Draw(sheet).text((10, 8), 'Clairaudiograph - painted art, art vial and the real mounted cylinder',
                               fill=(220, 200, 200))
    out = ROOT / 'build/model-previews/clairaudiograph.png'
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert('RGB').save(out)
    print(out)


if __name__ == '__main__':
    main()
