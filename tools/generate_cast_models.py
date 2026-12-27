#!/usr/bin/env python3
"""Writes the models of the Casting Table, one for each cast.

A cast lies in the table, level with its rim. Its texture is the top, and every edge of the
hole in it gets a wall, so run this again after changing a cast_*.png. Needs Pillow.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/abracadabra"
RIM = 1  # width of the rim
FLOOR = 15  # height of the bottom of the hole
TOP = 16  # height of the cast
SCALE = (16 - 2 * RIM) / 16


def box(start, end, up="#bottom"):
    faces = {side: {"texture": "#side"} for side in ("north", "south", "west", "east")}
    return {"from": start, "to": end, "faces": {"up": {"texture": up}, "down": {"texture": "#bottom"}, **faces}}


def table():
    far = 16 - RIM
    legs = [box([x, 0, z], [x + 4, 10, z + 4]) for x in (0, 12) for z in (0, 12)]
    rim = [box([0, FLOOR, 0], [16, 16, RIM], "#top"), box([0, FLOOR, far], [16, 16, 16], "#top"),
           box([0, FLOOR, RIM], [RIM, 16, far], "#top"), box([far, FLOOR, RIM], [16, 16, far], "#top")]
    return legs + [box([0, 10, 0], [16, FLOOR, 16])] + rim


def at(pixel):
    return round(RIM + pixel * SCALE, 4)


def walls(image):
    alpha = image.convert("RGBA").getchannel("A")

    def hole(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and alpha.getpixel((x, y)) < 128

    # The side a wall faces, and from a pixel of the hole the step to the metal behind it.
    for face, (dx, dy) in {"south": (0, -1), "north": (0, 1), "east": (-1, 0), "west": (1, 0)}.items():
        for line in range(16):
            start = None
            for i in range(17):
                x, y = (i, line) if dy else (line, i)
                edge = i < 16 and hole(x, y) and not hole(x + dx, y + dy)
                if edge and start is None:
                    start = i
                elif not edge and start is not None:
                    plane = at(line + (dx + dy > 0))
                    metal = min(max(line + dx + dy, 0), 15)
                    if dy:
                        ends, uv = ([at(start), FLOOR, plane], [at(i), TOP, plane]), [start, metal, i, metal + 1]
                        rotation = 0
                    else:
                        ends, uv = ([plane, FLOOR, at(start)], [plane, TOP, at(i)]), [metal, start, metal + 1, i]
                        rotation = 90
                    side = {"texture": "#cast", "uv": uv}
                    if rotation:
                        side["rotation"] = rotation
                    yield {"from": ends[0], "to": ends[1], "faces": {face: side}}
                    start = None


def model(cast):
    top = {"from": [RIM, TOP, RIM], "to": [16 - RIM, TOP, 16 - RIM], "faces": {"up": {"texture": "#cast", "uv": [0, 0, 16, 16]}}}
    image = Image.open(ASSETS / f"textures/block/cast_{cast}.png")
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {
            "particle": "abracadabra:block/casting_table_side",
            "top": "abracadabra:block/casting_top",
            "side": "abracadabra:block/casting_table_side",
            "bottom": "abracadabra:block/casting_bottom",
            "cast": f"abracadabra:block/cast_{cast}",
        },
        "elements": table() + [top] + list(walls(image)),
    }


for path in sorted((ASSETS / "textures/block").glob("cast_*.png")):
    name = path.stem.removeprefix("cast_")
    target = ASSETS / "models/block" / ("casting_table.json" if name == "blank" else f"casting_table_{name}.json")
    target.write_text(json.dumps(model(name), indent=2) + "\n")
    print(target.name)
