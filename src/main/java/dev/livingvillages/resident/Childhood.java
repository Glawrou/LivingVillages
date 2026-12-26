package dev.livingvillages.resident;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.construction.HouseSites;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.resident.routine.Routine;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.VillageHouse;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// До срока взросления место принадлежит ребёнку, а хозяйство остаётся в реестре наследования.
final class Childhood {
    static boolean waiting(Villager child, ServerLevel level, CompoundTag data, Plots plots) {
        if (child.tickCount % 40 == 0) {
            var role = LivingVillages.archer(child) ? VillageHouse.Role.ARCHER : VillageHouse.Role.LUMBERJACK;
            plots.villages().bind(PlotLayout.of(data).origin(), role, data);
        }
        long left = data.getLongOr("adultAt", 0) - level.getOverworldClockTime();
        if (left > 0) {
            if (child.getAge() != -left) child.setAge((int)-Math.min(left, Integer.MAX_VALUE));
            Territory.doors(child, level, data);
            if (Routine.bedtime(child, level, data)) Resting.sleep(child, level, data);
            else {
                if (child.isSleeping() || data.contains("floorSleep")) Resting.wake(child, data);
                Routine.shelter(child, data);
            }
            return true;
        }
        Resting.wake(child, data);
        child.setAge(0);
        if (!LivingVillages.archer(child)) {
            if (child.tickCount % 20 != 0 || !plots.inheritHome(child.getUUID(), data, level)) return true;
            if (!data.contains("carryingBench")) {
                var bench = net.minecraft.core.BlockPos.of(data.getLongOr("bench", 0));
                new HouseSites(level, child, data).bind(bench);
            }
        }
        data.remove("adultAt");
        return false;
    }
}
