package dev.livingvillages.construction;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.resident.routine.Resting;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.site.Territory;
import dev.livingvillages.stock.PersonalStorage;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.workstation.Workstations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

/// Переносит реальные рабочие блоки между двором и домом, сохраняя владельца и вещи.
public final class HouseSites {
    private final ServerLevel level;
    private final Villager worker;
    private final CompoundTag data;
    private final PlotLayout layout;
    private final Blueprint home;
    private final PersonalStorage storage;

    /// Связывает операции с верстаком и сундуками конкретного дома.
    /// @param level Серверное измерение.
    /// @param worker Житель, выполняющий действие.
    /// @param data Сохраняемое состояние жителя.
    public HouseSites(ServerLevel level, Villager worker, CompoundTag data) {
        this.level = level;
        this.worker = worker;
        this.data = data;
        storage = new PersonalStorage(level, worker);
        layout = PlotLayout.of(data);
        home = data.getIntOr("tier", 0) == 0 ? null : Blueprint.current(data);
    }

    /// Возвращает позицию рабочего блока текущего дома.
    /// @return Координата верстака в блоках мира.
    public BlockPos bench() {
        return home == null || data.contains("packed") ? layout.bench() : layout.origin().offset(home.table().offset());
    }

    /// Выбирает сундуки, которые служат рабочим складом дома.
    /// @param data Сохраняемое состояние жителя.
    /// @return Позиции действующих складских сундуков.
    public static List<BlockPos> stores(CompoundTag data) {
        if (!data.getBooleanOr("splitStores", false) || data.getIntOr("tier", 0) < 6) return allStores(data);
        var plan = Blueprint.current(data);
        var origin = PlotLayout.of(data).origin();
        var split = HouseAllocation.of(plan);
        boolean archer = data.getBooleanOr("archerStores", false);
        return plan.chests().stream().filter(p -> split.forArcher(p.offset()) == archer)
            .map(p -> origin.offset(p.offset())).toList();
    }

    /// Читает полный список сундуков из чертежа дома.
    /// @param data Сохраняемое состояние жителя.
    /// @return Позиции всех предусмотренных сундуков.
    public static List<BlockPos> allStores(CompoundTag data) {
        var layout = PlotLayout.of(data);
        if (data.getIntOr("tier", 0) == 0) return List.of(layout.store());
        return Blueprint.current(data).chests().stream().map(p -> layout.origin().offset(p.offset())).toList();
    }

    /// Выбирает сундуки, которые служат рабочим складом дома.
    /// @return Позиции действующих складских сундуков.
    public List<BlockPos> stores() { return stores(data); }

    /// Проверяет, пользуется ли кто-либо сундуками дома.
    /// @return true, если хотя бы один сундук занят.
    public boolean busy() {
        for (var p : allStores(data)) {
            if (storage.inUse(p)) return true;
        }
        for (int i = 0; i < TemporaryStorage.count(data); i++) {
            var p = TemporaryStorage.position(data, i);
            if (storage.inUse(p)) return true;
        }
        return false;
    }

    /// Открывает объединённый инвентарь рабочих сундуков дома.
    /// @return Контейнер или null, если рабочий склад недоступен.
    public Container inventory() {
        Container all = null;
        for (var pos : stores()) {
            if (!level.isLoaded(pos)) return null;
            var chest = storage.at(pos);
            if (chest != null) {
                all = all == null ? chest : new CompoundContainer(all, chest);
            }
        }
        return all;
    }

    /// Привязывает установленный сундук к владельцу дома.
    /// @param pos Позиция блока в мире.
    public void bind(BlockPos pos) {
        Workplace.bind(worker, level, data, pos);
    }

    private boolean relocateTable(BlockPos source, BlockPos dest) {
        if (data.getLongOr("bench", source.asLong()) == dest.asLong())
            return level.isLoaded(dest) && Workstations.lumberjack(level.getBlockState(dest));
        if (!level.isLoaded(source) || !Workstations.lumberjack(level.getBlockState(source))) return false;
        data.putLong("bench", source.asLong());
        return BenchMove.request(data, dest);
    }

    private boolean retained(Blueprint.Part part, Blueprint next) {
        return home != null && data.getBooleanOr("differential", false)
            && !Upgrade.between(home, next).remove().contains(part.offset()) && home.footprint().contains(part);
    }

    boolean pack() {
        if (data.contains("packed")) return true;
        Container source = inventory();
        if (source == null || !source.isEmpty() || source.getContainerSize() != 27 * stores().size()) return false;
        var next = Blueprint.series(data).at(Blueprint.constructionTier(data));
        boolean move = !retained(home.table(), next);
        if (move && !relocateTable(bench(), layout.bench())) return false;
        var removed = new ArrayList<Blueprint.Part>();
        for (var part : home.chests()) {
            if (retained(part, next)) continue;
            var pos = layout.origin().offset(part.offset());
            if (!level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
                for (var restore : removed) placeChest(layout.origin().offset(restore.offset()), restore);
                return false;
            }
            removed.add(part);
        }
        data.putInt("packed", home.chests().size());
        return true;
    }

    /// Ищет требуемое состояние сундука с учётом чертежа.
    /// @param pos Позиция блока в мире.
    /// @return Состояние блока сундука.
    public net.minecraft.world.level.block.state.BlockState chestState(BlockPos pos) {
        if (home != null) {
            for (var part : home.chests())
                if (layout.origin().offset(part.offset()).equals(pos)) return part.state();
        }
        return Blocks.CHEST.defaultBlockState();
    }

    /// Восстанавливает объединение соседних половин двойного сундука.
    /// @param pos Позиция блока в мире.
    public void restoreChestPair(BlockPos pos) {
        var state = chestState(pos);
        if (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return;
        var other = pos.relative(ChestBlock.getConnectedDirection(state));
        if (storage.at(other) == null) return;
        // Меняем состояние той же половины сундука, сохраняя её блок-сущность и вещи.
        level.setBlock(other, chestState(other), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    // Прямое восстановление снимка при откате и подготовке тестового мира.
    /// Ставит сундук по чертежу и привязывает его к хозяину.
    /// @param pos Позиция блока в мире.
    /// @param part Блок сундука из чертежа.
    /// @return true, если сундук поставлен.
    public boolean placeChest(BlockPos pos, Blueprint.Part part) {
        var state = part == null ? Blocks.CHEST.defaultBlockState() : part.state();
        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
        storage.mark(pos);
        return true;
    }

    private void loadChest(ChestBlockEntity box, CompoundTag saved) {
        readChest(box, saved);
        storage.mark(box.getBlockPos());
    }

    private void readChest(ChestBlockEntity box, CompoundTag saved) {
        box.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
    }

    private boolean collectYardChest(BlockPos target) {
        if (data.contains("yardCargo")) return true;
        var source = layout.store();
        if (storage.inUse(source) || !(inventory() instanceof ChestBlockEntity box)) return false;
        if (!data.getBooleanOr("replay", false)) {
            Activity.set(data, "breaking_chest");
            var area = Territory.around(layout.origin());
            if (!DryRoute.approach(worker, level, area, source)) {
                data.remove("chestBreak");
                return false;
            }
            WorkAction.look(worker, data, source);
            int elapsed = data.getIntOr("chestBreak", 0) + 1;
            data.putInt("chestBreak", elapsed);
            if (elapsed < 20) return false;
            data.remove("chestBreak");
            if (!Access.visible(worker, worker.getEyePosition(), target)
                && DryRoute.to(worker, level, area, target) == null) return false;
        }
        var saved = box.saveWithoutMetadata(level.registryAccess());
        var previous = level.getBlockState(source);
        box.clearContent();
        if (!new BlockRemoval(worker, data, source, previous).remove(Block.UPDATE_ALL)) {
            loadChest(box, saved);
            return false;
        }
        data.put("yardCargo", saved);
        return true;
    }

    boolean install(Blueprint plan, Container supplies, long ticks) {
        var destination = layout.origin().offset(plan.table().offset());
        if (!level.isLoaded(destination)) return false;
        if (home == null && !data.contains("yardCargo") && (inventory() == null || supplies.getContainerSize() != 27))
            return false;
        int packed = data.getIntOr("packed", 1);
        int extra = plan.chests().size() - packed;
        int fitted = data.getIntOr("fitted", 0);
        if (extra < 0 || fitted == 0 && !data.contains("yardCargo") && supplies.countItem(Blocks.CHEST.asItem()) < extra)
            return false;
        for (int i = 0; i < plan.chests().size(); i++) {
            var part = plan.chests().get(i);
            var pos = layout.origin().offset(part.offset());
            if (retained(part, plan) || i < fitted) {
                if (storage.inUse(pos) || storage.at(pos) == null) return false;
            } else if (!TerrainSurface.replaceable(level, pos)) return false;
        }
        if (!retained(plan.table(), plan) && !relocateTable(layout.bench(), destination)) return false;
        if (home == null && !collectYardChest(layout.origin().offset(plan.chests().getFirst().offset()))) return false;
        var carried = home == null ? new ChestBlockEntity(layout.store(), Blocks.CHEST.defaultBlockState()) : null;
        if (carried != null) {
            readChest(carried, data.getCompoundOrEmpty("yardCargo"));
        }
        var fittingStock = carried == null ? supplies : carried;
        int reusable = packed;
        for (var part : plan.chests()) if (retained(part, plan)) reusable--;
        for (int i = 0; i < plan.chests().size(); i++) {
            var part = plan.chests().get(i);
            if (retained(part, plan)) continue;
            boolean paid = reusable-- <= 0;
            if (i < fitted) continue;
            var pos = layout.origin().offset(part.offset());
            var cost = new Stock(fittingStock);
            if (paid && !cost.take(Blocks.CHEST, 1)) {
                // В старом сохранении двор мог быть разобран до добавления второй половины.
                if (home == null) break;
                return false;
            }
            if (!cost.commit(() -> BlockPlacement.station(worker, data, pos, part.state(), ticks))) return false;
            if (carried != null && paid) {
                data.put("yardCargo", carried.saveWithoutMetadata(level.registryAccess()));
            }
            data.putInt("fitted", i + 1);
            if (i + 1 < plan.chests().size()) return false;
        }
        if (home == null) {
            var pos = layout.origin().offset(plan.chests().getFirst().offset());
            loadChest((ChestBlockEntity)level.getBlockEntity(pos), data.getCompoundOrEmpty("yardCargo"));
            data.remove("yardCargo");
        }
        data.remove("fitted");
        data.remove("packed");
        data.remove("differential");
        for (var part : plan.parts()) {
            if (part.state().getBlock() instanceof net.minecraft.world.level.block.SignBlock)
                HouseSign.write(level, layout.origin().offset(part.offset()), plan.tier());
        }
        if (!plan.beds().isEmpty()) {
            var bed = layout.origin().offset(plan.beds().getFirst());
            data.putLong("assignedBed", bed.asLong());
            Resting.syncBed(worker, level, data);
        }
        return true;
    }
}
