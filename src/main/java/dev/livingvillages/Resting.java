package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Выбирает место отдыха, укладывает жителя и совмещает область попадания с телом. */
@EventBusSubscriber(modid = "livingvillages")
final class Resting {
    private record Spot(BlockPos feet, Direction facing) {
        BlockPos head() { return feet.relative(facing); }
    }

    static Direction facing(Villager worker, CompoundTag view) {
        var bed = worker.getBedOrientation();
        return bed != null ? bed : Direction.from2DDataValue(view.getIntOr("facing", 0));
    }

    // Физика вычисляет позицию по центру коллайдера. Перед движением возвращаем центр к голове.
    @SubscribeEvent
    static void beforeMovement(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Villager v && v.getPose() == Pose.SLEEPING && Worker.matches(v))
            v.setBoundingBox(v.getDimensions(Pose.SLEEPING).makeBoundingBox(v.position()));
    }

    @SubscribeEvent
    static void bounds(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager v) || v.getPose() != Pose.SLEEPING || !Worker.matches(v)) return;
        var direction = facing(v, Activity.view(v));
        var head = v.position();
        var end = head.relative(direction.getOpposite(), 1.32);
        v.setBoundingBox(new AABB(head, end).inflate(.34, 0, .34).expandTowards(0, .64, 0));
    }

    static void wake(Villager worker, CompoundTag data) {
        if (worker.isSleeping()) worker.stopSleeping();
        if (worker.getPose() == Pose.SLEEPING) {
            worker.setPose(Pose.STANDING);
            worker.refreshDimensions();
        }
        data.remove("nap");
        data.remove("floorSleep");
        data.remove("sleepPath");
        data.remove("homeWait");
        data.remove("sleepFeet");
        data.remove("sleepAxis");
    }

    private static boolean space(ServerLevel level, BlockPos p, boolean roof) {
        return Access.stand(level, p) && (!roof || !level.canSeeSky(p))
            && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir();
    }

    private static Spot floor(ServerLevel level, Villager worker, BlockPos bench) {
        for (int pass = 0; pass < 2; pass++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                var feet = bench.relative(side);
                if (!space(level, feet, true)) continue;
                for (Direction axis : Direction.Plane.HORIZONTAL) {
                    if ((axis == side) != (pass == 0) || axis == side.getOpposite()) continue;
                    var head = feet.relative(axis);
                    if (!space(level, head, true) || !Access.visible(worker, Vec3.atBottomCenterOf(feet).add(0, 1.5, 0), bench))
                        continue;
                    if (feet.closerToCenterThan(worker.position(), 1.15) && Access.visible(worker, worker.getEyePosition(), bench))
                        return new Spot(feet, axis);
                    var path = worker.getNavigation().createPath(feet, 0);
                    if (path != null && path.canReach()) return new Spot(feet, axis);
                }
            }
        }
        return null;
    }

    private static void lie(Villager worker, CompoundTag data, Spot spot, boolean nap) {
        worker.getNavigation().stop();
        data.putInt("facing", spot.facing().get2DDataValue());
        if (!nap) data.putLong("sleep", spot.head().asLong());
        data.putBoolean("floorSleep", true);
        worker.setPose(Pose.SLEEPING);
        worker.setDeltaMovement(Vec3.ZERO);
        worker.setPos(Vec3.atBottomCenterOf(spot.head()));
        worker.setYRot(spot.facing().toYRot());
        worker.setXRot(0);
    }

    static boolean nap(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("nap")) {
            if (level.getGameTime() < data.getLongOr("nap", 0) && worker.getPose() == Pose.SLEEPING
                && grass(level, worker.blockPosition()) && !level.isRaining()) {
                Activity.set(data, "relaxing");
                return true;
            }
            wake(worker, data);
        }
        if (worker.tickCount % 160 != 0 || worker.getRandom().nextInt(3) != 0 || !worker.onGround()
            || level.isRaining() || !grass(level, worker.blockPosition())) return false;
        for (var dir : Direction.Plane.HORIZONTAL) {
            var spot = new Spot(worker.blockPosition(), dir);
            if (!grass(level, spot.head())) continue;
            data.putLong("nap", level.getGameTime() + 160 + worker.getRandom().nextInt(180));
            Activity.set(data, "relaxing");
            lie(worker, data, spot, true);
            return true;
        }
        return false;
    }

    private static boolean grass(ServerLevel level, BlockPos pos) {
        return space(level, pos, false) && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK);
    }

    private static boolean travel(Villager worker, CompoundTag data, java.util.Set<BlockPos> goals) {
        Activity.set(data, "going_home");
        var nav = worker.getNavigation();
        if (data.getIntOr("sleepPath", 0) >= 900) return false;
        data.putInt("sleepPath", data.getIntOr("sleepPath", 0) + 1);
        if (goals.isEmpty()) return false;
        if (!nav.isDone() && goals.contains(nav.getTargetPos()) && worker.tickCount % 40 != 0) return true;
        nav.setRequiredPathLength(80);
        var path = nav.createPath(goals, 0);
        if (path == null || !path.canReach()) return false;
        nav.moveTo(path, Territory.speed(.8));
        return true;
    }

    static void sleep(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("nap")) wake(worker, data);
        Activity.set(data, "sleeping");
        if (worker.isSleeping()) return;
        if (data.contains("floorSleep") && worker.getPose() == Pose.SLEEPING) return;
        var bed = worker.getBrain().getMemory(MemoryModuleType.HOME)
            .filter(home -> home.dimension().equals(level.dimension())).map(net.minecraft.core.GlobalPos::pos).orElse(null);
        boolean housed = data.getIntOr("tier", 0) > 0;
        if (housed) {
            var plan = Blueprint.current(data);
            var origin = PlotLayout.of(data).origin();
            if (HomeEntry.enter(worker, data, origin, .8)) {
                Activity.set(data, "going_home");
                return;
            }
            bed = plan.beds().stream().map(origin::offset).filter(p -> freeBed(level, p)).findFirst().orElse(null);
        }
        if (bed != null && freeBed(level, bed)) {
            data.putLong("sleep", bed.asLong());
            if (bed.closerToCenterThan(worker.position(), 1.8) && Access.visible(worker, worker.getEyePosition(), bed)) {
                worker.getNavigation().stop();
                if (worker.startSleeping(bed)) return;
            } else {
                var options = new java.util.HashSet<BlockPos>();
                for (var side : Direction.Plane.HORIZONTAL) {
                    var feet = bed.relative(side);
                    if (Access.stand(level, feet) && Access.visible(worker,
                        Vec3.atBottomCenterOf(feet).add(0, worker.getEyeHeight(), 0), bed)) options.add(feet);
                }
                if (travel(worker, data, options)) return;
            }
        }
        if (housed) {
            var bench = new HouseSites(level, worker, data).bench();
            var planned = BlockPos.of(data.getLongOr("sleepFeet", 0));
            Spot spot = null;
            if (data.contains("sleepFeet") && !worker.getNavigation().isDone() && worker.tickCount % 40 != 0) {
                var cached = new Spot(planned, Direction.from2DDataValue(data.getIntOr("sleepAxis", 0)));
                if (space(level, planned, true) && space(level, cached.head(), true)) spot = cached;
            }
            if (spot == null) spot = floor(level, worker, bench);
            if (spot != null) {
                data.putLong("sleep", spot.head().asLong());
                if (spot.feet().closerToCenterThan(worker.position(), 1.15) && Access.visible(worker, worker.getEyePosition(), bench)) {
                    lie(worker, data, spot, false);
                    return;
                }
                data.putLong("sleepFeet", spot.feet().asLong());
                data.putInt("sleepAxis", spot.facing().get2DDataValue());
                if (travel(worker, data, java.util.Set.of(spot.feet()))) return;
            }
        }
        if (!worker.onGround()) return;
        if (housed && level.canSeeSky(worker.blockPosition()) && data.getIntOr("homeWait", 0) < 200) {
            Activity.set(data, "going_home");
            data.putInt("homeWait", data.getIntOr("homeWait", 0) + 1);
            return;
        }
        for (var direction : Direction.Plane.HORIZONTAL) {
            var spot = new Spot(worker.blockPosition(), direction);
            if (space(level, spot.head(), false)) {
                lie(worker, data, spot, false);
                return;
            }
        }
        worker.getNavigation().stop();
        worker.setPose(Pose.SLEEPING);
        data.putBoolean("floorSleep", true);
        data.putLong("sleep", worker.blockPosition().asLong());
    }

    private static boolean freeBed(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof BedBlock
            && !level.getBlockState(pos).getValue(BedBlock.OCCUPIED);
    }
}
