package dev.livingvillages.site;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.navigation.road.VillageTravel;
import dev.livingvillages.resident.Worker;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

/// Рабочая зона из трёх на три чанков.
/// @param x минимальная координата X в блоках
/// @param z минимальная координата Z в блоках
public record Territory(int x, int z) {
    /// Ширина рабочей зоны в блоках.
    public static final int SIZE = 3 * 16;

    /// Переводит множитель скорости в параметр движения жителя.
    /// @param factor Множитель номинальной скорости.
    /// @return Скорость для навигации Minecraft.
    public static double speed(double factor) {
        return factor * 1.3 / 3;
    }

    /// Возвращает зону из чанка указанной точки и восьми соседних чанков.
    /// @param center Позиция в центральном чанке.
    /// @return Рабочая зона из девяти чанков.
    public static Territory around(BlockPos center) {
        return new Territory((center.getX() & ~15) - 16, (center.getZ() & ~15) - 16);
    }

    /// Проверяет доступность девяти чанков рабочей зоны.
    /// @param level Серверное измерение.
    /// @return true, если все чанки уже загружены.
    public boolean loaded(ServerLevel level) {
        var chunks = level.getChunkSource();
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                if (chunks.getChunkNow((x >> 4) + i, (z >> 4) + k) == null) return false;
            }
        }
        return true;
    }

    /// Проверяет принадлежность блока рабочей зоне по горизонтали.
    /// @param p Проверяемая позиция в блоках мира.
    /// @return true, если координаты X и Z внутри зоны.
    public boolean contains(BlockPos p) {
        return p.getX() >= x && p.getX() < x + SIZE && p.getZ() >= z && p.getZ() < z + SIZE;
    }

    /// Продолжает движение в рабочую зону назначения.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param destination Целевая позиция или хранилище для результата операции.
    /// @return true, если житель уже внутри зоны назначения.
    public static boolean enter(Villager worker, ServerLevel level, BlockPos destination) {
        return enter(worker, level, destination, 1);
    }

    static boolean enter(Villager worker, ServerLevel level, BlockPos destination, double speedFactor) {
        var area = around(destination);
        if (area.contains(worker.blockPosition())) return true;
        if (VillageTravel.advance(worker, level, Worker.state(worker, level), destination, speedFactor)) return false;
        var nav = worker.getNavigation();
        if (!nav.isDone() && worker.tickCount % 40 != 0 || worker.tickCount % 10 != 0) return false;
        var goals = new java.util.HashSet<BlockPos>();
        for (int z = -3; z <= 3; z++) {
            for (int x = -3; x <= 3; x++) {
                var column = destination.offset(x, 0, z);
                if (!level.isLoaded(column)) continue;
                var feet = TerrainSurface.above(level, column.getX(), column.getZ());
                if (Access.stand(level, feet)) goals.add(feet);
            }
        }
        if (goals.isEmpty()) return false;
        nav.setRequiredPathLength(80);
        var path = nav.createPath(goals, 1);
        if (DryRoute.safe(level, path)) nav.moveTo(path, speed(speedFactor));
        return false;
    }

    /// Сверяет все узлы пути с границами территории.
    /// @param path Маршрут Minecraft или null.
    /// @return true, если путь задан и целиком лежит внутри зоны.
    public boolean containsPath(Path path) {
        return path != null && accepts(path, 0, (i, pos) -> true);
    }

    /// Разрешает подойти снаружи и проверяет, что путь остаётся на территории после входа.
    /// @param path Проверяемый путь.
    /// @return true, если после первого входа все оставшиеся узлы лежат в зоне.
    public boolean canEnter(Path path) {
        boolean entered = false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (contains(path.getNodePos(i))) entered = true;
            else if (entered) return false;
        }
        return entered;
    }

    /// Проверяет достижимость пути внутри зоны.
    /// @param path Маршрут Minecraft или null.
    /// @return true, если маршрут достижим, а проверенные узлы лежат в зоне и проходят дополнительную проверку, если она передана.
    public boolean canReach(Path path) {
        return path != null && path.canReach() && containsPath(path);
    }

    /// Проверяет достижимость пути внутри зоны.
    /// @param path Маршрут Minecraft или null.
    /// @param allowed Дополнительная проверка индекса и позиции узла маршрута.
    /// @return true, если маршрут достижим, а проверенные узлы лежат в зоне и проходят дополнительную проверку, если она передана.
    public boolean canReach(Path path, BiPredicate<Integer, BlockPos> allowed) {
        return path != null && path.canReach() && accepts(path, path.getNextNodeIndex(), allowed);
    }

    private boolean accepts(Path path, int start, BiPredicate<Integer, BlockPos> allowed) {
        for (int i = start; i < path.getNodeCount(); i++) {
            var pos = path.getNodePos(i);
            if (!contains(pos) || !allowed.test(i, pos)) return false;
        }
        return true;
    }

    /// Управляет подъёмом жителя к следующему узлу пути на лестнице.
    /// @param worker Житель, выполняющий действие.
    public static void climb(Villager worker) {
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

    /// Строит ограничивающий объём дверного проёма.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return Объём проёма в координатах мира.
    public static AABB doorway(BlockPos pos) {
        return new AABB(pos).expandTowards(0, 1, 0);
    }

    /// Управляет открытием и закрытием дверей на пути жителя.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    public static void doors(Villager worker, ServerLevel level, CompoundTag data) {
        var feet = worker.blockPosition();
        var path = worker.getNavigation().getPath();
        var next = path == null || path.isDone() ? null : path.getNextNodePos();
        if (data.contains("opened")) {
            var pos = BlockPos.of(data.getLongOr("opened", 0));
            if (level.isLoaded(pos)) {
                var state = level.getBlockState(pos);
                if (state.getBlock() instanceof DoorBlock door && door.isOpen(state)) {
                    var passage = doorway(pos);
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

    /// Ведёт к доступной клетке рядом с рабочим блоком.
    /// @param worker Житель, выполняющий действие.
    /// @param origin Начало участка в блоках мира.
    /// @param target Позиция цели в блоках мира.
    /// @return true, если житель достиг подходящей позиции.
    public boolean approachBlock(Villager worker, BlockPos origin, BlockPos target) {
        return approachBlock(worker, origin, target, null);
    }

    /// Ведёт к доступной клетке рядом с рабочим блоком.
    /// @param worker Житель, выполняющий действие.
    /// @param origin Начало участка в блоках мира.
    /// @param target Позиция цели в блоках мира.
    /// @param clearance Объём, в котором житель не должен стоять, или null.
    /// @return true, если житель достиг подходящей позиции.
    public boolean approachBlock(Villager worker, BlockPos origin, BlockPos target, AABB clearance) {
        if (worker.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("replay", false)) return true;
        var nav = worker.getNavigation();
        var bounds = worker.getBoundingBox();
        var targetBox = new AABB(target);
        var level = (ServerLevel)worker.level();
        var position = worker.blockPosition();
        if (!targetBox.intersects(bounds) && inReach(worker, target, 6.5)) {
            if (clearance == null || !clearance.intersects(bounds)) {
                nav.stop();
                return true;
            }
            if (DryRoute.clearAtCenter(worker, position, clearance)
                && DryRoute.clearAtCenter(worker, position, targetBox) && Access.stand(level, position)) {
                nav.stop();
                DryRoute.center(worker, position);
                return false;
            }
        }
        if (worker.tickCount % 10 != 0 && !nav.isDone()) return false;
        var options = new java.util.HashSet<BlockPos>();
        // Ищем опору на уровне строителя и у основания дома, даже если цель на крыше или в подвале.
        int y = worker.getBlockY();
        int[] heights = {y, y - 1, y + 1, origin.getY(), origin.getY() + 1};
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz > 36 || dx == 0 && dz == 0) continue;
                var column = target.offset(dx, 0, dz);
                if (!contains(column)) continue;
                for (int height : heights) {
                    var feet = column.atY(height);
                    if (!feet.equals(position) && Access.stand(level, feet) && DryRoute.clearAtCenter(worker, feet, clearance))
                        options.add(feet);
                }
            }
        }
        var path = options.isEmpty() ? null : nav.createPath(options, 0);
        if (containsPath(path) && DryRoute.loaded(level, path)) nav.moveTo(path, speed(1));
        return false;
    }

    /// Проверяет расстояние и прямую видимость цели.
    /// @param worker Житель, выполняющий действие.
    /// @param target Позиция цели в блоках мира.
    /// @param radius Допустимое расстояние в блоках.
    /// @return true, если житель в нужном радиусе и видит цель.
    public boolean inReach(Villager worker, BlockPos target, double radius) {
        double dx = worker.getX() - target.getX() - .5, dz = worker.getZ() - target.getZ() - .5;
        return dx * dx + dz * dz <= radius * radius;
    }

    /// Продолжает пеший подход к указанной точке.
    /// @param worker Житель, выполняющий действие.
    /// @param target Позиция цели в блоках мира.
    /// @param speed Множитель скорости ходьбы.
    /// @return true, если житель уже достаточно близко к цели.
    public boolean approach(Villager worker, BlockPos target, double speed) {
        if (!contains(target)) return false;
        if (worker.getPersistentData().getCompoundOrEmpty("livingvillages").getBooleanOr("replay", false)) return true;
        if (speed != .8 && inReach(worker, target, speed == 1 ? 3 : 1)) {
            worker.getNavigation().stop();
            return true;
        }
        var nav = worker.getNavigation();
        if (worker.tickCount % 20 != 0 && !nav.isDone()) return false;
        var path = nav.createPath(target, 1);
        if (!containsPath(path) || !DryRoute.loaded((ServerLevel)worker.level(), path)) return false;
        nav.moveTo(path, speed(speed));
        return false;
    }
}
