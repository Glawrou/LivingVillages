# House blueprints

The mod includes three house series built in Minecraft 26.3.

| House | Levels | Size |
| --- | --- | --- |
| Lumberjack | 1–16 | 9 × 40 × 9 |
| Miner | 1, 2, 3, 5 | 18 × 40 × 18 |
| Wheat farmer | 1–6 | 9 × 40 × 9 |

Allow 9 by 15 blocks for a lumberjack house with its road and rear work yard. Miners and wheat farmers reserve a work chunk near their house. The miner advances from level 3 to level 5 because the catalog has no level 4 file.

## Import

Keep the original files in a separate folder. Use the names `wood_man_house_level_N.nbt`, `miner_house_level_N.nbt` and `wheat_farmer_house_level_N.nbt`. From the repository root, run the commands for the series you want to import.

~~~powershell
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession wood_man --from-level 12
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession miner
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure" --profession wheat_farmer
~~~

The [importer](../tools/import_houses.py) checks dimensions and the sign count before writing compressed copies to [the structure directory](../src/main/resources/data/livingvillages/structure). The lumberjack command above imports levels 12–16 and leaves the release 0.2 plans for levels 1–11 in place. Build the mod again after import.

Local Y 20 is the first layer above ground. The loader uses the house size and rotates positions and states with the entrance. It checks the block list, positions, door, sign, workstation and chests. It maps oak to the village wood. In new desert houses, masonry replaces logs, planks, slabs and stairs. The miner uses a furnace. The loader maps the wheat farmer's composter to a field composter. Imported straw beds use Minecraft bed blocks and take the village color.

The first four source files contain a floor one block below the surface and no underground air. Level 5 has 29 underground air blocks. Levels 6–11 have 47 each. Their deepest building blocks are five blocks below the surface. The worker follows these shapes without excavating the whole lower half.

The importer drops natural ground, ores, outdoor air, entities and block entity data. It keeps the basement air below Y 20 and the building materials, including cobblestone, stairs and stone bricks. Ordinary stone and dirt always count as terrain. Use a distinct building block for intentional masonry. The builder digs only where the plan calls for a block or basement space. An ore in the way stops the upgrade before the worker takes down the old house. The worker never recreates ore from the source world.

The workbench and personal storage move from the yard to the saved positions. Levels 1–7 use wall signs and levels 8–11 use hanging signs. The server writes translation keys and a level number. Each player sees their own language, with English as the fallback.

## Lumberjack supplies

The table shows full blueprint totals. Right-click the house sign for the next upgrade cost. Matching parts stay in place and recovered materials reduce the cost. Allow extra planks for temporary storage. The worker reuses the workbench and existing chests. Each double chest counts as two blocks. The worker can craft wooden parts, regular signs, ladders and extra chests. One bed item covers both halves. Beds and wool carpets of any color work. They take the village color without using dye. Give the worker shears for leaves or supply the leaves yourself. Hanging signs and leaves must match the local wood.

| Level | Chest blocks | Other supplies |
| --- | --- | --- |
| 1–3 | 1, 2, 4 | None |
| 4 | 4 | 64 cobblestone, 8 torches, 1 bed |
| 5 | 4 | 86 cobblestone, 8 torches, 1 bed |
| 6 | 6 | 115 cobblestone, 8 torches, 2 beds, 1 fletching table |
| 7 | 6 | 120 cobblestone, 8 torches, 2 beds, 1 fletching table |
| 8 | 6 | 162 cobblestone, 1 cobblestone stair, 24 leaves, 8 lanterns and the common items below |
| 9 | 8 | 185 cobblestone, 1 cobblestone stair, 61 leaves, 13 lanterns, 1 carpet and the common items below |
| 10 | 8 | 104 cobblestone, 1 stone stair, 49 leaves, 13 lanterns, 1 flower pot, 1 dandelion and the common items below |
| 11 | 8 | 104 cobblestone, 66 stone bricks, 1 stone stair, 149 leaves, 19 lanterns, 1 flower pot, 1 dandelion and the common items below |

Levels 8–11 also need 2 beds, 1 fletching table and 1 hanging sign each.

Levels 12–16 add glass panes, extra storage, upstairs beds and fletching tables. One archer seat is assigned per house. Levels 14–16 add bookshelves, and the last two levels add terracotta and stripped logs. Level 16 also needs deepslate and chiseled masonry. Check the house sign for the next upgrade cost.

## Miner and wheat farmer supplies

The first miner house needs local logs, a door, trapdoors, a sign, two chests and a furnace. The first wheat farmer house needs local logs, a door, trapdoors, a sign, two chests and a field composter. Upgrades add beds, roof blocks, fences and lighting. Wheat farmer upgrades use hay bales. Check a finished house's sign for the next upgrade cost.
