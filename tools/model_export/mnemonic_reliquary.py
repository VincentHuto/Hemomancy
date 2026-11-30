"""Export the Mnemonic Reliquary from the owner's painted art: docs/art/stations/mnemonic_reliquary/.

A gabled blood-wood casket on bone feet and a stepped plinth, strapped in hematic iron, lacquered eye panels on its
sides and a bone grille in the front window through which the preserved memory relic shows on its cushion. The lid
is a stepped lacquer gable with an iron ridge and a bone finial, hinged on two knuckles along the back edge.

The art project is the source; this script reads it through blockbench_art and writes:
- block/mnemonic_reliquary: the casket ("Bone feet and stepped plinth", "Casket body and bone grille",
  "Side handles and fixed hinge leaves");
- block/mnemonic_reliquary_lid: "Hinged gabled lid", written relative to its group origin, HINGE, which
  MnemonicReliquaryRenderer translates to before turning it back by up to LID_OPEN degrees about +x;
- block/mnemonic_reliquary_relic: "Preserved memory relic" at block pixels; the renderer lifts it RELIC_RISE;
- block/mnemonic_reliquary_veins: "Raised memory veins", the full-bright seams the renderer kindles over the risen
  relic (hidden in the art because they show only while the lid is open);
- item/mnemonic_reliquary: the closed casket with its lid and relic;
- the facing blockstate and textures/block/mnemonic_reliquary.png, the atlas unchanged.

The Reliquary screen's atlas is painted by mnemonic_reliquary_gui.py, which keeps the old material painters.
Coordinates are block pixels of the north-facing state, the front (player side) at z = 0. `--preview` writes closed
and open turnarounds to build/model-previews/.
"""
import argparse

import numpy as np
from PIL import Image, ImageDraw

import blockbench_art as bb

ART = bb.ART / 'stations/mnemonic_reliquary/mnemonic_reliquary.bbmodel'
NAME = 'mnemonic_reliquary'
BODY = ('Bone feet and stepped plinth', 'Casket body and bone grille', 'Side handles and fixed hinge leaves')
PARTS = {'lid': 'Hinged gabled lid', 'relic': 'Preserved memory relic', 'veins': 'Raised memory veins'}

# Renderer anchors (block pixels). Mirror these in MnemonicReliquaryRenderer.
HINGE = (8.0, 9.0, 12.5)   # "Hinged gabled lid" origin: the hinge axis; the lid swings back about +x
LID_OPEN = 100.0           # degrees the lid turns when fully open
RELIC_RISE = 4.5           # how far the relic lifts off its cushion when the lid is open


def parts(project):
    """Each renderer part's cubes; the veins are hidden in the art, so they are read with hidden=True."""
    return {part: project.elements([group], hidden=part == 'veins') for part, group in PARTS.items()}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    args = parser.parse_args()
    project = bb.Project.load(ART)
    assert tuple(project.pivot(PARTS['lid'])) == HINGE, project.pivot(PARTS['lid'])
    texture = bb.copy_atlas(project, NAME)
    particle = 'hemomancy:block/blood_wood_planks'
    body = project.elements(list(BODY))
    found = parts(project)

    def write(name, cubes, offset=(0, 0, 0), folder='block'):
        model = bb.block_model(name, cubes, project, texture, offset=offset, folder=folder)
        model['textures']['particle'] = particle
        bb.write_json(bb.MODELS / folder / f'{name}.json', model)

    write(NAME, body)
    write(f'{NAME}_lid', found['lid'], offset=HINGE)
    write(f'{NAME}_relic', found['relic'])
    write(f'{NAME}_veins', found['veins'])
    write(NAME, body + found['lid'] + found['relic'], folder='item')
    bb.facing_blockstate(NAME)
    print(f'Exported Mnemonic Reliquary: {len(body)} body, {len(found["lid"])} lid, {len(found["relic"])} relic '
          f'(+{len(found["veins"])} veins) cubes, {project.size[0]}x{project.size[1]} atlas')
    if args.preview:
        preview(project, body, found)


def preview(project, body, found):
    from clairaudiograph import render

    def elements(cubes):
        return bb.json_model(cubes, project.size, '#atlas')['elements']

    closed = elements(body + found['lid'] + found['relic'])
    lid = elements(found['lid'])
    for el in lid:
        el['rotation'] = {'axis': 'x', 'angle': LID_OPEN, 'origin': list(HINGE)}
    risen = elements(found['relic'] + found['veins'])
    for el in risen:
        el['from'][1] += RELIC_RISE
        el['to'][1] += RELIC_RISE
    opened = elements(body) + lid + risen
    textures = {'atlas': np.array(project.atlas)}
    for model, label, out in ((closed, 'closed', NAME), (opened, 'lid open, relic risen with its veins', NAME + '_open')):
        views = [(0, 25), (35, 30), (-40, 30), (90, 15), (180, 30), (140, 35), (-120, 30), (20, 70)]
        sheet = Image.new('RGBA', (360 * 4, 360 * 2 + 30), (30, 24, 28, 255))
        for i, (yaw, pitch) in enumerate(views):
            sheet.paste(render(model, textures, yaw, pitch), (360 * (i % 4), 30 + 360 * (i // 4)))
        ImageDraw.Draw(sheet).text((10, 8), f'Mnemonic Reliquary - {label}', fill=(220, 200, 200))
        path = bb.ROOT / f'build/model-previews/{out}.png'
        path.parent.mkdir(parents=True, exist_ok=True)
        sheet.convert('RGB').save(path)
        print(path)


if __name__ == '__main__':
    main()
