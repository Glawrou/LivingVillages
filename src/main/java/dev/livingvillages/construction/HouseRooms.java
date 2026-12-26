package dev.livingvillages.construction;

import dev.livingvillages.math.geometry.bounds.Bounds2Int;
import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.math.matrix.Matrix2DInt;
import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.site.PlotLayout;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/// Находит полы и внутренние помещения в локальных координатах чертежа.
public final class HouseRooms {
    private static final Map<Blueprint, LongOpenHashSet> ROOMS = new IdentityHashMap<>();

    private HouseRooms() {}

    /// Проверяет, находится ли точка на запланированном полу внутри дома.
    /// @param home Чертёж дома в нужном повороте.
    /// @param feet Локальные координаты ног относительно начала чертежа.
    /// @return true для внутренних клеток на уровне пола, без навеса перед входом.
    public static boolean contains(Blueprint home, BlockPos feet) {
        if (!rooms(home).contains(feet.asLong())) return false;
        var door = home.entry();
        var inward = home.front().getOpposite();
        return Math.abs(feet.getY() - door.getY()) > 1
            || (feet.getX() - door.getX()) * inward.getStepX() + (feet.getZ() - door.getZ()) * inward.getStepZ() > 0;
    }

    /// Перебирает локальные позиции ног на всех полах и под навесом.
    /// @param home Чертёж дома в нужном повороте.
    /// @param action Обработчик упакованных локальных координат Minecraft.
    public static void forEachFloor(Blueprint home, LongConsumer action) {
        rooms(home).forEach(action);
    }

    private static LongOpenHashSet rooms(Blueprint home) {
        return ROOMS.computeIfAbsent(home, HouseRooms::computeRooms);
    }

    private static LongOpenHashSet computeRooms(Blueprint home) {
        // У комнаты есть пол и перекрытие. Свес крыши над двором сам по себе комнатой не считается.
        int width = home.trade() == null ? PlotLayout.SIZE : home.trade().width();
        var ceiling = new Matrix2DInt(width, width, Integer.MIN_VALUE);
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            ceiling.set(p.getX(), p.getZ(), Math.max(ceiling.get(p.getX(), p.getZ()), p.getY()));
        }
        var result = new LongOpenHashSet();
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            if (ceiling.get(p.getX(), p.getZ()) >= p.getY() + 3) result.add(p.above().asLong());
        }
        if (home.trade() != null) addGroundRooms(home, ceiling, result);
        return result;
    }

    private static void addGroundRooms(Blueprint home, Matrix2DInt ceiling, LongOpenHashSet rooms) {
        // В нижнем этаже ремесленных домов полом служит грунт площадки, которого нет в NBT.
        var blocked = new LongOpenHashSet();
        for (var part : home.parts()) {
            int y = part.offset().getY();
            if (y >= 0 && y <= 1 && !part.state().isAir()) blocked.add(part.offset().atY(0).asLong());
        }
        var door = home.entry();
        var inward = home.front().getOpposite();
        var bounds = Bounds2Int.fromMinSize(Vector2Int.ZERO, new Vector2Int(ceiling.width(), ceiling.height()));
        Predicate<BlockPos> inside = pos -> bounds.contains(new Vector2Int(pos.getX(), pos.getZ()))
            && ceiling.get(pos.getX(), pos.getZ()) >= 2 && !blocked.contains(pos.asLong())
            && (pos.getX() - door.getX()) * inward.getStepX() + (pos.getZ() - door.getZ()) * inward.getStepZ() > 0;
        var start = door.relative(inward).atY(0);
        if (!inside.test(start)) return;
        var search = BreadthFirstSearch.search(start, pos -> {
            var neighbors = new ArrayList<BlockPos>(4);
            for (var side : Direction.Plane.HORIZONTAL) {
                var next = pos.relative(side);
                if (inside.test(next)) neighbors.add(next);
            }
            return neighbors;
        }, pos -> false);
        for (var pos : search.nodes()) rooms.add(pos.asLong());
    }

}
