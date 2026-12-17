"""Build the Living Harpoon (2026-12-10): its Java layer, its painted texture, the runes' glow sheet and a Blockbench copy.

The harpoon is the Living Staff grown for a life at sea, the Whalesong Scrimshaw's weapon form: rusted hematic iron
(dark slate blood-iron under rust-red and ochre scale), a thick working shaft whipped with tarred sinew at both grips,
the charm's runes cut into the shaft between the hands and lit red, a chain eye shackled beside the iron socket, living
tissue swelling where the head is seated, and a one-sided bearded head (owner, 2026-12-11, from his picture): a straight
thick back in line with the shaft to an acute point, the edge sweeping out to a broad belly and cutting back in a deep
hook that leaves a long beard hanging toward the socket, a smaller lug hooked back above the collar, and a hole pierced
near the back. A small whale carved from ambergris is the butt.

Everything here is authored in code at one texel a model pixel (16 a block), so a run is deterministic. The model has
two parts: `shaft` (all that stays in the hands) and `head` (shank, collar and blade), which the item renderer
hides while the head is out on its chain and the head entity draws alone. Coordinates are Minecraft model pixels (Y
down) on the Living Spear's axis, x = -1.5, z = 7.5, so the Spear's held frames fit it.

    python tools/model_export/living_harpoon.py           # write
    python tools/model_export/living_harpoon.py --check   # fail if any output is stale
"""

import argparse
import base64
import io
import json
import math
import uuid
import zlib
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/hemomancy"
PACKAGE = "com.vincenthuto.hemomancy.client.model.item"
JAVA = ROOT / "src/main/java" / PACKAGE.replace(".", "/") / "LivingHarpoonModel.java"
TEXTURE = ASSETS / "textures/entity/model_living_harpoon.png"
RUNES = ASSETS / "textures/entity/model_living_harpoon_runes.png"
CHAIN = ASSETS / "textures/entity/harpoon_chain.png"
SPRITE = ASSETS / "textures/item/living_harpoon.png"
BBMODEL = ASSETS / "models/item/bbmodel/living_harpoon.bbmodel"
SHEET = (128, 64)

CX, CZ = -1.5, 7.5

# ---------------------------------------------------------------- palette (no copper, brass, bronze or silver)
IRON = [(27, 25, 31), (40, 38, 47), (55, 53, 64), (72, 69, 82), (92, 88, 102)]
RUST = [(74, 30, 24), (101, 40, 28), (126, 52, 31), (150, 74, 38), (172, 104, 48)]
HONED = [(104, 96, 104), (124, 114, 118), (146, 134, 134)]
SINEW = [(52, 13, 19), (78, 20, 27), (104, 30, 35), (134, 46, 46), (160, 68, 62)]
FLESH = [(70, 11, 19), (104, 19, 29), (138, 30, 39), (172, 50, 55), (204, 92, 90)]
AMBER = [(116, 104, 90), (160, 152, 138), (196, 186, 162), (220, 209, 182), (236, 228, 206)]
GROOVE = (82, 30, 28)
OUTLINE = (24, 16, 20)
RUNE_LIT = (255, 72, 54)
RUNE_CORE = (255, 156, 120)


class Cube:
    def __init__(self, part, name, material, size, at, rotation=0.0, origin=None):
        """`at` is the box's low corner in model pixels; with `origin`, the corner is relative to it and the box turns
        `rotation` radians about Z there."""
        self.part, self.name, self.material = part, name, material
        self.size = tuple(int(s) for s in size)
        assert all(float(s) == int(s) and s > 0 for s in size), name
        self.at = at
        self.rotation = rotation
        self.origin = origin
        self.uv = None
        self.cell = None  # a blade cube's top cell (row, col) in BLADE


def centred(part, name, material, w, d, top, bottom, dx=0.0, dz=0.0):
    """A box centred on the shaft's axis (moved by dx, dz) from model y `top` down to `bottom`."""
    return Cube(part, name, material, (w, bottom - top, d), (CX - w / 2 + dx, top, CZ - d / 2 + dz))


def cubes():
    out = []
    S, H = "shaft", "head"
    # The butt: a sperm whale carved in ambergris, its blunt head against an iron ferrule, its flukes the very end.
    out += [
        centred(S, "whale_brow", "amber", 3, 3, 2, 3),
        centred(S, "whale_body", "amber_body", 4, 4, 3, 7),
        centred(S, "whale_belly", "amber", 3, 3, 7, 9),
        centred(S, "whale_tail_stock", "amber", 2, 2, 9, 11),
        centred(S, "whale_flukes", "amber", 6, 1, 11, 12),
        centred(S, "whale_fluke_tips", "amber", 8, 1, 12, 13),
        centred(S, "whale_dorsal_hump", "amber", 1, 1, 4, 6, dz=2.5),
        centred(S, "butt_ferrule", "iron", 4, 4, 0, 2),
        centred(S, "butt_ferrule_lip", "iron", 5, 5, 1, 2),
    ]
    # The working shaft, 3 px through, whipped with sinew where the hands go.
    out += [
        centred(S, "lower_shaft", "iron", 3, 3, -6, 0),
        centred(S, "rear_grip_core", "iron", 3, 3, -17, -6),
        centred(S, "rune_shaft", "rune_iron", 3, 3, -33, -17),
        centred(S, "forward_grip_core", "iron", 3, 3, -43, -33),
        centred(S, "upper_shaft", "iron", 3, 3, -48, -43),
    ]
    for i, y in enumerate((-16, -14, -12, -10, -8)):
        out.append(centred(S, f"rear_whipping_{i}", "sinew", 4, 4, y, y + 1))
    for i, y in enumerate((-42, -40, -38, -36)):
        out.append(centred(S, f"forward_whipping_{i}", "sinew", 4, 4, y, y + 1))
    out += [
        centred(S, "rear_whipping_end", "sinew", 4, 4, -17, -16),
        centred(S, "forward_whipping_end", "sinew", 4, 4, -43, -42),
    ]
    # The iron socket the head seats in, a rusted collar under it, and the chain eye shackled to its side.
    out += [
        centred(S, "socket_collar", "iron", 5, 5, -49, -48),
        centred(S, "socket", "iron", 4, 4, -55, -49),
        centred(S, "socket_lip", "iron", 5, 5, -56, -55),
        Cube(S, "eye_lug", "iron", (1, 3, 2), (0.5, -54, 6.5)),
        Cube(S, "shackle_top", "iron", (3, 1, 1), (1.5, -55, 7)),
        Cube(S, "shackle_bow", "iron", (1, 5, 1), (4.5, -55, 7)),
        Cube(S, "shackle_foot", "iron", (3, 1, 1), (1.5, -51, 7)),
        Cube(S, "shackle_pin", "iron", (1, 1, 3), (3.5, -55.5, 6)),
    ]
    # Living tissue swelling out of the socket round the shank, and sinews running up onto it.
    out += [
        centred(S, "tissue_seat", "flesh", 4, 4, -58, -56),
        centred(S, "tissue_swell", "flesh", 3, 3, -60, -58),
        Cube(S, "sinew_left", "flesh", (1, 5, 1), (-0.5, -5, -0.5), 0.22, (-2.6, -57.5, 6.4)),
        Cube(S, "sinew_right", "flesh", (1, 4, 1), (-0.5, -4, -0.5), -0.26, (-0.4, -57.5, 8.6)),
        Cube(S, "sinew_front", "flesh", (1, 3, 1), (-0.5, -3, -0.5), 0.12, (-1.0, -58.5, 6.0)),
    ]
    # The head: a round iron shank out of the tissue, a band, a collar, and on it the bearded blade.
    out += [
        centred(H, "shank", "blade_iron", 2, 2, -62, -58),
        centred(H, "shank_band", "iron", 3, 3, -60, -59),
        centred(H, "head_collar", "iron", 3, 3, -64, -62),
    ]
    out += blade_cubes(H)
    return out


# The bearded blade (owner, 2026-12-11), one pixel a cell, the tip at the top and the collar below the last row. The last
# column is the straight back, two pixels thick, in line with the shaft's side; the rest is the blade, one pixel thin:
# the edge sweeps out from the point to a broad belly, cuts back in a deep hook that leaves the long beard hanging
# toward the socket, and a smaller lug hooks back above the collar. `o` is the hole pierced near the back: no cube. Every
# step of the beard and the lug shares a whole edge with the next (never only a corner), and the beard leaves the belly
# three pixels thick, so it reads as one tongue of iron from every side.
BLADE = [
    ".......#",
    "......##",
    "......##",
    ".....###",
    ".....###",
    "....####",
    "....####",
    "...#####",
    "...#####",
    "..##oo##",
    "..##oo##",
    ".#######",
    "########",
    "########",
    "########",
    "########",
    "###.####",
    "###..###",
    "###..###",
    "##...###",
    "##....##",
    "#.....##",
    "#.....##",
    ".....###",
    "....####",
    "....#.##",
    "....#.##",
]
TIP = -64 - len(BLADE)
# The way the edge faces, a unit along model z (the blade lies flat in z-y, one pixel through in x): -1 is -z, toward the
# ground when the harpoon is held, so the side view a player is mostly seen from shows the blade's face and the beard
# hooks under a body on the gaff hook's pull; the back is the shaft's other face. See LivingHarpoonModel.EDGE_Z.
EDGE_SIGN = -1


def beard_heel_row():
    """The row under the beard's tip: the last row whose outermost cell is iron, plus one."""
    return max(r for r, line in enumerate(BLADE) if line[0] == "#") + 1


def back_cut_row():
    """The first row below the point with an open cell between iron on both sides: the top of the back-cut."""
    return next(r for r, line in enumerate(BLADE) if r > 0 and "." in line.strip("."))


# How deep a lodged head is drawn (model y where the surface meets it; LivingHarpoonModel.BODY_SURFACE_Y and
# BLOCK_SURFACE_Y): in a body the point, belly and beard go in and the beard's heel, the collar and the shank stand out;
# in a block the point and belly go in and the beard hooks at the face. Read from the mask, so a reshaped head stays right.
BODY_SURFACE_Y = TIP + beard_heel_row()
SOCKET_Y = -60  # the top of tissue_swell, where the head seats
BLOCK_SURFACE_Y = TIP + back_cut_row()


def blade_cell(row, col):
    """What a cell of the blade is, for its geometry: None (open), "spine" (two pixels through) or "blade" (one)."""
    if not (0 <= row < len(BLADE) and 0 <= col < len(BLADE[0])) or BLADE[row][col] in ".o":
        return None
    return "spine" if col == len(BLADE[0]) - 1 and row >= 2 else "blade"


def blade_tones():
    """Each iron cell's colour, painted as one picture so neighbouring cubes agree: the honed line is every cell touching
    the open air along the point, the edge, the beard and the back-cut, a step's inner corner a shade softer so the line
    runs edge to edge and never through a corner alone; a mid tone rings it; inside that the dark body with its rust, and the back the darkest iron. Rust never
    sits on the line or its ring. The hole's rim is body, so the hole reads dark-edged."""
    rows, width, last = len(BLADE), len(BLADE[0]), len(BLADE[0]) - 1

    def open_at(r, c):
        if c > last:
            return False  # the back
        if r >= rows:
            return c < width - 3  # the collar sits under the last three columns
        return r < 0 or c < 0 or BLADE[r][c] == "."

    tones = {}
    line, corners = set(), set()
    for r in range(rows):
        for c in range(width):
            if blade_cell(r, c) != "blade":
                continue
            if any(open_at(r + dr, c + dc) for dr, dc in ((0, -1), (0, 1), (-1, 0), (1, 0))):
                line.add((r, c))
            elif any(open_at(r + dr, c + dc) for dr in (-1, 1) for dc in (-1, 1)):
                corners.add((r, c))  # an inner corner of a step: keeps the line edge to edge, a shade softer
    line |= corners
    for r in range(rows):
        for c in range(width):
            kind = blade_cell(r, c)
            if kind is None:
                continue
            n = lattice(c * 2.0, r * 1.3, "blade_body")
            by_hole = any(0 <= r + dr < rows and 0 <= c + dc < width and BLADE[r + dr][c + dc] == "o"
                          for dr in (-1, 0, 1) for dc in (-1, 0, 1))
            rust = 0.0 if by_hole else lattice(c * 1.9 + 11, r * 1.2, "blade_rust") * lattice(c * 0.8, r * 0.6 + 5, "blade_rust2")
            if (r, c) in corners:
                tones[(r, c)] = HONED[1]
            elif (r, c) in line:
                tones[(r, c)] = HONED[2]
            elif any((r + dr, c + dc) in line for dr, dc in ((0, -1), (0, 1), (-1, 0), (1, 0))):
                tones[(r, c)] = HONED[0] if kind == "blade" else IRON[2]
            elif kind == "spine":
                tones[(r, c)] = RUST[1] if rust > 0.55 else IRON[1 + int(n * 1.6)]
            else:
                tones[(r, c)] = RUST[1 + int(rust * 2.5)] if rust > 0.5 else IRON[2 + int(n * 1.8)]
    return tones


def blade_cubes(part):
    """Each column's runs of one kind as a box, the column across z: the back two pixels through, the rest one."""
    out = []
    width = len(BLADE[0])
    back = CZ + 1.5 if EDGE_SIGN < 0 else CZ - 1.5  # the shaft's face the back runs up
    for col in range(width):
        row = 0
        while row < len(BLADE):
            kind = blade_cell(row, col)
            if kind is None:
                row += 1
                continue
            end = row
            while end + 1 < len(BLADE) and blade_cell(end + 1, col) == kind:
                end += 1
            depth = 2 if kind == "spine" else 1
            z = back - (width - col) if EDGE_SIGN < 0 else back + (width - col) - 1
            cube = Cube(part, f"blade_{col}_{row}", "blade_map", (depth, end - row + 1, 1), (CX - depth / 2, TIP + row, z))
            cube.cell = (row, col)
            out.append(cube)
            row = end + 1
    return out


# ---------------------------------------------------------------- packing
def pack(all_cubes):
    w, h = SHEET
    x = y = row = 0
    for cube in sorted(all_cubes, key=lambda c: (-(c.size[2] + c.size[1]), c.name)):
        cw, ch, cd = cube.size
        uw, uh = 2 * (cw + cd), cd + ch
        if x + uw > w:
            x, y, row = 0, y + row, 0
        assert y + uh <= h, f"{cube.name} does not fit the {SHEET} sheet"
        cube.uv = (x, y)
        x += uw
        row = max(row, uh)


# ---------------------------------------------------------------- painting
def rng(*keys):
    state = zlib.crc32("/".join(map(str, keys)).encode())

    def next_value():
        nonlocal state
        state = (state * 1103515245 + 12345) & 0x7FFFFFFF
        return state / 0x7FFFFFFF
    return next_value


def lattice(x, y, seed):
    """Smooth value noise on a 3-pixel lattice, 0..1."""
    def corner(ix, iy):
        return (zlib.crc32(f"{seed}:{ix}:{iy}".encode()) & 0xFFFF) / 0xFFFF
    gx, gy = x / 3.0, y / 3.0
    ix, iy = math.floor(gx), math.floor(gy)
    fx, fy = gx - ix, gy - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    top = corner(ix, iy) * (1 - fx) + corner(ix + 1, iy) * fx
    low = corner(ix, iy + 1) * (1 - fx) + corner(ix + 1, iy + 1) * fx
    return top * (1 - fy) + low * fy


def faces(cube):
    """Each face's rectangle on the sheet: (name, u, v, width, height)."""
    u, v = cube.uv
    w, h, d = cube.size
    return [("up", u + d, v, w, d), ("down", u + d + w, v, w, d),
            ("west", u, v + d, d, h), ("north", u + d, v + d, w, h),
            ("east", u + d + w, v + d, d, h), ("south", u + 2 * d + w, v + d, w, h)]


# Rune glyphs, three pixels wide, read top to bottom down the shaft's two broad faces between the grips.
GLYPHS = [
    ["x.x", ".x.", ".x.", "x.x"],
    [".x.", "xx.", ".x.", ".xx"],
    ["x..", "xx.", "x.x", "x.."],
    [".x.", "x.x", ".x.", ".x."],
]


def paint(image, glow, cube, tones):
    put = image.putpixel
    pick = rng(cube.name)
    mat = cube.material
    if mat == "blade_map":
        # One column of the blade: every face takes its cell's colour from the blade's one picture.
        row, col = cube.cell
        for face, u, v, fw, fh in faces(cube):
            for j in range(fh):
                at = row if face == "up" else row + cube.size[1] - 1 if face == "down" else row + j
                for i in range(fw):
                    put((u + i, v + j), tones[(at, col)] + (255,))
        return
    for face, u, v, fw, fh in faces(cube):
        side = face in ("north", "south", "east", "west")
        for j in range(fh):
            for i in range(fw):
                px, py = u + i, v + j
                # World-ish coordinates so neighbouring cubes' grain lines up a little.
                wx = i + (0 if face in ("north", "south") else 7)
                wy = j + int(cube.at[1]) if side else i * 3 + j
                n = lattice(wx, wy, cube.name + face)
                r = pick()
                if mat in ("iron", "rune_iron", "blade_iron", "edge_iron"):
                    tone = 1 + int(n * 2.2 + r * 0.8)
                    if mat == "edge_iron":
                        tone = min(4, tone + 1)
                    if face == "down" or (side and j == fh - 1 and fh > 2):
                        tone = max(0, tone - 1)
                    if side and (i == 0 or i == fw - 1) and fw > 2:
                        tone = max(0, tone - 1)
                    colour = IRON[min(4, tone)]
                    # Rust scale: small patches (two noises multiplied, so they stay islands) and the odd ochre fleck.
                    rust = lattice(wx * 1.7 + 11, wy * 1.3, cube.name + face + "rust")                         * lattice(wx * 0.7, wy * 0.5 + 5, cube.name + "rust2")
                    limit = {"iron": 0.42, "rune_iron": 0.5, "blade_iron": 0.46, "edge_iron": 0.6}[mat]
                    if rust > limit:
                        depth = min(3, int((rust - limit) / (1 - limit) * 6 + r))
                        colour = RUST[depth]
                    elif rust > limit - 0.06 and r > 0.7:
                        colour = RUST[0]
                    if r > 0.992:
                        colour = RUST[4]
                elif mat == "sinew":
                    band = (i + j) % 3
                    colour = SINEW[[1, 2, 3][band] - (1 if face in ("up", "down") else 0)]
                    if r > 0.9:
                        colour = SINEW[4]
                    if side and j == fh - 1:
                        colour = SINEW[0]
                elif mat == "flesh":
                    tone = 1 + int(n * 2.4 + r * 0.6)
                    colour = FLESH[min(4, tone)]
                    if r > 0.93:
                        colour = FLESH[4]
                    if lattice(wx * 2, wy, cube.name + "vein") > 0.78:
                        colour = FLESH[0]
                else:  # amber, amber_body: waxy cream with grey banding across the body
                    band = (wy + (j if not side else 0)) % 4
                    tone = 3 if band else 2
                    if n > 0.7:
                        tone = 4
                    if n < 0.22:
                        tone -= 1
                    if side and j == fh - 1:
                        tone = max(1, tone - 1)
                    colour = AMBER[max(0, tone)]
                put((px, py), colour + (255,))
        if mat == "rune_iron" and face in ("north", "south"):
            carve_runes(image, glow, u, v, fw, fh, 0 if face == "north" else 2)
        if mat == "amber_body" and side:
            carve_whale(image, glow, face, u, v, fw, fh)


def carve_runes(image, glow, u, v, fw, fh, offset):
    """Glyphs cut down a broad face of the shaft: a dark groove on the texture, the same pixels lit on the glow sheet."""
    j = 1
    index = offset
    while j + 4 <= fh - 1:
        glyph = GLYPHS[index % len(GLYPHS)]
        for gy, row in enumerate(glyph):
            for gx, cell in enumerate(row):
                if cell == "x" and gx < fw:
                    p = (u + gx, v + j + gy)
                    image.putpixel(p, GROOVE + (255,))
                    hot = (gx == 1) or gy in (1, 2)
                    glow.putpixel(p, (RUNE_CORE if hot and index % 2 == 0 else RUNE_LIT) + (255,))
        j += 5
        index += 1


def carve_whale(image, glow, face, u, v, fw, fh):
    """The carved whale's eye and a red rune band round its body, as the scrimshaw's whale bears them."""
    if face in ("west", "east"):
        image.putpixel((u + 1, v + 0), (48, 36, 34, 255))
    row = v + 2
    for i in range(fw):
        if (i + (0 if face in ("north", "south") else 1)) % 2 == 0:
            image.putpixel((u + i, row), GROOVE + (255,))
            glow.putpixel((u + i, row), RUNE_LIT + (255,))


# ---------------------------------------------------------------- outputs
def floats(*values):
    return ", ".join(f"{float(value):.10g}F" for value in values)


def java_text(all_cubes, glow_uv):
    lines = {"shaft": [], "head": []}
    for cube in all_cubes:
        w, h, d = cube.size
        box = f"texOffs({cube.uv[0]}, {cube.uv[1]}).addBox({floats(*cube.at, w, h, d)})"
        if cube.origin is None:
            pose = "PartPose.ZERO"
        else:
            pose = f"PartPose.offsetAndRotation({floats(*cube.origin, 0, 0, cube.rotation)})"
        lines[cube.part].append(f'\t\t{cube.part}.addOrReplaceChild("{cube.name}", CubeListBuilder.create().{box},\n'
                                f"\t\t\t\t{pose});")
    shaft = "\n".join(lines["shaft"])
    head = "\n".join(lines["head"])
    return f"""// Generated by tools/model_export/living_harpoon.py. Do not edit; change the generator and run it again.
package {PACKAGE};

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * The Living Harpoon (2026-12-10): {{@code shaft}} is all that stays in the hands; {{@code head}} (shank, collar and the
 * one-sided bearded blade) is hidden while the head is out on its chain and drawn alone by the head entity.
 */
public class LivingHarpoonModel extends Model {{
\tpublic static final ModelLayerLocation LAYER = new ModelLayerLocation(Hemomancy.rloc("living_harpoon"), "main");
\t/** Model pixels: the shaft's axis, and where the shank leaves the tissue at the socket (the chain's end on a head). */
\tpublic static final float AXIS_X = {floats(CX)}, AXIS_Z = {floats(CZ)}, SHANK_BASE_Y = {floats(-58)};
\t/** Model pixels: the point's tip. */
\tpublic static final float TIP_Y = {floats(TIP)};
\t/**
\t * Model pixels: where the surface meets a lodged head. In a body the point, belly and beard are in and the beard's
\t * heel, collar and shank stand out; in a block the point and belly are in and the beard hooks at the face.
\t */
\tpublic static final float BODY_SURFACE_Y = {floats(BODY_SURFACE_Y)}, BLOCK_SURFACE_Y = {floats(BLOCK_SURFACE_Y)};
\t/** Model pixels: the top of the living tissue in the socket, where the head seats and the chain leaves the shaft. */
\tpublic static final float SOCKET_Y = {floats(SOCKET_Y)};
\t/** The runes' glow sheet: the middle of one lit rune pixel (0..1), for glowing lines drawn on the shaft. */
\tpublic static final float GLOW_U = {floats(glow_uv[0])}, GLOW_V = {floats(glow_uv[1])};
\t/** The way the bearded blade's edge faces in the model, a unit along Z (its straight back faces the other way). */
\tpublic static final float EDGE_Z = {floats(EDGE_SIGN)};

\tprivate final ModelPart shaft;
\tprivate final ModelPart head;

\tpublic LivingHarpoonModel(ModelPart root) {{
\t\tsuper(RenderType::entityCutoutNoCull);
\t\tthis.shaft = root.getChild("shaft");
\t\tthis.head = root.getChild("head");
\t}}

\tpublic static LayerDefinition createLayers() {{
\t\tMeshDefinition mesh = new MeshDefinition();
\t\tPartDefinition root = mesh.getRoot();
\t\tPartDefinition shaft = root.addOrReplaceChild("shaft", CubeListBuilder.create(), PartPose.ZERO);
\t\tPartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
{shaft}
{head}
\t\treturn LayerDefinition.create(mesh, {SHEET[0]}, {SHEET[1]});
\t}}

\t/** Draws the shaft, and the head with it unless {{@code headOut}}. */
\tpublic void render(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, boolean headOut) {{
\t\tshaft.render(poseStack, buffer, light, overlay, color);
\t\tif (!headOut) head.render(poseStack, buffer, light, overlay, color);
\t}}

\t/** Draws the head alone, as the thrown head entity carries it. */
\tpublic void renderHead(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {{
\t\thead.render(poseStack, buffer, light, overlay, color);
\t}}

\t@Override
\tpublic void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {{
\t\trender(poseStack, buffer, light, overlay, color, false);
\t}}
}}
"""


def bbmodel_text(all_cubes, png):
    """A Blockbench copy (Y up) to open and look at; the generator stays the source."""
    elements, groups = [], {"shaft": [], "head": []}
    for cube in all_cubes:
        w, h, d = cube.size
        x0, y0, z0 = cube.at
        ox, oy, oz = cube.origin or (0.0, 0.0, 0.0)
        frm = [ox + x0, -(oy + y0 + h), oz + z0]
        to = [ox + x0 + w, -(oy + y0), oz + z0 + d]
        element_id = str(uuid.UUID(int=zlib.crc32(cube.name.encode()) << 96 | zlib.crc32(cube.name[::-1].encode())))
        elements.append({"name": cube.name, "box_uv": True, "from": frm, "to": to,
                         "origin": [ox, -oy, oz], "rotation": [0, 0, -math.degrees(cube.rotation)],
                         "uv_offset": list(cube.uv), "type": "cube", "uuid": element_id})
        groups[cube.part].append(element_id)
    outliner = [{"name": part, "origin": [0, 0, 0], "uuid": str(uuid.UUID(int=zlib.crc32(part.encode()))),
                 "children": children} for part, children in groups.items()]
    data = {"meta": {"format_version": "4.5", "model_format": "modded_entity", "box_uv": True},
            "name": "living_harpoon", "resolution": {"width": SHEET[0], "height": SHEET[1]},
            "elements": elements, "outliner": outliner,
            "textures": [{"name": "model_living_harpoon.png", "width": SHEET[0], "height": SHEET[1],
                          "source": "data:image/png;base64," + base64.b64encode(png).decode()}]}
    return json.dumps(data, indent=1) + "\n"


def png_bytes(image):
    out = io.BytesIO()
    image.save(out, format="PNG", optimize=False)
    return out.getvalue()


def chain_sheet():
    """The chain's 32x16 sheet: wet blood on the left (near white, so each link's colour gives the hue as it darkens),
    rusted hematic iron on the right (drawn at its own colours, a link's tint only warming it)."""
    image = Image.new("RGBA", (32, 16), (0, 0, 0, 255))
    pick = rng("chain")
    for y in range(16):
        for x in range(16):
            n = lattice(x * 1.3, y * 1.3, "wet")
            r = pick()
            value = 205 + int(n * 40)
            if r > 0.93:
                value = 255
            if lattice(x * 2, y * 2, "clot") > 0.8:
                value = 150
            image.putpixel((x, y), (value, value, value, 255))
            tone = 1 + int(lattice(x, y, "iron") * 2.4 + r * 0.6)
            colour = IRON[min(4, tone)]
            rust = lattice(x * 1.6, y * 1.6, "chainrust") * lattice(x * 0.6 + 3, y * 0.6, "chainrust2")
            if rust > 0.40:
                colour = RUST[min(3, int((rust - 0.40) * 9 + r))]
            elif r > 0.985:
                colour = RUST[4]
            image.putpixel((16 + x, y), colour + (255,))
    return image


def sprite():
    """The harpoon's particle sprite (models/item/living_harpoon.json), hand-pixelled at 16x16; the break and use specks
    are cut from it. Every slot, the hands, the ground and item frames draw the 3D model. The bearded blade fills the
    upper right (its straight back on the upper left, the dark hole by it, the belly and the beard hanging toward the
    socket on the lower right, the honed line pale round its open edge over a mid tone), and a short stub of the shaft
    (collar, living tissue, sinew whipping) runs off the lower left corner. One-pixel dark outline, as the mod's tools."""
    rows = [
        ".............o..",
        "............oho.",
        "...........okho.",
        "..........okmmho",
        ".........okommho",
        "........okombmho",
        ".......okmmbmho.",
        "......okmmbbmho.",
        ".....okhhhmmho..",
        "....okhooohho...",
        "...okho.ohho....",
        "..ocCco.oho.....",
        ".ofFio...o......",
        "oSsio...........",
        "sSso............",
        "Sso.............",
    ]
    palette = {"o": OUTLINE, "k": IRON[1], "b": IRON[2], "m": HONED[0], "h": HONED[2], "r": RUST[2], "c": IRON[3],
               "C": IRON[4], "i": IRON[2], "f": FLESH[2], "F": FLESH[3], "s": SINEW[2], "S": SINEW[3]}
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell in palette:
                image.putpixel((x, y), palette[cell] + (255,))
    return image


def lit_pixel(glow):
    """The middle of the first plain lit rune pixel on the glow sheet, as 0..1 coordinates."""
    for v in range(SHEET[1]):
        for u in range(SHEET[0]):
            if glow.getpixel((u, v))[:3] == RUNE_LIT:
                return (u + 0.5) / SHEET[0], (v + 0.5) / SHEET[1]
    raise AssertionError("no lit rune pixel")


def build():
    all_cubes = cubes()
    pack(all_cubes)
    image = Image.new("RGBA", SHEET, (0, 0, 0, 0))
    glow = Image.new("RGBA", SHEET, (0, 0, 0, 0))
    tones = blade_tones()
    for cube in all_cubes:
        paint(image, glow, cube, tones)
    texture = png_bytes(image)
    return {
        JAVA: java_text(all_cubes, lit_pixel(glow)).encode("utf-8"),
        TEXTURE: texture,
        RUNES: png_bytes(glow),
        CHAIN: png_bytes(chain_sheet()),
        SPRITE: png_bytes(sprite()),
        BBMODEL: bbmodel_text(all_cubes, texture).encode("utf-8"),
    }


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
        parser.exit(1, "Stale Living Harpoon output:\n" + "\n".join(stale) + "\n")
    print("Verified" if args.check else "Exported", "the Living Harpoon.")


if __name__ == "__main__":
    main()
