#!/usr/bin/env python3
"""
Deterministic datapack JSON generator for Winterheart (Minecraft 1.21.1).
Generates structure_sets, tags, recipes, loot_tables, and advancements.
"""

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "src" / "main" / "resources" / "data"
WH = DATA / "winterheart"
MC = DATA / "minecraft"


def write_json(path: Path, data: dict):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def gen_structure_sets():
    sets = [
        ("storyteller_cabins", "winterheart:storyteller_cabin", 26, 8, 41827361),
        ("glacier_obelisks", "winterheart:glacier_obelisk", 22, 6, 51928472),
        ("winterheart_shrines", "winterheart:winterheart_shrine", 42, 14, 62039583),
        ("wayfarer_shrines", "winterheart:wayfarer_shrine", 18, 5, 73140694),
    ]
    for name, struct_id, spacing, separation, salt in sets:
        write_json(WH / "worldgen" / "structure_set" / f"{name}.json", {
            "placement": {
                "type": "minecraft:random_spread",
                "salt": salt,
                "separation": separation,
                "spacing": spacing,
            },
            "structures": [
                {"structure": struct_id, "weight": 1}
            ],
        })


def gen_tags():
    write_json(WH / "tags" / "worldgen" / "biome" / "eternal_winter_exempt.json", {
        "values": [
            "#minecraft:is_nether",
            "#minecraft:is_end",
            "minecraft:the_void",
            "winterheart:geothermal_springs",
        ]
    })

    write_json(WH / "tags" / "worldgen" / "biome" / "has_structure" / "storyteller_cabin.json", {
        "values": ["winterheart:frostwood_forest", "minecraft:snowy_taiga"]
    })
    write_json(WH / "tags" / "worldgen" / "biome" / "has_structure" / "glacier_obelisk.json", {
        "values": ["winterheart:frost_dunes", "minecraft:ice_spikes"]
    })
    write_json(WH / "tags" / "worldgen" / "biome" / "has_structure" / "winterheart_shrine.json", {
        "values": ["winterheart:frost_dunes", "minecraft:snowy_plains", "minecraft:frozen_peaks"]
    })
    write_json(WH / "tags" / "worldgen" / "biome" / "has_structure" / "wayfarer_shrine.json", {
        "values": ["minecraft:snowy_plains", "winterheart:frostwood_forest"]
    })

    write_json(WH / "tags" / "worldgen" / "structure" / "shrines.json", {
        "values": ["winterheart:winterheart_shrine"]
    })

    write_json(MC / "tags" / "worldgen" / "biome" / "has_structure" / "village_snowy.json", {
        "replace": False,
        "values": ["winterheart:frostwood_forest"]
    })

    # Block & Item tags
    for sub in ["block", "item"]:
        write_json(MC / "tags" / sub / "logs_that_burn.json", {
            "replace": False,
            "values": ["winterheart:frostwood_log", "winterheart:stripped_frostwood_log"]
        })
        write_json(MC / "tags" / sub / "planks.json", {
            "replace": False,
            "values": ["winterheart:frostwood_planks"]
        })
        write_json(MC / "tags" / sub / "leaves.json", {
            "replace": False,
            "values": ["winterheart:frostwood_leaves"]
        })
        write_json(MC / "tags" / sub / "saplings.json", {
            "replace": False,
            "values": ["winterheart:frostwood_sapling"]
        })
        write_json(MC / "tags" / sub / "wooden_fences.json", {
            "replace": False,
            "values": ["winterheart:frostwood_fence"]
        })
        write_json(MC / "tags" / sub / "wooden_stairs.json", {
            "replace": False,
            "values": ["winterheart:frostwood_stairs"]
        })
        write_json(MC / "tags" / sub / "wooden_slabs.json", {
            "replace": False,
            "values": ["winterheart:frostwood_slab"]
        })
        write_json(MC / "tags" / sub / "smelts_to_glass.json", {
            "replace": False,
            "values": ["winterheart:frost_sand"]
        })

    write_json(MC / "tags" / "block" / "mineable" / "axe.json", {
        "replace": False,
        "values": [
            "winterheart:frostwood_log",
            "winterheart:stripped_frostwood_log",
            "winterheart:frostwood_planks",
            "winterheart:frostwood_stairs",
            "winterheart:frostwood_slab",
            "winterheart:frostwood_fence",
            "winterheart:offering_table",
        ]
    })
    write_json(MC / "tags" / "block" / "mineable" / "pickaxe.json", {
        "replace": False,
        "values": [
            "winterheart:carved_froststone",
            "winterheart:froststone_bricks",
            "winterheart:geothermal_vent",
            "winterheart:winter_hearth",
            "winterheart:hearth_kettle",
            "winterheart:frost_chime",
            "winterheart:carved_winter_lantern",
            "winterheart:hearth_lantern",
        ]
    })
    write_json(MC / "tags" / "block" / "mineable" / "shovel.json", {
        "replace": False,
        "values": ["winterheart:frost_sand"]
    })
    write_json(MC / "tags" / "block" / "mineable" / "hoe.json", {
        "replace": False,
        "values": ["winterheart:frostwood_leaves"]
    })
    write_json(MC / "tags" / "block" / "rabbits_spawnable_on.json", {
        "replace": False,
        "values": ["winterheart:frost_sand"]
    })
    for sub in ("block", "item"):
        write_json(MC / "tags" / sub / "sand.json", {
            "replace": False,
            "values": ["winterheart:frost_sand"]
        })


def shaped(name, pattern, key, result_id, count=1, category="misc"):
    write_json(WH / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shaped",
        "category": category,
        "pattern": pattern,
        "key": key,
        "result": {"id": result_id, "count": count},
    })


def shapeless(name, ingredients, result_id, count=1, category="misc"):
    write_json(WH / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shapeless",
        "category": category,
        "ingredients": ingredients,
        "result": {"id": result_id, "count": count},
    })


def item_ref(item_id):
    return {"item": item_id}


def tag_ref(tag_id):
    return {"tag": tag_id}


def gen_recipes():
    # Wood set
    shapeless("frostwood_planks", [item_ref("winterheart:frostwood_log")], "winterheart:frostwood_planks", 4, "building")
    shapeless("frostwood_planks_from_stripped", [item_ref("winterheart:stripped_frostwood_log")], "winterheart:frostwood_planks", 4, "building")
    shaped("frostwood_stairs", ["#  ", "## ", "###"], {"#": item_ref("winterheart:frostwood_planks")}, "winterheart:frostwood_stairs", 4, "building")
    shaped("frostwood_slab", ["###"], {"#": item_ref("winterheart:frostwood_planks")}, "winterheart:frostwood_slab", 6, "building")
    shaped("frostwood_fence", ["#S#", "#S#"], {"#": item_ref("winterheart:frostwood_planks"), "S": item_ref("minecraft:stick")}, "winterheart:frostwood_fence", 3, "building")

    # Stone (frost_sand smelting is handled cleanly via #minecraft:smelts_to_glass)
    shaped("froststone_bricks", ["SS", "SP"], {"S": item_ref("minecraft:stone_bricks"), "P": item_ref("minecraft:packed_ice")}, "winterheart:froststone_bricks", 4, "building")
    shaped("carved_froststone", ["#", "#"], {"#": item_ref("winterheart:froststone_bricks")}, "winterheart:carved_froststone", 2, "building")
    redundant = WH / "recipe" / "frost_sand_to_glass.json"
    if redundant.exists():
        redundant.unlink()

    # Traditions & Hearth
    shaped("winter_hearth", ["SCS", "SFS", "SSS"], {
        "S": item_ref("minecraft:cobblestone"),
        "C": item_ref("minecraft:iron_ingot"),
        "F": item_ref("minecraft:campfire"),
    }, "winterheart:winter_hearth", 1, "misc")

    shaped("hearth_kettle", ["I I", "C C", "CCC"], {
        "I": item_ref("minecraft:iron_ingot"),
        "C": item_ref("minecraft:copper_ingot"),
    }, "winterheart:hearth_kettle", 1, "misc")

    shaped("frost_chime", [" W ", "CRC", "C C"], {
        "W": item_ref("winterheart:frostwood_planks"),
        "C": item_ref("minecraft:copper_ingot"),
        "R": item_ref("winterheart:ancient_rime_shard"),
    }, "winterheart:frost_chime", 1, "misc")

    shaped("carved_winter_lantern", ["III", "ITI", "III"], {
        "I": item_ref("minecraft:iron_nugget"),
        "T": item_ref("winterheart:lantern_berries"),
    }, "winterheart:carved_winter_lantern", 1, "misc")

    shaped("hearth_lantern", ["NNN", "NBN", "NNN"], {
        "N": item_ref("minecraft:gold_nugget"),
        "B": item_ref("minecraft:torch"),
    }, "winterheart:hearth_lantern", 1, "misc")

    shaped("offering_table", ["WBW", " P ", " P "], {
        "W": tag_ref("minecraft:wool"),
        "B": item_ref("winterheart:lantern_berries"),
        "P": item_ref("winterheart:frostwood_planks"),
    }, "winterheart:offering_table", 1, "misc")

    shapeless("ember_heart_log", [
        item_ref("winterheart:frostwood_log"),
        item_ref("minecraft:charcoal"),
        item_ref("winterheart:lantern_berries"),
    ], "winterheart:ember_heart_log", 2, "misc")

    shapeless("warmth_bundle", [
        tag_ref("minecraft:wool"),
        item_ref("winterheart:lantern_berries"),
        item_ref("minecraft:bread"),
        item_ref("minecraft:coal"),
    ], "winterheart:warmth_bundle", 1, "misc")

    shapeless("frost_flatbread", [
        item_ref("minecraft:wheat"),
        item_ref("minecraft:snowball"),
        item_ref("winterheart:lantern_berries"),
    ], "winterheart:frost_flatbread", 2, "misc")

    # Winter Attire Armor
    shaped("winter_hood", ["WWW", "L L"], {
        "W": tag_ref("minecraft:wool"),
        "L": item_ref("minecraft:leather"),
    }, "winterheart:winter_hood", 1, "equipment")

    shaped("winter_coat", ["W W", "WLW", "WLW"], {
        "W": tag_ref("minecraft:wool"),
        "L": item_ref("minecraft:leather"),
    }, "winterheart:winter_coat", 1, "equipment")

    shaped("winter_leggings", ["WLW", "W W", "L L"], {
        "W": tag_ref("minecraft:wool"),
        "L": item_ref("minecraft:leather"),
    }, "winterheart:winter_leggings", 1, "equipment")

    shaped("winter_boots", ["W W", "L L"], {
        "W": tag_ref("minecraft:wool"),
        "L": item_ref("minecraft:leather"),
    }, "winterheart:winter_boots", 1, "equipment")

    # 3 Legendary Relics
    shaped("eternal_hearth_lantern", ["GEG", "GLG", "GCG"], {
        "G": item_ref("minecraft:gold_ingot"),
        "E": item_ref("winterheart:lanterner_ember"),
        "L": item_ref("winterheart:hearth_lantern"),
        "C": item_ref("winterheart:glacier_core"),
    }, "winterheart:eternal_hearth_lantern", 1, "equipment")

    shaped("horn_of_calm", [" R ", "RHR", "WCR"], {
        "R": item_ref("winterheart:ancient_rime_shard"),
        "H": item_ref("minecraft:goat_horn"),
        "W": item_ref("winterheart:frostwood_log"),
        "C": item_ref("winterheart:glacier_core"),
    }, "winterheart:horn_of_calm", 1, "equipment")

    shaped("rime_compass", [" R ", "RCR", " B "], {
        "R": item_ref("winterheart:ancient_rime_shard"),
        "C": item_ref("minecraft:compass"),
        "B": item_ref("winterheart:lantern_berries"),
    }, "winterheart:rime_compass", 1, "equipment")


def simple_block_loot(block_id):
    return {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": block_id}],
            "rolls": 1.0,
        }]
    }


def gen_loot_tables():
    simple_blocks = [
        "frostwood_log", "stripped_frostwood_log", "frostwood_planks",
        "frostwood_stairs", "frostwood_fence", "frostwood_sapling",
        "frost_sand", "carved_froststone", "froststone_bricks",
        "geothermal_vent", "winter_hearth", "hearth_kettle",
        "frost_chime", "carved_winter_lantern", "hearth_lantern", "offering_table",
    ]
    for b in simple_blocks:
        write_json(WH / "loot_table" / "blocks" / f"{b}.json", simple_block_loot(f"winterheart:{b}"))

    # Slab loot table
    write_json(WH / "loot_table" / "blocks" / "frostwood_slab.json", {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:item",
                "functions": [
                    {
                        "add": False,
                        "conditions": [{
                            "block": "winterheart:frostwood_slab",
                            "condition": "minecraft:block_state_property",
                            "properties": {"type": "double"},
                        }],
                        "count": 2.0,
                        "function": "minecraft:set_count",
                    },
                    {"function": "minecraft:explosion_decay"},
                ],
                "name": "winterheart:frostwood_slab",
            }],
            "rolls": 1.0,
        }]
    })

    # Frostwood leaves loot table (shears/silk touch OR Fortune sapling + Fortune stick pool)
    not_shears_or_silk = {
        "condition": "minecraft:inverted",
        "term": {
            "condition": "minecraft:any_of",
            "terms": [
                {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
                {
                    "condition": "minecraft:match_tool",
                    "predicate": {
                        "predicates": {
                            "minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]
                        }
                    },
                },
            ],
        },
    }
    write_json(WH / "loot_table" / "blocks" / "frostwood_leaves.json", {
        "type": "minecraft:block",
        "pools": [
            {
                "bonus_rolls": 0.0,
                "entries": [{
                    "type": "minecraft:alternatives",
                    "children": [
                        {
                            "type": "minecraft:item",
                            "conditions": [{
                                "condition": "minecraft:any_of",
                                "terms": [
                                    {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
                                    {
                                        "condition": "minecraft:match_tool",
                                        "predicate": {
                                            "predicates": {
                                                "minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]
                                            }
                                        },
                                    },
                                ],
                            }],
                            "name": "winterheart:frostwood_leaves",
                        },
                        {
                            "type": "minecraft:item",
                            "conditions": [
                                {"condition": "minecraft:survives_explosion"},
                                {
                                    "condition": "minecraft:table_bonus",
                                    "enchantment": "minecraft:fortune",
                                    "chances": [0.06, 0.075, 0.09, 0.12],
                                },
                            ],
                            "name": "winterheart:frostwood_sapling",
                        },
                    ],
                }],
                "rolls": 1.0,
            },
            {
                "bonus_rolls": 0.0,
                "conditions": [not_shears_or_silk],
                "entries": [{
                    "type": "minecraft:item",
                    "conditions": [{
                        "condition": "minecraft:table_bonus",
                        "enchantment": "minecraft:fortune",
                        "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1],
                    }],
                    "functions": [
                        {
                            "add": False,
                            "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0},
                            "function": "minecraft:set_count",
                        },
                        {"function": "minecraft:explosion_decay"},
                    ],
                    "name": "minecraft:stick",
                }],
                "rolls": 1.0,
            },
        ],
    })

    # Lantern berry bush loot table (age=2 & age=3 with Fortune + explosion_decay)
    write_json(WH / "loot_table" / "blocks" / "lantern_berry_bush.json", {
        "type": "minecraft:block",
        "functions": [{"function": "minecraft:explosion_decay"}],
        "pools": [
            {
                "bonus_rolls": 0.0,
                "conditions": [{
                    "block": "winterheart:lantern_berry_bush",
                    "condition": "minecraft:block_state_property",
                    "properties": {"age": "3"},
                }],
                "entries": [{"type": "minecraft:item", "name": "winterheart:lantern_berries"}],
                "functions": [
                    {
                        "add": False,
                        "count": {"type": "minecraft:uniform", "min": 2.0, "max": 3.0},
                        "function": "minecraft:set_count",
                    },
                    {
                        "enchantment": "minecraft:fortune",
                        "formula": "minecraft:uniform_bonus_count",
                        "function": "minecraft:apply_bonus",
                        "parameters": {"bonusMultiplier": 1},
                    },
                ],
                "rolls": 1.0,
            },
            {
                "bonus_rolls": 0.0,
                "conditions": [{
                    "block": "winterheart:lantern_berry_bush",
                    "condition": "minecraft:block_state_property",
                    "properties": {"age": "2"},
                }],
                "entries": [{"type": "minecraft:item", "name": "winterheart:lantern_berries"}],
                "functions": [
                    {
                        "add": False,
                        "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0},
                        "function": "minecraft:set_count",
                    },
                    {
                        "enchantment": "minecraft:fortune",
                        "formula": "minecraft:uniform_bonus_count",
                        "function": "minecraft:apply_bonus",
                        "parameters": {"bonusMultiplier": 1},
                    },
                ],
                "rolls": 1.0,
            },
        ],
    })

    # Chest loot tables
    write_json(WH / "loot_table" / "chests" / "storyteller_cabin.json", {
        "type": "minecraft:chest",
        "pools": [{
            "bonus_rolls": 0.0,
            "rolls": {"type": "minecraft:uniform", "min": 4.0, "max": 6.0},
            "entries": [
                {"type": "minecraft:item", "name": "winterheart:lantern_berries", "weight": 18,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 5.0}}]},
                {"type": "minecraft:item", "name": "winterheart:ember_heart_log", "weight": 12,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0}}]},
                {"type": "minecraft:item", "name": "winterheart:spiced_berry_brew", "weight": 10},
                {"type": "minecraft:item", "name": "winterheart:frost_flatbread", "weight": 12,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]},
                {"type": "minecraft:item", "name": "winterheart:warmth_bundle", "weight": 8},
                {"type": "minecraft:item", "name": "winterheart:winter_hood", "weight": 5},
                {"type": "minecraft:item", "name": "winterheart:ancient_rime_shard", "weight": 6},
                {"type": "minecraft:item", "name": "minecraft:emerald", "weight": 10,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 4.0}}]},
            ],
        }]
    })

    write_json(WH / "loot_table" / "chests" / "glacier_obelisk.json", {
        "type": "minecraft:chest",
        "pools": [{
            "bonus_rolls": 0.0,
            "rolls": {"type": "minecraft:uniform", "min": 3.0, "max": 5.0},
            "entries": [
                {"type": "minecraft:item", "name": "winterheart:ancient_rime_shard", "weight": 20,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]},
                {"type": "minecraft:item", "name": "minecraft:packed_ice", "weight": 14,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 3.0, "max": 8.0}}]},
                {"type": "minecraft:item", "name": "minecraft:lapis_lazuli", "weight": 12,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 6.0}}]},
                {"type": "minecraft:item", "name": "winterheart:rime_compass", "weight": 3},
                {"type": "minecraft:item", "name": "minecraft:diamond", "weight": 5},
            ],
        }]
    })

    write_json(WH / "loot_table" / "chests" / "winterheart_shrine.json", {
        "type": "minecraft:chest",
        "pools": [{
            "bonus_rolls": 0.0,
            "rolls": {"type": "minecraft:uniform", "min": 5.0, "max": 8.0},
            "entries": [
                {"type": "minecraft:item", "name": "winterheart:ancient_rime_shard", "weight": 20,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 4.0}}]},
                {"type": "minecraft:item", "name": "winterheart:glacier_core", "weight": 7},
                {"type": "minecraft:item", "name": "winterheart:lanterner_ember", "weight": 8},
                {"type": "minecraft:item", "name": "winterheart:hearth_honey_draft", "weight": 12},
                {"type": "minecraft:item", "name": "winterheart:ember_heart_log", "weight": 12,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]},
                {"type": "minecraft:item", "name": "minecraft:emerald", "weight": 12,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 3.0, "max": 7.0}}]},
                {"type": "minecraft:item", "name": "minecraft:bamboo", "weight": 8,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 6.0}}]},
                {"type": "minecraft:item", "name": "minecraft:cocoa_beans", "weight": 8,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 5.0}}]},
            ],
        }]
    })

    write_json(WH / "loot_table" / "chests" / "wayfarer_shrine.json", {
        "type": "minecraft:chest",
        "pools": [{
            "bonus_rolls": 0.0,
            "rolls": {"type": "minecraft:uniform", "min": 3.0, "max": 4.0},
            "entries": [
                {"type": "minecraft:item", "name": "winterheart:frost_flatbread", "weight": 18,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]},
                {"type": "minecraft:item", "name": "winterheart:lantern_berries", "weight": 18,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 4.0}}]},
                {"type": "minecraft:item", "name": "minecraft:charcoal", "weight": 15,
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 6.0}}]},
                {"type": "minecraft:item", "name": "winterheart:winter_boots", "weight": 4},
            ],
        }]
    })

    # Entity loot tables
    for ent in ["frost_stag", "blizzard_lanterner"]:
        write_json(WH / "loot_table" / "entities" / f"{ent}.json", {
            "type": "minecraft:entity",
            "pools": []
        })

    write_json(WH / "loot_table" / "entities" / "rime_sprite.json", {
        "type": "minecraft:entity",
        "pools": [{
            "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:killed_by_player"}],
            "entries": [{
                "type": "minecraft:item",
                "name": "winterheart:ancient_rime_shard",
                "functions": [
                    {
                        "add": False,
                        "count": {"type": "minecraft:uniform", "min": 1.0, "max": 1.0},
                        "function": "minecraft:set_count",
                    },
                    {
                        "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0},
                        "enchantment": "minecraft:looting",
                        "function": "minecraft:enchanted_count_increase",
                    },
                ],
            }],
            "rolls": 1.0,
        }],
    })

    write_json(WH / "loot_table" / "entities" / "glacier_warden.json", {
        "type": "minecraft:entity",
        "pools": [
            {
                "bonus_rolls": 0.0,
                "entries": [{
                    "type": "minecraft:item",
                    "name": "winterheart:glacier_core",
                }],
                "rolls": 1.0,
            },
            {
                "bonus_rolls": 0.0,
                "conditions": [{"condition": "minecraft:killed_by_player"}],
                "entries": [{
                    "type": "minecraft:item",
                    "name": "winterheart:ancient_rime_shard",
                    "functions": [
                        {
                            "add": False,
                            "count": {"type": "minecraft:uniform", "min": 2.0, "max": 4.0},
                            "function": "minecraft:set_count",
                        },
                        {
                            "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0},
                            "enchantment": "minecraft:looting",
                            "function": "minecraft:enchanted_count_increase",
                        },
                    ],
                }],
                "rolls": 1.0,
            },
        ],
    })


def gen_advancements():
    write_json(WH / "advancement" / "root.json", {
        "display": {
            "icon": {"id": "winterheart:winter_hearth", "count": 1},
            "title": {"translate": "advancements.winterheart.root.title"},
            "description": {"translate": "advancements.winterheart.root.description"},
            "background": "winterheart:textures/block/froststone_bricks.png",
            "frame": "task",
            "show_toast": True,
            "announce_to_chat": False,
            "hidden": False,
        },
        "criteria": {
            "unlock": {"trigger": "minecraft:impossible"}
        },
        "requirements": [["unlock"]],
    })

    children = [
        ("first_blizzard", "root", "minecraft:snowball", "task"),
        ("light_hearth", "root", "winterheart:winter_hearth", "task"),
        ("hang_chime", "light_hearth", "winterheart:frost_chime", "task"),
        ("brew_warmth", "light_hearth", "winterheart:hearth_honey_draft", "task"),
        ("tradition_of_giving", "light_hearth", "winterheart:offering_table", "goal"),
        ("guide_stag", "first_blizzard", "winterheart:frost_stag_antler_shard", "goal"),
        ("blizzard_lanterner", "first_blizzard", "winterheart:lanterner_ember", "goal"),
        ("horn_of_calm", "blizzard_lanterner", "winterheart:horn_of_calm", "challenge"),
        ("heart_of_winter", "guide_stag", "winterheart:glacier_core", "challenge"),
    ]
    for name, parent, icon, frame in children:
        write_json(WH / "advancement" / f"{name}.json", {
            "parent": f"winterheart:{parent}",
            "display": {
                "icon": {"id": icon, "count": 1},
                "title": {"translate": f"advancements.winterheart.{name}.title"},
                "description": {"translate": f"advancements.winterheart.{name}.description"},
                "frame": frame,
                "show_toast": True,
                "announce_to_chat": True,
                "hidden": False,
            },
            "criteria": {
                "unlock": {"trigger": "minecraft:impossible"}
            },
            "requirements": [["unlock"]],
        })


def main():
    gen_structure_sets()
    gen_tags()
    gen_recipes()
    gen_loot_tables()
    gen_advancements()
    print("Generated datapack files successfully.")


if __name__ == "__main__":
    main()
