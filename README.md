# Root & Remedy

*The art of the apothecary.*

Root & Remedy is a companion to Temper & Tang about gathering herbs, preparing ingredients and brewing medicines by hand.

## Growing herbs

Look for wild herbs in newly generated terrain. Meadows have chamomile, lavender, yarrow and thyme. Try riverbanks for mint and forests for ginseng. Replant the herb itself on farmland or place it in a flower pot. Right-click a mature plant to pick it and let it grow back. Dig up ginseng to collect the root and save one to replant.

The twelve species use vanilla plant textures. Check the item name to distinguish them from ordinary flowers. Set `wildHerbs` to `false` to turn off natural patches in new chunks.

## Preparing ingredients

Right-click one of four positions along a drying rack to hang an herb. Use an empty hand to take it down when dry. Sneak to take it early. The timers advance while the rack is loaded.

Place one ingredient in a mortar. Right-click around the bowl in quarter turns. Each grade takes two strokes for flowers, three for leaves, four for reagents and five for roots. Stop at coarse, medium or fine and sneak with an empty hand to collect it. Extra strokes past fine permanently reduce accuracy. Dry first when a recipe needs both steps.

Datapacks can change these rules in `data/<namespace>/rootandremedy/ingredient/`. Higher priority wins when ingredients overlap.

## Minecraft 1.21.1

Use Java 21 and install the matching jar and its dependencies on both client and server.

| Loader | Required mods |
| --- | --- |
| Fabric | Fabric API, Fabric Language Kotlin, Fzzy Config |
| NeoForge | Kotlin for Forge, Fzzy Config |

Use `/rootandremedy mastery` to check your level and experience. Both loaders create `config/rootandremedy/config.json5`. The server's `masteryStep` controls the XP curve without resetting existing progress. Set `logStartupDetails` to `false` to silence the version message on the next launch.

## Build

Use JDK 21 and Python 3.11 or newer. The wrapper supplies Gradle.

- Windows PowerShell — `.\scripts\build.ps1 -Clean`
- Linux — `./scripts/build.sh clean`

The scripts build both loaders, check the final jars and stage them with SHA-256 checksums in `build/release/1.21.1/`. To compile without staging, run `./gradlew build`.

## Development

Import the Gradle project in IntelliJ. Cloche provides client and server runs for each loader. Each run uses its own directory under `run/`.

Keep game-independent Kotlin in `src/main/kotlin` and shared Minecraft code in `src/loaderShared/kotlin`. Use `src/1.21.1/kotlin` for version-specific APIs and `src/{fabric,neoforge}/1.21.1/kotlin` for loader entrypoints. Dependency versions live in [libraries.toml](libraries.toml).

The manual **Prepare or publish** workflow defaults to preparation only. Before publishing, match `mod_version` in `gradle.properties` to a version heading in [CHANGELOG.md](CHANGELOG.md). Storefront uploads use the repository variables `MODRINTH_ID` and `CURSEFORGE_ID` and the corresponding secrets `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN`.

[Bare Minimum License 1.1](LICENSE) · Bare Minimum Studios
