"""Export the Harbinger Escritoire from its painted Blockbench art (docs/art/stations/harbinger_escritoire/).

The desk is one wide static model: two drawer pedestals, the overhanging worktop with its burgundy Liber mat, and the
stepped hutch. The art reaches x -7..23 and z -1..16 of the north-facing block (the player at z = 0); the block stays
one cell, so HarbingerEscritoireShapeRules boxes the same footprint and the model opts out of ambient occlusion.
Nothing moves. DictationTableRenderer lays the open book on the "Burgundy Liber mat" (top y 16.5, middle z 5).

Writes models/block/harbinger_escritoire.json (the item model is its parent) and textures/block/harbinger_escritoire.png.
Run from the repository root:
    python tools/model_export/harbinger_escritoire.py
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blockbench_art as bb  # noqa: E402

NAME = 'harbinger_escritoire'
ART = bb.ART / 'stations' / NAME / f'{NAME}.bbmodel'

DISPLAY = {
    'thirdperson_righthand': {'rotation': [45, 45, 0], 'translation': [0, 1.25, 0], 'scale': [0.25, 0.25, 0.25]},
    'thirdperson_lefthand': {'rotation': [45, 45, 0], 'translation': [0, 1.25, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_righthand': {'rotation': [0, 25, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_lefthand': {'rotation': [0, 25, 0], 'scale': [0.25, 0.25, 0.25]},
    'ground': {'translation': [0, 1.25, 0], 'scale': [0.25, 0.25, 0.25]},
    'gui': {'rotation': [22.5, -135, 0], 'translation': [0, -2.75, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [-19, 59, 0], 'translation': [0, -3.75, -2.5], 'scale': [0.5, 0.5, 0.5]},
}


def main():
    project = bb.Project.load(ART)
    texture = bb.copy_atlas(project, NAME)
    cubes = project.elements()
    model = bb.block_model(NAME, cubes, project, texture, display=DISPLAY)
    model['gui_light'] = 'side'
    bb.write_json(bb.MODELS / 'block' / f'{NAME}.json', model)
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', {'parent': f'hemomancy:block/{NAME}'})
    mat = project.elements(names={'Burgundy Liber mat'})[0]
    lo, hi = project.bounds(cubes)
    print(f'{NAME}: {len(cubes)} cubes, bounds {lo}..{hi}; Liber mat top {mat["to"][1]}, '
          f'middle z {(mat["from"][2] + mat["to"][2]) / 2}')


if __name__ == '__main__':
    main()
