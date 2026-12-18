# Stage 3 — Original dimension terrain

Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25

This incremental update preserves both existing dimension IDs and dimension types:
`abracadabra:mining` and `abracadabra:other`. The original flat generators
are replaced with two independent noise-based generators. The fixed biome
IDs are unchanged so all existing NeoForge ore and tree biome modifiers
continue to target the correct dimensions.

## Mining Dimension

- Gently rolling plateau, nominal surface Y=238; terrain height is bounded
  approximately between Y=213 and Y=263 (actual noise determines the slope).
- Grass and shallow dirt at the surface, then stone down to Y=128,
  deepslate from Y=65 to 127, netherrack from Y=1 to 64, and end stone
  below Y=1; randomized bedrock at the bottom.
- Underground connected noise caves, restricted to Y=-54 through 174.
- Existing mining ore distributions are preserved; the four host layers
  remain compatible with their existing configured and placed features.
- No natural mob spawning is introduced. No flooded aquifers or lakes.

## The Other

- Original hills and valleys with a nominal surface Y=88 (base terrain
  bounded approximately between Y=37 and Y=139, before trees).
- Ancient stone throughout the underground; ancient grass, dirt and
  patches of ancient podzol at the surface, randomized bedrock floor.
- Underground noise caves from Y=-54 through 69.
- Both ancient and soul trees remain in the existing vegetation modifier.
- Existing Other ore features remain unchanged. No new structures,
  hostile mob rules, or additional biomes are introduced in this stage.

Terrain is deterministic by world seed. This is an independent design and
does not include the AllTheModium JAR, its code, terrain data, or assets.

## Testing

A vanilla Minecraft 26.1.2 server accepted both noise configurations and
generated 81 full chunks in each dimension at seed 573481. The test used
vanilla block stand-ins for custom registered blocks (tuff for ancient
stone, vanilla grass/dirt/podzol, oak and spruce wood) and included
representative ore and tree features directly in the test biomes in place
of NeoForge modifiers. This verified the vanilla terrain codecs,
non-flat surfaces, bedrock, the four mining strata, underground air
pockets, coal and nether quartz generation, and both proxy tree types.
It did not validate the full Abracadabra NeoForge registration/modifier
chain, actual custom block behavior, or every existing ore feature.
Full Gradle build and mod launch remain to be tested in the development
environment.

The static validator checked 4,088 JSON resources, 201 blockstates and
379 item definitions including the new local noise and density references.

## In-game test

Apply the incremental patch to the Stage 2 project, then run:

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

The new noise resources are static main resources; normal server
data generation does not overwrite them. When editing the terrain source,
run `py tools/generate_dimension_terrain.py` and
`py tools/validate_resources.py` before rebuilding.

In a disposable new creative world with cheats enabled:

```mcfunction
/gamemode spectator
/execute in abracadabra:mining run tp @s 0 280 0
/execute in abracadabra:other run tp @s 0 170 0
/execute in minecraft:overworld run tp @s 0 150 0
```

Stay in spectator mode until you descend to a known safe location.
Back up your saves. Already generated chunks will not be reshaped
by this change; old worlds may also retain their original generator
in saved dimension settings. Use a new test world for reliable verification.
