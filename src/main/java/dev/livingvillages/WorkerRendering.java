package dev.livingvillages;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Передаёт позу после очистки данных кадра в NeoForge. */
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class WorkerRendering {
    private static final int NAME_RANGE = 5;

    @SubscribeEvent
    static void register(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(VillagerRenderer.class, WorkerRendering::capture);
    }

    private static void capture(Villager entity, VillagerRenderState state) {
        if (!Worker.matches(entity)) return;
        var gesture = ResidentGestures.angles(entity, state.partialTick);
        state.xRot += gesture.pitch();
        state.yRot += gesture.yaw();
        if (LivingVillages.archer(entity)) {
            state.villagerData = entity.getVillagerData().withProfession(entity.registryAccess(),
                net.minecraft.world.entity.npc.villager.VillagerProfession.FLETCHER);
        }
        var trade = LivingVillages.trade(entity);
        if (trade != null) {
            state.villagerData = entity.getVillagerData().withProfession(entity.registryAccess(),
                trade == Trade.MINER ? net.minecraft.world.entity.npc.villager.VillagerProfession.MASON
                    : net.minecraft.world.entity.npc.villager.VillagerProfession.FARMER);
        }
        var view = Activity.view(entity);
        if (view.contains("villageColor")) {
            var dye = net.minecraft.world.item.DyeColor.byName(view.getStringOr("villageColor", ""), net.minecraft.world.item.DyeColor.WHITE);
            state.setRenderData(ArmbandLayer.COLOR, dye.getTextureDiffuseColor() | 0xff000000);
        }
        var player = Minecraft.getInstance().player;
        if (DebugOverlay.enabled() || player == null || entity.distanceToSqr(player) > NAME_RANGE * NAME_RANGE)
            state.nameTag = null;
        var activity = Activity.action(Activity.view(entity));
        if (state.hasPose(net.minecraft.world.entity.Pose.SLEEPING)) {
            state.bedOrientation = Resting.facing(entity, Activity.view(entity));
            state.eyeHeight = entity.getEyeHeight(net.minecraft.world.entity.Pose.STANDING);
            state.nameTagAttachment = new net.minecraft.world.phys.Vec3(0, .56, 0);
            if (!activity.equals("relaxing")) {
                state.setRenderData(ArmPose.SLEEP, true);
                state.heldItem.clear();
                return;
            }
        }
        boolean folded = switch (activity) {
            case "sleeping", "resting", "walking", "idle", "greeting" -> true;
            default -> false;
        };
        if (folded && entity.getMainHandItem().isEmpty() && WorkDisplay.visible(entity).isEmpty() && !entity.isUsingItem()) {
            state.heldItem.clear();
            return;
        }
        if (activity.equals("crafting")) {
            float angle = (float)((entity.tickCount % 10 + state.partialTick) * Math.PI / 5);
            state.setRenderData(ArmPose.CRAFT, angle);
            state.setRenderData(ArmPose.KEY, new ArmPose(0, false));
            state.heldItem.clear();
            return;
        }
        boolean cutting = activity.equals("chopping") || activity.equals("shearing") || activity.equals("clearing_leaves");
        // Ванильный взмах занимает шесть тиков. Четыре тика дают непрерывный цикл в 1,5 раза быстрее.
        float swing = cutting ? (entity.tickCount % 4 + state.partialTick) / 4f : entity.getSwingAnimation(state.partialTick);
        state.setRenderData(ArmPose.KEY, new ArmPose(swing, entity.isUsingItem(), cutting));
        var held = entity.getMainHandItem().isEmpty() ? WorkDisplay.visible(entity) : entity.getMainHandItem();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(state.heldItem, held,
            ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
    }
}
