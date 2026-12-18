# Lumberjack homes

The mod includes eleven homes built in Minecraft 26.3. Each occupies nine 3 by 3 cells. Allow 9 by 15 blocks for the house, a three-block road in front and a three-block work yard behind it. The footprint rotates with the entrance.

## Import

Keep the original files in a separate folder. Name them wood_man_house_level_1.nbt through wood_man_house_level_11.nbt. From the repository root, run the following command with the path to that folder.

~~~powershell
uv run --no-project --with nbtlib python tools/import_houses.py "C:\path\to\structure"
~~~

The [importer](../tools/import_houses.py) checks the dimensions and sign count of all eleven files before writing compressed copies to [the structure directory](../src/main/resources/data/livingvillages/structure). Build the mod again after import.

Each file measures 9 by 40 by 9 blocks. Local Y 20 is the first layer above the ground. The loader subtracts 20 from the height and rotates positions and block states around X 4, Z 4. It replaces oak with the local wood family. The loader checks the block list, positions, door, sign, workbench and chests.

The first four source files contain a floor one block below the surface and no underground air. Level 5 has 29 underground air blocks. Levels 6–11 have 47 each. Their deepest building blocks are five blocks below the surface. The worker follows these shapes without excavating the whole lower half.

The importer drops natural ground, ores, outdoor air, entities and block entity data. It keeps the basement air below Y 20 and the building materials, including cobblestone, stairs and stone bricks. Ordinary stone and dirt always count as terrain. Use a distinct building block for intentional masonry. The builder digs only where the plan calls for a block or basement space. An ore in the way stops the upgrade before the worker takes down the old house. The worker never recreates ore from the source world.

The workbench and personal storage move from the yard to the saved positions. Levels 1–7 use wall signs and levels 8–11 use hanging signs. The server writes translation keys and a level number. Each player sees their own language, with English as the fallback.

## Supplies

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
