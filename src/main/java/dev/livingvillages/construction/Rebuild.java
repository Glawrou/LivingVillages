package dev.livingvillages.construction;

import dev.livingvillages.forestry.Wood;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.ChestHaul;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.stock.SupplyRun;
import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/// Перестраивает существующий дом, возвращая разобранные материалы.
public final class Rebuild {
    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos origin;
    private final Blueprint.Series plans;
    private final Wood wood;
    private final Container chest;
    private final TemporaryStorage temporary;

    /// Подготавливает обновление дома с переносом материалов между старым домом и складом.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние жителя.
    /// @param chest Сундук или его инвентарь.
    public Rebuild(Villager worker, ServerLevel level, CompoundTag data, Container chest) {
        this.worker = worker;
        this.level = level;
        this.data = data;
        this.chest = chest;
        temporary = new TemporaryStorage(worker, level, data);
        origin = BlockPos.of(data.getLongOr("plot", 0));
        plans = Blueprint.series(data);
        wood = plans.wood();
    }

    private boolean begin(int next) {
        if (next <= 1 || new HouseSites(level, worker, data).busy()) return false;
        var target = plans.at(next);
        var previous = Blueprint.current(data);
        int count = TemporaryStorage.required(chest, previous);
        int extra = target.chests().size() - previous.chests().size();
        if (chest.countItem(Blocks.CHEST.asItem()) < extra) return false;
        var stock = new Stock(chest);
        if (!stock.take(wood.block("planks"), 8 * count)) return false;
        for (var e : Upgrade.between(previous, target).needed().entrySet()) {
            int reserve = e.getKey() == wood.block("planks").asItem() ? 8 * count : 0;
            if (Furnishings.count(chest, e.getKey()) < e.getValue() + reserve) return false;
        }
        if (!Construction.available(level, origin, data, target, previous)) return false;
        if (!temporary.create(count, stock)) return false;
        data.putBoolean("differential", true);
        data.putInt("target", next);
        data.putInt("remove", previous.parts().size() - 1);
        data.putBoolean("moving", true);
        return true;
    }

    /// Продолжает перестройку, включая запрос материалов и обработку временного склада.
    /// @param ticks Длительность в игровых тактах.
    /// @return true, если перестройка или её подготовка заняла текущий такт.
    public boolean advance(long ticks) {
        if (!data.contains("moving")) {
            int next = Equipment.nextTier(data);
            return begin(next) || requestMaterials(next);
        }
        if (data.contains("temporaryLeft")) {
            temporary.placeNext(ticks);
            return true;
        }
        Activity.set(data, data.contains("remove") ? "dismantling" : "moving");
        Container storage = temporary.contents();
        if (storage == null) {
            data.putString("blocked", "missing_storage");
            return true;
        }
        if (data.contains("remove")) {
            if (!data.contains("packed") && chest == null) return true;
            if (!data.contains("packed")) {
                var result = new ChestHaul(worker, level, data).advance(false);
                if (result == ChestHaul.Result.FULL)
                    temporary.expand(new CompoundContainer(chest, storage), wood, plans.at(data.getIntOr("target", 2)), ticks);
                if (result != ChestHaul.Result.DONE) return true;
            }
            if (new HouseSites(level, worker, data).pack()) dismantle(storage, ticks);
        } else if (data.contains("target")) {
            new Construction(worker, level, data, storage).advance(ticks);
        } else {
            if (chest == null) return true;
            var result = new ChestHaul(worker, level, data).advance(true);
            if (result == ChestHaul.Result.FULL) data.putString("blocked", "return_full");
            if (result == ChestHaul.Result.DONE) temporary.recover(chest, storage);
        }
        return true;
    }

    private boolean requestMaterials(int next) {
        if (next <= 1 || chest == null) return false;
        var previous = Blueprint.current(data);
        var target = plans.at(next);
        var missing = new LinkedHashMap<Item, Integer>();
        var required = new LinkedHashMap<>(Upgrade.between(previous, target).needed());
        required.merge(wood.block("planks").asItem(), 8 * TemporaryStorage.required(chest, previous), Integer::sum);
        required.merge(Blocks.CHEST.asItem(), Math.max(0, target.chests().size() - previous.chests().size()), Math::max);
        required.forEach((item, quantity) -> {
            int need = quantity - Furnishings.count(chest, item);
            if (need > 0) missing.put(item, need);
        });
        return new SupplyRun(worker, level, data).construction(missing);
    }

    private void dismantle(Container storage, long ticks) {
        int index = data.getIntOr("remove", -1);
        if (index < 0) {
            data.remove("remove");
            data.putInt("building", 0);
            return;
        }
        var part = plans.at(data.getIntOr("tier", 1)).parts().get(index);
        if (data.getBooleanOr("differential", false) && (part.state().isAir()
                || !plans.upgrade(data.getIntOr("target", 2)).remove().contains(part.offset()))) {
            data.putInt("remove", index - 1);
            return;
        }
        var pos = origin.offset(part.offset());
        if (!level.isLoaded(pos)) return;
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            data.putInt("remove", index - 1);
            return;
        }
        if (!part.matchesExisting(state)) {
            data.putString("blocked", "unexpected block " + part.offset());
            return;
        }
        if (!Territory.around(origin).approachBlock(worker, origin, pos)) {
            data.putString("blocked", "approaching " + part.offset());
            return;
        }
        data.remove("blocked");
        var removal = new BlockRemoval(worker, data, pos, state);
        if (!removal.ready("break", ticks, 2000)) return;
        var materials = new java.util.ArrayList<>(new Blueprint.Part(part.offset(), state).materials());
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity shelf) {
            for (var book : shelf.getItems()) if (!book.isEmpty()) materials.add(book.copy());
        }
        var result = removal.collect(storage, materials,
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
        if (result == BlockRemoval.Result.FULL) {
            temporary.expand(storage, wood, plans.at(data.getIntOr("target", 2)), ticks);
            return;
        }
        if (result == BlockRemoval.Result.REMOVED) {
            data.remove("break");
            data.putInt("remove", index - 1);
        }
    }
}
