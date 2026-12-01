"""Build the long two-handed Living Axe as a Blockbench project and its texture.

Every cube has whole-unit sizes and box UV on a 64x64 texture, so the whole
model is one texel per grid unit. Faces are painted by sampling a world-space
material at each texel's centre, so the art runs on across cube seams.

Run:  python outputs/living-axe-longhaft/build_living_axe.py
Out:  LivingAxe.bbmodel, living_axe.png, preview_*.png next to this script.
"""

import base64
import hashlib
import io
import json
import math
import uuid
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent
TEX_W, TEX_H = 64, 64
NS = uuid.UUID("6c1f1c52-8d3e-4b55-9a51-2f1d0a7e4a11")

# --- palette (hematic iron, living flesh, tendon, bone; no copper) ----------
C = {
    "iron0": (34, 25, 31), "iron1": (52, 40, 47), "iron2": (64, 50, 58),
    "iron3": (84, 68, 77), "iron4": (110, 94, 103),
    "hone0": (138, 124, 132), "hone1": (176, 166, 172), "hone2": (210, 202, 206),
    "glint": (236, 230, 232),
    "flesh0": (52, 14, 24), "flesh1": (70, 20, 32), "flesh2": (92, 27, 41),
    "flesh3": (122, 40, 56), "nodule": (168, 92, 102),
    "vein0": (120, 16, 34), "vein1": (168, 28, 46), "vein2": (214, 52, 64),
    "wrap0": (96, 62, 68), "wrap1": (140, 102, 106), "wrap2": (186, 150, 150),
    "wrap3": (214, 186, 182),
    "bone0": (140, 122, 104), "bone1": (190, 174, 152), "bone2": (226, 214, 196),
}


def noise(*k):
    h = hashlib.blake2s(repr(k).encode(), digest_size=2).digest()
    return int.from_bytes(h, "big") / 65535.0


# --- geometry ---------------------------------------------------------------
cubes = []  # dicts: name, group, from, to, mat


# The tame axe's living haft draws in to TAME_HAFT of its 16 px and the head rides down with it; unleashing stretches
# it back out over UNLEASH_TICKS with a small recoil. Read by tools/model_export/living_axe.py.
TAME_HAFT, UNLEASH_TICKS = 3, 10
RING_Y = [20, 24, 28]


def cube(name, group, frm, to, mat):
    size = [b - a for a, b in zip(frm, to)]
    assert all(abs(s - round(s)) < 1e-9 and s >= 1 for s in size), (name, size)
    cubes.append({"name": name, "group": group, "from": list(frm), "to": list(to), "mat": mat})


# Haft: 2x2 living staff, thin bone bindings, two long grips.
cube("Heel point", "Haft", (-0.5, 0, -0.5), (0.5, 1, 0.5), "bone")
cube("Heel ferrule", "Haft", (-1.5, 1, -1.5), (1.5, 3, 1.5), "iron")
cube("Rear grip", "Grips", (-1, 3, -1), (1, 15, 1), "wrap")
cube("Rear grip binding", "Grips", (-1.5, 15, -1.5), (1.5, 16, 1.5), "bone")
cube("Living haft", "Haft", (-1, 16, -1), (1, 32, 1), "flesh")
# Bone rings sunk in the living haft: drawn tame they shrink back inside it; unleashed they part along the stretched sinew.
for _k, _y in enumerate(RING_Y):
    cube(f"Bone ring {_k}", "Bone rings", (-1.5, _y, -1.5), (1.5, _y + 1, 1.5), "bone")
cube("Forward grip lower binding", "Grips", (-1.5, 32, -1.5), (1.5, 33, 1.5), "bone")
cube("Forward grip", "Grips", (-1, 33, -1), (1, 43, 1), "wrap")
cube("Forward grip upper binding", "Grips", (-1.5, 43, -1.5), (1.5, 44, 1.5), "bone")
cube("Upper haft and langets", "Haft", (-1, 44, -1), (1, 52, 1), "flesh")
cube("Head socket", "Head socket", (-1.5, 52, -1.5), (1.5, 60, 1.5), "iron")
cube("Crown cap", "Head socket", (-1, 60, -1), (1, 62, 1), "iron")
cube("Crown spur", "Head socket", (-0.5, 62, -0.5), (0.5, 64, 0.5), "bone")

# Bearded blade: one unit thick, built as one-unit columns out from the socket.
# (lo, hi) world-Y span per column; column c covers x = 1.5 + c .. 2.5 + c.
BLADE = [
    (53, 59),  # 0 neck root
    (54, 58),  # 1 narrow neck
    (54, 58),  # 2
    (54, 59),  # 3
    (53, 59),  # 4 flare starts
    (52, 60),  # 5
    (51, 60),  # 6
    (49, 61),  # 7
    (47, 61),  # 8
    (45, 62),  # 9 heel of the beard
    (46, 63),  # 10 honed edge, toe on top
]
EDGE_COL = len(BLADE) - 1
HOLE = {(6, 55), (6, 56), (7, 55), (7, 56)}  # lancet eye through the blade

# Back beak: a short downturned spike behind the socket.
BEAK = [(55, 58), (55, 57), (54, 56), (54, 55)]  # column k covers x = -2.5-k .. -1.5-k


def column_runs(col, lo, hi):
    runs, start = [], None
    for y in range(lo, hi + 1):
        solid = y < hi and (col, y) not in HOLE
        if solid and start is None:
            start = y
        elif not solid and start is not None:
            runs.append((start, y))
            start = None
    return runs


for c, (lo, hi) in enumerate(BLADE):
    runs = column_runs(c, lo, hi)
    for i, (a, b) in enumerate(runs):
        part = "" if len(runs) == 1 else (" lower" if i == 0 else " upper")
        name = "Honed edge" if c == EDGE_COL else f"Blade column {c:02d}{part}"
        cube(name, "Bearded blade", (1.5 + c, a, -0.5), (2.5 + c, b, 0.5), "blade")

for k, (a, b) in enumerate(BEAK):
    cube(f"Beak {k}", "Back beak", (-2.5 - k, a, -0.5), (-1.5 - k, b, 0.5), "beak")


# --- materials (world-space) ------------------------------------------------
def blade_col(x):
    return int(math.floor(x - 1.5))


def blade_span(c):
    return BLADE[c] if 0 <= c < len(BLADE) else None


# The vessel that runs from the socket into the blade and forks toward the edge.
VEIN = set()
for c in range(0, 6):
    VEIN.add((c, 56))
for c, y in [(6, 57), (7, 58), (8, 58)]:  # the vessel thins toward the toe
    VEIN.add((c, y))
for c, y in [(6, 53), (7, 52), (8, 50)]:  # a fainter branch down into the beard
    VEIN.add((c, y))
FAINT = {(6, 53), (7, 52), (8, 50), (8, 58)}


def paint_blade(face, x, y, z):
    c, row = blade_col(x), int(math.floor(y))
    lo, hi = blade_span(c)
    if face in ("north", "south"):
        if c == EDGE_COL:
            if row in (hi - 1, lo):
                return C["hone1"]
            return C["glint"] if (row - lo) % 6 == 2 else C["hone2"]
        if c == EDGE_COL - 1:
            return C["hone0"] if noise("bev", row) > 0.3 else C["hone1"]
        if (c, row) in VEIN:
            if (c, row) in FAINT:
                return C["vein0"]
            return C["vein1"] if c < 3 or noise("v", c, row) > 0.4 else C["vein0"]
        near_hole = any((c + dx, row + dy) in HOLE for dx in (-1, 0, 1) for dy in (-1, 0, 1))
        if row == hi - 1:
            return C["iron4"]
        if row == lo:
            return C["iron0"]
        if near_hole:
            return C["iron3"]
        n = noise("forge", c, row, face == "north")
        return C["iron2"] if n > 0.62 else C["iron1"]
    if face == "up":
        return C["hone2"] if c >= EDGE_COL - 1 else C["iron4"]
    if face == "down":
        return C["hone0"] if c >= EDGE_COL - 1 else C["iron0"]
    if face == "east" and c == EDGE_COL:
        return C["glint"] if noise("e", row) > 0.7 else C["hone2"]
    return C["iron3"]


def paint_beak(face, x, y, z):
    k = int(math.floor(-1.5 - x))
    row = int(math.floor(y))
    lo, hi = BEAK[k]
    if face in ("north", "south"):
        if k == len(BEAK) - 1:
            return C["hone1"]
        if row == hi - 1:
            return C["iron4"]
        if row == lo:
            return C["iron0"]
        return C["iron2"] if (k + row) % 2 else C["iron1"]
    if face == "west":
        return C["hone1"]
    return C["iron4"] if face == "up" else C["iron0"] if face == "down" else C["iron3"]


def side_coord(face, x, z):
    # running coordinate round the haft so stripes wrap continuously
    return {"north": x, "east": z + 2, "south": -x + 4, "west": -z + 6}.get(face, 0)


def paint_flesh(face, x, y, z):
    row = int(math.floor(y))
    s = int(math.floor(side_coord(face, x, z) * 1))
    if face in ("up", "down"):
        return C["flesh1"]
    # Langets: iron strips running down the upper haft into the socket.
    if row >= 47 and face in ("east", "west") and abs(z) < 0.5 + 1e-6:
        return C["iron3"] if row >= 50 else C["iron2"]
    if row >= 50 and face in ("east", "west"):
        return C["iron1"]
    if (s * 3 + row) % 14 == 0:  # one thin vessel spiralling up the haft
        return C["vein0"] if noise("fv", s, row) > 0.3 else C["vein1"]
    n = noise("flesh", face, s, row)
    if (s + row // 9) % 4 == 1 and n > 0.3:  # long sinew streaks
        return C["flesh2"]
    if n > 0.97:
        return C["nodule"]
    if n < 0.18:
        return C["flesh0"]
    return C["flesh1"]


def paint_wrap(face, x, y, z):
    row = int(math.floor(y))
    if face in ("up", "down"):
        return C["wrap1"]
    s = int(math.floor(side_coord(face, x, z)))
    band = (row + {"north": 0, "east": 1, "south": 2, "west": 3}[face]) % 3  # one cord wound round, stepping at each corner
    return [C["wrap2"], C["wrap3"], C["wrap0"]][band] if noise("w", s, row) > 0.1 else C["wrap1"]


def paint_bone(face, x, y, z):
    if face == "up":
        return C["bone2"]
    if face == "down":
        return C["bone0"]
    return C["bone1"] if noise("b", face, x, y, z) > 0.3 else C["bone2"]


def paint_iron(face, x, y, z):
    row = int(math.floor(y))
    if face == "up":
        return C["iron4"]
    if face == "down":
        return C["iron0"]
    s = int(math.floor(side_coord(face, x, z) * 1))
    # socket: a bright lip top and bottom, a vessel winding once round it
    if row in (52, 59) or row == 60 + 1:
        return C["iron4"]
    if row == 56 and face == "east":  # the blade's vessel enters the socket
        return C["vein1"]
    if row in (1, 2):  # ferrule
        return C["iron3"] if row == 2 else C["iron1"]
    return C["iron2"] if noise("i", face, s, row) > 0.55 else C["iron1"]


PAINT = {"blade": paint_blade, "beak": paint_beak, "flesh": paint_flesh,
         "wrap": paint_wrap, "bone": paint_bone, "iron": paint_iron}


# --- box UV layout ----------------------------------------------------------
def dims(cb):
    return [int(round(b - a)) for a, b in zip(cb["from"], cb["to"])]


def pack():
    order = sorted(cubes, key=lambda cb: (-(dims(cb)[2] + dims(cb)[1]), -(2 * dims(cb)[0] + 2 * dims(cb)[2])))
    x = y = shelf = 0
    for cb in order:
        w, h, d = dims(cb)
        bw, bh = 2 * (w + d), d + h
        if x + bw > TEX_W:
            x, y, shelf = 0, y + shelf, 0
        cb["uv"] = (x, y)
        x += bw
        shelf = max(shelf, bh)
    assert y + shelf <= TEX_H, f"texture overflow: {y + shelf}"


def face_regions(cb):
    w, h, d = dims(cb)
    u, v = cb["uv"]
    return {
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
    }


def texel_world(cb, face, i, j):
    """World point at the centre of texel (i, j) of a face region (i right, j down)."""
    (x0, y0, z0), (x1, y1, z1) = cb["from"], cb["to"]
    fi, fj = i + 0.5, j + 0.5
    if face == "north":
        return x1 - fi, y1 - fj, z0
    if face == "south":
        return x0 + fi, y1 - fj, z1
    if face == "east":
        return x1, y1 - fj, z1 - fi
    if face == "west":
        return x0, y1 - fj, z0 + fi
    if face == "up":
        return x1 - fi, y1, z0 + fj
    return x1 - fi, y0, z0 + fj  # down


def paint(img):
    px = img.load()
    for cb in cubes:
        fn = PAINT[cb["mat"]]
        for face, (u, v, fw, fh) in face_regions(cb).items():
            for j in range(fh):
                for i in range(fw):
                    x, y, z = texel_world(cb, face, i, j)
                    # nudge inward so floor() lands inside the cube
                    cx = (cb["from"][0] + cb["to"][0]) / 2
                    cy = (cb["from"][1] + cb["to"][1]) / 2
                    xx = x + (0.001 if x < cx else -0.001)
                    yy = y + (0.001 if y < cy else -0.001)
                    px[u + i, v + j] = (*fn(face, xx, yy, z), 255)


# --- Blockbench project -----------------------------------------------------
def uid(*k):
    return str(uuid.uuid5(NS, "/".join(map(str, k))))


GROUP_ORDER = ["Haft", "Grips", "Head socket", "Bearded blade", "Back beak", "Bone rings"]
GROUP_ORIGIN = {"Haft": [0, 0, 0], "Grips": [0, 0, 0], "Head socket": [0, 56, 0],
                "Bearded blade": [1.5, 56, 0], "Back beak": [-1.5, 56, 0], "Bone rings": [0, 24, 0]}
# Bones for the unleash animation: the rear assembly stays in the hand, the haft stretches from its foot, the rest rides.
REAR = {"Heel point", "Heel ferrule", "Rear grip", "Rear grip binding"}
BONES = ["Rear assembly", "Living haft", "Bone rings", "Upper"]
BONE_ORIGIN = {"Rear assembly": [0, 9, 0], "Living haft": [0, 16, 0], "Bone rings": [0, 16, 0], "Upper": [0, 32, 0]}


def bone_of(cb):
    if cb["name"] in REAR:
        return "Rear assembly"
    if cb["name"] == "Living haft":
        return "Living haft"
    if cb["group"] == "Bone rings":
        return "Bone rings"
    return "Upper"


def keyframe(channel, time, x, y, z):
    return {"channel": channel, "data_points": [{"x": f"{x:g}", "y": f"{y:g}", "z": f"{z:g}"}],
            "uuid": uid("key", channel, time, x, y, z), "time": round(time, 4), "color": -1,
            "interpolation": "catmullrom"}


def axe_frames(direction):
    """(tick, haft scale, upper drop, ring drops, ring scale): unleash stretches out with a recoil; rest draws back."""
    s0 = TAME_HAFT / 16
    drop = 16 - TAME_HAFT
    rows = [(0, s0, -drop, .6), (4, .55, -drop * .5, .8), (8, 1.06, 1, 1.05), (UNLEASH_TICKS, 1, 0, 1)]
    if direction == "rest":
        rows = [(UNLEASH_TICKS - t, *rest) for t, *rest in reversed(rows)]
    return rows


def axe_animation(name, direction):
    bone = {b: uid("bone", b) for b in BONES}
    animators = {
        bone["Living haft"]: {"name": "Living haft", "type": "bone", "keyframes": [
            keyframe("scale", t / 20, 1, sc, 1) for t, sc, *_ in axe_frames(direction)]},
        bone["Upper"]: {"name": "Upper", "type": "bone", "keyframes": [
            keyframe("position", t / 20, 0, dy, 0) for t, _, dy, _ in axe_frames(direction)]},
        bone["Bone rings"]: {"name": "Bone rings", "type": "bone", "keyframes": [
            keyframe("scale", t / 20, rs, max(sc, .2), rs) for t, sc, _, rs in axe_frames(direction)]},
    }
    return {"uuid": uid("animation", name), "name": name, "loop": "once", "override": False,
            "length": UNLEASH_TICKS / 20, "snapping": 20, "selected": False, "anim_time_update": "",
            "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": animators}


def bb_faces(cb):
    out = {}
    for face, (u, v, fw, fh) in face_regions(cb).items():
        if face == "up":
            uv = [u + fw, v + fh, u, v]
        elif face == "down":
            uv = [u + fw, v, u, v + fh]
        else:
            uv = [u, v, u + fw, v + fh]
        out[face] = {"uv": uv, "texture": 0}
    return out


def project(png_bytes):
    elements = []
    for idx, cb in enumerate(cubes):
        elements.append({
            "name": cb["name"], "box_uv": True, "render_order": "default", "export": True,
            "from": cb["from"], "to": cb["to"], "autouv": 0, "color": GROUP_ORDER.index(cb["group"]),
            "origin": GROUP_ORIGIN[cb["group"]], "uv_offset": list(cb["uv"]),
            "faces": bb_faces(cb), "type": "cube", "uuid": uid("cube", cb["name"]),
        })
    groups, outliner = [], []
    for bi, b in enumerate(BONES):
        bid = uid("bone", b)
        groups.append({
            "name": b, "uuid": bid, "export": True, "locked": False, "scope": 0, "selected": False,
            "visibility": True, "origin": BONE_ORIGIN[b], "rotation": [0, 0, 0], "color": bi,
            "children": [], "reset": False, "shade": True, "mirror_uv": False, "autouv": 0,
            "isOpen": False, "primary_selected": False,
        })
        outliner.append({"uuid": bid, "isOpen": True,
                         "children": [uid("cube", cb["name"]) for cb in cubes if bone_of(cb) == b]})
    return {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "Living Axe", "model_identifier": "LivingAxe",
        "modded_entity_version": "1.17", "modded_entity_flip_y": True,
        "visible_box": [2, 4.5, 2], "resolution": {"width": TEX_W, "height": TEX_H},
        "elements": elements, "groups": groups, "outliner": outliner,
        "animations": [axe_animation("unleash", "unleash"), axe_animation("rest", "rest")],
        "textures": [{
            "name": "living_axe.png", "relative_path": "living_axe.png", "folder": "", "namespace": "",
            "id": "0", "group": "", "scope": 0, "width": TEX_W, "height": TEX_H,
            "uv_width": TEX_W, "uv_height": TEX_H, "particle": False, "use_as_default": False,
            "layers_enabled": False, "sync_to_project": "", "file_format": "png",
            "render_mode": "default", "render_sides": "auto", "wrap_mode": "limited",
            "pbr_channel": "color", "fps": 7, "force_translucent": False, "frame_time": 1,
            "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False,
            "visible": True, "internal": True, "saved": True, "uuid": uid("texture"),
            "source": "data:image/png;base64," + base64.b64encode(png_bytes).decode(),
        }],
    }


# --- preview ----------------------------------------------------------------
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0),
           "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def render(img, yaw, pitch, scale, path):
    tex = img.load()
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def proj(p):
        x, y, z = p
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z

    light = (0.4, 0.8, -0.45)
    quads = []
    for cb in cubes:
        for face, (u, v, fw, fh) in face_regions(cb).items():
            n = proj(NORMALS[face])
            if n[2] >= -1e-6:
                continue  # facing away (camera looks along +z)
            ln = NORMALS[face]
            shade = 0.55 + 0.45 * max(0.0, -(ln[0] * light[0] + ln[1] * light[1] + ln[2] * light[2]) * -1)
            shade = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}[face]
            for j in range(fh):
                for i in range(fw):
                    corners = []
                    for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                        corners.append(proj(texel_corner(cb, face, i + di, j + dj)))
                    depth = sum(c[2] for c in corners) / 4
                    r, g, b, a = tex[u + i, v + j]
                    quads.append((depth, corners, (int(r * shade), int(g * shade), int(b * shade))))
    quads.sort(key=lambda q: -q[0])
    xs = [c[0] for q in quads for c in q[1]]
    ys = [c[1] for q in quads for c in q[1]]
    pad = 2
    W = int((max(xs) - min(xs) + 2 * pad) * scale)
    H = int((max(ys) - min(ys) + 2 * pad) * scale)
    out = Image.new("RGB", (W, H), (58, 58, 64))
    d = ImageDraw.Draw(out)
    ox, oy = min(xs) - pad, max(ys) + pad
    for _, corners, col in quads:
        d.polygon([((c[0] - ox) * scale, (oy - c[1]) * scale) for c in corners], fill=col)
    out.save(path)


def texel_corner(cb, face, i, j):
    (x0, y0, z0), (x1, y1, z1) = cb["from"], cb["to"]
    if face == "north":
        return x1 - i, y1 - j, z0
    if face == "south":
        return x0 + i, y1 - j, z1
    if face == "east":
        return x1, y1 - j, z1 - i
    if face == "west":
        return x0, y1 - j, z0 + i
    if face == "up":
        return x1 - i, y1, z0 + j
    return x1 - i, y0, z0 + j


def main():
    pack()
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    paint(img)
    buf = io.BytesIO()
    img.save(buf, "PNG")
    (OUT / "living_axe.png").write_bytes(buf.getvalue())
    (OUT / "LivingAxe.bbmodel").write_text(json.dumps(project(buf.getvalue()), indent=1), encoding="utf-8")
    img.resize((TEX_W * 8, TEX_H * 8), Image.NEAREST).save(OUT / "preview_texture.png")
    render(img, 0, 0, 8, OUT / "preview_front.png")
    render(img, 35, -12, 8, OUT / "preview_three_quarter.png")
    render(img, 90, 0, 8, OUT / "preview_side.png")
    full = Image.open(OUT / "preview_three_quarter.png")
    full.crop((0, 0, full.width, full.width)).resize((full.width * 2, full.width * 2), Image.NEAREST).save(OUT / "preview_head.png")
    print(f"{len(cubes)} cubes, 2 animations")


if __name__ == "__main__":
    main()
