"""Build the Living Blade's morph rig: the tame and untamed blade on one rig that
recurves from one form into the other. Writes the Blockbench preview
(docs/art/living_blade/LivingBladeMorph.bbmodel, with baked animations), the
game mesh (LivingBladeMorphMesh.java, with the rig and tuning constants that
LivingBladeMorphPose plays at runtime) and the atlas.

How the morph works
-------------------
The untamed blade is the tame blade with its cross-section mirrored across the
segment centreline (spine and edge swap sides), a stronger bend, and segment 2
one pixel longer. Because every cross-section is symmetric front to back, a
180 degree twist about the blade's long axis IS that mirror. So:

* each blade segment is a bone in one chain (seg1 > seg2 > ... > seg8), resting
  at the tame bend; animation swings each joint to the untamed bend;
* each segment holds two twist bones, one per form, both carrying the same
  twist keyframes. The untamed twist bone rests at 180 degrees, so at every
  moment the two sets of geometry occupy the same space; only the texture
  differs. Each set is shown (scale 1) or hidden (scale 0) and they trade
  places when the segment is edge-on (twist 90), where the change of texture
  is hardest to see;
* the twist runs as a wave from hilt to tip while the bend over-curls, flips
  through a reverse curve and snaps into the new form with a damped wobble.

Inputs (docs/art/living_blade/): LivingBladeTame.bbmodel, LivingBladeUntamed.bbmodel,
living_blade_forms.png (tame atlas on top, untamed atlas 64px below).
Run: python tools/model_export/living_blade_morph.py   (re-run after tuning the constants)
"""

import base64
import copy
import json
import math
import re
import uuid
from pathlib import Path

from export_choir_keeper_java import ASSETS, ROOT, export_mesh, resolve_outliner

HERE = ROOT / "docs/art/living_blade"
OUT = HERE / "LivingBladeMorph.bbmodel"
JAVA = ROOT / "src/main/java/com/vincenthuto/hemomancy/client/model/item/LivingBladeMorphMesh.java"
TEXTURE = ASSETS / "textures/entity/living_blade_forms.png"
FPS = 20  # sampling rate for baked keyframes

# ---- transition tuning (seconds / degrees) ---------------------------------
LEAD = 0.25          # anticipation before the first joint starts moving
LAG = 0.07           # delay per segment: the wave travelling hilt to tip
DUR = 0.80           # time one segment takes to cross over
TAIL = 0.55          # settle time after the last segment lands
PRECURL = (2.0, 0.4)   # anticipation curl amplitude: base + per segment
RECURVE = (5.0, 0.7)   # counter-curl at mid crossing: base + per segment
WOBBLE = (3.0, 0.5)    # overshoot wobble after landing: base + per segment
TWIST_WINDOW = (0.12, 0.82)  # share of a segment's crossing spent twisting
SWAP_FADE = 0.02     # seconds the texture swap takes (both sets coincide)
SETTLE = 0.2         # the landing wobble fades to nothing over the transition's last seconds


def uid():
    return str(uuid.uuid4())


def load(name):
    return json.loads((HERE / name).read_text(encoding="utf-8"))


def seg_of(name):
    if name.startswith("Hematic iron point"):
        return 8
    m = re.search(r" 0(\d)\b", name)
    return int(m.group(1)) if m else 0  # 0 = hilt


def rot2(x, y, deg):
    """Blockbench/three.js Z rotation (positive = counter-clockwise from +Z)."""
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return x * c - y * s, x * s + y * c


def chain(elements):
    """Per segment: (origin xy, bend z) read off the spine element."""
    out = {}
    for e in elements:
        if e["name"].startswith("Living spine"):
            i = seg_of(e["name"])
            out[i] = (tuple(e["origin"][:2]), (e.get("rotation") or [0, 0, 0])[2], e["to"][1] - e["from"][1])
    return out


tame_doc = load("LivingBladeTame.bbmodel")
wild_doc = load("LivingBladeUntamed.bbmodel")
CT, CU = chain(tame_doc["elements"]), chain(wild_doc["elements"])
NSEG = 8

# Joint spans h_i = distance from segment i's origin to segment i+1's origin.
def spans(c):
    h = {}
    for i in range(1, NSEG):
        (x0, y0), th, _ = c[i]
        (x1, y1), _, _ = c[i + 1]
        dx, dy = x1 - x0, y1 - y0
        h[i] = math.hypot(dx, dy)
        # the span must point along the segment's own bend
        ex, ey = rot2(0, h[i], th)
        assert abs(ex - dx) < 0.02 and abs(ey - dy) < 0.02, (i, dx, dy, ex, ey)
    return h

HT, HU = spans(CT), spans(CU)
for i in range(1, NSEG):
    if i != 2:
        assert abs(HT[i] - HU[i]) < 0.01, (i, HT[i], HU[i])
SEG2_GROW = HU[2] - HT[2]               # untamed segment 2 is longer
SEG2_LEN_T, SEG2_LEN_U = CT[2][2], CU[2][2]

# Straight (unbent) frame shared by both forms: all segment pivots on one line.
BASE = CT[1][0]
assert all(abs(a - b) < 1e-4 for a, b in zip(CT[1][0], CU[1][0]))
S = {1: BASE}
for i in range(1, NSEG):
    S[i + 1] = (BASE[0], S[i][1] + HT[i])

TH_T = {i: CT[i][1] for i in CT}
TH_U = {i: CU[i][1] for i in CU}
# joint (relative) bends
REL_T = {i: TH_T[i] - (TH_T[i - 1] if i > 1 else 0) for i in TH_T}
REL_U = {i: TH_U[i] - (TH_U[i - 1] if i > 1 else 0) for i in TH_U}


def straighten(e, c, uv_dv):
    """Move a blade element from its bent world pose into the straight frame."""
    e = copy.deepcopy(e)
    i = seg_of(e["name"])
    if i:
        (ox, oy), th, _ = c[i]
        ex, ey = e["origin"][0] - ox, e["origin"][1] - oy
        lx, ly = rot2(ex, ey, -th)
        nx, ny = S[i][0] + lx, S[i][1] + ly
        dx, dy = nx - e["origin"][0], ny - e["origin"][1]
        e["origin"][0] += dx; e["origin"][1] += dy
        e["from"][0] += dx; e["from"][1] += dy
        e["to"][0] += dx; e["to"][1] += dy
        r = list(e.get("rotation") or [0, 0, 0])
        r[2] = round(r[2] - th, 5)
        e["rotation"] = r
    if uv_dv:
        e["uv_offset"] = [e["uv_offset"][0], e["uv_offset"][1] + uv_dv]
        for f in e["faces"].values():
            f["uv"] = [f["uv"][0], f["uv"][1] + uv_dv, f["uv"][2], f["uv"][3] + uv_dv]
    for f in e["faces"].values():
        f["texture"] = 0
    for k in ("from", "to", "origin"):
        e[k] = [round(v, 5) for v in e[k]]
    return e


tame_els = [straighten(e, CT, 0) for e in tame_doc["elements"]]
wild_els = [straighten(e, CU, 64) for e in wild_doc["elements"]]
for e in wild_els:
    e["name"] = e["name"] + " (untamed)"
    e["uuid"] = uid()

# ---- groups ----------------------------------------------------------------
GROUP_TEMPLATE = copy.deepcopy(tame_doc["groups"][0])
groups, outliner = [], []


def group(name, origin, rotation=(0, 0, 0)):
    g = copy.deepcopy(GROUP_TEMPLATE)
    g.update(name=name, uuid=uid(), origin=[round(v, 5) for v in origin],
             rotation=[round(v, 5) for v in rotation], children=[], isOpen=False)
    groups.append(g)
    return g, {"uuid": g["uuid"], "isOpen": True, "children": []}


root_g, root_o = group("living_blade", (0, 0, 0))
outliner.append(root_o)
hilt_g, hilt_o = group("hilt", (0, 0, 0))
root_o["children"].append(hilt_o)
hilt_t, hilt_t_o = group("hilt_tame", (0, 0, 0))
hilt_u, hilt_u_o = group("hilt_untamed", (0, 0, 0))
hilt_o["children"] += [hilt_t_o, hilt_u_o]
hilt_t_o["children"] = [e["uuid"] for e in tame_els if seg_of(e["name"]) == 0]
hilt_u_o["children"] = [e["uuid"] for e in wild_els if seg_of(e["name"]) == 0]

SEG, TW_T, TW_U = {}, {}, {}
parent_o = root_o
for i in range(1, NSEG + 1):
    pivot = (S[i][0], S[i][1], 0)
    g, o = group(f"seg{i}", pivot, (0, 0, REL_T[i]))
    gt, ot = group(f"seg{i}_tame", pivot)
    gu, ou = group(f"seg{i}_untamed", pivot, (0, 180, 0))
    ot["children"] = [e["uuid"] for e in tame_els if seg_of(e["name"]) == i]
    ou["children"] = [e["uuid"] for e in wild_els if seg_of(e["name"]) == i]
    o["children"] += [ot, ou]
    parent_o["children"].append(o)
    parent_o = o
    SEG[i], TW_T[i], TW_U[i] = g, gt, gu

# ---- motion ----------------------------------------------------------------

def clamp(v, a=0.0, b=1.0):
    return max(a, min(b, v))


def smoother(u):
    u = clamp(u)
    return u * u * u * (u * (u * 6 - 15) + 10)


def crossing(t, i, forward):
    """One segment's state during a crossing. i is 1-based; t from 0.

    Returns bend (degrees, actual joint rotation), twist (0..180 actual),
    grow (0 tame length .. 1 untamed length), shown ('tame' / 'untamed' share).
    """
    k = i - 1
    u = (t - LEAD - LAG * k) / DUR
    s = smoother(u)
    m = s if forward else 1 - s                     # 0 = tame, 1 = untamed
    bend = REL_T[i] + (REL_U[i] - REL_T[i]) * m
    # anticipation: curl a little further into the current form first
    if -0.3 < u < 0.15:
        bend -= (PRECURL[0] + PRECURL[1] * k) * math.sin(math.pi * (u + 0.3) / 0.45)
    # mid crossing: whip through a counter-curve
    if 0 < u < 1:
        bend += (RECURVE[0] + RECURVE[1] * k) * math.sin(math.pi * u)
    # landing: overshoot past the new curve and settle
    if u > 1:
        w = u - 1
        # faded out over the last SETTLE seconds so the blade lands exactly in its form
        fade = 1 - smoother((t - (transition_length() - SETTLE)) / SETTLE)
        bend -= (WOBBLE[0] + WOBBLE[1] * k) * math.exp(-4.0 * w) * math.sin(w * 2 * math.pi * 1.6) * fade
    a, b = TWIST_WINDOW
    tw_s = smoother((u - a) / (b - a))
    twist = 180 * tw_s if forward else 180 * (1 - tw_s)
    # crossing time of the edge-on moment (twist 90)
    u_swap = a + 0.5 * (b - a)
    t_swap = LEAD + LAG * k + DUR * u_swap
    return bend, twist, m, t_swap


def transition_length():
    return LEAD + LAG * (NSEG - 1) + DUR + TAIL


def rest_state(form):
    return {
        "bend": {i: (REL_T if form == "tame" else REL_U)[i] for i in range(1, NSEG + 1)},
        "twist": {i: 0 if form == "tame" else 180 for i in range(1, NSEG + 1)},
        "grow": 0 if form == "tame" else 1,
    }


# ---- keyframe writing --------------------------------------------------------

def bone_kf(channel, t, v, interp="linear"):
    x, y, z = v
    return {"channel": channel, "data_points": [{"x": _n(x), "y": _n(y), "z": _n(z)}],
            "uuid": uid(), "time": round(t, 4), "color": -1, "interpolation": interp}


def _n(v):
    v = round(v, 4)
    if v == 0:
        v = 0.0
    return f"{v:g}"


def seg2_scale(grow, form):
    """Y scale of segment 2's twist bone so its length follows the chain."""
    if form == "tame":
        return 1 + (SEG2_LEN_U / SEG2_LEN_T - 1) * grow
    return SEG2_LEN_T / SEG2_LEN_U + (1 - SEG2_LEN_T / SEG2_LEN_U) * grow


def sample_animation(length, state_at, swaps):
    """state_at(t) -> dict(bend, twist, grow, shown) ; swaps: list of
    (t, segment index or 0 for hilt, new_form) visibility changes.

    Writes Blockbench keyframes. Blockbench applies bone keyframes as
    rotation.x -= kx, rotation.y -= ky, rotation.z += kz, position.y += py.
    """
    frames = [round(n / FPS, 4) for n in range(int(round(length * FPS)) + 1)]
    animators = {}

    def add(g, kf):
        a = animators.setdefault(g["uuid"], {"name": g["name"], "type": "bone", "keyframes": []})
        a["keyframes"].append(kf)

    # visibility timelines: for each bone set, a list of (t, value) points
    shown = {}  # (seg, form) -> list[(t, v)]
    start = state_at(0)["shown"]
    for seg in range(0, NSEG + 1):
        for form in ("tame", "untamed"):
            shown[(seg, form)] = [(0.0, 1.0 if start[seg] == form else 0.0)]
    for t, seg, new in swaps:
        old = "tame" if new == "untamed" else "untamed"
        shown[(seg, old)] += [(t, 1.0), (t + SWAP_FADE, 0.0)]
        shown[(seg, new)] += [(t, 0.0), (t + SWAP_FADE, 1.0)]

    def vis(seg, form, t):
        pts = shown[(seg, form)]
        v = pts[0][1]
        for (t0, v0), (t1, v1) in zip(pts, pts[1:]):
            if t >= t1:
                v = v1
            elif t >= t0:
                v = v0 + (v1 - v0) * (t - t0) / (t1 - t0) if t1 > t0 else v1
        return v

    for t in frames:
        st = state_at(t)
        for i in range(1, NSEG + 1):
            add(SEG[i], bone_kf("rotation", t, (0, 0, st["bend"][i] - REL_T[i])))
            tw = st["twist"][i]
            # tame bone rest y 0, untamed rest y 180: same keyframe for both
            add(TW_T[i], bone_kf("rotation", t, (0, -tw, 0)))
            add(TW_U[i], bone_kf("rotation", t, (0, -tw, 0)))
        add(SEG[3], bone_kf("position", t, (0, SEG2_GROW * st["grow"], 0)))

    # scale tracks: frame samples plus the swap moments
    for seg in range(0, NSEG + 1):
        for form in ("tame", "untamed"):
            g = (hilt_t if form == "tame" else hilt_u) if seg == 0 else (TW_T if form == "tame" else TW_U)[seg]
            times = set(frames)
            if seg == 2:
                times |= {round(p[0], 4) for p in shown[(seg, form)]}
            else:
                # visibility alone: only the change points need keys
                times = {0.0, round(length, 4)} | {round(p[0], 4) for p in shown[(seg, form)]}
            for t in sorted(times):
                if t > length + 1e-6:
                    continue
                v = vis(seg, form, t)
                sy = seg2_scale(state_at(t)["grow"], form) if seg == 2 else 1.0
                add(g, bone_kf("scale", t, (v, v * sy, v)))
    return animators


def animation(name, length, loop, animators):
    return {
        "uuid": uid(), "name": name, "loop": loop, "override": False,
        "length": round(length, 4), "snapping": FPS, "selected": False,
        "saved": True, "path": "", "anim_time_update": "", "blend_weight": "",
        "start_delay": "", "loop_delay": "", "animators": animators,
    }


def transition_state(forward, offset=0.0):
    """state_at for a single crossing that starts at `offset`."""
    def st(t):
        tt = t - offset
        out = {"bend": {}, "twist": {}, "grow": 0.0, "shown": {}}
        for i in range(1, NSEG + 1):
            bend, twist, m, _ = crossing(tt, i, forward)
            out["bend"][i] = bend
            out["twist"][i] = twist
            if i == 2:
                out["grow"] = m
        src = "tame" if forward else "untamed"
        out["shown"] = {seg: src for seg in range(0, NSEG + 1)}
        return out
    return st


def transition_swaps(forward, offset=0.0):
    new = "untamed" if forward else "tame"
    sw = []
    for i in range(1, NSEG + 1):
        sw.append((offset + crossing(0, i, forward)[3], i, new))
    sw.append((offset + crossing(0, 1, forward)[3], 0, new))  # hilt with seg1
    return sw


def idle_state(form, period):
    base = rest_state(form)

    def st(t):
        ph = 2 * math.pi * t / period
        bend, twist = {}, {}
        for i in range(1, NSEG + 1):
            k = i - 1
            if form == "tame":
                # slow breath: a faint flex that grows toward the tip
                bend[i] = base["bend"][i] + (0.25 + 0.12 * k) * math.sin(ph - 0.35 * k)
                twist[i] = 0.0
            else:
                # restless: the tip writhes and the edge keeps turning to look
                bend[i] = base["bend"][i] + (0.5 + 0.3 * k) * math.sin(ph - 0.7 * k) \
                    + 0.35 * k * math.sin(2 * ph + 0.9 * k)
                twist[i] = 180 + (1.5 * k) * math.sin(ph * 2 - 0.8 * k)
        return {"bend": bend, "twist": twist, "grow": base["grow"],
                "shown": {seg: form for seg in range(0, NSEG + 1)}}
    return st


L = transition_length()
anims = []
f = transition_state(True)
anims.append(animation("tame_to_untamed", L, "hold", sample_animation(L, f, transition_swaps(True))))
f = transition_state(False)
anims.append(animation("untamed_to_tame", L, "hold", sample_animation(L, f, transition_swaps(False))))
anims.append(animation("tame_idle", 4.0, "loop", sample_animation(4.0, idle_state("tame", 4.0), [])))
anims.append(animation("untamed_idle", 2.0, "loop", sample_animation(2.0, idle_state("untamed", 2.0), [])))

# full cycle for previewing: hold tame, cross, hold untamed, cross back
HOLD = 0.6
off2 = HOLD + L + HOLD
CYCLE = off2 + L


def cycle_state(t):
    # "shown" is only read at t = 0; the swaps carry visibility after that
    return transition_state(True, HOLD)(t) if t < off2 else transition_state(False, off2)(t)


cycle_swaps = transition_swaps(True, HOLD) + transition_swaps(False, off2)
anims.append(animation("morph_cycle", CYCLE, "loop", sample_animation(CYCLE, cycle_state, cycle_swaps)))

# ---- document ----------------------------------------------------------------
doc = copy.deepcopy(tame_doc)
doc["name"] = "LivingBladeMorph"
doc["model_identifier"] = "LivingBladeMorph"
doc["resolution"] = {"width": 128, "height": 128}
doc["elements"] = tame_els + wild_els
doc["groups"] = groups
doc["outliner"] = outliner
tex = copy.deepcopy(tame_doc["textures"][0])
png = (HERE / "living_blade_forms.png").read_bytes()
tex.update(name="living_blade_forms.png", relative_path="living_blade_forms.png",
           height=128, uv_height=128, uuid=uid(),
           source="data:image/png;base64," + base64.b64encode(png).decode())
doc["textures"] = [tex]
doc["animations"] = anims
OUT.write_text(json.dumps(doc, indent=2), encoding="utf-8")



NL = chr(10)

# ---- game mesh -----------------------------------------------------------------

def java_mesh():
    project = copy.deepcopy(doc)
    project["animations"] = []
    resolve_outliner(project)
    java = export_mesh(
        project,
        package="com.vincenthuto.hemomancy.client.model.item",
        mesh_name="LivingBladeMorphMesh",
        source="tools/model_export/living_blade_morph.py from docs/art/living_blade",
    )

    def arr(values):
        return ", ".join(f"{v:g}F" for v in values)

    constants = [
        "    // Rig, read off the two source forms (degrees, pixels). Index 0 is segment 1.",
        f"    static final int SEGMENTS = {NSEG};",
        f"    static final float[] TAME_BEND = {{{arr(REL_T[i] for i in range(1, NSEG + 1))}}};",
        f"    static final float[] UNTAMED_BEND = {{{arr(REL_U[i] for i in range(1, NSEG + 1))}}};",
        f"    static final float SEG2_GROW = {SEG2_GROW:g}F;",
        f"    static final float SEG2_LENGTH_TAME = {SEG2_LEN_T:g}F;",
        f"    static final float SEG2_LENGTH_UNTAMED = {SEG2_LEN_U:g}F;",
        "    // Transition tuning (seconds, degrees): edit in the generator and re-run.",
        f"    static final float LEAD = {LEAD:g}F;",
        f"    static final float LAG = {LAG:g}F;",
        f"    static final float DURATION = {DUR:g}F;",
        f"    static final float TAIL = {TAIL:g}F;",
        f"    static final float SETTLE = {SETTLE:g}F;",
        f"    static final float[] PRECURL = {{{arr(PRECURL)}}};",
        f"    static final float[] RECURVE = {{{arr(RECURVE)}}};",
        f"    static final float[] WOBBLE = {{{arr(WOBBLE)}}};",
        f"    static final float[] TWIST_WINDOW = {{{arr(TWIST_WINDOW)}}};",
        "",
    ]
    anchor = "    private LivingBladeMorphMesh() {}"
    java = java.replace(anchor, NL.join(constants) + anchor)
    return java


# expose for the checker
RIG = dict(S=S, REL_T=REL_T, REL_U=REL_U, SEG2_GROW=SEG2_GROW)
if __name__ == "__main__":
    JAVA.write_text(java_mesh(), encoding="utf-8", newline=NL)
    TEXTURE.write_bytes(png)
    print(f"wrote {OUT.name}: {len(doc['elements'])} elements, {len(groups)} groups, "
          f"{len(anims)} animations, transition {L:.2f}s, cycle {CYCLE:.2f}s")
