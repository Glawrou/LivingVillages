package dev.livingvillages;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import com.mojang.blaze3d.platform.InputConstants;

@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class DebugOverlay {
    private static final KeyMapping TOGGLE = new KeyMapping("livingvillages.debug", InputConstants.KEY_F6, KeyMapping.Category.MISC);
    private static boolean enabled;

    static boolean enabled() { return enabled; }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        while (TOGGLE.consumeClick()) if (Minecraft.getInstance().gui.screen() == null) enabled = !enabled;
    }

    @SubscribeEvent
    static void draw(RenderFrameEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (!enabled || mc.level == null || mc.player == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Villager v) || !Worker.matches(v) || v.distanceToSqr(mc.player) > 96 * 96) continue;
            var data = Activity.view(v);
            int rgb = net.minecraft.util.Mth.hsvToRgb((v.getUUID().hashCode() & 65535) / 65536f, .68f, 1f) & 0xffffff;
            int color = 0xff000000 | rgb;
            var style = GizmoStyle.strokeAndFill(color, 2f, 0x26000000 | rgb);
            Vec3 pos = v.getPosition(partial);
            var box = v.getBoundingBox().move(pos.subtract(v.position())).inflate(.025);
            Gizmos.cuboid(box, style).setAlwaysOnTop();
            for (String key : new String[]{"bench", "sleep"}) {
                if (data.contains(key)) mark(BlockPos.of(data.getLongOr(key, 0)), style, color, key.equals("bench") ? "Workstation" : "Sleeping spot");
            }
            for (long store : data.getLongArray("stores").orElseGet(() -> new long[0])) mark(BlockPos.of(store), style, color, data.contains("boxes") ? "Temporary chest" : "Personal chest");
            String task = Activity.action(data).replace('_' , ' ');
            String why = data.getStringOr("blocked", "").replace('_', ' ');
            if (!why.isEmpty() && (task.equals("resting") || task.equals("building") || task.equals("moving")
                || task.equals("collecting") || task.equals("dismantling") || task.equals("waiting storage")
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
