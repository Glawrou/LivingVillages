package dev.livingvillages.resident.safety;

import dev.livingvillages.construction.BlockPlacement;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.site.SiteClearance;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyRun;
import dev.livingvillages.village.Plots;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;

/// Прерывает занятие на время тушения и изолирует открытые источники лавы рядом с очагом или верстаком.
public final class FireResponse {
    private static boolean source(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.LAVA)
            && level.getFluidState(pos).isSource() && level.getFluidState(pos.above()).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    /// Ищет лаву рядом с рабочей позицией.
    /// @param level Серверное измерение.
    /// @param center Центр области в координатах мира.
    /// @return true, если лава обнаружена.
    public static boolean nearLava(ServerLevel level, BlockPos center) {
        for (var p : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
            if (level.isLoaded(p) && level.getBlockState(p).is(Blocks.LAVA)) return true;
        }
        return false;
    }

    private static BlockPos hazard(ServerLevel level, Territory area, BlockPos center) {
        BlockPos best = null;
        for (var p : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 2, 4))) {
            if (!area.contains(p) || !source(level, p) || Plots.of(level).protectedAt(p)) continue;
            if (best == null || p.distSqr(center) < best.distSqr(center)) best = p.immutable();
        }
        return best;
    }

    private static void scan(Villager worker, ServerLevel level, CompoundTag data, Territory area, BlockPos bench, long now) {
        if (!data.contains("fire") && now >= data.getLongOr("fireScan", 0)) {
            data.putLong("fireScan", now + 10);
            if (now >= data.getLongOr("fireRetry", 0)) data.remove("skippedFires");
            List<Long> skipped = Arrays.stream(data.getLongArray("skippedFires").orElseGet(() -> new long[0])).boxed().toList();
            var fire = Plots.of(level).fires().nearest(level, area, worker.blockPosition(), skipped);
            if (fire != null) data.putLong("fire", fire.asLong());
            if (fire == null && !data.contains("lava") && now >= data.getLongOr("lavaRetry", 0)) {
                var lava = hazard(level, area, bench);
                if (lava != null) data.putLong("lava", lava.asLong());
                data.putLong("lavaRetry", now + 100);
            }
        }
    }

    /// Обновляет реакцию жителя на огонь и выполняет подход к безопасной цели.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @return true, если пожарная реакция заняла текущий такт.
    public static boolean react(Villager worker, ServerLevel level, CompoundTag data) {
        long now = level.getGameTime();
        if (data.getBooleanOr("replay", false)) return false;
        var bench = BlockPos.of(data.getLongOr("bench", worker.blockPosition().asLong()));
        var area = Territory.around(BlockPos.of(data.getLongOr("plot", bench.asLong())));
        scan(worker, level, data, area, bench, now);
        boolean fire = data.contains("fire");
        if (!fire && !data.contains("lava")) return false;
        String key = fire ? "fire" : "lava";
        var target = BlockPos.of(data.getLongOr(key, 0));
        if (!area.contains(target) || !level.isLoaded(target)
            || !(fire ? level.getBlockState(target).is(BlockTags.FIRE) : source(level, target))) {
            data.remove(key);
            data.remove("responseTarget");
            data.remove("fireScan");
            worker.getNavigation().stop();
            return false;
        }
        if (data.getLongOr("responseTarget", Long.MIN_VALUE) != target.asLong()) {
            data.putLong("responseTarget", target.asLong());
            data.putLong("responseUntil", now + 800);
        }
        if (now >= data.getLongOr("responseUntil", Long.MAX_VALUE)) {
            defer(data, key, target, now);
            worker.getNavigation().stop();
            return false;
        }
        if (!fire && !dirt(worker, level, data, area)) {
            if (data.contains("fetchDirt")) return true;
            data.remove("responseTarget");
            data.remove("lava");
            data.putLong("lavaRetry", now + 200);
            return false;
        }
        Resting.wake(worker, data);
        if (data.contains("leading")) SiteClearance.lead(worker, level, data, true);
        Activity.set(data, fire ? "extinguishing" : "covering_lava");
        if (!Access.reach(worker, data, target, area, 1.5)) {
            if (data.getLongOr("unreachable", Long.MIN_VALUE) == target.asLong()) {
                defer(data, key, target, now);
                data.remove("unreachable");
                return false;
            }
            return true;
        }
        if (fire) {
            if (level.removeBlock(target, false)) {
                level.levelEvent(LevelEvent.SOUND_EXTINGUISH_FIRE, target, 0);
                var lava = hazard(level, area, target);
                if (lava != null) data.putLong("lava", lava.asLong());
            }
            worker.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        } else {
            if (!BlockPlacement.place(worker, data, target, Blocks.DIRT.defaultBlockState(),
                net.minecraft.world.level.block.Block.UPDATE_ALL, 100)) return true;
            if (worker.getInventory().countItem(Items.DIRT) > 0) worker.getInventory().removeItemType(Items.DIRT, 1);
            else data.putBoolean("usedFireDirt", true);
        }
        data.remove(key);
        data.remove("responseTarget");
        data.remove("fireScan");
        return true;
    }

    private static void defer(CompoundTag data, String key, BlockPos target, long now) {
        data.remove(key);
        data.remove("responseTarget");
        if (key.equals("lava")) {
            data.putLong("lavaRetry", now + 200);
            return;
        }
        var old = data.getLongArray("skippedFires").orElseGet(() -> new long[0]);
        if (old.length == 0) data.putLong("fireRetry", now + 120);
        var skip = Arrays.copyOf(old, old.length + 1);
        skip[old.length] = target.asLong();
        data.putLongArray("skippedFires", skip);
        data.putLong("fireScan", now + 4);
    }

    private static boolean dirt(Villager worker, ServerLevel level, CompoundTag data, Territory area) {
        data.remove("fetchDirt");
        var bag = worker.getInventory();
        if (bag.countItem(Items.DIRT) > 0 || !data.getBooleanOr("usedFireDirt", false)) return true;
        if (!data.contains("plot") || data.contains("moving") || !bag.canAddItem(new ItemStack(Items.DIRT))) return false;
        if (data.getIntOr("tier", 0) > 0 && data.contains("village")) {
            Resting.wake(worker, data);
            if (!new SupplyRun(worker, level, data).collect(java.util.Map.of(Items.DIRT, 1), 1.5)) return false;
            if (bag.countItem(Items.DIRT) > 0) return true;
            data.putBoolean("fetchDirt", true);
            return false;
        }
        var slot = new PersonalStorage(level, worker).find(HouseSites.stores(data), Items.DIRT);
        if (slot == null) return false;
        Resting.wake(worker, data);
        Activity.set(data, "collecting");
        if (!Access.chest(worker, data, slot.position(), 1.5)) {
            if (!data.contains("unreachable")) data.putBoolean("fetchDirt", true);
            return false;
        }
        var reserve = new Stock(bag);
        return reserve.add(List.of(new ItemStack(Items.DIRT))) && reserve.commit(() -> !slot.takeOne().isEmpty());
    }
}
