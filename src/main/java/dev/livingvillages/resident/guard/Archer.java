package dev.livingvillages.resident.guard;

import dev.livingvillages.construction.ConstructionSite;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Recovery;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.resident.routine.GroundItems;
import dev.livingvillages.resident.routine.Needs;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.SupplyVisits;
import dev.livingvillages.village.Plots;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;

/// Управляет заселением и суточным распорядком лучника независимо от строительных задач.
/// @param resident Житель, выполняющий работу.
/// @param level Серверное измерение.
/// @param data Сохраняемое состояние жителя.
public record Archer(Villager resident, ServerLevel level, CompoundTag data) {
    private static final int SHIFT = 8000;

    /// Продолжает смену лучника, включая назначение жилья, выход на пост и действия на посту.
    /// @param plots Реестр участков измерения.
    public void tick(Plots plots) {
        if (!data.contains("shift") || !data.getBooleanOr("archerStores", false) || resident.tickCount % 40 == 0) {
            if (data.getLongOr("checkSeat", 0) > level.getGameTime()) return;
            if (!plots.villages().houseArcher(resident.getUUID(), resident.blockPosition(), data)) {
                plots.posts().release(resident.getStringUUID(), data);
                data.remove("shift");
                data.putLong("checkSeat", level.getGameTime() + 40);
                return;
            }
            data.remove("checkSeat");
            initialize();
        }
        Worker.prepareMovement(resident, level, data);
        int start = (data.getIntOr("shift", 0) + 2) * SHIFT;
        int elapsed = Math.floorMod(level.getOverworldClockTime() - start, 24000);
        boolean sleeping = elapsed >= SHIFT && elapsed < 2 * SHIFT;
        var area = Territory.around(PlotLayout.of(data).origin());
        var duty = new PostDuty(resident, level, data, plots.posts(), area);
        boolean onPost = duty.active(elapsed < SHIFT);
        if (data.contains("recovering")) {
            Recovery.rest(resident, level, data, sleeping);
            return;
        }
        if (new ArcherCombat(resident, level, data, area).fight(onPost)) {
            plots.villages().meetings().cancel(resident.getUUID());
            return;
        }
        if (!sleeping && resident.getPose() == Pose.SLEEPING) Resting.wake(resident, data);
        if (Needs.tick(resident, level, data, sleeping, elapsed >= 2 * SHIFT)) {
            if (data.contains("eating")) Activity.set(data, "eating");
            return;
        }
        if (!sleeping && !onPost && SupplyVisits.escort(resident, level, data)) return;
        if (ConstructionSite.closed(resident, level, PlotLayout.of(data).origin())) {
            if (elapsed < SHIFT) {
                if (!duty.attend(SHIFT - elapsed)) patrol();
            } else {
                resident.getNavigation().stop();
                Activity.set(data, "resting");
            }
            return;
        }
        var supplies = new ArcherSupplies(resident, level, data);
        if (data.contains("lootUntil")) {
            if (level.getGameTime() < data.getLongOr("lootUntil", 0)) {
                if (GroundItems.collect(resident, level, data, area, 16)) return;
                if (level.getGameTime() < data.getLongOr("lootCheckAfter", 0)
                    || (resident.tickCount + resident.getId()) % 10 != 0) return;
            }
            if (supplies.unload()) return;
            data.remove("lootUntil");
            data.remove("lootCheckAfter");
        }
        if (sleeping) {
            Resting.sleep(resident, level, data);
            return;
        }
        if (data.getBooleanOr("full", false)) {
            if (supplies.unload()) return;
            data.remove("full");
        }
        if (elapsed >= 2 * SHIFT && elapsed < 22000 && plots.villages().meetings().visit(resident, level, data)) return;
        if ((elapsed >= 2 * SHIFT || resident.getInventory().countItem(Items.ARROW) == 0
            || resident.getInventory().countItem(Items.BOW) == 0)
            && supplies.prepare()) return;
        if (elapsed < SHIFT) {
            if (!duty.attend(SHIFT - elapsed)) patrol();
        }
        else Routine.shelter(resident, data);
    }

    private void initialize() {
        if (!data.contains("archerHealth")) {
            resident.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
            resident.setHealth(30);
            data.putBoolean("archerHealth", true);
            Routine.profile(resident, data);
        }
        Resting.syncBed(resident, level, data);
        var table = BlockPos.of(data.getLongOr("bench", 0));
        Workplace.bind(resident, level, data, table);
    }

    private void patrol() {
        Activity.set(data, "patrol");
        if (!resident.getNavigation().isDone() || resident.tickCount % 20 != 0) return;
        var area = Territory.around(PlotLayout.of(data).origin());
        var random = resident.getRandom();
        int x = area.x() + random.nextInt(Territory.SIZE);
        int z = area.z() + random.nextInt(Territory.SIZE);
        if (level.hasChunkAt(x, z)) area.approach(resident, TerrainSurface.above(level, x, z), 1);
    }
}
