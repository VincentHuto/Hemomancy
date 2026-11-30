"""Export the Hematic Microscope from the owner's painted Blockbench art (docs/art/stations/hematic_microscope/).

The microscope is a held item, not a placed block. The project is drawn barrel along z: the objective at z = 2.4, the
eyepiece at z = 13.2, the leather grip below and the blood-vial socket open on the west (-x) side. Its outliner holds
"Leather grip and ferrules", "Lacquered optical barrel", "Recessed blood-vial socket", "Eyepiece housing", "Vivianite
lenses" (translucent), "Objective housing" and "Focus wheel"; the project's display transforms are the item's.

HematicMicroscopePose anchors the viewing poses on three group origins, in centred item units ((p - 8) / 16):
- "Eyepiece housing" (8, 10, 13.2): the eyepiece, held at the player's eye (thirdPersonInstrument and
  firstPersonInstrument end by translating (0, -.125, -.325), which brings this point to the eye);
- "Recessed blood-vial socket" (6.8, 10, 8): where the vial's broad head seats (seatedHead, -.075, .125, 0);
- "Leather grip and ferrules" (8, 4.5, 7): where the instrument hand grips (the main grip, 0, -.21875, -.0625).
`check_alignment` holds the art to them, so a repaint that moves the eyepiece, socket or grip fails the export.

The item model is the right-handed instrument (HematicMicroscopeLayer and the first-person hand draw it as it is).
Held in the left hand the instrument is drawn mirrored, the socket then opening east toward the right hand's vial:
`item/hematic_microscope_viewing_left` is the same art mirrored in x (ModelRegistrar registers it standalone).

Writes models/item/hematic_microscope.json, models/item/hematic_microscope_viewing_left.json and the atlas as
textures/item/hematic_microscope.png. The microscope's screen textures (textures/gui/microscope) are not made here.
Python 3 + Pillow.
"""
import copy

import blockbench_art as art

NAME = 'hematic_microscope'
PROJECT = art.ART / 'stations' / NAME / (NAME + '.bbmodel')
TEXTURE = 'hemomancy:item/' + NAME

# HematicMicroscopePose anchors, in model pixels.
EYEPIECE = (8.0, 10.0, 13.2)
SOCKET = (6.8, 10.0, 8.0)
GRIP = (8.0, 4.5, 7.0)


def check_alignment(project):
    for group, anchor in (('Eyepiece housing', EYEPIECE), ('Recessed blood-vial socket', SOCKET),
                          ('Leather grip and ferrules', GRIP)):
        pivot = project.pivot(group)
        assert all(abs(a - b) < 1e-3 for a, b in zip(pivot, anchor)), f'{group} moved to {pivot}; the pose uses {anchor}'
    ocular = project.elements(include=['Vivianite lenses'], names={'Ocular lens'})[0]
    assert abs(ocular['to'][2] - EYEPIECE[2]) < 1e-3, 'the ocular lens no longer ends at the eyepiece anchor'
    socket = project.elements(include=['Recessed blood-vial socket'])
    lo, hi = project.bounds(socket)
    assert lo[1] < SOCKET[1] < hi[1] and lo[2] < SOCKET[2] < hi[2], 'the vial head no longer seats inside the socket'


def item_model(project):
    model = art.json_model(project.elements(), project.size, TEXTURE, render_type=None,
                           display=project.data['display'], parent=None)
    # An item: no block parent, the default (side) inventory light and the translucent item sheet for the lenses.
    for key in ('parent', 'gui_light', 'ambientocclusion'):
        model.pop(key, None)
    return model


def mirrored(model):
    """The model mirrored in x about the item's middle, every face's picture flipped with it."""
    out = copy.deepcopy(model)
    for element in out['elements']:
        element['from'][0], element['to'][0] = round(16 - element['to'][0], 5), round(16 - element['from'][0], 5)
        rotation = element.get('rotation')
        if rotation:
            rotation['origin'][0] = round(16 - rotation['origin'][0], 5)
            if rotation['axis'] != 'x':
                rotation['angle'] = -rotation['angle']
        faces = element['faces']
        if 'east' in faces or 'west' in faces:
            faces['east'], faces['west'] = faces.pop('west', None), faces.pop('east', None)
            for side in ('east', 'west'):
                if faces[side] is None:
                    del faces[side]
        for face in faces.values():
            uv = face['uv']
            uv[0], uv[2] = uv[2], uv[0]
    return out


def export():
    project = art.Project.load(PROJECT)
    check_alignment(project)
    out = art.TEXTURES / 'item' / (NAME + '.png')
    out.parent.mkdir(parents=True, exist_ok=True)
    project.atlas.save(out, optimize=True)
    model = item_model(project)
    art.write_json(art.MODELS / 'item' / (NAME + '.json'), model)
    art.write_json(art.MODELS / 'item' / (NAME + '_viewing_left.json'), mirrored(model))
    return len(model['elements'])


if __name__ == '__main__':
    print('Exported Hematic Microscope: %d cubes' % export())
