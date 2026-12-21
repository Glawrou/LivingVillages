package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/** Проводит жителя через вход из чертежа, даже если путь в закрытую комнату ещё не найден. */
final class HomeEntry {
    static boolean within(BlockPos pos, BlockPos origin) {
        return pos.getX() >= origin.getX() && pos.getX() < origin.getX() + PlotLayout.SIZE
            && pos.getZ() >= origin.getZ() && pos.getZ() < origin.getZ() + PlotLayout.SIZE;
    }

    static boolean indoors(ServerLevel level, BlockPos origin, BlockPos feet) {
        return within(feet, origin) && !level.canSeeSky(feet)
            && (Plots.of(level).walking().indoors(origin, feet)
                || level.getBlockState(feet).is(net.minecraft.world.level.block.Blocks.LADDER));
    }

    static boolean indoors(ServerLevel level, CompoundTag data, BlockPos feet) {
        var origin = PlotLayout.of(data).origin();
        if (Trade.of(data) == null) return indoors(level, origin, feet);
        var plan = Blueprint.current(data);
        var inside = plan.entry().relative(plan.front().getOpposite());
        var offset = feet.subtract(origin);
        return level.isLoaded(feet) && !level.canSeeSky(feet)
            && (HousePassage.plannedRoom(plan, offset) || inside.equals(offset));
    }

    static boolean arrived(Villager worker, ServerLevel level, CompoundTag data) {
        var origin = PlotLayout.of(data).origin();
        return indoors(level, data, worker.blockPosition())
            && !Territory.doorway(origin.offset(Blueprint.current(data).entry())).intersects(worker.getBoundingBox());
    }

    static boolean enter(Villager worker, CompoundTag data, BlockPos target, double speed) {
        return enter(worker, data, data, target, speed);
    }

    static boolean enter(Villager worker, CompoundTag data, CompoundTag house, BlockPos target, double speed) {
        return enter(worker, data, house, target, speed, true);
    }

    static boolean enterAfterTravel(Villager worker, CompoundTag data, BlockPos target, double speed) {
        return enter(worker, data, data, target, speed, false);
    }

    private static boolean enter(Villager worker, CompoundTag data, CompoundTag house, BlockPos target, double speed,
            boolean planTravel) {
        boolean fitting = house.contains("building") && house.contains("benchTarget");
        if (!house.contains("plot") || !fitting && (house.getIntOr("tier", 0) < 1 || house.contains("packed"))
            || data.getBooleanOr("replay", false)) return false;
        var level = (ServerLevel)worker.level();
        var origin = PlotLayout.of(house).origin();
        var trade = Trade.of(house);
        boolean insideLot = trade == null ? within(target, origin)
            : new TradePlots.Home(origin, trade.width()).overlaps(target.getX(), target.getZ(), target.getX(), target.getZ());
        if (!insideLot || ConstructionSite.closed(worker, level, origin)) return false;
        var home = fitting ? Blueprint.series(house).at(house.getIntOr("target", 1)) : Blueprint.current(house);
        var doorPos = origin.offset(home.entry());
        var outside = doorPos.relative(home.front());
        var inside = doorPos.relative(home.front().getOpposite());
        var feet = worker.blockPosition();
        if (feet.equals(inside) && Territory.doorway(doorPos).intersects(worker.getBoundingBox())) {
            // Координаты ног уже в комнате, но спина ещё в проёме. Дойти до центра клетки.
            worker.getNavigation().stop();
            var center = Vec3.atBottomCenterOf(inside);
            worker.getMoveControl().setWantedPosition(center.x, center.y, center.z, Territory.speed(speed));
            return true;
        }
        if (feet.equals(inside) || indoors(level, house, feet)) {
            data.remove("enterUntil");
            data.remove("entryRetry");
            return false;
        }
        if (!level.isLoaded(doorPos) || !level.isLoaded(outside) || !level.isLoaded(inside)) return false;
        if (planTravel && VillageTravel.advance(worker, level, data, outside, speed)) return true;
        var state = level.getBlockState(doorPos);
        var door = state.getBlock() instanceof DoorBlock block ? block : null;
        if (door == null ? !state.getCollisionShape(level, doorPos).isEmpty() : !door.type().canOpenByHand()) return false;
        long now = level.getGameTime();
        if (now < data.getLongOr("entryRetry", 0)) return false;
        if (!data.contains("enterUntil")) data.putLong("enterUntil", now + 600);
        if (now >= data.getLongOr("enterUntil", now)) {
            data.remove("enterUntil");
            data.putLong("entryRetry", now + 60);
            return false;
        }
        var nav = worker.getNavigation();
        boolean near = feet.equals(doorPos) || outside.closerToCenterThan(worker.position(), 1.05);
        if (near && door != null) {
            if (!door.isOpen(state)) door.setOpen(worker, level, state, doorPos, true);
            data.putLong("opened", doorPos.asLong());
            data.putLong("doorGrace", now + 10);
        }
        var destination = near ? inside : outside;
        if (near && Access.stand(level, inside)) {
            // На пороге не ждём полного пути до сундука. Движение сохраняет обычную коллизию.
            nav.stop();
            var center = Vec3.atBottomCenterOf(inside);
            worker.getMoveControl().setWantedPosition(center.x, center.y, center.z, Territory.speed(speed));
        } else if (nav.isDone() || !destination.equals(nav.getTargetPos())) {
            nav.setRequiredPathLength(80);
            var path = nav.createPath(java.util.Set.of(destination), 0);
            if (path == null || !path.canReach()) {
                data.putLong("entryRetry", now + 20);
                return false;
            }
            var area = Territory.around(origin);
            boolean valid = area.contains(feet) ? area.containsPath(path)
                : area.canEnter(path) && DryRoute.safe(level, path);
            if (!valid) return false;
            if (!nav.moveTo(path, Territory.speed(speed))) return false;
        }
        Access.arrived(data);
        return true;
    }
}
