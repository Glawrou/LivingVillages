# House blueprints

The mod includes three house series built in Minecraft 26.3.

| House | Levels | Size |
| --- | --- | --- |
| Lumberjack | 1–16 | 9 × 40 × 9 |
| Miner | 1, 2, 3, 5 | 18 × 40 × 18 |
| Wheat farmer | 1–6 | 9 × 40 × 9 |

Allow 9 by 15 blocks for a lumberjack house with its road strip and rear work yard. A miner reserves a separate quarry chunk. A wheat farmer reserves four nearby 9 by 9 plots, each with a one-block perimeter for fencing. The miner advances from level 3 to level 5 because the catalog has no level 4 file.

## Import

Keep the original files in a separate folder. Use the names `wood_man_house_level_N.nbt`, `miner_house_level_N.nbt` and `wheat_farmer_house_level_N.nbt`. From the repository root, run the commands for the series you want to import.

~~~powershell
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession wood_man
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession miner
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession wheat_farmer
~~~

The [importer](../tools/import_houses.py) checks dimensions and the sign count before writing compressed copies to [the structure directory](../src/main/resources/data/livingvillages/structure). The lumberjack command imports all 16 levels. The [legacy catalog](../src/main/resources/data/livingvillages/structure/legacy) lets a house from 0.3.0 keep its layout until the next upgrade. Work already in progress finishes with the plan it started with.

Local Y 20 is the first layer above ground. The loader uses the house size and rotates positions and states with the entrance. It checks the block list, positions, door, sign, workstation and chests. It maps oak to the village wood. In new desert houses, masonry replaces logs, planks, slabs and stairs. The crafting table, composter, and furnace mark workstation positions in author files. House plans use a chopping block, mortar, and miner's workbench at those positions. Existing houses replace the original work blocks when the village has the materials. Straw beds use their own item and keep their original color. Residents can sleep in them repeatedly.

Lumberjack levels 1–4 contain a floor one block below the surface and no underground air. Level 5 has 29 underground air blocks. Levels 6–11 have 47 each. Their deepest building blocks are five blocks below the surface. The worker follows these shapes without excavating the whole lower half.

The importer drops natural ground, ores, outdoor air, entities and block entity data. It keeps dirt and grass blocks starting at local Y 20, where they form parts of the house. It also keeps basement air, dirt paths and other building materials. Builders clear natural trees rooted on the site or in the five-block strip around it. During construction they remove natural leaves from blueprint cells. Builders shape path tiles from soil already on the site. They can do it with any tool or with empty hands. A tile on unsuitable ground is skipped.

The workbench and personal storage move from the yard to the saved positions. Levels 1–6 use wall signs and levels 7–16 use hanging signs. The server writes translation keys and a level number. Each player sees their own language, with English as the fallback.

## Lumberjack supplies

The table shows full blueprint totals. Right-click the house sign for the next upgrade cost. Matching parts stay in place and recovered materials reduce the cost. Allow extra planks for temporary storage. The worker reuses the workbench and existing chests. Each double chest counts as two blocks. The worker can craft wooden parts, regular signs, ladders and extra chests. One bed item covers both halves. Beds and wool carpets of any color work. They take the village color without using dye. Give the worker shears for leaves or supply the leaves yourself. Hanging signs and leaves must match the local wood.

| Level | Chest blocks | Other supplies |
| --- | --- | --- |
| 1 | 2 | None |
| 2 | 2 | 1 straw bed |
| 3 | 4 | 1 straw bed and 9 torches |
| 4 | 4 | 64 cobblestone, 10 torches and 1 straw bed |
| 5 | 4 | 85 cobblestone, 10 torches and 1 bed |
| 6 | 6 | 115 cobblestone, 10 torches and the common items below |
| 7 | 6 | 120 cobblestone, 10 torches, 1 hanging sign and the common items below |
| 8 | 6 | 162 cobblestone, 1 cobblestone stair, 5 leaves, 10 lanterns, 1 hanging sign and the common items below |
| 9 | 8 | 185 cobblestone, 1 cobblestone stair, 57 leaves, 14 lanterns, 1 hanging sign and the common items below |
| 10 | 8 | 104 cobblestone, 1 stone stair, 45 leaves, 14 lanterns, 1 hanging sign and the common items below |
| 11 | 8 | 104 cobblestone, 1 stone brick, 1 stone stair, 145 leaves, 20 lanterns, 1 flower pot, 1 dandelion, 1 hanging sign and the common items below |

Levels 6–11 also need 2 beds, 1 fletching table and 5 hay bales each.

Levels 12–16 add glass panes, extra storage, upstairs beds and fletching tables. One archer seat is assigned per house. Levels 14–16 add bookshelves, and the last two levels add terracotta and stripped logs. Level 16 also needs deepslate and chiseled masonry. Check the house sign for the next upgrade cost.

## Miner and wheat farmer supplies

The first miner house needs local logs, a door, trapdoors, a sign, two chests and a miner's workbench. The first wheat farmer house needs local logs, a door, trapdoors, a sign, two chests and a wheat farmer's mortar. Both have dirt walls and use grass blocks in parts of their design. The plans keep dirt and grass from local Y 20 up, including Y 20. Builders gather the dirt after taking the order. The same dirt can build both kinds of block. Upgrades add beds, roof blocks, fences and lighting. Wheat farmer upgrades use hay bales. Check a finished house's sign for the next upgrade cost.
