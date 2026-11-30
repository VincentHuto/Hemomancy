"""Z-buffered textured previews of the Resonant Forge art that resonant_forge.py exports.

Renders each stage's Blockbench project (docs/art/stations/resonant_forge/) from the worker's side
and from behind, with the moving groups posed about the renderer's pivots, so pivots and linkage
travel can be checked without launching the client.

It is also the shared rasteriser other previews import as `raster` (Canvas, face_quads, raster,
camera, pivot, translate, rotation, texture); `draw_cubes` draws Blockbench art cubes over an atlas.
Vanilla textures are read from the NeoForge client-extra resources jar in build/moddev.
"""
from pathlib import Path
import io
import json
import math
import zipfile

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import resonant_forge as forge

ROOT = forge.ROOT
OUT = ROOT / 'build/resonant_forge_preview.png'
SCALE = 7.0
_textures = {}


def vanilla_jar():
    jars = sorted((ROOT / 'build/moddev/artifacts').glob('neoforge-*-client-extra-aka-minecraft-resources.jar'))
    return zipfile.ZipFile(jars[-1]) if jars else None


_jar = vanilla_jar()


def texture(location):
    if location not in _textures:
        ns, path = location.split(':')
        image = None
        file = ROOT / 'src/main/resources/assets' / ns / 'textures' / (path + '.png')
        if file.exists():
            image = Image.open(file)
        elif _jar is not None:
            try:
                image = Image.open(io.BytesIO(_jar.read('assets/%s/textures/%s.png' % (ns, path))))
            except KeyError:
                image = None
        if image is None:
            image = Image.new('RGBA', (16, 16), (255, 0, 255, 255))
        image = image.convert('RGBA')
        image = image.crop((0, 0, image.width, min(image.width, image.height)))
        _textures[location] = np.asarray(image).astype(np.float32) / 255
    return _textures[location]


def rotation(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


# Face corners in Minecraft order: (u0,v0) (u1,v0) (u1,v1) (u0,v1); normal.
def face_quads(a, b):
    x0, y0, z0 = a
    x1, y1, z1 = b
    return {
        'north': ([(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], (0, 0, -1)),
        'south': ([(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], (0, 0, 1)),
        'west': ([(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], (-1, 0, 0)),
        'east': ([(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], (1, 0, 0)),
        'up': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0)),
        'down': ([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)], (0, -1, 0)),
    }


class Canvas:
    def __init__(self, w, h):
        self.color = np.zeros((h, w, 3), np.float32)
        self.color[:] = np.array([32, 32, 39]) / 255
        self.depth = np.full((h, w), np.inf, np.float32)
        self.w, self.h = w, h


def atlas_texture(project):
    """The project's atlas as the float RGBA array `raster` samples."""
    return np.asarray(project.atlas.convert('RGBA')).astype(np.float32) / 255


def cube_faces(cube, size):
    """Each textured face of a Blockbench cube as (corners, uvs, normal) in model pixels and 0..16 texture units.

    Corners and UVs follow blockbench_art's OBJ writer, so the preview reads the art the way the game will.
    """
    import blockbench_art as ba
    verts = [np.array(v) * 16 for v in ba._cube_vertices(cube, (0, 0, 0))]
    centre = sum(verts) / 8
    w, h = size
    for side in ba.SIDES:
        face = cube['faces'].get(side)
        if not face or face.get('texture') is None:
            continue
        u0, v0, u1, v1 = face['uv']
        uvs = [(u0, v1), (u1, v1), (u1, v0), (u0, v0)]
        turns = int(face.get('rotation', 0) or 0) // 90
        uvs = uvs[-turns:] + uvs[:-turns] if turns else uvs
        pts = np.array([verts[c] for c in ba.CORNERS[side]])
        normal = pts.mean(axis=0) - centre
        length = np.linalg.norm(normal)
        if length < 1e-9:
            continue
        yield pts, np.array([(u * 16 / w, v * 16 / h) for u, v in uvs]), normal / length


def draw_cubes(canvas, cubes, size, tex, transform, camera, origin, scale=None, glass=None):
    """Draw Blockbench cubes over an atlas. `glass` None draws every texel; True/False keeps only faces whose
    texels are (or are not) translucent, so translucent faces can be blended after the opaque pass."""
    scale = SCALE if scale is None else scale
    right, up, view = camera
    light = np.array([.35, 1, .6]); light /= np.linalg.norm(light)
    th, tw = tex.shape[:2]
    for cube in cubes:
        for pts, uvs, n in cube_faces(cube, size):
            if glass is not None:
                us = np.clip((uvs[:, 0] / 16 * tw).astype(int), 0, tw - 1)
                vs = np.clip((uvs[:, 1] / 16 * th).astype(int), 0, th - 1)
                patch = tex[vs.min():vs.max() + 1, us.min():us.max() + 1, 3]
                if bool(((patch > .02) & (patch < .98)).any()) != glass:
                    continue
            pts, n = transform(pts, n)
            if n @ view >= 0:
                continue
            shade = .55 + .45 * max(0., n @ light)
            sx = (pts @ right) * scale + origin[0]
            sy = -(pts @ up) * scale + origin[1]
            depth = pts @ view
            for tri in ((0, 1, 2), (0, 2, 3)):
                (blend if glass else raster)(canvas, sx[list(tri)], sy[list(tri)], depth[list(tri)],
                                             uvs[list(tri)], tex, shade)


def blend(c, xs, ys, zs, uvs, tex, shade):
    """Translucent pass: mix texels over what is already nearer-drawn, without writing depth."""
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
    if not inside.any():
        return
    z = l0 * zs[0] + l1 * zs[1] + l2 * zs[2]
    u = l0 * uvs[0, 0] + l1 * uvs[1, 0] + l2 * uvs[2, 0]
    v = l0 * uvs[0, 1] + l1 * uvs[1, 1] + l2 * uvs[2, 1]
    th, tw = tex.shape[:2]
    texel = tex[np.clip((v / 16 * th).astype(int), 0, th - 1), np.clip((u / 16 * tw).astype(int), 0, tw - 1)]
    region = (slice(y0, y1 + 1), slice(x0, x1 + 1))
    ok = inside & (z < c.depth[region])
    a = texel[..., 3:4]
    mixed = c.color[region] * (1 - a) + texel[..., :3] * shade * a
    c.color[region][ok] = mixed[ok]


def raster(c, xs, ys, zs, uvs, tex, shade):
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
    if not inside.any():
        return
    z = l0 * zs[0] + l1 * zs[1] + l2 * zs[2]
    u = l0 * uvs[0, 0] + l1 * uvs[1, 0] + l2 * uvs[2, 0]
    v = l0 * uvs[0, 1] + l1 * uvs[1, 1] + l2 * uvs[2, 1]
    th, tw = tex.shape[:2]
    tu = np.clip((u / 16 * tw).astype(int), 0, tw - 1)
    tv = np.clip((v / 16 * th).astype(int), 0, th - 1)
    texel = tex[tv, tu]
    region = (slice(y0, y1 + 1), slice(x0, x1 + 1))
    ok = inside & (texel[..., 3] > .5) & (z < c.depth[region])
    c.depth[region][ok] = z[ok]
    c.color[region][ok] = texel[..., :3][ok] * shade


def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    view = np.array([-math.sin(y) * math.cos(p), -math.sin(p), -math.cos(y) * math.cos(p)])
    right = np.array([math.cos(y), 0, -math.sin(y)])
    up = np.cross(right, view)
    return right, -up if up[1] < 0 else up, view


def pivot(axis, degrees, centre):
    r = rotation(axis, degrees)
    centre = np.array(centre, float)
    return lambda p, n: ((p - centre) @ r.T + centre, r @ n)


def translate(offset):
    offset = np.array(offset, float)
    return lambda p, n: (p + offset, n)


def about(axis, degrees, centre):
    """A turn about `centre` for cubes drawn in place, as the renderer turns a part about its pivot."""
    return pivot(axis, degrees, centre)


def poses(phase):
    """Mirror of ResonantForgeRenderer while working: part name -> transform, at animation phase 0..1."""
    spin = phase * 360
    crank_angle = (spin * 2) % 360
    lobe = (crank_angle % 180) / 180
    lift = lobe / .8 if lobe < .8 else (1 - lobe) / .2
    helve_angle = -11 * lift
    # Crank pin, pitman and treadle tail as one linkage, solved like the renderer does.
    _, ay, az = forge.HAMMER_AXIS
    _, ty, tz = forge.TREADLE_PIVOT
    pin_y = ay + forge.CRANK_RADIUS * math.cos(math.radians(crank_angle))
    pin_z = az + forge.CRANK_RADIUS * math.sin(math.radians(crank_angle))
    reach, length = tz - az, forge.PITMAN_PIN[1] - ty
    dy, dz = pin_y - ty, pin_z - tz
    span = math.hypot(dy, dz)
    along = (reach * reach - length * length + span * span) / (2 * span)
    across = math.sqrt(max(0., reach * reach - along * along))
    tail_y, tail_z = ty + (along * dy + across * dz) / span, tz + (along * dz - across * dy) / span
    rest_pin = forge.PITMAN_PIN
    rod = about('x', math.degrees(math.atan2(pin_z - tail_z, pin_y - tail_y)), rest_pin)
    shift = translate((0, pin_y - rest_pin[1], pin_z - rest_pin[2]))
    helve = about('x', helve_angle, forge.HELVE_PIVOT)
    # The base spring pole follows the cord on the helve, flexing at the lash and again at the bend.
    cord = (-6.5, 24.75, 22.0)
    rise = ((cord[1] - forge.HELVE_PIVOT[1]) * math.cos(math.radians(helve_angle))
            - (cord[2] - forge.HELVE_PIVOT[2]) * math.sin(math.radians(helve_angle)) - (cord[1] - forge.HELVE_PIVOT[1]))
    flex = -math.degrees(rise / ((cord[2] - forge.SPRING_ANCHOR[2]) + (cord[2] - forge.SPRING_BEND[2])))
    pole = about('x', flex, forge.SPRING_ANCHOR)
    bend = about('x', flex, forge.SPRING_BEND)
    out = {
        'crank': about('x', crank_angle, forge.HAMMER_AXIS),
        'pitman': lambda p, n: shift(*rod(p, n)),
        'treadle': about('x', math.degrees(math.atan2(tail_y - ty, tz - tail_z)), forge.TREADLE_PIVOT),
        'wheel': about('z', -spin, forge.WHEEL_AXIS),
        'stylus': about('x', 0, forge.STYLUS_PIVOT),
        'carriage': translate((forge.CARRIAGE_TRAVEL * (2 * phase - 1), 0, 0)),
        'governor': about('y', spin * 2, forge.GOVERNOR_AXIS),
        'heart': lambda p, n: ((p - forge.HEART_CENTER) * (1 + .06 * lift) + forge.HEART_CENTER, n),
        'spring_pole': pole,
        'spring_tip': lambda p, n: pole(*bend(p, n)),
    }
    for part in ('helve', 'helve_iron', 'head', 'head_iron'):
        out[part] = helve
    return out


def render(stages=(('Base', 0), ('Precision', 1), ('Masterwork', 2)),
           views=(('worker side', 35, 28), ('behind', 215, 24)), out=OUT, scale=7.0, phase=.1):
    global SCALE
    SCALE = scale
    panel_w, panel_h = int(80 * scale), int(67 * scale)
    canvas = Canvas(panel_w * len(stages), panel_h * len(views))
    centre = np.array([8, 12, 16])
    identity = lambda p, n: (p, n)
    names = {t: name for name, t in forge.STAGES.items()}
    for row, (_, yaw, pitch) in enumerate(views):
        cam = camera(yaw, pitch)
        for col, (_, t) in enumerate(stages):
            project = forge.project(names[t])
            tex = atlas_texture(project)
            origin = (col * panel_w + panel_w / 2 - centre @ cam[0] * SCALE,
                      row * panel_h + panel_h / 2 + 30 + centre @ cam[1] * SCALE)
            draw_cubes(canvas, forge.body(project, t), project.size, tex, identity, cam, origin)
            pose = poses(phase)
            for part in forge.stage_parts(t):
                group = forge.PARTS[part][0]
                draw_cubes(canvas, project.elements(include=[group]), project.size, tex, pose[part], cam, origin)
            # The cylinder and quench references stand in for what the renderer draws live.
            draw_cubes(canvas, project.elements(include=list(forge.REFERENCES)), project.size, tex, identity, cam,
                       origin)
    image = Image.fromarray((np.clip(canvas.color, 0, 1) * 255).astype(np.uint8))
    draw = ImageDraw.Draw(image)
    try:
        font = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 22)
    except OSError:
        font = ImageFont.load_default()
    for row, (view, _, _) in enumerate(views):
        for col, (title, _) in enumerate(stages):
            draw.text((col * panel_w + 14, row * panel_h + 10), '%s - %s' % (title, view), font=font, fill='#efddd5')
    image = image.convert('RGB')
    out.parent.mkdir(exist_ok=True)
    image.save(out)
    return out


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument('--stage', type=int)
    parser.add_argument('--yaw', type=float, default=35)
    parser.add_argument('--pitch', type=float, default=28)
    parser.add_argument('--scale', type=float, default=7)
    parser.add_argument('--phase', type=float, default=.1)
    parser.add_argument('--out')
    a = parser.parse_args()
    if a.stage is None:
        print(render())
    else:
        names = ['Base', 'Precision', 'Masterwork']
        print(render(((names[a.stage], a.stage),), (('view', a.yaw, a.pitch),),
                     Path(a.out) if a.out else ROOT / 'build/resonant_forge_detail.png', a.scale, a.phase))
