package dev.livingvillages;

import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/** Назначает подготовленный заказ одному свободному строителю и возвращает его после прерывания. */
final class TradeOrders {
    static boolean advance(Villager builder, ServerLevel level, CompoundTag action) {
        var saved = action.getStringOr("tradeOrder", "");
        if (!saved.isEmpty()) {
            if (level.getEntity(UUID.fromString(saved)) instanceof Villager owner && owner.isAlive()) {
                var project = Worker.state(owner, level).getCompoundOrEmpty("tradeProject");
                if (builder.getStringUUID().equals(project.getStringOr("builder", "")) && builder.distanceToSqr(owner) < 96 * 96) {
                    if (new TradeHouseWork(level, owner, builder, project).advance())
                        Worker.state(owner, level).remove("tradeProject");
                    else if (project.getLongOr("retry", 0) <= level.getGameTime()) {
                        project.putLong("lease", level.getGameTime() + 200);
                        return true;
                    } else project.remove("lease");
                }
            }
            action.remove("tradeOrder");
            action.remove("tradeBreak");
        }
        if ((builder.tickCount + builder.getId()) % 40 != 0 || !action.contains("village")) return false;
        var jobs = new ArrayList<>(level.getEntitiesOfClass(Villager.class, builder.getBoundingBox().inflate(64),
            resident -> resident.isAlive() && LivingVillages.trade(resident) != null));
        while (!jobs.isEmpty()) {
            var owner = jobs.remove(builder.getRandom().nextInt(jobs.size()));
            var data = Worker.state(owner, level);
            if (!data.contains("tradeProject") || !action.getStringOr("village", "").equals(data.getStringOr("village", ""))) continue;
            var project = data.getCompoundOrEmpty("tradeProject");
            if (project.getBooleanOr("founder", false) && owner != builder) continue;
            if (project.getLongOr("lease", 0) > level.getGameTime() || project.getLongOr("retry", 0) > level.getGameTime()) continue;
            if (!new TradeHouseWork(level, owner, builder, project).canFund()) continue;
            project.putString("builder", builder.getStringUUID());
            project.putLong("lease", level.getGameTime() + 200);
            action.putString("tradeOrder", owner.getStringUUID());
            return true;
        }
        return false;
    }

    static void offer(CompoundTag data, int tier, boolean founder) {
        if (tier == 0 || data.contains("tradeProject")) return;
        var project = new CompoundTag();
        project.putInt("from", data.getIntOr("tier", 0));
        project.putInt("target", tier);
        project.putBoolean("founder", founder);
        data.put("tradeProject", project);
    }
}
