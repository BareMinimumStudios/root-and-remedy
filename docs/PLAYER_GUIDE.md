# Root & Remedy player guide

[Overview](../README.md) · [First tonic](#brewing-your-first-tonic) · [Tea and coffee](#making-tea-and-coffee) · [Bee care](#keeping-a-hive) · [Weapon oils](#coating-a-weapon) · [Arrow counts](#how-many-arrows-can-i-coat) · [Installation](#minecraft-1211-and-2641)

**Vanilla brewing is completely disabled by default.** You can still fill water bottles. Use a kettle for drinks, a brewing cauldron for remedies and oils, and an alembic to finish tinctures. If your brewing stand still works after updating, check the server’s [brewing mode](#brewing-settings).

## Reading tooltips

Hold **Shift** over herbs for habitat examples and preparation tips. Check a plain tea the same way to see which infusion you can make, its effect, the mastery it takes and when to lift the lid. Check a remedy for its ingredients and cooldown, or an oil for compatible gear and conflicts. Enable `expandedTooltips` to keep details visible. Disable `layeredTooltips` for the simpler layout. Use `herbDetails` and `recipePreviews` to control those hints separately.

Servers can enable `recordMaker` to sign new cauldron and alembic batches. Check the name with **Shift**. Different names keep otherwise identical items in separate stacks, so signatures are off by default.

## Finding the workstations

Pick up stone to learn the mortar and pestle recipe, string for the drying rack, a cauldron for the brewing cauldron, a copper ingot for the alembic and honeycomb for the wooden hive. Collect copper or iron ingots for a kettle and bricks for the tea service. All appear in the vanilla recipe book.

Right-click a station to move into an overhead view of the placed block. A valid item in your hand goes into an idle station immediately. Reopening an active cauldron, alembic or roasting kettle lets you check the batch before you act. Nearby players can watch your hands and tools move without opening the station. Select a hotbar slot by clicking it, scrolling or pressing a number key. Click the station to use that item, or drag it straight from the hotbar onto the station. Press **R** to browse recipes. Click an icon to read its page. At a filled cauldron, click **Select** or press **Enter** with the pointer over the book to choose a brew. Press **Esc** to leave a search, close the book, then leave the station. The world keeps running while you work. Set Minecraft’s **FOV Effects** to zero or enable `reducedStationMotion` to cut directly to a steady view. This keeps the framing still while roasting and pouring. Enable `contrastCues` for solid dark captions and white prompts. Both preferences are local to your client.

### Reading the station

Press **H** to check what to do and which controls to use. At the mortar, each quarter turn counts toward the next grade. Keep circling in the same direction or take the grind you have. The cauldron shows which mistake lowered your best possible grade. Your final result still depends on how well you finish.

Hover the result in the book to check your level and what to bring. Red ingredients mean you still need some for this batch. The number shows how many to add, including any you already carry. If you’ve started filling a kettle, it counts only the portions still to add. Check the collection line for the tool or empty vessels you need. Hover a cauldron ingredient to see how to prepare it. For distilled spirit, start with honey at mastery 15. If a pickup won’t fit, clear space and try again. Timed steps keep running.

With **Jade** installed, aim at the station to check your access and progress. Each occupied drying hook shows its own timer. For tea leaves you can take now, the timer counts down to the next tea. Look at a hive to check the colony and honey level.

Pack makers can adjust `preparationChecklist`, `bookAvailability`, `jadeStationStatus`, `jadeAvailability`, `protectStationReturns` and `spiritMastery` in the Root & Remedy config.

In the client config, `roundedPrompts` controls the green panels. You can change `stationNotes`, `actionHints`, `placementTips`, `qualityReasons` and `supplyDetails` separately without changing the recipes or difficulty.

### Sharing a station

You can both look through the book at an empty station. Once one of you reserves the batch, the other player leaves the controls and can watch nearby. On the drying rack, you can work on different hooks at the same time. If someone gets there first, check what’s on the hook before clicking again.

Finish a quarter turn before leaving the mortar. Completed turns stay with the herb. A partial turn stays with your hand and ends when you leave.

### Keyboard controls

Press **H** in a station to toggle its controls. Use **1–9** to select an item and **Enter** to interact. **Shift+Enter** performs the empty-hand sneak action, so check the station before emptying a batch.

| Station | Keys |
|---|---|
| Mortar and cauldron | Hold Left or Right to turn. Up reaches outward and Down draws inward. Hold Space while releasing the arrow to stay on a pressure target. |
| Cauldron | F feeds fuel. B pumps and N cools. Each press sends a bellows stroke through the same server checks as a drag. |
| Alembic | Up and Down adjust cooling. Use Enter with an empty hand to open the valve, then with a bottle to collect. |
| Rack | Left and Right select a hook. Enter hangs or takes an ingredient. |
| Kettle and hive | Enter operates the station with your selected item, including filling a cup or placing a bottle. |

The pressure ring counts down to the deadline. Aim the tool at the cross, wait for **Hold still**, then keep it there for three consecutive server ticks. The server's `pressureGrace` adds 0–20 ticks to each pressure prompt for everyone. The default is zero. Neither control scheme awards progress for repeated inputs in a single tick.

### Placing larger stations

The mortar fits on a single counter. Its camera moves in close enough to see the ingredients and the tip of the pestle.

Place a hive with two clear blocks of height. The tap faces you. Leave room for the tray in front. Keep a two-block-deep, two-block-high flight lane behind each hive, with open sky over at least one of those two spaces. Leave at least one block between hives for the roofs.

The alembic occupies two blocks side by side. Stand facing the workbench and place the boiler on the right. The receiver goes on your left. Leave the space above both halves clear for the glass condenser.

Either half opens the same station. Breaking either side dismantles the whole station. Existing single-block stations stay compact until you pick them up and place them again. Finish any batch and collect the contents first.

## Growing herbs

Use a book on a Root & Remedy crop to see its growth stage and harvest method without picking it. Set `ingredientHints` to false to disable that and substitute tooltips.

Look for wild herbs in newly generated terrain. Meadows have chamomile, lavender, yarrow and thyme. Try riverbanks for mint and forests for ginseng. Plant a fresh cutting, root or raw bean on farmland. Sneak and pick a mature tea bush with an empty hand to get a cutting. A normal pick gives brewing leaves. See [yields and crop controls](herbs.md#harvest-and-propagation). Dried and ground herbs cannot be planted. Right-click a mature plant to pick it and let it grow back. Dig up ginseng or ginger to collect the root and save one to replant.

Each of the 22 crops has four growth stages and a distinct [harvested sprig or root](herbs.md). The sprigs gradually fade and shrink as they dry. Taking one down early returns a fresh herb. Set `wildHerbs` to `false` to turn off natural patches in new chunks.

The `beeSize` setting scales vanilla bees and their hitboxes from 25% to 100%. The default is 75%. If another mod already reduces bee size, set this to 100% to leave its scaling alone.

## Preparing ingredients

Right-click one of four positions along a drying rack to hang an herb. Moving dots mean the herb is drying. Hover over the hook to see its name and status. When the checkmark appears, click the herb to take it down, even with an item in hand. Shift-click to take it early. The timers advance while the rack is loaded.

Place one ingredient in a mortar. Hold and drag the pestle in circles around the bowl. Each quarter turn advances the counter. Keep going in one direction. Reversing costs 18 accuracy points. The [plant guide](herbs.md#field-guide) lists strokes per grade.

When a ring appears, stop circling. Keep dragging the white dot into the ring and hold there until you hear the chime. The first grade needs no hold. By default, press at medium and fine. A miss costs 12 points and a successful press restores up to six lost points. Check the grade and accuracy above the bowl. Shift-click after the hold to collect, or continue circling for a finer grind. Your last full grade stays available between milestones. Fine locks in automatically.

Dry first when a recipe needs both steps. Coarse herbs have large pieces, medium herbs have small flakes and fine herbs form a powder. Dried herbs keep their muted color through grinding. Prepared vanilla and modded ingredients use colors from the active resource pack. See the [texture override guide](herbs.md#vanilla-and-modded-ingredients) for custom sprites.

Datapacks can change these rules in `data/<namespace>/rootandremedy/ingredient/`. Higher priority wins when ingredients overlap.

Right-drag up or down on the alembic to move the cooling valve one notch at a time. Match the white pointer to the marked setting as the condenser warms and cools. Match the target again to recover from brief drift. Sustained errors reduce accuracy. Open and bottle during the two cut windows.

Sneak-use a bottled remedy on a sturdy surface to place it. Add up to two more of the same vessel type. The last bottle placed is picked up first with an empty hand. Breaking the display releases the original bottles with their individual effects, quality and color.

## Making tea and coffee

The kettle heats automatically. Watch for steam and listen for the whistle. You control when to lift the lid. Only the brewing cauldron needs manual heat adjustments.

1. Place a copper or iron kettle over a lit campfire or compatible stove. Fire and magma blocks also provide heat. Extend `rootandremedy:kettle_heaters` to support more heat sources. Kettles never consume fuel directly.
2. The recipe book opens beside the kettle. Press **R** to hide or reopen it. Right-click or press **L** to lift the lid. A water bottle makes one serving and a bucket makes three. Add a herb such as mint, then optionally add berries or another herb and sweeten with sugar or honey.
3. Right-click or press **L** to close the lid, even while holding an item. Lift it within five seconds of the whistle. Oversteeped drinks turn bitter. Sneak and use an empty hand to discard a batch.
4. Hold a teacup or glazed mug and drag the wooden grip left, or click the spout. Hibiscus, rooibos and berry blends require a pitcher first. The kettle sends the whole batch into the pitcher. The water determines the yield. Use one of each ingredient per serving, including extras. A bucket takes three of each and uses one heating cycle. Add a stack or top up the same ingredient until the counter is full.
5. Place the tall pitcher and use an empty cup, mug or tea glass on it for one serving. The pitcher tips farther as it empties. For other teas and coffee, you can move filled cups into a placed pitcher before serving in clear glasses. Craft two glasses with a glass block below and between two glass panes. Sneak with an empty hand to pick up the pitcher.
6. Drink from a cup or sneak to place it. Use another matching filled vessel on the first to make a pair. The third displays a pot in the drink’s color, or a small pitcher with two glasses. The centerpiece represents the third drink. Use an empty hand to pick up one drink at a time. Match the vessel, blend, quality and color. The small display pot stays with the set.
7. Craft a Stoneware Teapot with a stick in the top center, bricks at middle left and right, and a brick in the bottom center. Use the empty pot to collect the remaining kettle batch for drinks that can go straight into a cup. Alternatively, place it and add up to three matching servings from cups. Sneak with an empty hand to pick up the filled pot. Place it again and use an empty cup or mug to serve.

Grow regular tea for green, oolong and black tea. Pick the mature plant and hang a fresh leaf once. Hover over its hook to see the next stage. Use an empty hand to take the current leaf as soon as it is ready. The timer runs only while the rack is loaded.

| Time on rack | Leaf | Drink |
| --- | --- | --- |
| 45 seconds | Olive green | Green tea |
| 90 seconds | Copper edges and olive centers | Oolong |
| 135 seconds or longer | Dark brown | Black tea |

Look for yerba mate in jungles and rooibos in savannas. Pick their leaves and use them fresh or dried. Serve yerba mate in a cup or pot and collect rooibos in a pitcher. Both crops grow without Herbal Brews.

### Roasting coffee

1. Pick a coffee plant when the cherries are red. Craft each cherry into one raw bean. Save a bean for planting.
2. Put up to three beans into an empty, dry kettle. Put the kettle over a lit campfire, a stove or a magma block. The timer counts heated ticks only.
3. Listen for the crack. Click with an empty hand to collect the batch. Light starts at 4 seconds, medium at 7 and dark at 10. At 13 seconds the beans burn. Taking them off before 4 seconds returns unroasted beans.
4. Grind any usable roast to medium. Brew like tea, using one portion per serving. Add milk for milk coffee. Use `/rootandremedy tea` to see the temperatures and steep times.

Each well-brewed cup grants Caffeinated. A new cup replaces the previous boost. Milk and sugar preserve the roast, including when served from a pot or pitcher. Bitter coffee and ordinary tea give no bonus.

| Roast | Automatic heat | Steep after heating | Mining speed | Duration |
| --- | ---: | ---: | ---: | ---: |
| Light | 85 °C | 5 s | +6% | 120 s |
| Medium | 90 °C | 6 s | +8% | 90 s |
| Dark | 95 °C | 7 s | +12% | 45 s |

Edit `coffeeSpeed` (percent) and `coffeeDuration` (seconds) in `config/rootandremedy/config.json5`. Each has `light`, `medium` and `dark` entries. Zero in either field disables that roast's bonus. The existing `caffeineSeconds` setting scales all durations by its value divided by 60. Leave it at 60 for the listed values, use 30 for half duration or 0 to disable caffeine. Older milk and sweet coffees count as medium.

Surround a dark roast with eight gold nuggets to craft Golden Coffee Beans. At mastery 70, brew Goldrush Tonic at the cauldron with a cup of plain dark coffee, finely ground dried rosemary, Golden Coffee Beans and Golden Blossom Honey. Standard gives Haste I for 30 seconds. Superior gives Haste II and Masterwork gives Haste III.

### Medicinal tea

### How to brew tea with an effect

**Three ingredients alone won't do it.** Start with the base, then add one dried herb and one bottle or jar of honey per serving. Close the lid yourself. The kettle uses your apothecary mastery at that moment. Practice by finishing successful remedies at the cauldron. Brewing plain tea grants no mastery.

| Base | Dried herb | Mastery | Lift within | Effect at Refined |
| --- | --- | ---: | ---: | --- |
| Chamomile | Lavender | 15 | 1.6 s | Regeneration I for 5 s |
| Green tea | Mint | 30 | 1.3 s | Speed I for 18 s |
| Black tea | Ginger | 45 | 1.1 s | Haste I for 24 s |

Count from the first whistle. Press **L** when the lid prompt appears. A faster lift with 10 or 25 more mastery levels can earn Superior or Masterwork. The benefit lasts longer and stays at level I. If you miss the window, lift within five seconds to save the drink as plain tea. Fresh garnish, sugar or an unmatched combination gives no effect.

Pack makers can change `kettleInfusions`, `infusionLevels`, `infusionWindows` (20 ticks per second) and `infusionSeconds`.

### Medicinal tea

**Ordinary teas give no status effects.** Medicinal teas need an unflavored, non-bitter cup at the brewing cauldron, a fine dried herb, a reagent and a particular honey. Only Refined quality or better activates the effect.

| Mastery | Preparation | Cup | Herb | Reagent | Honey |
| --- | --- | --- | --- | --- | --- |
| 45 | Hearth Tea | Ginger | Lemon balm | Magma cream | Golden Blossom |
| 55 | Meadow Tea | Hibiscus | Valerian | Ghast tear | Chamomile |
| 65 | Trail Tea | Nettle | Ginger | Turtle scute | Mountain |

At mastery 85, combine oolong, fine dried wormwood, spirit, an amethyst shard and Forest Honey. Distill the resulting infusion for Waystone Compound.

## Creative testing

Open the Root & Remedy creative tab to browse stations, ingredients and prepared products. Vanilla `/give @s rootandremedy:jug` gives an empty pitcher. Operators can use `/rootandremedy give rootandremedy:tea/rootandremedy/hibiscus` for a filled pitcher or `/rootandremedy give rootandremedy:brew/rootandremedy/minor_healing` for a tonic. Use command completion for the current server's recipes.

## Brewing your first tonic

Run `/rootandremedy recipes` and click a name for its ingredients and timing. Try Minor Healing first. Bring a water bucket, coal or charcoal, chamomile, an oxeye daisy and three empty bottles.

1. Fill a brewing cauldron with water. Select coal or charcoal and click the logs under the bowl. Add the chamomile to start. The first flame setting holds 50 °C.
2. Keep the first flame setting. Stir at a comfortable pace and complete full circles. There's no need to chase the moving dots. This tonic skips skimming.
3. Watch for **Get Oxeye Daisy ready**. Stop stirring. The daisy appears over the pot and its inventory slot lights up. Select it or drag it onto the pot when prompted. At the chime, **Add Oxeye Daisy now!** means click the cauldron. The stirring timer pauses for this handoff. Heat still changes, so set the flame before switching. The first two full bellows adjustments per ingredient can each give you half a second to get back to the paddle.
4. When the bottle prompt says **Now**, use a glass bottle. Fill two more from the same batch. Only the first awards XP, and the batch must reach Standard or better.

The campfire in the crafting recipe heats the built-in firebox. It holds two pieces of coal or charcoal. Each gives 80 seconds of active heating. Fuel carries over between batches. If you run out, the cauldron cools and the recipe clock keeps running. For Incendiary Oil, click the mixture with coal to use it as an ingredient.

Place the cauldron on two level, sturdy surfaces. One must be directly under the cauldron and the other one step toward you, below the tap. Leave the space above the front surface clear. Only the cauldron consumes a block space. The bellows appear on the front surface while you use the cauldron. Grab the handle. Drag down to pump air into the fire or lift the handle to cool it. Release or return to the middle before another stroke. While holding the paddle, right-drag to work the bellows and release the right button to resume stirring. Watch the thermometer against the green target mark. The settings are off, 50, 65, 80 and 95 °C. Embers cool gradually. The recipe lists the temperature change when each ingredient goes in. Start cooling early if the next stage needs lower heat, especially before adding honey.

The technique score measures the whole batch. A serious mistake can cap its grade even with a high score. With natural stirring enabled, quick laps are fine in a gentle mixture. Quality drops to Crude or worse if the mixture stays more than 10 °C below target throughout the scored part of a stage. Watch chat for warnings about temperature, stirring and ingredient order. Shift-click with an empty hand to discard a batch.

Before adding the first ingredient, click an icon to preview the recipe. Click **Select** on the right page to choose it. The checkmark shows the cauldron’s current recipe. **Water** means you need to fill the cauldron first. **Batch** means you need a smaller batch. Press **R** to hide or reopen the book. Click the spyglass to search by recipe or ingredient. Drag the spine to move the book. Scroll over the left page to browse recipes and the right page to read the steps. A regular book in hand still cycles recipes. An empty hand cycles available batch sizes. Levels 25, 50 and 75 unlock doubles, triples and quadruples when a loaded recipe supports them. A double batch needs two of every ingredient and more frequent stirring.

By default the server reserves cauldron setup and bottling, each occupied rack hook, each kettle batch and each hive bottle for 30 seconds after the player's last successful action. Other hooks stay usable. Mortars use 10 seconds. Set `stationReservationSeconds` and `mortarReservationSeconds` independently from 0 to 300. Zero allows immediate sharing. Active cauldron and alembic work remains assigned to its brewer. Reservations survive saves and expire on server game time. They do not prevent breaking blocks. `toolSamplesPerTick` limits each player's server targeting checks to eight per tick by default. Active batches continue while the chunk is ticking. By default a missed final prompt leaves a minute to salvage the mixture. Changing an active recipe during a datapack reload spoils that batch. Finished doses keep their properties.

Medicines share a **12-second cooldown** that survives reconnects. Switching from a tonic to a tincture won't skip the wait. Coffee and kettle teas are exempt. Set `medicineCooldownSeconds` in the server config from 0 to 360 seconds. Zero disables the wait. Fractions work in steps of 0.05 seconds. Older settings convert automatically, so 135 ticks becomes 6.75 seconds.

### Reading the mixture

The book previews the difficulty and technique before you commit ingredients. Set the heat during the opening pause. Then watch the surface.

- **Stir gently** for ordinary mixtures. A faster circle is fine. If the paddle sits idle too long, the mixture suffers.
- **Keep mixing** when ingredients are slow to dissolve. These mixtures need more frequent stirring.
- **Fold slowly** for thick mixtures. Give each fold time to settle.
- **Stir in bursts** for volatile oils. Ease off when the prompt changes, then start again. The settling pause is added to your next stirring window.
- **Skim** when a ring appears. Hold the paddle on the mark until it chimes. The stove keeps heating. The ring only appears if there is enough time before the next handoff.

The stability percentage describes the current mixture. Final grade also accounts for ingredient preparation, heat history and timing. Clean laps and successful holds help recover from misses. Severe scorching, neglect and incorrect additions can still cap the grade. Every eight levels above a recipe's unlock level grants one extra tick of leeway, up to five ticks. You still have to perform the work.

### Station settings

| Setting | What it changes |
| --- | --- |
| `naturalMixing` | Turn off to use the original timed circles and strict missed-skim penalties. |
| `mixingGrace`, `masteryGrace` | Extra stirring and handoff time, and the maximum bonus from practice. 20 ticks equal one second. |
| `skimDifficulty`, `advancedDifficulty` | Skimming starts at difficulty 20 and becomes more frequent at 60. Set the first to 101 to disable it. |
| `regularSkimLaps`, `advancedSkimLaps` | Circles between skims, normally three and two. |
| `volatilityThreshold`, `viscosityThreshold`, `volatilePause`, `heavyPause` | Which mixtures need bursts or folds and how long to ease off. |
| `dissolveGrace`, `stableHeatGrace` | Extra time for soluble ingredients and heat tolerance for stable mixtures. |
| `recoveryPerLap`, `grindRecovery`, `pressPenalty` | Recovery from clean laps or presses and the cost of missed mortar presses. |
| `mortarPressEvery`, `pressureGrace` | Grades between presses and extra hold time. A zero frequency disables mortar presses. |
| `cutGrace`, `coolingRecovery` | Extra distillation window and correctly cooled ticks per point of drift removed. Zero recovery disables that benefit. |
| `stationFeedback`, `showCondition`, `showKettleTimer` | Extra sound and particles, live stability and the optional ordinary drink timer bar. |
| `reducedStationMotion`, `contrastCues` | Reduce camera motion or increase cue contrast. |

## Mastery milestones

Use `/rootandremedy mastery` to see the next unlock. Click a recipe name for its stages. The table shows effects at Standard quality.

Mastery unlocks the recipe. Your preparation, heat control, stirring, timing and finish determine how strong the batch is. By default, Superior starts at 92% and Masterwork at 99%. Mistakes can cap your grade even if you recover later.

Most leveled medicines and oils reach level II at Masterwork. Stronger recipes such as Goldrush reach II at Superior and III at Masterwork. Instant healing restores more health, while effects like Fire Resistance last longer. An antidote either removes its target or it doesn't. Ordinary teas stay effect-free.

Each successful preparation pays once per batch. Standard or better earns XP, medicinal teas require Refined, and distillation pays at collection. Creative completion, pressed oil, beeswax and plain tea grant none. The default `masteryRewardPercent` is 2000, with the bonus increasing gradually through level 20. Set 100 for the previous base rate. Older saves keep their XP.

Rotate recipes near your level. Each matching entry in the last six paid batches adds 18% to the divisor for that recipe's XP. A recipe stops paying 25 levels after unlock. Tune `recipeMemory` (0–12), `repeatPenalty` (0–100) and `recipeLifetime` (15–100). Zero memory disables repetition penalties. `batchInterval` defaults to 25 levels per additional portion, up to four and always subject to each recipe's batch limit.

| Level | Preparation | Effect | Technique |
| --- | --- | --- | --- |
| 20 | Clear Sight Antidote | Removes Blindness | Cool the mixture before adding the blue orchid. |
| 25 | Wayfarer's Tonic | Speed I for 90 seconds | Use Meadow Honey and keep stirring as the mixture cools. |
| 50 | Miner's Remedy | Removes Mining Fatigue | Grind amethyst fine, then use milk and Mountain Honey to bring the heat down. |
| 65 | Highstep Tonic | Jump Boost I for 45 seconds | Bring the mixture to 95 °C and start cooling before the honey goes in. |
| 70 | Cavern Sight Tincture | Night Vision for 5 minutes | Watch the heat when adding glow ink, then make both cuts in the alembic. |
| 95 | Undertow Tincture | Dolphin’s Grace for 60 seconds | Prepare eight additions, including a nautilus shell and Orchid Honey. Both cuts have a 0.4-second tolerance. |

The first two recipes allow double batches. The later four each yield one dose. Antidotes leave other effects intact. Timing and quality still matter when you have mastered a recipe.

## Distilling tinctures

### Film development

Starting at mastery 1, keep a water bottle in your inventory and click the alembic with one ingredient. The still takes the water and returns an empty bottle. Open the valve at the first chime and collect with the bottle at the second. Each stage takes three seconds by default. Cooling is automatic. These crafting supplies have no drink effects, quality rolls or mastery rewards.

| Use one | Collect | Exposure equivalent |
| --- | --- | --- |
| Nether wart | Netherwort Tincture | Awkward |
| Glowstone dust | Luminous Tincture | Thick |
| Redstone dust | Mineral Tincture | Mundane |

With Exposure on 1.20.1 or 1.21.1, craft an exposed colour film roll with one of each tincture. You get three empty bottles back. With Create on Forge or NeoForge, feed each tincture to an Item Drain. Route the fluids to separate spouts in table order. Each normally supplies 250 mB. The original film recipe stays available and vanilla brewing stays disabled by default.

Pack makers can toggle `netherwortTincture`, `luminousTincture` and `mineralTincture` individually. Change inputs through the `rootandremedy:distillation/<tincture_id>` item tags. Set `reagentMastery`, `reagentStageSeconds` and `reagentWindowTicks` to adjust the minimum level, stage length and how early the valve opens. On 1.20.1 and 1.21.1, toggle `exposureDeveloping` and `createTinctureDraining` separately. Reload recipes after changing compatibility settings.

### Medicinal distillation

At level 15, put a honey bottle or honey jar in the alembic. Open the valve with an empty hand when the first marker reaches green. Watch the receiver fill and use a glass bottle when the second marker reaches green. Both actions affect purity. Use the spirit in a tincture recipe, then run the unfinished infusion through the alembic. Tinctures earn XP on collection. Missing either cut can spoil the dose.

Salves come straight from the cauldron. Hold use to apply them. Antidotes only consume a dose when they remove their target effect.

## Coating a weapon

Grind a sunflower or pumpkin seeds for two strokes in the mortar. Shift-click the mortar to collect the crushed ingredient, even with an occupied hotbar slot. Add it to a water-filled, fueled cauldron, stir at 50 °C for 7.5 seconds and collect pressed oil with a glass bottle. Using pressed oil in a recipe returns the bottle. By default, cooking oil from another mod cannot replace pressed oil. You can still use compatible raw seeds and sunflowers.

For beeswax, stir honeycomb in the cauldron at 65 °C for 9.5 seconds and lift the wax with a stick. Salves use both oil and wax. Neither extraction grants mastery XP.

### Workshop uses with Temper & Tang

With Temper & Tang 0.10.5 installed, you can also use these supplies in the workshop.

- **Finishing Anvil** — Put pressed oil in the material slot with gear missing up to one sixth of its durability. A successful repair restores 5–15% of maximum durability. For deeper wear, use matching repair material.
- **Crafting grid** — Combine pressed oil with coal or charcoal to make tempering compound. Clay also works in place of the oil.
- **Bowyer’s Bench** — Put a damaged bench-made bow or crossbow on the shaft pad, string on the binding pad and beeswax on the point pad. Reach 60% quality to restring it. Wax raises the maximum repair from 35% to 45%.

### Applying a combat oil

Pressed oil is a base ingredient. Brew a weapon oil in the cauldron before coating gear.

Pick up the finished weapon oil in your inventory and right-click a compatible weapon or a stack of regular arrows. You can also hold the target in your off hand and use the bottle in your main hand.

- **Weapons** take the whole coating and return the glass bottle. You can’t add a second coating while the first is active. A matching vanilla enchantment takes precedence.
- **Arrows** take one charge each. Dip three arrows from a twelve-charge bottle and you’ll have nine charges left. Infinity still consumes coated arrows.
- **Melee hits** can trigger an oil once every five ticks by default. Immune targets spare the charge when they resist fire or reject a status effect.

### How many arrows can I coat?

**One charge coats one regular arrow.** These are the default counts for one full bottle. Check the bottle’s tooltip for the exact number left on your server.

| Oil or coating | Poor | Crude | Standard | Refined | Superior | Masterwork |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Incendiary Arrow, Reinforced | 6 | 10 | 16 | 20 | 24 | 28 |
| Corrosive, Debilitating, Frostbite, Venom | 5 | 8 | 12 | 15 | 18 | 21 |
| Concussive, Hemorrhagic, Numbing, Penetrating | 4 | 7 | 10 | 13 | 15 | 18 |
| Echo, Withering | 2 | 4 | 6 | 8 | 9 | 11 |

For example, a Standard bottle of Venom coats 12 arrows. Dip eight now and the bottle keeps four charges. Use the last four to get your empty glass bottle back. A Masterwork bottle of the same oil coats 21 arrows.

Use **Incendiary Arrow Coating** for arrows. The similarly named Incendiary Oil goes on melee weapons. Server owners can change these counts with `oilCharges` or the recipe’s `charges` value.

### Choosing an oil

| Apply to | Oil | What it does |
| --- | --- | --- |
| Weapons or arrows | Venom, Numbing, Debilitating, Withering | Inflicts Poison, Slowness, Weakness or Wither, respectively. |
| Weapons or arrows | Frostbite, Corrosive, Hemorrhagic | Builds up freezing, reduces armor or causes bleeding. |
| Arrows | Concussive, Echo | Pushes the target back or fires two extra spectral arrows. You can’t collect the extra arrows. |
| Arrows | Incendiary Arrow, Reinforced, Penetrating | Ignites a target, increases damage or passes through a target. |
| Melee weapons | Incendiary, Honing | Sets enemies on fire or increases melee damage. |
| Melee weapons | Consecrated, Insecticidal, Brine, Silverleaf | Deals extra damage to undead, arthropods, aquatic enemies or supernatural creatures such as witches and vexes. |
| Melee weapons | Repulsion, Repellent | Repulsion knocks enemies back. Repellent makes certain monsters flee. |
| Melee weapons | Sundering, Fortune | Bypasses some armor or improves eligible drops on a melee kill. |
| Melee weapons | Stormcaller | Calls lightning during a thunderstorm if the target has open sky above it. |
| Melee weapons | Preservative, Rejuvenating | Preservative can prevent wear. Rejuvenating spends collected XP to repair a damaged weapon held in either hand. |
| Tridents | Returning, Torrent | Returning brings a thrown trident back. Torrent launches you when you charge the trident in water or rain. |
| Maces (axes on 1.20.1) | Gravity | Adds damage to falling strikes. Standing attacks don’t spend a charge. |

Shared coatings last half as long on arrows by default. Check the tooltip for the level and remaining charges. See the [oil settings](datapacks.md#oil-settings) for pack adjustments.

## Keeping a hive

The Wooden Hive has a straw hood and a spruce trunk. Combine it with a red mushroom for a Mushroom Log Hive or a birch log for a Raised Birch Hive. Both recipes unlock when you pick up a Wooden Hive. All three styles share the same production rules and compete for the same flowers.

A hive needs four flowers by default. Plant a patch close to the hive to outweigh other blooms. Mature herbs count until picked. A dominant flower usually needs 60% of the weighted total. Mixed patches produce Wildflower Honey or a regional variety.

Plant flowers near an outdoor hive. During dry daylight, a bee has to fly to the rear entrance before it counts. The default wait between new arrivals is 30 seconds per hive. Flowers alone never create bees.

- **Wild bees.** A hive invites adult bees without a home within 16 blocks of its rear entrance.
- **Breeding.** Feed two bees flowers normally. Their offspring get priority over wild bees once they grow up, provided they are nearby and still need a home. Keep the parents and young near your apiary. If a bee has already claimed a vanilla nest, use relocation.
- **Relocation.** Hold a flower to lead an adult bee to the rear landing board. Release any lead. Sneak and use the flower on the bee, then stay within reach of the hive and keep holding that flower until the bee enters. A successful move costs one flower in survival. The original home and flower are left alone if the move fails.

Angry, stung, leashed, burning or breeding bees cannot move in. Only the manual flower offer can move a bee that already has a home. Existing bees from before this update have no breeding history and count as wild for automatic settlement.

A farm can use a single line of hives with three flower blocks between them. Face the taps toward a shared harvesting aisle. The two rows behind the hives can also hold flowers. Fences, water and solid blocks obstruct flights. A glass ceiling across both rows prevents placement and pauses existing hives. Leave one row open to the sky if you want an awning.

```text
flowers and open sky
flowers and open sky
H . . . H . . . H     H = hive, . = flower
shared harvesting aisle
```

Four flowers support one bee in an isolated hive. Twenty-one support six. Each nearby hive increases competition, which a larger flower bed can offset. With default settings, 29 flowers within reach of each hive offset two neighbors. Bees can forage and return to their own hive. Breaking either half releases the bees inside. When the flowers thin out, the colony has a minute to recover before a bee leaves. The next survey checks the deadline.

A half-full colony produces honey at half speed. Two bees out of three and four out of six both turn a 30-minute batch into a 45-minute one. Arrivals speed up the remaining work. The variety and base duration are set at the start of each batch. Production pauses without flowers, workers, an open flight lane or a ticking chunk. It continues through night and rain. Old saves keep their honey progress and need real bees to resume work.

### Apiary settings

Pack makers can edit `config/rootandremedy/config.json5` on the server.

| Setting | Default | Effect |
|---|---:|---|
| `naturalColonization` | true | Disable to release stored bees when the exit is clear and use the flower-based population. |
| `wildBeeSettlement` | true | Invite wild adults without a home. |
| `bredBeeSettlement` | true | Invite mature offspring without a home. |
| `flowerRelocation` | true | Allow players to offer a flower to an adult bee at the entrance. |
| `beeAttractionRadius` | 16 | Search 4–32 blocks for loaded bees. |
| `beeArrivalSeconds` | 30 | Minimum time between new arrivals per hive, 5–600 seconds. |
| `hiveSurveySeconds` | 10 | Check flowers and settlers every 5–20 seconds. |
| `beeShortageSeconds` | 60 | Allow 5–600 seconds of flower shortage before losing a resident. |
| `requireOpenSky` | true | Disable for indoor apiaries. Leave the flight lane clear. |
| `hiveCapacity` | 6 | Full colony size, 3–20 bees. New batches use the new baseline. |
| `hiveRadius` | 12 | Flower search radius, 3–16 blocks. |
| `minimumFlowers` | 4 | Flowers needed to attract bees and work, 1–64. |
| `honeySpeed` | 100 | Production speed as a percentage, 10–1000. |

### Harvesting

Place a glass bottle at the hive. When the gauge fills, use an empty hand to turn the handle above the window. Watch the level rise for 4½ seconds, then take the jar. A few drops cling to the glass in the color of the last harvest. The first solid band shows that the next batch has started to fill the window. Sneak with an empty hand to retrieve an empty bottle.

Any honey jar can replace a honey bottle in a general honey step. A recipe that names a variety still requires that exact honey. The honey softens the temperature change as it goes in.

Datapacks define honey in `data/<namespace>/rootandremedy/honey/` and preparations in `data/<namespace>/rootandremedy/brew/`. The included recipes and mastery curve are provisional.

See the [datapack guide](datapacks.md) for the ingredient rules, brewing stages, output settings and honey definitions.

## Finding preparations

Recipe viewers are optional. JEI works on all three versions. EMI also works on 1.20.1 and 1.21.1, and REI on 1.21.1. Open an item's information page for the server's recipe, stage timing and distillation cuts. Previews show Standard quality, or Refined for medicinal teas. The server still scores your actual batch. If a viewer caches the previous list after a datapack reload, reconnect or use `/rootandremedy recipes` for the current list.

## Compatibility

With Herbal Brews installed, `preferHerbalBrewsPlants` defaults to true for lavender, hibiscus, tea, yerba mate and rooibos. Coffee has its own settings. Existing plants, stored items and Herbal Brews drinks remain usable.

### What counts as prepared?

You can grow a compatible herb from another mod and prepare it here. If a recipe calls for dried, finely ground rosemary, hang it on the rack and grind it fine. A raw sprig still fails that step. Use the rack for green, oolong and black tea too. Imported dried tea alone does not count by default.

Use the mortar for crushed oilseeds and the cauldron for pressed oil and beeswax. Distill honey for spirit. A tincture still needs its own distillation after you brew the infusion. You can share these supplies with other players. The brewer must meet the recipe's mastery requirement.

Pack makers can [enable specific substitutions](datapacks.md#preparation-rules). Existing Root & Remedy supplies remain usable.

### Buckets and pails

A bucket of water fills a cauldron or makes three cups in a kettle. Use a water bottle for a single cup. For milk coffee, add one bucket of milk per cup before closing the lid. You can mix milk buckets and wooden milk pails in the same batch. Miner's Remedy takes one milk container.

With Temper & Tang installed, each pour uses one of a wooden pail's five uses. Hold Shift over a full pail to check how many pours are left. The last pour breaks it. Water returns its container immediately. Coffee returns its milk containers when brewing starts. If the kettle needs room for the empties, free up space and close the lid again.

Other mods can supply water, milk and bottled honey through [shared tags](datapacks.md#shared-materials-and-containers). Vanilla buckets and honey bottles work on their own.

### Coffee compatibility

Choose the sources independently in the server config and restart after changing them. Both default to `ROOT_AND_REMEDY`. An absent provider falls back to Root & Remedy.

| Setting | Options |
| --- | --- |
| `coffeeSource` | `ROOT_AND_REMEDY`, `RUSTIC_DELIGHT`, `HERBAL_BREWS`, `SEPARATE` |
| `goldenBeanSource` | `ROOT_AND_REMEDY`, `RUSTIC_DELIGHT`, `SEPARATE` |

The selected source supplies new wild coffee patches, creative beans, bean drops and recipe outputs. Existing chunks and stacks are preserved. Shared raw beans work in the dry kettle, Herbal Brews coffee and Rustic Delight bean bags and roasting recipes. Rustic Delight cooking recipes that specify its coffee bean tag use medium roast, except dark coffee, which uses six dark roasted beans. A filled, Standard or better single serving of plain, milk or dark coffee can satisfy its corresponding coffee ingredient. When both dye recipes are available, the preferred bean makes brown dye unless Rustic Delight is preferred, in which case it makes yellow dye.

With Root & Remedy golden beans selected, craft them with a dark roast and eight nuggets. Rustic Delight's alternate raw-bean recipe is suppressed. Selecting Rustic Delight keeps its recipe and makes the dark-roast recipe produce its golden beans too. Both golden beans work for Goldrush and, where enabled, Rustic Delight's Haste brewing. Select `SEPARATE` to keep a category independent. These choices apply in every brewing mode.

### Brewing settings

Choose `brewingMode` in `config/rootandremedy/config.json5` on the server and restart.

| Mode | Behavior |
| --- | --- |
| `STANDALONE` | The mortar, rack and cauldron accept Minecraft and Root & Remedy ingredients. |
| `COEXISTENCE` | Shared herb and weapon tags work alongside other mods. |
| `INTEGRATED` | Also enables recipes for installed partners. Dry Herbal Brews green tea on the rack or brew Root & Remedy lavender in their kettle. |
| `STRICT` | Default for new installations. Includes partner recipes and blocks vanilla brewing. Water bottles still work in the kettle. |

Integrated recipes include Greenleaf Tonic with Herbal Brews, Garden Antidote with Farmer's Delight, Ginger Antidote with Mama's Herbs and Harvest and Heather Antidote with Floral Tonics and Tinctures. Each recipe declares a `requires_item` so missing partners are skipped.

Shared herbs accept optional `c:crops/<herb>` tags through `c:herbs/<herb>`. Coffee uses its own provider rules. Turn off `sharedIngredients` to exclude general external substitutions. Selected plant providers remain usable. Add entries to `rootandremedy:excluded_ingredients` to reject specific ingredients even from selected providers. Check that your pack leaves a usable ingredient for each required step.

Existing configurations keep their selected mode. To switch an older pack to the new defaults, select `STRICT`, enable `blockVanillaBrewing` and restart. To restore vanilla brewing, choose `COEXISTENCE` or `INTEGRATED`.

Strict mode has five switches.

- `blockVanillaBrewing` blocks vanilla potion outputs, including brewing bases and splash conversions. Turn it off to restrict only tagged potions and effects.

- `restrictConsumption` blocks player use of listed potions and items in `rootandremedy:restricted_consumables`.
- `restrictProjectiles` suppresses restricted splash and lingering impacts, including dispensers, and potion effects on tipped arrows. Arrows retain their physical hit.
- `restrictPotionTrades` marks restricted offers out of stock without deleting them.
- `restrictPotionLoot` substitutes bottles or ordinary arrows when a loot table uses `minecraft:set_potion` for a restricted potion. It also covers potion items dropped directly by witches.

To add restrictions, use the potion tag `rootandremedy:restricted_potions` and optional mob effect tag `rootandremedy:restricted_effects` to select affected potions. These rules leave saved inventories, direct effect grants, beacons, nonstandard delivery systems and unrelated drops intact.

Enable `restrictEnchantments` separately to remove Smite, Bane of Arthropods, Fire Aspect and Flame from random enchantment rolls. Edit `rootandremedy:restricted_enchantments` to change the list. Existing gear keeps its enchantments.

## Minecraft 1.20.1

Choose Fabric or Forge and Java 17. Fabric needs Fabric API and Fabric Language Kotlin. Forge needs Kotlin for Forge 4.13.0. Both require Fzzy Config 0.7.7 and Diegesis 1.0.0-beta.35 or compatible newer builds for 1.20.1. EMI and JEI are optional.

Use a phantom membrane for Concussive and Repulsion Oil and a blaze rod for Gravity Oil. Apply Gravity Oil to an axe. Stoneguard and Trail Tea use scute. Use a separate world for this version. It stores item data in NBT and cannot load newer Minecraft saves.

## Minecraft 1.20.1, 1.21.1 and 26.4.1

Use Java 17 for Minecraft 1.20.1, Java 21 for Minecraft 1.21.1 or Java 25 for Minecraft 26.4.1. Install the matching jar and its dependencies on both client and server.

| Loader | Required mods |
| --- | --- |
| Fabric | Fabric API, Fabric Language Kotlin, Fzzy Config, [Diegesis](https://modrinth.com/mod/diegesis-api) |
| Forge (1.20.1) or NeoForge (1.21.1 and 26.4.1) | Kotlin for Forge, Fzzy Config, [Diegesis](https://modrinth.com/mod/diegesis-api) |

Use `/rootandremedy mastery` to check your level and experience. Both loaders create `config/rootandremedy/config.json5`. The server's `masteryStep` controls the XP curve without resetting existing progress. Set `logStartupDetails` to `false` to silence the version message on the next launch.

## Build

Build 1.20.1 with JDK 21 and a Java 17 toolchain. Use JDK 21 (1.21.1) or JDK 25 (26.4.1) and Python 3.11 or newer. The wrapper supplies Gradle.

- Windows PowerShell — `.\scripts\build.ps1 -Clean`
- Linux — `./scripts/build.sh clean`

The scripts build both loaders, check the final jars and stage them with release notes and SHA-256 checksums in `build/release/<minecraft>/<version>/`. To compile without staging, run `./gradlew build`.

## Development

Build scripts default to 1.21.1. Use `./scripts/build.ps1 -Minecraft 1.20.1` on Windows or `MINECRAFT_TARGET=1.20.1 ./scripts/build.sh` on Linux for Fabric and Forge. Substitute `26.4.1` for the newest target. Pass the same `-Minecraft` option to the publish script. Branch pushes and pull requests check all three versions without publishing. The manual **Build and verify** workflow can check one version or all three. Each publishing run builds and verifies both loaders for the selected Minecraft version.

Run `./scripts/update-gradle.ps1` to check the wrapper against the latest stable Gradle release and update it if needed. Verify all three targets after changing Gradle.

Import the Gradle project in IntelliJ. Cloche provides client and server runs for each loader. Each run uses its own directory under `run/`.

To test with Farmer’s Delight Refabricated, run `./gradlew runFabric1211Client -PfarmersDelight=true` or `./gradlew runFabric1211Server -PfarmersDelight=true`. In IntelliJ, add the same property to a Gradle run configuration. Gradle downloads the pinned 1.21.1 release and maps it into `build/dev-mods/` for those launches. Leave the run directory’s `mods` folder free of extra Farmer’s Delight copies.

Use `./gradlew check -PfarmersDelight=true` to verify the cooking recipe book and its four categories without launching Minecraft. The flag only affects development. Set `brewingMode` to `INTEGRATED` and restart to test Garden Antidote.

Keep game-independent Kotlin in `src/main/kotlin` and shared Minecraft code in `src/loaderShared/kotlin`. Use `src/1.21.1/kotlin` for version-specific APIs and `src/{fabric,neoforge}/1.21.1/kotlin` for loader entrypoints. The 1.20.1 build uses `legacy.gradle.kts` and overrides in `src/1.20.1`, `src/fabric/1.20.1` and `src/forge/1.20.1`. Dependency versions live in [libraries.toml](../libraries.toml).

The manual **Prepare or publish** workflow defaults to preparation only. Before publishing, match `mod_version` in `gradle.properties` to a version heading in [CHANGELOG.md](../CHANGELOG.md). The workflow targets Modrinth `RMGkycyV` and CurseForge `1898798`. Configure the corresponding GitHub Actions secrets `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN` for uploads. Both loaders build every time. Choose a single loader for a storefront retry. GitHub releases always include both.

**Pushing a release tag publishes both loaders to GitHub, Modrinth and CurseForge.** Use `v<mod_version>+<minecraft>`, for example `v1.1.4+1.20.1`, `v1.1.4+1.21.1` or `v1.1.4+26.4.1`. A bare tag such as `v1.1.4` targets 1.21.1 only. The tag must match the build version. Use either a tag or a manual upload for a given release to avoid publishing twice.

The build stages verified jars, checksums, a manifest, licenses and release notes in `build/release/<minecraft>/<version>/`. Add fixes that apply to just one target under a heading such as `### Minecraft 1.20.1` in the changelog. Shared sections appear in every release.

Start one run per Minecraft version. You can start all three back to back. For the same Minecraft version, preparation and publishing runs wait in a single queue across both loaders and all destinations. Check pending runs before retrying to avoid duplicate uploads.

With GitHub CLI installed and signed in, `./scripts/publish.ps1` dispatches a preparation run on GitHub’s `main` branch. To publish, select `-Target modrinth`, `curseforge`, `github` or `all` and pass `-Upload`. The defaults are `-Channel release` and `-Loader all`. Add `-WhatIf` to preview the dispatch locally.

[Bare Minimum License 1.1](../LICENSE) · Bare Minimum Studios

### Reading the floating book

Click an icon to preview a recipe. Moving across other icons leaves the page in place. Click **Pin** to open that page the next time you visit the same type of station. Click **Pin** again to remove the bookmark. Browsing and pinning leave the shared cauldron’s recipe alone. Bookmarks are local to the installation in `config/rootandremedy-bookmarks.properties`.

A green underline means you have the recipe ingredients. On the right page green marks supplied ingredients and red marks missing ones. This check covers the ingredient list, not fuel, water or serving vessels. A cauldron needs the full batch quantity in one stack per step. A kettle accepts split stacks of the same leaf. A padlock shows the required mastery. Hover or click a locked entry to compare your level without replacing your bookmark.

| Setting | Default | Purpose |
|---|---|---|
| `bookAvailability` | true | Check cauldron and kettle ingredients against the server recipes |
| `bookLocks` | true | Preview locked recipes. Disabling hides them and keeps mastery requirements in force |
| `bookBookmarks` | true | Show Pin and restore the pinned recipe for each station type |
| `adaptRoasts` | true | Use medium roast for Rustic Delight cooking and dark roast for dark coffee |
| `shareCoffee` | true | Accept qualifying coffee servings in matching partner recipes |
| `shareGinger` | true | Allow common ginger in Ube's Delight recipes |

Reload datapacks after changing recipe substitutions. Common tags from installed packs still apply independently.

### Recipe book credits

The world-space recipe book adapts Pocky's Hands-On Farmer's Delight and Hands-On Let's Do book design, model, page rendering and textures for Root & Remedy. The MIT license is included in [the distribution](../src/main/resources/META-INF/HandsOnDelight-LICENSE.txt).
