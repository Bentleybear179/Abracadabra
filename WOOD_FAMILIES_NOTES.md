# Abracadabra – ancient and soul wood families

Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25

## Changes

Based on GitHub commit `46c4d756c1beddeaa3194792f9224ebe41a3c8a3` (fixed initial bugs).
This update also restores the missing files from the preceding review, including generated resources, and removes obsolete/conflicting files that remained in the pushed revision. The stage-one wood work adds two complete building families (30 registered blocks, 16 crafting recipes):

- Three normal log variants and stripped log for each family; axe stripping is registered through NeoForge's strippables data map.
- Leaves, lower-leaf variants, saplings, planks, stairs, slabs, fences, fence gates, doors, trapdoors and bookshelves.
- Original broad ancient trees and taller, compact soul trees, grown from saplings and configured to generate in new chunks in Abracadabra's Other biome.
- Vanilla-compatible building-block behaviour, loot and tags, creative tab integration, translations, item and shape-aware block models.
- Existing Abracadabra repository textures are used; the separately supplied AllTheModium JAR is not included and is not a runtime dependency.

The Other retains the existing flat terrain definition from the previous correction; this update does not implement a new terrain generator, structures or progression system. Existing chunks do not retroactively regenerate vegetation.

## Validation

- All 36 Java files passed the JDK 25 Java syntax parser.
- The two new family/world-generation classes were compiled in isolation against the Minecraft 26.1.2 client JAR, with a minimal MODID stub.
- Resource validator checked 3,968 JSON documents, 201 blockstates and 379 item definitions, including local recipe, tag, loot, model, texture and world-generation references.
- A complete Gradle build and server data generation were attempted, but dependency resolution stopped at the Foojay Gradle toolchain resolver plugin (1.0.0) in this environment. The complete mod has **not** been compiled or launched here. In-game tests remain necessary.

## Apply and test

The packaged patch is relative to the stated GitHub commit. Use a fresh checkout of that commit or ensure your local working tree is clean. Back up any uncommitted changes before applying the patch. Alternatively, extract the full project archive into a new folder, preserving your existing project.

From the project folder in a Windows terminal with JDK 25 configured:

```powershell
.\gradlew.bat build
.\gradlew.bat runServerData
py tools/generate_models.py
py tools/validate_resources.py
.\gradlew.bat runClient
```

Use a disposable creative test world with cheats enabled:

```mcfunction
/execute in abracadabra:other run tp @s 0 67 0
/give @s abracadabra:ancient_sapling
/give @s abracadabra:soul_sapling
/place feature abracadabra:trees/ancient
/place feature abracadabra:trees/soul
```

Place features in clear space with suitable soil and verify that saplings grow, axes strip logs, recipe outputs and drops work, doors/fences/stairs connect correctly, and trees appear in newly generated Other chunks. Verify mining-dimension access with `/execute in abracadabra:mining run tp @s 0 67 0` only after checking the destination surface height (spectator mode is safest). Return to the overworld with `/execute in minecraft:overworld run tp @s 0 100 0` in spectator mode or choose a known safe position.
