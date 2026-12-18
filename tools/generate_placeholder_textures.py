#!/usr/bin/env python3
"""Generate placeholder worn-armor textures for the Allthemodium/Vibranium/Unobtainium sets.

Item icons already live in textures/item; only the worn-armor layers
(textures/entity/equipment/...) were missing. This writes flat, noisy 64x32
stand-ins so the armor renders in-game. Existing files are never overwritten,
so dropping real art into the same paths is safe. Pure Python, no packages.

Run from the project root:  py tools/generate_placeholder_textures.py
"""
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / 'src/main/resources/assets/abracadabra/textures/entity/equipment'

COLORS = {
    'allthemodium': (240, 196, 25),
    'vibranium': (155, 79, 214),
    'unobtainium': (47, 181, 232),
}

# (directory, file name) pairs. Allthemodium uses a base layer plus an overlay;
# the other two sets use a single layer. Leggings never have a base layer.
def targets():
    for metal in COLORS:
        for directory in ('humanoid', 'humanoid_baby'):
            if metal == 'allthemodium':
                yield directory, metal + '_base', metal, True
            yield directory, metal, metal, False
        yield 'humanoid_leggings', metal, metal, False

def shade(color, factor):
    return tuple(max(0, min(255, int(v * factor))) for v in color)

def pixels(color, dark, overlay):
    rows = []
    for y in range(32):
        row = []
        for x in range(64):
            noise = ((x * 7349 + y * 104729 + x * y * 31) % 17) / 17.0
            if overlay:
                # Sparse highlights over the darker base layer.
                row.append(shade(color, 1.15) + (255,) if (x + y * 3) % 5 == 0 else (0, 0, 0, 0))
            else:
                factor = (0.55 if dark else 0.82) + 0.28 * noise
                if x % 8 == 0 or y % 8 == 0:
                    factor *= 0.85
                row.append(shade(color, factor) + (255,))
        rows.append(row)
    return rows

def write_png(path, rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = b''.join(b'\x00' + b''.join(bytes(p) for p in row) for row in rows)
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)
    path.write_bytes(b'\x89PNG\r\n\x1a\n'
                     + chunk(b'IHDR', struct.pack('>IIBBBBB', 64, 32, 8, 6, 0, 0, 0))
                     + chunk(b'IDAT', zlib.compress(raw, 9))
                     + chunk(b'IEND', b''))

def main():
    written = 0
    for directory, name, metal, is_base in targets():
        path = BASE / directory / f'{name}.png'
        if path.exists():
            continue
        # allthemodium.png is the overlay layer drawn over allthemodium_base.png
        overlay = metal == 'allthemodium' and not is_base and directory != 'humanoid_leggings'
        write_png(path, pixels(COLORS[metal], is_base, overlay))
        written += 1
    print(f'Wrote {written} placeholder armor textures (existing files were kept).')

if __name__ == '__main__':
    main()
