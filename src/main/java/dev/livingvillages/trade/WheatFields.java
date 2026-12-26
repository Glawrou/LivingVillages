package dev.livingvillages.trade;

import dev.livingvillages.math.geometry.SquareSpiral;
import dev.livingvillages.navigation.RouteCooldown;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.TradePlots;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// Подбирает грядки вокруг дома и по очереди передаёт их пшеничнику.
/// @param worker Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
/// @param plots Реестр участков измерения.
public record WheatFields(Villager worker, ServerLevel level, CompoundTag data, Plots plots) {
    static final int COUNT = 4;
    private static final int APPROACH_TICKS = 200;

    /// Вычисляет границы надела вместе с полосой ограды.
    /// @param field Начало надела в блоках.
    /// @return Область поля с оградой.
    public static TradePlots.Home enclosure(BlockPos field) {
        return new TradePlots.Home(field.offset(-1, 0, -1), WheatField.WIDTH + 2);
    }

    static boolean needsFences(Plots plots, Villager worker, CompoundTag data) {
        var progress = data.getCompoundOrEmpty("fieldProgress");
        return plots.tradePlots().fields(worker.getUUID()).stream()
            .map(pos -> progress.getCompoundOrEmpty(Long.toString(pos.asLong())))
            .anyMatch(field -> field.getBooleanOr("worked", false) && !field.getBooleanOr("fenceComplete", false));
    }

    static List<BlockPos> around(ServerLevel level, Plots plots, UUID owner, TradePlots.Home home,
            List<BlockPos> existing, Predicate<TradePlots.Home> allowed) {
        var fields = new ArrayList<>(existing);
        int width = WheatField.WIDTH;
        int spacing = width + 3;
        for (int i = 1; i < 25 && fields.size() < COUNT; i++) {
            var offset = SquareSpiral.offset(i);
            var column = home.origin().offset(offset.x() * spacing, 0, offset.y() * spacing);
            if (!level.isLoaded(column.offset(width / 2, 0, width / 2))) continue;
            int y = TerrainSurface.above(level, column.getX() + width / 2, column.getZ() + width / 2).getY();
            var corner = column.atY(y);
            var field = enclosure(corner);
            var edge = field.origin();
            var end = edge.offset(field.width() - 1, 0, field.width() - 1);
            if (home.overlaps(edge.getX(), edge.getZ(), end.getX(), end.getZ())
                || fields.stream().map(WheatFields::enclosure)
                    .anyMatch(other -> other.overlaps(edge.getX(), edge.getZ(), end.getX(), end.getZ()))) continue;
            if (plots.tradePlots().availableField(owner, level, plots, field)
                && allowed.test(field) && WheatField.suitable(level, corner)) fields.add(corner);
        }
        return fields;
    }

    void advance() {
        var owner = worker.getUUID();
        var homes = plots.tradePlots();
        var fields = homes.fields(owner);
        if (fields.size() < COUNT && worker.tickCount % 100 == 0) {
            var home = homes.home(owner);
            if (home != null) {
                var nearby = around(level, plots, owner, home, fields, field -> true);
                if (nearby.size() > fields.size()) {
                    if (fields.isEmpty()) data.remove("fieldCell");
                    homes.saveFields(owner, nearby);
                    fields = nearby;
                }
            }
        }
        if (fields.isEmpty()) {
            Activity.set(data, "searching");
            return;
        }
        int index = Math.floorMod(data.getIntOr("fieldIndex", 0), fields.size());
        var field = fields.get(index);
        var retry = new RouteCooldown(data, "fieldRoutes", level.getGameTime());
        if (!retry.allows(field) || !enclosure(field).loaded(level)) {
            next(index, fields.size());
            return;
        }
        if (!Territory.enter(worker, level, field.offset(WheatField.WIDTH / 2, 0, WheatField.WIDTH / 2))) {
            Activity.set(data, "walking");
            int ticks = data.getIntOr("fieldApproachTicks", 0) + 1;
            if (ticks < APPROACH_TICKS) data.putInt("fieldApproachTicks", ticks);
            else {
                retry.defer(field);
                worker.getNavigation().stop();
                next(index, fields.size());
            }
            return;
        }
        data.remove("fieldApproachTicks");
        var progress = data.getCompoundOrEmpty("fieldProgress");
        String key = Long.toString(field.asLong());
        var fieldProgress = progress.getCompoundOrEmpty(key);
        if (data.contains("fieldCell")) {
            if (!fieldProgress.contains("cell")) fieldProgress.putInt("cell", data.getIntOr("fieldCell", 0));
            data.remove("fieldCell");
        }
        var fence = new WheatFence(worker, level, data, field, fieldProgress);
        if (!fieldProgress.getBooleanOr("worked", false) || !fence.advance()) {
            if (new WheatField(worker, level, data, field, fieldProgress).advance()) {
                fieldProgress.putBoolean("worked", true);
                next(index, fields.size());
            }
        }
        progress.put(key, fieldProgress);
        data.put("fieldProgress", progress);
    }

    private void next(int index, int fields) {
        data.remove("fieldApproachTicks");
        data.remove("fieldWork");
        data.putInt("fieldIndex", (index + 1) % fields);
    }
}
