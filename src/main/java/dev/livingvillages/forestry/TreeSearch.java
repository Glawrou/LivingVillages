package dev.livingvillages.forestry;

import dev.livingvillages.site.Territory;
import java.util.Comparator;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/// Обходит столбцы рабочей зоны от ближайших к дальним, сохраняя курсор между тактами.
public final class TreeSearch {
    private static final int RADIUS = Territory.SIZE - 1;
    private static final BlockPos[] OFFSETS = StreamSupport.stream(BlockPos.betweenClosed(
        -RADIUS, 0, -RADIUS, RADIUS, 0, RADIUS).spliterator(), false)
        .map(BlockPos::immutable).sorted(Comparator.comparingDouble(p -> p.distSqr(BlockPos.ZERO)))
        .toArray(BlockPos[]::new);

    private final Territory area;
    private final BlockPos center;
    private int cursor;

    TreeSearch(Territory area, BlockPos feet, CompoundTag data) {
        this.area = area;
        center = data.contains("scanCenter") ? BlockPos.of(data.getLongOr("scanCenter", 0))
            : new BlockPos(Math.clamp(feet.getX(), area.x(), area.x() + RADIUS), feet.getY(),
                Math.clamp(feet.getZ(), area.z(), area.z() + RADIUS));
        if (data.contains("scanCenter")) cursor = Math.clamp(data.getIntOr("scan", 0), 0, OFFSETS.length);
    }

    BlockPos next() {
        while (cursor < OFFSETS.length) {
            var pos = center.offset(OFFSETS[cursor++]);
            if (area.contains(pos)) return pos;
        }
        return null;
    }

    void save(CompoundTag data) {
        data.putLong("scanCenter", center.asLong());
        data.putInt("scan", cursor);
    }

    /// Сбрасывает курсор и временное состояние поиска дерева.
    /// @param data Сохраняемое состояние жителя.
    public static void reset(CompoundTag data) {
        data.remove("scanCenter");
        data.remove("scan");
    }
}
