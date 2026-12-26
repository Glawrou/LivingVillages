package dev.livingvillages.client.overlay;

import com.mojang.blaze3d.platform.InputConstants;
import dev.livingvillages.navigation.WalkingReport;
import dev.livingvillages.resident.ResidentPresentation;
import dev.livingvillages.resident.Worker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/// Показывает клиенту диагностику деревни, жителей и маршрутов.
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
public final class DebugOverlay {
    private static final KeyMapping TOGGLE = new KeyMapping("livingvillages.debug", InputConstants.KEY_F6, KeyMapping.Category.MISC);
    private static boolean enabled;
    private static boolean pending;
    private static boolean grid;
    private static boolean village;
    private static boolean density;
    private record Tile(Vec3 min, Vec3 max, GizmoStyle style) {}
    private static final List<Tile> tiles = new ArrayList<>();

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(WalkingReport.Grid.ID, (packet, context) -> {
            if (packet.data().contains("village")) {
                if (enabled) VillageOverlay.update(packet.data());
                return;
            }
            tiles.clear();
            if (!grid) return;
            var center = BlockPos.of(packet.data().getLongOr("center", 0));
            var cells = packet.data().getByteArray("cells").orElseThrow();
            int r = WalkingReport.RADIUS;
            int index = 0;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++, index += 3) {
                    if (cells[index] == 0) continue;
                    int score = cells[index] - 1;
                    double y = center.getY() + cells[index + 1] - 1 + cells[index + 2] / 16.0 + .025;
                    var min = new Vec3(center.getX() + x + .035, y, center.getZ() + z + .035);
                    int rgb = net.minecraft.util.Mth.hsvToRgb(score / 300f, .85f, 1) & 0xffffff;
                    tiles.add(new Tile(min, min.add(.93, 0, .93), GizmoStyle.fill(0x66000000 | rgb)));
                }
            }
        });
    }

    private static void showGrid(boolean show) {
        if (show == grid) return;
        grid = show;
        tiles.clear();
        if (Minecraft.getInstance().getConnection() != null)
            ClientPacketDistributor.sendToServer(new WalkingReport.Toggle(show));
    }

    @SubscribeEvent
    static void chord(InputEvent.Key event) {
        var mc = Minecraft.getInstance();
        if (event.getAction() != InputConstants.PRESS || event.getKey() != InputConstants.KEY_1
            && event.getKey() != InputConstants.KEY_0 && event.getKey() != InputConstants.KEY_2
            || !TOGGLE.isDown() || mc.gui.screen() != null || mc.player == null) return;
        while (TOGGLE.consumeClick()) {}
        pending = false;
        for (var slot : mc.options.keyHotbarSlots) if (slot.matches(event.getKeyEvent())) slot.consumeClick();
        enabled = true;
        if (event.getKey() == InputConstants.KEY_0) village = !village;
        else if (event.getKey() == InputConstants.KEY_2) density = !density;
        else showGrid(!grid);
        inspect();
    }

    private static void inspect() {
        if (Minecraft.getInstance().getConnection() != null)
            ClientPacketDistributor.sendToServer(new WalkingReport.Inspect(!enabled ? 0 : village || density ? 2 : 1));
    }

    /// Проверяет состояние отображения отладочной информации.
    /// @return true, если оверлей включён.
    public static boolean enabled() { return enabled; }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    static void hud(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAboveAll(net.minecraft.resources.Identifier.parse("livingvillages:debug"),
            (graphics, delta) -> { if (enabled) VillageOverlay.hud(graphics, village, grid, density); });
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) pending = mc.gui.screen() == null && mc.player != null;
        if (mc.player == null) {
            if (enabled) VillageOverlay.clear();
            enabled = village = density = false;
            pending = false;
            grid = false;
            tiles.clear();
        } else if (pending && !TOGGLE.isDown()) {
            pending = false;
            enabled = !enabled;
            if (!enabled) {
                showGrid(false);
                village = density = false;
                VillageOverlay.clear();
            }
            inspect();
        }
    }

    @SubscribeEvent
    static void draw(RenderFrameEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (!enabled || mc.level == null || mc.player == null) return;
        if (village) VillageOverlay.draw(grid);
        if (grid) for (var tile : tiles) Gizmos.rect(tile.min(), tile.max(), Direction.UP, tile.style());
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Villager v) || !Worker.matches(v) || v.distanceToSqr(mc.player) > 96 * 96) continue;
            var data = ResidentPresentation.view(v);
            int rgb = net.minecraft.util.Mth.hsvToRgb((v.getUUID().hashCode() & 65535) / 65536f, .68f, 1f) & 0xffffff;
            int color = 0xff000000 | rgb;
            var style = GizmoStyle.strokeAndFill(color, 2f, 0x26000000 | rgb);
            Vec3 pos = v.getPosition(partial);
            var box = v.getBoundingBox().move(pos.subtract(v.position())).inflate(.025);
            Gizmos.cuboid(box, style).setAlwaysOnTop();
            for (String key : new String[]{"bench", "sleep"}) {
                if (data.contains(key)) mark(BlockPos.of(data.getLongOr(key, 0)), style, color, key.equals("bench") ? "Workstation" : "Sleeping spot");
            }
            String chest = (data.contains("boxes") ? "Temporary chest" : "Personal chest") + " / " + v.getName().getString();
            for (long store : data.getLongArray("stores").orElseGet(() -> new long[0])) mark(BlockPos.of(store), style, color, chest);
            String task = ResidentPresentation.activity(data).replace('_' , ' ');
            String why = data.getStringOr("blocked", "").replace('_', ' ');
            if (!why.isEmpty() && (task.equals("resting") || task.equals("building") || task.equals("moving")
                || task.equals("collecting") || task.equals("dismantling") || task.equals("waiting storage") || task.equals("searching") || task.equals("grading") || task.equals("carrying chest")
                || task.equals("waiting dirt") || task.equals("waiting materials") || task.equals("finding dirt")
                || why.equals("no path"))) task += " / " + why;
            Gizmos.billboardText(Character.toUpperCase(task.charAt(0)) + task.substring(1),
                new Vec3(pos.x, box.maxY + .28, pos.z), net.minecraft.gizmos.TextGizmo.Style.forColorAndCentered(color).withScale(.24f))
                .setAlwaysOnTop();
        }
    }

    private static void mark(BlockPos pos, GizmoStyle style, int color, String label) {
        Gizmos.billboardText(label, Vec3.atCenterOf(pos).add(0, .8, 0),
            net.minecraft.gizmos.TextGizmo.Style.forColorAndCentered(color).withScale(.2f)).setAlwaysOnTop();
        Gizmos.cuboid(pos, .012f, style).setAlwaysOnTop();
    }
}
