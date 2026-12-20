package dev.livingvillages;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;

/** Передаёт шахтёру доски из сундука после встречи с отдыхающим лесорубом. */
final class MinerRequests {
    static boolean boards(Villager miner, ServerLevel level, CompoundTag data, Item item, int count) {
        var plots = Plots.of(level);
        var stock = plots.villages().stock();
        var village = data.getStringOr("village", "");
        var sources = stock.find(level, village, item, count, pos -> pos.distToCenterSqr(miner.position()) < 48 * 48);
        for (var source : sources) {
            var id = plots.ownerAt(source.pos());
            if (id == null || !(level.getEntity(id) instanceof Villager donor) || !LivingVillages.isWorker(donor)) continue;
            var donorData = Worker.state(donor, level);
            if (!resting(donor, level, donorData)) continue;
            if (!miner.getStringUUID().equals(donorData.getStringOr("minerGuest", ""))
                || donorData.getLongOr("minerVisitUntil", 0) <= level.getGameTime()) {
                if (!Territory.enter(miner, level, donor.blockPosition())) return true;
                Activity.set(data, "collecting");
                if (miner.distanceToSqr(donor) > 9 || !miner.hasLineOfSight(donor)) {
                    Access.beside(miner, data, donor.blockPosition(), Territory.around(donor.blockPosition()));
                    return true;
                }
                if (donorData.getLongOr("minerVisitUntil", 0) > level.getGameTime()) continue;
                donorData.putString("minerGuest", miner.getStringUUID());
                donorData.putLong("minerVisitStore", source.pos().asLong());
                donorData.putLong("minerVisitUntil", level.getGameTime() + 200);
            }
            if (!source.pos().equals(BlockPos.of(donorData.getLongOr("minerVisitStore", 0)))) continue;
            Activity.set(data, "collecting");
            if (!Access.chest(miner, data, source.pos(), Territory.around(source.pos()), 1)
                || !Territory.around(source.pos()).inReach(donor, source.pos(), 3)) return true;
            stock.transfer(level, village, source, miner.getInventory());
            donorData.remove("minerVisitUntil");
            donorData.remove("minerGuest");
            return true;
        }
        return false;
    }

    static boolean escort(Villager donor, ServerLevel level, CompoundTag data) {
        if (data.getLongOr("minerVisitUntil", 0) <= level.getGameTime() || !resting(donor, level, data)) return false;
        String guest = data.getStringOr("minerGuest", "");
        if (guest.isEmpty() || !(level.getEntity(UUID.fromString(guest)) instanceof Villager miner) || !miner.isAlive())
            return false;
        var pos = BlockPos.of(data.getLongOr("minerVisitStore", 0));
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CHEST)) return false;
        Activity.set(data, "collecting");
        Access.chest(donor, data, pos, 1);
        return true;
    }

    private static boolean resting(Villager donor, ServerLevel level, CompoundTag data) {
        return !donor.isSleeping() && !data.contains("building") && !data.contains("moving") && !data.contains("grade")
            && !data.contains("tradeOrder") && !data.contains("recovering") && !data.contains("eating")
            && Routine.profile(donor, data).at(level.getOverworldClockTime()) == Schedule.Activity.LEISURE;
    }
}
