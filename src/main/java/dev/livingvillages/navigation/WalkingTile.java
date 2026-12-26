package dev.livingvillages.navigation;

import dev.livingvillages.math.matrix.Matrix3DShort;

/// Хранит измеренные клетки куба 8 × 8 × 8 и кодирует их для сохранения карты.
final class WalkingTile
{
    static final short EMPTY = -1;
    static final int HAZARD = 6;
    private static final int SIZE = 8;
    private static final int COLUMN_MASK = SIZE * SIZE - 1;
    private final Matrix3DShort cells = new Matrix3DShort(SIZE, SIZE, SIZE);
    private final byte[] known = new byte[SIZE * SIZE];
    private long changed;

    static int slot(int x, int y, int z)
    {
        return (x & 7) | ((z & 7) << 3) | ((y & 7) << 6);
    }

    short heightCode(int slot)
    {
        return cells.get(slot);
    }

    int missingInColumn(int column, int mask)
    {
        return mask & ~known[column];
    }

    void remember(int column, int height, short code)
    {
        cells.set(column | (height << 6), code);
        known[column] |= (byte) (1 << height);
    }

    void forget(int slot, long version)
    {
        cells.set(slot, (short) 0);
        known[slot & COLUMN_MASK] &= (byte) ~(1 << (slot >> 6));
        changed = version;
    }

    boolean changedSince(long version)
    {
        return changed > version;
    }

    byte[] pack()
    {
        // 0 обозначает неизвестную клетку, 255 — проверенную пустоту.
        var bytes = new byte[cells.length()];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) cells.get(i);
        return bytes;
    }

    static WalkingTile unpack(byte[] bytes)
    {
        var tile = new WalkingTile();
        if (bytes.length != tile.cells.length()) return null;
        for (int i = 0; i < bytes.length; i++)
        {
            int code = Byte.toUnsignedInt(bytes[i]);
            if (code == 0) continue;
            int type = code >> 5;
            int height = code & 31;
            if (code != 255 && (type < 1 || type > HAZARD || height < 1 || height > 16)) return null;
            tile.remember(i & COLUMN_MASK, i >> 6, code == 255 ? EMPTY : (short) code);
        }
        return tile;
    }
}
