"""Build the People's Steeple with its telescoping hilt from the first version.

Reads PeoplesSteeple.v1.bbmodel (never changed) and writes PeoplesSteeple.bbmodel and peoples_steeple.png beside it.

The hilt: the grip splits into a fixed upper grip (under the guard) and a lower assembly (lower grip, binding, crown,
bell pommel, pommel point). Two verdigris sleeves, an outer one a little wider than the inner, ride hidden inside the
grip when the sword is a greatsword (Y 2 to 16, inside cubes three wide). Drawn out, the lower assembly drops 20 px,
the inner sleeve 14 and the outer 4, so the haft between the grips is the outer sleeve above the inner, and a
silver butt spike slides 4 px further out of the bell pommel. The flat flame planes stay as a hidden group: the game
draws the flame with a shader.

The game reads the same numbers from tools/model_export/peoples_steeple.py, which bakes this file.

Run:  python -I outputs/peoples-steeple/build_peoples_steeple.py
"""

import base64
import colorsys
import copy
import io
import json
import uuid
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "PeoplesSteeple.v1.bbmodel"
OUT = HERE / "PeoplesSteeple.bbmodel"
PNG = HERE / "peoples_steeple.png"
NS = uuid.UUID("2b7f6c0e-41a5-4d0e-9c55-6a1f0f4e7a21")

# The hilt's travel, Blockbench pixels (down is negative Y), and its timing (ticks).
LOWER_DROP, INNER_DROP, OUTER_DROP, SPIKE_EXTRA = 20, 14, 4, 4
TICKS = 12
UNLOCK_END, SLIDE_END = 3, 10

# New cubes: name, from, to, uv offset, inflate, group.
SLEEVES = [
    ("Outer sleeve", [-1, 2, -1], [1, 16, 1], [0, 60], 0.25, "Outer sleeve"),
    ("Inner sleeve", [-1, 2, -1], [1, 16, 1], [10, 60], 0.0, "Inner sleeve"),
    ("Butt spike", [-0.5, 1, -0.5], [0.5, 4, 0.5], [20, 60], 0.0, "Butt spike"),
]
UPPER = ["Upper two-hand grip", "Ferrule"]
LOWER = ["Pommel point", "Bell pommel", "Pommel crown", "Lower two-hand grip"]
BINDING = ["Grip binding"]


def uid(name):
    return str(uuid.uuid5(NS, name))


def box_faces(u, v, w, h, d):
    return {
        "north": {"uv": [u + d, v + d, u + d + w, v + d + h], "texture": 0},
        "east": {"uv": [u, v + d, u + d, v + d + h], "texture": 0},
        "south": {"uv": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], "texture": 0},
        "west": {"uv": [u + d + w, v + d, u + 2 * d + w, v + d + h], "texture": 0},
        "up": {"uv": [u + d + w, v + d, u + d, v], "texture": 0},
        "down": {"uv": [u + d + 2 * w, v, u + d + w, v + d], "texture": 0},
    }


def sample_ramp(image, element):
    """The colours of an element's north face, darkest to lightest."""
    u, v = element["uv_offset"]
    w, h, d = (int(element["to"][i] - element["from"][i]) for i in range(3))
    colours = {image.getpixel((x, y))[:3] for x in range(u + d, u + d + w) for y in range(v + d, v + d + h)
               if image.getpixel((x, y))[3] > 0}
    return sorted(colours, key=lambda c: colorsys.rgb_to_hls(*(k / 255 for k in c))[1])


def paint_box(image, u, v, w, h, d, painter):
    """Paints every face of a box-UV cube; painter(face, column, row, width, height) gives a colour."""
    for face, rect in box_faces(u, v, w, h, d).items():
        x0, y0, x1, y1 = rect["uv"]
        xa, xb = sorted((x0, x1))
        ya, yb = sorted((y0, y1))
        for x in range(int(xa), int(xb)):
            for y in range(int(ya), int(yb)):
                image.putpixel((x, y), painter(face, x - xa, y - ya, xb - xa, yb - ya) + (255,))


def pick(ramp, t):
    return ramp[max(0, min(len(ramp) - 1, round(t * (len(ramp) - 1))))]


def sleeve_painter(verdigris, silver, lighter):
    def paint(face, col, row, width, height):
        if face in ("up", "down"):
            return pick(silver, .55)
        # Silver bands two rows deep at each end of the tube; a seam of light down one edge.
        if row < 2 or row >= height - 2:
            return pick(silver, .85 if row in (0, height - 1) else .6)
        shade = .35 + .45 * (col / max(1, width - 1)) + (.12 if lighter else 0)
        if (row + col * 3) % 7 == 0:
            shade -= .2
        return pick(verdigris, shade)
    return paint


def spike_painter(silver):
    def paint(face, col, row, width, height):
        return pick(silver, .95 - .4 * (row / max(1, height - 1)) if face not in ("up", "down") else .7)
    return paint


_KEYS = __import__("itertools").count()


def keyframe(channel, time, x, y, z, interpolation="catmullrom"):
    return {"channel": channel, "data_points": [{"x": f"{x:g}", "y": f"{y:g}", "z": f"{z:g}"}],
            "uuid": uid(f"keyframe {next(_KEYS)}"), "time": round(time, 4), "color": -1,
            "interpolation": interpolation}


def frames(direction):
    """(tick, lower, inner, outer, spike, turn, binding scale) for extend; retract runs the same backwards."""
    rows = [
        (0, 0, 0, 0, 0, 0, 1),
        (UNLOCK_END, 0, 0, 0, 0, 90, 1),
        (6, -LOWER_DROP * .55, -INNER_DROP * .55, -OUTER_DROP * .9, 0, 90, 1),
        (9, -LOWER_DROP - 1, -INNER_DROP - 1, -OUTER_DROP, 0, 90, 1),
        (SLIDE_END, -LOWER_DROP, -INNER_DROP, -OUTER_DROP, 0, 90, 1),
        (11, -LOWER_DROP, -INNER_DROP, -OUTER_DROP, -SPIKE_EXTRA * .7, 90, 1.15),
        (TICKS, -LOWER_DROP, -INNER_DROP, -OUTER_DROP, -SPIKE_EXTRA, 90, 1),
    ]
    if direction == "retract":
        rows = [(TICKS - t,) + tuple(rest) for t, *rest in reversed(rows)]
    return rows


def animation(name, groups, direction):
    animators = {}
    tracks = {"Lower assembly": 1, "Inner sleeve": 2, "Outer sleeve": 3}
    for group_name, column in tracks.items():
        animators[groups[group_name]] = {"name": group_name, "type": "bone", "keyframes": [
            keyframe("position", t / 20, 0, row[column - 1], 0) for t, *row in frames(direction)]}
    animators[groups["Lower assembly"]]["keyframes"] += [
        keyframe("rotation", t / 20, 0, row[4], 0) for t, *row in frames(direction)]
    animators[groups["Butt spike"]] = {"name": "Butt spike", "type": "bone", "keyframes": [
        keyframe("position", t / 20, 0, row[0] + row[3], 0) for t, *row in frames(direction)]}
    animators[groups["Binding"]] = {"name": "Binding", "type": "bone", "keyframes": [
        keyframe("scale", t / 20, row[5], 1, row[5]) for t, *row in frames(direction)]}
    return {"uuid": uid(name), "name": name, "loop": "once", "override": False, "length": TICKS / 20,
            "snapping": 20, "selected": False, "anim_time_update": "", "blend_weight": "", "start_delay": "",
            "loop_delay": "", "animators": animators}


def main():
    project = json.loads(SOURCE.read_text(encoding="utf-8"))
    texture = project["textures"][0]
    image = Image.open(io.BytesIO(base64.b64decode(texture["source"].split(",", 1)[1]))).convert("RGBA")
    by_name = {e["name"]: e for e in project["elements"]}
    verdigris = sample_ramp(image, by_name["Lower two-hand grip"])
    silver = sample_ramp(image, by_name["Long lancet blade"])

    for name, start, end, (u, v), inflate, _ in SLEEVES:
        w, h, d = (int(end[i] - start[i]) for i in range(3))
        element = copy.deepcopy(by_name["Lower two-hand grip"])
        element.update(name=name, uuid=uid(name), **{"from": start, "to": end}, origin=list(start),
                       uv_offset=[u, v], faces=box_faces(u, v, w, h, d))
        if inflate:
            element["inflate"] = inflate
        project["elements"].append(element)
        by_name[name] = element
        painter = spike_painter(silver) if name == "Butt spike" else sleeve_painter(verdigris, silver,
                                                                                   name == "Inner sleeve")
        paint_box(image, u, v, w, h, d, painter)

    template = next(g for g in project["groups"] if g["name"] == "Consecrated copper grip")

    def group(name, origin, children):
        g = copy.deepcopy(template)
        g.update(name=name, uuid=uid("group " + name), origin=origin)
        project["groups"].append(g)
        return {"uuid": g["uuid"], "isOpen": True, "children": children}

    ids = lambda names: [by_name[n]["uuid"] for n in names]
    binding = group("Binding", [0, 9.5, 0], ids(BINDING))
    lower = group("Lower assembly", [0, 5, 0], ids(LOWER) + [binding])
    upper = group("Upper grip", [0, 12, 0], ids(UPPER))
    outer = group("Outer sleeve", [0, 9, 0], ids(["Outer sleeve"]))
    inner = group("Inner sleeve", [0, 9, 0], ids(["Inner sleeve"]))
    spike = group("Butt spike", [0, 2.5, 0], ids(["Butt spike"]))
    project["groups"] = [g for g in project["groups"] if g["name"] != "Consecrated copper grip"]
    project["outliner"] = [n for n in project["outliner"] if n["uuid"] != template["uuid"]]
    project["outliner"] = [upper, lower, outer, inner, spike] + project["outliner"]
    for g in project["groups"]:
        if g["name"] == "Cleansing ghostflame":
            g["visibility"] = False
            g["export"] = False
    for e in project["elements"]:
        if e["name"] in ("Low left flame", "High right flame", "Flame beyond the spire", "Left ember", "Right ember",
                         "Edge-on wisp"):
            e["visibility"] = False

    groups = {g["name"]: g["uuid"] for g in project["groups"]}
    project["animations"] = [animation("extend", groups, "extend"), animation("retract", groups, "retract")]

    buffer = io.BytesIO()
    image.save(buffer, "PNG")
    texture["source"] = "data:image/png;base64," + base64.b64encode(buffer.getvalue()).decode()
    image.save(PNG)
    OUT.write_text(json.dumps(project, indent=1), encoding="utf-8")
    print(f"wrote {OUT.name} ({len(project['elements'])} cubes, 2 animations) and {PNG.name}")


if __name__ == "__main__":
    main()
