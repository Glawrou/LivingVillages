# Prototype house templates

The mod reads three gzip-compressed NBT files. They are in [the structure folder](../src/main/resources/data/livingvillages/structure). The files are named `house1.nbt`, `house2.nbt` and `house3.nbt`. Replace the files before building the mod. Changes to a template also affect repairs in existing worlds. Use a separate test world.

| Field | Format |
| --- | --- |
| `size` | Three integers in X, Y, Z order. The base must be square, 3 to 9 blocks wide. Maximum height is 12 blocks. |
| `palette` | List of compounds with a Minecraft 26.3 `id` and optional `properties`. Use oak planks, slabs and doors. |
| `blocks` | List of compounds with a local `pos` and a zero-based palette index in `state`. Each position may occur once. |
| `entry` | Local position of the lower door block. |
| `bench`, `storage`, `bed` | Reference positions in these samples. The prototype uses fixed outdoor workstations. It can use a bed already assigned by Minecraft. |

List the floor first, then walls, roof and both door halves in order. Leave air out of the list. Each block costs one matching item. The upper door half uses the same item as the lower half. The builder rotates the house around the center of its base and replaces oak with local wood.

The home occupies nine 3 by 3 cells. Coordinates are relative to the 9 by 9 house before rotation. The table and chest use offsets (1, 0, 10) and (3, 0, 10). Temporary chests use the three rows behind the house. Three rows in front of the entrance are reserved for a future road. The mod does not place road blocks.
