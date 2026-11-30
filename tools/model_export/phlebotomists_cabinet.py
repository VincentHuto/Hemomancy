"""Export the Phlebotomist's Cabinet from its painted Blockbench art (docs/art/stations/phlebotomists_cabinet/).

Parts, by the art's outliner groups (north-facing block, the player at z = 0):
- phlebotomists_cabinet: the static case ("Bloodwood case" + "Nine lined pigeonholes").
- phlebotomists_cabinet_door_solid / _door_glazed: the swinging door, drawn by PhlebotomistsCabinetRenderer. Both are
  "Door frame and iron fittings"; the solid door adds the "Solid scarlet door inset" (hidden in the art: the unglazed
  variant), the glazed door leaves the opening for
- phlebotomists_cabinet_glass: the "Clear viewing pane", translucent.
  The door parts are written relative to the hinge axis HINGE (x 14, z 0: the door's front right edge, where the
  hinges sit). The art's group origin (14, 1.5) is inside the door, and a door turned there swings its lower rail
  into the case's right lower iron corner; turned at its front edge every part moves forward of the case.
- phlebotomists_cabinet_specimen_<0..8>: one stoppered vial per filled pigeonhole ("Specimen 1".."Specimen 9"), switched
  by the blockstate's occupied_<n>. Cell 0 is the front-view left of the top row, as the menu orders them.
- models/item/phlebotomists_cabinet: the case with its solid door shut.

Writes those models, the blockstate and textures/block/phlebotomists_cabinet.png. Run from the repository root:
    python tools/model_export/phlebotomists_cabinet.py
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blockbench_art as bb  # noqa: E402

NAME = 'phlebotomists_cabinet'
ART = bb.ART / 'stations' / NAME / f'{NAME}.bbmodel'
BODY = ['Bloodwood case', 'Nine lined pigeonholes']
FRAME, PANE, INSET = 'Door frame and iron fittings', 'Clear viewing pane', 'Solid scarlet door inset'
# PhlebotomistsCabinetRenderer.HINGE_X / HINGE_Z.
HINGE = (14.0, 0.0, 0.0)
FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def specimen_blockstate(name, cells=9):
    """The case for every facing, plus each filled cell's vial while occupied_<n> is true."""
    parts = [{'when': {'facing': f}, 'apply': {'model': f'hemomancy:block/{name}', 'y': r}} for f, r in FACINGS]
    for cell in range(cells):
        parts += [{'when': {'facing': f, f'occupied_{cell}': 'true'},
                   'apply': {'model': f'hemomancy:block/{name}_specimen_{cell}', 'y': r}} for f, r in FACINGS]
    path = bb.ASSETS / 'blockstates' / f'{name}.json'
    path.write_text(json.dumps({'multipart': parts}, indent=2) + '\n', encoding='utf-8')


def main():
    project = bb.Project.load(ART)
    texture = bb.copy_atlas(project, NAME)
    body = project.elements(include=BODY)
    frame = project.elements(include=[FRAME])
    inset = project.elements(include=[INSET], hidden=True)
    pane = project.elements(include=[PANE])
    bb.block_model(NAME, body, project, texture)
    bb.block_model(f'{NAME}_door_solid', frame + inset, project, texture, offset=HINGE)
    bb.block_model(f'{NAME}_door_glazed', frame, project, texture, offset=HINGE)
    bb.block_model(f'{NAME}_glass', pane, project, texture, offset=HINGE, render_type='minecraft:translucent')
    for cell in range(9):
        bb.block_model(f'{NAME}_specimen_{cell}', project.elements(include=[f'Specimen {cell + 1}']), project, texture)
    bb.block_model(NAME, body + frame + inset, project, texture, folder='item')
    specimen_blockstate(NAME)
    lo, hi = project.bounds(frame + inset)
    print(f'{NAME}: body {len(body)} cubes; door x {lo[0]}..{hi[0]}, z {lo[2]}..{hi[2]} about hinge x {HINGE[0]}, '
          f'z {HINGE[2]} (art origin {project.pivot(FRAME)})')


if __name__ == '__main__':
    main()
