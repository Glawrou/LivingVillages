package dev.livingvillages;

import dev.livingvillages.client.render.ArmPose;
import dev.livingvillages.construction.HouseSign;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientResourceLoadFinishedEvent;

@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class ClientCheck {
    @SubscribeEvent
    static void loaded(ClientResourceLoadFinishedEvent event) {
        var code = System.getProperty("livingvillages.clientCheck");
        if (code == null || !event.isInitial()) return;
        Minecraft client = Minecraft.getInstance();
        try {
            var languages = client.getLanguageManager();
            languages.setSelected(code);
            languages.onResourceManagerReload(client.getResourceManager());
            var name = Component.translatable("livingvillages.name",
                Component.translatable("livingvillages.first.0"), Component.translatable("livingvillages.last.0")).getString();
            check(name.equals(code.equals("ru_ru") ? "Иван Дубов" : "Ivan Oakwood"), "Wrong name " + name);
            for (int tier = 1; tier <= 11; tier++) {
                boolean hanging = tier >= 8;
                var lines = HouseSign.text(tier, hanging).getMessages(false);
                String title = (lines.get(0).getString() + " " + lines.get(1).getString()).trim();
                check(title.equals(code.equals("ru_ru") ? "Дом лесоруба" : "Lumberjack Home"), title);
                check(lines.get(2).getString().equals((code.equals("ru_ru") ? "ур. " : "Lv. ") + tier), "Level");
                for (var line : lines) check(client.font.width(line) <= (hanging ? 60 : 90), "Overflow " + line);
            }
            var skin = Identifier.parse("livingvillages:textures/entity/villager/profession/lumberjack.png");
            check(client.getResourceManager().getResource(skin).isPresent(), "Missing profession texture");
            for (var layer : java.util.List.of(ModelLayers.VILLAGER, ModelLayers.VILLAGER_NO_HAT)) {
                poses(new VillagerModel(client.getEntityModels().bakeLayer(layer)));
            }
            com.mojang.logging.LogUtils.getLogger().info("LV_CLIENT_PASS {} {}", code, name);
        } finally {
            client.stop();
        }
    }

    private static void poses(VillagerModel model) {
        var state = new VillagerRenderState();
        var root = model.root();
        model.setupAnim(state);
        check(root.getChild("arms").visible && !root.getChild("lv_right").visible, "Ordinary villager");
        var left = root.getChild("lv_left");
        var right = root.getChild("lv_right");
        state.walkAnimationSpeed = 1;
        state.setRenderData(ArmPose.KEY, new ArmPose(0, false));
        model.setupAnim(state);
        check(left.visible && right.visible && !root.getChild("arms").visible && left.xRot * right.xRot < 0, "Walk");
        state.walkAnimationSpeed = 0;
        state.setRenderData(ArmPose.KEY, new ArmPose(.5f, false));
        model.setupAnim(state);
        check(Math.abs(right.xRot - Math.toRadians(-75)) < .001 && left.xRot == 0, "Swing");
        var transform = new com.mojang.blaze3d.vertex.PoseStack();
        model.translateToArms(state, transform);
        check(transform.last().pose().m30() < -.3f, "Tool must follow the right hand");
        state.setRenderData(ArmPose.KEY, new ArmPose(0, true));
        model.setupAnim(state);
        check(right.xRot < -1, "Eating");
        state.pose = Pose.SLEEPING;
        state.setRenderData(ArmPose.KEY, new ArmPose(0, false));
        model.setupAnim(state);
        check(left.xRot < 0 && right.xRot > 0, "Sleeping");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
