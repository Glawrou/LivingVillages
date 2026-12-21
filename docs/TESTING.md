# Prototype checks

Recorded results predate the December 17 changes to worker behavior, storage, building and rendering. These changes have only been compiled.

Use JDK 25 and run each command from the repository root. The GameTest server creates a test world under `run`. Only one scenario should use it at a time.

| Command | Coverage |
| --- | --- |
| `gradlew.bat runGameTestServer` | Job competition, saved identity, schedules, territories, harvesting, recipes, chest and bench recovery, hut cost, interrupted building supplies, wall and door repair, tool selection, food, danger responses, ownership, replay accounting, changed trees and a saved queue of planting positions |
| `gradlew.bat runGameTestServer -Pscenario=cycle` | An unemployed villager, one crafting table and a grove. The test holds the clock in working hours, saves and reloads the worker during construction, damages a finished wall and supplies a stone axe after the repair. It checks the second house and temporary storage cleanup. |
| `gradlew.bat runGameTestServer -Pscenario=catalog` | Builds the lumberjack houses in order with supplied materials and navigation disabled. Checks the plan, chest capacity, sign type, translation arguments and untouched ore. An ore in the future basement must stop the upgrade before dismantling or spending planks. |
| `gradlew.bat runGameTestServer -Pscenario=supply` | Simulates log deliveries and external supplies for all levels. The workshop crafts the wooden parts and carries surplus into the next upgrade. Navigation is disabled. |
| `gradlew.bat runGameTestServer -Pscenario=capacity` | Two full temporary chests, protected building supplies, paid expansion and a full destination during cleanup |
| `gradlew.bat runGameTestServer -Pscenario=daily` | Ground and bed sleep, healing, waking, rain and thunder, eating, the daily apple limit, the death drop and ownership of both inherited chests |
| `gradlew.bat runGameTestServer -Pscenario=terrain` | An uneven site, an unexpected chest in the way, a saved grading cursor and a check that each fill uses real dirt |
| `gradlew.bat runGameTestServer -Pscenario=absence` | Loads a remote plot, removes the test tickets, waits for the worker and chunk to unload, advances game time by two days and reloads. The saved worker builds the first home from stored parts without spending health or food. |
| `gradlew.bat runGameTestServer -Pscenario=profile` | A growing group on a flat 48 by 48 test site. The server adds workers, lets them settle for 220 ticks per group and reports the last 100 ticks. |

Append 0, 1, 2 or 3 to the scenario name to test a specific rotation. For example, `gradlew.bat runGameTestServer -Pscenario=cycle0` checks the original template orientation. The other numbers rotate the house clockwise in 90-degree steps.

All four rotations reached the second house in separate runs. The outdoor save check serializes the entity in the running server.

## Restart during replay

Run these commands in order. Each command starts a separate Minecraft GameTest process. The second command requires a successful first run.

1. `gradlew.bat runGameTestServer -Pscenario=checkpoint` creates a test plot, an owner and a chest with 32 reserved logs and three extra logs. It spends 20 of 60 pending work ticks and shuts down after making four planks.
2. `gradlew.bat runGameTestServer -Pscenario=resume` copies the saved overworld into a fresh test world before loading the region. It checks the worker UUID, profession, registered land, 34 logs, four planks and 40 remaining work ticks. The final inventory must contain 32 logs and exactly 12 planks. Extra replay must do nothing. Health and hunger must stay unchanged.

GameTest resets the folders `run/lv-test-checkpoint` and `run/lv-test-resume` on their respective runs. Keep personal worlds outside those folders. The fixture uses temporary player tickets for the saved region. A separate boundary check verifies that a partially loaded area consumes no pending work and leaves the neighboring chunk unloaded. This test exercises a normal server shutdown. An interrupted disk write remains untested.

## Server sample on 2026-12-16

Minecraft 26.3, NeoForge 26.3.0.88, Microsoft OpenJDK 25.0.4 on Windows. These are short GameTest measurements of the whole test server. Heap usage includes other server data and varies with garbage collection.

| Workers | Plots assigned | Mean ms per tick | 95th percentile ms | Used heap MiB |
| --- | --- | --- | --- | --- |
| 1 | 1 | 0.77 | 1.39 | 514 |
| 10 | 10 | 1.00 | 1.24 | 585 |
| 50 | 26 | 3.37 | 4.70 | 410 |

The last group ran out of flat space. Some workers were still searching. This sample does not measure 50 mature farms or long-term memory use.

## Client model checks

Run `gradlew.bat runClient -PclientCheck=en_us` and `gradlew.bat runClient -PclientCheck=ru_ru` separately. Each starts Minecraft in its own directory, checks the loaded name, sign text and line widths for every level, profession texture, baked models and right-hand item transform, logs `LV_CLIENT_PASS` and exits. The test class is excluded from the release JAR.

The English client resolved the name as Ivan Oakwood. The Russian client resolved the same keys as Иван Дубов. Both checked walking, swinging, eating, sleeping and the folded arms of ordinary villagers. These checks do not open a multiplayer connection.

## Two clients in one world

After Gradle has downloaded the game assets, run `pwsh -File tools/check_pair.ps1` from the repository on Windows. The script runs two Minecraft processes and needs local TCP port 25763. Each run creates a fresh world under `run/pair-en_us/saves`. The server accepts connections only on the loopback address. Keep the test windows open until they exit. Logs are under `build/pair`.

The English host and Russian guest read the same worker UUID, visible name, regular sign and hanging sign. The guest interacts with the worker. The server changes the displayed axe after receiving the greeting. Both clients check the final render state for a pose and held item and verify that trade did not open. This fixture uses a stationary worker. The model test above covers movement. Both client test classes are excluded from the mod JAR.

## Checks in a real world

Use two clients with English and Russian selected. Compare names, arm movement, sleeping, food, and the reaction to a right click. Save and restart during construction. Leave the area for several game days, return from one side, then verify supplies and blocks after another restart. Repeat with missing materials, an occupied repair position and a full chest.

## Known limits

- Storage moves from the yard to the house. The catalog test supplies all materials directly. Autonomous outdoor construction is tested through level 2. Grading supports one-block differences in soil height and up to 48 edits per site. The worker skips water, rock cuts, deeper holes and sites with too little dirt.
- Tree surveys check up to eight positions per step and trace the leaf distance from connected logs. The test covers a 2 by 2 trunk, a branch, a neighboring trunk and player-placed leaves. Surveys skip oversized trees above 384 logs or 1,536 leaves.
- The replay budget is saved with the worker. Replay checks the current blocks and containers and waits for the whole work area to load. Growth attempts use the random tick speed and saved planting positions. Replay visits one seedling per step and skips replaced blocks. It caps the backlog at 128 attempts per position. There is no cross-chunk transaction journal for crashes during a world save.
- Temporary storage starts with at least two chests and can expand to 20 in the work yard. A full destination keeps remaining items in storage until space is available. Imported village houses are disabled.

<a id="manual-checks-for-030"></a>

## Manual checks for 0.3.0

| Scenario | Expected result |
| --- | --- |
| Upgrade a copy of a 0.2.3 world | Existing houses, residents, assigned beds and chest items survive the first load. Verify lumberjack upgrades at levels 7, 10 and 13 with copper, iron and diamond axes. |
| Build lumberjack levels 12–16 | The archer keeps a bed and work table. Beds and carpets use the village color, while glass and terracotta keep their original color. A resident puts books on a personal shelf and stores overflow in a chest. |
| Claim a miner's work site | Place one miner's workbench near two unemployed adults and check that only one takes the job. Destroy the block or restart the world and check that the resident keeps the profession. |
| Recruit and build | Let a founding miner gather wood and craft the first pickaxe. Two free builders take at most one order each. Remove a needed item, then return it and watch the builder resume. |
| Shared paths | Give each profession a route to a chest through a doorway and around a blocked approach. Check that the resident walks to a valid spot beside the chest and can resume work after the route opens. |
| Restart a building order | Save after supplies have left a chest and again halfway through placing blocks. Reload and verify the cursor, remaining materials, owner and chest contents. Check the same behavior if a builder dies and another continues. |
| Work the quarry | A miner drops down the open steps, keeps the required digging tool in the bag, and adds real drops to the bag. Check that ore above the pickaxe's grade and a wet face stop digging. In a desert village, check sand collection, sandstone production and the sandstone parts of both new house types. |
| Work the wheat field | With no seeds, the farmer starts with one seed. Check the water source, preparation, sowing, mature wheat drops and storage. Confirm that a farmer flees a monster and that a miner can defend with a wooden sword. |
| Change owners and load boundaries | A new worker of the same job takes over a vacant house. Existing goods remain in the chests. Unloading the work chunk pauses changes until that chunk is available again. |

<a id="manual-checks-for-031"></a>

## Manual checks for 0.3.1

| Scenario | Expected result |
| --- | --- |
| New lumberjack houses | Check dirt paths at levels 1–5, a bed at level 2, torches at level 3 and hay bales at level 6. |
| Paths with different tools | A lumberjack and a miner can each shape path tiles from dirt or grass while building. Check both tools and empty hands. An unsuitable tile is skipped and the house can still finish. |
| Load a 0.3.0 world | A finished house keeps its layout until its next upgrade. A house with work in progress finishes the old plan and uses the updated catalog for the next upgrade. Check that the benches, chests and assigned beds are retained or moved by the normal upgrade process. |
| Straw beds | A regular bed does not meet the level 2 lumberjack house requirement. Supply a straw bed and watch the resident sleep and wake twice. Both halves remain in place and the bed becomes available after waking. |
| Build without dirt in storage | Supply the other items for a miner or wheat farmer house and leave village chests without dirt. The builder takes the order, gathers dirt and places dirt or grass blocks as shown in the plan. Check a ledge and a flat site with a one-block-deep pit. If the builder stops at the block's edge, it should step back and dig. An entity standing above the block still prevents digging. |
| Build the lowest dirt layer | Build miner and wheat farmer houses at level 1. Check that the dirt and grass at local Y 20 appear directly above ground. |
| Excavate a house foundation | Load a builder standing above a block it needs to remove for the foundation. Check that it steps off the block and continues building. Another entity standing there should still hold up excavation. |
| Save a planned wheat house road | Start a wheat farmer house order. Check the density, space between the houses and field reservation. Use F6 + 0 to check that the route uses 3 × 3 sectors aligned with the village grid and avoids existing plots and water. Reload and check the same route. Load an older one-block plan and verify that it is replanned without moving either house or changing any road blocks. |
| Build on a wooded site | Put natural trees on the site, within two blocks beyond the site edge, and farther away. Verify that builders clear the first two groups before construction, and leave the farther tree and trees rooted on another reserved plot. Check a lumberjack home and a miner or wheat farmer order. |
| Build before assigning a resident | Start a village with a lumberjack as its only resident and supply the house materials. Verify that the builder reserves sites and finishes both first houses. Save midway and reload. Check that each completed house keeps its free work site. |
| Assign the wheat farmer | Place a regular composter near unemployed adults away from any wheat farmer's house. Check that the block does not assign a profession. Bring an unemployed adult to the village with a finished wheat farmer's house and check that the adult moves in and gets the job. |
| Refill work blocks | Leave the lumberjack with slabs and planks and no spare work blocks in storage. Check that the lumberjack crafts one composter and one crafting table and refills each when it is used. |
| Craft wooden work blocks | Use another wood species for the chopping block and mixed planks for the miner's workbench. Check player crafting and lumberjack crafting from logs, including the tools and composter. Check that the chopping block moves intact and the new houses use their own work blocks. |
| View miner outfits | Recruit adult miners with the seven villager types. Check the headlamp, hood or headband, coat, and boots against the matching type. Walk one miner into a different biome and verify that its outfit stays the same. |
| Recruit at work blocks | Place the three new blocks near unemployed adults. Check that each assigns the matching job. Repeat with the old blocks and check that the adults stay unemployed. Load older occupied and vacant houses and supply the new work blocks for replacement. |
| Change the sign language | Read both sides of a hanging house sign in one language, switch language from the client menu, and read both sides again. Check existing signs and newly placed signs. |
| Keep slab and stair stock within one stack | Leave a worker with one chest and no construction orders. Verify that ordinary crafting stops before exceeding one stack of each wood slab and stair type. Repeat with a double chest and check the construction order exception. |
| Craft missing house parts | Leave a wheat farmer house order short of two chests and two trapdoors. Supply logs and check that the lumberjack makes planks and the missing parts, then takes the order. With another house order waiting, check that materials already in village storage count toward its bill. |
| Load an old wheat farmer's order | Load a world with an order waiting for an old composter. Verify that the lumberjack crafts a mortar and the order uses it. In a completed house, check that the builder replaces the old composter once the mortar is supplied. |
| Run a resident work command | Call the shared API for each profession. Check breaking by position and type, walking to pick up items, felling a marked tree and placing a block. Check an adjoining protected plot and a failed placement that leaves the item in the bag. |
| Clear and level an area | Use a site with a tree, flowers, snow, a raised patch and an open pit. Check the area boundaries and ensure grading clears 20 layers above the chosen floor and fills the open pit with available dirt. |
| Guide a player and return to work | Stop following the guide. Check that the villager waits at about five blocks and resumes when the player comes within two blocks. Cancel a guide or terrain command and check that normal work resumes. |
| Avoid drops and liquid edges | Compare two-block and three-block drops on the F6 + 1 map. Check red cells on the three-block edge and along water and lava. Give the resident a dry route farther from the edge, then fill the gap and check that the map updates. |
