"""Carve the Whalesong Scrimshaw (2026-12-10): the Living Staff's head with the charm seated, and the charm as an item.

Seated, the charm takes the crook's place: the Mnemonic Whale carved in pale ambergris, waxy cream with faint grey
banding, its chest on the haft's throat, its heavy blunt head dipping forward over its slung jaw and its back arching up
behind through stepped tapers to level flukes, long fins swept back from under the chest. Scrimshaw is cut as fine dark
lines (lamp-black rubbed into the cuts): the mouth running back into the lateral line, the eye, a spine line, the throat
pleats. Three runes are cut into each flank as joined one-texel staves, lit red (the Wayfarer: "lit up red the moment
the knife stopped"), the unlit wall of each cut dark red-brown where a stave ends. The lit pixels are a second sheet
that `living_staff.py` bakes as a second, emissive material over the cubes named "Glow ...".

This writes the Blockbench project `outputs/living-staff-crozier/fittings/Whalesong/` that `living_staff.py` exports,
built from the plain Staff's project (its haft and hand graft kept, its crook left off), its 64x128 atlas (the Staff's
64x64 atlas on top, the whale below, one texel per project unit like every other fitting) with the glow sheet beside it,
and the charm's 16x16 inventory sprite `textures/item/whalesong_scrimshaw.png`.

    python tools/model_export/whalesong_scrimshaw.py && python tools/model_export/living_staff.py
"""

import argparse
import copy
import io
import json
import math
import uuid
import zlib
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "outputs/living-staff-crozier"
BASE = ART / "LivingStaff.bbmodel"
OUT = ART / "fittings" / "Whalesong"
PROJECT = OUT / "LivingStaffWhalesong.bbmodel"
ATLAS = OUT / "living_staff_whalesong_scrimshaw.png"
GLOW = OUT / "living_staff_whalesong_scrimshaw_glow.png"
SPRITE = ROOT / "src/main/resources/assets/hemomancy/textures/item/whalesong_scrimshaw.png"
WIDTH, HEIGHT, TOP = 64, 128, 64

AMBER = [(108, 98, 86), (150, 142, 128), (188, 179, 157), (214, 204, 178), (233, 225, 203), (246, 240, 222)]
GREY = (203, 198, 186)
INK = (62, 48, 42)  # lamp-black rubbed into the cuts
CUT = (122, 60, 48)  # the unlit wall of a rune cut
GROOVE = (78, 26, 22)
LIT = (255, 64, 46)
LIT_CORE = (255, 150, 112)

# Runes, cut as strokes one texel wide that join edge to edge (rows top to bottom, as seen from that flank): a knife
# cuts square into wax at this size, so the staves turn at right angles and no stroke is a diagonal of loose texels.
GLYPHS = {
    "algiz": ["x.x", "xxx", ".x.", ".x."],
    "sowilo": ["xx.", ".x.", ".xx"],
    "naudiz": ["x..", "xxx", "x.."],
}


class Cube:
    def __init__(self, name, frm, to, rotation=(0, 0, 0), origin=None, role="plain", glyph=None, hidden=0):
        self.name, self.frm, self.to = name, list(frm), list(to)
        self.rotation = list(rotation)
        self.origin = list(origin) if origin else [(a + b) / 2 for a, b in zip(frm, to)]
        self.role = role  # how its faces are painted
        self.glyph = glyph  # the rune cut into both flanks, if any
        self.hidden = hidden  # columns at the nose end tucked inside the segment before
        self.uv = None

    @property
    def runes(self):
        return self.glyph is not None

    @property
    def size(self):
        size = [b - a for a, b in zip(self.frm, self.to)]
        assert all(abs(s - round(s)) < 1e-6 for s in size), (self.name, size)
        return [int(round(s)) for s in size]


# The spine, snout to tail: name, length, height, width, slope in degrees (each joint bends the tail further up), how
# far the segment reaches back inside the one before it (closing the belly at a bend), and the rune on its flanks.
SPINE = [
    ("snout", 1, 6, 5, -6, 0, None),
    ("head", 4, 8, 6, -6, 0, None),
    ("chest", 4, 7, 6, -2, 1, "algiz"),
    ("waist", 4, 6, 5, 4, 1, "sowilo"),
    ("rear", 4, 6, 4, 12, 1, "naudiz"),
    ("tail stock", 3, 4, 3, 22, 1, None),
    ("peduncle", 2, 2, 2, 34, 1, None),
]
# Where the snout's top starts, in Staff project units (the haft's top is y 45 at x 0, z 0).
NOSE = (-9.5, 53.5)


def spine():
    """The segments laid along the dorsal line, and each one's start on that line by name."""
    x, y = NOSE
    cubes, joints = [], {}
    for name, length, height, width, slope, tuck, glyph in SPINE:
        drop = 1 if name == "snout" else 0  # the snout cap sits a unit under the brow, so the head reads blunt
        joints[name] = (x, y, slope, height, width)
        role = name if name in ("snout", "head") else "body"
        cubes.append(Cube("Whale " + name, (x - tuck, y - height - drop, -width / 2), (x + length, y - drop, width / 2),
                          (0, 0, slope), (x, y, 0), role, glyph, tuck))
        a = math.radians(slope)
        x, y = x + length * math.cos(a), y + length * math.sin(a)
    joints["end"] = (x, y, SPINE[-1][4], 0, 0)
    return cubes, joints


def whale():
    """The carved whale in Staff project units (half a model pixel each), nose toward -X, riding the haft's top.

    Built on the Mnemonic Whale's lines: a heavy blunt head with the jaw slung under it, the body widest just behind
    the head and tapering in steps through the rear to a thin tail stock, long pectoral fins swept back from under the
    chest, and broad flukes held level. It is carved lying over the haft with its chest on the throat, then set as
    one piece by `breach`: turned so the flukes come back toward the holder and pitched nose-up off the Staff's head.
    """
    cubes, joints = spine()
    hx, hy, hs, hh, _ = joints["head"]
    # The underslung jaw: a narrower slab under the head, set back from the snout.
    cubes.append(Cube("Whale jaw", (hx + 0.5, hy - hh - 2, -2), (hx + 5.5, hy - hh, 2), (0, 0, hs), (hx, hy, 0), "jaw"))
    # Pectoral fins from under the chest, long and swept back, drooping a little: a root and a narrower tip each.
    bx, by, bs, bh, bw = joints["chest"]
    for side, sign in (("left", 1), ("right", -1)):
        root = (bx + 1, by - bh + 1.5, sign * (bw / 2 - 0.5))
        for part, (x0, x1, z0, z1) in (("root", (0, 3, 0, 3)), ("tip", (0.5, 2.5, 3, 5))):
            zs = sorted((root[2] + sign * z0, root[2] + sign * z1))
            cubes.append(Cube(f"Whale fin {side} {part}", (root[0] + x0, root[1] - 1, zs[0]),
                              (root[0] + x1, root[1], zs[1]), (sign * 24, sign * 48, 0), root, "fin"))
    # The flukes, broad and level from the peduncle's end, each a root and a swept tip, a notch between them.
    ex, ey, _, _, _ = joints["end"]
    for side, sign in (("left", 1), ("right", -1)):
        origin = (ex - 0.5, ey - 1, 0)
        for part, (x0, x1, z0, z1) in (("root", (-0.5, 1.5, 0.5, 3.5)), ("tip", (0.5, 2.5, 3.5, 5.5))):
            zs = sorted((sign * z0, sign * z1))
            cubes.append(Cube(f"Whale fluke {side} {part}", (origin[0] + x0, origin[1] - 0.5, zs[0]),
                              (origin[0] + x1, origin[1] + 0.5, zs[1]), (0, sign * 26, 8), origin, "fluke"))
    # A small dorsal fin and two knuckles down the arch of the back.
    for name, joint, at, length in (("dorsal", "waist", 1.5, 2), ("knuckle", "rear", 1.5, 1),
                                    ("knuckle aft", "tail stock", 1, 1)):
        jx, jy, js, _, _ = joints[joint]
        cubes.append(Cube("Whale " + name, (jx + at, jy - 0.5, -0.5), (jx + at + length, jy + 0.5, 0.5), (0, 0, js),
                          (jx, jy, 0), "plain"))
    breach(cubes)
    # The seat: poured ambergris gripping the throat of the haft under the chest, standing upright with the haft.
    cubes.append(Cube("Whale seat", (-2, 44, -2), SEAT_TOP, role="seat"))
    return cubes


# The whale is carved nose toward -X and then set on the haft as one rigid piece (2026-12-11, the owner: "rotate the
# whale 180 around so the tail is facing towards the player ... angle it a bit so its not so flat"): turned half round
# the haft's axis so the flukes come back toward the holder, then pitched nose-up as if breaching off the Staff's head,
# with a little roll. The turn is about the seat's top on the haft's axis; the seat itself stays upright.
TURN, PITCH, ROLL = 180, 28, 6
PIVOT = (0, 47, 0)
SEAT_TOP = (2, 49, 2)


def _turn(axis, angle):
    a = math.radians(angle)
    c, s = math.cos(a), math.sin(a)
    u, v = (axis + 1) % 3, (axis + 2) % 3
    m = [[1.0 if i == j else 0.0 for j in range(3)] for i in range(3)]
    m[u][u], m[u][v], m[v][u], m[v][v] = c, -s, s, c
    return m


def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def _apply(m, p):
    return [sum(m[i][k] * p[k] for k in range(3)) for i in range(3)]


def _euler(rotation):
    """A cube's rotation as a matrix, turned the way the OBJ bake turns it: X first, then Y, then Z."""
    return _mul(_turn(2, rotation[2]), _mul(_turn(1, rotation[1]), _turn(0, rotation[0])))


def _angles(m):
    """The X, Y, Z angles (X first, then Y, then Z) of a rotation matrix: the inverse of `_euler`."""
    b = math.asin(max(-1.0, min(1.0, -m[2][0])))
    if abs(math.cos(b)) > 1e-9:
        a = math.atan2(m[2][1], m[2][2])
        c = math.atan2(m[1][0], m[0][0])
    else:
        a, c = math.atan2(-m[1][2], m[1][1]), 0.0
    return [round(math.degrees(t), 4) + 0.0 for t in (a, b, c)]


def breach(cubes):
    """Carry every cube through the whole-whale turn: its own rotation first, then the whale's, about PIVOT.

    The cube's box keeps its size and its place relative to its own origin, so every face keeps its UVs and its paint
    (the runes, eye and line work stay upright and unmirrored on the faces they were cut into).
    """
    whole = _mul(_turn(0, ROLL), _mul(_turn(2, PITCH), _turn(1, TURN)))
    for cube in cubes:
        origin = [o + p for o, p in zip(_apply(whole, [o - p for o, p in zip(cube.origin, PIVOT)]), PIVOT)]
        origin = [round(c, 4) + 0.0 for c in origin]
        shift = [n - o for n, o in zip(origin, cube.origin)]
        cube.frm = [c + s for c, s in zip(cube.frm, shift)]
        cube.to = [c + s for c, s in zip(cube.to, shift)]
        cube.origin = origin
        cube.rotation = _angles(_mul(whole, _euler(cube.rotation)))


def box_faces(u, v, w, h, d):
    return {"east": [u, v + d, u + d, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h],
            "west": [u + d + w, v + d, u + 2 * d + w, v + d + h], "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
            "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d]}


def pack(cubes):
    x, y, row = 0, TOP, 0
    for cube in sorted(cubes, key=lambda c: (-(c.size[2] + c.size[1]), c.name)):
        w, h, d = cube.size
        uw, uh = 2 * (w + d), d + h
        if x + uw > WIDTH:
            x, y, row = 0, y + row, 0
        assert y + uh <= HEIGHT, cube.name
        cube.uv = (x, y)
        x += uw
        row = max(row, uh)


def noise(x, y, seed):
    def corner(ix, iy):
        return (zlib.crc32(f"{seed}:{ix}:{iy}".encode()) & 0xFFFF) / 0xFFFF
    gx, gy = x / 2.5, y / 2.5
    ix, iy = math.floor(gx), math.floor(gy)
    fx, fy = gx - ix, gy - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = corner(ix, iy) * (1 - fx) + corner(ix + 1, iy) * fx
    b = corner(ix, iy + 1) * (1 - fx) + corner(ix + 1, iy + 1) * fx
    return a * (1 - fy) + b * fy


def wax(i, j, fh, seed, face):
    """Pale waxy cream, palest along the back and a shade darker toward the belly, with faint grey banding."""
    n = noise(i * 1.3, j * 1.6, seed + face)
    tone = 4 if n > 0.4 else 3
    side = face in ("north", "south", "east", "west")
    if side and j == 0:
        tone = 5 if n > 0.35 else 4
    if side and fh >= 4 and j == fh - 1:
        tone = 2
    if face == "down":
        tone = 3 if n > 0.6 else 2
    if face == "up":
        tone = 5 if n > 0.5 else 4
    colour = AMBER[tone]
    # The ambergris's grey bands run in soft diagonal streaks, a third of the way to grey at most.
    if (i + j * 2 + zlib.crc32(seed.encode()) % 5) % 9 in (0, 1) and noise(i, j, seed + "band") > 0.5:
        colour = tuple((a * 2 + b) // 3 for a, b in zip(colour, GREY))
    return colour


class Face:
    """One face of a cube on the atlas, addressed as its viewer sees it: column 0 at the left, row 0 at the top."""

    def __init__(self, atlas, glow, u0, v0, u1, v1):
        self.atlas, self.glow = atlas, glow
        self.u, self.v = min(u0, u1), min(v0, v1)
        self.w, self.h = abs(u1 - u0), abs(v1 - v0)

    def put(self, i, j, colour, lit=None):
        if 0 <= i < self.w and 0 <= j < self.h:
            self.atlas.putpixel((self.u + i, self.v + j), colour + (255,))
            if lit:
                self.glow.putpixel((self.u + i, self.v + j), lit + (255,))


def paint(atlas, glow, cube):
    w, h, d = cube.size
    for face, uv in box_faces(*cube.uv, w, h, d).items():
        f = Face(atlas, glow, *uv)
        for j in range(f.h):
            for i in range(f.w):
                f.put(i, j, wax(i, j, f.h, cube.name, face))
        if face in ("north", "south"):
            # North is seen from -Z, so its left column is the tail end; south's left column is the nose end.
            nose = (lambda c: f.w - 1 - c) if face == "north" else (lambda c: c)
            flank(f, cube, nose)
        elif face == "up":
            back(f, cube)
        elif face == "down":
            belly(f, cube)


def flank(f, cube, nose):
    """The engraving on a side: the lateral line, the mouth and eye on the head, a rune on the body."""
    role = cube.role
    if role in ("body", "head"):
        for c in range(4 if role == "head" else 0, f.w):
            f.put(nose(c), f.h - 2, INK)
    if role == "head":
        # The mouth runs back from the snout along the head's foot and turns up into the lateral line; the eye sits
        # over the turn, a dark pupil under a pale lid with a cut brow line before it.
        for c in range(0, 4):
            f.put(nose(c), f.h - 1, INK)
        f.put(nose(3), f.h - 2, INK)
        f.put(nose(3), f.h - 4, (34, 24, 22))
        f.put(nose(3), f.h - 5, AMBER[5])
    if role == "snout":
        f.put(nose(0), f.h - 1, INK)
    if role == "fin":
        for c in range(f.w):
            f.put(c, f.h - 1, INK)
    if role == "seat":
        # Drips of poured wax down the throat of the haft.
        for c in range(f.w):
            for r in range(f.h - 1 - (c * 7 + 3) % 3, f.h):
                f.put(c, r, AMBER[2] if r == f.h - 1 else AMBER[3])
    if cube.glyph:
        rune(f, cube, nose)


def rune(f, cube, nose):
    """The rune cut into a flank: strokes a dark groove lit red, the cut's wall dark red-brown below and right of them."""
    glyph = GLYPHS[cube.glyph]
    visible = f.w - cube.hidden
    # The glyph's left column on the face, centred in the part not tucked inside the segment before.
    first = nose(cube.hidden + (visible - 3 + 1) // 2)
    left = first if nose(0) == 0 else first - 2
    strokes = {(left + c, 1 + r) for r, row in enumerate(glyph) for c, cell in enumerate(row) if cell == "x"}
    for (i, j) in strokes:
        # Where a stave ends going down, the engraver's run-out: one texel of the cut's unlit wall.
        if (i, j + 1) not in strokes and (i, j - 1) in strokes and j + 1 < f.h - 2:
            f.put(i, j + 1, CUT)
    for n, (i, j) in enumerate(sorted(strokes)):
        f.put(i, j, GROOVE, LIT_CORE if n == 1 else LIT)


def back(f, cube):
    if cube.role in ("body", "head"):
        # A dashed spine line cut fine down the back.
        for c in range(0, f.w, 2):
            f.put(c, f.h // 2, INK)
    if cube.role == "fin":
        # The knobbed leading edge of a humpback's flipper.
        for c in range(0, f.w, 2):
            f.put(c, 0, INK)
    if cube.role == "fluke":
        for c in range(f.w):
            f.put(c, f.h - 1, INK)


def belly(f, cube):
    if cube.role in ("jaw", "head"):
        # Ventral pleats running the length of the throat, cut faint.
        for j in range(1, f.h, 2):
            for c in range(f.w):
                f.put(c, j, AMBER[1])


def element(cube, glow=False):
    w, h, d = cube.size
    faces = {side: {"uv": uv, "texture": 0} for side, uv in box_faces(*cube.uv, w, h, d).items()}
    grow = 0.08 if glow else 0.0
    name = ("Glow " if glow else "") + cube.name
    return {"name": name, "box_uv": False, "render_order": "default", "export": True,
            "from": [c - grow for c in cube.frm], "to": [c + grow for c in cube.to], "autouv": 0, "color": 7,
            "origin": cube.origin, "rotation": cube.rotation, "faces": faces, "type": "cube",
            "uuid": str(uuid.UUID(int=zlib.crc32(name.encode()) << 64 | zlib.crc32(name[::-1].encode())))}


def sprite():
    """The charm in the inventory: the same carved whale side-on, nose left and flukes raised, two runes lit red.

    Cream wax under a dark rim, the mouth running back into the cut lateral line, a dark eye, the fin under the chest,
    and two of the runes from its flanks (algiz and naudiz, cut square) cut as single-texel strokes.
    """
    rows = [
        "................",
        "..........o....o",
        "..........oh..ho",
        "..........ohphpo",
        "...........ohpo.",
        "............hso.",
        "..ooooooooo.hso.",
        ".ohhhhhhhhhhhso.",
        "ohpprprprpppso..",
        "oheprrrpRrrso...",
        "osppprpprppso...",
        "olllllllllllo...",
        ".obbbbopbbbo....",
        "..oooo.opoo.....",
        "........o.......",
        "................",
    ]
    palette = {"o": (86, 70, 60), "h": (248, 243, 226), "p": (234, 226, 204), "s": (206, 196, 172),
               "b": (182, 173, 152), "l": INK, "e": (24, 18, 16), "r": LIT, "R": LIT_CORE}
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, line in enumerate(rows):
        assert len(line) == 16, line
        for x, cell in enumerate(line):
            if cell in palette:
                image.putpixel((x, y), palette[cell] + (255,))
    return image


def png(image):
    out = io.BytesIO()
    image.save(out, format="PNG")
    return out.getvalue()


def build():
    project = json.loads(BASE.read_text(encoding="utf-8"))
    base_atlas = Image.open(ART / project["textures"][0]["name"]).convert("RGBA")
    assert base_atlas.size == (64, 64)
    by_uuid = {e["uuid"]: e for e in project["elements"]}
    groups = {g["uuid"]: g for g in project.get("groups", [])}

    def walk(nodes):
        for node in nodes:
            if isinstance(node, dict):
                name = node.get("name") or groups.get(node.get("uuid"), {}).get("name")
                if name == "Crozier crook":
                    continue
                yield from walk(node.get("children", []))
            else:
                yield by_uuid[node]

    kept = [copy.deepcopy(e) for e in walk(project["outliner"])]
    cubes = whale()
    pack(cubes)
    atlas = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    atlas.paste(base_atlas, (0, 0))
    glow = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    for cube in cubes:
        paint(atlas, glow, cube)
    elements = kept + [element(c) for c in cubes] + [element(c, glow=True) for c in cubes if c.runes]
    out = {key: value for key, value in project.items() if key not in ("elements", "outliner", "groups", "textures")}
    out["name"] = "living_staff_whalesong_scrimshaw"
    out["resolution"] = {"width": WIDTH, "height": HEIGHT}
    out["elements"] = elements
    kept_groups = [g for g in project.get("groups", []) if g.get("name") != "Crozier crook"]
    fitting_group = {"name": "Whalesong scrimshaw", "origin": [0, 45, 0], "uuid": str(uuid.UUID(int=zlib.crc32(b"whale"))),
                     "export": True, "visibility": True}
    out["groups"] = kept_groups + [fitting_group]

    def strip(nodes):
        result = []
        for node in nodes:
            if isinstance(node, dict):
                name = node.get("name") or groups.get(node.get("uuid"), {}).get("name")
                if name == "Crozier crook":
                    continue
                result.append(dict(node, children=strip(node.get("children", []))))
            else:
                result.append(node)
        return result

    outliner = strip(project["outliner"])
    whale_ids = [e["uuid"] for e in elements[len(kept):]]
    fitting_node = {"uuid": fitting_group["uuid"], "isOpen": True, "children": whale_ids}
    if outliner and isinstance(outliner[0], dict) and "children" in outliner[0]:
        outliner[0]["children"].append(fitting_node)
    else:
        outliner.append(fitting_node)
    out["outliner"] = outliner
    out["textures"] = [dict(project["textures"][0], name=ATLAS.name, width=WIDTH, height=HEIGHT, uv_width=WIDTH,
                            uv_height=HEIGHT, source="data:image/png;base64,")]
    return {PROJECT: (json.dumps(out, indent=1) + "\n").encode("utf-8"), ATLAS: png(atlas), GLOW: png(glow),
            SPRITE: png(sprite())}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    stale = []
    for path, data in build().items():
        if not path.is_file() or path.read_bytes() != data:
            if args.check:
                stale.append(str(path.relative_to(ROOT)))
            else:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(data)
    if stale:
        parser.exit(1, "Stale Whalesong Scrimshaw output:\n" + "\n".join(stale) + "\n")
    print("Verified" if args.check else "Carved", "the Whalesong Scrimshaw.")


if __name__ == "__main__":
    main()
