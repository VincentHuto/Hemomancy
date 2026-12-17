"""Bake the two editable Vesper projects into the rider and Evening Star rigs."""
from base64 import b64decode
from copy import deepcopy
from io import BytesIO
import json
import re

from PIL import Image

from export_choir_keeper_java import ASSETS, ROOT, export_mesh, floats, resolve_outliner

ART = ROOT / "docs/art/vesper_npc"
PACKAGE = "com.vincenthuto.hemomancy.client.model.entity.boss.endgame"
JAVA = ROOT / "src/main/java" / PACKAGE.replace(".", "/")
TEXTURES = ASSETS / "textures/entity/boss/endgame"


def load(name):
    project = json.loads((ART / (name + ".bbmodel")).read_text(encoding="utf-8"))
    if "groups" in project:
        resolve_outliner(project)
    texture, = project["textures"]
    png = b64decode(texture["source"].split(",", 1)[1], validate=True)
    if png != (ART / texture["name"]).read_bytes():
        raise ValueError(f"{name}: embedded atlas differs from the external PNG")
    return project, png


def bone(name, origin, children=(), rotation=(0, 0, 0)):
    return dict(name=name, origin=list(origin), rotation=list(rotation), children=list(children))


def child(parent, name):
    found, = (node for node in parent["children"] if isinstance(node, dict) and node["name"] == name)
    return found


def groups(node):
    yield node
    for nested in node["children"]:
        if isinstance(nested, dict):
            yield from groups(nested)


def translate(node, elements, delta):
    def shift(point):
        return [a + b for a, b in zip(point, delta)]

    for group in groups(node):
        group["origin"] = shift(group["origin"])
        for key in (k for k in group["children"] if isinstance(k, str)):
            e = elements[key]
            for prop in ("origin", "from", "to"):
                e[prop] = shift(e[prop])


def move_to(parent, next_parent, element):
    parent["children"].remove(element)
    next_parent["children"].append(element)


def bind_cloth(body, elements):
    cloak = child(body, "cloak")
    cloak["name"] = "ClothBack"
    upper = bone("ClothBack1", (0, cloak["origin"][1] - 3, 5.75))
    tails = bone("ClothBack2", (0, cloak["origin"][1] - 19, 9.25))
    cloak["children"].append(upper)
    upper["children"].append(tails)
    for name, target in (("leftCloakPanel", "ClothBackR2"), ("rightCloakPanel", "ClothBackL2")):
        panel = child(cloak, name)
        panel["name"] = target
        move_to(cloak, tails, panel)
        if target == "ClothBackL2":
            hem, = (k for k in panel["children"] if "weight of" in elements[k]["name"])
            tip = bone("ClothBackL3", (4.25, panel["origin"][1] - 9, 12.75))
            panel["children"].append(tip)
            move_to(panel, tip, hem)
    for cube in list(cloak["children"]):
        if isinstance(cube, str) and ("Upper cloak" in elements[cube]["name"] or
                                     "cloak outer fold" in elements[cube]["name"]):
            move_to(cloak, upper, cube)
    child(body, "leftCoatSkirt")["name"] = "SideclothL1"
    child(body, "rightCoatSkirt")["name"] = "SideclothL5"


def bind_limbs(whole, body, elements, seated):
    # The Blockbench labels are view-side. Java limb names are anatomical.
    sides = (("right", "left"), ("left", "right"))
    arms = [(side, child(body, authored + "Arm"), authored) for side, authored in sides]
    for side, arm, authored in arms:
        shoulder = child(arm, authored + "Shoulder")
        elbow = child(shoulder, authored + "Elbow")
        hand = child(elbow, authored + "Hand")
        arm["name"] = side + "Arm"
        shoulder["name"] = "rShoulder" if side == "right" else "lShoulder" if seated else "rShoulder2"
        elbow["name"] = "rElbow" if side == "right" else "lElbow" if seated else "rElbow2"
        hand["name"] = side + "Grip"
        sign = 1 if side == "left" else -1
        hand["origin"] = [sign * 11.5, hand["origin"][1] - 1.75, -0.75]
        if seated:
            arm["rotation"] = [10, 0, sign * 6]
            elbow["rotation"] = [38 if side == "right" else 52, 0, 0]

    # Resolve both authored legs before swapping names.
    legs = [(side, child(whole, authored + "Leg"), authored) for side, authored in sides]
    for side, leg, authored in legs:
        knee = child(leg, authored + "Boot")
        leg["name"], knee["name"] = side + "Leg", side + "Leg2"
        ankle = bone(side + "Boot", (leg["origin"][0], 3, 0))
        knee["children"].append(ankle)
        for key in list(knee["children"]):
            if isinstance(key, str) and elements[key]["name"].endswith(
                    ("toe of riding boot", "segmented iron sabaton", "worn sole")):
                move_to(knee, ankle, key)
        if seated:
            leg["rotation"] = [75, 0, 0]
            knee["rotation"] = [-81, 0, 0]
    return [arm for _, arm, _ in arms]


def rig(project, seated):
    whole, = project["outliner"]
    body = child(whole, "body")
    elements = {e["uuid"]: e for e in project["elements"]}
    bind_cloth(body, elements)
    arms = bind_limbs(whole, body, elements, seated)
    if not seated:
        return

    head = child(body, "head")
    head["name"] = "head2"
    rider = bone("vesper", (0, 0, 0))
    whole["children"].append(rider)
    for limb in (head, *arms):
        move_to(body, rider, limb)
    for name in ("body", "leftLeg", "rightLeg"):
        move_to(whole, rider, child(whole, name))
    child(body, "ClothBack")["rotation"] = [23, 0, 0]
    for side in ("SideclothL1", "SideclothL5"):
        child(body, side)["rotation"] = [67, 0, 0]
    translate(rider, elements, (0.2643, 42.625, -7.5))
    # Existing transformation keys are relative to the mounted rider's pivot.
    whole["origin"] = [-1.25, 35, -17.95]
    rider["origin"] = [0.2643, 73.7953, -7.2982]


def copy_hood(hooded, evening):
    source = deepcopy(child(child(child(hooded["outliner"][0], "body"), "head"), "hood"))
    head = child(child(evening["outliner"][0], "body"), "head")
    members = set(source["children"])
    copied = [deepcopy(e) for e in hooded["elements"] if e["uuid"] in members]
    source_elements = {e["uuid"]: e for e in copied}
    # Hide the revealed face behind the black lining until the hood lifts.
    lining, = (e for e in copied if e["name"] == "Recessed faceless hood interior")
    for prop in ("from", "to", "origin"):
        lining[prop][2] -= 0.75
    for e in copied:
        for f in e["faces"].values():
            f["uv"][0] += 256
            f["uv"][2] += 256
    offset = head["origin"][1] - source["origin"][1]
    translate(source, source_elements, (0, offset, 0))
    outer = bone("hood2", source["origin"])
    fold = bone("hood3", source["origin"])
    point = bone("hood4", source["origin"])
    for group, text in ((outer, "Folded cowl and hood back"), (fold, "Drawn hood over brow"),
                        (point, "Point over crown of hood")):
        key, = (key for key in source["children"] if source_elements[key]["name"] == text)
        move_to(source, group, key)
    source["children"].append(outer)
    outer["children"].append(fold)
    fold["children"].append(point)
    head["children"].append(source)
    evening["elements"].extend(copied)


def export_fire_animation(project):
    crown = child(child(child(project["outliner"][0], "body"), "head"), "crown")
    effects = child(crown, "Burning crown")
    animated = {g["uuid"]: g for g in groups(effects)}
    for g in animated.values():
        g["name"] = re.sub(r"[^a-z0-9]+", "_", g["name"].lower()).strip("_")
    animation, = (a for a in project["animations"] if a["name"] == "Burning Crown")
    lines = [
        f"package {PACKAGE};", "",
        "import net.minecraft.client.animation.AnimationChannel;",
        "import net.minecraft.client.animation.AnimationDefinition;",
        "import net.minecraft.client.animation.Keyframe;",
        "import net.minecraft.client.animation.KeyframeAnimations;", "",
        "/** Generated from the Evening Star's Burning Crown Blockbench timeline. */",
        "final class VesperBurningCrownAnimation {",
        "    static final AnimationDefinition LOOP = AnimationDefinition.Builder",
        f"            .withLength({floats((animation['length'],))}).looping()",
    ]
    for uuid, track in animation["animators"].items():
        name = animated[uuid]["name"]
        for channel, vector in (("position", "posVec"), ("rotation", "degreeVec"), ("scale", "scaleVec")):
            keys = [k for k in track["keyframes"] if k["channel"] == channel]
            if not keys:
                continue
            lines.append(f'            .addAnimation("{name}", new AnimationChannel(AnimationChannel.Targets.{channel.upper()},')
            for i, key in enumerate(keys):
                point, = key["data_points"]
                x, y, z = (float(point.get(axis, 0)) for axis in "xyz")
                values = (-x, y, -z) if channel == "rotation" else (x, y, z)
                interp = key["interpolation"].upper()
                end = "))" if i == len(keys) - 1 else ","
                lines.append(f"                    new Keyframe({floats((key['time'],))}, "
                             f"KeyframeAnimations.{vector}({floats(values)}), "
                             f"AnimationChannel.Interpolations.{interp}){end}")
    lines.extend(["            .build();", "", "    private VesperBurningCrownAnimation() {}", "}", ""])
    (JAVA / "VesperBurningCrownAnimation.java").write_text("\n".join(lines), encoding="utf-8")
    return {key for g in animated.values() for key in g["children"] if isinstance(key, str)}


def save_mesh(project, name):
    project["outliner"] = [bone("root", (0, 24, 0), project["outliner"])]
    (JAVA / (name + ".java")).write_text(export_mesh(
        project, package=PACKAGE, mesh_name=name, source="tools/model_export/export_vesper_java.py",
        split_parts=True,
    ), encoding="utf-8")


def main():
    hooded, rider_png = load("VesperNpc")
    evening, evening_png = load("VesperEveningStarUnhooded")
    copy_hood(hooded, evening)
    rig(hooded, seated=True)
    rig(evening, seated=False)
    effects = export_fire_animation(evening)
    evening["resolution"]["width"] = 512
    save_mesh(hooded, "VesperRiderMesh")
    save_mesh(evening, "VesperEveningStarMesh")
    (TEXTURES / "vesper_rider.png").write_bytes(rider_png)
    atlas = Image.new("RGBA", (512, 256))
    atlas.paste(Image.open(BytesIO(evening_png)), (0, 0))
    atlas.paste(Image.open(BytesIO(rider_png)), (256, 0))
    atlas.save(TEXTURES / "vesper_evening_star_redesign.png")

    lines = Image.new("RGBA", atlas.size)
    for element in evening["elements"]:
        if element["uuid"] in effects:
            continue
        for face in element["faces"].values():
            u, v, U, V = face["uv"]
            for x in range(min(u, U), max(u, U)):
                for y in range(min(v, V), max(v, V)):
                    r, g, b, a = atlas.getpixel((x, y))
                    if a and r >= 90 and r > 1.6 * g and r > 1.6 * b:
                        lines.putpixel((x, y), (r, g, b, a))
    lines.save(TEXTURES / "vesper_evening_star_redesign_lines.png")


if __name__ == "__main__":
    main()
