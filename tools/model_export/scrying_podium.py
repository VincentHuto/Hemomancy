"""Export the Scrying Podium from the owner's painted art: docs/art/stations/scrying_podium/.

A stepped stone pedestal under an Unstained quartz pillar cased in hematic iron, carrying a cast crown and a raised
reading dish with a rolled hematic rim. The art project is the source; this script reads it through blockbench_art
and writes block/scrying_podium (the three visible groups), item/scrying_podium (the block) and
textures/block/scrying_podium.png, the atlas unchanged. The blockstate is a hand-written four-way multipart and does
not change.

"Scrying surface reference" (hidden) is the still blood ScryingPodiumRenderer draws as its rippling shader disc; it is
never baked. Its top is SURFACE_Y and its half-width SURFACE_RADIUS, which the renderer mirrors.
Coordinates are block pixels of the north-facing state, the front (player side) at z = 0.
"""
import blockbench_art as bb

ART = bb.ART / 'stations/scrying_podium/scrying_podium.bbmodel'
NAME = 'scrying_podium'
SURFACE = 'Scrying surface reference'

# Shared with ScryingPodiumRenderer (block pixels).
SURFACE_Y = 16.12      # the still blood's top: the shader disc's height
SURFACE_RADIUS = 3.0   # its half-width about the block centre; the disc's ragged rim reaches this


def main():
    project = bb.Project.load(ART)
    ref = project.elements([SURFACE], hidden=True)
    lo, hi = project.bounds(ref)
    assert hi[1] == SURFACE_Y and project.pivot(SURFACE)[1] == SURFACE_Y, (lo, hi)
    assert (hi[0] - lo[0]) / 2 == SURFACE_RADIUS and (lo[0] + hi[0]) / 2 == 8 and (lo[2] + hi[2]) / 2 == 8, (lo, hi)
    texture = bb.copy_atlas(project, NAME)
    body = project.elements(exclude=[SURFACE])
    model = bb.block_model(NAME, body, project, texture)
    model['textures']['particle'] = 'hemomancy:block/quartz_pillar'
    bb.write_json(bb.MODELS / 'block' / f'{NAME}.json', model)
    bb.write_json(bb.MODELS / 'item' / f'{NAME}.json', {'parent': f'hemomancy:block/{NAME}'})
    print(f'Exported Scrying Podium: {len(body)} cubes, {project.size[0]}x{project.size[1]} atlas')


if __name__ == '__main__':
    main()
