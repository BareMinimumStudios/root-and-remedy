# Apothecary datapacks

For Minecraft 1.21.1, use a data pack with pack format 48. Keep the directory names singular. A file at `data/village/rootandremedy/brew/hearth.json` has the ID `village:hearth`. Override an existing file by using its original namespace and path.

Start with a [working recipe](../src/main/resources/data/rootandremedy/rootandremedy/brew/minor_healing.json). Reload the pack, then check `/rootandremedy recipes village:hearth`. A new recipe needs no artwork. Give it a translated name with the resource pack key `brew.village.hearth`.

## Shared materials and containers

Each herb exposes its harvest under `c:crops/<plant>`. The `c:herbs/<plant>` tags accept matching common and legacy Forge crops. Use the [local ingredient tags](../src/main/resources/data/rootandremedy/tags/item) to narrow substitutions for a specific material. Recipe unlocks use the same materials as crafting. A shared ingredient must still meet any drying, grinding, quality or variety requirements.

| Station input | Common item tag | Local item tag | Server setting for substitutions |
| --- | --- | --- | --- |
| Water | `c:buckets/water` | `rootandremedy:water_buckets` | `waterBuckets` |
| Milk | `c:buckets/milk` | `rootandremedy:milk_buckets` | `milkBuckets` |
| Bottled honey | `c:drinks/honey`, `c:bottles/honey` | `rootandremedy:honey_bottles` | `honeyBottles` |

For example, add `{"replace":false,"values":["example:water_can"]}` to `data/c/tags/item/buckets/water.json`. Use `tags/items` on 1.20.1. One container must hold one bucket. A full bucket supplies three kettle servings. Keep partial tanks and containers holding creatures out of these tags.

The station uses the item's crafting remainder. If the item has none, set `"emptyContainers": {"example:water_can": "example:empty_can"}` in `config/rootandremedy/config.json5`. The mapping names a single empty item. It does not register a filled item or transfer custom data. Unknown, circular and ambiguous water/milk mappings are rejected. Add unsafe items to `rootandremedy:unsafe_buckets` or exclude an ingredient at stations with `rootandremedy:excluded_ingredients`.

All three settings default to true. `woodenPails` controls Temper & Tang support separately within the water and milk settings. Pail wear takes precedence over empty item overrides. External station inputs also respect `sharedIngredients` and the brewing mode. Crafting substitutions follow datapack tags independently. Use `containerHints` and `showFillingContainers` to adjust the tooltips and pouring visuals.

## Preparation rules

Keep `sharedIngredients` on to share raw materials. The following server options default to `false`. Each enables only the named substitution. Changing a switch does not add items to a tag or waive mastery, preparation grade, honey variety, timing or batch costs.

| Option | Default requirement | Additional inputs when enabled |
| --- | --- | --- |
| `sharedCrushedSeeds` | Crushed seeds or crushed sunflower from the mortar | Members of `rootandremedy:crushed_oilseeds` |
| `sharedBaseOils` | Root & Remedy pressed oil | Members of `rootandremedy:base_oils`, including Rustic Delight cooking oil |
| `sharedBeeswax` | Root & Remedy beeswax | Members of `rootandremedy:beeswax` |
| `sharedPreparedTea` | Rack-processed green, oolong or black leaves | Pre-dried leaves in the corresponding tea tags, including Herbal Brews |
| `sharedGoldenBeans` | Root & Remedy golden beans or the explicitly selected golden bean provider | Other members of `rootandremedy:golden_coffee_beans` |
| `sharedRareReagents` | Vanilla nether stars and netherite scrap | Substitutes in `rootandremedy:nether_stars` and `rootandremedy:netherite_scraps` |

For example, enabling `sharedBeeswax` lets you use another mod's tagged wax in a salve. You still need pressed oil. The normal provider, compatibility and exclusion settings also apply. Reopen the recipe book after changing settings. If an idle kettle contains an ingredient that no longer matches, sneak and use it with an empty hand to recover the ingredients.

These checks apply to the recipe inputs above. Use the corresponding tag directly in custom recipes to inherit its rule. A pack that replaces the recipe, gives out the finished Root & Remedy item or places a cheap ingredient in a raw crop tag can still change progression. Review those entries when assembling a pack.

## Ingredient preparation

Files in [ingredient](../src/main/resources/data/rootandremedy/rootandremedy/ingredient) match an item, tag or array of alternatives in `ingredient`. The rule with the highest `priority` wins. Equal priorities use resource ID order. The winning rule provides both fields.

| Field | Meaning |
| --- | --- |
| `dry_ticks` | Loaded rack ticks, from 1 to 72000. Omit or use 0 to prevent drying. |
| `strokes_per_stage` | From 2 to 12. Omit or use 0 to prevent grinding. Fine takes three times this number of strokes. |

The rack and mortar remember the selected rule once processing starts. Dry before grinding. A finished grind cannot go back through either station.

Each tea stage uses the winning `dry_ticks` when that stage starts. The default `tea_leaf` rule handles fresh leaves and dried leaves of the same item. The `tea` rule handles oolong and Herbal Brews dried green tea. Both rules default to 900 ticks. Black tea ends the sequence. A zero duration stops the rack at the current leaf.

## Kettle recipes

Use [tea](../src/main/resources/data/rootandremedy/rootandremedy/tea) for drinks. Each file specifies a `base` ingredient, an integer RGB `color`, `heat` in Celsius (60–95) and `ticks` at temperature (40–600). Set `dried` to true to require drying. The default `grind` of −1 requires a whole ingredient. Use 0, 1 or 2 for coarse, medium or fine. Recipe IDs break ties in ascending order. Use the translation key `tea.namespace.path`.

Kettle recipes have no effects. For a [medicinal tea](../src/main/resources/data/rootandremedy/rootandremedy/brew/hearth_tea.json), use a cauldron recipe with at least 40 mastery, 60 difficulty and four additions. The first addition must include a `tea` recipe ID and match a filled cup. Include a ground ingredient and a named honey. Limit all timing windows to 12 ticks, require at least 80 for Refined and specify a positive duration and a single serving. Lower grades cannot grant an effect.

## Brewing

Use [brew](../src/main/resources/data/rootandremedy/rootandremedy/brew) for ordered preparations. The server checks the recipe at each addition. A changed or missing recipe spoils an active mixture. Finish valuable batches before reloading a pack. Sealed medicines carry their dose with them. An unfinished infusion must still match the recipe revision at the alembic.

| Field | Meaning |
| --- | --- |
| `kind` | `tonic`, `tincture`, `salve`, `antidote`, `medicinal_tea` or `oil` |
| `mastery`, `difficulty` | Minimum level and XP difficulty, both 1–100 |
| `color` | Decimal RGB value from 0 to 16777215 |
| `yield`, `max_batch` | Doses per batch and max batch multiplier, each 1–4. The multiplier defaults to 1. |
| `effect` | Registered effect ID. An antidote removes this effect. For oils see below. |
| `duration`, `amplifier` | Standard duration in ticks up to 72000 and zero-based amplifier from 0 to 4 |
| `healing` | Health points before the capped quality multiplier, up to 20. Use with `minecraft:instant_health`. |
| `charges` | Standard oil charges, 1–512. Oil effect duration stays fixed. |
| `secondary` | Optional second timed effect for tinctures at mastery 75 or higher. It must differ from the primary effect. Base duration must be 1–1200 ticks. The secondary effect runs at level I for half the scaled duration. |
| `cuts` | Three tick values for opening, collection and tolerance. Required for tinctures. Distilled recipes must yield a single dose. |
| `requires_item` | Load only in integrated or strict mode when this item is registered. |
| `weights` | Five relative weights for preparation, heat, stirring, additions and finishing. Default `[25,25,20,20,10]`. |
| `thresholds` | Six ascending minimum percentages for Poor through Masterwork. Default `[25,45,60,80,92,99]`. |

With `qualityMedicine` enabled, the default maximum level is the recipe amplifier plus two, capped at V. Set `medicineStrength` by recipe path (for example `fleetfoot`) to override the maximum. With `qualityOils` enabled, set `oilStrength` by effect path (for example `poison`). Both maps take levels I through V as numbers 1 through 5. Masterwork reaches the cap, Superior is one level lower, Refined two lower, and earlier grades give level I. Effects never drop below I. Binary effects scale through duration. Disable the relevant switch to use recipe amplifiers. Changes to brewing settings do not rewrite stored doses.

Use only `healing` for Instant Health. Other instant effects fire once with the quality multiplier applied to their potency. Omit `duration` and `healing` for these and for antidotes. Antidotes can only target lasting effects. Timed doses need a positive duration.

Each of the 1–12 entries in `additions` begins a stage. Match the first ingredient to start. At the end of each stage add the next ingredient, or use a bottle for the last one.

- `ingredient` uses the same item or tag syntax as preparation rules.
- `dried` defaults to false. `grind` is −1 for unground, 0 for coarse, 1 for medium and 2 for fine.
- `honey` requires a specific variety. Pair it with `rootandremedy:honey_jar`.
- In `step`, choose a `temperature` between 20 and 95. The firebox settles at 20 when off or out of fuel. The four burning settings target 50, 65, 80 or 95. `reaction` shifts heat by up to 20 degrees on addition.
- Set `ticks` from 100 to 2400, `window` from 6 to 60 either side of the target, and `stir_interval` from 12 to 100. A second is 20 server ticks. Larger batches shorten the interval and narrow the window.

Each `step` also accepts three optional failure limits.

| Field | Default | Behavior |
| --- | --- | --- |
| `scorch_margin` | 18 | Degrees above target at which scorching caps the grade at Crude, including on addition. Range 1–75. |
| `missed_stirs` | 2 | Unattended intervals before the Crude cap, with ten extra ticks for latency. Range 1–8. |
| `spoil_ticks` | 1200 | Ticks after the target time before the mixture is discarded. Range 60–1200. |

For a tincture, the first cut must be within 60–1200 ticks. The second must be at least 60 ticks later and no later than 2400 ticks. Tolerance is 6–30 ticks. See [Nightwatch](../src/main/resources/data/rootandremedy/rootandremedy/brew/nightwatch.json).

## Oil settings

Use a positive duration even for damage bonuses. For effects in the table, use the full namespace in recipes and just the effect name in configuration.

| Target | Effects |
| --- | --- |
| Weapons and arrows | minecraft:poison, minecraft:weakness, minecraft:slowness, minecraft:wither, rootandremedy:frostbite, rootandremedy:corrosive, rootandremedy:hemorrhagic |
| Weapons | rootandremedy:consecrated, rootandremedy:insecticidal, rootandremedy:incendiary, rootandremedy:honing, rootandremedy:preservative, rootandremedy:brine, rootandremedy:repellent, rootandremedy:silverleaf, rootandremedy:repulsion, rootandremedy:stormcaller, rootandremedy:sundering, rootandremedy:rejuvenating, rootandremedy:fortune |
| Arrows | rootandremedy:incendiary_arrow, rootandremedy:reinforced_arrow, rootandremedy:penetrating_arrow, rootandremedy:concussive, rootandremedy:echo |
| Tridents only | rootandremedy:returning, rootandremedy:torrent |
| Maces only | rootandremedy:gravity |

Add modded weapons to `rootandremedy:coatable`. The `rootandremedy:uncoatable` tag takes priority. Special coatings still require the corresponding vanilla mace or trident.

- `oilCharges` and `oilDuration` apply percentages to newly bottled oils.
- `oilInterval` controls the minimum ticks between melee triggers. Turn off `oilPvp` to restrict effects against players.
- `oilBonusQuarterHearts` controls bonus damage per level for Consecrated and Insecticidal.

Use `enabledOils` to turn individual effects off. Reload recipes after changing availability. In `arrowDuration`, 0 disables dipping and 100 keeps the full duration. Newly dipped shared oils default to 50%. `oilDamage` sets per-level damage in quarter hearts for Honing, Brine, Silverleaf and Reinforced arrows. Tune preservationChance, oilPiercing, frostRate, bleedInterval and retreatSpeed separately. Each level of Corrosive removes two armor points. Adjust `oilStrength` for the maximum level. Edit the rootandremedy:supernatural and rootandremedy:repelled entity type tags to change Silverleaf and Repellent targets.

## Honey

A [honey definition](../src/main/resources/data/rootandremedy/rootandremedy/honey) needs a base time in `ticks` and decimal RGB `color`. Set `flowers` to a block tag ID and optionally `biome` to a biome tag ID, without a leading #. Use a biome by itself for a regional fallback. Keep the `rootandremedy:wildflower` definition as the final fallback. Localize `village:heather` as `honey.village.heather`.

The default `dominance` is 60 percent of the distance-weighted total. The strongest qualifying flower variety wins. The optional `stability` field reduces the temperature shock when the honey enters the cauldron, from 0 to 15 percent. Existing cycles keep their identity, color and timer.

## Strict mode

Strict mode blocks all vanilla brewing by default. Set `blockVanillaBrewing` to false for tag-only restrictions. Edit the potion tag at `data/rootandremedy/tags/potion/restricted_potions.json` to control blocked brewing stand outputs. The same list covers direct use of drinkable, splash and lingering potions if `restrictConsumption` is enabled. Use `rootandremedy:restricted_effects` to match effects regardless of the base potion. Plain water bottles remain usable with the default tags.

For other consumables, add an item tag at `data/rootandremedy/tags/item/restricted_consumables.json`. This example blocks direct use of Herbal Brews coffee if installed. It applies to every stack of that item, so avoid listing shared containers unless every variant should be restricted.

```json
{
  "replace": false,
  "values": [
    { "id": "herbalbrews:coffee", "required": false }
  ]
}
```

These checks leave loot tables, trades, crafting, blocks, arrows and automation unchanged. They only run for ordinary item use in Strict mode with the separate option enabled.
