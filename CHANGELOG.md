# Changelog

All notable changes are recorded here using [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.1.1] - 2026-12-25

### Fixed

- Wild herbs now check the soil before terrain lighting finishes. Planted herbs still need light to grow.
- Wild herbs recheck their footing after nearby terrain features finish placing blocks.
- Restored wild herbs on grass in Minecraft 26.4.1, where grass blocks no longer belong to the dirt tag.

### Changed

- All 22 plants now recognize additional habitats through biome tags. Explore newly generated terrain to find them in compatible modded biomes.

## [1.1.0] - 2026-12-25

### Added

- Brew 20 new oils and coatings, bringing the total to 28. The tooltip shows each oil’s level and remaining charges.
- Dip regular arrows in Concussive Oil for knockback or Echo Oil for two extra spectral shots. Reinforced arrows hit harder and Penetrating arrows pass through targets.
- Use Returning or Torrent on a trident and Gravity on a mace. Melee weapons also gain Repulsion, Stormcaller, Sundering, Rejuvenating and Fortune.
- Brew Honing, Preservative, Brine, Silverleaf, Frostbite, Corrosive, Hemorrhagic and Repellent oils. Venom, Numbing, Debilitating, Withering, Frostbite, Corrosive and Hemorrhagic work on both weapons and arrows.
- Tune individual oil availability, strength caps, arrow duration, damage, piercing, durability protection and ailment timing.

### Changed

- **Vanilla brewing is completely disabled by default on new installations.** Water bottles still work. Existing servers keep their selected mode. For the new defaults, set `brewingMode` to `STRICT` and `blockVanillaBrewing` to `true`, then restart.
- Mastery unlocks recipes. Preparation, heat control, stirring, timing and finishing determine batch quality. Masterwork reaches the highest configured level for medicines and oils with multiple strength levels.
- Stations show every occupied inventory slot. Click a stack to equip it, drag it to the station or open the full grid with the inventory key or chest button.
- Recipe pages explain how to dry and grind each ingredient and when to use bottles or other collection tools. Hive pages name the flowers and biomes available in your pack.
- The mortar and cauldron show the tool tip, how turns count and how long to hold a pressure target. The cauldron now uses Temper & Tang’s updated bellows.
- Glassware has thinner edges in hand and richer liquid shading in the inventory and at stations.

### Fixed

#### Recipe book

- The forward arrow now advances from page one. Both arrows follow the visible page controls when you move the book.
- Prevented the outgoing page from changing your recipe selection during a turn. Clicking between recipe tiles no longer selects a recipe.
- Reduced clipping against nearby walls and stopped icons from showing through the back of a turning page.
- Each station now shows its own recipes. Hives show honey varieties and the alembic shows distillation steps instead of the entire brewing list.
- Kettle icons now match the ingredient named in the recipe, including compatible substitutes.
- Cauldron pages now show ingredient quantities and stirring times for the selected batch size.

#### Stations and controls

- Holding a pressure target no longer counts as extra stirring or grinding. Moving into the target and resuming a turn no longer adds a stray stroke.
- Enter on the drying rack now follows the highlighted hook. With one occupied hook and no manual selection, it picks that hook instead of defaulting to the leftmost slot.
- You can change the cauldron batch size, operate the hive tap or alembic valve and collect roasted beans without finding an empty hotbar slot.
- Adjusted the cauldron camera when raised terrain obstructs the bellows. The normal working angle stays in place on clear ground.
- Reduced the mortar and pestle inventory preview so it fits inside its slot.
- Fixed untranslated station and drinkware names on Minecraft 26.4.1.

#### Brewing and combat

- Dipping a small stack of arrows no longer empties the entire oil bottle. Each arrow uses one charge, other bottles in the stack stay full and the empty bottle returns after the last charge.
- Matching enchantments now take precedence over the corresponding new coatings. A disabled coating no longer prevents applying an enabled replacement.
- Closed gaps in Strict mode that allowed unlisted vanilla potions, brewing bases and splash conversions through the brewing stand.

## [1.0.0] - 2026-12-23

### Added

- Minecraft 26.4.1 builds for Fabric and NeoForge with Java 25.

### Changed

- First stable release for Minecraft 1.21.1 on Fabric and NeoForge. Your recipes, mastery and station controls carry over from 0.1.0-alpha.2.
- Install [Diegesis](https://modrinth.com/mod/diegesis-api) 1.0.0-beta.29 for 1.21.1 or 1.0.0-beta.30 for 26.4.1 on both the client and server.

### Fixed

- Fixed a 26.4.1 crash when rendering workstations and glassware.
- Restored the recipe book arrows, check mark and page controls, plus temperature symbols and ellipses in station hints.

### Removed

- Two unused potion and jar textures.

## [0.1.0-alpha.2] - 2026-12-23

**Minecraft 1.21.1 · Fabric and NeoForge**

Install [Diegesis](https://modrinth.com/mod/diegesis-api) 1.0.0-beta.29 for your loader on both the client and server before updating. Keep your existing dependencies and replace the previous Root & Remedy jar. Back up your world before upgrading.

- Diegesis now handles workstation sessions, camera transitions and tool actions at the mortar, drying rack, cauldron, alembic, both kettles and all three hives.
- The floating recipe book, hotbar controls and station minigames remain part of Root & Remedy.
- Existing station contents, recipes and mastery use the same save format. Placed cups, pitchers and remedies keep their direct interactions.

## [0.1.0-alpha.1] - 2026-12-23

**Root & Remedy for Minecraft 1.21.1 · Fabric and NeoForge**

Grow a garden, dry your first harvest and brew at the workbench. Press **R** at a station to open the floating recipe book. It shows what you have, what you’re missing and which recipes you’ll unlock next. Drag ingredients straight from your hotbar to get started.

### From the garden to the table

- Grow 22 crops with distinct habitats, growth stages and processing times. Take cuttings from tea plants and pulp coffee cherries for beans.
- Hang up to four ingredients on a drying rack. Pick tea leaves early for green tea, wait for copper edges for oolong or let them darken for black tea. Grind herbs with the pestle and watch their texture change.
- Brew over a campfire, fire, magma block or compatible stove. One water bottle makes one serving. A bucket makes three and needs three times the ingredients. Everyday teas have no status effects. Medicinal blends need extra ingredients and mastery.
- Roast beans in a dry kettle. Light, medium and dark roasts trade mining speed against duration. Milk and sugar preserve the roast.
- Serve hibiscus, rooibos and berry blends from a pitcher. Carry up to three servings in a stoneware teapot or place three matching drinks together to complete a table setting.

### At the apothecary

- Choose a recipe at the filled cauldron, work the bellows and stir with the mouse. Manage cooling and time your cuts at the alembic to finish tinctures.
- Press oil from crushed seeds and recover wax from honeycomb for salves. Apply weapon oils from your inventory and get the empty bottle back.
- Check your next unlock with `/rootandremedy mastery`. Preview locked recipes without losing your bookmark. Place up to three remedies together on a counter.
- Leave room for the two-block-wide alembic and support the cauldron underneath and one block forward.

### In the apiary

- Choose a wooden, mushroom log or raised birch hive. Leave two blocks of height and an open flight path behind it. Plant nearby flowers and attract real bees, raise a new colony or guide a bee over with a flower.
- Collect ten varieties of honey. Watch the window fill as the colony grows. Hives hold six bees by default, and smaller colonies produce honey more slowly.

### Fixes since preview builds

- Repeated portions of the same leaf keep their tea identity. Partially filled batches can be topped up after reloading.
- Prepared herbs can no longer be replanted as fresh crops. Repeating tiny pestle movements costs accuracy.
- Brewing reservations survive saves. A new brewer uses their own batch limits, and reconnecting preserves the medicine cooldown.
- Strict brewing covers Turtle Master variants. Hive surveys reuse loaded chunks, and station timers retain progress across saves.

### Installation and pack settings

Install the matching jar on the client and server with Java 21.

- **Fabric** requires Fabric API, Fabric Language Kotlin and Fzzy Config.
- **NeoForge** requires Kotlin for Forge and Fzzy Config.

Back up preview worlds before updating. Existing roasted beans count as medium roast. Use the kettle for new roasts.

Server owners can tune mastery, brewing restrictions, combat, crop growth, bee size and hive capacity (3–20) in `config/rootandremedy/config.json5`. Root & Remedy beans take priority by default. Datapacks can define brews and honey varieties. Balance values may change during alpha.
