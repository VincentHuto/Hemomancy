"""Export the Somnolent Seat from its painted Blockbench art (docs/art/stations/somnolent_seat/).

The chair is one static model two cells tall (y 0..32 of the north-facing block, the player at z = 0, the high back
toward +z). The filler above keeps its empty model: WarpChairRenderer draws the whole chair from the lower cell's
block model, tinted while the chair is paired, so the chair has no moving parts.

The seated player is posed by WarpChairPlayerPose. Its sink (TrancePresentation.verticalOffset, -0.5) was tuned for a
cushion whose top is y 9.5 and an upholstered back whose face is z 12; the art keeps both ("Burgundy seat cushion"
top 9.5, "Stitched high-back upholstery" front 12), which this script checks, so the pose stays.

Writes models/block/somnolent_seat.json (the item model is its parent) and textures/block/somnolent_seat.png.
Run from the repository root:
    python tools/model_export/somnolent_seat.py
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blockbench_art as bb  # noqa: E402

NAME = 'somnolent_seat'
ART = bb.ART / 'stations' / NAME / f'{NAME}.bbmodel'
# What WarpChairPlayerPose's seated sink was tuned against (model pixels).
SEAT_TOP = 9.5
BACK_FACE = 12.0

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
    cushion = project.elements(names={'Burgundy seat cushion'})[0]
    upholstery = project.elements(names={'Stitched high-back upholstery'})[0]
    assert cushion['to'][1] == SEAT_TOP, f'seat top moved to {cushion["to"][1]}: retune WarpChairPlayerPose'
    assert upholstery['from'][2] == BACK_FACE, f'back face moved to {upholstery["from"][2]}: retune WarpChairPlayerPose'
    texture = bb.copy_atlas(project, NAME)
    cubes = project.elements()
    model = bb.block_model(NAME, cubes, project, texture, display=DISPLAY)
    model['gui_light'] = 'side'
    bb.write_json(bb.MODELS / 'block' / f'{NAME}.json', model)
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', {'parent': f'hemomancy:block/{NAME}'})
    lo, hi = project.bounds(cubes)
    print(f'{NAME}: {len(cubes)} cubes, bounds {lo}..{hi}; seat top {SEAT_TOP}, back face z {BACK_FACE}')


if __name__ == '__main__':
    main()
