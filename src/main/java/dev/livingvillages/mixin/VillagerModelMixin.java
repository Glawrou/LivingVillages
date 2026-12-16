package dev.livingvillages.mixin;

import dev.livingvillages.ArmPose;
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
        for (int side : new int[]{-1, 1}) {
            root.addOrReplaceChild(side < 0 ? "lv_right" : "lv_left",
                CubeListBuilder.create().texOffs(44, 22).addBox(-2, -2, -2, 4, 8, 4)
                    .texOffs(40, 38).addBox(-2, 6, -2, 4, 4, 4),
                PartPose.offset(side * 6, 2, 0));
        }
    }

    @Inject(method = "translateToArms(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
        at = @At("HEAD"), cancellable = true)
    private void attachTool(VillagerRenderState state, com.mojang.blaze3d.vertex.PoseStack stack, CallbackInfo ci) {
        var root = ((VillagerModel)(Object)this).root();
        if (state.getRenderData(ArmPose.KEY) == null || !root.hasChild("lv_right")) return;
        root.translateAndRotate(stack);
        root.getChild("lv_right").translateAndRotate(stack);
        stack.translate(0, .50f, .27f);
        ci.cancel();
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)V", at = @At("TAIL"))
    private void animate(VillagerRenderState state, CallbackInfo ci) {
        var root = ((VillagerModel)(Object)this).root();
        if (!root.hasChild("lv_left")) return;
        var pose = state.getRenderData(ArmPose.KEY);
        var left = root.getChild("lv_left");
        var right = root.getChild("lv_right");
        root.getChild("arms").visible = pose == null;
        left.visible = right.visible = pose != null;
        if (pose == null) return;
        left.xRot = state.hasPose(Pose.SLEEPING) ? -.2f : root.getChild("right_leg").xRot;
        right.xRot = pose.eating() ? -1.6f + .15f * (float)Math.sin(state.ageInTicks)
            : -left.xRot - 2.2f * (float)Math.sin(Math.PI * pose.swing());
    }
}
