"""Export the Phlebotomist's Field Case from its painted Blockbench art (docs/art/stations/phlebotomists_field_case/).

Parts, by the art's outliner groups (north-facing block, the player at z = 0, the handle at the front):
- phlebotomists_field_case: the static case ("Stitched leather shell", "Hematic iron guards and carrying handle",
  "Nine padded compartments").
- phlebotomists_field_case_lid: the "Hinged padded lid", drawn by PhlebotomistsFieldCaseRenderer and written relative
  to the hinge axis HINGE (y 6, z 15.5: where the lid meets the shell, at the back face of the hinge leaves). The art's
  group origin (y 6, z 14) is inside the lid; a lid turned there drives its back edge and hinge leaves into the rear
  wall. Turned at the leaves' back face every part of the lid rises up and back, clear of the shell.
- phlebotomists_field_case_specimen_<0..8>: one vial per filled compartment ("Specimen 1".."Specimen 9"), switched by
  the blockstate's occupied_<n>; cell 0 is the front-view left of the front row, as the menu orders them.
- models/item/phlebotomists_field_case: the shut case, kept with the carried-by-the-handle display it had.

Writes those models, the blockstate and textures/block/phlebotomists_field_case.png. Run from the repository root:
    python tools/model_export/phlebotomists_field_case.py
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blockbench_art as bb  # noqa: E402
from phlebotomists_cabinet import specimen_blockstate  # noqa: E402

NAME = 'phlebotomists_field_case'
ART = bb.ART / 'stations' / NAME / f'{NAME}.bbmodel'
BODY = ['Stitched leather shell', 'Hematic iron guards and carrying handle', 'Nine padded compartments']
LID = 'Hinged padded lid'
# PhlebotomistsFieldCaseRenderer.HINGE_Y / HINGE_Z.
HINGE = (0.0, 6.0, 15.5)

DISPLAY = {
    'thirdperson_righthand': {'rotation': [157.5, 0, -94], 'translation': [2.75, -3.25, -3.5], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_lefthand': {'rotation': [157.5, 0, -94], 'translation': [2.75, -3.25, -3.5], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, 104, 0], 'translation': [4.25, -1.5, -11]},
    'firstperson_lefthand': {'rotation': [0, 107, 0], 'translation': [9, -1.75, -14]},
    'ground': {'translation': [0, 1.75, 0], 'scale': [0.5, 0.5, 0.5]},
    'gui': {'rotation': [-155.35, -29.35, 178.28], 'translation': [0, 1.75, 0], 'scale': [0.75, 0.75, 0.75]},
    'head': {'translation': [0, 13, 0]},
    'fixed': {'rotation': [-79.75, 55.25, 0], 'translation': [0, -1.5, -4.75], 'scale': [0.5, 0.5, 0.5]},
}


def main():
    project = bb.Project.load(ART)
    texture = bb.copy_atlas(project, NAME)
    body = project.elements(include=BODY)
    lid = project.elements(include=[LID])
    bb.block_model(NAME, body, project, texture)
    bb.block_model(f'{NAME}_lid', lid, project, texture, offset=HINGE)
    for cell in range(9):
        bb.block_model(f'{NAME}_specimen_{cell}', project.elements(include=[f'Specimen {cell + 1}']), project, texture)
    item = bb.block_model(NAME, body + lid, project, texture, display=DISPLAY, folder='item')
    item['gui_light'] = 'side'
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', item)
    specimen_blockstate(NAME)
    lo, hi = project.bounds(lid)
    print(f'{NAME}: body {len(body)} cubes; lid y {lo[1]}..{hi[1]}, z {lo[2]}..{hi[2]} about hinge y {HINGE[1]}, '
          f'z {HINGE[2]} (art origin {project.pivot(LID)})')


if __name__ == '__main__':
    main()
