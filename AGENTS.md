# Living Villages

Minecraft Java mod for Minecraft 26.3, NeoForge 26.3.0.88 and JDK 25. [build.gradle](build.gradle) sets the mod version and run tasks.

## Start here

- Read the task and the relevant sections of the Russian [GDD](docs/GDD.md) and [roadmap](docs/ROADMAP.md) before editing. The GDD records agreed rules. The roadmap records planned work and acceptance checks. Keep open choices separate from agreed rules.
- Use Serena MCP for Java symbol and reference searches when available. Use the [source map](docs/PROJECT.md) to find the feature. Work within the user's scope and preserve existing changes.

## Project layout

- `src/main/java/dev/livingvillages/` holds the mod. Start at `LivingVillages` for registration and `Worker` for server AI. `Routine`, `Access` and `SupplyVisits` share resident behavior. `TradeResident` dispatches miner and farmer work.
- `client/` holds screens, overlays and rendering. `navigation/` holds route helpers. `mixin/` holds Minecraft hooks. `ResidentPresentation` provides the server-side data that the client displays.
- `Plots`, `Villages`, `TradePlots` and `WalkingMap` hold world state. `VillageTravel`, `VillageRoads` and `RoadRoutes` handle road travel. `Blueprint`, `Construction` and `TradeHouseWork` handle houses.
- `src/main/resources/` holds assets, translations, recipes, structures and mixin config. `tools/` holds import and asset scripts. See [house blueprints](docs/BLUEPRINTS.md) before editing NBT.
- `src/clientCheck/` and `src/pairCheck/` hold opt-in client fixtures. `WorkerTests` and `Scenarios` are the server fixtures. Build output is in `build/`, local worlds and logs are in `run/`.

## Changes and checks

- Use clear names, small classes and focused methods. Keep state private with its behavior. Follow SOLID and prefer composition. Share common behavior through existing code and add patterns only when they simplify the job.
- Write Russian Javadoc directly above public classes, interfaces, constructors, methods and fields. Cover purpose, parameters, returns, side effects, errors, units and ranges where relevant.
- Use simple English in `AGENTS.md`, `README.md` and `CHANGELOG.md`. Keep the GDD and roadmap in Russian. Add a current `YYYY-MM-DD` entry or bullet to the changelog for every project edit.
- Build with `.\gradlew.bat --offline jar` on Windows once dependencies are cached. Find the versioned JAR in `build/libs/`. Check documentation links, lists and tables. For code, use the relevant [checks](docs/TESTING.md) unless the user has reserved testing for themselves. Report what was verified.
