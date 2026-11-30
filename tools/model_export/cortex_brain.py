'''Generate the cortex brain the scar carve hangs in the void (2026-11-29 scar-carving plan, Task 8).

The brain is voxels two pixels on a side at 16 pixels per block, so every face carries two texels per voxel: the same
texel density as a block. Exposed faces are merged per slice (greedy meshing), each merged face gets its own region of
one atlas, and the atlas is painted from each texel's position in the brain, so colour runs on across faces.

The top of the cerebrum follows the analytic surface ``top(x, z)`` below; ``ScarCarveBrain.top`` in Java mirrors it
so the carve's 8x8 grid floats on the cortex. Keep the two in step.

Writes:
  assets/hemomancy/models/world/scar_carve/cortex_brain.json   (NeoForge OBJ model)
  assets/hemomancy/models/world/scar_carve/cortex_brain.obj/.mtl
  assets/hemomancy/textures/block/scar_carve/cortex_brain.png  (in the block atlas)
  build/cortex-brain/preview.png                                (top and side views for review; not shipped)
'''

import json
import math
from collections import deque
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'src/main/resources/assets/hemomancy'
NAME = 'cortex_brain'
MODEL_DIR = ASSETS / 'models/world/scar_carve'
TEXTURE_PATH = ASSETS / 'textures/block/scar_carve' / f'{NAME}.png'
TEXTURE = f'hemomancy:block/scar_carve/{NAME}'
PREVIEW = ROOT / 'build/cortex-brain/preview.png'

VOXEL = 2  # pixels per voxel edge; one texel per pixel
ATLAS_WIDTH = 256

# The cerebrum, in pixels from the brain's centre. Front (frontal lobe) is -z, the back (cerebellum) +z.
HALF_WIDTH = 26.0     # x
HALF_LENGTH = 32.0    # z
TOP = 20.0            # height of the crown above the centre
BOTTOM = 12.0         # depth of the base below it
P = 2.6               # superellipse exponent across the plan: a flatter top than an ellipsoid
Q = 2.2               # exponent of the vertical profile
FRONT_NARROWING = 0.07


def half_width(z):
    '''The frontal lobes are a little narrower than the occipital ones.'''
    return HALF_WIDTH * (1.0 - FRONT_NARROWING + FRONT_NARROWING * max(-1.0, min(1.0, z / HALF_LENGTH)))


def plan_radius(x, z):
    return (abs(x / half_width(z)) ** P + abs(z / HALF_LENGTH) ** P) ** (1.0 / P)


def top(x, z):
    '''Height of the cerebrum's crown above the centre at (x, z), in pixels; 0 outside the plan. Mirrored in Java.'''
    r = plan_radius(x, z)
    if r >= 1.0:
        return 0.0
    return TOP * (1.0 - r ** Q) ** (1.0 / Q)


def in_cerebrum(x, y, z):
    r = plan_radius(x, z)
    if r >= 1.0:
        return False
    extent = TOP if y >= 0 else BOTTOM
    return r ** Q + abs(y / extent) ** Q <= 1.0


def in_cerebellum(x, y, z):
    # two lobes tucked under the back of the cerebrum
    for side in (-1, 1):
        dx, dy, dz = (x - side * 9.0) / 11.0, (y + 11.0) / 7.5, (z - 22.0) / 10.0
        if dx * dx + dy * dy + dz * dz <= 1.0:
            return True
    return False


def in_stem(x, y, z):
    if y > -4.0 or y < -30.0:
        return False
    t = (-4.0 - y) / 26.0
    cz = 9.0 + 5.0 * t
    radius = 5.5 - 1.5 * t
    return x * x + (z - cz) ** 2 <= radius * radius


# Paths in pixels on an unfolded hemisphere: across the crown, then down the flank.
# Offset the opposite hemisphere along z so the two sets of folds don't line up.
FOLDS = (
    ((6, -27), (11, -23), (19, -23), (25, -18), (31, -16)),
    ((12, -16), (7, -12), (9, -6), (18, -5), (25, -9), (33, -7)),
    ((6, 4), (11, 9), (19, 8), (22, 3), (28, 3), (34, 8)),
    ((9, 19), (15, 16), (21, 17), (23, 22), (29, 24)),
    ((6, 25), (12, 27), (18, 26), (24, 30)),
)

# Main vessel rises from the rear underside and forks over the front shoulder.
VESSELS = (
    (1.75, ((36, 22), (32, 17), (29, 9), (26, 4), (24, -4), (22, -11), (18, -18), (15, -23))),
    (1.25, ((26, 4), (22, 9), (19, 15), (17, 21))),
    (1.15, ((22, -11), (25, -15), (25, -20))),
)


def on_stencil(x, y, z):
    return y >= 0 and abs(x) <= 16 and abs(z) <= 16


def flank(x, y):
    return abs(x) + max(0.0, 12.0 - y) * 0.65


def path_distance(x, z, path):
    nearest = math.inf
    for (ax, az), (bx, bz) in zip(path, path[1:]):
        dx, dz = bx - ax, bz - az
        t = max(0.0, min(1.0, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)))
        nearest = min(nearest, (x - ax - t * dx) ** 2 + (z - az - t * dz) ** 2)
    return math.sqrt(nearest)


def sulcus_field(x, y, z):
    u = flank(x, y)
    v = z + (2.5 * math.sin(u * 0.15) if x < 0 else 0.0)
    return min(path_distance(u, v, path) for path in FOLDS)


def vessel_field(x, y, z):
    u = flank(x, y)
    v = z + (2.0 * math.sin(u * 0.1) if x < 0 else 0.0)
    return min(path_distance(u, v, path) / width for width, path in VESSELS)


def hash_noise(x, y, z):
    h = math.sin(x * 12.9898 + y * 78.233 + z * 37.719) * 43758.5453
    return h - math.floor(h)


# ---------------------------------------------------------------- voxels

XS = range(-27, 28, VOXEL)   # voxel centres 26..26 on even numbers, fissure column centred at 0
YS = range(-31, 22, VOXEL)
ZS = range(-33, 34, VOXEL)


def centre(i, axis):
    return (XS, YS, ZS)[axis][0] + VOXEL * i + VOXEL / 2.0


def build_voxels():
    nx, ny, nz = len(XS), len(YS), len(ZS)
    kind = {}  # (i, j, k) -> 'cortex' | 'cerebellum' | 'stem'
    fissure = set()
    for i in range(nx):
        x = centre(i, 0)
        for j in range(ny):
            y = centre(j, 1)
            for k in range(nz):
                z = centre(k, 2)
                if in_cerebrum(x, y, z):
                    # the longitudinal fissure parts the hemispheres down to near the base
                    if abs(x) < 1.0 and y > -BOTTOM * 0.35:
                        fissure.add((i, j, k))
                        continue
                    kind[(i, j, k)] = 'cortex'
                elif in_cerebellum(x, y, z):
                    kind[(i, j, k)] = 'cerebellum'
                elif in_stem(x, y, z):
                    kind[(i, j, k)] = 'stem'
    # depth below the surface, in voxel steps, by flood from the outside
    depth = {}
    queue = deque()
    for key in kind:
        i, j, k = key
        if any((i + di, j + dj, k + dk) not in kind for di, dj, dk in NEIGHBOURS):
            depth[key] = 1
            queue.append(key)
    while queue:
        key = queue.popleft()
        i, j, k = key
        for di, dj, dk in NEIGHBOURS:
            other = (i + di, j + dj, k + dk)
            if other in kind and other not in depth:
                depth[other] = depth[key] + 1
                queue.append(other)
    grooves = set()
    for key, d in depth.items():
        if d > 2:
            continue
        i, j, k = key
        x, y, z = centre(i, 0), centre(j, 1), centre(k, 2)
        if kind[key] == 'cortex':
            if not on_stencil(x, y, z) and sulcus_field(x, y, z) < 1.45:
                grooves.add(key)
        elif kind[key] == 'cerebellum':
            # fine horizontal folia
            if abs(math.sin(y * 0.85 + 0.4 * math.sin(x * 0.3))) < 0.22 and d == 1:
                grooves.add(key)
    for key in grooves:
        del kind[key]
    return kind, grooves | fissure


NEIGHBOURS = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))

# ---------------------------------------------------------------- faces and greedy merge

# direction -> (normal axis, sign, u axis, v axis)
DIRECTIONS = {
    'east': (0, 1, 2, 1), 'west': (0, -1, 2, 1),
    'up': (1, 1, 0, 2), 'down': (1, -1, 0, 2),
    'south': (2, 1, 0, 1), 'north': (2, -1, 0, 1),
}
NORMALS = {'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0),
           'south': (0, 0, 1), 'north': (0, 0, -1)}


def exposed_faces(kind):
    faces = {name: {} for name in DIRECTIONS}  # name -> slice -> set of (u, v)
    for (i, j, k) in kind:
        index = (i, j, k)
        for name, (axis, sign, ua, va) in DIRECTIONS.items():
            step = [0, 0, 0]
            step[axis] = sign
            if (i + step[0], j + step[1], k + step[2]) in kind:
                continue
            faces[name].setdefault(index[axis], set()).add((index[ua], index[va]))
    return faces


def greedy(cells):
    '''Rectangles (u, v, w, h) covering a set of (u, v) cells.'''
    remaining = set(cells)
    rects = []
    for u, v in sorted(cells, key=lambda c: (c[1], c[0])):
        if (u, v) not in remaining:
            continue
        w = 1
        while (u + w, v) in remaining:
            w += 1
        h = 1
        while all((u + du, v + h) in remaining for du in range(w)):
            h += 1
        for dv in range(h):
            for du in range(w):
                remaining.discard((u + du, v + dv))
        rects.append((u, v, w, h))
    return rects


def pack(rects):
    '''Shelf packing of (w, h) texel rectangles into ATLAS_WIDTH; returns positions and the atlas height.'''
    order = sorted(range(len(rects)), key=lambda n: (-rects[n][1], -rects[n][0]))
    positions = [None] * len(rects)
    x = y = shelf = 0
    for n in order:
        w, h = rects[n]
        if x + w > ATLAS_WIDTH:
            x, y, shelf = 0, y + shelf, 0
        positions[n] = (x, y)
        x += w
        shelf = max(shelf, h)
    height = 1
    while height < y + shelf:
        height *= 2
    return positions, height


# ---------------------------------------------------------------- colour

CORTEX = (166, 103, 116)
CROWN = (170, 114, 126)
CROWN_FOLD = (147, 91, 107)
SULCUS = (110, 56, 77)
RIDGE = (218, 154, 158)
VESSEL = (139, 34, 58)
VESSEL_EDGE = (193, 78, 94)
CEREBELLUM = (143, 81, 96)
STEM = (162, 101, 110)


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def texel_colour(kind, grooves, voxel, x, y, z, outside):
    material = kind[voxel]
    in_groove = outside in grooves
    if material == 'cortex':
        fold = sulcus_field(x, y, z)
        if on_stencil(x, y, z):
            shade = max(0.0, 1.0 - fold / 2.5)
            if in_groove:  # inner face of the longitudinal fissure
                shade = 1.0
            base = mix(CROWN, CROWN_FOLD, shade)
        else:
            base = mix(SULCUS, CORTEX, min(1.0, fold / 3.4))
            if in_groove:
                base = mix(base, SULCUS, 0.55)
            else:
                lip = max(0.0, 1.0 - abs(fold - 3.8) / 1.7)
                catchlight = 0.4 + 0.5 * max(0.0, min(1.0, (y + 8.0) / 24.0))
                base = mix(base, RIDGE, lip * catchlight)
                vessel = vessel_field(x, y, z)
                if vessel < 1.0:
                    base = mix(VESSEL, VESSEL_EDGE, max(0.0, 1.0 - abs(vessel - 0.68) / 0.35))
    elif material == 'cerebellum':
        base = SULCUS if in_groove else CEREBELLUM
    else:
        base = STEM
        # Two dark seams rise from the stem into the underside.
        if abs(abs(x - 1.0) - 2.3 - 0.7 * math.sin(y * 0.25)) < 0.75:
            base = VESSEL

    variation = 5.0 * math.sin(x * 0.21 + y * 0.15 + z * 0.12)
    variation += (hash_noise(x, y, z) - 0.5) * 5.0
    return tuple(max(0, min(255, round(c + variation))) for c in base) + (255,)


# ---------------------------------------------------------------- export


def main():
    kind, grooves = build_voxels()
    faces = exposed_faces(kind)
    quads = []  # (name, slice, u, v, w, h)
    for name, slices in faces.items():
        for s, cells in slices.items():
            for u, v, w, h in greedy(cells):
                quads.append((name, s, u, v, w, h))
    sizes = [(w * VOXEL, h * VOXEL) for _, _, _, _, w, h in quads]
    positions, atlas_height = pack(sizes)
    atlas = Image.new('RGBA', (ATLAS_WIDTH, atlas_height), (0, 0, 0, 0))
    pixels = atlas.load()

    origin = (XS[0], YS[0], ZS[0])  # pixel coordinate of voxel index 0's low corner
    lines = [f'mtllib {NAME}.mtl', f'usemtl {NAME}']
    normal_index = {}
    for n, name in enumerate(DIRECTIONS):
        lines.append('vn {} {} {}'.format(*NORMALS[name]))
        normal_index[name] = n + 1
    texel = 1
    positions_seen, vertex_lines, uv_lines, face_lines = {}, [], [], []
    for (name, s, u, v, w, h), (ax, ay) in zip(quads, positions):
        axis, sign, ua, va = DIRECTIONS[name]
        plane = origin[axis] + VOXEL * (s + (1 if sign > 0 else 0))
        u0, v0 = origin[ua] + VOXEL * u, origin[va] + VOXEL * v
        u1, v1 = u0 + VOXEL * w, v0 + VOXEL * h

        def point(pu, pv):
            p = [0.0, 0.0, 0.0]
            p[axis], p[ua], p[va] = plane, pu, pv
            return p

        corners = [point(u0, v0), point(u1, v0), point(u1, v1), point(u0, v1)]
        # wind counter-clockwise seen from outside
        cross_sign = 1 if (ua, va, axis) in ((0, 1, 2), (1, 2, 0), (2, 0, 1)) else -1
        if cross_sign * sign < 0:
            corners = [corners[0], corners[3], corners[2], corners[1]]
            uvs = [(0, 0), (0, 1), (1, 1), (1, 0)]
        else:
            uvs = [(0, 0), (1, 0), (1, 1), (0, 1)]
        indices = []
        for c in corners:
            key = tuple(c)
            if key not in positions_seen:
                positions_seen[key] = len(vertex_lines) + 1
                vertex_lines.append('v {:.6f} {:.6f} {:.6f}'.format(*(component / 16.0 for component in c)))
            indices.append(positions_seen[key])
        tw, th = w * VOXEL, h * VOXEL
        for fu, fv in uvs:
            # texel v runs down the image from the face's high v edge, so the atlas reads upright
            tu = (ax + fu * tw) / ATLAS_WIDTH
            tv = (ay + (1 - fv) * th) / atlas_height
            uv_lines.append(f'vt {tu:.6f} {1 - tv:.6f}')
        ni = normal_index[name]
        face_lines.append('f ' + ' '.join(f'{indices[c]}/{texel + c}/{ni}' for c in range(4)))
        texel += 4
        # paint the region: one texel per pixel of the face
        for py in range(th):
            for px in range(tw):
                pu = u0 + px + 0.5
                pv = v1 - py - 0.5
                p = point(pu, pv)
                inner = list(p)
                inner[axis] -= sign * 0.5
                outer_coord = list(p)
                outer_coord[axis] += sign * 0.5
                voxel = tuple(int((inner[a] - origin[a]) // VOXEL) for a in range(3))
                outside = tuple(int((outer_coord[a] - origin[a]) // VOXEL) for a in range(3))
                pixels[ax + px, ay + py] = texel_colour(kind, grooves, voxel, p[0], p[1], p[2], outside)

    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    TEXTURE_PATH.parent.mkdir(parents=True, exist_ok=True)
    lines += vertex_lines + uv_lines + face_lines
    (MODEL_DIR / f'{NAME}.obj').write_text('\n'.join(lines) + '\n', encoding='utf-8')
    (MODEL_DIR / f'{NAME}.mtl').write_text(f'newmtl {NAME}\nKa 1 1 1\nKd 1 1 1\nmap_Kd {TEXTURE}\n',
                                           encoding='utf-8')
    model = {'loader': 'neoforge:obj', 'model': f'hemomancy:models/world/scar_carve/{NAME}.obj',
             'automatic_culling': False, 'shade_quads': True, 'flip_v': True, 'emissive_ambient': False,
             'textures': {'particle': TEXTURE}}
    (MODEL_DIR / f'{NAME}.json').write_text(json.dumps(model, indent=2) + '\n', encoding='utf-8')
    atlas.save(TEXTURE_PATH, optimize=True)
    preview(kind, grooves)
    print(f'{len(kind)} voxels, {len(quads)} quads, atlas {ATLAS_WIDTH}x{atlas_height}')


def preview(kind, grooves):
    '''Top view (left) and side view (right) at one sample per pixel, lit by height, for a look without the game.'''
    scale = 4
    ox, oy, oz = XS[0], YS[0], ZS[0]
    span_x, span_y, span_z = len(XS) * VOXEL, len(YS) * VOXEL, len(ZS) * VOXEL
    image = Image.new('RGB', ((span_x + span_z) * scale + 12, max(span_z, span_y) * scale), (24, 4, 8))
    px = image.load()

    def voxel_at(x, y, z):
        return (int((x - ox) // VOXEL), int((y - oy) // VOXEL), int((z - oz) // VOXEL))

    for gx in range(span_x):
        for gz in range(span_z):
            x, z = ox + gx + 0.5, oz + gz + 0.5
            for gy in reversed(range(span_y)):
                y = oy + gy + 0.5
                v = voxel_at(x, y, z)
                if v in kind:
                    c = texel_colour(kind, grooves, v, x, y + 0.5, z, (v[0], v[1] + 1, v[2]))
                    light = 0.45 + 0.55 * (gy / span_y)
                    for a in range(scale):
                        for b in range(scale):
                            px[gx * scale + a, gz * scale + b] = tuple(int(t * light) for t in c[:3])
                    break
    left = span_x * scale + 12
    for gz in range(span_z):
        for gy in range(span_y):
            y, z = oy + gy + 0.5, oz + gz + 0.5
            for gx in range(span_x):
                x = ox + gx + 0.5
                v = voxel_at(x, y, z)
                if v in kind:
                    c = texel_colour(kind, grooves, v, x - 0.5, y, z, (v[0] - 1, v[1], v[2]))
                    light = 0.5 + 0.5 * (1 - gx / span_x)
                    for a in range(scale):
                        for b in range(scale):
                            px[left + gz * scale + a, (span_y - 1 - gy) * scale + b] = tuple(int(t * light) for t in c[:3])
                    break
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    image.save(PREVIEW)


if __name__ == '__main__':
    main()
