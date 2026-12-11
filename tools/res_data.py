"""Server data: loot tables, tags, recipes, worldgen, damage types."""
NS = "create_ballistix"
DATA = {}  # path under data/ -> json


def r(n):
    return f"{NS}:{n}"


def put(path, obj):
    DATA[path] = obj


# ------------------------------------------------------------------ loot

def self_drop(name, conditions=None, functions=None, item=None):
    entry = {"type": "minecraft:item", "name": item or r(name)}
    if functions:
        entry["functions"] = functions
    pool = {"rolls": 1.0, "bonus_rolls": 0.0, "entries": [entry],
            "conditions": [{"condition": "minecraft:survives_explosion"}] + (conditions or [])}
    put(f"{NS}/loot_table/blocks/{name}.json",
        {"type": "minecraft:block", "pools": [pool], "random_sequence": r(f"blocks/{name}")})


SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}


def ore_drop(name, drop, lo=1, hi=1):
    fns = []
    if (lo, hi) != (1, 1):
        fns.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi},
                    "add": False})
    fns.append({"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                "formula": "minecraft:ore_drops"})
    fns.append({"function": "minecraft:explosion_decay"})
    put(f"{NS}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "conditions": [SILK], "name": r(name)},
            {"type": "minecraft:item", "name": drop, "functions": fns}]}]}], "random_sequence": r(f"blocks/{name}")})


SIMPLE_BLOCKS = ["bauxite", "raw_wolframite_block", "tungsten_block", "duralumin_block", "cut_bauxite",
                 "cut_bauxite_bricks", "polished_cut_bauxite", "duralumin_casing", "tungsten_casing", "launch_plating",
                 "propellant_caster", "nozzle_lathe", "nose_cone", "guidance_module", "he_warhead",
                 "incendiary_warhead", "cluster_warhead", "bunker_buster_warhead", "mining_charge_warhead",
                 "liquid_fuel_tank", "liquid_rocket_engine", "fin_section", "stage_separator", "launch_rail",
                 "umbilical_mast", "launch_controller", "targeting_computer", "blast_deflector", "silo_hatch",
                 "radar_dish", "telemetry_receiver", "launch_clamp", "warning_siren", "drone_dock",
                 "decoy_dispenser", "interceptor_launcher", "air_defence_console", "drone_jammer"]


def loot():
    ore_drop("wolframite_ore", r("raw_wolframite"))
    ore_drop("deepslate_wolframite_ore", r("raw_wolframite"))
    ore_drop("nitre_ore", r("nitre"), 2, 4)
    for b in SIMPLE_BLOCKS:
        self_drop(b)
    # glass: only with silk touch, like vanilla glass
    put(f"{NS}/loot_table/blocks/duralumin_framed_glass.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0, "conditions": [SILK],
        "entries": [{"type": "minecraft:item", "name": r("duralumin_framed_glass")}]}],
        "random_sequence": r("blocks/duralumin_framed_glass")})
    # pad: the centre cell is the only one that drops (the other cells break with it)
    self_drop("launch_pad", [{"condition": "minecraft:block_state_property", "block": r("launch_pad"),
                              "properties": {"part": "center"}}])
    self_drop("curing_chamber", [{"condition": "minecraft:block_state_property", "block": r("curing_chamber"),
                                  "properties": {"half": "lower"}}])
    self_drop("solid_rocket_motor", functions=[{"function": "minecraft:copy_state", "block": r("solid_rocket_motor"),
                                                "properties": ["fill"]}])
    self_drop("duralumin_encased_shaft", item="create:shaft")
    self_drop("duralumin_encased_cogwheel", item="create:cogwheel")
    self_drop("duralumin_encased_large_cogwheel", item="create:large_cogwheel")


# ------------------------------------------------------------------ tags

def tag(kind, ns, path, values, replace=False):
    put(f"{ns}/tags/{kind}/{path}.json", {"replace": replace, "values": values})


SEGMENTS = ["nose_cone", "guidance_module", "he_warhead", "incendiary_warhead", "cluster_warhead",
            "bunker_buster_warhead", "mining_charge_warhead", "liquid_fuel_tank", "liquid_rocket_engine",
            "solid_rocket_motor", "fin_section", "stage_separator", "decoy_dispenser"]
WARHEADS = ["he_warhead", "incendiary_warhead", "cluster_warhead", "bunker_buster_warhead", "mining_charge_warhead"]
MACHINES = ["propellant_caster", "curing_chamber", "nozzle_lathe", "launch_rail", "umbilical_mast",
            "launch_controller", "targeting_computer", "blast_deflector", "silo_hatch", "radar_dish",
            "telemetry_receiver", "launch_clamp", "warning_siren", "drone_dock", "interceptor_launcher",
            "air_defence_console", "drone_jammer"]
ALL_BLOCKS = (["wolframite_ore", "deepslate_wolframite_ore", "nitre_ore", "bauxite", "raw_wolframite_block",
               "tungsten_block", "duralumin_block", "cut_bauxite", "cut_bauxite_bricks", "polished_cut_bauxite",
               "duralumin_casing", "tungsten_casing", "duralumin_framed_glass", "launch_plating", "launch_pad",
               "duralumin_encased_shaft", "duralumin_encased_cogwheel", "duralumin_encased_large_cogwheel"]
              + MACHINES + SEGMENTS)


def tags():
    R = lambda l: [r(x) for x in l]
    # mining
    tag("block", "minecraft", "mineable/pickaxe", R(ALL_BLOCKS))
    tag("block", "minecraft", "needs_iron_tool", R(["wolframite_ore", "deepslate_wolframite_ore",
                                                    "raw_wolframite_block", "tungsten_block", "tungsten_casing"]))
    tag("block", "minecraft", "needs_stone_tool", R(["nitre_ore", "duralumin_block", "bauxite"]))
    tag("block", "minecraft", "beacon_base_blocks", R(["tungsten_block", "duralumin_block"]))
    tag("block", "create", "wrench_pickup", R(MACHINES + SEGMENTS + ["launch_pad"]))
    tag("block", "create", "casing", R(["duralumin_casing", "tungsten_casing"]))
    tag("item", "create", "casing", R(["duralumin_casing", "tungsten_casing"]))
    # common tags
    tag("block", "c", "ores/tungsten", R(["wolframite_ore", "deepslate_wolframite_ore"]))
    tag("block", "c", "ores/saltpeter", R(["nitre_ore"]))
    tag("block", "c", "ores", ["#c:ores/tungsten", "#c:ores/saltpeter"])
    tag("block", "c", "ores_in_ground/stone", R(["wolframite_ore"]))
    tag("block", "c", "ores_in_ground/deepslate", R(["deepslate_wolframite_ore"]))
    tag("block", "c", "ore_rates/singular", R(["wolframite_ore", "deepslate_wolframite_ore"]))
    tag("block", "c", "ore_rates/dense", R(["nitre_ore"]))
    tag("block", "c", "storage_blocks/tungsten", R(["tungsten_block"]))
    tag("block", "c", "storage_blocks/duralumin", R(["duralumin_block"]))
    tag("block", "c", "storage_blocks/raw_tungsten", R(["raw_wolframite_block"]))
    tag("block", "c", "storage_blocks", ["#c:storage_blocks/tungsten", "#c:storage_blocks/duralumin",
                                         "#c:storage_blocks/raw_tungsten"])
    tag("block", "c", "glass_blocks", R(["duralumin_framed_glass"]))
    tag("block", "minecraft", "impermeable", R(["duralumin_framed_glass"]))
    # own block tags
    tag("block", NS, "rocket_segments", R(SEGMENTS))
    tag("block", NS, "blast_proof", ["minecraft:bedrock", "minecraft:obsidian", "minecraft:crying_obsidian",
                                     "minecraft:reinforced_deepslate", "minecraft:end_portal_frame",
                                     "minecraft:barrier", r("tungsten_block")])
    tag("block", NS, "shockwave_fragile", ["#c:glass_blocks", "#c:glass_panes", "#minecraft:leaves",
                                           "#minecraft:flower_pots", "minecraft:glass", "minecraft:glass_pane"])
    tag("block", NS, "shockwave_knocked", ["minecraft:torch", "minecraft:wall_torch", "minecraft:soul_torch",
                                           "minecraft:soul_wall_torch", "minecraft:lantern", "minecraft:soul_lantern",
                                           "#minecraft:candles", "#minecraft:flowers"])
    tag("block", NS, "launch_pad_surface", R(["launch_pad", "launch_plating", "tungsten_casing", "blast_deflector",
                                              "silo_hatch"]))
    tag("block", NS, "bauxite_stones", R(["bauxite", "cut_bauxite", "cut_bauxite_bricks", "polished_cut_bauxite"]))
    # items
    tag("item", "c", "ores/tungsten", R(["wolframite_ore", "deepslate_wolframite_ore"]))
    tag("item", "c", "ores/saltpeter", R(["nitre_ore"]))
    tag("item", "c", "ores", ["#c:ores/tungsten", "#c:ores/saltpeter"])
    tag("item", "c", "ores_in_ground/stone", R(["wolframite_ore"]))
    tag("item", "c", "ores_in_ground/deepslate", R(["deepslate_wolframite_ore"]))
    tag("item", "c", "raw_materials/tungsten", R(["raw_wolframite"]))
    tag("item", "c", "raw_materials", ["#c:raw_materials/tungsten"])
    tag("item", "c", "ingots/tungsten", R(["tungsten_ingot"]))
    tag("item", "c", "ingots/duralumin", R(["duralumin_ingot"]))
    tag("item", "c", "ingots", ["#c:ingots/tungsten", "#c:ingots/duralumin"])
    tag("item", "c", "nuggets/tungsten", R(["tungsten_nugget"]))
    tag("item", "c", "nuggets/duralumin", R(["duralumin_nugget"]))
    tag("item", "c", "nuggets", ["#c:nuggets/tungsten", "#c:nuggets/duralumin"])
    tag("item", "c", "plates/duralumin", R(["duralumin_sheet"]))
    tag("item", "c", "plates", ["#c:plates/duralumin"])
    tag("item", "c", "dusts/saltpeter", R(["nitre"]))
    tag("item", "c", "dusts/niter", R(["nitre"]))
    tag("item", "c", "dusts", ["#c:dusts/saltpeter"])
    tag("item", "c", "storage_blocks/tungsten", R(["tungsten_block"]))
    tag("item", "c", "storage_blocks/duralumin", R(["duralumin_block"]))
    tag("item", "c", "storage_blocks/raw_tungsten", R(["raw_wolframite_block"]))
    tag("item", "c", "storage_blocks", ["#c:storage_blocks/tungsten", "#c:storage_blocks/duralumin",
                                        "#c:storage_blocks/raw_tungsten"])
    tag("item", "c", "glass_blocks", R(["duralumin_framed_glass"]))
    tag("item", "c", "buckets/rocket_fuel", R(["rocket_fuel_bucket"]))
    tag("item", "c", "buckets/propellant_slurry", R(["propellant_slurry_bucket"]))
    tag("item", "create", "crushed_raw_materials/tungsten", R(["crushed_raw_wolframite"]))
    tag("item", "create", "crushed_raw_materials", ["#create:crushed_raw_materials/tungsten"])
    tag("item", "create", "sequenced_assembly", R(["incomplete_guidance_circuit"]))
    tag("item", "minecraft", "beacon_payment_items", R(["tungsten_ingot", "duralumin_ingot"]))
    tag("item", NS, "rocket_segments", R(SEGMENTS))
    tag("item", NS, "warheads", R(WARHEADS))
    tag("item", NS, "bauxite_stones", R(["bauxite", "cut_bauxite", "cut_bauxite_bricks", "polished_cut_bauxite"]))
    # fluids
    tag("fluid", NS, "rocket_fuel", R(["rocket_fuel", "flowing_rocket_fuel"]))
    tag("fluid", NS, "propellant_slurry", R(["propellant_slurry", "flowing_propellant_slurry"]))
    # damage types
    tag("damage_type", "minecraft", "is_explosion", R(["blast", "rocket_impact"]))
    tag("damage_type", "minecraft", "is_projectile", R(["shrapnel"]))
    tag("damage_type", "minecraft", "is_fire", R(["rocket_exhaust"]))
    tag("damage_type", "minecraft", "burns_armor_stands", R(["rocket_exhaust"]))


# ------------------------------------------------------------------ recipes

def I(x):
    if x.startswith("#"):
        return {"tag": x[1:]}
    if ":" not in x:
        x = r(x)
    return {"item": x}


def out(x, count=1, chance=None, components=None):
    if ":" not in x:
        x = r(x)
    o = {"id": x}
    if count != 1:
        o["count"] = count
    if chance is not None:
        o["chance"] = chance
    if components:
        o["components"] = components
    return o


def fluid(f, amount):
    if f.startswith("#"):
        return {"type": "neoforge:tag", "tag": f[1:], "amount": amount}
    return {"type": "neoforge:single", "fluid": f if ":" in f else r(f), "amount": amount}


def fluid_out(f, amount):
    return {"id": f if ":" in f else r(f), "amount": amount}


def recipe(name, obj):
    put(f"{NS}/recipe/{name}.json", obj)


def processing(kind, name, ingredients, results, heat=None, time=None, extra=None):
    o = {"type": kind, "ingredients": ingredients, "results": results}
    if heat:
        o["heat_requirement"] = heat
    if time:
        o["processing_time"] = time
    if extra:
        o.update(extra)
    recipe(name, o)


def shaped(name, pattern, key, result, count=1, mechanical=False, category="misc"):
    o = {"type": "create:mechanical_crafting" if mechanical else "minecraft:crafting_shaped",
         "category": category, "pattern": pattern, "key": {k: I(v) for k, v in key.items()},
         "result": out(result, count)}
    if mechanical:
        o["accept_mirrored"] = False
        o["show_notification"] = False
    recipe(name, o)


def shapeless(name, ingredients, result, count=1):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc",
                  "ingredients": [I(x) for x in ingredients], "result": out(result, count)})


def cooking(kind, name, ingredient, result, time, xp):
    recipe(name, {"type": kind, "category": "misc", "cookingtime": time, "experience": xp,
                  "ingredient": I(ingredient), "result": out(result)})


def stonecutting(name, ingredient, result, count=1):
    recipe(name, {"type": "minecraft:stonecutting", "ingredient": I(ingredient), "result": out(result, count)})


MOTOR = lambda fill: {"minecraft:block_state": {"fill": fill}}


def recipes():
    # --- tungsten
    processing("create:crushing", "crushing/raw_wolframite", [I("#c:raw_materials/tungsten")],
               [out("crushed_raw_wolframite"), out("crushed_raw_wolframite", chance=0.25),
                out("create:experience_nugget", chance=0.75)], time=400)
    processing("create:crushing", "crushing/raw_wolframite_block", [I("#c:storage_blocks/raw_tungsten")],
               [out("crushed_raw_wolframite", 9), out("crushed_raw_wolframite", 2, chance=0.25),
                out("create:experience_nugget", 9, chance=0.75)], time=800)
    processing("create:crushing", "crushing/wolframite_ore", [I("wolframite_ore")],
               [out("crushed_raw_wolframite"), out("crushed_raw_wolframite", chance=0.75),
                out("create:experience_nugget", chance=0.75), out("minecraft:cobblestone", chance=0.12)], time=350)
    processing("create:crushing", "crushing/deepslate_wolframite_ore", [I("deepslate_wolframite_ore")],
               [out("crushed_raw_wolframite", 2), out("crushed_raw_wolframite", chance=0.25),
                out("create:experience_nugget", chance=0.75), out("minecraft:cobbled_deepslate", chance=0.12)],
               time=450)
    processing("create:splashing", "splashing/crushed_raw_wolframite", [I("crushed_raw_wolframite")],
               [out("tungsten_nugget", 9), out("tungsten_nugget", 4, chance=0.5)])
    cooking("minecraft:blasting", "blasting/tungsten_ingot_from_crushed", "crushed_raw_wolframite", "tungsten_ingot",
            100, 0.1)
    cooking("minecraft:blasting", "blasting/tungsten_ingot_from_raw", "#c:raw_materials/tungsten", "tungsten_ingot",
            200, 0.7)
    cooking("minecraft:blasting", "blasting/tungsten_ingot_from_ore", "#c:ores/tungsten", "tungsten_ingot", 200, 0.7)
    # --- duralumin
    processing("create:mixing", "mixing/duralumin_ingot", [I("bauxite"), I("bauxite"), I("bauxite"),
                                                         I("#c:ingots/copper"), I("#c:nuggets/zinc")],
               [out("duralumin_ingot")], heat="heated")
    processing("create:pressing", "pressing/duralumin_sheet", [I("#c:ingots/duralumin")], [out("duralumin_sheet")])
    # --- nitre and fluids
    processing("create:crushing", "crushing/nitre_ore", [I("nitre_ore")],
               [out("nitre", 3), out("nitre", 2, chance=0.5), out("minecraft:sand", chance=0.12)], time=250)
    processing("create:mixing", "mixing/rocket_fuel",
               [I("nitre"), I("nitre"), I("minecraft:blaze_powder"), fluid("minecraft:water", 500)],
               [fluid_out("rocket_fuel", 500)], heat="superheated")
    processing("create:mixing", "mixing/propellant_slurry",
               [I("nitre"), I("nitre"), I("nitre"), I("#minecraft:coals"), I("#c:slime_balls"),
                fluid("minecraft:lava", 250)], [fluid_out("propellant_slurry", 500)], heat="heated")
    # --- storage
    for metal, ingot, nugget, block in (("tungsten", "tungsten_ingot", "tungsten_nugget", "tungsten_block"),
                                        ("duralumin", "duralumin_ingot", "duralumin_nugget", "duralumin_block")):
        shaped(f"crafting/{block}", ["###", "###", "###"], {"#": f"#c:ingots/{metal}"}, block)
        shapeless(f"crafting/{ingot}_from_block", [f"#c:storage_blocks/{metal}"], ingot, 9)
        shaped(f"crafting/{ingot}_from_nuggets", ["###", "###", "###"], {"#": f"#c:nuggets/{metal}"}, ingot)
        shapeless(f"crafting/{nugget}", [f"#c:ingots/{metal}"], nugget, 9)
    shaped("crafting/raw_wolframite_block", ["###", "###", "###"], {"#": "#c:raw_materials/tungsten"},
           "raw_wolframite_block")
    shapeless("crafting/raw_wolframite", ["#c:storage_blocks/raw_tungsten"], "raw_wolframite", 9)
    # --- bauxite decoration (stonecutter and saw)
    for res in ("cut_bauxite", "cut_bauxite_bricks", "polished_cut_bauxite"):
        stonecutting(f"stonecutting/{res}_from_bauxite", "bauxite", res)
    stonecutting("stonecutting/cut_bauxite_bricks_from_cut", "cut_bauxite", "cut_bauxite_bricks")
    stonecutting("stonecutting/polished_cut_bauxite_from_cut", "cut_bauxite", "polished_cut_bauxite")
    shaped("crafting/cut_bauxite_bricks", ["##", "##"], {"#": "cut_bauxite"}, "cut_bauxite_bricks", 4)
    # --- casings and glass
    processing("create:item_application", "item_application/duralumin_casing",
               [I("create:andesite_casing"), I("#c:ingots/duralumin")], [out("duralumin_casing")])
    processing("create:item_application", "item_application/tungsten_casing",
               [I("create:andesite_casing"), I("#c:ingots/tungsten")], [out("tungsten_casing")])
    shaped("crafting/duralumin_framed_glass", [" N ", "NGN", " N "],
           {"N": "#c:nuggets/duralumin", "G": "#c:glass_blocks/colorless"}, "duralumin_framed_glass", 2)
    shaped("crafting/launch_plating", ["IY", "BI"], {"I": "#c:plates/iron", "Y": "#c:dyes/yellow",
                                                     "B": "#c:dyes/black"}, "launch_plating", 4)
    # --- parts
    recipe("sequenced_assembly/guidance_circuit", {
        "type": "create:sequenced_assembly", "ingredient": I("create:electron_tube"), "loops": 3,
        "transitional_item": out("incomplete_guidance_circuit"),
        "results": [out("guidance_circuit", chance=100.0), out("create:brass_sheet", chance=6.0),
                    out("minecraft:redstone", chance=4.0)],
        "sequence": [
            {"type": "create:deploying", "ingredients": [I("incomplete_guidance_circuit"), I("#c:plates/brass")],
             "results": [out("incomplete_guidance_circuit")]},
            {"type": "create:deploying", "ingredients": [I("incomplete_guidance_circuit"), I("#c:dusts/redstone")],
             "results": [out("incomplete_guidance_circuit")]},
            {"type": "create:deploying", "ingredients": [I("incomplete_guidance_circuit"), I("create:electron_tube")],
             "results": [out("incomplete_guidance_circuit")]},
            {"type": "create:pressing", "ingredients": [I("incomplete_guidance_circuit")],
             "results": [out("incomplete_guidance_circuit")]}]})
    processing("create:compacting", "compacting/rocket_nozzle_blank",
               [I("#c:ingots/tungsten"), I("#c:ingots/tungsten"), I("#c:plates/duralumin")],
               [out("rocket_nozzle_blank")])
    processing(r("lathing"), "lathing/rocket_nozzle", [I("rocket_nozzle_blank")], [out("rocket_nozzle")], time=200)
    processing(r("lathing"), "lathing/rocket_nozzle_from_ingots",
               [I("#c:ingots/tungsten"), I("#c:ingots/tungsten"), I("#c:plates/duralumin")], [out("rocket_nozzle")],
               time=300)
    # --- solid motor: lathe the casing, cast, cure
    processing(r("lathing"), "lathing/solid_rocket_motor",
               [I("rocket_nozzle"), I("#c:plates/duralumin"), I("#c:plates/duralumin")],
               [out("solid_rocket_motor")], time=300)
    processing(r("casting"), "casting/solid_rocket_motor",
               [I("solid_rocket_motor"), fluid("#create_ballistix:propellant_slurry", 1000)],
               [out("solid_rocket_motor", components=MOTOR("uncured"))], time=100)
    processing(r("curing"), "curing/solid_rocket_motor",
               [{"type": "neoforge:components", "items": r("solid_rocket_motor"), "components": MOTOR("uncured"),
                 "strict": False}],
               [out("solid_rocket_motor", components=MOTOR("cured"))], heat="heated", time=1200)
    # --- rocket segments
    C = "duralumin_casing"
    S = "#c:plates/duralumin"
    processing("create:deploying", "deploying/fin_section", [I(C), I(S)], [out("fin_section")])
    processing("create:deploying", "deploying/liquid_fuel_tank", [I(C), I("create:fluid_tank")],
               [out("liquid_fuel_tank")])
    processing("create:deploying", "deploying/stage_separator", [I(C), I("#c:gunpowders")], [out("stage_separator")])
    shaped("mechanical_crafting/nose_cone", [" S ", "SCS"], {"S": S, "C": C}, "nose_cone", mechanical=True)
    shaped("mechanical_crafting/guidance_module", [" T ", "GCG", " P "],
           {"T": "create:electron_tube", "G": "guidance_circuit", "C": C, "P": "create:precision_mechanism"},
           "guidance_module", mechanical=True)
    shaped("mechanical_crafting/he_warhead", ["NTN", "TCT", "NTN"], {"N": "nitre", "T": "minecraft:tnt", "C": C},
           "he_warhead", mechanical=True)
    shaped("mechanical_crafting/incendiary_warhead", ["NFN", "BCB", "NFN"],
           {"N": "nitre", "F": "minecraft:fire_charge", "B": "minecraft:blaze_powder", "C": C}, "incendiary_warhead",
           mechanical=True)
    shaped("mechanical_crafting/cluster_warhead", ["TIT", "ICI", "TIT"],
           {"T": "minecraft:tnt", "I": "#c:ingots/iron", "C": C}, "cluster_warhead", mechanical=True)
    shaped("mechanical_crafting/bunker_buster_warhead", ["WWW", "TCT", "WNW"],
           {"W": "#c:ingots/tungsten", "T": "minecraft:tnt", "N": "nitre", "C": C}, "bunker_buster_warhead",
           mechanical=True)
    shaped("mechanical_crafting/mining_charge_warhead", [" D ", "TCT", " N "],
           {"D": "create:mechanical_drill", "T": "minecraft:tnt", "N": "nitre", "C": C}, "mining_charge_warhead",
           mechanical=True)
    shaped("mechanical_crafting/liquid_rocket_engine", [" P ", "WCW", " N "],
           {"P": "create:mechanical_pump", "W": "#c:ingots/tungsten", "C": "tungsten_casing", "N": "rocket_nozzle"},
           "liquid_rocket_engine", mechanical=True)
    # --- machines
    shaped("crafting/propellant_caster", [" C ", "SPS"], {"C": C, "S": S, "P": "create:spout"}, "propellant_caster")
    shaped("crafting/curing_chamber", ["SGS", "SFS", "SCS"],
           {"S": S, "G": "duralumin_framed_glass", "F": "minecraft:blast_furnace", "C": "tungsten_casing"},
           "curing_chamber")
    shaped("crafting/nozzle_lathe", ["SBS", "WCW"],
           {"S": S, "B": "create:mechanical_saw", "W": "#c:ingots/tungsten", "C": C}, "nozzle_lathe")
    # --- launch site
    shaped("mechanical_crafting/launch_pad", ["PPP", "PTP", "PPP"], {"P": "launch_plating", "T": "tungsten_casing"},
           "launch_pad", mechanical=True)
    shaped("crafting/launch_rail", ["G G", "GSG", "G G"], {"G": "create:metal_girder", "S": S}, "launch_rail", 4)
    shaped("mechanical_crafting/umbilical_mast", [" PP", " C ", "SMS"],
           {"P": "create:fluid_pipe", "C": C, "M": "create:mechanical_pump", "S": S}, "umbilical_mast",
           mechanical=True)
    shaped("mechanical_crafting/launch_controller", ["SES", "PBG", "SES"],
           {"S": S, "E": "create:electron_tube", "P": "create:precision_mechanism", "B": "create:brass_casing",
            "G": "guidance_circuit"}, "launch_controller", mechanical=True)
    shaped("mechanical_crafting/targeting_computer", ["SDS", "EBE", "SGS"],
           {"S": S, "D": "create:display_board", "E": "create:electron_tube", "B": "create:brass_casing",
            "G": "guidance_circuit"}, "targeting_computer", mechanical=True)
    shaped("crafting/blast_deflector", ["  W", " WW", "CCC"], {"W": "#c:ingots/tungsten", "C": "tungsten_casing"},
           "blast_deflector", 2)
    shaped("mechanical_crafting/silo_hatch", ["WWW", "GCG"],
           {"W": "#c:ingots/tungsten", "G": "create:large_cogwheel", "C": "tungsten_casing"}, "silo_hatch", 2,
           mechanical=True)
    shaped("mechanical_crafting/radar_dish", ["SSSSS", " SES ", "  P  ", "  B  "],
           {"S": S, "E": "create:electron_tube", "P": "create:precision_mechanism", "B": "create:brass_casing"},
           "radar_dish", mechanical=True)
    shaped("crafting/telemetry_receiver", ["L", "E", "B"],
           {"L": "create:redstone_link", "E": "create:electron_tube", "B": "create:brass_casing"},
           "telemetry_receiver")
    shaped("mechanical_crafting/launch_clamp", ["W W", "WCW", " P "],
           {"W": "#c:ingots/tungsten", "C": "tungsten_casing", "P": "create:mechanical_piston"}, "launch_clamp", 2,
           mechanical=True)
    shaped("crafting/warning_siren", [" R ", "SWS", " C "],
           {"R": "#c:dusts/redstone", "S": S, "W": "create:steam_whistle", "C": "create:andesite_casing"},
           "warning_siren")
    shaped("crafting/target_designator", [" Y ", "SES", "SGS"],
           {"Y": "minecraft:spyglass", "S": S, "E": "create:electron_tube", "G": "guidance_circuit"},
           "target_designator")
    shaped("crafting/recon_drone", ["PTP", "SGS", "P P"],
           {"P": "create:propeller", "T": "create:transmitter", "S": S, "G": "guidance_circuit"}, "recon_drone")
    shaped("crafting/drone_tablet", [" T ", "BGB", "BEB"],
           {"T": "create:transmitter", "B": "#c:plates/brass", "G": "minecraft:glass_pane",
            "E": "create:electron_tube"}, "drone_tablet")
    shaped("crafting/drone_dock", ["S S", "STS", "CCC"],
           {"S": S, "T": "create:transmitter", "C": "create:andesite_casing"}, "drone_dock")
    # --- air defence
    shaped("mechanical_crafting/interceptor_launcher", ["SPS", "SCS", "GBG"],
           {"S": S, "P": "create:precision_mechanism", "C": "tungsten_casing", "G": "create:cogwheel",
            "B": "create:gearbox"}, "interceptor_launcher", mechanical=True)
    shaped("mechanical_crafting/air_defence_console", ["EDE", "LGL", " B "],
           {"E": "create:electron_tube", "D": "create:display_board", "L": "create:redstone_link",
            "G": "guidance_circuit", "B": "create:brass_casing"}, "air_defence_console", mechanical=True)
    shaped("mechanical_crafting/drone_jammer", [" Z Z ", "ZETEZ", " CBC "],
           {"Z": "create:zinc_ingot", "E": "create:electron_tube", "T": "create:transmitter",
            "C": "create:copper_sheet", "B": "create:andesite_casing"}, "drone_jammer", mechanical=True)
    shaped("crafting/interceptor", [" G ", "TNT", " R "],
           {"G": "guidance_circuit", "T": "minecraft:tnt", "N": S, "R": "rocket_nozzle"}, "interceptor", 4)
    processing("create:deploying", "deploying/decoy_dispenser", [I(C), I("minecraft:firework_rocket")],
               [out("decoy_dispenser")])
    processing("create:crushing", "crushing/rocket_scrap", [I("rocket_scrap")],
               [out("minecraft:iron_nugget", 3), out("minecraft:iron_nugget", 2, chance=0.5),
                out("duralumin_nugget", chance=0.35), out("tungsten_nugget", chance=0.1)], time=150)


# ------------------------------------------------------------------ worldgen

def ore_targets(pairs):
    return [{"target": {"predicate_type": "minecraft:tag_match", "tag": t} if t.startswith("#")
             and not t.startswith("#!") else {"predicate_type": "minecraft:block_match", "block": t},
             "state": {"Name": s}} for t, s in pairs]


def fix_tag_targets(targets):
    for t in targets:
        tg = t["target"]
        if tg.get("tag", "").startswith("#"):
            tg["tag"] = tg["tag"][1:]
    return targets


def worldgen():
    put(f"{NS}/worldgen/configured_feature/wolframite_ore.json", {"type": "minecraft:ore", "config": {
        "size": 7, "discard_chance_on_air_exposure": 0.0, "targets": fix_tag_targets(ore_targets([
            ("#minecraft:stone_ore_replaceables", r("wolframite_ore")),
            ("#minecraft:deepslate_ore_replaceables", r("deepslate_wolframite_ore"))]))}})
    height = lambda lo, hi: {"type": "minecraft:height_range", "height": {
        "type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}
    put(f"{NS}/worldgen/placed_feature/wolframite_ore.json", {"feature": r("wolframite_ore"), "placement": [
        {"type": "minecraft:count", "count": 8}, {"type": "minecraft:in_square"}, height(-32, 48),
        {"type": "minecraft:biome"}]})
    put(f"{NS}/worldgen/placed_feature/wolframite_ore_mountains.json", {"feature": r("wolframite_ore"), "placement": [
        {"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"}, height(0, 96),
        {"type": "minecraft:biome"}]})
    put(f"{NS}/worldgen/configured_feature/nitre_ore.json", {"type": "minecraft:ore", "config": {
        "size": 10, "discard_chance_on_air_exposure": 0.0, "targets": fix_tag_targets(ore_targets([
            ("minecraft:sandstone", r("nitre_ore")), ("minecraft:red_sandstone", r("nitre_ore")),
            ("#minecraft:terracotta", r("nitre_ore")), ("minecraft:sand", r("nitre_ore"))]))}})
    put(f"{NS}/worldgen/placed_feature/nitre_ore.json", {"feature": r("nitre_ore"), "placement": [
        {"type": "minecraft:count", "count": 10}, {"type": "minecraft:in_square"}, height(40, 100),
        {"type": "minecraft:biome"}]})
    layer = lambda block, lo, hi, w: {"min_size": lo, "max_size": hi, "weight": w, "targets": [fix_tag_targets(
        ore_targets([("#minecraft:stone_ore_replaceables", block), ("#minecraft:deepslate_ore_replaceables", block)]))]}
    put(f"{NS}/worldgen/configured_feature/bauxite_layers.json", {"type": "create:layered_ore", "config": {
        "size": 32, "discard_chance_on_air_exposure": 0.0, "layer_patterns": [
            [layer(r("bauxite"), 3, 6, 3), layer("minecraft:granite", 1, 2, 1), layer(r("bauxite"), 2, 4, 2),
             layer("minecraft:tuff", 1, 2, 1)]]}})
    put(f"{NS}/worldgen/placed_feature/bauxite_layers.json", {"feature": r("bauxite_layers"), "placement": [
        {"type": "minecraft:rarity_filter", "chance": 16}, {"type": "minecraft:in_square"}, height(0, 70),
        {"type": "minecraft:biome"}]})
    mod = lambda name, biomes, feature: put(f"{NS}/neoforge/biome_modifier/{name}.json", {
        "type": "neoforge:add_features", "biomes": biomes, "features": r(feature), "step": "underground_ores"})
    mod("wolframite_ore", "#minecraft:is_overworld", "wolframite_ore")
    mod("wolframite_ore_mountains", "#minecraft:is_mountain", "wolframite_ore_mountains")
    mod("nitre_ore_desert", "#c:is_desert", "nitre_ore")
    mod("nitre_ore_badlands", "#minecraft:is_badlands", "nitre_ore")
    mod("bauxite_layers", "#minecraft:is_overworld", "bauxite_layers")


def damage_types():
    put(f"{NS}/damage_type/blast.json", {"message_id": f"{NS}.blast", "exhaustion": 0.1,
                                         "scaling": "when_caused_by_living_non_player"})
    put(f"{NS}/damage_type/rocket_impact.json", {"message_id": f"{NS}.rocket_impact", "exhaustion": 0.1,
                                                 "scaling": "when_caused_by_living_non_player"})
    put(f"{NS}/damage_type/rocket_exhaust.json", {"message_id": f"{NS}.rocket_exhaust", "exhaustion": 0.0,
                                                  "scaling": "when_caused_by_living_non_player", "effects": "burning"})
    put(f"{NS}/damage_type/shrapnel.json", {"message_id": f"{NS}.shrapnel", "exhaustion": 0.1,
                                            "scaling": "when_caused_by_living_non_player"})


def build():
    loot()
    tags()
    recipes()
    worldgen()
    damage_types()
