# Living Villages

Living Villages is an experimental Minecraft Java Edition mod. An unemployed adult villager can claim a crafting table, harvest wood and build a home. Use a new test world. Workers change blocks and move their crafting tables.

## Project status

The prototype targets Minecraft Java Edition 26.3, NeoForge 26.3.0.88 and JDK 25. Run `gradlew.bat build` on Windows or `./gradlew build` on Linux. Run `gradlew.bat runGameTestServer` to check the mod in a test world. The server profiler includes a `livingvillages` section.

## Installation

1. Install Java 25 and NeoForge 26.3.0.88 for Minecraft 26.3.
2. Put `build/libs/livingvillages-0.1.0.jar` in the `mods` folder of the server and each client. For a single-player world, install it on the client.
3. Start a test world. Place a crafting table near an unemployed adult villager in a flat area with oak trees. Leave space for the plot and its entrance. Wait for work hours.
4. The worker makes a wooden axe for levels 1–3. Put a stone axe in the personal chest for level 4, an iron axe for level 7 and a diamond axe for level 10. A better axe works at any level. Use new, unnamed and unenchanted tools.
5. Supply [materials from outside the workshop](docs/BLUEPRINTS.md) starting at level 4. Shears help gather leaves. The last house is level 11.

## Controls

Press **F6** to show nearby workers and their workstations, chests and sleep positions in matching colors. An English activity label replaces the name. Right-click a house sign to see upgrade progress and the resident. Scroll the materials list to see more items.

Hold **F6** and press **1** to toggle the walking map. Press F6 alone to hide both overlays. The map shows the nearest floor at each position in a 25 by 25 square around you. Green means preferred, yellow means neutral and red means less preferred. Only special workers survey the terrain. Each worker covers an 8 by 8 window from three blocks below its feet to three above. The overlay reads shared cached surfaces. Each dimension saves up to 1,024 surveyed sections (8 × 8 × 8 blocks each) with the world. Older worlds start with an empty map. Blank cells have no recorded walking surface. Block changes invalidate affected cells until a worker is nearby. Furniture appears red and has a high path cost. Outside, red also marks cells next to tall walls, posts and trees. Plot edges carry no penalty. Indoor floors stay neutral. Stairs, the doorway and the straight approach from the road appear green.

Workers collect loose items within three blocks. During leisure walks they search up to nine blocks away, stop to look around for two to six seconds, then explore another sector. Items with a pickup delay or another owner's restriction stay on the ground.

The worker aims for 128 each of logs, planks, slabs and stairs per chest block. Two double chests give a target of eight stacks of each. Building supplies take priority.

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
| `retreatHp` | 4 | Health at which a worker retreats |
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
