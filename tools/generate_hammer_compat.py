#!/usr/bin/env python3
"""Generate optional Abracadabra hammer interoperability recipes.

The catalog contains item registry IDs discovered in public common material
tags from the user's AllTheOres 4.0.4 and AllTheModium 26.1.2-4.3.0 JARs.
No third-party code, artwork, or recipe files are included. No JAR is needed
to regenerate these files. Every integration recipe is guarded by mod_loaded.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CATALOG = json.loads((ROOT / "tools/hammer_compat_catalog.json").read_text())
OUTPUT = ROOT / "src/main/resources/data/abracadabra/recipe/compat/hammer"
TIERS = {
    "standard": ("#abracadabra:standard_ore_hammers", 1),
    "allthemodium": ("abracadabra:allthemodium_ore_hammer", 2),
    "vibranium": ("abracadabra:vibranium_ore_hammer", 3),
    "unobtainium": ("abracadabra:unobtainium_ore_hammer", 4),
}
SIGNATURES = set()
COUNT = 0


def write(mod, tier, material, kind, input_id, recipe):
    global COUNT
    recipe["neoforge:conditions"] = [{"type": "neoforge:mod_loaded", "modid": mod}]
    path = OUTPUT / mod / tier / material / (kind + "_" + input_id.replace(":", "_") + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8")
    COUNT += 1


def dust_or_gem(mod, material, base_amount, kind, input_id, output_id):
    # Vanilla base materials are already served by Abracadabra's native
    # recipes. Avoid competing recipes for the same hammer and input.
    if not input_id.startswith(mod + ":"):
        return
    for tier, (hammer, factor) in TIERS.items():
        key = ("shapeless", hammer, input_id)
        if key in SIGNATURES:
            raise ValueError(f"Ambiguous hammer recipe: {key}")
        SIGNATURES.add(key)
        write(mod, tier, material, kind, input_id, {
            "type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [hammer, input_id],
            "result": {"id": output_id, "count": base_amount * factor},
        })


def part(mod, material, kind, input_id, output_id):
    # A two-ingot plate and a two-ingot rod use different patterns. This
    # follows the existing Abracadabra plate layout and a distinct vertical
    # arrangement for rods. Tool tier does not multiply plates or rods.
    pattern = ["HI", "I "] if kind == "plate" else ["IH", "I "]
    for tier, (hammer, factor) in TIERS.items():
        key = ("shaped", kind, hammer, input_id)
        if key in SIGNATURES:
            raise ValueError(f"Ambiguous hammer recipe: {key}")
        SIGNATURES.add(key)
        write(mod, tier, material, kind, input_id, {
            "type": "minecraft:crafting_shaped", "category": "misc",
            "pattern": pattern, "key": {"H": hammer, "I": input_id},
            "result": {"id": output_id, "count": 1},
        })


def external(group, material, mod):
    return [x for x in group.get(material, []) if x.startswith(mod + ":")]


for mod, groups in CATALOG.items():
    resources = set().union(*(set(groups[g]) for g in ("ingots", "raw_materials", "gems", "ores")))
    for material in sorted(resources):
        dust = external(groups["dusts"], material, mod)
        raw = external(groups["raw_materials"], material, mod)
        gem = external(groups["gems"], material, mod)
        if dust:
            for group, amount in (("ingots", 1), ("raw_materials", 2), ("gems", 1)):
                for source in external(groups[group], material, mod):
                    dust_or_gem(mod, material, amount, group + "_to_dust", source, dust[0])
        for source in external(groups["ores"], material, mod):
            if gem:
                dust_or_gem(mod, material, 2, "ore_to_gem", source, gem[0])
            elif mod == "allthemodium" and raw:
                dust_or_gem(mod, material, 2, "ore_to_raw", source, raw[0])
            elif dust:
                dust_or_gem(mod, material, 2, "ore_to_dust", source, dust[0])

        # Optional external plates/rods, including vanilla ingots such as
        # iron and copper for which Abracadabra registers no native plate/rod.
        inputs = groups["ingots"].get(material, []) or groups["gems"].get(material, [])
        for kind in ("plate", "rod"):
            products = external(groups[kind + "s"], material, mod)
            if products:
                for source in inputs:
                    part(mod, material, kind, source, products[0])

print(f"Wrote {COUNT} optional hammer recipes for {', '.join(CATALOG)}.")
