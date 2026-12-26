# Changelog

## 2026-12-26

- Set up local Serena and Graphify MCP servers for Living Villages in Codex.
- Group Java classes by responsibility. Share graph search, height grids, matrix storage and square spirals across roads, house navigation and site surveys.
- Reuse bounded graph search for storage and tree work, and use Math bounds for terrain orders. Complete the Markdown Javadoc for Java declarations.
- Prepare 0.4.0-rc.14. Use the miner's actual front door for movement and road planning. Recognize ground floors in trade homes and clear grass and ferns from occupied home plots, fields, and quarries.

## 2026-12-23

- Prepare 0.4.0-rc.13. Improve voice capture and keep spoken commands in the original language. Listen from three blocks away, resume work after ten seconds of silence, and ignore players while asleep. Check chest ownership before showing labels and distinguish missing materials from stuck work.

## 2026-12-22

- Prepare 0.4.0-rc.12. Stop FunctionGemma after its first completed tool call so that a fine-tuned model can finish without repeating it.
- Use compatible Hugging Face dependencies in Colab and prompt for a session token when the notebook secret is unavailable.
- Add a Colab notebook to validate the FunctionGemma dataset, compare the model before and after training, and save the trained weights.
- Add 100 unrelated speech examples for the FunctionGemma ignore function.

- Add English FunctionGemma training and evaluation examples for all resident voice functions.

- Document a reusable prompt for building and extending the FunctionGemma training and evaluation datasets.
- Prepare 0.4.0-rc.11. Connect all shared resident actions to voice commands. Resolve targets from sustained gaze, validate spoken parameters, and log accepted and refused orders.
- Prepare 0.4.0-rc.10. Tag journal entries by severity and category. Record village changes, resident goals and blockers, speech recognition problems, and voice model results.
- Prepare 0.4.0-rc.9. Include armor and sustained gaze in resident voice requests, support commands to break a block or fell a tree, and add world headers and optional recognized speech to the journal.
- Save a separate player reputation in each village and pass its score and rank to the voice model. Add commands to view and set the score.
- Prepare 0.4.0-rc.8. Clear stale early bedtime flags, let hungry workers eat after waking or while holding food, and report stalls for assigned construction orders.
- Prepare 0.4.0-rc.7. Wake builders before resuming trade house orders, show their work stage, and keep residents facing the speaker for voice conversations. Keep listening during recognition and send completed sentences in order.
- Prepare 0.4.0-rc.6. Read a single native FunctionGemma call from llama.cpp builds that return it as message text.
- Prepare 0.4.0-rc.5 with an optional per-world resident log, real and game timestamps, quarry and construction blockers, and bounded background writing.
- Let miners dig grass blocks below the quarry entrance and continue from saved quarry positions.
- Prepare 0.4.0-rc.4. Allow an authorized gift from the resident's bag after they put the shown food away.
- Prepare 0.4.0-rc.3. Keep the start of speech and let phrases finish across the silence deadline. Retry a brief server rejection when switching residents.
- Prepare 0.4.0-rc.2 with microphone selection, support for 44.1 and 48 kHz capture, and model startup diagnostics.
- Prepare 0.4.0-rc.1 with in-game voice input settings, reply timing and manual acceptance instructions.
- Add local FunctionGemma intent selection and an optional, limited food gift in 0.3.5.
- Add gaze-activated voice sessions, local Whisper transcription and volume checks in 0.3.4.
- Add resident voice settings, Simple Voice Chat detection, gaze targeting, and debug text actions for food and gestures.
- Plan optional voice interactions with residents from 0.3.3 to 0.4.0, including Simple Voice Chat compatibility and release checks.
- Clear natural trees up to five blocks beyond house sites and remove leftover natural leaves from construction cells.
- Update the first lumberjack house with a double chest. Let existing houses add the missing half and keep stored items.
- Connect village roads to the existing lumberjack frontage instead of laying a second strip beside it. Give safe cells along the full planned road priority in pathfinding and in the path overlay.
- Move client screens, overlays and rendering into the client package, and move shared route helpers into the navigation package.
- Lead builders out of their homes before searching for dirt. Allow dirt paths as a standing surface and keep planned roads clear of digging.

## 2026-12-21

- Release 0.3.2 with village supply visits, road travel, four fenced wheat plots and expanded miner production.
- Update the agent guide, source map, player instructions, blueprint guide, roadmap and check status for 0.3.2.
- Let village residents request food, tools, and building supplies from the owners of personal chests across the village.
- Finish an active supply visit before starting a trip for supplies. Retry another chest when a visitor stops making progress toward its owner.
- Let farmers and miners request and use suitable tool variants. Let miners ask for a stronger pickaxe when the current quarry block requires it.
- Use saved road routes for distant trips and local navigation for the final approach. Let residents cross water when traveling outside the village.
- Reuse a villager's route while approaching a house and group straight road sectors to reduce path searches.
- Reuse the road index when searching for house sites. Release replaced road reservations while keeping sectors shared by other routes.
- Let miners stock torches and cobblestone parts and produce stone parts at a furnace in the stone age.
- Let wheat farmers request wooden fences and enclose their fields in short sections with open gaps.
- Let residents follow a safe route home when they start outside their work area.
- Reserve four nearby irrigated plots for wheat farmers. Let them sow without seeds and make hay bales, straw beds and bread.
- Keep a separate work cursor for each field. Skip fields with no route and try other chests when a villager cannot unload at the first one.
- Plan main roads and branches in 3 × 3 sectors before choosing house sites. Make new houses face those roads and connect existing houses where the terrain allows it.
- Let planned roads pass under low foliage so it can be cleared when the road is built.
- Let farmers and miners visit the lumberjack together for tools. Add wooden shovels to lumberjack stock and use shovels and stairs in the quarry.
- Have the lumberjack retrieve the requested tool from the chest and hand it to the visiting resident nearby. Let visitors try another chest when the approach is blocked.
- Make miners move clear of blocks before digging. Retry blocked stair placements and use wooden stairs from the lumberjack when the quarry has no stair materials.
- Share work shifts, night routines, room checks and access to work blocks across the three professions.
- Let lumberjacks craft missing materials for village house orders, including chests and trapdoors. Craft intermediate supplies when the workshop has the ingredients.
- Keep dirt and grass at the first above-ground layer in house plans. Leave space between wheat farmer and lumberjack homes, reserve a field, and show a planned right-angle road in the village overlay.
- Add wooden work blocks for the lumberjack, wheat farmer, and miner. Give each a crafting recipe and let the lumberjack make all three.
- Recruit these professions only at their new work blocks. Require those blocks in house orders and replace older work blocks with supplied materials.
- Show house text on both sides of hanging signs and refresh translated text when the client loads a language.
- Limit normal slab and stair stock to one stack of each per chest block.
- Mark edges by drops over two blocks, water, and lava in red on the path map. Make residents favor safer steps.
- Move builders clear of the block above a dirt source so they can start digging without getting in their own way.
- Make builders step off blocks they need to excavate for a house foundation.
- Plan village roads in 3 × 3 sectors on the same grid as new house plots. Replan older one-block routes when the terrain is loaded.
- Fix flickering faces on the chopping block's axe and the miner's workbench. Turn the pickaxe tips toward the handle.
- Give miners seven biome outfits. Each has a headlamp and uses the miner's saved villager type.

## 2026-12-20

- Plan the path from 0.2.3 to 0.3.0 and document the new homes, jobs, and tool requirements.
- Add lumberjack homes 12 through 16, copper and iron tool gates, and storage for residents' books.
- Import miner and wheat farmer homes. Let villagers recruit into those jobs and let free builders use village supplies for their houses.
- Add quarry work, stone and sandstone production, irrigated wheat fields, and inheritance for new homes.
- Update the import tool, player guide, release version, and manual check list for 0.3.0.
- Assign miners at furnaces and wheat farmers at field composters. Keep the regular composter for vanilla farmers and let miners craft their first pickaxe.
- Share work site binding, movement routines and route checks across professions.
- Update all lumberjack house plans for 0.3.1. Preserve existing houses and finish work already started with the original plans.
- Let any builder make dirt paths from suitable ground with any tool or empty hands.
- Add shared resident commands for looking, moving, following, returning home, holding items, guarding, attacking and playing gestures.
- Keep straw beds in imported plans and preserve them when a resident wakes. Regular beds no longer meet a straw bed requirement.
- Keep authored dirt and grass walls and roofs. Builders gather the required dirt after taking an order and use it for both kinds of building block.
- Keep dirt and grass only above local Y 20 in house plans. Allow builders to clear natural trees on the site and up to two blocks beyond it.
- Let miners and wheat farmers choose home sites on grass blocks. Keep their scouting status visible between site checks.
- Assign wheat farmers from the composter in a completed wheat farmer's house. Use regular composters for new work and keep old field composters working in existing houses. Stop composters from assigning the vanilla farmer profession.
- Let lumberjacks craft one spare composter and one spare crafting table for village stock.
- Remove the field composter block and recipe. Load the old saved ID as a regular composter.
- Let villages order first miner and wheat farmer houses before a resident can move in. Save these orders and keep completed work sites free until a resident claims them.
- Add explicit resident commands for breaking blocks, picking up items, felling a tree and placing a block.
- Add explicit resident commands to return to work, clear vegetation, level terrain and guide a player in short steps.

## 2026-12-18

- Retry failed chest routes with a local search through stairs, doors and the yard. Keep the final stop next to the chest and avoid closed sites and known creepers.

- Let builders enter their own site and work from any suitable spot within reach. Only other villagers must leave the house during construction.

- Wake villagers and guide them out of houses during construction and upgrades. Keep guests and residents out until work ends. Help trapped builders reach the perimeter and move stranded villagers to a clear spot after six seconds without progress.
- Route builders around the house between work positions and let archers keep using guard posts outside the site.

- Let residents pass on the right when they meet on a path. Check for solid footing, obstacles and hazards before stepping aside. Allow waiting or a safe left detour when the right side is blocked.
- Steer residents through the clear part of open doors in both directions. Keep door collisions enabled and document the movement rules in the design guide.

- Replace the fixed 4 HP retreat setting with a shared half-health rule for lumberjacks and archers. Keep them out of combat until fully healed, including after a reload. Allow carried apples during recovery and shorter escape routes in tight spaces.
- Keep an injured archer's post reserved until the shift ends. Update the README, design guide and roadmap with the retreat and return rules.

- Keep covered entrance steps outside the room check in existing and new homes. Residents finish crossing the threshold so the door can close behind them before they rest.

- Keep archers without a bow or arrows from targeting creepers. Route around visible creepers within ten blocks, retreat toward twelve blocks where possible and seek missing equipment during patrols. Document the behavior in the design guide.

- Let archers pick up visible items within three blocks regardless of who killed the monster. Allow time for drops to become available after combat and unload full bags.
- Keep archers out of melee against creepers. Shoot only from 6–15 blocks and look for a retreat path when a creeper gets closer.

- Send housed lumberjacks indoors at dusk. Keep them inside at night, retry failed entries and limit combat to nearby enemies indoors.
- Let residents step aside at the entrance and resume their tasks after the other villager passes. Document nighttime rest and doorway priority in the design guide.

- Show resident names within five blocks of the player and keep F6 activity labels at their existing range. Document the distance in the design guide.

- Add seven biome outfits for lumberjacks in 0.2.3. The client selects a checked shirt, hat and plain stitched apron from the villager type. Include the texture generator and document the outfits in the README and design guide.

- Update 0.2.3 to show archers in the vanilla fletcher outfit with their biome style and village armband.
- Divide personal storage between housemates, keep double chests together and give the extra chest to the lumberjack. Show each resident's own chests in F6 and keep all house chests in the village supply list.
- Assign beds by workstation distance in new and saved houses. Document the clothing, storage and bed rules in the design guide.

## 2026-12-17

- Update 0.2.3 to recruit novice fletchers at the exact table of a free archer seat, including existing villagers in saved worlds. Assign the house, name and shift, and show the archer in F6. Leave traded villagers and unrelated tables alone.

- Update 0.2.3 so basement construction and upgrades can clear ores, raw metal blocks and other natural ground within the blueprint. Leave excavation drops beside the builder if storage is full.

- Add a draggable creative inventory scrollbar to the house upgrade materials in 0.2.3. Keep wheel scrolling and track clicks, and adjust the visible rows when the window or list changes.

- Release 0.2.3. Use the planned room floors and entrance for pathfinding during construction and upgrades. Keep workers from climbing through vertical trapdoors and stop routes blocked by new shutters. Update the README with the walking map behavior.

- Set version 0.2.2 and document the density map, settlement rules, pickup and combat changes in the README and design guide.
- Save village centers, show density with F6+2 and check the midpoint of each new lumberjack plot for density 1–16. Completed buildings raise local density without moving existing homes.
- Stop lumberjacks from chasing enemies along dead ends and delay repeat attempts against the same enemy.
- Collect visible items within three blocks while moving and leave excess leaf drops on the ground.

- Allow access to stacked temporary chests from the adjacent floor cell. Retry a blocked outdoor workbench route once a second without repeating the swing.

- Set version 0.2.1 and document the new F6 controls, village colors, chest access, grass clearing, biome appearance and crafting speed in the README, blueprint guide and design files.

- Share the ten-tick crafting timer between professions. Let archers use personal supplies at their table and label beds and carpets of any color on the house sign.

- Open and close lids at the point of access for both professions. Let a resident reach either half of a double chest and close the previous lid when changing chests.

- Carry upgrade supplies between permanent and temporary chests. Save cargo between trips, keep partial deliveries and transfer unfinished loads with the estate.

- Start recipes at the workbench without a storage trip. Fetch tools only from the chest the worker visits. Clear grass before the first block and show a waiting state for a blocked workbench route.

- Add a village armband for adults and children. Send the local village name to F6 viewers and share house coordinates and rotations only when F6+0 is enabled.

- Add guard posts to Functional Blocks and set the local biome appearance on villagers spawned with an egg. Sync the village color to the client and match the crafting pose to the shorter recipe time.

- Accept beds and wool carpets of any color in building costs, repairs and upgrades. Use the village dye color without consuming dye and clear grass inside house footprints.

- Require close chest access for both professions. Keep crafting at the table across recipes and halve the workshop time. Route a carried workbench through the new house entrance during installation.

- Fix the guard post loot table for Minecraft 26.3. The invalid explosion condition stopped registry loading before world creation.

- Fill gaps in guard shifts after a death. Count saved duty assignments even when an archer is unloaded, prefer nights on a tie and release the post if the archer loses housing. Update the prototype notes in the README.

- Share melee range, visibility, swing and cooldown checks between archers and lumberjacks. Apply hourly healing before tasks so combat and meals do not skip recovery.

- Leave excess supplies in the chest when the bag has limited space. Share failed-route tracking between posts and chests. Let lumberjacks get dirt for lava emergencies from village storage.

- Let a new applicant seek another job when the workbench already belongs to a resident. Wait for storage chunks only when a transfer is still possible.

- Transfer a grown child's estate by plot even if the table moved. Save a table in transit on death. Keep another worker from moving a reserved table while an heir is growing or storage chunks are unloaded.

- Show the second bed on the residents tab. Display a vacancy, a growing child or the archer's activity and keep the name visible when the resident is unloaded.

- Match adults after all residents have acted for the tick. Release meeting reservations when either adult is unavailable, including chunk unloads. Show food passing between partners and use the villager heart event before birth.

- Release a guard post after eight seconds without progress. Skip each failed route for ten seconds and check the actual block before reserving it again.

- Stop guards from chasing enemies attacking other villagers on duty. Recheck supplies after the last shot, look for loot after a kill and return interrupted meals to the bag for both professions.

- Include temporary chests in village supply searches during upgrades. Keep item counts for chests that stay in place and remove retired storage locations from the index.

- Match a post to the nearest village before reserving it. Keep archers from targeting villagers after friendly fire and align requests for spare apples with the supply retry.

- Update the installation path and explain how to supply archers, craft and assign posts, and find the village banner. List current prototype choices separately from the design rules.

- Set the prototype version to 0.2.0. Use the existing worker outfit for archers. Refresh up to 32 dirty chest records per dimension per tick and recheck chests when a chunk loads.

- Refresh a child's bed after a house upgrade, show the assigned bed in the overlay and check the job block before a birth. Let a lumberjack restore an existing blueprint post without charging for a second block.

- Pair available adults for vacant beds. Consume one food item on a successful birth and release cancelled meetings. Save each child's name, future job, home and maturity time. Children grow up in three to five game days and leave a vacancy if they die.

- Track guard post assignments, reservations and arrivals. Archers look along open directions, keep combat paths within five blocks across and release posts when a shift ends or a post changes. Check post type against blueprints independently of occupancy.

- Add a craftable guard post with a plain drop. Bows and crossbows select the archer, spears select the guard and swords select the knight. Only the top face shows the assigned symbol.

- Let archers gather supplies, craft bows and arrows, patrol, defend villagers, retreat and collect loot. Share inventory unloading with lumberjacks. Each shot consumes one arrow. A wooden sword or bare hands serve as a fallback.

- Register the archer profession and assign archers to a second bed and fletching table. Rotate eight-hour shifts starting at night. Share food, healing, sleep and movement with lumberjacks while keeping construction separate.

- Index village house chests by item and quantity. Refresh changed stores before lookup and check real stacks on pickup. Hungry workers can collect apples from reachable village stores or ask a nearby lumberjack who has more than one.

- Choose a village name, banner dye and one to three contrasting patterns at founding. Show the saved banner and translated name on the residents tab.

- Save village IDs, founding biomes, wood types, homes and residents with the plots. Use village wood for nearby plots and track vacant beds and workstations through upgrades, death and inheritance. Levels 6–11 include an archer seat.

- Extend the game design and roadmap through 0.2.0. Document village names, flags, wood, supplies, housing, children and archer duties. Add acceptance checks for each planned step.

- Raise path costs on red cells near tall obstacles and on furniture so workers take fewer shortcuts. Both remain passable. Update the movement rules in the design document.

- Use wood already carried from a nearby tree for the first table or chest if local wood runs short. Keep house and repair recipes tied to the biome.

- Check claimed sites before the first build, including existing saves. Clear nearby trees first and trace overhanging logs back to a natural tree. Keep other plots protected and pause offline work during clearing.

- Search for trees by horizontal distance from the worker instead of scanning from a territory corner. Finish harvesting the trunk before crafting the first chest or workbench while inventory space allows. Updated the design and project map.

- Help lumberjacks jump onto clear one-block ledges and cut natural leaves above the takeoff point. Check ongoing route progress every five ticks and avoid repeated checks of the same path. Updated the design.

- Keep a stable approach to logs across elevation changes. Track the best distance and remaining steps so pacing does not reset the stall timer. Temporarily avoid a failed side of the trunk when another approach exists. Updated the project map.

- F6 reports the furthest failed site check after a search, including terrain, ownership, soil, dry routes and planting space. Order grading jobs only for the chosen lot. Updated the terrain fixture.

- Measure site elevation at ground level near the planned table. Allow two-block cuts and fills, wildflowers and shallow depressions with grass. Accept natural leaf cover above potential planting spots. Updated the design and roadmap.

- Let workers select wooded plots, favor fewer trees and harvest natural trunks on the chosen site before reserving it. Reuse normal forestry checks, animation and inventory handling. Updated the project map.

- Restore indoor walking preferences and door approaches for registered plots before their residents tick. Save changes to entrances and house levels.

- Save up to 1,024 walking map sections per dimension with the world. Restore surveyed surfaces and known empty cells before workers start moving. Updated the README, design, roadmap and project map.

- Workshop accepts a profession's production rules for recipes, unloading and capacity checks. Worker assembles the lumberjack implementation. Updated fixtures and the project map.

- Separated lumberjack recipes and stock targets from workshop actions. Shared blueprint selection, wood defaults and shears eligibility. Simplified inventory commits and updated the project map.

- Shared block removal, timing and drop collection across forestry, grading, construction and dismantling. The shared action checks the original block and inventory capacity before harvesting. Updated the project map.

- Centralized chest ownership, open-container checks and item lookup for work, food and fire response. Stock now handles stack transfers for any job. Updated callers, fixtures and the project map.

- Shared route boundary checks, standing support, arrival cleanup and walking map zone traversal. The leaf pathfinder now accepts a clearance rule without depending on the tree task.

- Tree approaches now check jump clearance on slopes and can clear an adjacent obstruction even when no complete route is available. The extra pathfinder is allocated only for a detour.

- When the trunk is enclosed or a worker stops making progress, the worker plans a passage through natural leaves. It walks only to the first obstruction, cuts visible leaves and replans. Updated the project map.

- Workers pick up the yard chest before carrying it into their first house. The contents travel with the worker, survive reloads and return to the placed chest.

- Ground filling, covering lava and planting now use the same ten-tick placement action. Updated the design and the timing in planting and grading fixtures.

- House construction, repairs and temporary storage use the common placement action. Workers place chests one at a time and save their progress across reloads.

- Workers carry a crafted chest to its destination, turn toward it and place it over ten ticks. Repairs and workbenches share the placement action, including the held item, swing and sound. Added chest activity labels and updated the project map.

- Shore fills now start from accessible edges. Workers gather up to eight dirt blocks per trip, protect the selected planting spot and can prepare a planting patch at the water's edge.

- Workers prepare uneven plots before carrying the table. They use dirt from leveling, fill shoreline water and holes, and replace sand under the table and a planting spot. They look for more dirt on foot and wait if none is reachable. Added debug states and updated the design and project map.

- Workers now scout on foot while checking nearby plots in small batches. They can reach a workbench from a neighboring step on uneven ground.

- Workers now return with the table before leveling the yard. If the site or path becomes blocked before pickup, they release the new plot and resume scouting. Updated the construction game test for physical transfers.

- Workers scout up to three nearby locations, pause to inspect them and return to the original table. They favor short walks, less leveling and more usable planting spots. Updated the design and project map.

- Workers walk up to the crafting table, take it down, carry it visibly and place it from close range. The same steps apply to house upgrades and survive a world reload.

- Check all four lot rotations near the original table. Limit relocation to 16 horizontal blocks, reject sand and require a dry route to both the yard and a valid planting spot on the actual sapling grid. Show the reason when no nearby site qualifies.

- Moved wake-up times from 07:00–09:00 to 05:00–07:00, including existing workers. Kept individual shift lengths and bedtimes. Updated rainy-night sleep, background work across dawn and schedule documentation.

- Reuse the nearby block lookup for walls, including walls built from stacked stairs. Updated the map legend, design, roadmap and source map.

- Use the rotated house plan to keep rooms neutral and mark a green straight route from one block inside the entrance to the road. Update the route on door removal, replacement and house upgrades. Keep furniture red.

- Removed the plot edge penalty. Check the eight neighboring columns for two-block obstacles, refresh affected neighbors after edits and favor stairs, doorways and their approaches. Reconsider paths when a new obstacle is discovered.

- Use either end of any free intact home bed for approach and start sleep on the pillow. Retry a blocked path instead of sleeping on the floor. Recheck beds during floor sleep. Updated design and roadmap.

- Index road and house bounds without precomputing unvisited terrain. Document the worker survey window, block change handling, cache lifetime and furniture cost in the project guides.

- Use height masks to skip unchanged columns as workers move. Reconsider a route when newly surveyed furniture lies ahead. Approach beds from free floor cells for sleep.

- Replace timed surface scans with a shared sliding 8 by 8 window within three blocks above and below each special worker. Invalidate affected floor, feet and head cells on block edits. Pathfinding and F6 only read stored cells. Skip unchanged overlay packets.

- Give furniture and workstations a high walking cost. Keep them out of standing positions for work and walks, and show them in red in the walking overlay.

- Documented the controls, walking scores, cache, door behavior, item collection and exploration defaults. Added the new navigation and debug files to the source map.

- Keep the door open during the final approach, center workers during vertical movement and start replanned ladder routes at the current rung. Try reaching loose items from an adjacent cell when the exact destination is blocked.

- Hold the debug key and press 1 to toggle a green-to-red 25 by 25 walking preference map. Only viewers receive a local server snapshot once per second. Reuse the mesh data between updates and keep the hotbar selection.

- Share a bounded five-second terrain cache per dimension. Prefer reserved roads, dirt paths, stairs and ladders in worker pathfinding. Penalize walking along house walls. Added vertical path steps and movement on clear ladders.

- Pick up accessible loose items within three blocks, or nine during leisure walks. Respect pickup delays, ownership and bag capacity. Explore different sectors, pause to look around and resume the walk after pickup. Added activity translations.

- Track doors even when already open and close them after the passage clears. Leave powered doors alone. Label workstations, sleeping spots and personal or temporary chests in the F6 view.

- Line up before crossing narrow doors. Retry each inaccessible chest after five seconds and allow forestry with free bag space while collection is blocked.

- Use the same doorway for sleep and shelter. Go indoors in the evening or during rainy leisure. Start sleep at nightfall in rain, prevent thunder or apple collection from blocking sleep, and retry temporary route failures before sleeping outdoors. Updated design and roadmap.

- Route home visits through the rotated entrance, open the door from the landing and cross the threshold before looking for a workstation. Count movement around walls as progress. Updated the source map.

- Fixed left-click tab switching in the house sign screen for Minecraft 26.3.

- Deposit surplus apples and saplings even when the worker has no logs to unload. Keep three apples and enough seedlings for one planting.

- Track natural leaves supported by cut logs across saves for ten minutes. Send decay loot to the worker without spawning item entities, suppress overflow and leave player breaks and unrelated trees alone. Updated forestry documentation.

- Require a visible adjacent position before crafting at a bench. Start the animation on arrival, with both arms circling at a constant rate, ten degrees from center and half a turn apart. Updated the design and roadmap.

- Route to ground positions next to the trunk to avoid targeting the canopy. Share the horizontal reach check with ordinary navigation.

- Walk up to the trunk and cut a two-block-high passage through obstructing natural leaves. Keep the log target and collect drops, respect protected plots and persistent leaves, and show the clearing activity in English and Russian. Updated the design, roadmap and source map.

- Bound fire response time, defer unreachable flames, throttle lava checks during planting and document the emergency dirt allowance, search area and shared fire code.

- Share fire scans across workers in loaded chunks and prioritize visible fires. Avoid lava when siting benches and saplings. Cover exposed sources near a fire or bench with dirt from the bag, a single emergency block or personal storage. Extend workstation route searches across the plot territory and add localized activity labels.

- Finish the last step to a visible position at a chest or bench. Keep the chosen chest while walking, try another approach after a stall and avoid standing in fire.

- Raised worker travel speed by 30% and looped chopping and shearing every four ticks, keeping the arm raised across cycle boundaries. Updated movement and animation notes.

- Updated the controls, source map, blueprint costs, design and roadmap. Marked earlier check results as historical. Included the additional background replay scenario in AbsenceTest without running it.

- Use the platform F6 key and show blocked dismantling targets. Check paths to floor sleeping spots, reuse the chosen route and keep the extended hitbox from shifting the sleeper during physics updates.

- Skip the full canopy scan when the worker does not need leaves. Recognize adjacent trunks rooted in grass, face work targets and keep the tool visible through the strike.

- Check live chest menus before moving storage. Deposit partial stacks into reachable chests, update only changed slots and retry full storage once a second. Use the upgrade difference for spare planks and check support under work positions.

- Right-clicking a registered home sign opens a read-only two-tab screen with local item names, progress bars, axe requirement, resident name, profession and activity. Added server updates and English and Russian translations.

- Added a rebindable F6 overlay with stable per-worker colors, English activity labels and translucent outlines for workers, sleep positions, workbenches and storage.

- Choose a bed or covered floor space beside the bench for sleep. Align the body with its hitbox and name, close the eyes, fold the arms and prevent pushing. Added occasional open-eyed rest on bare grass.

- Clear snow, plants and natural leaves at building positions. Use a reusable work lead to guide loose animals off the site before placing blocks. Leave pets, riders and existing leashes alone.

- Check sight and reachable standing positions before using storage or a bench. Prefer stocked or available chests, search all owned boxes for food, wait for viewers before moving storage and scale four wood stock goals with capacity.

- Upgrades keep matching blocks, chests and benches, reuse reclaimed materials and refresh the level sign. Workers face the job, swing and play sounds when removing blocks. Dismantling takes 20 ticks and placement takes 10.

- Plant from the house outward on a cached five-block grid, leave five blocks clear near roads, plots and borders and renew starter saplings after fruitless surveys. Update neighbors for natural decay, shear nearest leaves first, skip trees with branches beyond the boundary and play block break sounds.

- Slowed navigation to one third speed. Added shared activity synchronization, folded idle arms, a hand grip and a 30-degree swing. Updated the pose fixture and added a source map.

## 2026-12-16

- Fixed idle lumberjacks on snowy sites. Workstations, temporary storage and saplings can replace snow and grass while avoiding fluids. Use spruce in windswept hills and update workers still waiting for the first bench move. Added snowy bench and chest regression checks.

- Restore a missing personal chest with its original orientation and owner. Added checks for removing and returning building supplies, repairing both door halves with one item and rebuilding both workstations while keeping the axe.

- Tested two days of missed work across a real chunk unload and reload. The server test checks the saved owner, work budget, finished house, log balance, health and hunger.

- Added a daily routine test for sleep, healing, meals, weather, actual death drops and a successor who inherits both chests and equips a stored axe.

- Moved worker poses to the NeoForge render state event so a frame reset no longer clears them. Shared the name formatter and added a two-client test for one worker, translated signs, right-click interaction and the rendered tool. Documented its isolated Gradle runs and PowerShell launcher.

- Documented the underground layers in the original files, outdoor runs for all four rotations and new load measurements for 1, 10 and 50 workers.

- Take only the best eligible axe from storage and gather leaves according to demand. Added a mixed-axe check, a real house to the capacity fixture and a workshop supply test for all eleven upgrades.

- Check the existing house and the entire new footprint before dismantling. The catalog test now places ore at the future basement workbench and verifies that the old house and stock stay intact.

- Set minimum axes for levels 1, 4, 7 and 10. Workers keep better axes at all levels and prepare wood, signs, ladders and extra chests for each plan.

- Replaced the three sample houses with eleven author-built homes. Added a repeatable NBT import, basement excavation, rotated workstations and storage, translated wall and hanging signs, and construction from outside the walls. Updated the project guides, client checks, restart fixture and server tests.

- 0.0.3 changes cells and reserved roads to three blocks. Houses occupy 9 by 9 blocks. The rotated work yard has room for 20 temporary chests. Updated grid documentation, negative-coordinate checks and site tests.

- 0.0.6 calculates temporary capacity, builds extra chests from surplus materials and recovers only empty boxes. Added an overflow test and updated storage notes.

- 0.0.2 synchronizes a temporary tool or building block with the right arm without creating inventory items. Client checks cover hand placement. Server tests check cleanup and item counts.

- 0.0.2 adds separate English and Russian Minecraft client checks for translated names, the profession texture and arm poses. The test harness stays out of the release JAR.

- 0.0.5 adds saved grading tasks for shallow soil cuts and fills. The worker checks for obstructions and available dirt before changing the plot. Added a terrain test and documented the limits.

- 0.0.3 traces branches and leaf distance in small steps, reserves all four roots of a wide tree and keeps unfinished cuts through sleep. Added a server test for adjacent trees and persistent leaves.

- 0.0.5 fixes a worker getting stuck in a doorway after the path moved past it. Added individual outdoor tests for all four house rotations.

- 0.0.8 now saves separate growth work for each planted site, honors random tick speed and skips replaced seedlings. Workers that waited for replay capacity get priority on the next tick. Added queue and reload checks.

- 0.0.8 follow-up checks that all nine chunks are present without loading them. Two GameTest processes verify saved inventory and work across shutdown, plus a partially loaded boundary. Added restart instructions and ignored generated Eclipse launch files.

- 0.1.0 packages the prototype and adds installation, template and testing guides. Added outdoor and load scenarios, door handling, bed lookup, replay conflict checks and danger tests. The outdoor test covers a save during construction, repair and a second house.

- 0.0.9 tests three neighboring job sites, competing plot and tree claims, and release of a target. The roadmap explains why village structures are excluded from automatic ownership.

- 0.0.8 records the game clock and pending work in worker data. A shared tick limit controls replay in loaded areas. A test checks two days of work across a reload.

- 0.0.7 adds hunger, meals, healing, danger responses and estate succession. Server checks cover food, work speed and inheriting a house without the old equipment.

- 0.0.6 adds wooden tools, axe and shears selection, equipment checks, temporary chests and staged rebuilding. Game tests check a full destination and tool pickup.

- 0.0.5 adds three NBT houses, rotated wood palettes, material bills, saved construction progress and repairs. Game tests check rotations, a complete hut and a missing wall.

- 0.0.4 adds a personal chest, timed woodworking recipes, restocking and rebuilding the chest or table. Server checks cover plank costs and rebuilding a destroyed chest.

- 0.0.3 adds saved plot reservations, a road strip, bounded paths, bench relocation, tree and planting targets, biome seeds and inventory checks. A server test covers full bags, cutting and replanting.

- 0.0.2 adds saved names in English and Russian, personal schedules, sleep, walks, a plaid jacket and separate arm animations. The server test checks clock boundaries and name persistence.

- 0.0.1 adds the NeoForge build, a single-owner crafting table job, saved worker data, a greeting instead of trade, profiling and a server test. Updated the design, roadmap and build instructions for the chosen platform.

- Converted the game design document and roadmap from revision 0.42 to Markdown in `docs/`. Kept the Russian text and tables and added links to each section.
- Added a README with the project goal, current status, and links to the project files.
- Added instructions for coding agents to check their work and record every project change.
- Started this changelog.
- Added coding rules to `AGENTS.md` for OOP, SOLID, and choosing design patterns. Public classes, interfaces, functions, methods, constructors, variables, fields, and constants now require documentation in Russian.
