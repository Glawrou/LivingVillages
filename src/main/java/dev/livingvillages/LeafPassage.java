package dev.livingvillages;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Ищет маршрут с расчисткой только для рубки. Сам поиск не меняет мир. */
final class LeafPassage extends WalkNodeEvaluator {
    private final ServerLevel world;
    private final Territory area;
    private final Plots plots;

    LeafPassage(ServerLevel world, Territory area) {
        this.world = world;
        this.area = area;
        plots = Plots.of(world);
        setCanOpenDoors(true);
        setCanPassDoors(true);
    }

    boolean removable(BlockPos p) {
        return area.contains(p) && world.isLoaded(p) && TreeSurvey.naturalLeaf(world.getBlockState(p))
            && world.getFluidState(p).isEmpty() && !plots.protectedAt(p);
    }

    private boolean clearable(BlockPos p) {
        var state = world.getBlockState(p);
        return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
            && (state.getCollisionShape(world, p).isEmpty() || removable(p));
    }

    boolean passage(BlockPos feet) {
        if (!area.contains(feet) || !world.isLoaded(feet)) return false;
        var floor = feet.below();
        var ground = world.getBlockState(floor);
        return !ground.is(BlockTags.LEAVES) && !WalkingMap.furniture(ground)
            && ground.isFaceSturdy(world, floor, Direction.UP)
            && (removable(feet) || removable(feet.above())) && clearable(feet) && clearable(feet.above());
    }

    /** Оценивает клетку для планирования прохода, сохраняя обычные ограничения для остальных блоков.
     * @param context окружение поиска
     * @param x координата X
     * @param y высота ног
     * @param z координата Z
     * @param mob работник
     * @return тип прохода после возможной расчистки
     */
    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        var feet = new BlockPos(x, y, z);
        if (!area.contains(feet) || !world.isLoaded(feet) || world.getBlockState(feet.below()).is(BlockTags.LEAVES))
            return PathType.BLOCKED;
        if (passage(feet)) return PathType.WALKABLE;
        return super.getPathTypeOfMob(context, x, y, z, mob);
    }

    // Кардинальные шаги не позволяют срезать угол между двумя стенками листвы.
    @Override
    protected boolean isDiagonalValid(Node diagonal) {
        return false;
    }

    Path find(Villager worker, Set<BlockPos> goals) {
        var start = new BlockPos(area.x(), worker.getBlockY() - 48, area.z());
        var region = new PathNavigationRegion(world, start, start.offset(47, 96, 47));
        return new PathFinder(this, 1024).findPath(region, worker, goals, 80, 0, 1);
    }
}
