#!/usr/bin/env python3
"""Write original 26.1.2 noise-driven terrain settings for Abracadabra.

This feature owns only dimension, noise, density-function and noise-settings
resources in src/main/resources. The existing biome modifiers still own ores
and tree generation. No external mod's terrain data is required.
"""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "src/main/resources/data/abracadabra"
NS = "abracadabra:"


def write(path, data):
    path = DATA / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def binary(kind, a, b):
    return {"type": "minecraft:" + kind, "argument1": a, "argument2": b}


def unary(kind, argument):
    return {"type": "minecraft:" + kind, "argument": argument}


def noise(name, xz=1.0, y=0.0):
    return {"type": "minecraft:noise", "noise": NS + name, "xz_scale": xz, "y_scale": y}


def clamp(function, low, high):
    return {"type": "minecraft:clamp", "input": function, "min": low, "max": high}


def state(block):
    return {"Name": block}


def block_rule(block):
    return {"type": "minecraft:block", "result_state": state(block)}


def when(test, rule):
    return {"type": "minecraft:condition", "if_true": test, "then_run": rule}


def sequence(*rules):
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def floor_depth(offset):
    return {"type": "minecraft:stone_depth", "surface_type": "floor",
            "offset": offset, "add_surface_depth": False, "secondary_depth_range": 0}


def above(y):
    return {"type": "minecraft:y_above", "anchor": {"absolute": y},
            "surface_depth_multiplier": 0, "add_stone_depth": False}


def bedrock(name):
    return when({
        "type": "minecraft:vertical_gradient",
        "random_name": NS + name + "/bedrock_floor",
        "true_at_and_below": {"above_bottom": 0},
        "false_at_and_above": {"above_bottom": 5},
    }, block_rule("minecraft:bedrock"))


def surface_layer(top, subsoil):
    return when({"type": "minecraft:above_preliminary_surface"}, sequence(
        when(floor_depth(0), top),
        when(floor_depth(3), block_rule(subsoil)),
    ))


def mining_rules():
    # All four host strata must be installed before ore features run.
    return sequence(
        bedrock("mining"),
        when(above(180), surface_layer(block_rule("minecraft:grass_block"), "minecraft:dirt")),
        when(above(128), block_rule("minecraft:stone")),
        when(above(65), block_rule("minecraft:deepslate")),
        when(above(1), block_rule("minecraft:netherrack")),
        block_rule("minecraft:end_stone"),
    )


def other_rules():
    patch = when({
        "type": "minecraft:noise_threshold", "noise": NS + "other/soil",
        "min_threshold": 0.24, "max_threshold": 2.0,
    }, block_rule(NS + "ancient_podzol"))
    return sequence(
        bedrock("other"),
        surface_layer(sequence(patch, block_rule(NS + "ancient_grass")), NS + "ancient_dirt"),
        block_rule(NS + "ancient_stone"),
    )


def define_dimension(name, base_y, hills, detail, cave_top, cave_width, host, rules):
    write("worldgen/noise/" + name + "/hills", {"firstOctave": -8, "amplitudes": [1.0, 0.65, 0.3]})
    write("worldgen/noise/" + name + "/detail", {"firstOctave": -5, "amplitudes": [1.0, 0.4]})
    for key in ("cave_a", "cave_b"):
        write("worldgen/noise/" + name + "/" + key, {"firstOctave": -6, "amplitudes": [1.0, 0.6]})
    height = binary("add", base_y, binary("add",
        binary("mul", hills, clamp(noise(name + "/hills"), -1.0, 1.0)),
        binary("mul", detail, clamp(noise(name + "/detail"), -1.0, 1.0))))
    write("worldgen/density_function/" + name + "/surface_height", unary("cache_2d", height))
    h = NS + name + "/surface_height"
    terrain = binary("mul", 0.055, binary("add", h, binary("mul", -1.0, "minecraft:y")))
    # The intersection of two independently seeded noise bands yields tunnels
    # rather than a single set of parallel caves. Keep them below the plateau.
    cavern = binary("add", -cave_width, binary("max",
        unary("abs", noise(name + "/cave_a", 1.0, 0.85)),
        unary("abs", noise(name + "/cave_b", 1.0, 0.85))))
    caves = {"type": "minecraft:range_choice", "input": "minecraft:y",
             "min_inclusive": -54.0, "max_exclusive": float(cave_top),
             "when_in_range": binary("min", terrain, cavern), "when_out_of_range": terrain}
    write("worldgen/density_function/" + name + "/terrain", unary("interpolated", caves))
    router = dict.fromkeys(("barrier", "continents", "depth", "erosion", "fluid_level_floodedness",
                            "fluid_level_spread", "lava", "ridges", "temperature", "vegetation",
                            "vein_gap", "vein_ridged", "vein_toggle"), 0.0)
    router.update({"final_density": NS + name + "/terrain", "preliminary_surface_level": h})
    write("worldgen/noise_settings/" + name, {
        "aquifers_enabled": False,
        "default_block": state(host),
        "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}},
        "disable_mob_generation": name == "mining",
        "legacy_random_source": False,
        "noise": {"height": 384, "min_y": -64, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": router,
        "ore_veins_enabled": False,
        "sea_level": -64,
        "spawn_target": [],
        "surface_rule": rules,
    })
    write("dimension/" + name, {
        "type": NS + name,
        "generator": {
            "type": "minecraft:noise",
            "settings": NS + name,
            "biome_source": {"type": "minecraft:fixed", "biome": NS + name},
        },
    })


write("worldgen/noise/other/soil", {"firstOctave": -5, "amplitudes": [1.0, 0.5]})
define_dimension("mining", 238.0, 18.0, 7.0, 175, 0.14, "minecraft:stone", mining_rules())
define_dimension("other", 88.0, 38.0, 13.0, 70, 0.18, NS + "ancient_stone", other_rules())
print("Wrote both custom noise dimensions, 9 noises, 4 density functions and 2 noise settings.")
