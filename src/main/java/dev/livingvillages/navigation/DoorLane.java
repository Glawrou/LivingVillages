package dev.livingvillages.navigation;

import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/// Направляет жителя по середине свободной части открытой двери с любой стороны.
/// @param door Позиция нижней половины двери.
/// @param alongZ true, если проход идёт вдоль Z.
/// @param center Координата центра по поперечной оси.
public record DoorLane(BlockPos door, boolean alongZ, double center) {
    private static DoorLane open(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock block) || !block.isOpen(state)) return null;
        var shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) return null;
        var panel = shape.bounds();
        boolean alongZ = panel.getXsize() < panel.getZsize();
        double min = alongZ ? panel.minX : panel.minZ;
        double max = alongZ ? panel.maxX : panel.maxZ;
        double middle = min > 1 - max ? min / 2 : (max + 1) / 2;
        return new DoorLane(pos, alongZ, (alongZ ? pos.getX() : pos.getZ()) + middle);
    }

    /// Выравнивает шаг жителя по центру дверного проёма.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @return true, если движением управляет направляющая двери.
    public static boolean steer(Villager worker, ServerLevel level, CompoundTag data) {
        var control = worker.getMoveControl();
        if (!data.contains("opened") || !control.hasWanted() || data.contains("yieldTo")) return false;
        var pos = BlockPos.of(data.getLongOr("opened", 0));
        if (!pos.closerToCenterThan(worker.position(), 2.2)) return false;
        var lane = open(level, pos);
        if (lane == null) return false;
        var desired = new Vec3(control.getWantedX(), control.getWantedY(), control.getWantedZ());
        var target = lane.align(worker, desired);
        if (target == null) return false;
        control.setWantedPosition(target.x, target.y, target.z, control.getSpeedModifier());
        return true;
    }

    private Vec3 align(Villager worker, Vec3 desired) {
        double plane = (alongZ ? door.getZ() : door.getX()) + .5;
        double depth = (alongZ ? worker.getZ() : worker.getX()) - plane;
        double goal = (alongZ ? desired.z : desired.x) - plane;
        double offset = (alongZ ? worker.getX() : worker.getZ()) - center;
        boolean crossing = Territory.doorway(door).intersects(worker.getBoundingBox());
        if (!crossing && Math.abs(goal) > .1 && depth * goal > 0) return null;
        double forward = alongZ ? desired.z : desired.x;
        if (!crossing && Math.abs(offset) > .075) {
            // До косяка сначала выравниваемся поперёк движения.
            forward = plane + Math.copySign(1, depth);
        }
        return alongZ ? new Vec3(center, desired.y, forward) : new Vec3(forward, desired.y, center);
    }
}
