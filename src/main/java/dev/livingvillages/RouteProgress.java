package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Path;

/** Запоминает выбранную точку подхода и лучший результат, чтобы отличать обход от хождения по кругу. */
final class RouteProgress {
    private static final int STALL_TICKS = 50;
    private static final int RETRY_TICKS = 120;
    private final CompoundTag state;
    private final long now;

    RouteProgress(CompoundTag state, long now) {
        this.state = state;
        this.now = now;
    }

    BlockPos target() {
        return state.contains("stand") ? BlockPos.of(state.getLongOr("stand", 0)) : null;
    }

    boolean hasFailures() {
        return now < state.getLongOr("retry", 0);
    }

    boolean coolingDown(BlockPos pos) {
        return now < state.getLongOr(Long.toString(pos.asLong()), 0);
    }

    void select(BlockPos pos) {
        if (pos.equals(target())) return;
        state.putLong("stand", pos.asLong());
        state.putLong("since", now);
        state.remove("best");
        state.remove("remaining");
    }

    boolean stalled(Villager worker, Path path) {
        var goal = target();
        if (goal == null) return false;
        var feet = worker.blockPosition();
        // Вертикальные колебания при прыжке сами по себе не считаются продвижением.
        double distance = feet.atY(goal.getY()).distSqr(goal);
        boolean closer = distance < state.getDoubleOr("best", Double.MAX_VALUE);
        if (closer) state.putDouble("best", distance);
        boolean following = path != null && !path.isDone() && goal.equals(path.getTarget());
        int remaining = following ? path.getNodeCount() - path.getNextNodeIndex() : Integer.MAX_VALUE;
        boolean advanced = remaining < state.getIntOr("remaining", Integer.MAX_VALUE);
        if (advanced) state.putInt("remaining", remaining);
        if (closer || advanced) state.putLong("since", now);
        if (now - state.getLongOr("since", now) < STALL_TICKS) return false;
        state.putLong("retry", now + RETRY_TICKS);
        state.putLong(Long.toString(goal.asLong()), now + RETRY_TICKS);
        state.remove("stand");
        return true;
    }
}
