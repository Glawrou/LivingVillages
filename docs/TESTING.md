# Prototype checks

Use JDK 25 and run each command from the repository root. The GameTest server creates a test world under `run`. Only one scenario should use it at a time.

| Command | Coverage |
| --- | --- |
| `gradlew.bat runGameTestServer` | Job competition, saved identity, schedules, territories, harvesting, recipes, chest recovery, hut cost, repair, tool selection, food, danger responses, ownership, replay accounting and changed trees |
| `gradlew.bat runGameTestServer -Pscenario=cycle` | An unemployed villager, one crafting table and a grove. The test holds the clock in working hours, saves and reloads the worker during construction, damages a finished wall and supplies a stone axe after the repair. It checks the second house and temporary storage cleanup. |
| `gradlew.bat runGameTestServer -Pscenario=profile` | A growing group on a flat 48 by 48 test site. The server adds workers, lets them settle for 220 ticks per group and reports the last 100 ticks. |

The outdoor test reached the second house by tick 23,000 in a sample run. The save check serializes the entity in the running server. A full process restart remains a separate check.

## Server sample on 2026-12-16

Minecraft 26.3, NeoForge 26.3.0.88, Microsoft OpenJDK 25.0.4 on Windows. These are short GameTest measurements of the whole test server. Heap usage includes other server data and varies with garbage collection.

| Workers | Plots assigned | Mean ms per tick | 95th percentile ms | Used heap MiB |
| --- | --- | --- | --- | --- |
| 1 | 1 | 0.75 | 1.43 | 365 |
| 10 | 10 | 1.44 | 2.00 | 391 |
| 50 | 24 | 3.82 | 5.69 | 472 |

The last group ran out of flat space. Some workers were still searching. This sample does not measure 50 mature farms or long-term memory use.

## Checks in a real world

Use two clients with English and Russian selected. Compare names, arm movement, sleeping, food, and the reaction to a right click. Save and restart during construction. Leave the area for several game days, return from one side, then verify supplies and blocks after another restart. Repeat with missing materials, an occupied repair position and a full chest.

## Known limits

- The test templates use a flat site and outdoor storage. The worker searches for a flat site and skips obstructed sites. It does not grade uneven ground.
- Harvesting works best on straight trunks. Branches, neighboring canopies, giant trees and mangrove roots need more testing.
- The replay budget is saved with the worker. Replay checks the current blocks and containers and waits for the whole work area to load. Growth attempts cover the last saved seedling. There is no cross-chunk transaction journal for crashes during a world save.
- Temporary storage is limited to two chests. A full destination keeps remaining items in storage until space is available. Imported village houses are disabled.
