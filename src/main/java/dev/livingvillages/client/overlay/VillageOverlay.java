package dev.livingvillages.client.overlay;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.site.Territory;
import dev.livingvillages.village.PopulationDensity;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/// Показывает границы из серверного реестра без обращения к блокам выгруженных чанков.
final class VillageOverlay {
    private static final int BUILDING = 0xff5ebaff, ROAD = 0xffffb647, LAND = 0xff65e59d, CENTER = 0xffff70d5;
    private static final JsonObject ENGLISH = translations();
    private record Building(PlotLayout lot, int width) {}
    private static final List<Building> plots = new ArrayList<>();
    private static final Map<Territory, Integer> areas = new LinkedHashMap<>();
    private static String name = "";
    private static Vec3 center;
    private static PopulationDensity field;
    private static DensityMap map;
    private static long[] previous;
    private static long[] roads = new long[0];
    private static final Map<Long, BlockPos> roadGeometry = new LinkedHashMap<>();

    private static JsonObject translations() {
        try (var stream = VillageOverlay.class.getResourceAsStream("/assets/livingvillages/lang/en_us.json")) {
            if (stream == null) return new JsonObject();
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            return new JsonObject();
        }
    }

    static void clear() {
        plots.clear();
        areas.clear();
        name = "";
        center = null;
        field = null;
        map = null;
        previous = null;
        roads = new long[0];
        roadGeometry.clear();
    }

    static void update(CompoundTag info) {
        long[] lots = info.getLongArray("lots").orElseGet(() -> new long[0]);
        long[] plannedRoads = info.getLongArray("roadSectors").orElseGet(() -> new long[0]);
        if (field != null && info.contains("center") && field.center().asLong() == info.getLongOr("center", 0)
            && java.util.Arrays.equals(previous, lots) && java.util.Arrays.equals(roads, plannedRoads)) return;
        clear();
        String key = info.getStringOr("name", "");
        if (ENGLISH.has(key)) name = ENGLISH.get(key).getAsString();
        if (!info.contains("center")) return;
        previous = lots;
        roads = plannedRoads;
        for (long sector : roads) addRoad(BlockPos.of(sector));
        field = new PopulationDensity(BlockPos.of(info.getLongOr("center", 0)));
        center = Vec3.atBottomCenterOf(field.center());
        for (int i = 0; i + 3 < lots.length; i += 4) {
            var origin = BlockPos.of(lots[i]);
            var lot = new PlotLayout(origin, (int)lots[i + 1]);
            int width = (int)lots[i + 2];
            plots.add(new Building(lot, width));
            if (lots[i + 3] != 0) {
                for (int x = 0; x < PlotLayout.SIZE; x += PlotLayout.CELL) {
                    var a = lot.at(x, 0, -PlotLayout.CELL);
                    var b = lot.at(x + PlotLayout.CELL - 1, 0, -1);
                    addRoad(new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ())));
                }
            }
            areas.putIfAbsent(Territory.around(origin), origin.getY());
            field.add(origin, width);
        }
    }

    private static void addRoad(BlockPos corner) {
        roadGeometry.putIfAbsent(corner.atY(0).asLong(), corner);
    }

    static void hud(GuiGraphicsExtractor graphics, boolean bounds, boolean grid, boolean density) {
        var font = Minecraft.getInstance().font;
        String village = name.isEmpty() ? "Outside village" : name;
        graphics.text(font, village, 5, 5, 0xffffffff, true);
        String[] hints = {"F6  Worker debug", "F6+0  Village areas", "F6+1  Path preferences", "F6+2  Population density"};
        if (density) {
            int top = bounds ? 66 : 19;
            if (field == null) graphics.text(font, "Density 0 / 64", 5, top, 0xffffffff, true);
            else {
                if (map == null) map = new DensityMap(field);
                map.draw(graphics, top);
            }
        }
        for (int i = 0; i < hints.length; i++) {
            boolean on = i == 0 || (i == 1 ? bounds : i == 2 ? grid : density);
            graphics.text(font, hints[i], graphics.guiWidth() - 5 - font.width(hints[i]), 5 + 11 * i,
                on ? 0xffffffff : 0xffbbbbbb, true);
        }
        if (bounds) {
            graphics.text(font, "Buildings", 5, 19, BUILDING, true);
            graphics.text(font, "Roads", 5, 30, ROAD, true);
            graphics.text(font, "Territory", 5, 41, LAND, true);
            graphics.text(font, "Village center", 5, 52, CENTER, true);
        }
    }

    static void draw(boolean grid) {
        areas.forEach((area, y) -> {
            var min = new Vec3(area.x(), y + .02, area.z());
            var max = min.add(Territory.SIZE, 0, Territory.SIZE);
            Gizmos.rect(min, max, Direction.UP, GizmoStyle.strokeAndFill(LAND, 1.5f, 0x1065e59d)).setAlwaysOnTop();
        });
        for (var building : plots) {
            var lot = building.lot();
            drawRectangle(lot.origin(), lot.origin().offset(building.width() - 1, 0, building.width() - 1), BUILDING);
        }
        for (var corner : roadGeometry.values()) drawRectangle(corner, PlotLayout.sectorEnd(corner), ROAD, !grid);
        if (center != null) {
            Gizmos.cuboid(new AABB(center.add(-.45, 0, -.45), center.add(.45, 5, .45)),
                GizmoStyle.strokeAndFill(CENTER, 2, 0x80ff70d5)).setAlwaysOnTop();
        }
    }

    private static void drawRectangle(BlockPos a, BlockPos b, int color) {
        drawRectangle(a, b, color, true);
    }

    private static void drawRectangle(BlockPos a, BlockPos b, int color, boolean fill) {
        var min = new Vec3(Math.min(a.getX(), b.getX()), a.getY() + .06, Math.min(a.getZ(), b.getZ()));
        var max = new Vec3(Math.max(a.getX(), b.getX()) + 1, min.y, Math.max(a.getZ(), b.getZ()) + 1);
        Gizmos.rect(min, max, Direction.UP, GizmoStyle.strokeAndFill(color, 2, fill ? color & 0x55ffffff : 0)).setAlwaysOnTop();
    }
}
