package dev.livingvillages.resident.guard;

import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.navigation.RouteCooldown;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/// Резервирует пост до начала пути, возвращает дежурного на центр и выбирает сектор обзора.
record PostDuty(Villager guard, ServerLevel level, CompoundTag data, GuardRoster roster, Territory area) {
    private BlockPos post() { return BlockPos.of(data.getLongOr("post", 0)); }

    boolean active(boolean working) {
        if (!data.contains("post")) return false;
        if (!working || !roster.assigned(post(), guard.getStringUUID(), level.getOverworldClockTime())) {
            roster.release(guard.getStringUUID(), data);
            guard.getNavigation().stop();
            return false;
        }
        return data.contains("postArrival");
    }

    private boolean available(BlockPos pos) {
        if (!area.contains(pos) || !level.isLoaded(pos) || ConstructionSite.closed(guard, level, pos)) return false;
        if (!new RouteCooldown(data, "avoidPosts", level.getGameTime()).allows(pos)) return false;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof GuardPost) || state.getValue(GuardPost.DUTY) != GuardPost.Duty.ARCHER.ordinal())
            return false;
        return level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
            && level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty();
    }

    boolean attend(int remaining) {
        long now = level.getOverworldClockTime();
        String owner = guard.getStringUUID();
        if (!data.contains("post")) {
            if (guard.tickCount % 20 != 0) return false;
            var villages = Plots.of(level).villages();
            String village = data.getStringOr("village", "");
            var target = roster.find(guard.blockPosition(), GuardPost.Duty.ARCHER, now,
                pos -> available(pos) && villages.serves(village, pos));
            if (target == null || !roster.reserve(target, GuardPost.Duty.ARCHER, owner, now, now + remaining)) return false;
            data.putLong("post", target.asLong());
            guard.getNavigation().stop();
        }
        var pos = post();
        var feet = pos.above();
        var center = Vec3.atBottomCenterOf(feet);
        Activity.set(data, "watch");
        if (!available(pos)) return abandon(pos);
        if (guard.position().distanceToSqr(center) < 0.04) {
            data.remove("postProgress");
            guard.getNavigation().stop();
            roster.occupy(pos, owner, now);
            if (!data.contains("postArrival")) data.putLong("postArrival", level.getGameTime());
            watch(feet);
        } else if (stalled(center)) {
            return abandon(pos);
        } else if (guard.blockPosition().equals(feet)) {
            guard.getMoveControl().setWantedPosition(center.x, center.y, center.z, Territory.speed(0.6));
        } else if (guard.getNavigation().isDone() || guard.tickCount % 40 == 0) {
            guard.getNavigation().setRequiredPathLength(80);
            var path = guard.getNavigation().createPath(feet, 0);
            if (!area.canReach(path) || !guard.getNavigation().moveTo(path, Territory.speed(1))) return abandon(pos);
        }
        return true;
    }

    private boolean stalled(Vec3 center) {
        long now = level.getGameTime();
        double distance = guard.position().distanceTo(center);
        if (!data.contains("postProgress") || now - data.getLongOr("postAttempt", 0) > 1
            || distance + 0.1 < data.getDoubleOr("postDistance", Double.MAX_VALUE)) {
            data.putDouble("postDistance", distance);
            data.putLong("postProgress", now);
        }
        data.putLong("postAttempt", now);
        return now - data.getLongOr("postProgress", now) > 160;
    }

    private boolean abandon(BlockPos pos) {
        new RouteCooldown(data, "avoidPosts", level.getGameTime()).defer(pos);
        roster.release(guard.getStringUUID(), data);
        guard.getNavigation().stop();
        return false;
    }

    private void watch(BlockPos feet) {
        int dx = 0, dz = 0, openings = 0;
        Direction first = null;
        for (var side : Direction.Plane.HORIZONTAL) {
            var cell = feet.relative(side).above();
            if (!level.isLoaded(cell) || !level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) continue;
            if (first == null) first = side;
            openings++;
            dx += side.getStepX();
            dz += side.getStepZ();
        }
        long time = level.getGameTime() - data.getLongOr("postArrival", 0);
        double angle = openings == 0 || openings == 4 ? time * Math.PI / 100 : Math.atan2(dz, dx);
        if (openings == 2 && dx == 0 && dz == 0)
            angle = Math.atan2(first.getStepZ(), first.getStepX()) + (time / 60 % 2) * Math.PI;
        guard.getLookControl().setLookAt(guard.getX() + 8 * Math.cos(angle), guard.getEyeY(),
            guard.getZ() + 8 * Math.sin(angle), 30, 30);
    }
}
