package dev.livingvillages.client.overlay;

import dev.livingvillages.village.PopulationDensity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;

/// Карта с севером сверху. Один пиксель показывает два блока, число под игроком вычисляется точно.
final class DensityMap {
    private static final int SIZE = 88;
    private static final int[] COLORS = {0xee121820, 0xff62cbff, 0xff60dd94, 0xffffce54, 0xffff795b};
    private record Strip(int x, int z, int end, int color) {}
    private final List<Strip> rows = new ArrayList<>();
    private final PopulationDensity density;
    private final BlockPos start;

    DensityMap(PopulationDensity density) {
        this.density = density;
        start = density.corner().offset(8 - SIZE, 0, 8 - SIZE);
        for (int z = 0; z < SIZE; z++) {
            int left = 0;
            int color = color(0, z);
            for (int x = 1; x <= SIZE; x++) {
                int next = x == SIZE ? 0 : color(x, z);
                if (next == color) continue;
                rows.add(new Strip(left, z, x, color));
                left = x;
                color = next;
            }
        }
    }

    private int color(int x, int z) {
        int value = density.at(start.getX() + 2 * x, start.getZ() + 2 * z);
        return COLORS[(value + 15) / 16];
    }

    void draw(GuiGraphicsExtractor graphics, int top) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var pos = mc.player.blockPosition();
        graphics.text(mc.font, "Density " + density.at(pos.getX(), pos.getZ()) + " / 64", 5, top, 0xffffffff, true);
        top += 11;
        for (var strip : rows)
            graphics.fill(5 + strip.x(), top + strip.z(), 5 + strip.end(), top + strip.z() + 1, strip.color());
        marker(graphics, top, density.center(), 0xffff70d5);
        marker(graphics, top, pos, 0xffffffff);
        for (int i = 1; i <= 4; i++)
            graphics.text(mc.font, (16 * i - 15) + "-" + (16 * i), 96, top + 11 * (i - 1), COLORS[i], true);
    }

    private void marker(GuiGraphicsExtractor graphics, int top, BlockPos pos, int color) {
        int x = 5 + Math.floorDiv(pos.getX() - start.getX(), 2);
        int y = top + Math.floorDiv(pos.getZ() - start.getZ(), 2);
        if (x < 5 || x >= SIZE + 5 || y < top || y >= top + SIZE) return;
        graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xff121820);
        graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
    }
}
