# Living Villages source map

Java sources live in [dev.livingvillages](../src/main/java/dev/livingvillages). Use Serena MCP for symbol lookups. [build.gradle](../build.gradle) sets the mod version, JDK 25 and NeoForge 26.3.0.88 targets, and run tasks. The game target is Minecraft 26.3.

| Area | Entry points |
| --- | --- |
| Registration, recruitment and server tick | LivingVillages, Workstations, mixin/VillagerMixin, Worker, Workplace, TradeHousing |
| Shared worker state and visuals | Activity, WorkAction, BlockRemoval, BlockPlacement, WorkDisplay, ResidentPresentation, WalkingReport, mixin/VillagerModelMixin |
| Client screens and rendering | [client](../src/main/java/dev/livingvillages/client) contains DebugOverlay, VillageOverlay, DensityMap, HouseScreen, HouseSignLanguage, WorkerRendering, ArmPose and ArmbandLayer. |
| Daily life | Schedule, Routine, Stroll, GroundItems, Resting, mixin/SleepCollisionMixin, Needs, Safety, FireWatch, FireResponse. Worker and TradeResident share work shifts, night rest and recovery. Archer has a guard schedule. |
| Explicit resident commands | ResidentActions, ResidentOrders, ResidentTask, ResidentMovement, ResidentCombat, ResidentGestures, ResidentWork, ResidentTerrain |
| Village reputation | VillageReputation, VillageReputationCommand, Villages. ResidentVoiceContext carries the current resident's village rating into a model request. |
| Resident voice interactions | ResidentVoiceConfig, ResidentVoiceTarget, ResidentGaze, ResidentVoicePackets, ResidentVoiceConversations, ResidentVoiceActions, ResidentVoiceCommand and ResidentVoiceOrders, ResidentVoiceDebug, ResidentModelProcess, ResidentFunctionGemma, client/ResidentVoiceScreen, client/ResidentVoiceClient, client/ResidentAudioInput, client/ResidentMicrophone, client/LocalWhisper |
| Resident diagnostics | ResidentDiagnosticsConfig, ResidentDiagnostics, WorldDiagnosticLog. Worker, resident orders and village records supply gameplay events. ResidentVoicePackets carries client speech diagnostic states to the world log. |
| Land and short-range movement | Access, DryRoute, navigation/RouteProgress, navigation/RouteCooldown, SiteSurvey, PlotClearing, SiteTrees, ForestrySite, BenchMove, HomeEntry, Territory, PlotLayout, Groundwork, DirtGathering, SiteClearance |
| Walking preferences and climbing | WalkingMap (per-dimension SavedData `livingvillages:walking_map`), HousePassage, Plots, Territory, mixin/WorkerPathMixin, mixin/ClimbingMixin, mixin/TerrainChangeMixin |
| Forestry | Forestry, TreeSearch, TreeApproach, LeafPassage, TreeSurvey, LeafHarvest, Wood, Seedlings |
| Stock, visits and tools | Stock, PersonalStorage, VillageStock, SupplyRun, SupplyVisits, Workshop, Production, LumberjackProduction, Recipe, Equipment |
| Houses | Blueprint, HouseSites, HouseSign, HouseReport, Construction, Roadwork, Upgrade, Rebuild, TemporaryStorage |
| Miner and wheat farmer homes | TradePlots, TradeOrders, TradeHousing, TradeHouseWork, TradeCargo, OrderSupplies |
| Road planning and long trips | RoadPlanner finds 3 × 3 corridors. VillageRoads indexes and saves them. [navigation](../src/main/java/dev/livingvillages/navigation) contains RoadRoutes, which finds connections. VillageTravel follows them before local navigation takes over. client/VillageOverlay shows the plan. |
| Miner work | Trade, TradeResident, Quarry, MinerWorkshop, MinerStock |
| Wheat farmer work | Trade, TradeResident, WheatFields, WheatField, WheatFence, WheatWorkshop |
| Village registry and saves | Plots saves villages, plots, roads and work claims per dimension under `livingvillages:plots`. Villages and TradePlots manage village and trade records. Worker state is stored with the villager. |
| Background work | CatchUp, Economy |
| Development fixtures | WorkerTests, Scenarios and `*Test` in the main Java package. Opt-in client checks live in [src/clientCheck](../src/clientCheck) and [src/pairCheck](../src/pairCheck). |

[Resources](../src/main/resources) contain the mixin config, NeoForge metadata, client assets and data files. `assets/livingvillages` contains translations, models and textures. `data/livingvillages` contains recipes and structures. `data/minecraft` contains vanilla tag additions. [Tools](../tools) contains the importer, skin generators and two-client check script. See [blueprints](BLUEPRINTS.md) for import and [checks](TESTING.md) for verification.

Run `.\gradlew.bat --offline jar` with cached dependencies to build the versioned JAR under `build/libs/`. Gradle uses `run/` for local worlds and logs.
