# Living Villages

Living Villages is an experimental Minecraft Java Edition mod. Villagers harvest wood, build homes, stand guard, mine stone and grow wheat. Use a new world or a copy of an existing world for your first run. Workers change blocks around their homes and work sites.

## Project status

The prototype targets Minecraft Java Edition 26.3, NeoForge 26.3.0.88 and JDK 25. Run `gradlew.bat build` on Windows or `./gradlew build` on Linux. Run `gradlew.bat runGameTestServer` to check the mod in a test world. The server profiler includes a `livingvillages` section.

## Installation

1. Install Java 25 and NeoForge 26.3.0.88 for Minecraft 26.3.
2. Put `build/libs/livingvillages-0.3.1.jar` in the `mods` folder of the server and each client. For a single-player world, install it on the client.
3. Start a test world. Place a lumberjack's chopping block near an unemployed adult villager in a flat area with oak trees. Leave space for the plot and its entrance. Wait for work hours.
4. The worker makes a wooden axe for levels 1–3. Put a stone axe in the personal chest for level 4, a copper axe for level 7, an iron axe for level 10 and a diamond axe for level 13. A better axe works at any level. Use new, unnamed and unenchanted axes.
5. Supply a straw bed for level 2 and torches for level 3. See the [house supplies](docs/BLUEPRINTS.md#lumberjack-supplies) for later levels. Shears help gather leaves. The last lumberjack house is level 16.

## Miners and wheat farmers

Place a miner's workbench or a wheat farmer's mortar near an unemployed adult to recruit the matching profession. A village builder can build the first miner and wheat farmer houses before anyone is available to move in. New orders require the matching work block. Workers replace legacy work blocks in older homes when materials are available. Leave flat space and an open route on the village outskirts. The mining house needs 18 by 18 blocks, the farming house needs 9 by 9, and each worker needs a separate work chunk.

The lumberjack can craft all three work blocks. Put a wooden axe above any log for the chopping block, a wooden hoe above a composter for the mortar, or a wooden pickaxe above a row of three planks for the miner's workbench.

Put house materials in village chests. Lumberjacks use their workshop recipes to make missing parts for open house orders. A free lumberjack or miner takes the order when the supplies are available, then gathers any dirt the plan calls for. A founding miner can gather wood and craft a first pickaxe before building a house. Give a miner a stone pickaxe to reach level 5. Miners work in an open quarry, use a furnace and can make sandstone for desert homes. Wheat farmers irrigate and sow a nearby field, then put harvested crops in their chests.

## Villages and guards

The first completed house sets the village wood, name and banner. Open the residents tab on the house sign to see the local name and banner. Build two nearby homes and upgrade one to level 6. The second bed and fletching table provide a place for an archer. Two adults need one food item between them to have a child. Children grow up in three to five game days.

Put sticks, string, flint, feathers, apples and a wooden sword in village house chests. Archers gather ingredients and craft at their own table. They patrol when no guard post is available.

Craft a post with seven planks, black wool in the center and an iron ingot below the wool. Place it flush with the floor and keep two blocks clear above it. Right-click with a bow or crossbow to assign an archer. Spears and swords mark posts for future guards and knights. Breaking the block clears its assignment.

### Prototype choices

- New homes join the nearest village whose 3 by 3 chunk work area overlaps theirs. Each resident searches registered house chests in reach of their work area.
- Shifts start at 22:00, 06:00 and 14:00. New archers join the smallest shift, with nights first in a tie. Archers aim for 16 arrows, retry supply searches after about 200 ticks and unload into the last chest in the house plan. They wear the same outfit as lumberjacks.
- A wall at eye level blocks a watch direction. A solid surface or a partial block with a collision shape counts as a wall.
- A threat, restart or an absent partner cancels an unfinished meeting. The adults keep their food. A child's age follows the world clock even when the home chunk is unloaded.

See the [roadmap](docs/ROADMAP.md) and [manual checks](docs/TESTING.md#manual-checks-for-031) for the 0.3.1 acceptance scenarios.

Residents wear an armband in the village color. Beds and seat carpets use the same color. Any bed or wool carpet works without extra dye. Spawn eggs use the local biome appearance. Find the guard post under Functional Blocks in Creative mode.

Adult lumberjacks wear a checked shirt, leather straps and a plain stitched apron. Their saved villager type selects one of seven outfits. Walking into a different biome keeps the same clothes. To rebuild the 64 × 64 texture layers, run `java tools/LumberjackSkins.java` from the project root using JDK 25.

Adult miners have seven biome outfits with a headlamp. Their saved villager type selects the outfit. Run `java tools/MinerSkins.java` to rebuild the miner textures.

Residents stand next to a chest to open it. At a workbench they use personal storage directly. The base crafting time is ten ticks per recipe before efficiency and hunger adjustments.

## Controls

F6 shows the English village name at the top left and shortcuts at the top right. Hold **F6** and press **0** for blue house footprints, orange road strips, green work areas and a pink center marker.

During construction and upgrades, F6+1 shows neutral room floors and a preferred route to the planned entrance. Workers avoid vertical trapdoors in windows.

Hold **F6** and press **2** for a north-up population density map. White marks your position and pink marks the saved center. The number shows density at your feet. Blue marks the 1–16 range that lumberjacks look for at the middle of a new plot. The workbench search still covers 16 blocks. Existing plots stay in place.

Press **F6** to show nearby workers and their workstations, chests and sleep positions in matching colors. An English activity label replaces the name. Right-click a house sign to see upgrade progress and the resident. Scroll the materials list to see more items.

Hold **F6** and press **1** to toggle the walking map. Press F6 alone to hide all overlays. The map shows the nearest floor at each position in a 25 by 25 square around you. Green means preferred, yellow means neutral and red means less preferred. Only special workers survey the terrain. Each worker covers an 8 by 8 window from three blocks below its feet to three above. The overlay reads shared cached surfaces. Each dimension saves up to 1,024 surveyed sections (8 × 8 × 8 blocks each) with the world. Older worlds start with an empty map. Blank cells have no recorded walking surface. Block changes invalidate affected cells until a worker is nearby. Furniture appears red and has a high path cost. Outside, red also marks cells next to tall walls, posts and trees. Plot edges carry no penalty. Indoor floors stay neutral. Stairs, the doorway and the straight approach from the road appear green.

Workers collect loose items within three blocks. During leisure walks they search up to nine blocks away, stop to look around for two to six seconds, then explore another sector. Items with a pickup delay or another owner's restriction stay on the ground.

The lumberjack keeps up to one stack each of wooden slabs and stairs per chest block. Logs and planks still use two stacks each per chest block. Building supplies take priority.

Lumberjacks and archers retreat at half health or below. They resume their duties only at full health. An archer can leave a guard post to recover and return during the same shift.

## Testing and settings

Run `gradlew.bat runGameTestServer -Pscenario=cycle` for the outdoor test or `gradlew.bat runGameTestServer -Pscenario=profile` for a short server benchmark. Run them one at a time. The [two-process restart test](docs/TESTING.md) checks saved work after a server shutdown.

Use JVM options on the server, for example `-Dlivingvillages.stock=12`. These are prototype defaults.

| Property after `livingvillages.` | Default | Meaning |
| --- | --- | --- |
| `bedtime` | 21 | Earliest bedtime, followed by a random offset of zero to two hours |
| `greetingTicks` | 40 | Pause after a right click, in ticks |
| `stock` | 8 | Base target for other common supplies |
| `hunger` | 16000 | Eating threshold out of 24000 energy units |
| `radius` | 12 | Threat search distance in blocks |
| `operations` | 32 | Maximum background steps per server level per tick |

## Project files

- Use the [source map](docs/PROJECT.md) to find each feature.
- Read the [test report and limits](docs/TESTING.md) before playing.
- See the [blueprint format](docs/BLUEPRINTS.md) for all eleven houses.

- Read the [game design document](docs/GDD.md) for the rules of the first prototype and the questions that still need answers.
- Read the [roadmap](docs/ROADMAP.md) for the planned steps and how to check each one.
- See the [changelog](CHANGELOG.md) for changes to the project.
- See [AGENTS.md](AGENTS.md) for instructions for coding agents.

The design document and roadmap are in Russian. Both are based on revision 0.42 from December 16, 2026.
