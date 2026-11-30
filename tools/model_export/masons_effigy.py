"""Export the Mason's Effigy from the owner's painted Blockbench art (docs/art/stations/masons_effigy/).

The art is one free-format project over one atlas, modelled about the block's centre (x = z = 0, the floor at y = 0),
the face toward the player at -z, so the north-facing block shows its face north. Its outliner:
- "Venous stone pedestal", "Carved shoulders and robes", "Neck and collar", "Bone-stone mask and crown" and
  "Inlaid scar motif": the still body, baked into the block model `mason_effigy`;
- "Rotating iron halo": the halo behind the head, which MasonsEffigyRenderer turns about its pivot;
- "Hanging tablet 1" to "Hanging tablet 4": the bone tablets on links round the pedestal, which the renderer sways
  about their pivots.
Moving parts are written relative to their group origin (`block/mason_effigy_halo`, `block/mason_effigy_tablet_<n>`),
and their pivots in block pixels are printed with `--pivots` for MasonsEffigyRenderer's constants. The shoulders,
halo and tablets turn off vanilla's 22.5 degree steps, so those parts are OBJ models (`neoforge:obj`).

The item model is the whole effigy at rest, baked (OBJ), so the inventory needs no item renderer.
Writes models/block/mason_effigy{,_halo,_tablet_1..4}, models/item/mason_effigy and textures/block/mason_effigy.png;
the blockstate (facing, waterlogged) is hand-authored and unchanged.
Python 3 + Pillow.
"""
import argparse

import blockbench_art as art

NAME = 'mason_effigy'
SOURCE = art.ART / 'stations' / 'masons_effigy' / 'masons_effigy.bbmodel'
# The art is centred on the block's middle; block pixels are art + 8 on x and z.
CENTRE = (-8.0, 0.0, -8.0)
HALO = 'Rotating iron halo'
TABLETS = tuple(f'Hanging tablet {n}' for n in range(1, 5))
MOVING = (HALO,) + TABLETS

DISPLAY = {
    'gui': {'rotation': [20, 205, 0], 'translation': [0, -3.25, 0], 'scale': [.45, .45, .45]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [.22, .22, .22]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, -3.5, 0], 'scale': [.45, .45, .45]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 0], 'scale': [.6, .6, .6]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.3, .3, .3]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [.3, .3, .3]},
    'firstperson_righthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.3, .3, .3]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.3, .3, .3]},
}


def part_name(group):
    return 'halo' if group == HALO else 'tablet_' + group.rsplit(' ', 1)[1]


def block_pivot(project, group):
    """A group's pivot in block pixels of the north-facing block."""
    return tuple(round(v - c, 5) for v, c in zip(project.pivot(group), CENTRE))


def export():
    project = art.Project.load(SOURCE)
    texture = art.copy_atlas(project, NAME)
    body = project.elements(exclude=MOVING)
    art.block_model(NAME, body, project, texture, offset=CENTRE)
    for group in MOVING:
        art.block_model(f'{NAME}_{part_name(group)}', project.elements(include=[group]), project, texture,
                        offset=project.pivot(group))
    # The item: every visible cube at rest, under its own folder so it never shares the block's OBJ.
    art.block_model(NAME, project.elements(), project, texture, offset=CENTRE, display=DISPLAY, force_obj=True,
                    folder='item')
    return project


def pivots(project):
    for group in MOVING:
        print(f'{part_name(group):10} {group:22} pivot {block_pivot(project, group)}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--pivots', action='store_true', help="print the moving parts' pivots in block pixels")
    args = parser.parse_args()
    exported = export()
    print('Exported Mason\'s Effigy')
    if args.pivots:
        pivots(exported)
