package dev.livingvillages.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/// Оборачивает правое плечо цветной лентой с учётом возраста и позы рук.
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class ArmbandLayer extends RenderLayer<VillagerRenderState, VillagerModel> {
    static final ContextKey<Integer> COLOR = new ContextKey<>(Identifier.parse("livingvillages:armband"));
    private static final Identifier CLOTH = Identifier.withDefaultNamespace("textures/block/white_wool.png");
    private final ModelPart band;

    private ArmbandLayer(VillagerRenderer parent) {
        super(parent);
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 0)
            .addBox(-2.16f, 0, -2.16f, 4.32f, 2, 4.32f), PartPose.ZERO);
        band = LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("band");
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.AddLayers event) {
        VillagerRenderer renderer = event.getRenderer(EntityTypes.VILLAGER);
        if (renderer != null) renderer.addLayer(new ArmbandLayer(renderer));
    }

    /// Добавляет ленту в очередь отрисовки жителя с известным цветом деревни.
    /// @param poses преобразования модели
    /// @param collector очередь отрисовки
    /// @param light освещение
    /// @param state поза и цвет жителя
    /// @param yaw поворот головы в градусах
    /// @param pitch наклон головы в градусах
    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, VillagerRenderState state,
                       float yaw, float pitch) {
        Integer color = state.getRenderData(COLOR);
        if (color == null || state.isInvisible) return;
        var model = getParentModel();
        var root = model.root();
        poses.pushPose();
        root.translateAndRotate(poses);
        if (!state.isBaby && root.hasChild("lv_right") && state.getRenderData(ArmPose.KEY) != null) {
            root.getChild("lv_right").translateAndRotate(poses);
        } else {
            var arms = root.getChild("arms");
            arms.translateAndRotate(poses);
            if (state.isBaby && arms.hasChild("right_hand")) {
                arms.getChild("right_hand").translateAndRotate(poses);
                poses.translate(0, -1.5f / 16, -.84f / 16);
                poses.scale(.5f, .5f, .5f);
            } else poses.translate(-6f / 16, 0, 0);
        }
        collector.submitModelPart(band, poses, RenderTypes.entityCutout(CLOTH), light,
            LivingEntityRenderer.getOverlayCoords(state, 0), null, color);
        poses.popPose();
    }
}
