package dev.livingvillages;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Ведёт разборку выбранного блока. Добыча зачисляется только после успешного изменения мира. */
final class BlockRemoval {
    enum Result { REMOVED, FULL, UNCHANGED }

    private final Villager worker;
    private final ServerLevel level;
    private final CompoundTag data;
    private final BlockPos pos;
    private final BlockState expected;

    BlockRemoval(Villager worker, CompoundTag data, BlockPos pos, BlockState expected) {
        this.worker = worker;
        this.level = (ServerLevel)worker.level();
        this.data = data;
        this.pos = pos;
        this.expected = expected;
    }

    // Сохранённые таймеры работы измеряются в сотых долях тика.
    boolean ready(String timer, long ticks, long duration) {
        WorkAction.look(worker, data, pos);
        long progress = Math.min(duration, data.getLongOr(timer, 0) + ticks);
        data.putLong(timer, progress);
        return progress >= duration;
    }

    long duration(ItemStack tool) {
        float speed = tool.isEmpty() ? 1 : tool.getDestroySpeed(expected);
        return (long)Math.ceil(30 * expected.getDestroySpeed(level, pos) / speed) * 100;
    }

    Result excavate(Container destination, int flags) {
        return collect(destination, Block.getDrops(expected, level, pos, null), flags);
    }

    // При тесном складе оставляем добычу у строителя, чтобы не замуровать её в стене подвала.
    Result clearBasement(Container destination, int flags) {
        var drops = Block.getDrops(expected, level, pos, null);
        var result = collect(destination, drops, flags);
        if (result != Result.FULL) return result;
        if (!remove(flags)) return Result.UNCHANGED;
        for (var stack : drops) Block.popResource(level, worker.blockPosition(), stack);
        return Result.REMOVED;
    }

    Result collect(Container destination, List<ItemStack> drops, int flags) {
        var stock = new Stock(destination);
        if (!stock.add(drops)) return Result.FULL;
        return stock.commit(() -> remove(flags)) ? Result.REMOVED : Result.UNCHANGED;
    }

    boolean remove(int flags) {
        if (!level.isLoaded(pos) || level.getBlockState(pos) != expected
            || !level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags)) return false;
        WorkAction.broken(worker, data, pos, expected);
        return true;
    }
}
