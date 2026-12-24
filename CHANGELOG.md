# Changelog

All notable changes are recorded here using [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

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
