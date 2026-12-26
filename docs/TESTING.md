# Prototype checks

Recorded results below are historical. The 0.3.2 gameplay checks are pending. The author handles the manual acceptance checks below.

<a id="manual-checks-for-040"></a>

## Manual checks for 0.4.0

The release candidate is awaiting gameplay acceptance. Use the [voice setup](../README.md#voice-conversations-with-residents), a copy of a 0.3.2 world and two clients on the target Minecraft and NeoForge versions. Record the model files, native builds, OS and audio devices used.

| Check | Expected result |
| --- | --- |
| Voice disabled, Simple Voice Chat absent, or server permission off | The village loads and works. Check that the settings explain the missing client dependency or server permission. The microphone indicator and corresponding model processes remain off. |
| Push-to-Talk and voice activation | With Push-to-Talk released, speak to a resident and watch for a reaction. Press Push-to-Talk while the resident microphone is active and confirm the other client hears you. Repeat with voice activation and note when the other client hears the resident-directed phrase. |
| Capture devices | Select a device with **Next input** and check that its speech registers on the HUD. Where available, repeat with an input that offers only 44.1 or 48 kHz. Clear the device name to return to the system default. |
| Saved quarry on grass | Load a copy of `Тест поведения 6` and watch Lev Ruchyov during work hours. The miner can dig the grass block at `(-45, -1, -26)` and advance past quarry cell 4 without a world reset. |
| Resident diagnostics log | Open the world with logging off and verify that no journal is created. Enable **Resident diagnostics log**, then watch the miner with his house materials still missing. Check `<world save>/logs/livingvillages/residents.txt` for real and in-game timestamps, UUID, position, activity and the complete material shortfall. Disable logging, wait for the pending lines to flush and verify the file stops growing. |
| Gaze and range | Aim at a resident at three blocks and then just beyond that distance. Repeat with a wall or another entity in the way. Test quiet and normal speech within range. |
| Session cancellation | Walk beyond three blocks or put a barrier between the player and resident while speaking or during inference. Repeat by leaving the world, changing dimensions and disabling voice. The resident performs no late action. After ten seconds of silence, capture stays off until you look away and back. |
| Speech near the timeout | Begin a phrase just before ten seconds of silence elapse and finish it afterwards. The same resident can answer. Repeat while looking at another resident during the phrase. A sustained look at another resident between phrases can switch partners. |
| Gaze and armor context | Equip armor and look at a block for 1.3 seconds, glance at another for under one second, then tell a resident “Break this block.” Verify the first block is selected. Repeat while pointing during an open conversation, and with a natural tree and “Cut down this tree.” A replaced target, a protected block and a target older than 30 seconds must not be removed. |
| Voice orders | Try each group in the [voice command list](../README.md#voice-conversations-with-residents) in English and Russian. Check a gaze-selected player or creature, the speaker as a follow or guard target, PvP off, an absent item, placement against a selected face, and a terrain area spanning protected land. Confirm that a second player cannot replace the first player's active voice order. With the first player, look away and back at the busy resident, say “Return to work”, and confirm the order stops. Check `voice_result` for the tool, result and refusal reason. |
| Voice journal | Confirm the first line names the save. With the journal and **Log recognized speech** on, match `voice_input` and `voice_result` by session and line. The first includes the recognized sentence, armor points and target. The second includes the selected action and outcome. Turn off only the speech option and verify that later lines omit the sentence. |
| Tagged journal | Use a blocked construction site and a village house registration to check `[WARNING] [The villager]` and `[INFO] [Village]`. With a client using a missing Whisper file, check `[ERROR] [Speech recognition]` and `source=client` in the world journal and the exception in the client log. Restore Whisper, speak to a resident, then match `phrase_captured`, `voice_input` and `voice_result` by session, phrase and line. Repeat with logging disabled. |
| Village reputation | Look at a resident and use `/lvreputation` to check the default maximum. While looking at them, use `/lvreputation set @s -900000000` as an operator and confirm the Villain rank and the score in `voice_input`. Another player in the same village and the same player in a second village still see the maximum. Reopen the world and confirm all values. |
| Food context and safeguards | Give the resident two matching food items. In English and Russian, ask about food, ask to see it and ask for one. Check that the gift setting, available inventory space, one-unit reserve and per-resident cooldown are enforced. Ask for several items, requests unrelated to food and a gift without first asking to see it. Repeat with two players aiming at the same resident. |
| Food put away | Ask to see food, then let the resident put it back in their bag while the conversation stays open. Ask for one and check that only one matching unit leaves the bag. If fewer than two matching units remain in their hand and bag, the resident refuses. |
| Conversation pause | Approach a working resident and speak several sentences. Confirm that the resident shows the requested food and resumes work after ten seconds of silence. Repeat with a resident sleeping in a bed and on the floor. Speech and right-click greeting do not disturb them. A player hit can wake them. |
| Construction after sleep | Load a copy of `Тест поведения 7` during the first miner house order. Let Nikita Roshchin resume the order after sleep. He stands up and shows the current work stage, including when walking to the building point. Check that the order continues from its existing cursor. |
| Hunger and early bedtime | In a copy of `Тест поведения 7`, follow Nikita at zero energy with apples in his bag. On an active work shift check the `meal` line, the energy gain and the loss of one apple. Check that a stack of food in the main hand loses one unit per meal. Continue through a dry evening and check that the previous night's early-bedtime flag does not put him to sleep at 18:00 again. |
| Construction stall diagnostics | Keep an assigned builder from progressing for at least 600 ticks and check that a `no_progress` line includes the order ID and project cursor. Normal sleep and meals do not trigger the stall report. |
| Startup and recovery | Try single-player and a dedicated server with internet access off after installing files. Restart with a missing model or mic, stop one native process during play, then restore it by toggling the feature or reopening the world. Verify that the ordinary resident schedule continues during each failure. |
| CPU and model comparison | Use the same scene with Q4 and Q8. Enable `-Dlivingvillages.voice.timing=true` on the client to see milliseconds from the end of detected speech to the completed reply. Record first and repeated reply times, intent accuracy, memory of Minecraft and each native process, and server MSPT with zero, one and two players speaking. Record differences between the two variants. |

Use JDK 25 and run each command from the repository root. The GameTest server creates a test world under `run`. Only one scenario should use it at a time. Some fixtures still use the legacy crafting table, so their results do not verify recruitment at the chopping block.

| Command | Coverage |
| --- | --- |
| `gradlew.bat runGameTestServer` | Job competition, saved identity, schedules, territories, harvesting, recipes, chest and bench recovery, hut cost, interrupted building supplies, wall and door repair, tool selection, food, danger responses, ownership, replay accounting, changed trees and a saved queue of planting positions |
| `gradlew.bat runGameTestServer -Pscenario=cycle` | An unemployed villager, one crafting table and a grove. The test holds the clock in working hours, saves and reloads the worker during construction, damages a finished wall and supplies a stone axe after the repair. It checks the second house and temporary storage cleanup. |
| `gradlew.bat runGameTestServer -Pscenario=catalog` | Builds the lumberjack houses in order with supplied materials and navigation disabled. Checks the plan, chest capacity, sign type, translation arguments and untouched ore. An ore in the future basement must stop the upgrade before dismantling or spending planks. |
| `gradlew.bat runGameTestServer -Pscenario=voice` | Checks voice range, sleep and waking after a player hit, showing a requested apple, accepting and cancelling a follow order, excluding someone else's chest from the overlay and breaking the selected block. |
| `gradlew.bat runGameTestServer -Pscenario=supply` | Simulates log deliveries and external supplies for all levels. The workshop crafts the wooden parts and carries surplus into the next upgrade. Navigation is disabled. |
| `gradlew.bat runGameTestServer -Pscenario=capacity` | Two full temporary chests, protected building supplies, paid expansion and a full destination during cleanup |
| `gradlew.bat runGameTestServer -Pscenario=daily` | Ground and bed sleep, healing, waking, rain and thunder, eating, the daily apple limit, the death drop and ownership of both inherited chests |
| `gradlew.bat runGameTestServer -Pscenario=tradehomes` | Evening entry and floor sleep in both trade homes, the miner's front connection to an existing road, and grass removal within fields and quarry bounds |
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

- Storage moves from the yard to the house. The catalog test supplies all materials directly. The historical outdoor check reached level 2. Lumberjack plot surveys allow cuts or fills of up to two blocks per column and up to 96 changes across the site. Shallow water can be filled when the survey accepts it.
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
| Work the quarry | Put the miner above the next block to dig. It steps aside and collects the drops. Check that a blocked stair is retried after the approach opens, and that a shallow dirt quarry can use wooden stairs from the lumberjack. Save during excavation, reload, and check that digging and stair placement resume at their saved rows. Check that a wet face or ore above the pickaxe's grade stops digging. In a desert village, check sand collection, sandstone production and the sandstone parts of both new house types. |
| Work the wheat fields | With no seeds in storage, watch the farmer sow all four nearby fields as the beds are prepared. Check water, harvest and storage. Confirm that a farmer flees a monster and that a miner can defend with a wooden sword. |
| Change owners and load boundaries | A new worker of the same job takes over a vacant house. Existing goods remain in the chests. Unloading the work chunk pauses changes until that chunk is available again. |

<a id="manual-checks-for-031"></a>
<a id="manual-checks-for-032"></a>

## Manual checks for 0.3.2

| Scenario | Expected result |
| --- | --- |
| New lumberjack houses | Check dirt paths at levels 1–5, a bed at level 2, torches at level 3 and hay bales at level 6. |
| Paths with different tools | A lumberjack and a miner can each shape path tiles from dirt or grass while building. Check both tools and empty hands. An unsuitable tile is skipped and the house can still finish. |
| Load a 0.3.0 world | A finished house keeps its layout until its next upgrade. A house with work in progress finishes the old plan and uses the updated catalog for the next upgrade. Check that the benches, chests and assigned beds are retained or moved by the normal upgrade process. |
| Straw beds | A regular bed does not meet the level 2 lumberjack house requirement. Supply a straw bed and watch the resident sleep and wake twice. Both halves remain in place and the bed becomes available after waking. |
| Build without dirt in storage | Supply the other items for a miner or wheat farmer house and leave village chests without dirt. The builder takes the order, gathers dirt and places dirt or grass blocks as shown in the plan. Check a ledge and a flat site with a one-block-deep pit. If the builder stops at the block's edge, it should step back and dig. An entity standing above the block still prevents digging. |
| Build the lowest dirt layer | Build miner and wheat farmer houses at level 1. Check that the dirt and grass at local Y 20 appear directly above ground. |
| Excavate a house foundation | Load a builder standing above a block it needs to remove for the foundation. Check that it steps off the block and continues building. Another entity standing there should still hold up excavation. |
| Search for dirt from indoors | Load a builder inside a closed home with a miner house order in its soil phase. Check that the builder walks out over the path at the door, finds dirt away from roads and resumes construction. |
| Plan roads and frontages | Use F6 + 0 to check a main road and its branches around the first house before the next homes are reserved. Check that each new house faces the road, the 3 × 3 sectors follow the terrain, and no road blocks are changed. Reload an existing village with a detached miner house and low foliage at its front. Check the planned connection and the intact foliage. |
| Share the lumberjack's road strip | Load a village with a parallel strip in front of the lumberjack. Check that the plan uses one strip at the entrance. Turn on F6 + 1 and check that safe road cells across all three blocks are green, including sections beyond the house. Check that cells next to drops, water or lava still carry a penalty. |
| Visit the lumberjack | Leave a hoe, pickaxe and shovel in a chest with one standing spot. During leisure, the farmer and miner follow the lumberjack to the chest. The lumberjack opens it and hands over the tools while the visitor stands nearby. Check that both professions resume work on their next shift and try another chest if the first approach is blocked. |
| Process wheat and use the new homes | Watch the farmer stock four straw beds, one stack of hay bales and bread per chest. Follow the farmer and miner after work and check that both can enter from outside their work area and sleep in their homes. |
| Resume a field after an interruption | Unload the chunk containing an active field or close its approach. Check that the farmer works another available field, then resumes the interrupted field when it is accessible. Block the first chest and check that both professions unload into another available chest. |
| Share village supplies | Put a bed and torches in the miner's chest and start a lumberjack upgrade. Put bread in the farmer's chest and a pickaxe in another resident's chest. Check that the requester visits the owner, receives supplies at the chest and resumes the original task. Give two residents simultaneous reasons to visit each other and check that they finish the first handoff before starting the second. |
| Reuse routes | Follow a resident to one goal within 16 blocks and another beyond 16 blocks. Check the road segment, final local approach, blocked road fallback, and a trip across water outside the village. Reload and check the saved road routes and surface map. |
| Fence the fields | Give the lumberjack fence stock. After the farmer completes the first pass, check the four sides, short fence sections, and one-block entrances. |
| Stock the miner's chests | Check torch, cobblestone slab and stair production. At the stone-age house, check that the furnace is accessible and produces stone for slabs and stairs. Put a pickaxe that can mine the current quarry block in a neighbor's chest and check that the miner requests it when the current pickaxe cannot mine the block. |
| Build on a wooded site | Put natural trees on the site and five and six blocks beyond its edge. Verify that builders fell the trees on the site and at five blocks, while leaving the tree at six blocks and any tree rooted on another reserved plot. Leave natural leaves in a blueprint cell and check that the builder clears it. Check a lumberjack home and a miner or wheat farmer order. |
| Fit the first lumberjack house | Build a new level 1 house and verify that the yard inventory moves into a double chest with 54 slots. Load a level 1 house with a full single chest and wood for the new half. Check that the lumberjack adds it and keeps the stored items. |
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
