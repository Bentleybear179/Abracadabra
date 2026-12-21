# Dimensions

Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25

All three dimensions are defined to match AllTheModium 4.3.0's settings.

| Dimension | Generator | Notes |
| --- | --- | --- |
| `abracadabra:mining` | `minecraft:flat` | Bedrock 1, end stone 64, netherrack 64, deepslate 64, stone 119, dirt 4, grass 1 (top block at Y=252). Height 384 from Y=-64. |
| `abracadabra:other` | `minecraft:noise` | AllTheModium's terrain and multi-noise layout of seven biomes: The Other (ancient trees), desert, desert hills, crimson forest (demonic trees), warped forest (soul trees), soul sand valley and basalt deltas (soul lava deltas). Ores and cave vines generate in all but basalt deltas. Dimension type: 512 tall from Y=-64, fixed time, End sky, dark-red fog, `fast_lava`, sky light 4, respawn anchors work, piglins do not zombify. Terrain itself uses 384 of the 512 blocks. |
| `abracadabra:the_beyond` | `minecraft:noise` (void) | Every noise-router input is 0, so the dimension is empty air. Coordinate scale 50, 512 tall from Y=-128. Reach it with `/execute in abracadabra:the_beyond run tp @s 0 100 0`. |

## Regenerating

- All three dimensions are hand-written JSON. The Other's features are listed directly
  in its seven biome files (`worldgen/biome/`), not added by biome modifiers.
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
