package dev.livingvillages.mixin;

import dev.livingvillages.Worker;
import dev.livingvillages.CreeperAvoidance;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Закрывает стройки для посторонних жителей и уточняет доступные шаги работников. */
@Mixin(WalkNodeEvaluator.class)
abstract class WorkerPathMixin extends NodeEvaluator {
    @Unique
    private boolean livingvillages$ladderSpace(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        var head = level.getBlockState(pos.above());
        return (state.is(Blocks.LADDER) || state.isAir() && level.getBlockState(pos.below()).is(Blocks.LADDER))
            && (head.isAir() || head.is(Blocks.LADDER)) && state.getFluidState().isEmpty() && head.getFluidState().isEmpty();
    }

    @Inject(method = "getStart", at = @At("HEAD"), cancellable = true)
    private void livingvillages$startOnLadder(CallbackInfoReturnable<Node> result) {
        if (mob instanceof Villager v && Worker.matches(v) && v.level() instanceof ServerLevel level
            && v.onClimbable() && livingvillages$ladderSpace(level, v.blockPosition())) {
            var start = getNode(v.blockPosition());
            start.type = PathType.WALKABLE;
            result.setReturnValue(start);
        }
    }

    @Inject(method = "getPathTypeOfMob", at = @At("RETURN"), cancellable = true)
    private void livingvillages$access(PathfindingContext context, int x, int y, int z, Mob entity,
                                        CallbackInfoReturnable<PathType> result) {
        if (!(entity instanceof Villager v) || !Worker.matches(v) || !(v.level() instanceof ServerLevel level)) return;
        var type = result.getReturnValue();
        if ((type == PathType.TRAPDOOR || type == PathType.ON_TOP_OF_TRAPDOOR)
            && Worker.verticalTrapdoor(level, new BlockPos(x, y, z))) {
            result.setReturnValue(PathType.FENCE);
        } else if ((type == PathType.OPEN || type == PathType.BLOCKED)
            && livingvillages$ladderSpace(level, new BlockPos(x, y, z)))
            result.setReturnValue(PathType.WALKABLE);
    }

    @Inject(method = "getNeighbors", at = @At("RETURN"), cancellable = true)
    private void livingvillages$steps(Node[] neighbors, Node current, CallbackInfoReturnable<Integer> result) {
        if (!(mob instanceof Villager v) || !(v.level() instanceof ServerLevel level)) return;
        int count = result.getReturnValue();
        var pos = current.asBlockPos();
        if (!Worker.matches(v)) {
            result.setReturnValue(dev.livingvillages.ConstructionSite.filter(v, level, pos, neighbors, count));
            return;
        }
        if (livingvillages$ladderSpace(level, pos)) {
            for (int dy = -1; dy <= 1; dy += 2) {
                var next = pos.above(dy);
                if (count >= neighbors.length || !livingvillages$ladderSpace(level, next)) continue;
                var node = getNode(next);
                if (node.closed || node.costMalus < 0) continue;
                node.type = PathType.WALKABLE;
                neighbors[count++] = node;
            }
        }
        count = CreeperAvoidance.filter(v, pos, neighbors, count);
        for (int i = 0; i < count; i++) {
            var node = neighbors[i];
            if (node.type == PathType.WALKABLE && node.costMalus >= 0)
                node.costMalus = Math.max(node.costMalus, Worker.walkingCost(level, node.asBlockPos()));
        }
        result.setReturnValue(dev.livingvillages.ConstructionSite.filter(v, level, pos, neighbors, count));
    }
}
