"""Translate shared 1.21.1 data and model definitions for Minecraft 26.4.1."""
import json
from pathlib import Path
import shutil

source = Path("src/main/resources")
out = Path("build/generated/resources2641")
assets = out / "assets/rootandremedy"
data = out / "data/rootandremedy"


def load(path):
    return json.loads(path.read_text(encoding="utf8"))


def save(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False) + "\n", encoding="utf8")


def modern(value, loot=False):
    if isinstance(value, list):
        return [modern(v, loot) for v in value]
    if not isinstance(value, dict):
        return value
    if not loot and set(value) == {"tag"}:
        return "#" + value["tag"]
    if not loot and set(value) == {"item"}:
        return value["item"]
    if "Name" in value:
        result = {"id": value["Name"]}
        if "Properties" in value:
            result["properties"] = value["Properties"]
        return result
    result = {}
    for key, child in value.items():
        if loot and key == "conditions":
            terms = modern(child, True)
            result["condition"] = terms[0] if len(terms) == 1 else {"type": "minecraft:all_of", "terms": terms}
        else:
            if loot:
                key = {"function": "type", "condition": "type", "functions": "modifier"}.get(key, key)
            result[key] = modern(child, loot)
    if result.get("type") == "minecraft:block_state_property":
        result["type"] = "minecraft:match_block"
        result["blocks"] = result.pop("block")
        if "properties" in result:
            result["state"] = result.pop("properties")
    return result


def model(name, tint):
    result = {"type": "minecraft:model", "model": name}
    if tint:
        result["tints"] = [{"type": "rootandremedy:liquid", "layer": i} for i in range(5)]
    return result


def generate():
    if out.exists():
        shutil.rmtree(out)
    shutil.copytree(source, out)
    mixins = out / "rootandremedy.mixins.json"
    save(mixins, dict(load(mixins), compatibilityLevel="JAVA_25"))
    for path in (data / "advancement").rglob("*.json"):
        advancement = load(path)
        for criterion in advancement.get("criteria", {}).values():
            if criterion.get("trigger") == "minecraft:recipe_unlocked":
                condition = criterion["conditions"]
                condition["recipes"] = condition.pop("recipe")
        save(path, advancement)
    for folder in ("loot_table", "recipe", "rootandremedy"):
        for path in (data / folder).rglob("*.json"):
            value = modern(load(path), folder == "loot_table")
            if folder == "rootandremedy" and isinstance(value.get("ingredient"), list):
                tag = "ingredient/" + path.stem
                save(data / "tags/item" / (tag + ".json"), {"values": value["ingredient"]})
                value["ingredient"] = "#rootandremedy:" + tag
            save(path, value)
    for path in (data / "worldgen/configured_feature").glob("*.json"):
        patch = load(path)["config"]
        nested = patch["feature"]
        state = nested["feature"]["config"]["to_place"]["state"]
        save(data / "worldgen/feature" / path.name, {"type": "minecraft:simple_block", "to_place": modern(state)})
        destination = data / "worldgen/placed_feature" / path.name
        placed = load(destination)
        offset = {"type": "minecraft:offset"}
        for axis in "xyz":
            spread = patch["y_spread" if axis == "y" else "xz_spread"]
            offset[axis] = {"type": "minecraft:trapezoid", "min": -spread, "max": spread, "plateau": 0}
        placed["placement"].extend([{"type": "minecraft:count", "count": patch["tries"]}, offset])
        placed["placement"].extend(modern(nested["placement"]))
        save(destination, placed)
        path.unlink()
    for path in (assets / "models/item").rglob("*.json"):
        definition = load(path)
        overrides = definition.pop("overrides", [])
        relative = path.relative_to(assets / "models/item")
        name = relative.with_suffix("").as_posix()
        tint = name in {"tincture", "tonic", "salve", "oil", "antidote", "infusion", "spirit", "medicinal_tea", "honey_jar"}
        base = model("rootandremedy:item/" + name, tint)
        if overrides:
            save(path, definition)
            entries = []
            for override in overrides:
                pred = override["predicate"]
                tea = "rootandremedy:filled" in pred
                threshold = pred.get("rootandremedy:filled", 0) if tea else (
                    8 * pred.get("rootandremedy:ground", 0) + pred.get("rootandremedy:dried", 0))
                entries.append({"threshold": threshold, "model": model(override["model"], tea)})
            base = {"type": "minecraft:range_dispatch", "property": "rootandremedy:preparation",
                    "fallback": base, "entries": entries}
        save(assets / "items" / relative, {"model": base})
    for path in (assets / "models/block").glob("*.json"):
        save(assets / "items/block" / path.name, {"model": model("rootandremedy:block/" + path.stem, False)})


if __name__ == "__main__":
    generate()
