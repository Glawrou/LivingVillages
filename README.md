# Living Villages

Living Villages is an experimental Minecraft Java Edition mod. Villagers harvest wood, build homes, stand guard, mine stone and grow wheat. Use a new world or a copy of an existing world for your first run. Workers change blocks around their homes and work sites.

## Project status

Version 0.4.0-rc.11 targets Minecraft Java Edition 26.3, NeoForge 26.3.0.88 and JDK 25. Run `.\gradlew.bat jar` on Windows or `./gradlew jar` on Linux to build the mod. Add `--offline` once dependencies are cached. See the [checks](docs/TESTING.md) for test commands and coverage. The server profiler includes a `livingvillages` section.

## Installation

1. Install Java 25 and NeoForge 26.3.0.88 for Minecraft 26.3.
2. Replace any older Living Villages JAR with `build/libs/livingvillages-0.4.0-rc.11.jar` in the `mods` folder of the server and each client. For a single-player world, install it on the client.
3. Start a test world. Place a lumberjack's chopping block near an unemployed adult villager in a flat area with oak trees. Leave space for the plot and its entrance. Wait for work hours.
4. The worker makes a wooden axe for levels 1–3. Put a stone axe in the personal chest for level 4, a copper axe for level 7, an iron axe for level 10 and a diamond axe for level 13. A better axe works at any level. Use new, unnamed and unenchanted axes.
5. Supply a straw bed for level 2 and torches for level 3. See the [house supplies](docs/BLUEPRINTS.md#lumberjack-supplies) for later levels. Shears help gather leaves. The last lumberjack house is level 16.

## Miners and wheat farmers

Recruit an adult at a miner's workbench or a wheat farmer's mortar. An unemployed adult can also claim a finished vacant home through its matching work block. A village builder can finish either first house before a resident moves in. New orders require the matching work block, and legacy homes get the new block when materials are available. The miner needs an 18 by 18 house and a quarry chunk. The farmer needs a 9 by 9 house and room nearby for four 9 by 9 plots with fence perimeters.

The lumberjack can craft all three work blocks. Put a wooden axe above any log for the chopping block, a wooden hoe above a composter for the mortar, or a wooden pickaxe above a row of three planks for the miner's workbench.

Put house materials in village chests. Lumberjacks craft missing wooden parts for open orders. A free lumberjack or miner takes an order when supplies are available and gathers construction dirt as needed. Miners use pickaxes and shovels to dig the quarry and add stairs. They stock torches and cobblestone parts. With a stone pickaxe or better, a miner can reach level 5 and unlock furnace work and stone parts. Wheat farmers sow without needing a seed stock, fence their plots with gaps, and make hay bales, straw beds and bread.

## Villages and guards

The first completed house sets the village wood, name and banner. Open the residents tab on the house sign to see the local name and banner. Build two nearby homes and upgrade one to level 6. The second bed and fletching table provide a place for an archer. Two adults need one food item between them to have a child. Children grow up in three to five game days.

Put sticks, string, flint, feathers, apples and a wooden sword in village house chests. Archers gather ingredients and craft at their own table. They patrol when no guard post is available.

Craft a post with seven planks, black wool in the center and an iron ingot below the wool. Place it flush with the floor and keep two blocks clear above it. Right-click with a bow or crossbow to assign an archer. Spears and swords mark posts for future guards and knights. Breaking the block clears its assignment.

### Prototype choices

- The village plans roads in 3 by 3 block sectors. New homes face a planned road, and older homes can be connected where terrain allows. Planned village roads leave the world blocks in place.
- Residents search registered personal chests across their village. They meet the owner before collecting food, tools or building materials from someone else's chest.
- For trips beyond 16 blocks, residents use saved road routes where available. Local navigation takes over near the destination. Outside the village, residents can travel across loaded terrain and water.
- Shifts start at 22:00, 06:00 and 14:00. New archers join the smallest shift, with nights first in a tie. Archers aim for 16 arrows, retry supply searches after about 200 ticks and unload into the last chest in the house plan. They wear the same outfit as lumberjacks.
- A wall at eye level blocks a watch direction. A solid surface or a partial block with a collision shape counts as a wall.
- A threat, restart or an absent partner cancels an unfinished meeting. The adults keep their food. A child's age follows the world clock even when the home chunk is unloaded.

See the [roadmap](docs/ROADMAP.md#release-032) and [manual checks](docs/TESTING.md#manual-checks-for-032) for the 0.3.2 acceptance scenarios.

Residents wear an armband in the village color. Regular beds and seat carpets use the same color without extra dye. Plans that require straw beds need the straw bed item. Spawn eggs use the local biome appearance. Find the guard post under Functional Blocks in Creative mode.

Adult lumberjacks wear a checked shirt, leather straps and a plain stitched apron. Their saved villager type selects one of seven outfits. Walking into a different biome keeps the same clothes. To rebuild the 64 × 64 texture layers, run `java tools/LumberjackSkins.java` from the project root using JDK 25.

Adult miners have seven biome outfits with a headlamp. Their saved villager type selects the outfit. Run `java tools/MinerSkins.java` to rebuild the miner textures.

Residents stand next to a chest to open it. At a workbench they use personal storage directly. The base crafting time is ten ticks per recipe before efficiency and hunger adjustments.

## Controls

F6 shows the English village name at the top left and shortcuts at the top right. Hold **F6** and press **0** for blue house footprints, orange road strips, green work areas and a pink center marker.

During construction and upgrades, F6+1 shows neutral room floors and a preferred route to the planned entrance. Workers avoid vertical trapdoors in windows.

Hold **F6** and press **2** for a north-up population density map. White marks your position and pink marks the saved center. The number shows density at your feet. Blue marks the 1–16 range for the middle of a new house plot. Existing house plots stay in place.

Press **F6** to show nearby workers and their workstations, chests and sleep positions in matching colors. An English activity label replaces the name. Right-click a house sign to see upgrade progress and the resident. Scroll the materials list to see more items.

Hold **F6** and press **1** to toggle the walking map. Press F6 alone to hide all overlays. The map shows the nearest floor at each position in a 25 by 25 square around you. Green means preferred, yellow means neutral and red means less preferred. Only special workers survey the terrain. Each worker covers an 8 by 8 window from three blocks below its feet to three above. The overlay reads shared cached surfaces. Each dimension saves up to 1,024 surveyed sections (8 × 8 × 8 blocks each) with the world. Older worlds start with an empty map. Blank cells have no recorded walking surface. Block changes invalidate affected cells until a worker is nearby. Furniture appears red and has a high path cost. Outside, red also marks cells next to tall walls, posts and trees. Plot edges carry no penalty. Indoor floors stay neutral. Stairs, the doorway and the straight approach from the road appear green.

Workers collect loose items within three blocks. During leisure walks they search up to nine blocks away, stop to look around for two to six seconds, then explore another sector. Items with a pickup delay or another owner's restriction stay on the ground.

The lumberjack keeps up to one stack each of wooden slabs and stairs per chest block. Logs and planks still use two stacks each per chest block. Building supplies take priority.

Lumberjacks and archers retreat at half health or below. They resume their duties only at full health. An archer can leave a guard post to recover and return during the same shift.

## Voice conversations with residents

Voice conversations require Simple Voice Chat on the player’s client and permission from the server. The feature is off by default. Install suitable local builds of [whisper.cpp](https://github.com/ggml-org/whisper.cpp) on the client and [llama.cpp](https://github.com/ggml-org/llama.cpp) on the server, including any libraries required by the builds. Single-player uses both on the same machine.

1. Start Minecraft once to create the config files. On the server, set `enabled = true` in `config/livingvillages-voice-server.toml`. In `config/livingvillages-voice-model.toml`, set `llamaExecutable` to the `llama-server` binary and `functionModel` to a FunctionGemma GGUF with its tool-calling chat template. Restart the server or reopen the single-player world after editing the server config.
2. On the client, open **Mods → Living Villages → Config → Microphone and recognition**. Set the `whisper-server` binary and a multilingual Whisper model such as `ggml-tiny.bin`. Use **Next input** to cycle through capture devices, or leave the microphone field blank to use the system input. Choose a language such as `en` or `ru`, or use `auto`. Save the settings and turn on resident conversations.
3. Look at an available resident and wait for the microphone indicator. Ask “Do you have food?”, “What kind?” and “Can you give me one?”. The resident responds with gestures, sounds or an action. They face you and pause their regular work until they are out of range, their line of sight is blocked or you stay silent for 30 seconds. The microphone keeps listening while the previous sentence is being processed. Whisper, normal voice and shout reach up to 1, 4 and 10 blocks respectively. Use the dBFS readout to tune the three thresholds for your microphone.

Look steadily at a block, item or entity for at least one second, then turn to the resident and speak. You can also point at a block during a conversation. When a command refers to another resident, select that resident before opening the conversation with the one who should act. The server remembers recent gaze targets for 30 seconds and provides the last eligible target and your armor points to the model.

| Actions | Example phrases |
| --- | --- |
| Look and move | “Look at this”, “Walk there”, “Come to me”, “Follow me for 30 seconds”, “Follow that villager”, “Run home”, “Guide me there”, “Return to work” |
| Protect and attack | “Protect me”, “Protect that villager”, “Attack this mob” |
| Hold an item and react | “Hold a torch”, “Hold this item”, “Nod”, “Shake your head”, “Show anger”, “Show joy” |
| Work with blocks and items | “Break this block”, “Break the nearest stone”, “Pick up nearby items”, “Cut down this tree”, “Place cobblestone here” |
| Work with terrain | “Clear this area 3 by 4 by 3”, “Level the ground 4 by 2 by 4” |

Follow and protect default to 30 seconds and accept 1 to 120 seconds. Terrain sizes use X, Y and Z, from 1 to 8 blocks each, and start at the selected corner. A two-number size gives the width and length with a default Y of 3. Leveling uses Y for the fill depth and clears 20 layers above it. Placement uses the face you looked at and consumes a block from the resident's bag. Work respects protected areas and player build permissions. Attack commands respect server PvP. Movement and work orders end the conversation. Look away and back at the same resident to open a new conversation and cancel your order with “Return to work”.

The optional `allowFoodGifts` setting is off by default. When enabled, a resident can give one unit of food they just showed if the same food is still in their hand or bag, they have a spare unit and the player has room. Each resident can give one gift every 24,000 game ticks.

Each village saves a separate reputation for each player. Scores range from −1,000,000,000 to 1,000,000,000 and start at the maximum. The voice model receives the score and its rank from the village of the resident you are talking to. Look at a resident and enter `/lvreputation` to see your score in their village. An operator can use `/lvreputation set <player> <score>` while looking at a resident to change an online player's score in that village.

The player’s Minecraft client sends recognized text to the server. It processes audio locally. Simple Voice Chat follows its own transmit setting, so other players may hear conversations with residents when voice activation is on. Use the [voice acceptance checklist](docs/TESTING.md#manual-checks-for-040) to verify the release candidate on your setup.

If a model fails to start, check `logs/latest.log` on the side that runs it. The log records a startup error or native exit code. Conversation text and audio stay out of the log.

## Testing and settings

### Resident diagnostics log

Open a single-player world and use **Esc → Mods → Living Villages → Config → Resident diagnostics log**. On a dedicated server, set `enabled = true` in `config/livingvillages-diagnostics.toml` and restart. A file of the same name in the save's `syncedconfig` directory takes precedence. Logging is off by default.

The current UTF-8 text file is `<world save>/logs/livingvillages/residents.txt`. Each new file starts with the world name, folder and format version. If the file has rotated, the previous file is `residents.1.txt`. Game events include real and in-game timestamps, a dimension, and the IDs and positions relevant to the event. Every entry starts with a level and category such as `[WARNING] [The villager]`. Search the bracketed tags together or use `event=`, `resident=`, `village=` or `session=` to narrow the results.

| Category | Recorded events |
| --- | --- |
| `[The villager]` | Activity and pose, health and energy, meals, task start and end, blocked work, stalls, death and behavior exceptions |
| `[Village]` | Founding, plot and house registration, road plans and blockers, reputation changes |
| `[Speech recognition]` | Session and phrase markers, missing or failed Whisper, microphone failures, empty text, rejected phrases and recognition timeouts |
| `[Voice model]` | Model startup, request time, chosen action, refused requests and failed tool calls |
| `[Journal]` | Logging start, stop and dropped entries when the queue is full |

Voice entries share a `session=` ID. Match `phrase=` between `phrase_captured` and `voice_input`, then `line=` between `voice_input` and `voice_result`. Dedicated servers receive client speech diagnostics from clients with the updated mod. Technical details of local microphone and Whisper exceptions appear in the client's `logs/latest.log`.

Enable **Log recognized speech** in the same menu to include the exact recognized text sent to the resident, which may be translated into English. For a dedicated server, set `recordVoiceText = true` in `livingvillages-diagnostics.toml`. This option is off by default and applies while the world log is enabled. The mod writes no microphone audio to the journal.

To file a report, enable logging before reproducing the issue and send `residents.txt` together with `residents.1.txt` if the relevant time spans a rotation. Disable the setting after the reproduction to stop recording. The writer runs in the background and keeps at most five files of 2 MiB each. Existing files can be sent after logging is turned off.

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
- See the [blueprint catalog and import guide](docs/BLUEPRINTS.md) for all three house series.
- Read the [game design document](docs/GDD.md) for the rules of the first prototype and the questions that still need answers.
- Read the [roadmap](docs/ROADMAP.md) for the planned steps and how to check each one.
- See the [changelog](CHANGELOG.md) for changes to the project.
- See [AGENTS.md](AGENTS.md) for instructions for coding agents.

The design document and roadmap are in Russian.
