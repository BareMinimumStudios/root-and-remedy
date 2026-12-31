# Changelog

All notable changes are recorded here using [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.1.5] - 2026-12-31

### Added

- Fill kettles and cauldrons with water pails from Temper & Tang. Use milk pails for milk coffee or Miner's Remedy. A wooden pail lasts five pours across both mods.
- Use compatible water buckets, milk buckets and bottled honey from other mods. Pack makers can set the empty item for containers that lack a crafting remainder.
- Check container uses in tooltips and see the container you poured from at the station. Both features have their own settings.

### Changed

- Raw ingredients stay interchangeable. By default, cooking oils, prepared seeds, beeswax and pre-dried tea from other mods cannot skip the preparation steps. Pack makers can enable each group separately.
- Golden bean substitutions follow the selected provider. Nether stars and netherite scrap require the vanilla items by default.
- Crafting recipes and unlocks accept common materials. Shared tags also cover herbs, mortar ingredients, cauldron fuels, brewing ingredients and kettle extras.
- All 22 crops have individual common crop tags. Specific roasts, preparation grades and honey varieties still matter.

### Fixed

- The recipe book filters substitutions using the same rules as the station. The kettle checks every serving again before heating, including after a pack reload.
- A spirit bottle must contain a valid spirit batch. An item tagged as both honey and water or milk is rejected.
- A three-cup batch of milk coffee returns each empty container separately, including mixed pails and buckets. The kettle waits for inventory space before it starts.
- A container with no safe empty item is rejected. A pail on its last use breaks instead of returning a fresh bucket.

## [1.1.4] - 2026-12-29

### Added

- Station prompts have rounded green edges. Press H for help with the current task. The mortar shows progress to the next grind, and brewing mistakes explain what limited the batch.
- Hover a station for placement requirements. Check what a medicine does or how to apply an oil before holding Shift for recipe details.
- Check water, fuel and bottle counts in the recipe book. Hover a prepared ingredient to see the drying and grinding steps.
- Special kettle infusions explain when mastery or a late lift prevented an effect.
- With Jade installed, look at a station to see progress and whether you can use it. Check individual drying times, free hooks, bee counts and honey levels.
- Hover a recipe to see your mastery, which ingredients you still need for the batch and what to bring for collection.

### Fixed

- Opening help at a cauldron no longer covers the fuel prompt. Station instructions, timers and gauges leave room for the inventory and controls at larger GUI scales.
- If you have no room for a pickup, the station keeps it. You can still fill your last bottle or add to a matching stack.
- The alembic and recipe book now agree on the mastery needed to distill honey into spirit. The default is level 15.
- Switching Minecraft targets between local builds no longer mixes different Kotlin versions.
- Nearby players can see the pestle, stirring paddle, bellows and kettle move while you work. The vessel under the spout follows the brewer’s selection.
- Players now stand on the working side of each station and reach toward the tool or hook in use.
- The drying rack opens from the front in all four directions. Hovering, clicking and dragging now follow the same hook from the tie down the stem.
- Reopening an active alembic or cauldron restores your timing prompts without making a cut or adding an ingredient. Reopening a roasting kettle leaves the beans in place.
- Opening a filled cauldron empty-handed keeps the selected batch size. Leaving releases the bellows and ends the current stirring stroke. After an idle cauldron’s reservation expires, the next brewer can fuel it without changing the recipe.
- Breaking a station closes its controls before the contents drop. Replacing it immediately starts a fresh session, including when you break the top of a hive or the alembic receiver.
- Leaving during a station update no longer interrupts the update for other players watching or working nearby.
- A second player cannot take over a reserved station. Other players can still use free hooks on the same drying rack.
- When two players open an empty station together, the first successful reservation keeps the controls. Leaving a kettle closes the idle lid even if a second player is still being turned away.
- Each player grinds their own strokes. Leaving clears unfinished hand movements without losing completed turns. Taking a dose from a multi-bottle cauldron renews the reservation for the remaining doses.
- A delayed drying rack click can no longer hang a new herb by mistake or take a replacement from the same hook.
- Releasing a different mouse button no longer ends a kettle pour. Station book reminders reset when joining a new session.
- Switching slots and fueling immediately now uses the selected fuel on the server.
- Placed coffee cups give off wisps above the liquid, including in pairs and three-piece sets. Disable these with `stationFeedback`.

### Minecraft 1.20.1

- Minecraft 1.20.1 can close cleanly after creating the config for a new installation.

## [1.1.3] - 2026-12-28

### Added

- Added Minecraft 1.20.1 builds for Fabric and Forge. Gravity Oil works on axes on this version. Use blaze rods for Gravity and phantom membranes for Concussive and Repulsion.
- Distill Netherwort, Luminous and Mineral tinctures from bottled water at mastery 1. They are effect-free crafting ingredients.
- Develop Exposure colour film with all three tinctures on 1.20.1 and 1.21.1. Create Item Drains can supply the existing developing line.
- Compact apothecary tooltips. Hold Shift for herb habitats, preparation, recipe ingredients, oil compatibility and infusion timing.
- Recipe previews compare the first effective grade with Masterwork using the server's recipes. Hover the book footer to see the next unlock.
- Optional maker signatures on new cauldron and alembic batches. Off by default so identical batches still stack across players.
- Hive estimates account for residents and available flowers. The flight lane and flower supply take priority when production stops.

### Changed

- Set the shared medicine cooldown in seconds with `medicineCooldownSeconds`. The default is 12 seconds. Existing tick values convert automatically and zero disables it.
- Station books open automatically on the first visit to each station type per session. Press R to reopen. The drying rack keeps its existing behavior.
- Click a recipe to preview it. Use Pin to save or remove a bookmark and Select or Enter to choose a brew at a filled cauldron. The spyglass also finds recipes by ingredient.
- Pressure feedback distinguishes early aim, late arrivals, missing the mark and letting go too soon. The mortar flags reversals and abrupt jumps. The cauldron calls out rushed and late laps.
- Server owners can control tooltip detail, signatures, station guidance, previews and feedback separately.

### Fixed

- Restored the recipe information used to show garnishes and pouring animations when serving tea on Minecraft 26.4.1.
- Corrected the floating book’s camera alignment on Minecraft 1.20.1 so its pages render in front of the player and respond to clicks.
- Moving across icons no longer switches the page you are reading. The cauldron checkmark follows the server’s selection before the first ingredient goes in.
- Oil application now distinguishes disabled oils, excluded or already coated equipment, incompatible weapons, unsupported arrows and enchantment conflicts.
- Coffee shows when caffeine is disabled. Dried herbs explain their role in recipes instead of suggesting a strength bonus.

## [1.1.2] - 2026-12-27

### Added

- Chamomile with dried lavender, green tea with dried mint and black tea with dried ginger can give brief effects with honey, enough mastery and a well-timed lift. The kettle book lists the requirements. Servers can tune levels, timing and durations.
- Each medicinal kettle infusion has its own page. Ingredients already in the kettle count toward the supplies needed for each serving.
- The kettle warns about unsuitable herbs, sugar in place of honey and missed effect windows. Toggle these hints with `infusionHints`.
- The cauldron shows the maximum grade after a permanent penalty. Configure it with `showQualityLimit` independently of `showCondition`.

### Changed

- Stir ordinary brews at your own pace. The book previews slow folds, bursts and skimming. The cauldron shows current stability and allows recovery after a missed skim.
- Practice adds timing leeway on familiar recipes. New settings control stirring, skimming, mortar presses, cooling recovery and feedback.
- Coarse grinds no longer need a pressure hold by default. Later presses can recover lost accuracy.
- Ordinary kettles use steam and sound without a timing bar by default. Infusion timing remains visible. Hives signal a full batch and active colonies sound busier.
- Each brewing recipe has its own sequence of heat, stirring and timing. Set the heat before stirring. Simple preparations skip skimming, while advanced oils and medicines demand closer attention.
- Condensation reflects cooling, roast sounds deepen and hives warn when flowers cannot support their bees.

### Fixed

- The rest prompt now follows the same clock as stirring during a skim. Pumping the bellows no longer restarts a completed pause. Long configured rests no longer cap delicate batches before a stir is due.
- Stirring instructions change with each step, including when a hot mixture cools enough to stop needing bursts.
- Time spent letting a thick or volatile mixture settle no longer counts against the next stir.
- Full batches of pressed oil and beeswax can reach temperature in time. Cooling steps allow time to lower the fire without instantly scorching a correctly heated batch.
- Kettles show heating, steeping and when to lift the lid. Removing the heat after the whistle no longer freezes the timer.
- Taking herbs out before completing the first grind no longer produces coarse ground herbs.
- Removed the white selection underline on the drying rack. The animated dots and ready checkmarks are unchanged.
- Station prompts now point to the working surface, lid, valve or bellows. The cauldron shows the next item over the bowl and highlights a matching stack.
- The cauldron names the next item above the bowl and gives separate preparation and action cues. Stirring pauses for the handoff. Adjusting the fire can recover up to one second of stirring time per stage.
- Keyboard stirring follows the recipe and batch size. Lap feedback explains pace, and a skim no longer competes with the next ingredient or bottling window. Holds tolerate a skipped tick but still require three separate samples.
- The mortar counts quarter turns from the path of the pestle. Continuing past Fine no longer ruins accuracy. The last completed grade stays available while you work toward the next.
- Mortar and cauldron rings follow the bowl surface. Holds resolve even if you release the mouse. The cauldron pauses the stir countdown during skimming, and the alembic distinguishes early, on-time and late clicks.
- Drying racks face the player, including their hooks, herbs and hitboxes. Placed remedies face the player too. Kettles now support rotation and mirroring.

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
