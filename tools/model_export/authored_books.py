"""Export the authored Blockbench books, preserving their per-face UVs and animation keys."""

import base64
import json
import math
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/vincenthuto/hemomancy/client/model/item/book/AuthoredBookAssets.java"
TEXTURES = ROOT / "src/main/resources/assets/hemomancy/textures/entity/book"
BOOKS = ("liber_sanguinum", "liber_immaculatus", "book_of_observances", "harbinger_assignment_ledger", "mnemonic_folio")
CLIPS = ("open", "close", "page_forward", "page_backward")

# Blockbench corners in top-right, top-left, bottom-left, bottom-right UV order.
# Axes become (y, z, x) in Java so the open book faces +x and its foot points +y.
FACES = {
    "north": ("DOWN", (0, 1, 0), (1, 1, 0), (1, 0, 0), (0, 0, 0)),
    "south": ("UP", (1, 1, 1), (0, 1, 1), (0, 0, 1), (1, 0, 1)),
    "east": ("SOUTH", (1, 1, 0), (1, 1, 1), (1, 0, 1), (1, 0, 0)),
    "west": ("NORTH", (0, 1, 1), (0, 1, 0), (0, 0, 0), (0, 0, 1)),
    "up": ("EAST", (1, 1, 0), (0, 1, 0), (0, 1, 1), (1, 1, 1)),
    "down": ("WEST", (1, 0, 1), (0, 0, 1), (0, 0, 0), (1, 0, 0)),
}


def axes(vector):
    x, y, z = vector
    return y, z, x


def subtract(a, b):
    return tuple(x - y for x, y in zip(a, b))


def numbers(values):
    out = []
    for value in values:
        decimal = f"{value:.8f}".rstrip("0").rstrip(".")
        out.append(decimal + "F" if decimal not in ("0", "-0") else "0")
    return ", ".join(out)


def method(name):
    return re.sub(r"_([a-z])", lambda m: m[1].upper(), name)


def vector(frame):
    return tuple(float(frame["data_points"][0][axis]) for axis in "xyz")


def rotation(point, angles):
    x, y, z = point
    a, b, c = map(math.radians, angles)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    return x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c), z


def bake_book(name):
    source = ROOT / "outputs" / name.replace("_", "-") / name
    project = json.loads(source.with_suffix(".bbmodel").read_bytes())
    texture = base64.b64decode(project["textures"][0]["source"].split(",", 1)[1])
    assert texture == source.with_suffix(".png").read_bytes()
    assert project["resolution"] == {"width": 128, "height": 128}
    groups = {group["uuid"]: group for group in project["groups"]}
    elements = {cube["uuid"]: cube for cube in project["elements"]}
    clips = {clip["name"]: clip for clip in project["animations"]}
    front = next(group for group in groups.values() if group["name"] == "front_board")
    pivot = front["origin"]
    parts = []
    closed = clips["close"]
    shut_points = []
    lowest = 0

    def poses(group):
        offset = [0, 0, 0]
        angles = group["rotation"].copy()
        for frame in closed["animators"].get(group["uuid"], {}).get("keyframes", []):
            if frame["time"] == closed["length"]:
                target = offset if frame["channel"] == "position" else angles
                for index, value in enumerate(vector(frame)):
                    target[index] += value
        return offset, angles

    def collect(branch, parent_origin, ancestors=()):
        nonlocal lowest
        group = groups[branch["uuid"]]
        origin = group["origin"]
        transforms = ((origin, *poses(group)), *ancestors)
        cubes, children = [], []
        for child in branch["children"]:
            if isinstance(child, dict):
                children.append(collect(child, origin, transforms))
                continue
            cube = elements[child]
            assert not cube["box_uv"] and not any(cube["rotation"])
            start, end = cube["from"], cube["to"]
            lowest = min(lowest, start[1])
            dimensions = subtract(end, start)
            faces = []
            for face, data in cube["faces"].items():
                if data["texture"] is None:
                    continue
                assert not data.get("rotation") and data["texture"] == 0
                normal, *corners = FACES[face]
                converted = [axes(corner) for corner in corners]
                indices = [sum(component << i for i, component in enumerate(corner)) for corner in converted]
                u, v, u2, v2 = data["uv"]
                assert 0 <= u < u2 <= 128 and 0 <= v < v2 <= 128
                assert u2-u == sum(d for d, a, b in zip(dimensions, corners[0], corners[1]) if a != b)
                assert v2-v == sum(d for d, a, b in zip(dimensions, corners[1], corners[2]) if a != b)
                for corner in corners:
                    p = tuple(end[i] if corner[i] else start[i] for i in range(3))
                    for centre, offset, angle in transforms:
                        p = tuple(a + b + c for a, b, c in zip(rotation(subtract(p, centre), angle), centre, offset))
                    shut_points.append((p[0], p[2], pivot[1] - p[1]))
                faces.append(f"                        new Face(Direction.{normal}, new int[] {{{', '.join(map(str, indices))}}}, {u}, {v}, {u2}, {v2})")
            args = numbers((*axes(subtract(start, origin)), *axes(dimensions)))
            cubes.append(f"                cube({args},\n" + ",\n".join(faces) + ")")
        part = group["name"]
        local = numbers((*axes(subtract(origin, parent_origin)), *axes(map(math.radians, group["rotation"]))))
        mesh = ",\n".join(cubes)
        links = ", ".join(f'"{child}", {method(child)}' for child in children)
        cubes_arg = f"List.of(\n{mesh})" if mesh else "List.of()"
        parts.append(f"        var {method(part)} = part({local}, {cubes_arg}, Map.of({links}));")
        return part

    assert len(project["outliner"]) == 1
    top = collect(project["outliner"][0], pivot)
    bounds = [function(point[axis] for point in shut_points) for function in (min, max) for axis in range(3)]
    for index, value in enumerate(bounds):
        if abs(value - round(value)) < 1e-7:
            bounds[index] = round(value)
    tracks = []
    for name_of_clip in CLIPS:
        clip = clips[name_of_clip]
        exported = []
        for uid, animator in clip["animators"].items():
            bone = groups[uid]["name"]
            if bone.startswith("turning_leaf") != name_of_clip.startswith("page_"):
                continue
            for channel in ("rotation", "position"):
                frames = [frame for frame in animator["keyframes"] if frame["channel"] == channel]
                assert all(frame["interpolation"] == "linear" and len(frame["data_points"]) == 1 for frame in frames)
                if not any(any(vector(frame)) for frame in frames):
                    continue
                keys = []
                for frame in frames:
                    values = vector(frame)
                    if channel == "rotation":
                        values = tuple(map(math.radians, values))
                    keys.extend((frame["time"] / clip["length"], *axes(values)))
                exported.append(f'                new Track("{bone}", {str(channel == "position").lower()}, new float[] {{{numbers(keys)}}})')
        tracks.append("new Track[] {\n" + ",\n".join(exported) + "}")
    assets = (
        f"    static final Asset {name.upper()} = new Asset(new float[] {{{numbers(bounds)}}}, "
        f"{numbers([pivot[1] - lowest])}, AuthoredBookAssets::{method(name)});"
    )
    rig = (
        f"    private static AuthoredBookRig {method(name)}() {{\n"
        + "\n".join(parts)
        + f'\n        return new AuthoredBookRig(part(0, 0, 0, 0, 0, 0, List.of(), Map.of("{top}", {method(top)})),\n'
        + "            " + ",\n            ".join(tracks) + ");\n    }"
    )
    return assets, rig, texture


def main():
    fields, rigs = [], []
    for name in BOOKS:
        entry, rig, texture = bake_book(name)
        fields.append(entry)
        rigs.append(rig)
        (TEXTURES / f"{name}.png").write_bytes(texture)
    java = """package com.vincenthuto.hemomancy.client.model.item.book;

import net.minecraft.core.Direction;

import java.util.List;
import java.util.Map;

import static com.vincenthuto.hemomancy.client.model.item.book.AuthoredBookRig.*;

/** Generated by tools/model_export/authored_books.py from the Blockbench projects. */
final class AuthoredBookAssets {
"""
    JAVA.write_text(java + "\n".join(fields) + "\n\n    private AuthoredBookAssets() {}\n\n"
                    + "\n\n".join(rigs) + "\n}\n", encoding="utf-8")
    print(f"Exported {len(BOOKS)} books to {JAVA.name} and their original atlases")


if __name__ == "__main__":
    main()
