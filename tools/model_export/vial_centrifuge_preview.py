"""Z-buffered textured previews of the Vial Centrifuge models vial_centrifuge.py exports from the painted art.

Renders each stage from the operator's side and from behind with the rotor mid-spin, buckets swung out and vials
loaded, so pivots and swing clearance can be checked without launching the client. It reads the exported JSON
models over the station atlas, so it shows exactly what the game loads. Rasterising is shared with
resonant_forge_preview; glass (atlas texels under full alpha) is blended over the opaque pass.
`json_elements` and `atlas` are shared with ghastly_alembic_preview.
"""
import json
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import resonant_forge_preview as raster
import vial_centrifuge as centrifuge

OUT = centrifuge.ROOT / 'build/vial_centrifuge_preview.png'
_atlases = {}


def atlas(location):
    """A model texture as a float RGBA array, uncropped (station atlases are wider than tall)."""
    if location not in _atlases:
        ns, path = location.split(':')
        image = Image.open(centrifuge.ASSETS.parent / ns / 'textures' / (path + '.png')).convert('RGBA')
        _atlases[location] = np.asarray(image).astype(np.float32) / 255
    return _atlases[location]


def json_elements(name, lift=0.0):
    """Elements of models/block/<name>.json as (a, b, rot, faces{side: (texture, uv)}) in model pixels."""
    model = json.loads((centrifuge.MODELS / (name + '.json')).read_text(encoding='utf-8'))
    textures = model.get('textures', {})
    out = []
    for e in model.get('elements', []):
        a = [e['from'][0], e['from'][1] + lift, e['from'][2]]
        b = [e['to'][0], e['to'][1] + lift, e['to'][2]]
        rot = None
        if 'rotation' in e:
            r = e['rotation']
            o = r['origin']
            rot = (r['axis'], r['angle'], [o[0], o[1] + lift, o[2]])
        faces = {}
        for side, face in e['faces'].items():
            ref = face['texture'].lstrip('#')
            faces[side] = (textures.get(ref, ref), face['uv'])
        out.append(dict(name=e['name'], a=a, b=b, rot=rot, faces=faces))
    return out


def is_glass(tex, coords):
    """A face reads as glass when the atlas region it shows is mostly see-through but not empty."""
    th, tw = tex.shape[:2]
    u0, v0, u1, v1 = coords
    x0, x1 = sorted((int(u0 / 16 * tw), int(math.ceil(u1 / 16 * tw))))
    y0, y1 = sorted((int(v0 / 16 * th), int(math.ceil(v1 / 16 * th))))
    region = tex[y0:max(y1, y0 + 1), x0:max(x1, x0 + 1), 3]
    return region.size > 0 and 0 < region.mean() < .9


def draw(canvas, elements, transform, cam, origin, scale, glass):
    right, up, view = cam
    light = np.array([.35, 1, .6])
    light /= np.linalg.norm(light)
    for e in elements:
        quads = raster.face_quads(e['a'], e['b'])
        for side, (location, coords) in e['faces'].items():
            tex = atlas(location)
            if is_glass(tex, coords) != glass:
                continue
            pts, normal = quads[side]
            pts, n = np.array(pts, float), np.array(normal, float)
            if e['rot']:
                axis, angle, o = e['rot']
                r = raster.rotation(axis, angle)
                pts = (pts - o) @ r.T + o
                n = r @ n
            pts, n = transform(pts, n)
            if n @ view >= 0:
                continue
            shade = .55 + .45 * max(0., n @ light)
            sx = (pts @ right) * scale + origin[0]
            sy = -(pts @ up) * scale + origin[1]
            depth = pts @ view
            u0, v0, u1, v1 = coords
            uvs = np.array([(u0, v0), (u1, v0), (u1, v1), (u0, v1)], float)
            for tri in ((0, 1, 2), (0, 2, 3)):
                (blend if glass else raster.raster)(canvas, sx[list(tri)], sy[list(tri)], depth[list(tri)],
                                                    uvs[list(tri)], tex, shade)


def blend(c, xs, ys, zs, uvs, tex, shade):
    """Glass pass: alpha-blend in front of what the opaque pass drew, without writing depth."""
    x0, x1 = max(int(math.floor(xs.min())), 0), min(int(math.ceil(xs.max())), c.w - 1)
    y0, y1 = max(int(math.floor(ys.min())), 0), min(int(math.ceil(ys.max())), c.h - 1)
    if x0 > x1 or y0 > y1:
        return
    det = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
    if abs(det) < 1e-9:
        return
    gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
    l0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / det
    l1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / det
    l2 = 1 - l0 - l1
    inside = (l0 >= -1e-4) & (l1 >= -1e-4) & (l2 >= -1e-4)
    z = l0 * zs[0] + l1 * zs[1] + l2 * zs[2]
    u = l0 * uvs[0, 0] + l1 * uvs[1, 0] + l2 * uvs[2, 0]
    v = l0 * uvs[0, 1] + l1 * uvs[1, 1] + l2 * uvs[2, 1]
    th, tw = tex.shape[:2]
    texel = tex[np.clip((v / 16 * th).astype(int), 0, th - 1), np.clip((u / 16 * tw).astype(int), 0, tw - 1)]
    region = (slice(y0, y1 + 1), slice(x0, x1 + 1))
    ok = inside & (z < c.depth[region])
    alpha = texel[..., 3:4]
    c.color[region][ok] = (c.color[region] * (1 - alpha) + texel[..., :3] * shade * alpha)[ok]


def chain(*steps):
    def apply(p, n):
        for step in steps:
            p, n = step(p, n)
        return p, n
    return apply


def stage_parts(t):
    """Animated parts each stage shows (buckets and flyballs are placed separately), as the renderer draws them."""
    if t == 0:
        return ['rotor', 'crank']
    parts = ['rotor_calibrated' if t == 1 else 'rotor_fractionating', 'flywheel', 'needle',
             'governor' if t == 1 else 'governor_crowned']
    return parts + (['spleen'] if t == 2 else [])


def poses(angle, speed):
    """Mirror of VialCentrifugeRenderer at rotor angle `angle` and speed fraction `speed`."""
    centre = (centrifuge.CENTRE[0], 0, centrifuge.CENTRE[1])
    t = min(1., speed / .7)
    swing = centrifuge.MAX_SWING * t * t * (3 - 2 * t)
    y, z = centrifuge.CRANK_AXIS
    spin = raster.pivot('y', angle, centre)
    out = {
        'crank': raster.pivot('x', angle * .25, (0, y, z)),
        'flywheel': raster.pivot('x', angle * .25, (0, y, z)),
        'needle': raster.pivot('z', -120 + 240 * speed, centrifuge.DIAL),
    }
    for part in ('rotor', 'rotor_calibrated', 'rotor_fractionating', 'governor', 'governor_crowned'):
        out[part] = spin
    buckets = [chain(raster.pivot('z', swing, centrifuge.PIVOT), raster.pivot('y', angle + k * 45, centre))
               for k in range(8)]
    lift = centrifuge.MAX_GOVERNOR_LIFT * speed * speed
    flyballs = [chain(raster.pivot('z', lift, centrifuge.HINGE), raster.pivot('y', angle + k * 180, centre))
                for k in range(2)]
    return out, buckets, flyballs


def render(stages=(('Base', 0), ('Calibrated', 1), ('Fractionating', 2)),
           views=(('operator side', 210, 26), ('behind', 30, 22)), out=OUT, scale=14.0, angle=20, speed=.9):
    panel_w, panel_h = int(30 * scale), int(36 * scale)
    canvas = raster.Canvas(panel_w * len(stages), panel_h * len(views))
    centre = np.array([8, 11, 8])
    identity = lambda p, n: (p, n)
    contents = ['vial_blood', 'vial_blood', 'vial_spent', 'vial_hallowed', 'vial_blood', 'vial_blood', 'vial_spent',
                'vial_hallowed']
    _, bottom, top = centrifuge.JAR_FLUID
    fill = .6 * (top - bottom)
    reservoir = lambda p, n: (p * np.array([1, fill, 1]) - np.array([0, bottom * (fill - 1), 0]), n)
    part = lambda name: json_elements('%s_%s' % (centrifuge.PREFIX, name))
    for row, (_, yaw, pitch) in enumerate(views):
        cam = raster.camera(yaw, pitch)
        for col, (_, t) in enumerate(stages):
            origin = (col * panel_w + panel_w / 2 - centre @ cam[0] * scale,
                      row * panel_h + panel_h / 2 + 30 + centre @ cam[1] * scale)
            pose, buckets, flyballs = poses(angle, speed)
            body = json_elements(list(centrifuge.STAGES)[t])
            for glass in (False, True):
                draw(canvas, body, identity, cam, origin, scale, glass)
                draw(canvas, part('reservoir_blood'), reservoir, cam, origin, scale, glass)
                for name in stage_parts(t):
                    draw(canvas, part(name), pose.get(name, identity), cam, origin, scale, glass)
                for k, bucket in enumerate(buckets):
                    for name in ('bucket', 'vial_glass', contents[k]):
                        draw(canvas, part(name), bucket, cam, origin, scale, glass)
                if t:
                    for ball in flyballs:
                        draw(canvas, part('flyball'), ball, cam, origin, scale, glass)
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
    parser.add_argument('--yaw', type=float, default=210)
    parser.add_argument('--pitch', type=float, default=26)
    parser.add_argument('--scale', type=float, default=14)
    parser.add_argument('--angle', type=float, default=20)
    parser.add_argument('--speed', type=float, default=.9)
    parser.add_argument('--out')
    a = parser.parse_args()
    if a.stage is None:
        print(render(angle=a.angle, speed=a.speed))
    else:
        names = ['Base', 'Calibrated', 'Fractionating']
        print(render(((names[a.stage], a.stage),), (('view', a.yaw, a.pitch),),
                     centrifuge.ROOT / (a.out or 'build/vial_centrifuge_detail.png'), a.scale, a.angle, a.speed))
