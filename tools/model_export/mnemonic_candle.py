"""Export the Mnemonic Candle from the owner's painted art: docs/art/stations/mnemonic_candle/.

A pillar of poured Mnemonic Ambergris bound in crimson-and-slate Enthralling Filament, standing in a hematic iron
drip dish on bone feet with a finger loop and a spent stub beside it. The art project is the source; this script
reads it through blockbench_art and writes:

- block/mnemonic_candle: the unlit candle (every group but "Lit flame and molten ambergris");
- block/mnemonic_candle_lit: the same plus the art's molten ambergris at the wick and the flame, both full-bright;
- textures/block/mnemonic_candle.png, the art's atlas unchanged, and textures/block/mnemonic_candle_flame.png.

The art marks where the flame stands (the "Lit flame and molten ambergris" group origin, the wick's tip) but paints
no flame, so the flame is two crossed planes rooted there over their own small painted texture, as the candle had
before the art pass. The item model parents the unlit block and the blockstate (random turns) is hand-written.

The main wick sits on the block's centre line so MnemonicCandleBlock's soot stays on the flame under every random
blockstate rotation; FLAME_TIP is the height it uses. `--preview` writes textured turnarounds to
build/model-previews/mnemonic_candle.png and mnemonic_candle_lit.png.
"""
import argparse
import math

import numpy as np
from PIL import Image, ImageDraw

import blockbench_art as bb

ART = bb.ART / 'stations/mnemonic_candle/mnemonic_candle.bbmodel'
NAME = 'mnemonic_candle'
LIT = 'Lit flame and molten ambergris'
FLAME_TIP = 15        # block pixels; MnemonicCandleBlock emits soot here
FLAME_WIDTH = 2       # each crossed plane, in block pixels
FLAME_DENSITY = 4     # texels per pixel on the flame planes, so the teardrop reads


def flame_texture(w, h):
    """A teardrop memory-flame: pale bone-gold envelope, crimson core, darker root."""
    image = Image.new('RGBA', (w, h))
    for ly in range(h):
        for lx in range(w):
            u = (lx + .5) / w * 2 - 1
            v = (ly + .5) / h
            hw = (v / .7) ** .7 if v < .7 else math.sqrt(max(0, 1 - ((v - .7) / .3) ** 2))
            if abs(u) > hw * .98:
                continue
            if abs(u) < hw * .5 and v > .45:
                rgb = (118, 20, 40) if v > .86 else (206, 44, 54)
            else:
                rgb = (255, 242, 206) if v < .3 else (244, 214, 150)
            image.putpixel((lx, ly), rgb + (255,))
    return image


def flame(root, v0=0.0):
    """Two crossed planes from just inside the wick's tip to FLAME_TIP, turned 45 degrees about the wick.

    `v0` skips the transparent rows padding the flame texture's top (see main)."""
    x, y, z = root
    y0 = y - .5
    planes = []
    for angle in (45, -45):
        face = {'uv': [0, round(v0, 5), 16, 16], 'texture': '#flame'}
        planes.append({'name': 'flame', 'from': [x - FLAME_WIDTH / 2, y0, z], 'to': [x + FLAME_WIDTH / 2, FLAME_TIP, z],
                       'rotation': {'angle': angle, 'axis': 'y', 'origin': [x, (y0 + FLAME_TIP) / 2, z]},
                       'faces': {'north': dict(face), 'south': dict(face)},
                       'neoforge_data': dict(bb.BRIGHT), 'shade': False})
    return planes


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', action='store_true')
    args = parser.parse_args()
    project = bb.Project.load(ART)
    root = project.pivot(LIT)
    assert (root[0], root[2]) == (8, 8), f'the flame must stand on the block centre line, not {root}'
    texture = bb.copy_atlas(project, NAME)
    body = project.elements(exclude=[LIT])
    molten = project.elements([LIT])
    unlit = bb.block_model(NAME, body, project, texture)
    lit = bb.json_model(body + molten, project.size, texture, bright=None)
    for el in lit['elements'][len(body):]:
        el['neoforge_data'], el['shade'] = dict(bb.BRIGHT), False
    w, h = FLAME_WIDTH * FLAME_DENSITY, round((FLAME_TIP - root[1] + .5) * FLAME_DENSITY)
    # The block atlas mips only as deep as its least power-of-two side allows: a 14-high sprite would cap every
    # block texture at one mip level. Pad the flame to a multiple of 8 with clear rows on top and skip them in UV.
    padded = -(-h // 8) * 8
    sprite = Image.new('RGBA', (w, padded), (0, 0, 0, 0))
    sprite.paste(flame_texture(w, h), (0, padded - h))
    sprite.save(bb.TEXTURES / 'block' / f'{NAME}_flame.png', optimize=True)
    lit['textures']['flame'] = f'hemomancy:block/{NAME}_flame'
    lit['elements'] += flame(root, (padded - h) * 16 / padded)
    bb.write_json(bb.MODELS / 'block' / f'{NAME}_lit.json', lit)
    print(f'Exported Mnemonic Candle: {len(body)} cubes (+{len(molten)} molten, 2 flame planes), '
          f'{project.size[0]}x{project.size[1]} atlas, {w}x{h} flame')
    if args.preview:
        from clairaudiograph import render
        textures = {'atlas': np.array(project.atlas),
                    'flame': np.array(Image.open(bb.TEXTURES / 'block' / f'{NAME}_flame.png').convert('RGBA'))}
        for model, label, out in ((unlit, 'unlit', NAME), (lit, 'lit (flame and melt full-bright)', NAME + '_lit')):
            views = [(0, 25), (35, 30), (-40, 30), (90, 15), (180, 30), (140, 35), (-120, 30), (20, 70)]
            sheet = Image.new('RGBA', (360 * 4, 360 * 2 + 30), (30, 24, 28, 255))
            for i, (yaw, pitch) in enumerate(views):
                sheet.paste(render(model['elements'], textures, yaw, pitch, scale=20), (360 * (i % 4), 30 + 360 * (i // 4)))
            ImageDraw.Draw(sheet).text((10, 8), f'Mnemonic Candle - {label}', fill=(220, 200, 200))
            path = bb.ROOT / f'build/model-previews/{out}.png'
            path.parent.mkdir(parents=True, exist_ok=True)
            sheet.convert('RGB').save(path)
            print(path)


if __name__ == '__main__':
    main()
