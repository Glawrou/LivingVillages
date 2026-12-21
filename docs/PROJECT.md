# Living Villages source map

Java sources live in [dev.livingvillages](../src/main/java/dev/livingvillages). Use Serena for symbol lookups. The project targets Java 25 and NeoForge 26.3.0.88.

| Area | Entry points |
| --- | --- |
| Server tick and profession | LivingVillages, mixin/VillagerMixin, Worker, Workplace |
| Shared worker state and visuals | Activity, WorkAction, BlockRemoval, BlockPlacement, WorkDisplay, WorkerRendering, DebugOverlay, WalkingReport, ArmPose, mixin/VillagerModelMixin |
| Daily life | Schedule, Routine, Stroll, GroundItems, Resting, mixin/SleepCollisionMixin, Needs, Safety, FireWatch, FireResponse |
| Explicit resident commands | ResidentActions, ResidentOrders, ResidentTask, ResidentMovement, ResidentCombat, ResidentGestures, ResidentWork, ResidentTerrain |
| Land and movement | Access, DryRoute, RouteProgress, SiteSurvey, PlotClearing, SiteTrees, ForestrySite, BenchMove, HomeEntry, Territory, PlotLayout, Plots, Groundwork, DirtGathering, SiteClearance |
| Walking preferences and climbing | WalkingMap (per-dimension SavedData `livingvillages:walking_map`), HousePassage, Plots, Territory, mixin/WorkerPathMixin, mixin/ClimbingMixin, mixin/TerrainChangeMixin |
| Forestry | Forestry, TreeSearch, TreeApproach, LeafPassage, TreeSurvey, LeafHarvest, Wood, Seedlings |
| Stock and tools | Stock, PersonalStorage, Workshop, Production, LumberjackProduction, Recipe, Equipment |
| Houses | Blueprint, HouseSites, HouseSign, HouseReport, HouseScreen, Construction, Roadwork, Upgrade, Rebuild, TemporaryStorage |
| Miner and wheat farmer homes | TradePlots, TradeOrders, TradeHousing, TradeHouseWork, TradeCargo, OrderSupplies |
| Planned village roads | RoadPlanner, VillageRoads, VillageOverlay |
| Miner and wheat farmer work | Trade, TradeResident, Quarry, MinerWorkshop, MinerRequests, WheatField |
| Background work | CatchUp, Economy |
| Development fixtures | WorkerTests, Scenarios, *Test, src/clientCheck, src/pairCheck |

[Resources](../src/main/resources) contain mixin settings, translations, textures and structures. See [blueprints](BLUEPRINTS.md) for import and [checks](TESTING.md) for scenarios. Run `gradlew.bat --offline jar` to build `build/libs/livingvillages-0.3.1.jar`.
