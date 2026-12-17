"""Bake the two authored Annetta boss projects into Minecraft model layers and textures."""

import argparse
from base64 import b64decode
from dataclasses import dataclass, field
from io import BytesIO
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

from annetta_kit import ASSETS, MODEL_DIR, ROOT, TEXTURE_DIR


FLIP_Y = np.diag([1, -1, 1])
FACE_FORWARD = np.diag([-1, 1, -1])


def point(coords):
    return np.array([0, 24, 0]) - coords


def matrix(angles):
    x, y, z = np.radians(angles)
    sx, sy, sz = np.sin((x, y, z))
    cx, cy, cz = np.cos((x, y, z))
    return np.array([
        [cz*cy, cz*sy*sx-sz*cx, cz*sy*cx+sz*sx],
        [sz*cy, sz*sy*sx+cz*cx, sz*sy*cx-cz*sx],
        [-sy, cy*sx, cy*cx],
    ])


def euler(rotation):
    return (math.atan2(rotation[2, 1], rotation[2, 2]),
            math.atan2(-rotation[2, 0], math.hypot(rotation[0, 0], rotation[1, 0])),
            math.atan2(rotation[1, 0], rotation[0, 0]))


def floats(values):
    return ', '.join(f'{value:.7f}F' if abs(value) >= 5e-8 else '0.0F' for value in values)


@dataclass
class Bone:
    name: str
    pivot: np.ndarray
    rotation: np.ndarray = field(default_factory=lambda: np.eye(3))
    children: list = field(default_factory=list)
    cube: dict | None = None

@dataclass
class BoneFrame:
    bone: Bone
    origin: np.ndarray

    def add(self, name, world, rotation=None):
        absolute = np.asarray(world)
        child = Bone(name, absolute - self.origin)
        if rotation is not None:
            child.rotation = rotation
        self.bone.children.append(child)
        return BoneFrame(child, absolute)


def groups(node):
    return [child for child in node['children'] if isinstance(child, dict)]


def named(node, name):
    return next(child for child in groups(node) if child['name'] == name)


class Project:
    def __init__(self, directory, name, texture):
        art = ROOT / 'docs/art' / directory
        self.contents = (art / (name + '.bbmodel')).read_bytes()
        data = json.loads(self.contents)
        group_props = {g['uuid']: g for g in data.get('groups', [])}

        def expand(branch):
            return {**group_props.get(branch['uuid'], branch), 'children': [
                expand(x) if isinstance(x, dict) else x for x in branch['children']]}

        self.root, = map(expand, data['outliner'])
        self.cubes = {c['uuid']: c for c in data['elements']}
        self.used = set()
        self.texture = (art / (texture + '.png')).read_bytes()
        self.atlas = Image.open(BytesIO(self.texture)).convert('RGBA')
        assert self.atlas.size == (data['resolution']['width'], data['resolution']['height'])
        assert self.texture == b64decode(data['textures'][0]['source'].split(',', 1)[1], validate=True)

    def copy(self, source, parent, exclude=(), frame=None, origin=None):
        # Functional joints can use an axis-aligned rest frame for the runtime
        # IK even when their cuboids were authored in a bent display pose.
        if frame is None:
            frame = np.eye(3)
        if origin is None:
            origin = parent.origin
            source_origin = origin
        else:
            source_origin = point(source['origin'])
        transform = lambda p: origin + frame @ (point(p) - source_origin)

        def add_contents(node, destination):
            for i, c in enumerate(node['children']):
                if isinstance(c, dict):
                    if c['name'] in exclude:
                        continue
                    assert not any(c.get('rotation', (0, 0, 0))), c['name']
                    label = c['name']
                    local = 'finger_tip' if ' wing finger ' in label and label.endswith(' segment 05') else f'part_{i}'
                    child = destination.add(local, transform(c['origin']))
                    add_contents(c, child)
                else:
                    cube = self.cubes[c]
                    assert c not in self.used
                    self.used.add(c)
                    orientation = frame @ FACE_FORWARD @ FLIP_Y @ matrix(cube.get('rotation', (0, 0, 0))) @ FLIP_Y
                    child = destination.add(f'cube_{i}', transform(cube['origin']), orientation)
                    child.bone.cube = cube

        add_contents(source, parent)

    def mask(self, predicate):
        glow = Image.new('RGBA', self.atlas.size)
        for cube in self.cubes.values():
            if predicate(cube['name']):
                for face in cube['faces'].values():
                    x0, y0, x1, y1 = face['uv']
                    region = (min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1))
                    glow.paste(self.atlas.crop(region), region)
        stream = BytesIO()
        glow.save(stream, 'PNG', optimize=True)
        return stream.getvalue()

    def outputs(self, java_class, texture, mask_name, predicate):
        return {
            ASSETS / 'models/entity/bbmodel/bosses' / (java_class + '.bbmodel'): self.contents,
            TEXTURE_DIR / (texture + '.png'): self.texture,
            TEXTURE_DIR / (mask_name + '.png'): self.mask(predicate),
        }


def root():
    return BoneFrame(Bone('root', np.zeros(3)), np.zeros(3))


def joint(parent, source, name):
    return parent.add(name, point(source['origin']))


def stable_frame(direction):
    down = direction / np.linalg.norm(direction)
    x = np.cross(down, [0, 0, 1])
    x /= np.linalg.norm(x)
    return np.array([x, down, np.cross(x, down)]).T


def latent(project):
    output = root()
    body = named(project.root, 'Serpentine body')
    base = joint(output, body, 'coil_base')

    def chain(source, parent, label, identifier, count, last_skip=()):
        for i in range(count):
            source = named(source, f'{label} {i+1:02d}')
            parent = joint(parent, source, f'{identifier}_{i}')
            skip = tuple(g['name'] for g in groups(source) if g['name'].startswith(label))
            if i == count - 1:
                skip += last_skip
            project.copy(source, parent, skip)
        return source, parent

    chain(body, base, 'Trailing coil', 'tail', 10)
    skirt_label = 'Torn vestments and vessel skirt'
    torso_label = 'Chest and exposed spine'
    end, coil = chain(body, base, 'Ascending trunk', 'coil', 5, (skirt_label, torso_label))
    skirt_source = named(end, skirt_label)
    skirt = joint(coil, skirt_source, 'skirt')
    for i, strip in enumerate(groups(skirt_source)):
        project.copy(strip, joint(skirt, strip, f'skirt_strand_{i}'))
    source = named(end, torso_label)
    torso = joint(skirt, source, 'torso')
    hood_label = 'Hollow bone cowl'
    arm_labels = ('Right arm 1 · claw', 'Right arm 2 · claw')
    whip_label = 'Left arm · coiled vessel lash'
    project.copy(source, torso, (hood_label, whip_label, *arm_labels, 'Chest maw and exposed heart'))
    maw = named(source, 'Chest maw and exposed heart')
    project.copy(maw, joint(torso, maw, 'maw'))
    hood = named(source, hood_label)
    head = joint(torso, hood, 'head_mass')
    hair = groups(hood)
    project.copy(hood, head, tuple(g['name'] for g in hair))
    for i, strand in enumerate(hair):
        project.copy(strand, joint(head, strand, f'hair_{i}'))
    _, tip = chain(named(source, whip_label), torso, 'Whip vertebra', 'whip_arm', 12)
    tip.add('whip_end', tip.origin + [0.9, 2.2, 0.6])
    weapon = named(project.root, 'Gnarled blood lance')
    for i, label in enumerate(arm_labels, 1):
        prefix = 'upper' if i == 1 else 'lower'
        arm_source = named(source, label)
        arm = joint(torso, arm_source, f'{prefix}_arm')
        elbow_source, = groups(arm_source)
        project.copy(arm_source, arm, (elbow_source['name'],))
        elbow = joint(arm, elbow_source, f'{prefix}_forearm')
        hand_source, = groups(elbow_source)
        project.copy(elbow_source, elbow, (hand_source['name'],))
        hand = joint(elbow, hand_source, f'{prefix}_hand')
        fingers = groups(hand_source)
        project.copy(hand_source, hand, tuple(f['name'] for f in fingers))
        for finger_index, finger in enumerate(fingers):
            project.copy(finger, joint(hand, finger, f'finger_{finger_index}'))
        grip = point(np.asarray(hand_source['origin']) + [-1.05, -.5, 1.4])
        if i == 1:
            project.copy(weapon, hand.add('spear', grip))
        else:
            hand.add('grip', grip)
    assert project.used == project.cubes.keys()
    return output


def priestess(project):
    output = root()
    remains = named(project.root, 'Annetta’s remains')
    pelvis = named(remains, 'Pelvis and ruined vestments')
    hips = joint(output, pelvis, 'hips')
    chest_source = named(pelvis, 'Waist and chest')
    torso = hips.add('torso', hips.origin)
    chest = torso.add('chest', point([0, chest_source['origin'][1] + 7, 0]))
    stump = named(chest_source, 'Neck stump')
    body = chest.add('body', point([0, stump['origin'][1] - .5, 0]))
    body.add('spear', body.origin)
    neck = joint(body, stump, 'neck_stump')
    head_source = named(stump, 'Three-eyed thorn knot')
    head = joint(neck, head_source, 'thorn_head')
    project.copy(stump, neck, (head_source['name'],))
    crown = [g for g in groups(head_source) if g['name'].startswith('Crown tendril') and g['name'].endswith('01')]
    project.copy(head_source, head, tuple(g['name'] for g in crown))
    for i, branch in enumerate(crown):
        project.copy(branch, joint(head, branch, f'crown_{i}'))
    project.copy(chest_source, body, (stump['name'], 'Arm 1', 'Arm 2'))
    project.copy(pelvis, hips, tuple(g['name'] for g in groups(pelvis)))
    tatters = [g for g in groups(pelvis) if g['name'].startswith(('Vestment fold', 'Hem tendril'))]
    for i, tatter in enumerate(tatters):
        project.copy(tatter, joint(hips, tatter, f'tatter_{i}'))
    lengths = []
    for i, side in ((2, 'right'), (1, 'left')):
        arm = named(chest_source, f'Arm {i}')
        elbow = named(arm, f'Elbow {i}')
        shoulder_pos, elbow_pos = map(point, (arm['origin'], elbow['origin']))
        hand = named(elbow, f'Hand {i}')
        grip_pos = point(np.asarray(hand['origin']) + [0, -.35, 1.65])
        upper_length, lower_length = map(np.linalg.norm, (elbow_pos - shoulder_pos, grip_pos - elbow_pos))
        lengths.append((upper_length, lower_length))
        upper = body.add(f'{side}_arm', shoulder_pos)
        forearm = upper.add(f'{side}_forearm', shoulder_pos + [0, upper_length, 0])
        project.copy(arm, upper, (elbow['name'],), stable_frame(elbow_pos - shoulder_pos).T, upper.origin)
        project.copy(elbow, forearm, (), stable_frame(grip_pos - elbow_pos).T, forearm.origin)
        forearm.add('grip', forearm.origin + [0, lower_length, 0])

        leg_source = named(pelvis, f'Leg {i}')
        knee_source, = groups(leg_source)
        leg = joint(hips, leg_source, f'{side}_leg')
        project.copy(leg_source, leg, (knee_source['name'],))
        project.copy(knee_source, joint(leg, knee_source, f'{side}_shin'))

    for side in ('Right', 'Left'):
        source = named(project.root, f'{side} wing')
        wing = joint(body, source, side.lower() + '_wing')
        project.copy(source, wing)
    weapon = named(project.root, 'Annetta’s Sanguis Lancea')
    assert project.used.isdisjoint(ids(weapon))
    assert project.used.union(ids(weapon)) == project.cubes.keys()
    return output, lengths, len(tatters), len(crown)


def ids(node):
    for child in node['children']:
        if isinstance(child, dict):
            yield from ids(child)
        else:
            yield child


def emit(method, model, size):
    lines = [f'    static LayerDefinition {method}() {{',
             '        MeshDefinition mesh = new MeshDefinition();']
    index = 0

    def write(node, parent):
        nonlocal index
        index += 1
        binding = f'part{index}' if node.children else None
        geometry = 'CubeListBuilder.create()'
        if node.cube is not None:
            cube = node.cube
            low = np.asarray(cube['from'])
            high = np.asarray(cube['to'])
            pivot = np.asarray(cube['origin'])
            corner = FLIP_Y @ (np.array([low[0], high[1], low[2]]) - pivot)
            dimensions = high - low
            for f, (w, h) in zip(
                ('east', 'west', 'north', 'south', 'up', 'down'),
                ((dimensions[2], dimensions[1]),)*2 + ((dimensions[0], dimensions[1]),)*2
                + ((dimensions[0], dimensions[2]),)*2,
            ):
                a, b, c, d = cube['faces'][f]['uv']
                assert abs(c-a) == w and abs(d-b) == h and cube['faces'][f]['texture'] == 0
            u, v = cube['uv_offset']
            assert u == int(u) and v == int(v) and not cube.get('mirror_uv', False)
            geometry += f'.texOffs({u}, {v}).addBox({floats((*corner, *dimensions))})'
        offset = floats(node.pivot)
        if np.allclose(node.rotation, np.eye(3)):
            pose = f'PartPose.offset({offset})' if node.pivot.any() else 'PartPose.ZERO'
        else:
            pose = f'PartPose.offsetAndRotation({offset}, {floats(euler(node.rotation))})'
        decl = f'PartDefinition {binding} = ' if binding else ''
        lines.append(f'        {decl}{parent}.addOrReplaceChild("{node.name}", {geometry}, {pose});')
        for child in node.children:
            write(child, binding)

    write(model.bone, 'mesh.getRoot()')
    lines.extend((f'        return LayerDefinition.create(mesh, {size[0]}, {size[1]});', '    }'))
    return '\n'.join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    infection = Project('latent_annetta_infection', 'LatentAnnettaInfection', 'latent_annetta_infection')
    stained = Project('stained_priestess', 'StainedPriestess', 'stained_priestess')
    infection_rig = latent(infection)
    stained_rig, lengths, tatters, crown = priestess(stained)
    header = """package com.vincenthuto.hemomancy.client.model.entity.boss.annetta;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by tools/model_export/annetta_bosses.py from the authored Blockbench projects. */
final class AnnettaBossGeometry {
    static final int PRIESTESS_TATTERS = %d;
    static final int PRIESTESS_CROWN = %d;
    static final float RIGHT_UPPER_ARM = %s;
    static final float RIGHT_FOREARM = %s;
    static final float LEFT_UPPER_ARM = %s;
    static final float LEFT_FOREARM = %s;

    private AnnettaBossGeometry() {}
""" % (tatters, crown, *[floats((x,)) for pair in lengths for x in pair])
    java = '\n\n'.join((header.rstrip(),
                        emit('latent', infection_rig, infection.atlas.size),
                        emit('priestess', stained_rig, stained.atlas.size))) + '\n}\n'
    outputs = {MODEL_DIR / 'AnnettaBossGeometry.java': java.encode('utf-8')}
    outputs.update(infection.outputs('LatentAnnettaInfectionModel', 'latent_annetta_infection',
                                    'latent_annetta_infection_glow', lambda name: name.startswith('Heart ·')))
    outputs.update(stained.outputs('StainedPriestessModel', 'stained_priestess',
                                  'stained_priestess_eyes', lambda name: name == 'Iris and slit pupil'))
    for path, data in outputs.items():
        if args.check:
            current = path.read_bytes() if path.is_file() else None
            if current is not None and path.suffix == '.java':
                current = current.replace(b'\r\n', b'\n')
            if current != data:
                raise SystemExit(f'Out of date: {path.relative_to(ROOT)}')
        else:
            path.write_bytes(data)
    print(f'Annetta boss assets match their Blockbench sources ({len(infection.used)} Latent, {len(stained.used)} Priestess cuboids).')


if __name__ == '__main__':
    main()

