package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;

/** Переносит реальные рабочие блоки между двором и домом, сохраняя владельца и вещи. */
final class HouseSites {
    private final ServerLevel level;
    private final Villager worker;
    private final CompoundTag data;
    private final PlotLayout layout;
    private final Blueprint home;

    HouseSites(ServerLevel level, Villager worker, CompoundTag data) {
        this.level = level;
        this.worker = worker;
        this.data = data;
        layout = PlotLayout.of(data);
        home = data.getIntOr("tier", 0) == 0 ? null : Blueprint.current(data);
    }

    BlockPos bench() {
        return home == null || data.contains("packed") ? layout.bench() : layout.origin().offset(home.table().offset());
    }

    static List<BlockPos> stores(CompoundTag data) {
        var layout = PlotLayout.of(data);
        if (data.getIntOr("tier", 0) == 0) return List.of(layout.store());
        return Blueprint.current(data).chests().stream().map(p -> layout.origin().offset(p.offset())).toList();
    }

    List<BlockPos> stores() { return stores(data); }

    private boolean inUse(BlockPos pos) {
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

    boolean busy() {
        for (var p : stores()) {
            if (inUse(p)) return true;
        }
        for (int i = 0; i < TemporaryStorage.count(data); i++) {
            var p = TemporaryStorage.position(data, i);
            if (inUse(p)) return true;
        }
        return false;
    }

    Container inventory() {
        Container all = null;
        for (var pos : stores()) {
            if (!level.isLoaded(pos)) return null;
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && chest.getPersistentData().getStringOr("livingvillages", "").equals(worker.getStringUUID())) {
                all = all == null ? chest : new CompoundContainer(all, chest);
            }
        }
        return all;
    }

    void bind(BlockPos pos) {
        data.putLong("bench", pos.asLong());
        worker.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), pos));
        level.getServer().execute(() -> level.getPoiManager().take(worker.getVillagerData().profession().value().heldJobSite(),
            (type, p) -> p.equals(pos), pos, 1));
    }

    private boolean relocateTable(BlockPos source, BlockPos dest) {
        if (data.getLongOr("bench", source.asLong()) == dest.asLong())
            return level.isLoaded(dest) && level.getBlockState(dest).is(Blocks.CRAFTING_TABLE);
        if (!level.isLoaded(source) || !level.getBlockState(source).is(Blocks.CRAFTING_TABLE)) return false;
        data.putLong("bench", source.asLong());
        return BenchMove.request(data, dest);
    }

    private boolean retained(Blueprint.Part part, Blueprint next) {
        return home != null && data.getBooleanOr("differential", false)
            && !Upgrade.to(next).remove().contains(part.offset()) && home.footprint().contains(part);
    }

    boolean pack() {
        if (data.contains("packed")) return true;
        Container source = inventory();
        if (source == null || !source.isEmpty() || source.getContainerSize() != 27 * stores().size()) return false;
        var next = Blueprint.get(data.getIntOr("target", 2), home.wood(), layout.turn());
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

    net.minecraft.world.level.block.state.BlockState chestState(BlockPos pos) {
        if (home != null) {
            for (var part : home.chests())
                if (layout.origin().offset(part.offset()).equals(pos)) return part.state();
        }
        return Blocks.CHEST.defaultBlockState();
    }

    // Прямое восстановление снимка при откате и подготовке тестового мира.
    boolean placeChest(BlockPos pos, Blueprint.Part part) {
        var state = part == null ? Blocks.CHEST.defaultBlockState() : part.state();
        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
        BlockPlacement.markChest(level, worker, pos);
        return true;
    }

    boolean install(Blueprint plan, Container supplies, long ticks) {
        var destination = layout.origin().offset(plan.table().offset());
        if (!level.isLoaded(destination)) return false;
        if (home == null && (inventory() == null || supplies.getContainerSize() != 27)) return false;
        int packed = data.getIntOr("packed", 1);
        int extra = plan.chests().size() - packed;
        int fitted = data.getIntOr("fitted", 0);
        if (extra < 0 || fitted == 0 && supplies.countItem(Blocks.CHEST.asItem()) < extra)
            return false;
        for (int i = 0; i < plan.chests().size(); i++) {
            var part = plan.chests().get(i);
            var pos = layout.origin().offset(part.offset());
            if (retained(part, plan) || i < fitted) {
                if (inUse(pos) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity existing)
                    || !worker.getStringUUID().equals(existing.getPersistentData().getStringOr("livingvillages", ""))) return false;
            } else if (!Territory.replaceable(level, pos)) return false;
        }
        if (!retained(plan.table(), plan) && !relocateTable(layout.bench(), destination)) return false;
        int reusable = packed;
        for (var part : plan.chests()) if (retained(part, plan)) reusable--;
        for (int i = 0; i < plan.chests().size(); i++) {
            var part = plan.chests().get(i);
            if (retained(part, plan)) continue;
            boolean paid = reusable-- <= 0;
            if (i < fitted) continue;
            var pos = layout.origin().offset(part.offset());
            var cost = new Stock(supplies);
            if (paid && !cost.take(Blocks.CHEST, 1)) return false;
            if (!cost.commit(() -> BlockPlacement.station(worker, data, pos, part.state(), ticks))) return false;
            data.putInt("fitted", i + 1);
            if (i + 1 < plan.chests().size()) return false;
        }
        if (home == null) {
            var pos = layout.origin().offset(plan.chests().getFirst().offset());
            var dest = (ChestBlockEntity)level.getBlockEntity(pos);
            if (!Rebuild.transfer(supplies, dest) || !level.setBlockAndUpdate(layout.store(), Blocks.AIR.defaultBlockState()))
                return false;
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
            worker.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
        }
        return true;
    }
}
