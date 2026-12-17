package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;

record Territory(int x, int z) {
    static double speed(double factor) {
        return factor * 1.3 / 3;
    }

    static Territory around(BlockPos center) {
        return new Territory((center.getX() & ~15) - 16, (center.getZ() & ~15) - 16);
    }

    boolean loaded(ServerLevel level) {
        var chunks = level.getChunkSource();
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                if (chunks.getChunkNow((x >> 4) + i, (z >> 4) + k) == null) return false;
            }
        }
        return true;
    }

    boolean contains(BlockPos p) {
        return p.getX() >= x && p.getX() < x + 48 && p.getZ() >= z && p.getZ() < z + 48;
    }

    static void climb(Villager worker) {
        var path = worker.getNavigation().getPath();
        if (path == null || path.isDone() || !worker.onClimbable()) return;
        var step = path.getNextNodePos();
        double dy = step.getY() - worker.getY();
        if (dy > .08) worker.getJumpControl().jump();
        if (step.getX() != worker.getBlockX() || step.getZ() != worker.getBlockZ()) return;
        // Нулевая горизонтальная цель не даёт MoveControl принять лестницу за препятствие и прыгнуть вниз.
        worker.getMoveControl().setWantedPosition(worker.getX(), worker.getY(), worker.getZ(), 0);
        var motion = worker.getDeltaMovement();
        worker.setDeltaMovement((step.getX() + .5 - worker.getX()) * .25,
            dy < -.08 ? -.12 : motion.y, (step.getZ() + .5 - worker.getZ()) * .25);
    }

    static void doors(Villager worker, ServerLevel level, CompoundTag data) {
        var feet = worker.blockPosition();
        var path = worker.getNavigation().getPath();
        var next = path == null || path.isDone() ? null : path.getNextNodePos();
        if (data.contains("opened")) {
            var pos = BlockPos.of(data.getLongOr("opened", 0));
            if (level.isLoaded(pos)) {
                var state = level.getBlockState(pos);
                if (state.getBlock() instanceof DoorBlock door && door.isOpen(state)) {
                    var passage = new AABB(pos).expandTowards(0, 1, 0);
                    if (passage.intersects(worker.getBoundingBox())) {
                        data.putBoolean("passedDoor", true);
                        return;
                    }
                    if (pos.equals(next) || !data.contains("passedDoor")
                        && (level.getGameTime() < data.getLongOr("doorGrace", 0)
                            || pos.closerToCenterThan(worker.position(), 2.5) && next != null)) return;
                    if (!level.getEntitiesOfClass(LivingEntity.class, passage, LivingEntity::isAlive).isEmpty()) return;
                    if (!state.getValue(DoorBlock.POWERED)) door.setOpen(worker, level, state, pos, false);
                }
            }
            data.remove("opened");
            data.remove("passedDoor");
            data.remove("doorGrace");
        }
        if (trackDoor(worker, level, data, feet, true)) return;
        if (next != null && next.closerToCenterThan(worker.position(), 2.5)) trackDoor(worker, level, data, next, false);
    }

    private static boolean trackDoor(Villager worker, ServerLevel level, CompoundTag data, BlockPos pos, boolean inDoor) {
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || !door.type().canOpenByHand()) return false;
        if (!door.isOpen(state)) door.setOpen(worker, level, state, pos, true);
        data.putLong("opened", pos.asLong());
        if (inDoor) data.putBoolean("passedDoor", true);
        return true;
    }

    boolean buildFromOutside(Villager worker, BlockPos origin, BlockPos target) {
        if (worker.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("replay", false)) return true;
        var bounds = new net.minecraft.world.phys.AABB(origin).expandTowards(8, 0, 8).inflate(0, 30, 0);
        var nav = worker.getNavigation();
        if (!bounds.contains(worker.position()) && !new net.minecraft.world.phys.AABB(target).intersects(worker.getBoundingBox())
            && target.atY(worker.blockPosition().getY()).closerToCenterThan(worker.position(), 6.5)) {
            nav.stop();
            return true;
        }
        if (worker.tickCount % 10 != 0 && !nav.isDone()) return false;
        var options = new java.util.HashSet<BlockPos>();
        for (int i = 0; i < PlotLayout.SIZE; i++) {
            for (int edge : new int[]{-1, PlotLayout.SIZE}) {
                options.add(origin.offset(edge, 0, i));
                options.add(origin.offset(i, 0, edge));
            }
        }
        options.removeIf(p -> !contains(p) || p.distSqr(target.atY(p.getY())) > 36);
        if (new net.minecraft.world.phys.AABB(target).intersects(worker.getBoundingBox())) {
            options.remove(worker.blockPosition());
        }
        var path = nav.createPath(options, 0);
        if (path != null) nav.moveTo(path, speed(1));
        return false;
    }

    boolean inReach(Villager worker, BlockPos target, double radius) {
        double dx = worker.getX() - target.getX() - .5, dz = worker.getZ() - target.getZ() - .5;
        return dx * dx + dz * dz <= radius * radius;
    }

    boolean approach(Villager worker, BlockPos target, double speed) {
        if (!contains(target)) return false;
        if (worker.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("replay", false)) return true;
        if (speed != .8 && inReach(worker, target, speed == 1 ? 3 : 1)) {
            worker.getNavigation().stop();
            return true;
        }
        var nav = worker.getNavigation();
        if (worker.tickCount % 20 != 0 && !nav.isDone()) return false;
        var path = nav.createPath(target, 1);
        if (path == null) return false;
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (!contains(path.getNodePos(i))) return false;
        }
        nav.moveTo(path, speed(speed));
        return false;
    }

    static boolean replaceable(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && SiteClearance.vegetation(level.getBlockState(pos)) && level.getFluidState(pos).isEmpty();
    }

    static BlockPos surface(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    static boolean settle(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("plot")) return true;
        var bench = BlockPos.of(data.getLongOr("bench", worker.blockPosition().asLong()));
        if (!level.isLoaded(bench) || !level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) return false;
        if (!DryRoute.beside(worker, bench)) {
            var nav = worker.getNavigation();
            if (worker.tickCount % 20 == 0) {
                var path = DryRoute.to(worker, level, Territory.around(bench), bench);
                if (path != null) nav.moveTo(path, speed(1));
            }
            return false;
        }
        worker.getNavigation().stop();
        if (level.getGameTime() < data.getLongOr("searchAfter", 0)) return false;
        int candidate = data.getIntOr("search", 0);
        int cursor = candidate / 4;
        int ring = (int)Math.ceil((Math.sqrt(cursor + 1) - 1) / 2);
        int side = Math.max(1, ring * 2);
        int offset = cursor - (side - 1) * (side - 1);
        int dx = ring == 0 ? 0 : switch (offset / side) {
            case 0 -> offset % side - ring;
            case 1 -> ring;
            case 2 -> ring - offset % side;
            default -> -ring;
        };
        int dz = ring == 0 ? 0 : switch (offset / side) {
            case 0 -> -ring;
            case 1 -> offset % side - ring;
            case 2 -> ring;
            default -> ring - offset % side;
        };
        int px = PlotLayout.align(bench.getX()) + (dx - 1) * PlotLayout.CELL;
        int pz = PlotLayout.align(bench.getZ()) + (dz - 2) * PlotLayout.CELL;
        if (ring > 8) {
            data.putInt("search", 0);
            data.putLong("searchAfter", level.getGameTime() + 100);
            data.putString("blocked", "no nearby dry site");
            return false;
        }
        data.putInt("search", candidate + 1);
        int rotation = worker.getPersistentData().getIntOr("testTurn", (candidate + worker.getId()) & 3);
        var site = new PlotLayout(new BlockPos(px, bench.getY(), pz), rotation);
        if (site.bench().distSqr(bench) > 16 * 16) return false;
        if (!level.hasChunkAt(site.minX(), site.minZ()) || !level.hasChunkAt(site.maxX(), site.maxZ())
            || !level.hasChunkAt(site.maxX(), site.minZ()) || !level.hasChunkAt(site.minX(), site.maxZ())) return false;
        var plot = surface(level, px, pz);
        if (Math.abs(plot.getY() - bench.getY()) > 4) return false;
        int dirt = worker.getInventory().countItem(Blocks.DIRT.asItem());
        Groundwork plan = Groundwork.inspect(level, new PlotLayout(plot, rotation), bench, dirt);
        if (plan == null && bench.getY() != plot.getY()) {
            plot = plot.atY(bench.getY());
            plan = Groundwork.inspect(level, new PlotLayout(plot, rotation), bench, dirt);
        }
        if (plan == null) return false;
        var lot = new PlotLayout(plot, rotation);
        var wood = new Wood(Wood.forBiome(level.getBiome(plot).getRegisteredName()));
        if (!ForestrySite.usable(worker, level, lot, bench, wood)
            || !Plots.of(level).reserve(worker.getUUID(), lot)) return false;
        data.remove("blocked");
        data.remove("search");
        data.remove("searchAfter");
        data.putLong("bench", bench.asLong());
        plan.save(data);
        data.putLong("plot", plot.asLong());
        data.putInt("rotation", rotation);
        data.putString("wood", wood.type());
        return true;
    }

    static void moveBench(Villager worker, ServerLevel level, CompoundTag data, BlockPos plot) {
        if (data.getIntOr("tier", 0) > 0) return;
        var bench = BlockPos.of(data.getLongOr("bench", plot.asLong()));
        var dest = PlotLayout.of(data).bench();
        if (data.getIntOr("tier", 0) == 0 && "minecraft:windswept_hills".equals(data.getStringOr("biome", ""))
            && !data.contains("building") && !data.contains("scan") && !data.contains("tree")
            && !bench.equals(dest) && "oak".equals(data.getStringOr("wood", ""))) data.putString("wood", "spruce");
        if (bench.equals(dest) || !level.hasChunkAt(bench) || !level.hasChunkAt(dest)
            || !level.getBlockState(bench).is(Blocks.CRAFTING_TABLE) || !replaceable(level, dest)) return;
        if (!level.setBlockAndUpdate(bench, Blocks.AIR.defaultBlockState())) return;
        if (!level.setBlockAndUpdate(dest, Blocks.CRAFTING_TABLE.defaultBlockState())) {
            level.setBlockAndUpdate(bench, Blocks.CRAFTING_TABLE.defaultBlockState());
            return;
        }
        data.putLong("bench", dest.asLong());
        worker.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), dest));
        level.getServer().execute(() -> level.getPoiManager().take(type -> worker.getVillagerData()
            .profession().value().heldJobSite().test(type), (type, pos) -> pos.equals(dest), dest, 1));
    }
}
