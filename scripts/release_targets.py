"""Resolve the loader pair and game Java version before building or publishing."""
import json
import os
import re
import sys

# Minecraft version -> (game Java, second loader alongside Fabric)
TARGETS = {"1.20.1": (17, "forge"), "1.21.1": (21, "neoforge"), "26.4.1": (25, "neoforge")}


def resolve(minecraft, loader="all"):
    if minecraft not in TARGETS:
        raise SystemExit(f"Unsupported Minecraft target: {minecraft}")
    java, second = TARGETS[minecraft]
    if loader == "all":
        return java, ("fabric", second)
    if loader not in ("fabric", second):
        raise SystemExit(f"Minecraft {minecraft} requires fabric or {second}, got {loader}")
    return java, (loader,)


def for_minecraft(text, minecraft):
    """Keep common notes plus matching '### Minecraft <versions>' sections."""
    sections = re.split(r"(?m)(?=^### )", text)
    result = []
    for section in sections:
        if section.startswith("### Minecraft "):
            versions = re.findall(r"\b\d+\.\d+(?:\.\d+)?\b", section.splitlines()[0])
            if versions and minecraft not in versions:
                continue
        result.append(section)
    return "".join(result)


def release_tag(version, minecraft):
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?", version):
        raise SystemExit(f"Invalid release version: {version}")
    tag = f"v{version}+{minecraft}"
    if os.environ.get("GITHUB_REF_TYPE") == "tag":
        ref = os.environ.get("GITHUB_REF_NAME")
        if minecraft == "1.21.1" and ref == f"v{version}":
            return ref
        if ref != tag:
            raise SystemExit(f"Release tag must match {tag}")
    return tag


if __name__ == "__main__":
    minecraft, loader = sys.argv[1:]
    java, loaders = resolve(minecraft, loader)
    result = f"minecraft={minecraft}\njava={java}\nloaders={json.dumps(loaders)}"
    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            print(result, file=output)
    else:
        print(result)
