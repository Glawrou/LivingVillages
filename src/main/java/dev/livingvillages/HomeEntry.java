package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    static boolean arrived(Villager worker, ServerLevel level, CompoundTag data) {
        var origin = PlotLayout.of(data).origin();
        return indoors(level, origin, worker.blockPosition())
            && !Territory.doorway(origin.offset(Blueprint.current(data).entry())).intersects(worker.getBoundingBox());
    }

    static boolean enter(Villager worker, CompoundTag data, BlockPos target, double speed) {
        boolean fitting = data.contains("building") && data.contains("benchTarget");
        if (!data.contains("plot") || !fitting && (data.getIntOr("tier", 0) < 1 || data.contains("packed"))
            || data.getBooleanOr("replay", false)) return false;
        var level = (ServerLevel)worker.level();
        var origin = PlotLayout.of(data).origin();
        var trade = Trade.of(data);
        boolean insideLot = trade == null ? within(target, origin)
            : new TradePlots.Home(origin, trade.width()).overlaps(target.getX(), target.getZ(), target.getX(), target.getZ());
        if (!insideLot || ConstructionSite.closed(worker, level, origin)) return false;
        var home = fitting ? Blueprint.series(data).at(data.getIntOr("target", 1)) : Blueprint.current(data);
        var doorPos = origin.offset(home.entry());
        Direction inward = home.rotation().rotate(Direction.SOUTH);
        var inside = doorPos.relative(inward);
        var outside = doorPos.relative(inward.getOpposite());
        var feet = worker.blockPosition();
        if (feet.equals(inside) && Territory.doorway(doorPos).intersects(worker.getBoundingBox())) {
            // Координаты ног уже в комнате, но спина ещё в проёме. Дойти до центра клетки.
            worker.getNavigation().stop();
            var center = Vec3.atBottomCenterOf(inside);
            worker.getMoveControl().setWantedPosition(center.x, center.y, center.z, Territory.speed(speed));
            return true;
        }
        if (feet.equals(inside) || indoors(level, origin, feet)
            || trade != null && !level.canSeeSky(feet) && inside.distSqr(feet) <= 16) {
            data.remove("enterUntil");
            data.remove("entryRetry");
            return false;
        }
        if (!level.isLoaded(doorPos) || !level.isLoaded(outside) || !level.isLoaded(inside)) return false;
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
            if (!Territory.around(origin).containsPath(path)) return false;
            if (!nav.moveTo(path, Territory.speed(speed))) return false;
        }
        Access.arrived(data);
        return true;
    }
}
