# Identifying herbs

Look for the flower shape or leaf arrangement first. At harvest the item shows a cutting, or the root for ginseng and ginger. Drying shifts greens toward olive and softens the petals while keeping the outline intact.

The links below open NC State Extension's plant profiles. German chamomile, spearmint and American ginseng are visual references for the broader in-game names.

| Herb | Features to look for |
| --- | --- |
| [Chamomile](https://plants.ces.ncsu.edu/plants/matricaria-chamomilla/) | Several white heads with yellow centers above divided foliage. |
| [Calendula](https://plants.ces.ncsu.edu/plants/calendula-officinalis/) | One large orange flower with layered petals and a darker center. |
| [Lavender](https://plants.ces.ncsu.edu/plants/lavandula-angustifolia/) | Upright violet spikes rising above narrow gray-green foliage. |
| [Echinacea](https://plants.ces.ncsu.edu/plants/echinacea-purpurea/) | An orange cone above a skirt of drooping pink petals. |
| [Yarrow](https://plants.ces.ncsu.edu/plants/achillea-millefolium/) | A flat cluster of small ivory blooms over feathery leaves. |
| [Mint](https://plants.ces.ncsu.edu/plants/mentha-spicata/) | Bright green leaves in pairs with stepped, toothed edges. |
| [Sage](https://plants.ces.ncsu.edu/plants/salvia-officinalis/) | Broad, rounded gray-green leaves with a lighter midrib. |
| [Thyme](https://plants.ces.ncsu.edu/plants/thymus-vulgaris/) | A low, branching woody sprig with tiny paired leaves and pink flowers. |
| [Rosemary](https://plants.ces.ncsu.edu/plants/salvia-rosmarinus/) | Blue-green needles, a woody stem and pale blue flowers. |
| [Ginseng](https://plants.ces.ncsu.edu/plants/panax-quinquefolius/) | Leaflets spreading from a common point and a red berry cluster. A forked tan root shows on the harvested item. |
| [Aloe vera](https://plants.ces.ncsu.edu/plants/aloe-vera/) | A fan of fleshy, pointed leaves with pale margins. |
| [Foxglove](https://plants.ces.ncsu.edu/plants/digitalis-purpurea/) | A tall stem with hanging pink bells and pale throats. |
| Hibiscus | A wide scarlet bloom with a projecting yellow center. |
| Ginger | Narrow blades emerge from upright shoots. Dig it up at maturity to reveal the buried rhizome. |
| Valerian | Small pale flower clusters at the ends of upright stems. |
| Nettle | Toothed leaves paired along a central stalk. |
| Lemon balm | Broad, pale green leaves with scalloped edges. |
| Wormwood | Finely divided silvery foliage. |
| Tea | Dark glossy leaves with lighter new growth. |
| [Yerba mate](https://landscapeplants.oregonstate.edu/plants/ilex-paraguariensis) | Broad dark leaves with red berries at maturity. Harvest the leaf. |
| [Rooibos](https://pza.sanbi.org/aspalathus-linearis) | Fine shoots and small yellow flowers on rust-colored branches. |
| Coffee | Red cherries against deep green leaves. Craft each cherry into a raw bean. Plant the bean or roast it for coffee. |

## Harvest and propagation

Start each plant on soil or farmland. Wild plants arrive fully grown. A new planting starts at age 0 and matures at age 3. Picking a mature plant sends it back to age 1. Most herbs use the harvested cutting itself as planting stock.

| Crop | Empty-hand harvest | Break at maturity | Replant with |
| --- | --- | --- | --- |
| Ordinary herbs, including yerba mate and rooibos | 1–2 fresh cuttings | 2–3 cuttings | One fresh cutting |
| Ginger and ginseng | Dig up instead | 2–3 roots | One root |
| Tea | 1–2 leaves, or sneak-pick one cutting | One cutting and 1–2 leaves | One tea cutting |
| Coffee | 1–2 cherries | 2–3 cherries | One raw bean from one cherry |

Break any immature crop to recover one planting item. Transplanting a picked crop loses its regrowth progress. A flower pot is decorative and only returns its planting item. Processed ingredients cannot be planted. With Herbal Brews preferred, its own planting and harvest rules apply to shared crops. Coffee defaults to Root & Remedy even when Herbal Brews or Rustic Delight is installed. See [coffee compatibility](../README.md#coffee-compatibility) to choose another source. Look for tea blossoms in that case.

### Server settings

In `config/rootandremedy/config.json5`, change individual entries under `cropGrowth` to percentages from 0 to 100. Use the existing IDs, including `tea_leaf`, `coffee_beans`, `yerba_mate` and `aloe_vera`. An omitted entry uses the default below. At zero, Root & Remedy stops generating the crop in new terrain, planting it as a crop, growing it and picking it. Existing plants can still be broken. Items, potted decorations and recipes stay registered for saved worlds. These controls do not disable crops from another mod.

Use `wildHerbs: false` to disable all wild patches while keeping farming available. Use `herbBoneMeal: false` to prevent bone meal growth. To change a specific habitat or patch frequency, override `data/rootandremedy/tags/worldgen/biome/has_herb/<id>.json` or `data/rootandremedy/worldgen/placed_feature/patch_<id>.json` in a data pack. Keep the species filter. Restart after changing world generation. See [processing rules](datapacks.md#ingredient-preparation) for drying and grinding. Check recipes for alternate ingredients before disabling a plant.

## Field guide

The patch column is the chance to try a patch per eligible chunk during terrain generation. A patch still needs suitable ground and air. Harvesting does not start a wild respawn timer. Picked plants can regrow, and dug roots need replanting. With Herbal Brews supplying a shared crop, its world generation and crop growth apply instead.

Growth is the share of random ticks that go on to the vanilla growth check. Light, soil, nearby crops and the world's random tick speed affect elapsed time. Bone meal still advances one stage. Rack times assume 20 ticks per second with the rack loaded. Strokes are per grade. The tea row gives the time per stage. The rack simplifies [real tea processing](https://vegetables.wsu.edu/tea-types-and-home-processing/) into three timed stages. [Leaf color](https://specialtyteaassociation.org/articles/standards-for-specialty-tea-color/) distinguishes the three harvest windows. Coffee beans can be dried before roasting. The coffee row lists strokes per grade after roasting.

The table lists starting points. Biomes with matching Minecraft or common biome tags can also grow these plants. In Blooming Nature, try Flower Glade for lavender, Baobab Savanna for rooibos, and Marshland for mint. Look on dry riverbanks for herbs in river biomes. Wild patches only appear when new chunks generate.

For pack makers, adding a biome to `c:is_plains` makes it eligible for the plains herbs. To add a single species, append the biome ID to that plant’s `rootandremedy:has_herb/<id>` biome tag. No extra world generation library is required.

| Plant | Example biomes | Patch | Growth | Rack | Strokes |
| --- | --- | ---: | ---: | ---: | ---: |
| Chamomile | plains, meadow, sunflower plains | 1 in 5 | 100% | 35 s | 2 |
| Calendula | plains, flower forest, sunflower plains | 1 in 8 | 90% | 45 s | 2 |
| Lavender | meadow, windswept hills, cherry grove | 1 in 9 | 78% | 50 s | 3 |
| Echinacea | plains, sunflower plains, savanna | 1 in 11 | 72% | 60 s | 3 |
| Yarrow | meadow, windswept hills, plains | 1 in 5 | 97% | 40 s | 2 |
| Mint | river, swamp, birch forest | 1 in 4 | 100% | 65 s | 2 |
| Sage | savanna, savanna plateau, windswept hills | 1 in 8 | 83% | 55 s | 3 |
| Thyme | windswept hills, meadow, savanna plateau | 1 in 6 | 95% | 30 s | 2 |
| Rosemary | savanna, windswept savanna, savanna plateau | 1 in 10 | 72% | 55 s | 4 |
| Ginseng | old growth birch forest, dark forest, forest | 1 in 22 | 40% | 150 s | 6 |
| Aloe Vera | desert, badlands, wooded badlands | 1 in 8 | 65% | 125 s | 4 |
| Foxglove | forest, dark forest, old growth birch forest | 1 in 13 | 65% | 65 s | 4 |
| Hibiscus | jungle, sparse jungle, bamboo jungle | 1 in 9 | 80% | 50 s | 2 |
| Ginger | jungle, bamboo jungle, sparse jungle | 1 in 12 | 57% | 135 s | 5 |
| Valerian | river, swamp, meadow | 1 in 10 | 67% | 80 s | 4 |
| Nettle | forest, birch forest, river, swamp | 1 in 4 | 100% | 50 s | 2 |
| Lemon Balm | meadow, plains, flower forest | 1 in 6 | 95% | 70 s | 2 |
| Wormwood | savanna, windswept hills, windswept gravelly hills | 1 in 9 | 78% | 45 s | 3 |
| Tea | jungle, sparse jungle, windswept forest | 1 in 10 | 62% | 45 s | Oxidize |
| Yerba mate | jungle, sparse jungle, bamboo jungle | 1 in 12 | 61% | 70 s | 3 |
| Rooibos | savanna, savanna plateau, windswept savanna | 1 in 10 | 73% | 50 s | 2 |
| Coffee | jungle, bamboo jungle, sparse jungle | 1 in 13 | 52% | 100 s | 3 |

These values are provisional gameplay tuning. Habitat and handling inform the values. For example, [ginger](https://hort.extension.wisc.edu/articles/ginger-zingiber-officinale/) has a slow-growing tropical rhizome, [nettle](https://plants.ces.ncsu.edu/plants/urtica-dioica/) favors moist soil, [valerian](https://plants.ces.ncsu.edu/plants/valeriana-officinalis/) favors cool moist sites, and [wormwood](https://plants.ces.ncsu.edu/plants/artemisia-absinthium/) tolerates drier soils. [American ginseng](https://www.fs.usda.gov/Internet/FSE_DOCUMENTS/stelprdb5424463.pdf) is a woodland specialist with harvest pressure. The numbers represent relative availability in play and do not measure extinction risk or real-world drying time.

## Resource packs

All paths below are relative to `assets/rootandremedy/textures`. The default sprites are 16×16. The growth sequence uses `block/herb/<name>_0.png`, `_1.png`, `_2.png` and `block/herb/<name>.png`. Pots share the mature sprite.

Fresh and dried cuttings use `item/herb/<name>.png` and `item/herb/<name>_dried.png`. Keep the stem near the lower left, around pixel (4, 13), so the rack can tie the sprig upside down. Give both versions the same outline so their colors blend smoothly on the rack.

Ground items use `item/ground/<name>_<grade>.png` and `item/ground/<name>_<grade>_dried.png`. The `rootandremedy:ground` model predicate returns 0 for whole herbs, 0.25 for coarse, 0.5 for medium and 0.75 for fine. The separate `rootandremedy:dried` predicate returns 1 for finished dried herbs. Put dried overrides after fresh ones at each grade because Minecraft takes the last matching model.

### Vanilla and modded ingredients

A normal poppy keeps its red flower. Once a poppy is dried or ground, the client uses the active pack's petals, foliage and shading to color the result. The rack fades the fresh sprite toward the dried one. The three grind shapes share a palette, with secondary flecks to distinguish similar flowers. This applies to items carrying Root & Remedy's preparation components. An integration that gives back a separate item keeps that item's own model.

The client reads the standard item sprite layers and their tints on first use and caches up to 512 prepared models. Reloading resources clears the cache. Whole dried items sample up to 128×128 pixels. Ground results use 16×16 sprites. Animated inputs use a single frame. An item with a custom renderer or missing sprite keeps its original appearance unless a prepared texture is supplied.

To supply an exact sprite, put a PNG under `assets/rootandremedy/textures/item/prepared/<namespace>/<item>/`. The file can be `dried.png`, `coarse.png`, `medium.png`, `fine.png`, `coarse_dried.png`, `medium_dried.png` or `fine_dried.png`. The override applies only to that state. Keep dried outlines consistent with fresh sprites for a smooth rack transition.

| Example pack file | Result |
| --- | --- |
| `assets/rootandremedy/textures/item/prepared/minecraft/dandelion/fine.png` | Fine dandelion powder made from a fresh flower |
| `assets/rootandremedy/textures/item/prepared/farmersdelight/onion/coarse_dried.png` | Coarse dried onion |

These paths change appearance only. Processing times and eligible items are set by the server's datapacks.

## Tea service

The teacup and glazed mug use the same dimensions. Their handle and rim artwork is in `block/teaware/tableware.png`. Change the glazes in `block/teaware/porcelain.png` and `block/teaware/celadon.png`. The liquid uses `block/teaware/infusion.png` as a neutral shading map, tinted with the batch color.

Inventory items layer a vessel, a tinted drink mask and a garnish. Keep the opening in `item/teacup.png` aligned with `item/drink.png`. The mug, tea glass and pitcher use `item/mug_drink.png`, `item/tea_glass_drink.png` and `item/jug_drink.png`. Cups, mugs and single glasses use the same `item/tea_floating/<garnish>.png` for inventory and world rendering. Keep the sprig in columns 6–11 and rows 2–6, counting from zero. Pitchers use the upper left 6×4 pixels of `item/tea_<garnish>.png`. Keep pitcher stems clear of the glass. New recipes without a matching garnish use the plain vessel and their recipe color.
