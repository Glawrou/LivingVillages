# Living Villages source map

Java sources live under [dev.livingvillages](../src/main/java/dev/livingvillages). `LivingVillages` registers mod content and events. [build.gradle](../build.gradle) sets Minecraft 26.3, NeoForge 26.3.0.88 and Java 25.

| Package | Responsibility and entry points |
| --- | --- |
| [resident](../src/main/java/dev/livingvillages/resident) | Worker state, lumberjack AI, workplace selection, background simulation and presentation. Start with `Worker`, `Workplace`, `CatchUp` and `ResidentPresentation`. |
| [resident.action](../src/main/java/dev/livingvillages/resident/action) | Shared resident commands. `ResidentActions` checks actions and `ResidentOrders` runs orders over multiple ticks. |
| [resident.routine](../src/main/java/dev/livingvillages/resident/routine) | Work shifts, rest, food and free time. `Routine`, `Schedule` and `Resting` serve more than one profession. |
| [resident.safety](../src/main/java/dev/livingvillages/resident/safety) | Immediate danger response and combat movement. Start with `Safety` or `FireWatch`. |
| [resident.guard](../src/main/java/dev/livingvillages/resident/guard) | Archer recruitment, equipment, patrols and guard posts. Start with `Archer` and `GuardRoster`. |
| [resident.voice](../src/main/java/dev/livingvillages/resident/voice) | Server-side voice conversations, targeting, model requests and packet handlers. Start with `ResidentVoiceConversations` and `ResidentVoicePackets`. |
| [diagnostics](../src/main/java/dev/livingvillages/diagnostics) | Resident and world event logs, with per-world settings. Start with `ResidentDiagnostics`. |
| [navigation](../src/main/java/dev/livingvillages/navigation) | Local navigation, door traffic and walking preferences. Start with `Access`, `DryRoute` and `WalkingMap`. |
| [navigation.road](../src/main/java/dev/livingvillages/navigation/road) | `RoadPlanner` builds corridors from `RoadTerrain`. `VillageRoads` maintains the network, `RoadRoutes` finds routes within it and `VillageTravel` follows them. |
| [site](../src/main/java/dev/livingvillages/site) | Land selection, survey, grading and clearing. Start with `SiteSurvey`, `Groundwork`, `PlotLayout` and `TerrainSurface`. |
| [construction](../src/main/java/dev/livingvillages/construction) | Building templates, construction, repairs, upgrades and home entry. Start with `Blueprint`, `Construction` and `TradeHouseWork`. |
| [forestry](../src/main/java/dev/livingvillages/forestry) | Trees, harvesting and planting. Start with `Forestry`, `TreeSearch` and `Seedlings`. |
| [stock](../src/main/java/dev/livingvillages/stock) | Inventories, recipes, equipment, crafting and supply visits. Start with `Stock`, `Workshop`, `SupplyVisits` and `VillageStock`. |
| [trade](../src/main/java/dev/livingvillages/trade) | Miner and wheat farmer recruitment, orders and work. `TradeResident` dispatches to `Quarry` and `WheatFields`. |
| [village](../src/main/java/dev/livingvillages/village) | Villages, land claims and saved records. `Plots` stores village and road data by dimension as `livingvillages:plots`. `WalkingMap` in `navigation` separately stores `livingvillages:walking_map`. |
| [workstation](../src/main/java/dev/livingvillages/workstation) | Wooden workstation blocks and recognition of workstations from earlier saves. |
| [math](Math.md) | Reusable geometry, matrices, graph search and terrain calculation. Game code supplies block data and uses the calculated results. |
| [client.house](../src/main/java/dev/livingvillages/client/house) | House screen and localized sign text. |
| [client.overlay](../src/main/java/dev/livingvillages/client/overlay) | Village, density and pathfinding overlays. |
| [client.render](../src/main/java/dev/livingvillages/client/render) | Resident models, arm poses and armbands. |
| [client.voice](../src/main/java/dev/livingvillages/client/voice) | Voice settings screen, audio capture, transcription and client packets. |
| [mixin](../src/main/java/dev/livingvillages/mixin) | Hooks into Minecraft residents, navigation, rendering and world updates. |
| [gametest](../src/main/java/dev/livingvillages/gametest) | Server fixtures. `Scenarios` registers runs and `WorkerTests` exercises the main behavior. Opt-in client fixtures live in [clientCheck](../src/clientCheck) and [pairCheck](../src/pairCheck). |

[Resources](../src/main/resources) contain client assets, data, NeoForge metadata and mixin registration. [Tools](../tools) contain the importer, skin generators and the two-client check script. See [blueprints](BLUEPRINTS.md) for template imports and [checks](TESTING.md) for verification.

Use Serena for Java symbol lookups and Graphify for relationships between classes. Run `graphify extract . --code-only` from the repository root to rebuild the local graph after changing packages or dependencies.

Run `.\gradlew.bat --offline jar` with cached dependencies to build the versioned JAR under `build/libs/`. Gradle uses `run/` for local worlds and logs.
