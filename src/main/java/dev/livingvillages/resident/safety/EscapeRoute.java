package dev.livingvillages.resident.safety;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// Подбирает путь от угрозы, не приближающий жителя к ней. Учитывает границы патруля и поста.
/// @param worker Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
/// @param area Рабочая зона, ограничивающая отход.
public record EscapeRoute(Villager worker, ServerLevel level, CompoundTag data, Territory area) {
    /// Выбирает направление безопасного отхода от угрозы.
    /// @param danger Положение опасности в блоках.
    /// @param onPost true для охранника на посту.
    public void backAway(BlockPos danger, boolean onPost) {
        var nav = worker.getNavigation();
        if (level.getGameTime() < data.getLongOr("avoidRetry", 0)) return;
        nav.stop();
        data.putLong("avoidRetry", level.getGameTime() + 10);
        var origin = worker.blockPosition();
        var post = BlockPos.of(data.getLongOr("post", 0));
        double start = origin.distSqr(danger);
        var goals = new java.util.HashSet<BlockPos>();
        var fallback = new java.util.HashSet<BlockPos>();
        int reach = onPost ? 2 : 5;
        double minimum = Math.sqrt(start) + (onPost ? 1 : 4);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                var goal = origin.offset(dx, 0, dz);
                if (onPost && !withinPost(post, goal) || !area.contains(goal) || !level.isLoaded(goal)) continue;
                if (goal.distSqr(danger) <= start) continue;
                if (!Access.stand(level, goal)) goal = TerrainSurface.above(level, goal.getX(), goal.getZ());
                if (Math.abs(goal.getY() - origin.getY()) > 2 || !Access.stand(level, goal)) continue;
                if (goal.distSqr(danger) >= minimum * minimum) goals.add(goal);
                else if (goal.distSqr(danger) > start) fallback.add(goal);
            }
        }
        for (var targets : java.util.List.of(goals, fallback)) {
            if (targets.isEmpty()) continue;
            var path = nav.createPath(targets, 0);
            if (area.canReach(path, (i, p) -> p.distSqr(danger) >= start && (!onPost || withinPost(post, p)))
                && nav.moveTo(path, Territory.speed(onPost ? 1.4 : 1.5))) return;
        }
    }

    /// Проверяет, останется ли клетка в пределах рабочей зоны поста.
    /// @param post Позиция поста в блоках.
    /// @param pos Позиция блока в мире.
    /// @return true для клетки допустимой зоны поста.
    public static boolean withinPost(BlockPos post, BlockPos pos) {
        return Math.abs(pos.getX() - post.getX()) <= 2 && Math.abs(pos.getZ() - post.getZ()) <= 2;
    }
}
