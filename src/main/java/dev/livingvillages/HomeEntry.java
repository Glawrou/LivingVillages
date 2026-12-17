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
    private static boolean within(BlockPos pos, BlockPos origin) {
        return pos.getX() >= origin.getX() && pos.getX() < origin.getX() + PlotLayout.SIZE
            && pos.getZ() >= origin.getZ() && pos.getZ() < origin.getZ() + PlotLayout.SIZE;
    }

    static boolean enter(Villager worker, CompoundTag data, BlockPos target, double speed) {
        if (data.getIntOr("tier", 0) < 1 || !data.contains("plot") || data.contains("moving")
            || data.getBooleanOr("replay", false)) return false;
        var level = (ServerLevel)worker.level();
        var origin = PlotLayout.of(data).origin();
        if (!within(target, origin)) return false;
        var home = Blueprint.current(data);
        var doorPos = origin.offset(home.entry());
        Direction inward = home.rotation().rotate(Direction.SOUTH);
        var inside = doorPos.relative(inward);
        var outside = doorPos.relative(inward.getOpposite());
        var feet = worker.blockPosition();
        int depth = (feet.getX() - doorPos.getX()) * inward.getStepX()
            + (feet.getZ() - doorPos.getZ()) * inward.getStepZ();
        boolean inWing = depth <= 0 && !feet.equals(doorPos) && !feet.equals(outside)
            && within(feet, origin) && !level.canSeeSky(feet)
            && home.parts().stream().anyMatch(part -> part.offset().equals(feet.below().subtract(origin))
                && !part.state().isAir());
        if (inWing || within(feet, origin) && depth > 0 && (!level.canSeeSky(feet) || feet.equals(inside))) {
            data.remove("enterUntil");
            data.remove("entryRetry");
            return false;
        }
        if (!level.isLoaded(doorPos) || !level.isLoaded(outside) || !level.isLoaded(inside)) return false;
        var state = level.getBlockState(doorPos);
        if (!(state.getBlock() instanceof DoorBlock door) || !door.type().canOpenByHand()) return false;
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
        double lateral = inward.getAxis() == Direction.Axis.X
            ? worker.getZ() - doorPos.getZ() - .5 : worker.getX() - doorPos.getX() - .5;
        if (near) {
            if (!door.isOpen(state)) door.setOpen(worker, level, state, doorPos, true);
            data.putLong("opened", doorPos.asLong());
            data.putLong("doorGrace", now + 10);
        }
        var destination = near ? inside : outside;
        if (near && Access.stand(level, inside)) {
            // На пороге не ждём полного пути до сундука. Движение сохраняет обычную коллизию.
            nav.stop();
            // Сначала выравниваемся перед узким проёмом, чтобы не упираться в косяк.
            var center = Vec3.atBottomCenterOf(!feet.equals(doorPos) && Math.abs(lateral) > .16 ? outside : inside);
            worker.getMoveControl().setWantedPosition(center.x, center.y, center.z, Territory.speed(speed));
        } else if (nav.isDone() || !destination.equals(nav.getTargetPos())) {
            nav.setRequiredPathLength(80);
            var path = nav.createPath(java.util.Set.of(destination), 0);
            if (path == null || !path.canReach()) {
                data.putLong("entryRetry", now + 20);
                return false;
            }
            var area = Territory.around(origin);
            for (int i = 0; i < path.getNodeCount(); i++) if (!area.contains(path.getNodePos(i))) return false;
            if (!nav.moveTo(path, Territory.speed(speed))) return false;
        }
        data.remove("unreachable");
        data.remove("route");
        data.remove("standAt");
        return true;
    }
}
