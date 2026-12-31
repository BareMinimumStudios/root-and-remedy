"""Check both distributable jars before staging them for local testing or CI."""
import argparse
import hashlib
import json
import math
import os
from itertools import product as corners
from pathlib import Path
import re
import shutil
import subprocess
import tomllib
from zipfile import ZipFile

from release_targets import TARGETS, for_minecraft, release_tag, resolve

ROOT = Path(__file__).resolve().parents[1]
VERSIONS = tomllib.loads((ROOT / "libraries.toml").read_text(encoding="utf-8"))["versions"]
MC = VERSIONS["minecraft"]
MODERN = False
LEGACY = False
NEXT = "1.21.2"
VERSION = re.search(r"^mod_version=(\S+)$", (ROOT / "gradle.properties").read_text(), re.M)[1]
MOD_ID = "rootandremedy"
PACKAGE = "com/bareminimumstudios/rootandremedy"
FABRIC = "fabric.mod.json"
NEOFORGE = "META-INF/neoforge.mods.toml"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify_fabric(jar, entrypoint):
    meta = json.loads(jar.read(FABRIC))
    require(NEOFORGE not in jar.namelist(), "NeoForge metadata in Fabric jar")
    require(meta["id"] == MOD_ID and meta["version"] == VERSION, "Fabric identity mismatch")
    require(meta["license"] == "BML-1.1", "Fabric license mismatch")
    main = {"adapter": "kotlin", "value": entrypoint.replace("/", ".")}
    require(meta["entrypoints"]["main"] == [main], "Invalid Fabric entrypoint")
    require(meta["entrypoints"]["client"] == [dict(main, value=main["value"] + "Client")], "Invalid Fabric client")
    expected = {
        "java": ">=25" if MODERN else ">=17" if LEGACY else ">=21",
        "minecraft": f">={MC} <{NEXT}",
        "fabric-api": ">=" + VERSIONS["fabric-api"],
        "fabric-language-kotlin": ">=" + VERSIONS["fabric-language-kotlin"],
        "diegesis": ">=" + VERSIONS["diegesis"],
        "fzzy_config": ">=" + VERSIONS["fzzy-fabric"],
    }
    for key, plugin in (("emi", "Emi"), ("jei_mod_plugin", "Jei"), ("rei_client", "Rei")):
        if (MODERN and plugin != "Jei") or (LEGACY and plugin == "Rei"):
            continue
        viewer = f"{PACKAGE}/compat/viewer/Remedy{plugin}Plugin".replace("/", ".")
        require(meta["entrypoints"].get(key) == [{"value": viewer}], f"Missing {plugin} plugin")
    jade = f"{PACKAGE}/compat/RemedyJadePlugin".replace("/", ".")
    require(meta["entrypoints"].get("jade") == [{"value": jade}], "Missing Jade plugin")
    require("jade" not in meta["depends"], "Jade must remain optional")
    require("fabricloader" in meta["depends"], "Missing Fabric Loader")
    for mod, version in expected.items():
        require(meta["depends"].get(mod) == version, f"Incorrect Fabric requirement for {mod}")


def verify_neoforge(jar):
    meta = tomllib.loads(jar.read(NEOFORGE).decode())
    require(FABRIC not in jar.namelist(), "Fabric metadata in NeoForge jar")
    mod, = meta["mods"]
    require(mod["modId"] == MOD_ID and mod["version"] == VERSION, "NeoForge identity mismatch")
    require(meta["license"] == "BML-1.1", "NeoForge license mismatch")
    require(meta["modLoader"] == "kotlinforforge", "Incorrect language loader")
    required = {d["modId"]: d["versionRange"] for d in meta["dependencies"][MOD_ID]
                if (d.get("mandatory") if LEGACY else d["type"] == "required") and d["side"] == "BOTH"}
    expected = {
        "minecraft": f"[{MC},{NEXT})",
        ("forge" if LEGACY else "neoforge"): f"[{VERSIONS['neoforge-loader']},)",
        "kotlinforforge": f"[{VERSIONS['neoforge-language-kotlin']},)",
        "diegesis": f"[{VERSIONS['diegesis']},)",
        "fzzy_config": f"[{VERSIONS['fzzy-neoforge']},)",
    }
    for name, version in expected.items():
        require(required.get(name) == version, f"Incorrect NeoForge requirement for {name}")


def verify_herbs(jar):
    assets = f"assets/{MOD_ID}/"
    data = f"data/{MOD_ID}/"
    names = json.loads(jar.read(assets + "lang/en_us.json"))
    crops = json.loads(jar.read("data/minecraft/tags/block/crops.json"))
    require(not crops["replace"], "Crop tags must preserve other mods")
    require(len(set(crops["values"])) == 22, "Missing standalone crops")

    for crop in crops["values"]:
        species = crop.split(":")[1]
        common = json.loads(jar.read(f"data/c/tags/item/herbs/{species}.json"))
        require(f"tag.item.c.herbs.{species}" in names, f"Missing herb label for {species}")
        if species != "coffee_beans":
            require({"id": f"#c:crops/{species}", "required": False} in common["values"],
                    f"Missing optional shared crop for {species}")

    # Verify the whole path from native crop to kettle, including optional partner substitutions.
    for species, tag in (("yerba_mate", "mate"), ("rooibos", "rooibos")):
        recipe = json.loads(jar.read(data + f"{MOD_ID}/tea/{species}.json"))
        require(recipe["base"] == {"tag": f"{MOD_ID}:{tag}"}, f"Incorrect kettle input for {species}")
        leaves = json.loads(jar.read(data + f"tags/item/{tag}.json"))
        require(f"#c:herbs/{species}" in leaves["values"], f"Missing standalone kettle input for {species}")
        common = json.loads(jar.read(f"data/c/tags/item/herbs/{species}.json"))
        require(f"{MOD_ID}:{species}" in common["values"] and f"{MOD_ID}:{species}" in crops["values"],
                f"No standalone source for {species}")
        require({"id": f"herbalbrews:{species}_leaf", "required": False} in common["values"],
                f"Invalid optional leaf for {species}")

    def sprite(model, key, expected):
        texture = model["textures"][key]
        require(texture == f"{MOD_ID}:{expected}", f"Expected {expected}, found {texture}")
        png = jar.read(assets + f"textures/{expected}.png")
        require(png[:8] == b"\x89PNG\r\n\x1a\n" and png[16:24] == (16).to_bytes(4, "big") * 2,
                f"Expected a 16x16 herb sprite for {expected}")
        return png

    harvests = set()
    for leaf, tag in (("oolong_leaves", "oolong"), ("black_tea_leaves", "black_leaves")):
        model = json.loads(jar.read(assets + f"models/item/{leaf}.json"))
        harvests.add(sprite(model, "layer0", f"item/{leaf}"))
        values = json.loads(jar.read(data + f"tags/item/{tag}.json"))["values"]
        require(f"{MOD_ID}:{leaf}" in values, f"Missing native tea ingredient for {tag}")
    require(len(harvests) == 2, "Oolong and black tea must have distinct sprites")
    for item in ("tea_cutting", "coffee_cherry", "light_roast", "roasted_coffee", "dark_roast",
                 "burnt_coffee", "golden_coffee_beans"):
        model = json.loads(jar.read(assets + f"models/item/{item}.json"))
        pixels = sprite(model, "layer0", f"item/{item}")
        require(pixels not in harvests, f"Duplicate harvest icon for {item}")
        harvests.add(pixels)
    for path, name, partners in (
        ("data/c/tags/item/herbs/", "coffee_beans", ("rusticdelight", "herbalbrews")),
        (data + "tags/item/", "golden_coffee_beans", ("rusticdelight",)),
    ):
        tag = json.loads(jar.read(path + name + ".json"))
        require(not tag["replace"] and f"{MOD_ID}:{name}" in tag["values"], f"Missing standalone {name}")
        for partner in partners:
            require({"id": f"{partner}:{name}", "required": False} in tag["values"],
                    f"Missing optional {partner} support for {name}")
    goldrush = json.loads(jar.read(data + f"{MOD_ID}/brew/goldrush.json"))
    require(any(stage["ingredient"] == {"tag": f"{MOD_ID}:golden_coffee_beans"}
                for stage in goldrush["additions"]), "Goldrush must accept shared golden beans")
    for prefix in ("light_", "", "dark_"):
        for kind in ("coffee", "milk_coffee", "sweet_coffee"):
            require(f"tea.{MOD_ID}.{prefix}{kind}" in names, f"Missing drink name for {prefix}{kind}")
    pulp = json.loads(jar.read(data + "recipe/pulp_coffee_cherry.json"))
    require(pulp["ingredients"] == [{"item": f"{MOD_ID}:coffee_cherry"}] and
            pulp["result"]["id"] == f"{MOD_ID}:coffee_beans" and pulp["result"].get("count", 1) == 1,
            "One cherry must produce one plantable bean")
    for crop in crops["values"]:
        name = crop.split(":")[1]
        profile = json.loads(jar.read(data + f"{MOD_ID}/ingredient/{name}.json"))
        require(profile["ingredient"]["tag"] == f"c:herbs/{name}" and profile["priority"] > 8,
                f"Missing species-specific processing for {name}")
        require(profile["dry_ticks"] > 0 and (profile["strokes_per_stage"] > 0 or name in ("tea_leaf", "coffee_beans")),
                f"Invalid drying or grinding cost for {name}")
        patch = json.loads(jar.read(data + f"worldgen/placed_feature/patch_{name}.json"))
        guard = patch["placement"][0]
        require(guard["type"] == f"{MOD_ID}:wild_herbs" and guard.get("species") == name,
                f"Missing species filter for {name}")
        require(any(step["type"] == "minecraft:rarity_filter" and step["chance"] > 0
                    for step in patch["placement"]), f"Missing spawn rate for {name}")
        for variant in (name, "potted_" + name):
            require(f"block.{MOD_ID}.{variant}" in names, f"Missing translation for {variant}")
            states = json.loads(jar.read(assets + f"blockstates/{variant}.json"))["variants"]
            if variant == name:
                require(set(states) == {f"age={i}" for i in range(4)}, f"Missing stage for {name}")
            stages = set()
            for key, state in states.items():
                model = state["model"].removeprefix(MOD_ID + ":")
                definition = json.loads(jar.read(assets + f"models/{model}.json"))
                if variant == name:
                    suffix = "" if key == "age=3" else "_" + key[-1]
                    stages.add(sprite(definition, "cross", f"block/herb/{name}{suffix}"))
                else:
                    sprite(definition, "plant", f"block/herb/{name}")
            if variant == name:
                require(len(stages) == 4, f"Duplicate growth stages for {name}")
            jar.getinfo(data + f"loot_table/blocks/{variant}.json")
        fresh = json.loads(jar.read(assets + f"models/item/{name}.json"))
        dried = json.loads(jar.read(assets + f"models/item/dried/{name}.json"))
        override = {"predicate": {f"{MOD_ID}:dried": 1}, "model": f"{MOD_ID}:item/dried/{name}"}
        # Minecraft uses the last matching override. A dried grind must win over
        # both the whole dried sprig and the corresponding fresh grind.
        overrides = [override]
        variants = [(fresh, f"herb/{name}"), (dried, f"herb/{name}_dried")]
        for step, grade in enumerate(("coarse", "medium", "fine"), start=1):
            for suffix in ("", "_dried"):
                path = f"ground/{name}_{grade}{suffix}"
                predicates = {f"{MOD_ID}:ground": step / 4}
                if suffix:
                    predicates[f"{MOD_ID}:dried"] = 1
                overrides.append({"predicate": predicates, "model": f"{MOD_ID}:item/{path}"})
                variants.append((json.loads(jar.read(assets + f"models/item/{path}.json")), path))
        require(fresh["overrides"] == overrides, f"Wrong herb model override order for {name}")
        for model, path in variants:
            pixels = sprite(model, "layer0", f"item/{path}")
            require(pixels not in harvests, f"Duplicate harvest icon for {path}")
            harvests.add(pixels)
        for kind in ("placed_feature", "configured_feature"):
            jar.getinfo(data + f"worldgen/{kind}/patch_{name}.json")
        jar.getinfo(data + f"tags/worldgen/biome/has_herb/{name}.json")
        jar.getinfo(data + f"neoforge/biome_modifier/patch_{name}.json")


def verify_mortar_icon(icon):
    # Check the tilted pestle as well as the bowl against a 16 x 16 GUI slot.
    gui = icon["display"]["gui"]
    pitch, yaw, roll = gui["rotation"]
    def rotate(x, y, angle):
        a = math.radians(angle)
        return x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)

    for element in icon["elements"]:
        for x, y, z in corners(*zip(element["from"], element["to"])):
            if rotation := element.get("rotation"):
                require(rotation["axis"] == "z" and not rotation.get("rescale"), "Review mortar icon rotation")
                ox, oy, _ = rotation["origin"]
                x, y = rotate(x - ox, y - oy, rotation["angle"])
                x, y = x + ox, y + oy
            x, y, z = ((v - 8) * scale for v, scale in zip((x, y, z), gui["scale"]))
            x, y = rotate(x, y, roll)
            x, z = rotate(x, z, -yaw)
            y, z = rotate(y, z, pitch)
            require(max(abs(x + gui["translation"][0]), abs(y + gui["translation"][1])) <= 7,
                    "Mortar preview must leave a pixel of space on all sides")


def verify_progression(recipes):
    # Optional partners must never be required to bridge a gap in the base game.
    core = {key: recipe for key, recipe in recipes.items() if "requires_item" not in recipe}
    unlocks = {recipe["mastery"] for recipe in core.values()}
    # Test the shortest configurable training window at Standard quality.
    training = [recipe["mastery"] for recipe in core.values()
                if recipe["kind"] not in ("beeswax", "pressed_oil", "medicinal_tea")]
    for level in range(1, 100):
        require(sum(0 <= level - start < 15 for start in training) >= 2,
                f"Fewer than two standalone training choices at mastery {level}")
    missing = {1, *range(15, 101, 5)} - unlocks
    require(not missing, f"Missing standalone mastery milestones: {sorted(missing)}")
    for name, level in {"clear_sight": 20, "wayfarer": 25, "miners_remedy": 50, "highstep": 65,
                        "cavern_sight": 70, "undertow": 95}.items():
        recipe = core.get(name)
        require(recipe and recipe["mastery"] == level, f"Expected {name} at level {level}")
    wayfarer = core["wayfarer"]
    require(wayfarer["effect"] == "minecraft:speed" and wayfarer.get("amplifier", 0) == 0
            and wayfarer["duration"] > core["fleetfoot"]["duration"]
            and any(step.get("honey") == f"{MOD_ID}:meadow" for step in wayfarer["additions"]),
            "Wayfarer's Tonic needs Meadow Honey and extended Speed I")
    require(core["clear_sight"]["kind"] == "antidote" and core["clear_sight"]["effect"] == "minecraft:blindness",
            "Clear Sight must remove Blindness")


def verify_gable(parts):
    # Project each shingle's sloping upper face over the corners of the stepped gable.
    def covers(shingle, x, y):
        rotation = shingle["rotation"]
        cx, cy, _ = rotation["origin"]
        angle = math.radians(rotation["angle"])
        rise = shingle["to"][1] - cy
        u = (x - cx + rise * math.sin(angle)) / math.cos(angle)
        return (shingle["from"][0] <= cx + u <= shingle["to"][0]
                and cy + u * math.sin(angle) + rise * math.cos(angle) > y)

    shingles = [part for part in parts if part["name"] == "Shingle"]
    for gable in (part for part in parts if part["name"] == "Gable"):
        for x in (gable["from"][0], gable["to"][0]):
            require(any(covers(tile, x, gable["to"][1]) for tile in shingles),
                    f"Mushroom hive gable pierces the roof at x={x}")


def verify_station_size(jar, name, factor):
    assets = f"assets/{MOD_ID}/"
    model = f"{MOD_ID}:block/{name}"
    variants = json.loads(jar.read(assets + f"blockstates/{name}.json"))["variants"]
    for facing, rotation in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for section, expected in (("single", model), ("base", model + "_placed"),
                                  ("end", f"{MOD_ID}:block/station_extension")):
            variant = variants[f"section={section},facing={facing}"]
            require(variant["model"] == expected and variant.get("y", 0) == rotation,
                    f"Wrong {section} model or orientation on {name}")
    loot = json.loads(jar.read(f"data/{MOD_ID}/loot_table/blocks/{name}.json"))
    require(any(c["condition"] == "minecraft:inverted" and c["term"].get("block") == f"{MOD_ID}:{name}"
                and c["term"]["properties"].get("section") == "end"
                for c in loot["pools"][0]["conditions"]), f"Extension can duplicate {name}")
    compact = json.loads(jar.read(assets + f"models/block/{name}.json"))["elements"]
    placed = json.loads(jar.read(assets + f"models/block/{name}_placed.json"))
    require(placed["parent"] == model, f"Lost material bindings for {name}")
    # NeoForge can extrapolate AO outside its source block on the extended faces.
    require(placed.get("ambientocclusion") is False, f"Unsafe lighting on {name}")
    parts = placed["elements"]
    if name == "alembic":
        for part in parts:
            for face, side in part["faces"].items():
                if side["texture"] != "#2":
                    continue
                if face == "up":
                    require(min(side["uv"][1::2]) >= 3, "Clay surface samples the kit's open firebox")
                axes = (0, 2) if face in ("up", "down") else (2 if face in ("east", "west") else 0, 1)
                for i, axis in enumerate(axes):
                    span = part["to"][axis] - part["from"][axis]
                    pixels = abs(side["uv"][i + 2] - side["uv"][i]) * 4
                    require(abs(span - pixels) <= 0.5, f"Stretched clay on {face}")
    if name == "mushroom_log_hive":
        verify_gable(parts)
    # Check the transform of every corner, including the board, spouts and rotated shingle pivots.
    for old, new in zip(compact, parts, strict=True):
        label = old.get("name")
        require(label == new.get("name") and old["faces"] == new["faces"], f"Material drift on {name} {label}")
        pairs = [(old[key], new[key]) for key in ("from", "to")]
        if "rotation" in old:
            pairs.append((old["rotation"]["origin"], new["rotation"]["origin"]))
        for (x, y, z), point in pairs:
            if name == "alembic":
                target = (16 + (x - 8.05) * factor, y * factor, 8 + (z - 8) * factor)
            else:
                # Only the log gains extra trunk length, below its chamber.
                lift = 1.7 if name == "mushroom_log_hive" and y >= 7 else 0
                target = (8 + (x - 8) * factor, y * factor + lift, 8 + (z - 8) * factor)
            require(math.dist(point, target) < 0.0001 and all(-16 <= v <= 32 for v in point),
                    f"Distorted {name} {label} at {point}")
    axis = 0 if name == "alembic" else 1
    size = max(p["to"][axis] for p in parts) - min(p["from"][axis] for p in parts)
    require(31.5 <= size <= 32, f"{name} should span two blocks, measured {size / 16:.2f}")


def verify_bellows(jar, assets):
    variants = json.loads(jar.read(assets + "blockstates/brewing_cauldron.json"))["variants"]
    for i, facing in enumerate(("south", "west", "north", "east")):
        state = variants[f"facing={facing}"]
        require(state["model"] == "rootandremedy:block/brewing_cauldron" and state.get("y", 0) == 90 * i,
                f"Cauldron tap points away from front support ({facing})")
    pot = json.loads(jar.read(assets + "models/block/brewing_cauldron.json"))["elements"]
    require(all(part["to"][2] <= 16 or part.get("name") in ("Socket", "Tap", "Spout") for part in pot),
            "Idle cauldron projects a permanent support")
    base = json.loads(jar.read(assets + "models/block/bellows_base.json"))["elements"]
    require(not any(part.get("name") in ("Mount", "Runner", "Crosspiece") for part in base),
            "Bellows still have an iron bracket")
    floor = min(part["from"][1] for part in base)
    feet = [part for part in base if part["from"][1] == floor]
    require(len(feet) == 3, "Bellows need three level feet")

    # Transform all four corners of each foot into cauldron coordinates.
    mount = PACKAGE.replace("/", ".") + ".client.BellowsMount"
    bytecode = subprocess.check_output(["javap", "-constants", "-classpath", jar.filename, mount], text=True)
    values = {key: float(value) for key, value in re.findall(r"float (\w+) = (-?[\d.]+)f", bytecode)}
    angle = math.radians(values["YAW"])
    scale = values["SCALE"]
    require(abs(values["Y"] + floor * scale) < 1e-5, "Bellows feet must be flush with the floor")
    for foot in feet:
        for x in (foot["from"][0], foot["to"][0]):
            for z in (foot["from"][2], foot["to"][2]):
                px = values["X"] + scale * (x * math.cos(angle) + z * math.sin(angle))
                pz = values["Z"] + scale * (z * math.cos(angle) - x * math.sin(angle))
                require(0 <= px <= 16 and 16 <= pz <= 32, f"Bellows foot off front support at {px}, {pz}")


def verify_apothecary(jar):
    for name, factor in (("wooden_hive", 1.22), ("mushroom_log_hive", 1.35), ("birch_hive", 1.615), ("alembic", 2.12)):
        verify_station_size(jar, name, factor)
    data = f"data/{MOD_ID}/"
    assets = f"assets/{MOD_ID}/"
    names = json.loads(jar.read(assets + "lang/en_us.json"))
    for tool in ("pestle", "stirrer", "bellows_base", "bellows_top"):
        jar.getinfo(assets + f"models/block/{tool}.json")

    verify_bellows(jar, assets)
    verify_mortar_icon(json.loads(jar.read(assets + "models/item/mortar_and_pestle.json")))

    # A solid block across the opening would hide the ingredient and the moving pestle.
    mortar = json.loads(jar.read(assets + "models/block/mortar_and_pestle.json"))["elements"]
    rim = max(part["to"][1] for part in mortar)
    for axis in (0, 2):
        left = min(part["from"][axis] for part in mortar)
        right = max(part["to"][axis] for part in mortar)
        require(math.isclose(right - left, 9.1) and math.isclose(left + right, 16),
                "Countertop mortar must match its centered hitbox")
    require(math.isclose(rim, 5.85), "Mortar rim must match the interaction plane")
    for x, z in ((8, 8), (5, 8), (11, 8), (8, 5), (8, 11)):
        floor = max((part["to"][1] for part in mortar
                     if part["from"][0] <= x <= part["to"][0] and part["from"][2] <= z <= part["to"][2]),
                    default=0)
        require(0 < floor <= 4 and floor < rim, f"Mortar floor missing or obstructed at {x}, {z}")

    # A one-pixel return on the rim must not squeeze in the entire side of the bowl.
    for part in mortar:
        if part["to"][1] != rim:
            continue
        for axis, faces in ((0, ("north", "south")), (2, ("west", "east"))):
            if part["to"][axis] - part["from"][axis] > 1.5:
                continue
            for face in faces:
                u, _, end, _ = part["faces"][face]["uv"]
                require(abs(end - u) <= 1, f"Compressed mortar corner on {face}")

    # These sprites are sampled by the block entity renderers, outside the model JSON.
    for sprite, size in (("jar_cover", 32), ("jar_honey", 32), ("potions_3", 16)):
        png = jar.read(assets + f"textures/block/{sprite}.png")
        require(png[:8] == b"\x89PNG\r\n\x1a\n" and png[16:24] == size.to_bytes(4, "big") * 2,
                f"Wrong sprite dimensions for {sprite}")

    # Inventory icons use one pixel of depth on a 16-pixel grid. Only the contents take the batch tint.
    for product in ("tonic", "antidote", "salve", "oil", "infusion", "tincture", "spirit", "honey_jar"):
        icon = json.loads(jar.read(assets + f"models/item/{product}.json"))
        tones = {"#liquid": 0, "#tint": 1, "#depth": 2, "#surface": 3, "#gleam": 4}
        occupied = set()
        used = set()
        for face in icon["elements"]:
            x, y, z = face["from"]
            right, top, back = face["to"]
            require((z, back) == (7.5, 8.5) and 0 <= x < right <= 16 and 0 <= y < top <= 16, f"Off-grid icon {product}")
            area = {(u, v) for u in range(x, right) for v in range(y, top)}
            require(occupied.isdisjoint(area), f"Overlapping pixels in {product}")
            occupied.update(area)
            for side in face["faces"].values():
                texture = side["texture"]
                require(texture.lstrip("#") in icon["textures"], f"Unbound {texture} in {product}")
                require(side.get("tintindex") == tones.get(texture), f"Incorrect tint in {product}")
                used.add(texture)
        for part in icon["elements"]:
            x, y, _ = part["from"]
            right, top, _ = part["to"]
            for u in range(x, right):
                for v in range(y, top):
                    for side, dx, dy in (("east",1,0),("west",-1,0),("up",0,1),("down",0,-1)):
                        require((side in part["faces"]) == ((u+dx, v+dy) not in occupied), f"Broken edge in {product}")
        require(tones.keys() <= used, f"Incomplete liquid shading in {product}")

    # Coplanar surfaces on the hive flicker in motion, especially under the front tray.
    hives = ("wooden_hive", "mushroom_log_hive", "birch_hive")
    for name in hives:
        hive = json.loads(jar.read(assets + f"models/block/{name}.json"))["elements"]
        require(sum(part.get("name") == "Landing board" for part in hive) == 1, f"Missing rear board on {name}")
        if name == "mushroom_log_hive":
            verify_gable(hive)
        recess = next(part for part in hive if part.get("name") == "Recess")
        require(recess["faces"]["south"]["texture"] == "#lining" and recess["to"][2] < 15.22,
                f"Missing wood behind honey in {name}")
        for part in hive:
            if part.get("name") not in ("Willow tie", "Rear binding", "Hoop"):
                continue
            for face, side in part["faces"].items():
                if face in ("up", "down"):
                    continue
                u, v, right, bottom = side["uv"]
                axis = 0 if face in ("north", "south") else 2
                width = part["to"][axis] - part["from"][axis]
                require(abs(right - u) <= math.ceil(width * 1.35) and abs(bottom - v) <= 1,
                        f"Compressed binding on {name} {face}")
        passage = next(part for part in hive if part.get("name") == "Passage")
        depth = passage["from"][2]
        require(3 <= depth <= 5.5, f"Missing entrance recess on {name}")
        for part in hive:
            x, y, z = part["from"]
            right, top, front = part["to"]
            require(not (x < 9.5 and right > 6.5 and y < 10.1 and top > 8.4 and z < depth and front > 0),
                    f"Blocked rear entrance in {name}")
        recipe = json.loads(jar.read(data + f"recipe/{name}.json"))
        drop = json.loads(jar.read(data + f"loot_table/blocks/{name}.json"))
        require(recipe["result"]["id"] == drop["pools"][0]["entries"][0]["name"] == f"{MOD_ID}:{name}",
                f"Incorrect recipe or drop for {name}")
        for i, part in enumerate(hive):
            for other in hive[i + 1:]:
                for axis in range(3):
                    if not any(part[key][axis] == other[key][axis] for key in ("from", "to")):
                        continue
                    overlap = all(max(part["from"][d], other["from"][d]) < min(part["to"][d], other["to"][d])
                                  for d in range(3) if d != axis)
                    require(not overlap, f"Coplanar hive parts {part['name']} and {other['name']}")

    # The animated streams must begin inside the physical spouts, with room for each jar.
    # Check the widest body and highest fitted stopper, in model pixels above the block base.
    outlets = (*((name, "Downspout", 8, 8.65, 17.5, 2.25, 1 + 4.75 + 0.87) for name in hives),
               ("brewing_cauldron", "Spout", 4, 10, 19.5, 2.75 * 0.91, (6 + 0.72) * 0.91),
               ("alembic", "Spout", 9.75, 7.45, 14.4, 1.5 * 0.72, (6.25 + 0.72) * 0.72))
    for station, part_name, x, y, z, radius, height in outlets:
        model = json.loads(jar.read(assets + f"models/block/{station}.json"))
        spout = next(part for part in model["elements"] if part.get("name") == part_name)
        for element in model["elements"]:
            for face in element["faces"].values():
                texture = face["texture"]
                if texture.startswith("#"):
                    require(texture[1:] in model["textures"], f"Unbound {texture} in {station}")
                if "uv" in face:
                    u, v, end_u, end_v = face["uv"]
                    require(u != end_u and v != end_v and all(0 <= coord <= 16 for coord in face["uv"]),
                            f"Invalid UV on {station} {element.get('name', 'face')}")
        left, bottom, back = spout["from"]
        right, _, front = spout["to"]
        require(left < x < right and back < z < front and bottom == y, f"Misaligned {station} outlet")
        for part in model["elements"]:
            a, b, c = part["from"]
            d, e, f = part["to"]
            require(not (a < x < d and c < z < f and b < y and e > 1), f"Blocked {station} pour")
            overlaps = a < x + radius and d > x - radius and c < z + radius and f > z - radius
            require(not overlaps or e <= 1 or b >= height, f"Obstructed {station} bottle")
        require(y - height >= 1.5, f"Insufficient space under {station} spout")

    kettles = ("iron_kettle", "copper_kettle")
    drinkware = ("teacup", "mug", "tea_glass", "jug")
    for medicine in ("tonic", "salve", "tincture", "antidote", "infusion", "oil", "honey_jar", "spirit", "medicinal_tea"):
        states = json.loads(jar.read(assets + f"blockstates/{medicine}.json"))
        require(states["variants"][""]["model"] == f"{MOD_ID}:block/remedy_display",
                f"Missing placed display for {medicine}")
    jar.getinfo(assets + "models/block/stoneware_lid.json")
    for vessel in (*drinkware, "service_pot", "service_jug"):
        placed = json.loads(jar.read(assets + f"models/block/{vessel}.json"))
        require(placed.get("render_type") == "minecraft:cutout",
                f"Transparent handles or rims would render solid on NeoForge for {vessel}")
        for texture in set(placed["textures"].values()):
            if texture.startswith(f"{MOD_ID}:"):
                jar.getinfo(assets + "textures/" + texture.split(":", 1)[1] + ".png")
    for kettle in kettles:
        parts = {}
        for part in ("body", "lid", "handle"):
            model = json.loads(jar.read(assets + f"models/block/{kettle}_{part}.json"))
            parts[part] = model["elements"]
            require(model["elements"], f"Empty kettle {part}")
            if part == "handle":
                require(all(abs(el["from"][2] + el["to"][2] - 16) < 0.01 for el in model["elements"]),
                        f"Off-center handle on {kettle}")
            for texture in set(model["textures"].values()):
                if texture == "minecraft:block/cauldron_inner":
                    continue  # Vanilla supplies the kettle lining.
                jar.getinfo(assets + "textures/" + texture.split(":")[1] + ".png")
        # The bail folds around X, so its horizontal clearance holds for the entire swing.
        lip = [e for e in parts["body"] if "rotation" in e and e["from"][1] >= 8]
        require(len(lip) == 4, f"Incomplete spout rim on {kettle}")
        def right_edge(e):
            rotation = e["rotation"]
            ox, oy, _ = rotation["origin"]
            angle = math.radians(rotation["angle"])
            return ox + (e["to"][0] - ox) * math.cos(angle) - (e["from"][1] - oy) * math.sin(angle)

        edge = max(map(right_edge, lip))
        supports = [e for e in parts["body"] if "rotation" not in e and e["to"][1] > 8.5]
        require(len(supports) == 2 and min(e["from"][0] for e in supports + parts["handle"]) >= edge + 0.125,
                f"Handle or hinge obstructs the spout on {kettle}")
        item = json.loads(jar.read(assets + f"models/item/{kettle}.json"))
        require(item["elements"] == parts["body"] + parts["handle"] + parts["lid"],
                f"Inventory kettle differs from the placed {kettle}")
    for vessel in drinkware:
        definition = json.loads(jar.read(assets + f"models/item/{vessel}.json"))
        for index, entry in enumerate(definition["overrides"], 1):
            require(entry["predicate"][f"{MOD_ID}:filled"] == index / 32,
                    f"Unexpected garnish order for {vessel}")
            path = entry["model"].split(":")[1]
            model = json.loads(jar.read(assets + f"models/{path}.json"))
            layers = model["textures"]
            if index > 1:
                require(model["parent"] == f"{MOD_ID}:item/{vessel}_full" and "layer2" in layers,
                        f"Missing garnish or base for {path}")
                garnish = path.removeprefix(f"item/{vessel}_")
                prefix = "tea_" if vessel == "jug" else "tea_floating/"
                require(layers["layer2"] == f"{MOD_ID}:item/{prefix}{garnish}",
                        f"Incorrect garnish placement for {path}")
                base = json.loads(jar.read(assets + f"models/item/{vessel}_full.json"))
                layers = {**base["textures"], **layers}
            require("layer1" in layers, f"No tea tint layer for {path}")
            for texture in layers.values():
                icon = jar.read(assets + "textures/" + texture.split(":")[1] + ".png")
                require(icon[16:24] == (16).to_bytes(4, "big") * 2, f"Invalid icon size for {texture}")
    jar.getinfo(assets + "textures/block/teaware/infusion.png")
    jar.getinfo(assets + "textures/block/teaware/tableware.png")
    stations = ("mortar_and_pestle", "drying_rack", "brewing_cauldron", "alembic", *hives,
                *kettles, *drinkware, "teapot")
    for station in stations:
        for path in (f"recipe/{station}", f"loot_table/blocks/{station}"):
            jar.getinfo(data + path + ".json")
        unlock = json.loads(jar.read(data + f"advancement/recipes/{station}.json"))
        recipe = f"{MOD_ID}:{station}"
        require(unlock["rewards"]["recipes"] == [recipe], f"Incorrect unlock for {station}")
        triggers = unlock["criteria"]
        require(triggers["has_the_recipe"]["conditions"]["recipe"] == recipe, f"Incorrect recipe for {station}")
        require(any(c["trigger"] == "minecraft:inventory_changed" for c in triggers.values()),
                f"No discovery condition for {station}")
        for path in (f"models/item/{station}", f"models/block/{station}", f"blockstates/{station}"):
            jar.getinfo(assets + path + ".json")
        for kind in ("block", "guide"):
            require(f"{kind}.{MOD_ID}.{station}" in names, f"Missing {kind} for {station}")
    recipes = {}
    item_tags = data + "tags/item/"
    for path in jar.namelist():
        if path.startswith(item_tags) and path.endswith(".json"):
            tag = path.removeprefix(item_tags).removesuffix(".json").replace("/", ".")
            require(f"tag.item.{MOD_ID}.{tag}" in names, f"Missing item tag translation for {tag}")
        for category in ("brew", "honey", "tea"):
            if not path.startswith(data + f"{MOD_ID}/{category}/") or not path.endswith(".json"):
                continue
            name = Path(path).stem
            require(f"{category}.{MOD_ID}.{name}" in names, f"Missing translation for {name}")
            if category == "tea":
                fields = set(json.loads(jar.read(path)))
                require({"base", "color", "heat", "ticks"} <= fields <=
                        {"base", "color", "heat", "ticks", "dried", "grind"}, f"Unexpected kettle data in {name}")
            if category == "brew":
                recipe = json.loads(jar.read(path))
                recipes[name] = recipe
                jar.getinfo(assets + f"models/item/{recipe['kind']}.json")
                for step in recipe["additions"]:
                    if "honey" in step:
                        variety = step["honey"].split(":")[1]
                        jar.getinfo(data + f"{MOD_ID}/honey/{variety}.json")
    verify_progression(recipes)
    for viewer in ("Emi", "Jei", "Rei"):
        jar.getinfo(f"{PACKAGE}/compat/viewer/Remedy{viewer}Plugin.class")


def verify_modern(jar):
    assets = f"assets/{MOD_ID}/"
    verify_bellows(jar, assets)
    verify_mortar_icon(json.loads(jar.read(assets + "models/item/mortar_and_pestle.json")))
    data = f"data/{MOD_ID}/"
    crops = json.loads(jar.read("data/minecraft/tags/block/crops.json"))["values"]
    require(len(set(crops)) == 22, "Missing standalone crops")
    for crop in crops:
        name = crop.split(":")[1]
        jar.getinfo(assets + f"blockstates/{name}.json")
        jar.getinfo(data + f"loot_table/blocks/{name}.json")
    for path in jar.namelist():
        if path.startswith(assets + "models/item/") and path.endswith(".json"):
            definition = json.loads(jar.read(path.replace("models/item/", "items/")))
            require("type" in definition["model"], f"Missing item model type for {path}")
        if path.startswith(data + "worldgen/placed_feature/") and path.endswith(".json"):
            feature = json.loads(jar.read(path))["feature"]
            if feature.startswith(MOD_ID + ":"):
                jar.getinfo(data + "worldgen/feature/" + feature.split(":")[1] + ".json")
    jar.getinfo(f"{PACKAGE}/compat/viewer/RemedyJeiPlugin.class")
    recipes = {Path(path).stem: json.loads(jar.read(path)) for path in jar.namelist()
               if path.startswith(data + MOD_ID + "/brew/") and path.endswith(".json")}
    verify_progression(recipes)


def verify_legacy(jar):
    data = f"data/{MOD_ID}/"
    require(json.loads(jar.read("pack.mcmeta"))["pack"]["pack_format"] == 15, "Invalid legacy pack format")
    crops = json.loads(jar.read("data/minecraft/tags/blocks/crops.json"))["values"]
    require(len(crops) == 22, "Expected 22 legacy crops")
    for crop in crops:
        name = crop.split(":")[-1]
        jar.getinfo(data + f"loot_tables/blocks/{name}.json")
        jar.getinfo(data + f"forge/biome_modifier/patch_{name}.json")
        jar.getinfo(data + f"tags/worldgen/biome/has_herb/{name}.json")
    recipes = {Path(path).stem: json.loads(jar.read(path)) for path in jar.namelist()
               if path.startswith(data + MOD_ID + "/brew/") and path.endswith(".json")}
    verify_progression(recipes)
    for path in jar.namelist():
        if path.startswith(data + "recipes/") and path.endswith(".json"):
            require("item" in json.loads(jar.read(path))["result"], f"Invalid legacy result in {path}")
    if "META-INF/mods.toml" in jar.namelist():
        jar.getinfo("META-INF/jars/mixinextras-forge-0.5.3.jar")


def verify_shared_inputs(jar):
    data = f"data/{MOD_ID}/"
    tags = "tags/items/" if LEGACY else "tags/item/"
    recipes = "recipes/" if LEGACY else "recipe/"
    for name, fallback, common, partner in (
        ("water_buckets", "water_bucket", "buckets/water", "water_pail"),
        ("milk_buckets", "milk_bucket", "buckets/milk", "milk_pail"),
        ("honey_bottles", "honey_bottle", "drinks/honey", None),
        ("prismarine_crystals", "prismarine_crystals", "gems/prismarine", None),
        ("pumpkin_seeds", "pumpkin_seeds", "seeds/pumpkin", None),
        ("wooden_rods", "stick", "rods/wooden", None),
    ):
        values = json.loads(jar.read(f"{data}{tags}{name}.json"))["values"]
        require(f"minecraft:{fallback}" in values, f"Missing vanilla fallback for {name}")
        require({"id": f"#c:{common}", "required": False} in values, f"Invalid common tag for {name}")
        if partner:
            require({"id": f"temperandtang:{partner}", "required": False} in values,
                    f"Missing optional pail for {name}")
    crops_path = f"data/c/{tags}crops/"
    herb_path = f"data/c/{tags}herbs/"
    species = {Path(path).stem for path in jar.namelist() if path.startswith(herb_path) and path.endswith(".json")}
    require(len(species) == 22, "Expected 22 herb tags")
    for herb in species:
        crops = json.loads(jar.read(f"{crops_path}{herb}.json"))["values"]
        require(f"{MOD_ID}:{herb}" in crops, f"Missing shared harvest for {herb}")
        sources = json.loads(jar.read(f"{herb_path}{herb}.json"))["values"]
        for namespace in ("c", "forge"):
            require({"id": f"#{namespace}:crops/{herb}", "required": False} in sources,
                    f"Missing optional {namespace} crop for {herb}")

    shards = json.loads(jar.read(f"{data}{tags}prismarine_shards.json"))["values"]
    require(not any(isinstance(v, dict) and v["id"] == "#c:gems/prismarine" for v in shards),
            "Prismarine crystals cannot substitute for shards")

    def ingredient(name):
        return f"#{MOD_ID}:{name}" if MODERN else {"tag": f"{MOD_ID}:{name}"}

    # A change to a shipped ingredient can inadvertently stop the station applying its preparation rule.
    jar.getinfo(f"{PACKAGE}/station/PreparationGate.class")
    brew_dir = f"{data}{MOD_ID}/brew/"
    for path in jar.namelist():
        if not path.startswith(brew_dir) or not path.endswith(".json"):
            continue
        brew = json.loads(jar.read(path))
        inputs = [step["ingredient"] for step in brew["additions"]]
        if brew["kind"] in ("oil", "salve"):
            require(ingredient("base_oils") in inputs, f"Missing pressed oil step in {path}")
        if brew["kind"] == "salve":
            require(ingredient("beeswax") in inputs, f"Missing extracted beeswax step in {path}")
        if brew["kind"] == "pressed_oil":
            require(ingredient("crushed_oilseeds") in inputs, f"Missing mortar step in {path}")
        if brew["kind"] == "tincture":
            spirit = f"{MOD_ID}:spirit"
            require((spirit if MODERN else {"item": spirit}) in inputs and brew.get("cuts"),
                    f"Missing spirit or distillation in {path}")
    for name, tag in (("green_leaf", "green_leaves"), ("oolong", "oolong"), ("black_tea", "black_leaves")):
        tea = json.loads(jar.read(f"{data}{MOD_ID}/tea/{name}.json"))
        require(tea["base"] == ingredient(tag), f"Missing prepared leaf tag for {name}")
    miner = json.loads(jar.read(f"{data}{MOD_ID}/brew/miners_remedy.json"))
    require(any(step["ingredient"] == ingredient("milk_buckets") for step in miner["additions"]),
            "Miner's Remedy must accept shared milk buckets")
    kettle = json.loads(jar.read(f"{data}{recipes}iron_kettle.json"))
    require(kettle["key"]["I"] == ingredient("iron_ingots"), "Kettle requires a specific iron ingot")
    directory = "advancements" if LEGACY else "advancement"
    unlock = json.loads(jar.read(f"{data}{directory}/recipes/iron_kettle.json"))
    predicate = unlock["criteria"]["has_iron_ingot"]["conditions"]["items"][0]
    expected = {"tag": f"{MOD_ID}:iron_ingots"} if LEGACY else {"items": f"#{MOD_ID}:iron_ingots"}
    require(predicate == expected, "Kettle unlock and crafting recipe disagree")


def verify(loader):
    path = ROOT / "build/libs" / f"RootAndRemedy-{VERSION}-{loader.lower()}-{MC}.jar"
    with ZipFile(path) as jar:
        verify_shared_inputs(jar)
        require(jar.testzip() is None, f"Damaged jar: {path.name}")
        require(f"{PACKAGE}/mixin/CheckLegacy.class" not in jar.namelist(), "Test mixin in release jar")
        for component in ("compat/RemedyJadePlugin", "compat/RemedyJadePlugin$Status",
                          "compat/RemedyJadePlugin$Tooltip", "client/PreparationChecklistKt", "station/StationPickupKt"):
            require(f"{PACKAGE}/{component}.class" in jar.namelist(), f"Missing {component}")
        require(not any(name.startswith("snownee/jade/") for name in jar.namelist()), "Bundled Jade API")
        # Check the actual compiled book labels, including builds on non-UTF-8 Windows hosts.
        focus = jar.read(f"{PACKAGE}/client/StationFocus.class")
        for symbol in "\u25c0\u25b6\u25b2\u25bc\u2713\u2026\u00b0\u00b7":
            encoded = symbol.encode("utf-8")
            require(encoded in focus, f"Missing station symbol U+{ord(symbol):04X}")
            require(encoded.decode("cp1252").encode("utf-8") not in focus,
                    f"Corrupted station symbol U+{ord(symbol):04X}")
        mixins = json.loads(jar.read(f"{MOD_ID}.mixins.json"))
        for mixin in mixins["mixins"] + mixins["client"]:
            jar.getinfo(f"{PACKAGE}/mixin/{mixin}.class")
        for station in ("mortar_and_pestle", "drying_rack", "brewing_cauldron", "alembic",
                        "copper_kettle", "iron_kettle", "wooden_hive", "birch_hive", "mushroom_log_hive"):
            scene = json.loads(jar.read(f"assets/{MOD_ID}/diegesis/scenes/{station}.json"))
            camera = scene["camera"]
            require(camera["fov"] == 48 and camera["target"] != camera["position"], f"Invalid shot for {station}")
            # Diegesis faces local -Z. A rear camera mirrors the front-facing input projection.
            require(camera["position"][2] < camera["target"][2], f"Backwards station camera for {station}")
            require(scene["player"]["walk"]["stand"][2] < 0, f"Worker behind {station}")
            require(any(node["id"] == "working_hand" and node["hidden"] and not node["pickable"]
                        for node in scene["nodes"]), f"Missing hand anchor for {station}")
            shots = {shot["id"] for shot in camera.get("glances", [])}
            if station == "brewing_cauldron":
                require({"pour", "overhead"} <= shots, "Missing cauldron camera")
                shot = next(view for view in camera["glances"] if view["id"] == "overhead")
                x, y, z = shot["position"]
                # The next bank starts 16 pixels beyond the front. The grip is
                # inside that edge. Its sightline must clear a full block of soil.
                grip_z = -9
                edge_y = y * (-16 - grip_z) / (z - grip_z) if z < -16 else y
                require(edge_y > 16 and shot["fov"] == 48, "Cauldron bank obscures the bellows")
            if station.endswith("_kettle"):
                require(shots == {"pour", "decant", "pitcher", "roast"}, f"Missing kettle shots for {station}")
            if station.endswith("_hive") or station == "alembic":
                require("compact" in shots, f"Missing legacy shot for {station}")
        if LEGACY:
            verify_legacy(jar)
        elif MODERN:
            verify_modern(jar)
        else:
            verify_herbs(jar)
            verify_apothecary(jar)
        jar.getinfo("META-INF/licenses/THIRD_PARTY_NOTICES.txt")
        assets = f"assets/{MOD_ID}/"
        for asset in jar.namelist():
            if asset.startswith(assets + "models/") and asset.endswith(".json"):
                model = json.loads(jar.read(asset))
                for texture in model.get("textures", {}).values():
                    if texture.startswith(MOD_ID + ":"):
                        jar.getinfo(assets + "textures/" + texture.split(":")[1] + ".png")
                parent = model.get("parent", "")
                if parent.startswith(MOD_ID + ":"):
                    jar.getinfo(assets + "models/" + parent.split(":")[1] + ".json")
        entrypoint = f"{PACKAGE}/platform/RootAndRemedy{loader}"
        if loader == "Fabric":
            verify_fabric(jar, entrypoint)
        else:
            verify_neoforge(jar)
        for name in [entrypoint, entrypoint + "Client", f"{PACKAGE}/RemedyConfig", f"{PACKAGE}/RootAndRemedy"]:
            bytecode = jar.read(name + ".class")
            require(int.from_bytes(bytecode[6:8], "big") == (69 if MODERN else 61 if LEGACY else 65), f"Unexpected Java version for {name}")
        license_text = jar.read(f"META-INF/licenses/{MOD_ID}-LICENSE").decode().replace("\r\n", "\n")
        require(license_text == (ROOT / "LICENSE").read_text(encoding="utf-8"), "Incorrect license")
        for name in jar.namelist():
            if name.endswith(".json"):
                json.loads(jar.read(name))
            if name.endswith(".class"):
                require(name.startswith(PACKAGE + "/"), f"Unexpected bundled class: {name}")
            if loader == "Forge" and name == "META-INF/jars/mixinextras-forge-0.5.3.jar":
                continue
            require(not name.endswith(".jar"), f"Unexpected nested jar: {name}")
    print(f"Verified {path.name}")
    return path


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--minecraft", choices=TARGETS, default=MC)
    parser.add_argument("--version", default=VERSION)
    parser.add_argument("--check", action="store_true", help="Check release metadata before Gradle runs")
    args = parser.parse_args()
    MC, VERSION = args.minecraft, args.version
    java, loaders = resolve(MC)
    tag = release_tag(VERSION, MC)
    LEGACY = MC == "1.20.1"
    if LEGACY:
        NEXT = "1.20.2"
        NEOFORGE = "META-INF/mods.toml"
        VERSIONS.update({
            "fabric-api": "0.92.12+1.20.1", "fabric-language-kotlin": "1.13.7+kotlin.2.2.21",
            "neoforge-loader": "47.4.20", "neoforge-language-kotlin": "4.13.0",
            "diegesis": "1.0.0-beta.35", "fzzy-fabric": "0.7.7", "fzzy-neoforge": "0.7.7",
        })
    MODERN = MC == "26.4.1"
    if MODERN:
        NEXT = "26.4.2"
        VERSIONS.update({
            "fabric-api": "0.170.1+26.4.1", "fabric-language-kotlin": "1.14.2+kotlin.2.4.21",
            "neoforge-loader": "26.4.1.5-beta", "neoforge-language-kotlin": "6.6.0",
            "diegesis": "1.0.0-beta.30", "fzzy-fabric": "0.7.7+26.4",
            "fzzy-neoforge": "0.7.7+26.4+neoforge",
        })
    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    sections = re.split(r"^## ", changelog, flags=re.MULTILINE)
    matches = [section for section in sections if re.fullmatch(rf"\[{re.escape(VERSION)}\] - \d{{4}}-\d{{2}}-\d{{2}}", section.splitlines()[0])]
    require(len(matches) == 1, f"Expected one CHANGELOG.md heading for [{VERSION}]")
    notes = for_minecraft(matches[0].partition("\n")[2], MC).strip()
    require(notes, f"Empty changelog for [{VERSION}] on {MC}")
    if args.check:
        print(f"Validated release metadata for {tag}")
        raise SystemExit(0)

    jars = [verify("Fabric"), verify("Forge" if LEGACY else "NeoForge")]
    destination = ROOT / "build/release" / MC / VERSION
    destination.mkdir(parents=True, exist_ok=True)
    unexpected = {p.name for p in destination.glob("*.jar")} - {p.name for p in jars}
    require(not unexpected, f"Unexpected jars in {destination}: {sorted(unexpected)}")
    (destination / "RELEASE_NOTES.md").write_text(notes + "\n", encoding="utf-8", newline="\n")
    manifest = []
    for loader, path in zip(loaders, jars, strict=True):
        target = shutil.copyfile(path, destination / path.name)
        manifest.append({"loader": loader, "minecraft": MC, "java": java, "file": target.name,
                         "version": f"{VERSION}+{MC}-{loader}", "changelog": "RELEASE_NOTES.md",
                         "sha256": hashlib.sha256(target.read_bytes()).hexdigest()})
    checksums = "".join(f"{entry['sha256']}  {entry['file']}\n" for entry in manifest)
    (destination / "SHA256SUMS.txt").write_text(checksums, encoding="ascii", newline="\n")
    (destination / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8", newline="\n")
    for name in ("LICENSE", "THIRD_PARTY_NOTICES.txt"):
        shutil.copyfile(ROOT / name, destination / name)
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            output.write(f"version={VERSION}\ntag={tag}\n")
    print(f"Staged both jars in {destination}")
