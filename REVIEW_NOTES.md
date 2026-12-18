# Abracadabra standalone integration review

Baseline: `954eb75590d264d3ad18bb37e2706c7cf7048780` (`master`).
Target remains Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25.

## Fixes

- Removed the non-portable `run/mods/alltheores-4.0.4.jar` compile and local runtime dependencies and unused AllTheOres tag alias. The Gradle wrapper is executable on Unix.
- The three advanced metals have local raw, ingot, nugget, dust, gear, plate and rod items. Their existing special block registration and worldgen remain separate, avoiding re-registration of the same IDs. Recipe generation and checked-in recipes/advancements now cover those metals.
- Advanced hammer crafts and permanent smithing-template chains use local items. Permanent templates are still non-stackable and returned by crafting; advanced hammers remain non-stackable and take no crafting durability damage. Existing hammer multipliers are deliberately unchanged.
- Removed the old external advanced-template duplication recipes, which had no valid standalone outputs, and removed the old netherite-scrap-to-dust recipe: remapping it to local ingot dust would turn scrap into finished netherite ingots. The ancient-debris-to-scrap recipe remains.
- Fixed malformed echo-shard JSON and the steel-dust result/iron-dust tag. The optional AE2 and ExtendedAE recipes now load only with their respective mods. Added material-specific common tags for local dusts, raw materials, ingots, nuggets, gears, rods and plates.
- Restored every registered blockstate and standalone item model using existing repository textures; stairs, slabs, and walls have shape-specific models and vegetation uses crossed planes. Missing `other_allthemodium_ore.png` is temporarily represented by the existing deepslate-allthemodium ore texture. No new third-party assets were downloaded or copied.
- Added mining/harvest, wall and vegetation tags for the manually registered block families. Existing terrain and decorative items appear in the Materials tab; extra dusts are visible too. Standard hammers still expend crafting durability.
- Fixed the Other dimension's missing noise-settings reference with a temporary ancient-stone flat generator. Its ordinary custom ores now have configured and placed features and are included in its biome modifier. This is a functional placeholder; it does not reproduce AllTheModium's landscape. Existing hand-authored dimension type and biome JSON are authoritative. Removed unused, competing Java dimension-provider stubs.
- Ancient fern can survive on ancient terrain. Ancient grass no longer turns to dirt merely because a small plant is above it, and bone meal directly plants existing ancient vegetation instead of looking up an unregistered feature.
- The old cube-only client model provider was replaced with committed asset JSON and `tools/generate_models.py`. Server-side data generation remains Java-based, exposed through `runData` and `runServerData`.

## Verify locally in IntelliJ (Windows)

Set the Gradle JVM to JDK 25, reload the Gradle project, and run these from the project root:

```powershell
.\gradlew.bat build
.\gradlew.bat runServerData
py tools/generate_models.py
py tools/validate_resources.py
.\gradlew.bat runClient
```

Python is required only to regenerate or validate the committed model JSON; it is not a runtime or build dependency. The committed assets are already included with the project. Use a clean development run before testing with ATM11. Test ore drops, advanced hammer crafts and durability, local advanced ingot refining and storage-block conversions, all template crafting, the Mining dimension and the Other dimension; do not open an important existing world until the changes have been verified in a disposable world.

## Verification completed in the review environment

- OpenJDK 25 compiler parser: **34 Java files, zero Java syntax errors**. This is parsing only, not type-checking against Minecraft/NeoForge.
- `python tools/validate_resources.py`: **3,737 JSON documents, 171 registered-block states, 349 item definitions (including 171 block items), passed**.
- The Gradle project build was attempted with Gradle 9.2.1 and Java 25, but the environment could not retrieve the Foojay Gradle plugin dependency. The `compileJava` and server data generation tasks therefore could not execute. A successful build/launch, the Minecraft registry codecs and gameplay behaviour remain to be verified on the user's machine.
- The original GitHub repository was not changed remotely. Apply the supplied patch from the original commit or replace the source with the corrected project ZIP. Review the changes before committing/pushing.
