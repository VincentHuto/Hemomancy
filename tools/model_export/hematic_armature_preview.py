"""Z-buffered textured previews of the Hematic Armature art that hematic_armature.py exports.

Renders each stage's Blockbench project (docs/art/stations/hematic_armature/) from the subject's front and from
behind, with the reservoirs part-filled the way the renderer stretches its fluid parts and the banners mid-sway about
their hinges, so pivots, fluid floors and the footprint can be checked without launching the client. Rasterising is
shared with resonant_forge_preview; glass is blended over the opaque pass.
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFont

import hematic_armature as armature
import resonant_forge_preview as raster

OUT = armature.ROOT / 'build/hematic_armature_preview.png'


def fluid(floor, depth, fill):
    """Mirror of the renderer: stretch a unit-height fluid part from its floor to the fill level."""
    floor = np.array(floor, float)
    return lambda p, n: ((p - floor) * [1, depth * fill, 1] + floor, n)


def render(stages=(('Base', 0), ('Consecrated', 1), ('Monolithic', 2)),
           views=(('subject front', 200, 22), ('behind', 20, 18)), out=OUT, scale=5.0, fill=.6, sway=4.):
    panel_w, panel_h = int(100 * scale), int(100 * scale)
    canvas = raster.Canvas(panel_w * len(stages), panel_h * len(views))
    centre = np.array([8, 38, 0])
    identity = lambda p, n: (p, n)
    projects = {name: armature.project(name) for name in armature.STAGES}
    a = armature.anchors(projects)
    radius, bottom, top = a['vial']
    hx, hz, _, h_bottom, h_top = a['heart']
    names = {t: name for name, t in armature.STAGES.items()}
    for row, (_, yaw, pitch) in enumerate(views):
        cam = raster.camera(yaw, pitch)
        for col, (_, t) in enumerate(stages):
            p = projects[names[t]]
            tex = raster.atlas_texture(p)
            origin = (col * panel_w + panel_w / 2 - centre @ cam[0] * scale,
                      row * panel_h + panel_h / 2 + centre @ cam[1] * scale)
            draws = [(armature.static_cubes(p), identity)]
            for k, x in enumerate(a['vial_x']):
                part = 'vial_blood' if k == 0 else 'vial_blood_east'
                _, cubes, floor = armature.part_cubes(projects, part)
                draws.append((cubes, fluid(floor, top - bottom, fill)))
            if t == 2:
                _, cubes, floor = armature.part_cubes(projects, 'heart_blood')
                draws.append((cubes, fluid(floor, h_top - h_bottom, fill)))
                draws.append((armature.part_cubes(projects, 'heart_glass')[1], identity))
            if t:
                xs, (py, pz) = a['banners']
                for k, group in enumerate(armature.BANNERS):
                    swing = raster.pivot('z', sway if k == 0 else -sway, (xs[k], py, pz))
                    draws.append((p.elements(include=[group]), swing))
            for glass in (False, True):
                for cubes, transform in draws:
                    raster.draw_cubes(canvas, cubes, p.size, tex, transform, cam, origin, scale, glass)
    image = Image.fromarray((np.clip(canvas.color, 0, 1) * 255).astype(np.uint8))
    text = ImageDraw.Draw(image)
    try:
        font = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 22)
    except OSError:
        font = ImageFont.load_default()
    for row, (view, _, _) in enumerate(views):
        for col, (title, _) in enumerate(stages):
            text.text((col * panel_w + 14, row * panel_h + 10), '%s - %s' % (title, view), font=font, fill='#efddd5')
    out.parent.mkdir(exist_ok=True)
    image.convert('RGB').save(out)
    return out


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument('--stage', type=int)
    parser.add_argument('--yaw', type=float, default=200)
    parser.add_argument('--pitch', type=float, default=22)
    parser.add_argument('--scale', type=float, default=5)
    parser.add_argument('--out')
    a = parser.parse_args()
    if a.stage is None:
        print(render())
    else:
        names = ['Base', 'Consecrated', 'Monolithic']
        print(render(((names[a.stage], a.stage),), (('view', a.yaw, a.pitch),),
                     armature.ROOT / (a.out or 'build/hematic_armature_detail.png'), a.scale))
