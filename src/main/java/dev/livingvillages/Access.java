package dev.livingvillages;

import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Выбирает доступную точку перед рабочим блоком и проверяет прямую видимость. */
final class Access {
    static boolean visible(Villager worker, Vec3 eyes, BlockPos pos) {
        if (pos.distToCenterSqr(eyes) > 10) return false;
        var hit = worker.level().clip(new ClipContext(eyes, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, worker));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    static boolean stand(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
            && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
            && level.getFluidState(pos).isEmpty();
    }

    static boolean reach(Villager worker, CompoundTag data, BlockPos target) {
        var level = (ServerLevel)worker.level();
        if (!level.isLoaded(target)) return false;
        if (data.getBooleanOr("replay", false)) return true;
        var nav = worker.getNavigation();
        if (visible(worker, worker.getEyePosition(), target)) {
            nav.stop();
            WorkAction.look(worker, data, target);
            data.remove("unreachable");
            return true;
        }
        if (data.getLongOr("route", 0) == target.asLong() && worker.tickCount % 20 != 0
            && (!nav.isDone() || data.contains("unreachable"))) return false;
        data.putLong("route", target.asLong());
        var area = Territory.around(PlotLayout.of(data).origin());
        var options = new HashSet<BlockPos>();
        for (var pos : BlockPos.betweenClosed(target.offset(-2, -1, -2), target.offset(2, 1, 2))) {
            if (area.contains(pos) && stand(level, pos)
                && visible(worker, Vec3.atBottomCenterOf(pos).add(0, worker.getEyeHeight(), 0), target)) {
                options.add(pos.immutable());
            }
        }
        var path = options.isEmpty() ? null : nav.createPath(options, 0);
        if (path != null && path.canReach()) {
            for (int i = 0; i < path.getNodeCount(); i++) if (!area.contains(path.getNodePos(i))) return false;
            nav.moveTo(path, Territory.speed(1));
            data.remove("unreachable");
        } else data.putLong("unreachable", target.asLong());
        return false;
    }
}
