"""Contact sheet of the 25 layered Cerebral Scar patterns.

Reads every recipe in data/hemomancy/recipe/scar/ and writes build/scar-patterns/contact_sheet.png: each scar's
name and tier, its 8x8 grid coloured by layer, and each layer's offering. This sheet is the owner's review of the
shapes and of the tier-3 authored offerings.

Run from the repository root:  python tools/model_export/scar_pattern_sheet.py
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
SCAR_DIR = ROOT / "src/main/resources/data/hemomancy/recipe/scar"
OUT = ROOT / "build/scar-patterns/contact_sheet.png"

# Layer colours for review only; the game's tints live in ScarCarvingRules.
LAYER_COLOURS = {
    1: (214, 52, 52),    # Temper enzyme
    2: (232, 170, 60),   # second layer (Sanguine Formation at tiers 2 and 3)
    3: (80, 170, 220),   # third layer (catalyst at tier 2, authored item at tier 3)
    4: (150, 220, 110),  # fourth layer (catalyst at tier 3)
}
BACKGROUND = (24, 18, 20)
PANEL = (40, 30, 33)
GROUND = (62, 50, 52)
TEXT = (232, 222, 214)
DIM = (160, 146, 140)

CELL = 22
GAP = 2
GRID = 8 * CELL + 7 * GAP
PAD = 12
TILE_W = GRID + 2 * PAD + 150
TILE_H = GRID + 2 * PAD + 30
COLUMNS = 5


def font(size: int):
    try:
        return ImageFont.truetype("arial.ttf", size)
    except OSError:
        return ImageFont.load_default()


def offering_name(ingredient: dict) -> str:
    if "tag" in ingredient:
        return "#" + ingredient["tag"]
    return ingredient["item"]


def short(name: str) -> str:
    return name.replace("minecraft:", "").replace("hemomancy:", "hemo:")


def draw_tile(sheet: ImageDraw.ImageDraw, x: int, y: int, scar_id: str, recipe: dict, title, small) -> None:
    sheet.rectangle([x, y, x + TILE_W - 6, y + TILE_H - 6], fill=PANEL)
    sheet.text((x + PAD, y + 6), f"{scar_id.replace('scar_', '')}  (tier {recipe['tier']})", fill=TEXT, font=title)
    gx, gy = x + PAD, y + 30
    for r, row in enumerate(recipe["pattern"]):
        for c, layer in enumerate(row):
            cx = gx + c * (CELL + GAP)
            cy = gy + r * (CELL + GAP)
            sheet.rectangle([cx, cy, cx + CELL - 1, cy + CELL - 1], fill=LAYER_COLOURS.get(layer, GROUND))
            if layer:
                sheet.text((cx + 7, cy + 4), str(layer), fill=BACKGROUND, font=small)
    lx = gx + GRID + 10
    for n, ingredient in enumerate(recipe["layers"], start=1):
        ly = gy + (n - 1) * 34
        count = sum(row.count(n) for row in recipe["pattern"])
        sheet.rectangle([lx, ly, lx + 12, ly + 12], fill=LAYER_COLOURS[n])
        sheet.text((lx + 18, ly - 1), f"layer {n}: {count} cells", fill=DIM, font=small)
        sheet.text((lx + 18, ly + 13), short(offering_name(ingredient)), fill=TEXT, font=small)


def main() -> None:
    recipes = []
    for path in sorted(SCAR_DIR.glob("*.json")):
        recipe = json.loads(path.read_text(encoding="utf-8"))
        recipes.append((path.stem, recipe))
    recipes.sort(key=lambda entry: (entry[1]["tier"], entry[0]))
    rows = (len(recipes) + COLUMNS - 1) // COLUMNS
    image = Image.new("RGB", (COLUMNS * TILE_W + 6, rows * TILE_H + 6), BACKGROUND)
    sheet = ImageDraw.Draw(image)
    title, small = font(16), font(11)
    for i, (scar_id, recipe) in enumerate(recipes):
        draw_tile(sheet, 6 + (i % COLUMNS) * TILE_W, 6 + (i // COLUMNS) * TILE_H, scar_id, recipe, title, small)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    image.save(OUT)
    print(f"wrote {OUT.relative_to(ROOT)} ({len(recipes)} scars)")


if __name__ == "__main__":
    main()
