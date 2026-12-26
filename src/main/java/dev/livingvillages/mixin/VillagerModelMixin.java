package dev.livingvillages.mixin;

import dev.livingvillages.client.render.ArmPose;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(VillagerModel.class)
abstract class VillagerModelMixin {
    @Inject(method = "createBodyModel", at = @At("RETURN"))
    private static void addArms(CallbackInfoReturnable<MeshDefinition> ci) {
        var root = ci.getReturnValue().getRoot();
        var lids = CubeListBuilder.create();
        for (int side : new int[]{-1, 1}) {
            // Кожа щеки поверх глаз, снизу тонкая полоска цвета брови.
            float start = side < 0 ? -3 : 1;
            lids.texOffs(9, 16).addBox(start, -4, -4.04f, 2, 2, .02f);
            lids.texOffs(10, 13).addBox(start, -2.65f, -4.07f, 2, .35f, .02f);
            root.addOrReplaceChild(side < 0 ? "lv_right" : "lv_left",
                CubeListBuilder.create().texOffs(44, 22).addBox(-2, -2, -2, 4, 8, 4)
                    .texOffs(40, 38).addBox(-2, 6, -2, 4, 4, 4),
                PartPose.offset(side * 6, 2, 0));
        }
        root.getChild("head").addOrReplaceChild("lv_lids", lids, PartPose.ZERO);
    }

    @Inject(method = "translateToArms(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
        at = @At("HEAD"), cancellable = true)
    private void attachTool(VillagerRenderState state, com.mojang.blaze3d.vertex.PoseStack stack, CallbackInfo ci) {
        var root = ((VillagerModel)(Object)this).root();
        if (state.getRenderData(ArmPose.KEY) == null || !root.hasChild("lv_right")) return;
        root.translateAndRotate(stack);
        root.getChild("lv_right").translateAndRotate(stack);
        // Хват как в ItemInHandLayer. Убираем последующее смещение слоя скрещённых рук.
        var x = com.mojang.math.Axis.XP;
        stack.rotateDegrees(x, -90);
        stack.rotateDegrees(com.mojang.math.Axis.YP, 180);
        stack.translate(1f / 16, 2f / 16, -10f / 16);
        stack.rotate(x, -(float)Math.PI);
        stack.translate(0, -.13f, .34f);
        stack.scale(1 / 1.07f, 1 / 1.07f, 1 / 1.07f);
        stack.rotate(x, -.75f);
        ci.cancel();
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)V", at = @At("TAIL"))
    private void animate(VillagerRenderState state, CallbackInfo ci) {
        var root = ((VillagerModel)(Object)this).root();
        if (!root.hasChild("lv_left")) return;
        var pose = state.getRenderData(ArmPose.KEY);
        var head = root.getChild("head");
        if (head.hasChild("lv_lids")) head.getChild("lv_lids").visible =
            pose == null && state.hasPose(Pose.SLEEPING) && state.getRenderData(ArmPose.SLEEP) != null;
        var left = root.getChild("lv_left");
        var right = root.getChild("lv_right");
        root.getChild("arms").visible = pose == null;
        left.visible = right.visible = pose != null;
        left.yRot = right.yRot = 0;
        if (pose == null) return;
        var angle = state.getRenderData(ArmPose.CRAFT);
        if (angle != null) {
            float radius = (float)Math.toRadians(10);
            float pitch = (float)Math.toRadians(-60);
            float vertical = radius * (float)Math.sin(angle);
            float horizontal = radius * (float)Math.cos(angle);
            left.xRot = pitch + vertical;
            right.xRot = pitch - vertical;
            left.yRot = .25f + horizontal;
            right.yRot = -.25f - horizontal;
            return;
        }
        left.xRot = state.hasPose(Pose.SLEEPING) ? -.2f : root.getChild("right_leg").xRot;
        if (pose.eating()) right.xRot = -1.6f + .15f * (float)Math.sin(state.ageInTicks);
        else if (pose.looping() || pose.swing() > 0 || !state.heldItem.isEmpty()) {
            float t = pose.swing();
            float down = t < .5f ? 4 * t * t : 2 - 2 * t;
            right.xRot = (float)Math.toRadians(-105 + 30 * down);
        } else right.xRot = -left.xRot;
    }
}
