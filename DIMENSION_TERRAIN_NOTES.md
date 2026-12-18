# Dimensions

Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25

All three dimensions are defined to match AllTheModium 4.3.0's settings.

| Dimension | Generator | Notes |
| --- | --- | --- |
| `abracadabra:mining` | `minecraft:flat` | Bedrock 1, end stone 64, netherrack 64, deepslate 64, stone 119, dirt 4, grass 1 (top block at Y=252). Height 384 from Y=-64. |
| `abracadabra:other` | `minecraft:noise` | Original noise terrain (`tools/generate_dimension_terrain.py`). Dimension type: 512 tall from Y=-64, fixed time, End sky, dark-red fog, `fast_lava`, sky light 4, respawn anchors work, piglins do not zombify. Terrain itself uses 384 of the 512 blocks. |
| `abracadabra:the_beyond` | `minecraft:noise` (void) | Every noise-router input is 0, so the dimension is empty air. Coordinate scale 50, 512 tall from Y=-128. Reach it with `/execute in abracadabra:the_beyond run tp @s 0 100 0`. |

The Other still uses a single fixed biome and its own terrain shape. AllTheModium's
Other mixes seven biomes; that is not implemented yet.

## Regenerating

- `py tools/generate_dimension_terrain.py` rewrites only the Other's noise, density
  functions, noise settings and dimension JSON. The Mining dimension is hand-authored
  flat JSON and is not touched.
- `py tools/validate_resources.py` checks that every dimension, noise setting,
  biome and tag reference resolves. A noise column must fit inside its dimension type.

## Testing

Use a new creative world; existing worlds keep their old dimension settings.

```mcfunction
/gamemode spectator
/execute in abracadabra:mining run tp @s 0 270 0
/execute in abracadabra:other run tp @s 0 170 0
/execute in abracadabra:the_beyond run tp @s 0 100 0
```
