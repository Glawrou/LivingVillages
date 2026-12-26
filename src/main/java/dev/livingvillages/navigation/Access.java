package dev.livingvillages.navigation;

import dev.livingvillages.construction.HomeEntry;
import dev.livingvillages.navigation.road.VillageTravel;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.StorageRoute;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/// Выбирает доступную точку перед рабочим блоком и проверяет прямую видимость.
public final class Access {
    /// Проверяет прямую видимость цели в пределах дистанции работы.
    /// @param worker Житель, выполняющий действие.
    /// @param eyes Положение глаз в координатах мира.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если луч достигает цели или проходит без столкновения.
    public static boolean visible(Villager worker, Vec3 eyes, BlockPos pos) {
        if (pos.distToCenterSqr(eyes) > 10) return false;
        var hit = worker.level().clip(new ClipContext(eyes, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, worker));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    /// Сбрасывает состояние поиска подхода после достижения цели.
    /// @param data Состояние жителя.
    public static void arrived(CompoundTag data) {
        data.remove("unreachable");
        data.remove("route");
        data.remove("standAt");
    }

    /// Проверяет наличие твёрдой опоры под клеткой.
    /// @param level Серверное измерение.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true для тропы или подходящего блока с твёрдой верхней гранью.
    public static boolean supported(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        var floor = pos.below();
        var state = level.getBlockState(floor);
        return !WalkingMap.furniture(state)
            && (state.is(Blocks.DIRT_PATH) || state.isFaceSturdy(level, floor, net.minecraft.core.Direction.UP));
    }

    /// Проверяет свободное пространство и опору для пешего подхода.
    /// @param level Серверное измерение.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если у клетки есть опора, место для тела и отсутствуют огонь и жидкость.
    public static boolean stand(ServerLevel level, BlockPos pos) {
        return supported(level, pos) && !level.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)
            && !level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.FIRE)
            && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
            && level.getFluidState(pos).isEmpty();
    }

    // Помогаем только при столкновении с уступом на текущем пути. Прыжок выполняет сам житель.
    /// Просит жителя прыгнуть при столкновении с уступом высотой в один блок.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param next Следующий узел маршрута в блоках мира.
    public static void stepUp(Villager worker, ServerLevel level, BlockPos next) {
        if (!worker.horizontalCollision || !worker.onGround() || worker.onClimbable()
            || next.getY() != worker.getBlockY() + 1 || !stand(level, next)) return;
        var feet = worker.blockPosition();
        if (feet.distManhattan(next.below()) != 1) return;
        var ceiling = feet.above(2);
        if (!level.getBlockState(ceiling).getCollisionShape(level, ceiling).isEmpty()) return;
        worker.getMoveControl().setWantedPosition(next.getX() + .5, next.getY(), next.getZ() + .5, Territory.speed(1));
        worker.getJumpControl().jump();
    }

    /// Подводит жителя к видимой рабочей цели и сохраняет состояние маршрута.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param target Позиция цели в блоках мира.
    /// @return true, если цель доступна для работы.
    public static boolean reach(Villager worker, CompoundTag data, BlockPos target) {
        return reach(worker, data, target, Territory.around(PlotLayout.of(data).origin()), 1);
    }

    /// Подводит жителя к видимой рабочей цели и сохраняет состояние маршрута.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param target Позиция цели в блоках мира.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @param speed Множитель скорости ходьбы.
    /// @return true, если цель доступна для работы.
    public static boolean reach(Villager worker, CompoundTag data, BlockPos target, Territory area, double speed) {
        return reach(worker, data, target, area, speed, false);
    }

    /// Подводит жителя в ближайшую клетку рядом с целью.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param target Позиция цели в блоках мира.
    /// @param area Рабочая зона, ограничивающая подход.
    /// @return true, если житель готов работать рядом с целью.
    public static boolean beside(Villager worker, CompoundTag data, BlockPos target, Territory area) {
        return reach(worker, data, target, area, 1, true);
    }

    /// Начинает переход к рабочему блоку.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param target Позиция цели в блоках мира.
    /// @return true, если житель прибыл к рабочему блоку.
    public static boolean station(Villager worker, CompoundTag data, BlockPos target) {
        Activity.set(data, "walking");
        return beside(worker, data, target, Territory.around(target));
    }

    /// Подводит к доступной половине сундука и запускает анимацию крышки.
    /// @param worker Житель, выполняющий действие.
    /// @param data Состояние жителя.
    /// @param target Позиция цели в блоках мира.
    /// @param speed Множитель скорости ходьбы.
    /// @return true, если житель может пользоваться сундуком.
    public static boolean chest(Villager worker, CompoundTag data, BlockPos target, double speed) {
        return chest(worker, data, target, Territory.around(PlotLayout.of(data).origin()), speed);
    }

    static boolean chest(Villager worker, CompoundTag data, BlockPos target, Territory area, double speed) {
        var level = (ServerLevel)worker.level();
        if (!level.isLoaded(target) || !level.getBlockState(target).is(Blocks.CHEST)) return false;
        var state = level.getBlockState(target);
        var side = target;
        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            var other = target.relative(ChestBlock.getConnectedDirection(state));
            if (area.contains(other) && level.isLoaded(other) && level.getBlockState(other).is(Blocks.CHEST)
                && (data.getLongOr("otherHalf", Long.MIN_VALUE) == target.asLong()
                    || adjacent(worker.blockPosition(), other, true) && visible(worker, worker.getEyePosition(), other))) side = other;
        }
        if (!reach(worker, data, side, area, speed, true)) {
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == side.asLong() && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                if (side.equals(target) && !data.contains("otherHalf")) {
                    data.putLong("otherHalf", target.asLong());
                    data.remove("unreachable");
                } else {
                    data.remove("otherHalf");
                    data.putLong("unreachable", target.asLong());
                }
            }
            return false;
        }
        data.remove("otherHalf");
        if (!data.getBooleanOr("replay", false)) {
            if (data.getLongOr("lidAt", Long.MIN_VALUE) != side.asLong()) closeLid(level, data, true);
            level.blockEvent(side, Blocks.CHEST, 1, 1);
            data.putLong("lid", level.getGameTime() + 12);
            data.putLong("lidAt", side.asLong());
        }
        return true;
    }

    /// Закрывает крышку сундука по окончании анимации и сбрасывает её состояние.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    /// @param force true для закрытия до истечения срока анимации.
    public static void closeLid(ServerLevel level, CompoundTag data, boolean force) {
        if (!data.contains("lid") || !force && data.getLongOr("lid", 0) > level.getGameTime()) return;
        var pos = BlockPos.of(data.getLongOr("lidAt", 0));
        if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.CHEST))
            level.blockEvent(pos, Blocks.CHEST, 1, ChestBlockEntity.getOpenCount(level, pos));
        data.remove("lid");
        data.remove("lidAt");
    }

    private static boolean adjacent(BlockPos feet, BlockPos target, boolean chest) {
        int height = target.getY() - feet.getY();
        return feet.atY(target.getY()).distManhattan(target) == 1 && height >= -1 && height <= (chest ? 2 : 1);
    }

    private static boolean reach(Villager worker, CompoundTag data, BlockPos target, Territory area,
                                 double speed, boolean close) {
        var level = (ServerLevel)worker.level();
        if (!level.isLoaded(target)) return false;
        if (data.getBooleanOr("replay", false)) return true;
        var nav = worker.getNavigation();
        boolean chest = close && level.getBlockState(target).is(Blocks.CHEST);
        boolean beside = adjacent(worker.blockPosition(), target, chest) && area.contains(target)
            && Math.hypot(worker.getX() - target.getX() - .5, worker.getZ() - target.getZ() - .5) <= 1.12;
        if ((!close || beside) && visible(worker, worker.getEyePosition(), target)) {
            nav.stop();
            WorkAction.look(worker, data, target);
            arrived(data);
            return true;
        }
        if (VillageTravel.advance(worker, level, data, target, speed)) return false;
        if (speed == 1 && HomeEntry.enterAfterTravel(worker, data, target, speed)) return false;
        long now = level.getGameTime();
        if (data.getLongOr("route", Long.MIN_VALUE) != target.asLong()) {
            data.remove("unreachable");
            data.putLong("route", target.asLong());
            data.remove("standAt");
            data.remove("avoidStand");
            data.remove("retryRoute");
            nav.stop();
        }
        if (data.getLongOr("retryRoute", 0) > now) return false;
        if (data.contains("standAt")) {
            var end = BlockPos.of(data.getLongOr("standAt", 0));
            double distance = worker.position().distanceTo(Vec3.atBottomCenterOf(end));
            if (!worker.blockPosition().equals(BlockPos.of(data.getLongOr("lastStep", Long.MIN_VALUE)))
                || distance + .08 < data.getDoubleOr("bestDistance", Double.MAX_VALUE)) {
                data.putLong("lastStep", worker.blockPosition().asLong());
                data.putDouble("bestDistance", distance);
                data.putLong("progressAt", now);
            }
            if (now - data.getLongOr("progressAt", now) < 60 && stand(level, end)) {
                if (!nav.isDone() && end.equals(nav.getTargetPos())) return false;
                // Навигация останавливается у края ячейки. Дойти до проверенного центра внутри неё.
                if (worker.blockPosition().equals(end) && distance > .03) {
                    worker.getMoveControl().setWantedPosition(end.getX() + .5, end.getY(), end.getZ() + .5, Territory.speed(speed));
                    return false;
                }
            }
            nav.stop();
            data.putLong("avoidStand", end.asLong());
            data.remove("standAt");
        }
        var options = new HashSet<BlockPos>();
        for (var pos : BlockPos.betweenClosed(target.offset(-2, -3, -2), target.offset(2, 1, 2))) {
            if (close && !adjacent(pos, target, chest)) continue;
            if (pos.asLong() == data.getLongOr("avoidStand", Long.MIN_VALUE)) continue;
            if (!pos.equals(target) && area.contains(pos) && stand(level, pos)
                && visible(worker, Vec3.atBottomCenterOf(pos).add(0, worker.getEyeHeight(), 0), target)) {
                options.add(pos.immutable());
            }
        }
        // Дальний угол рабочей зоны может находиться за пределами обычного поиска пути жителя.
        nav.setRequiredPathLength((float)Math.clamp(Math.sqrt(target.distToCenterSqr(worker.position())) + 16, 48, 80));
        var path = options.isEmpty() ? null : nav.createPath(options, 0);
        if (chest && !options.isEmpty() && data.contains("plot") && (!area.canReach(path) || !DryRoute.loaded(level, path)))
            path = new StorageRoute(worker, level, PlotLayout.of(data), area).find(options);
        if (area.canReach(path) && DryRoute.loaded(level, path) && (path.getTarget().equals(worker.blockPosition())
            || nav.moveTo(path, Territory.speed(speed)))) {
            data.putLong("standAt", path.getTarget().asLong());
            data.putLong("progressAt", now);
            data.remove("bestDistance");
            data.remove("unreachable");
            return false;
        }
        data.remove("avoidStand");
        data.putLong("unreachable", target.asLong());
        data.putLong("retryRoute", now + 20);
        return false;
    }
}
