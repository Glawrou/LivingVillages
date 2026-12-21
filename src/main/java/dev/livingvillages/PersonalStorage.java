package dev.livingvillages;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Проверяет владельца и доступность сундуков без загрузки чанков. */
final class PersonalStorage {
    private static final String OWNER = "livingvillages";
    private final ServerLevel level;
    private final String owner;
    private final Villager worker;

    PersonalStorage(ServerLevel level, Villager worker) {
        this.level = level;
        this.worker = worker;
        owner = worker.getStringUUID();
    }

    PersonalStorage(ServerLevel level, UUID owner) {
        this.level = level;
        worker = null;
        this.owner = owner.toString();
    }

    private static ChestBlockEntity owned(ServerLevel level, BlockPos pos, String owner) {
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChestBlockEntity chest
            && owner.equals(chest.getPersistentData().getStringOr(OWNER, ""))) return chest;
        return null;
    }

    static UUID owner(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return null;
        String owner = chest.getPersistentData().getStringOr(OWNER, "");
        try {
            return owner.isEmpty() ? null : UUID.fromString(owner);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    ChestBlockEntity at(BlockPos pos) {
        // Метка блока хранит владельца участка для наследования и перестройки дома.
        if (worker != null && LivingVillages.archer(worker)) {
            var data = Worker.state(worker, level);
            if (!data.getBooleanOr("archerStores", false) || !HouseSites.stores(data).contains(pos)) return null;
            var builder = Plots.of(level).ownerAt(pos);
            return builder == null ? null : owned(level, pos, builder.toString());
        }
        return owned(level, pos, owner);
    }

    private static void assign(ChestBlockEntity chest, String owner) {
        chest.getPersistentData().putString(OWNER, owner);
        chest.setChanged();
    }

    void mark(BlockPos pos) {
        assign((ChestBlockEntity)level.getBlockEntity(pos), owner);
    }

    static void inherit(ServerLevel level, BlockPos pos, String previous, String successor) {
        var chest = owned(level, pos, previous);
        if (chest != null) assign(chest, successor);
    }

    record Slot(ChestBlockEntity chest, int index) {
        BlockPos position() { return chest.getBlockPos(); }
        ItemStack takeOne() { return chest.removeItem(index, 1); }
    }

    Slot find(Iterable<BlockPos> positions, Item item) {
        for (var pos : positions) {
            var chest = at(pos);
            if (chest == null) continue;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (chest.getItem(i).is(item)) return new Slot(chest, i);
            }
        }
        return null;
    }

    boolean inUse(BlockPos pos) {
        if (!level.isLoaded(pos)) return true;
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity box)) return false;
        for (var player : level.players()) {
            if (player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu menu) {
                var open = menu.getContainer();
                if (open == box || open instanceof CompoundContainer pair && pair.contains(box)) return true;
            }
        }
        return false;
    }
}
