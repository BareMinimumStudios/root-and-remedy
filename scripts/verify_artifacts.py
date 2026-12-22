"""Check both distributable jars before staging them for local testing or CI."""
import hashlib
import json
import math
from pathlib import Path
import re
import shutil
import tomllib
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
VERSIONS = tomllib.loads((ROOT / "libraries.toml").read_text(encoding="utf-8"))["versions"]
MC = VERSIONS["minecraft"]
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
        "java": ">=21",
        "minecraft": f">={MC} <1.21.2",
        "fabric-api": ">=" + VERSIONS["fabric-api"],
        "fabric-language-kotlin": ">=" + VERSIONS["fabric-language-kotlin"],
        "fzzy_config": ">=" + VERSIONS["fzzy-fabric"],
    }
    for key, plugin in (("emi", "Emi"), ("jei_mod_plugin", "Jei"), ("rei_client", "Rei")):
        viewer = f"{PACKAGE}/compat/viewer/Remedy{plugin}Plugin".replace("/", ".")
        require(meta["entrypoints"].get(key) == [{"value": viewer}], f"Missing {plugin} plugin")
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
                if d["type"] == "required" and d["side"] == "BOTH"}
    expected = {
        "minecraft": f"[{MC},1.21.2)",
        "neoforge": f"[{VERSIONS['neoforge-loader']},)",
        "kotlinforforge": f"[{VERSIONS['neoforge-language-kotlin']},)",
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
    for crop in crops["values"]:
        name = crop.split(":")[1]
        for variant in (name, "potted_" + name):
            require(f"block.{MOD_ID}.{variant}" in names, f"Missing translation for {variant}")
            states = json.loads(jar.read(assets + f"blockstates/{variant}.json"))["variants"]
            if variant == name:
                require(set(states) == {f"age={i}" for i in range(4)}, f"Missing stage for {name}")
            for state in states.values():
                model = state["model"].removeprefix(MOD_ID + ":")
                jar.getinfo(assets + f"models/{model}.json")
            jar.getinfo(data + f"loot_table/blocks/{variant}.json")
        jar.getinfo(assets + f"models/item/{name}.json")
        for kind in ("placed_feature", "configured_feature"):
            jar.getinfo(data + f"worldgen/{kind}/patch_{name}.json")
        jar.getinfo(data + f"tags/worldgen/biome/has_herb/{name}.json")
        jar.getinfo(data + f"neoforge/biome_modifier/patch_{name}.json")


def verify_progression(recipes):
    # Optional partners must never be required to bridge a gap in the base game.
    core = {key: recipe for key, recipe in recipes.items() if "requires_item" not in recipe}
    unlocks = {recipe["mastery"] for recipe in core.values()}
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


def verify_apothecary(jar):
    data = f"data/{MOD_ID}/"
    assets = f"assets/{MOD_ID}/"
    names = json.loads(jar.read(assets + "lang/en_us.json"))
    for tool in ("pestle", "stirrer", "bellows_base", "bellows_top"):
        jar.getinfo(assets + f"models/block/{tool}.json")

    # A solid block across the opening would hide the ingredient and the moving pestle.
    mortar = json.loads(jar.read(assets + "models/block/mortar_and_pestle.json"))["elements"]
    rim = max(part["to"][1] for part in mortar)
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

    # Inventory icons use one plane on a 16-pixel grid. Only the contents take the batch tint.
    for product in ("tonic", "antidote", "salve", "oil", "infusion", "tincture", "spirit", "honey_jar"):
        icon = json.loads(jar.read(assets + f"models/item/{product}.json"))
        tones = {"#liquid": 0, "#tint": 1, "#depth": 2, "#surface": 3, "#gleam": 4}
        occupied = set()
        used = set()
        for face in icon["elements"]:
            x, y, z = face["from"]
            right, top, back = face["to"]
            require(z == back and 0 <= x < right <= 16 and 0 <= y < top <= 16, f"Off-grid icon {product}")
            area = {(u, v) for u in range(x, right) for v in range(y, top)}
            require(occupied.isdisjoint(area), f"Overlapping pixels in {product}")
            occupied.update(area)
            for side in face["faces"].values():
                texture = side["texture"]
                require(texture.lstrip("#") in icon["textures"], f"Unbound {texture} in {product}")
                require(side.get("tintindex") == tones.get(texture), f"Incorrect tint in {product}")
                used.add(texture)
        require(tones.keys() <= used, f"Incomplete liquid shading in {product}")

    # Coplanar surfaces on the hive flicker in motion, especially under the front tray.
    hives = ("wooden_hive", "mushroom_log_hive", "birch_hive")
    for name in hives:
        hive = json.loads(jar.read(assets + f"models/block/{name}.json"))["elements"]
        require(sum(part.get("name") == "Landing board" for part in hive) == 1, f"Missing rear board on {name}")
        if name == "mushroom_log_hive":
            verify_gable(hive)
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

    stations = ("mortar_and_pestle", "drying_rack", "brewing_cauldron", "alembic", *hives)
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
        for category in ("brew", "honey"):
            if not path.startswith(data + f"{MOD_ID}/{category}/") or not path.endswith(".json"):
                continue
            name = Path(path).stem
            require(f"{category}.{MOD_ID}.{name}" in names, f"Missing translation for {name}")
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


def verify(loader):
    path = ROOT / "build/libs" / f"RootAndRemedy-{VERSION}-{loader.lower()}-{MC}.jar"
    with ZipFile(path) as jar:
        require(jar.testzip() is None, f"Damaged jar: {path.name}")
        mixins = json.loads(jar.read(f"{MOD_ID}.mixins.json"))
        for mixin in mixins["mixins"] + mixins["client"]:
            jar.getinfo(f"{PACKAGE}/mixin/{mixin}.class")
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
            require(int.from_bytes(bytecode[6:8], "big") == 65, f"Expected Java 21 for {name}")
        license_text = jar.read(f"META-INF/licenses/{MOD_ID}-LICENSE").decode().replace("\r\n", "\n")
        require(license_text == (ROOT / "LICENSE").read_text(encoding="utf-8"), "Incorrect license")
        for name in jar.namelist():
            if name.endswith(".json"):
                json.loads(jar.read(name))
            if name.endswith(".class"):
                require(name.startswith(PACKAGE + "/"), f"Unexpected bundled class: {name}")
            require(not name.endswith(".jar"), f"Unexpected nested jar: {name}")
    print(f"Verified {path.name}")
    return path


if __name__ == "__main__":
    jars = [verify("Fabric"), verify("NeoForge")]
    destination = ROOT / "build/release" / MC
    destination.mkdir(parents=True, exist_ok=True)
    checksums = []
    for path in jars:
        target = shutil.copyfile(path, destination / path.name)
        checksums.append(f"{hashlib.sha256(target.read_bytes()).hexdigest()}  {target.name}\n")
    (destination / "SHA256SUMS.txt").write_text("".join(checksums), encoding="ascii", newline="\n")
    print(f"Staged both jars in {destination}")
