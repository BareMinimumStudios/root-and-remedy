# Changelog

## [Unreleased]

### Added

- Craft a Mushroom Log Hive or Raised Birch Hive from a Wooden Hive. Bees fly from a recessed entrance at the back. A handle above the window opens the tap.
- Listen for the grind of the pestle, the click of a rack hook, the campfire, bubbling mixtures, valve clicks and the changing pitch as honey fills a jar. The bellows sit beside the fire.
- Click the campfire under the cauldron with coal or charcoal. Drag the bellows down to raise the heat or lift to cool. Right-drag while holding the paddle. Fuel carries over to your next batch.
- A thermometer marks the target temperature. The result panel shows grade, accuracy, earned XP and remaining doses.
- Up to three resident bees take different flights from the rear landing board.
- The paddle leaves a wake, and each bundle of herbs settles on its own hook. Watch colored streams taper into a final drop as bottles fill.
- Time your pressure and distillation cuts with a moving marker. The pestle leans as you change direction and presses down on a successful cue.
- Thin glass and shaded liquids make fill levels easier to see. Watch the distillate pass through the alembic into the receiver, or draw honey into an open jar beneath the thatched hive.
- Honey jars have tied cloth covers. Other preparations have fitted corks. All eight have flat inventory icons. Temperatures display in °C. Moving dots under rack hooks turn into checkmarks as herbs dry.
- The camera moves over each placed station, keeping the surrounding workshop in view. Select hotbar items directly and press Esc to leave. FOV Effects adjusts the zoom.
- The enlarged mortar holds ingredients inside a recessed bowl. Drag the pestle in a continuous arc to grind herbs.
- Watch herbs drop into the cauldron, follow the stirrer and sink. A stage indicator shows when to stir. Drag the paddle in full circles. Press Jump on cue while grinding or stirring to protect your score.
- The wooden hive has a thatched roof, a honey gauge and a tap that fills a jar over 4½ seconds. Copper fittings and weathered handles mark the valves.
- Brew Clear Sight at level 20 and Wayfarer’s Tonic at 25. Later unlocks include Miner’s Remedy, Highstep, Cavern Sight and Undertow.
- Check the next unlock with `/rootandremedy mastery`. Recipe guides flag delicate stages and lower scorch limits.
- Strict mode can optionally prevent players from drinking or throwing restricted potions and using selected modded consumables.
- Pick up common ingredients to unlock the five workstation recipes in the vanilla recipe book.
- Root & Remedy runs on Minecraft 1.21.1 with Fabric or NeoForge.
- Gather twelve regional herbs, grow them on farmland or keep them in pots. Most regrow after picking. Dig up ginseng to harvest its roots.
- Dry four ingredients at a time and grind flowers, leaves and roots by hand in the mortar.
- Brew tonics, salves, antidotes and oils in the cauldron. Manage the flame, stir and add each ingredient on cue. Chimes mark the timing windows. Neglecting the mixture limits its quality.
- Distill spirits and finish tinctures at the alembic. The opening and collection cuts both affect purity.
- Collect ten varieties of honey. Nearby flowers, biomes and competing wooden hives shape production.
- Coat weapons with seven oils or dip arrows in incendiary oil. Quality determines how many charges you get.
- Check progression with `/rootandremedy mastery`. Use `/rootandremedy recipes` for ingredients and timing, or browse the server's guide in EMI, JEI or REI.
- Enable partner recipes for Herbal Brews, Farmer's Delight, Mama's Herbs and Harvest and Floral Tonics and Tinctures. Brewing stand and enchantment restrictions are opt-in.
- Tune the server with Fzzy Config and datapacks. Build scripts verify both jars and stage them with SHA-256 checksums.

### Fixed

- Prepared herbs can no longer turn back into fresh plants through soil or flower pots.
- Rocking the pestle between two spots costs accuracy. Repeatedly rushing a stir or leaving a stage cold caps quality at Crude and prevents mastery XP.
- Hive surveys reuse loaded chunks. Station timers save progress without triggering comparator checks, and cauldrons keep dose and scoring data server-side.
- Strict brewing now covers the three Turtle Master potions that grant Resistance.
- A player taking over an idle cauldron now uses their own batch limit. Choosing a recipe or collecting a dose renews the reservation.
- Wildflower and Meadow Honey now work in general honey recipes and the alembic. Honey stability rounds temperature changes to the nearest tenth of a degree.
- Reconnecting no longer clears the shared medicine cooldown. Custom instant effects apply once. Incompatible dose fields now report the recipe ID on reload.
- Batch selection skips sizes that no unlocked recipe can make. Poor and Crude batches give usable doses without mastery XP.
- Recipe guides show timing tolerances. Datapacks can set different limits for scorching, missed stirs and spoilage at each stage.
