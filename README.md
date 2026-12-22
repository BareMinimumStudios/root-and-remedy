# Root & Remedy

*The art of the apothecary.*

Root & Remedy is a companion to Temper & Tang about gathering herbs, preparing ingredients and brewing medicines by hand.

## Finding the workstations

Pick up stone to learn the mortar and pestle recipe, string for the drying rack, a cauldron for the brewing cauldron, a copper ingot for the alembic and honeycomb for the wooden hive. All five appear in the vanilla crafting book.

Right-click a station to move into an overhead view of the placed block. A valid item in your hand goes in immediately. Select a hotbar slot by clicking it, scrolling or pressing a number key. Click the station to use that item. Press **Esc** to leave. The world keeps running while you work. Minecraft’s **FOV Effects** slider controls the entry and exit zoom.

## Growing herbs

Look for wild herbs in newly generated terrain. Meadows have chamomile, lavender, yarrow and thyme. Try riverbanks for mint and forests for ginseng. Replant a fresh herb on farmland or place it in a flower pot. Dried and ground herbs cannot be planted. Right-click a mature plant to pick it and let it grow back. Dig up ginseng to collect the root and save one to replant.

The twelve species use vanilla plant textures. Check the item name to distinguish them from ordinary flowers. Set `wildHerbs` to `false` to turn off natural patches in new chunks.

## Preparing ingredients

Right-click one of four positions along a drying rack to hang an herb. Moving dots mean the herb is drying. Hover over the hook to see its name and status. When the checkmark appears, use an empty hand to take it down. Shift-click to take it early. The timers advance while the rack is loaded.

Place one ingredient in a mortar. Hold and drag the pestle around the bowl. Each quarter circle counts as a stroke. Tap your **Jump** key (Space by default) as the marker crosses the green zone at each grade. Missing it costs 12 accuracy. Pick either direction and keep it steady. Reversing costs accuracy. Each grade takes two strokes for flowers, three for leaves, four for reagents and five for roots. Stop at coarse, medium or fine and Shift-click the bowl with an empty hand to collect it. Extra strokes past fine permanently reduce accuracy. Dry first when a recipe needs both steps.

Datapacks can change these rules in `data/<namespace>/rootandremedy/ingredient/`. Higher priority wins when ingredients overlap.

## Brewing your first tonic

Run `/rootandremedy recipes` and click a name for its ingredients and timing. Try Minor Healing first. Bring a water bucket, coal or charcoal, chamomile, an oxeye daisy and three empty bottles.

1. Fill a brewing cauldron with water. Select coal or charcoal and click the logs under the bowl. Add the chamomile to start. The first flame setting holds 50 °C.
2. Watch the bar under the recipe name. With an empty hand, hold and drag the paddle in circles. Finish one lap as the bar fills. Every second lap, press **Jump** while the marker is in the green zone. Pressing early also counts as a miss. A miss caps quality at Refined and another at Standard.
3. A chime marks the start of the timing window. When the daisy prompt says **Now**, add it. Follow the new stirring rhythm.
4. When the bottle prompt says **Now**, use a glass bottle. Fill two more from the same batch. Only the first awards XP, and the batch must reach Standard or better.

The campfire in the crafting recipe heats the built-in firebox. It holds two pieces of coal or charcoal. Each gives 80 seconds of active heating. Fuel carries over between batches. If you run out, the cauldron cools and the recipe clock keeps running. For Incendiary Oil, click the mixture with coal to use it as an ingredient.

Grab the bellows on the right. Drag down to pump air into the fire or lift the handle to cool it. Release or return to the middle before another stroke. While holding the paddle, right-drag to work the bellows and release the right button to resume stirring. Watch the thermometer against the green target mark. The settings are off, 50, 65, 80 and 95 °C. Embers cool gradually. The recipe lists the temperature change when each ingredient goes in. Start cooling early if the next stage needs lower heat, especially before adding honey.

The technique score measures the whole batch. A serious mistake can cap its grade even with a high score. Three stirs at half the target interval or faster in a single stage cap the batch at Crude. The same cap applies if the mixture stays more than 10 °C below target throughout the scored part of a stage. Watch chat for warnings about temperature, stirring and ingredient order. Shift-click with an empty hand to discard a batch.

Before adding the first ingredient, use a book to cycle unlocked recipes. An empty hand cycles available batch sizes. Levels 25, 50 and 75 unlock doubles, triples and quadruples when a loaded recipe supports them. A double batch needs two of every ingredient and more frequent stirring.

The cauldron reserves setup and bottling for 30 seconds after each action. Active batches continue while the chunk is ticking. By default a missed final prompt leaves a minute to salvage the mixture. Changing an active recipe during a datapack reload spoils that batch. Finished doses keep their properties. The shared medicine cooldown defaults to 12 seconds of server time and survives reconnects.

## Mastery milestones

Use `/rootandremedy mastery` to see the next unlock. Click a recipe name for its stages. The table shows effects at Standard quality.

| Level | Preparation | Effect | Technique |
| --- | --- | --- | --- |
| 20 | Clear Sight Antidote | Removes Blindness | Cool the mixture before adding the blue orchid. |
| 25 | Wayfarer's Tonic | Speed I for 90 seconds | Use Meadow Honey and keep stirring as the mixture cools. |
| 50 | Miner's Remedy | Removes Mining Fatigue | Grind amethyst fine, then use milk and Mountain Honey to bring the heat down. |
| 65 | Highstep Tonic | Jump Boost II for 45 seconds | Bring the mixture to 95 °C and start cooling before the honey goes in. |
| 70 | Cavern Sight Tincture | Night Vision for 5 minutes | Watch the heat when adding glow ink, then make both cuts in the alembic. |
| 95 | Undertow Tincture | Dolphin’s Grace for 60 seconds | Prepare eight additions, including a nautilus shell and Orchid Honey. Both cuts have a 0.4-second tolerance. |

The first two recipes allow double batches. The later four each yield one dose. Antidotes leave other effects intact. Timing and quality still matter when you have mastered a recipe.

## Distilling tinctures

At level 15, put a honey bottle or honey jar in the alembic. Open the valve with an empty hand when the first marker reaches green. Watch the receiver fill and use a glass bottle when the second marker reaches green. Both actions affect purity. Use the spirit in a tincture recipe, then run the unfinished infusion through the alembic. Tinctures earn XP on collection. Missing either cut can spoil the dose.

Salves come straight from the cauldron. Hold use to apply them. Antidotes only consume a dose when they remove their target effect.

## Coating a weapon

Put the weapon in your off hand and use the oil in your main hand. Only one coating fits. A successful melee hit spends one charge. A sweep can trigger the coating once per server tick. Consecrated and insecticidal oils only spend charges against susceptible creatures. Equivalent vanilla enchantments take precedence. Pack authors can extend `rootandremedy:coatable` for other weapons.

For incendiary arrows, hold plain arrows in your off hand and use the arrow coating. Each dipped arrow carries one charge. A piercing shot can ignite one target. Tipped ammunition keeps Infinity from supplying extra charges.

## Keeping a hive

The Wooden Hive has a straw hood and a spruce trunk. Combine it with a red mushroom for a Mushroom Log Hive or a birch log for a Raised Birch Hive. Both recipes unlock when you pick up a Wooden Hive. All three styles share the same production rules and compete for the same flowers.

A hive needs four flowers by default. Plant a patch close to the hive to outweigh other blooms. Mature herbs count until picked. A dominant flower usually needs 60% of the weighted total. Mixed patches produce Wildflower Honey or a regional variety.

When the hive surveys enough flowers, one to three bees settle in. The number depends on flower abundance and competition from nearby hives. Keep the rear landing board clear to see flights. Each resident flies its own route and rests between trips. They stay inside at night and in rain. If six consecutive surveys find too few flowers, one bee leaves. The hive tracks these bees internally, so you do not need to bring vanilla bees or manage a colony.

The hive checks loaded flowers when a cycle starts and remembers the result. Extra flowers can shorten the cycle and neighboring hives slow it down. Time advances while the hive ticks, including nights and rain. Leaving the area or stopping the server pauses production.

Place a glass bottle at the hive. When the gauge fills, use an empty hand to turn the handle above the window. Watch the level rise for 4½ seconds, then take the jar. Sneak with an empty hand to retrieve an empty bottle.

Any honey jar can replace a honey bottle in a general honey step. A recipe that names a variety still requires that exact honey. The honey softens the temperature change as it goes in.

Adjust `hiveRadius`, `minimumFlowers` and `honeySpeed` in the server config. Datapacks define honey in `data/<namespace>/rootandremedy/honey/` and preparations in `data/<namespace>/rootandremedy/brew/`. The included recipes and mastery curve are provisional.

See the [datapack guide](docs/datapacks.md) for the ingredient rules, brewing stages, output settings and honey definitions.

## Finding preparations

EMI, JEI and REI are optional. Open an item's information page for the server's recipe, stage timing and distillation cuts. Previews show Standard quality for comparison. The server still scores your actual batch. If a viewer caches the previous list after a datapack reload, reconnect or use `/rootandremedy recipes` for the current list.

## Compatibility

The cauldron and alembic valve handles use Create’s `create:block/pipes_connected` texture when the client has it in the block atlas. Otherwise they use vanilla copper. Create is optional and its textures stay in the player’s resource packs.

Choose `brewingMode` in the server config and restart.

| Mode | Behavior |
| --- | --- |
| `STANDALONE` | The mortar, rack and cauldron accept Minecraft and Root & Remedy ingredients. |
| `COEXISTENCE` | The default. Shared herb and weapon tags work alongside other mods. |
| `INTEGRATED` | Also enables recipes for installed partners. Dry Herbal Brews green tea on the rack or brew Root & Remedy lavender in their kettle. |
| `STRICT` | Also blocks brewing stand outputs in `rootandremedy:restricted_potions`. By default existing potions, loot, trades, beacons, conduits and other mods’ own machines remain available. |

Integrated recipes include Greenleaf Tonic with Herbal Brews, Garden Antidote with Farmer's Delight, Ginger Antidote with Mama's Herbs and Harvest and Heather Antidote with Floral Tonics and Tinctures. Each recipe declares a `requires_item` so missing partners are skipped.

For a stricter server, also enable `restrictConsumption`. In Strict mode this prevents players from drinking or throwing restricted potions, including those acquired through trades and loot. Pack authors can list additional items in `rootandremedy:restricted_consumables`. This tag starts empty. The setting leaves inventories, dispensers, tipped arrows, beacon effects and other delivery methods intact.

Enable `restrictEnchantments` separately to remove Smite, Bane of Arthropods, Fire Aspect and Flame from random enchantment rolls. Edit `rootandremedy:restricted_enchantments` to change the list. Existing gear keeps its enchantments.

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
