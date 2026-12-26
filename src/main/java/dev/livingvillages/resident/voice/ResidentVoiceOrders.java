package dev.livingvillages.resident.voice;

import dev.livingvillages.navigation.Access;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.action.ResidentActions;
import dev.livingvillages.resident.action.ResidentOrders;
import dev.livingvillages.resident.action.ResidentWork;
import dev.livingvillages.site.TerrainSurface;
import dev.livingvillages.village.Plots;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/// Выполняет голосовое поручение с серверной целью и проверяет права на изменение мира.
public final class ResidentVoiceOrders {
    private static final double PLAYER_REACH_SQUARED = 12 * 12;
    private static final double RESIDENT_REACH_SQUARED = 20 * 20;

    private ResidentVoiceOrders() {}

    /// Итог принятия голосового приказа и причина отказа.
    /// @param refusal Код причины отказа или пустая строка.
    /// @param endConversation true, если после ответа следует закрыть сеанс.
    /// @param gesture true, если ответ нужно показать жестом.
    public record Result(String refusal, boolean endConversation, boolean gesture) {}

    /// Проверяет контекст и исполняет допустимую распознанную команду.
    /// @param command Распознанная команда.
    /// @param resident Житель, участвующий в операции.
    /// @param player Игрок, для которого выполняется операция.
    /// @param gaze Контекст выбранной взглядом цели.
    /// @return Результат выполнения с причиной отказа при необходимости.
    public static Result execute(ResidentVoiceCommand command, Villager resident, ServerPlayer player, ResidentGaze.Context gaze) {
        var action = command.action();
        var target = gaze.target();
        var level = player.level();
        Entity entity = command.speaker() ? player : entity(level, target, player, resident);
        boolean startsOrder = switch (action) {
            case WALK, FOLLOW, HOME, PROTECT, ATTACK, BREAK, BREAK_TYPE, PICKUP, FELL, PLACE, CLEAR, LEVEL, GUIDE -> true;
            default -> false;
        };
        if ((startsOrder || action == ResidentVoiceCommand.Action.RETURN) && !ResidentOrders.mayChange(resident, player))
            return new Result("other_order_active", false, false);

        String refusal = switch (action) {
            case LOOK -> look(resident, player, entity, target);
            case WALK, GUIDE -> move(command, resident, player, target);
            case FOLLOW, PROTECT -> accompany(action, resident, entity, command.ticks());
            case HOME -> accepted(ResidentActions.runHome(resident), "resident_has_no_house");
            case ATTACK -> attack(resident, player, entity);
            case HOLD -> hold(resident, command, target);
            case AGREE -> accepted(ResidentActions.agree(resident), "gesture_unavailable");
            case DISAGREE -> accepted(ResidentActions.disagree(resident), "gesture_unavailable");
            case ANGER -> accepted(ResidentActions.anger(resident), "gesture_unavailable");
            case JOY -> accepted(ResidentActions.joy(resident), "gesture_unavailable");
            case RETURN -> accepted(ResidentActions.returnToWork(resident), "order_unavailable");
            case PICKUP -> accepted(ResidentActions.pickUpNearbyItems(resident), "pickup_unavailable");
            case BREAK, BREAK_TYPE, FELL, PLACE, CLEAR, LEVEL -> blocks(command, resident, player, target);
        };
        if (refusal != null) return new Result(refusal, false, false);
        if (startsOrder) ResidentOrders.assignSpeaker(resident, player);
        return new Result(null, startsOrder || action == ResidentVoiceCommand.Action.LOOK || action == ResidentVoiceCommand.Action.RETURN,
            action == ResidentVoiceCommand.Action.AGREE || action == ResidentVoiceCommand.Action.DISAGREE);
    }

    private static String look(Villager resident, ServerPlayer player, Entity entity, ResidentGaze.Target target) {
        if (entity != null) return accepted(ResidentActions.lookAt(resident, entity), "look_target_unavailable");
        if (!nearBlock(target, player, resident)) return "look_target_unavailable";
        return accepted(ResidentActions.lookAt(resident, Vec3.atCenterOf(target.pos())), "look_target_unavailable");
    }

    private static String move(ResidentVoiceCommand command, Villager resident, ServerPlayer player, ResidentGaze.Target target) {
        if (!command.speaker() && !nearBlock(target, player, resident)) return "no_position_target";
        var level = player.level();
        var pos = command.speaker() ? player.blockPosition() : target.pos();
        var candidates = command.speaker() ? new BlockPos[] {pos, pos.below(), pos.above()}
            : new BlockPos[] {pos.above(), pos, pos.relative(target.face())};
        for (var cell : candidates) {
            if (!level.isLoaded(cell) || !level.isLoaded(cell.above()) || !level.getWorldBorder().isWithinBounds(cell)
                || !Access.stand(level, cell)) continue;
            var point = Vec3.atBottomCenterOf(cell);
            return accepted(command.action() == ResidentVoiceCommand.Action.GUIDE ? ResidentActions.guidePlayer(resident, player, point)
                : ResidentActions.walkTo(resident, point), "destination_unavailable");
        }
        return "destination_not_walkable";
    }

    private static String accompany(ResidentVoiceCommand.Action action, Villager resident, Entity entity, long ticks) {
        if (ticks <= 0) return "invalid_duration";
        boolean protect = action == ResidentVoiceCommand.Action.PROTECT;
        boolean started = switch (entity) {
            case Player player -> protect ? ResidentActions.protect(resident, player, ticks) : ResidentActions.follow(resident, player, ticks);
            case Villager other when Worker.matches(other) -> protect ? ResidentActions.protect(resident, other, ticks) : ResidentActions.follow(resident, other, ticks);
            case null, default -> false;
        };
        return accepted(started, "missing_player_or_resident_target");
    }

    private static String attack(Villager resident, ServerPlayer player, Entity entity) {
        if (!(entity instanceof LivingEntity target)) return "missing_living_target";
        if (target instanceof Player opponent && !player.canHarmPlayer(opponent)) return "pvp_blocked";
        return accepted(ResidentActions.attack(resident, target), "combat_target_unavailable");
    }

    private static String hold(Villager resident, ResidentVoiceCommand command, ResidentGaze.Target target) {
        if (resident.isUsingItem()) return "resident_using_item";
        var id = itemId(command, target);
        if (id == null) return "no_item_target";
        var item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) return "unknown_item";
        return accepted(ResidentActions.hold(resident, item), "item_not_available_in_inventory");
    }

    private static String blocks(ResidentVoiceCommand command, Villager resident, ServerPlayer player, ResidentGaze.Target target) {
        if (!player.mayBuild()) return "player_cannot_build";
        var level = player.level();
        Predicate<BlockPos> allowed = pos -> player.level() == level && player.isAlive() && !player.isRemoved()
            && player.mayBuild() && level.isLoaded(pos) && level.mayInteract(player, pos);
        if (command.action() == ResidentVoiceCommand.Action.BREAK_TYPE) {
            var block = blockType(command, target);
            return accepted(block != null && ResidentActions.breakBlock(resident, block, allowed),
                block == null ? "unknown_block_type" : "no_matching_block_in_reach");
        }
        if (!nearBlock(target, player, resident)) return "no_block_target_in_reach";
        var pos = target.pos();
        if (level.getBlockState(pos) != target.block()) return "target_block_changed";
        if (!allowed.test(pos)) return "player_cannot_edit_target";
        return switch (command.action()) {
            case BREAK -> accepted(ResidentWork.breakable(level, pos, target.block())
                && ResidentActions.breakBlock(resident, pos, target.block(), allowed), "target_block_unbreakable_or_protected");
            case FELL -> accepted(target.tree() && ResidentActions.blockWork(resident, pos, ResidentWork.Kind.TREE, null, 4800, allowed),
                target.tree() ? "resident_cannot_work_at_target" : "target_not_log");
            case PLACE -> {
                var block = blockType(command, target);
                var cell = pos.relative(target.face());
                if (block == null) yield "unknown_block_type";
                if (!allowed.test(cell)) yield "player_cannot_edit_placement_cell";
                if (!TerrainSurface.replaceable(level, cell)) yield "placement_cell_occupied";
                if (resident.getInventory().countItem(block.asItem()) == 0) yield "block_not_available_in_inventory";
                yield accepted(ResidentActions.blockWork(resident, cell, ResidentWork.Kind.PLACE, block, 600, allowed), "placement_cell_protected");
            }
            case CLEAR, LEVEL -> {
                if (command.size() == null) yield "invalid_area_size";
                boolean grade = command.action() == ResidentVoiceCommand.Action.LEVEL;
                var corner = TerrainSurface.replaceable(level, pos) ? pos : pos.above();
                if (!allowed.test(corner) || !ResidentWork.usable(resident, level, Plots.of(level), corner)) yield "area_corner_protected_or_unloaded";
                yield accepted(ResidentActions.terrainWork(resident, Vec3.atBottomCenterOf(corner), command.size(), grade, allowed), "area_outside_editable_world");
            }
            default -> "unsupported_block_order";
        };
    }

    private static net.minecraft.world.level.block.Block blockType(ResidentVoiceCommand command, ResidentGaze.Target target) {
        var id = itemId(command, target);
        if (id == null) return null;
        var block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        return block != null && !block.defaultBlockState().isAir() ? block : null;
    }

    private static Identifier itemId(ResidentVoiceCommand command, ResidentGaze.Target target) {
        if (command.item() != null) return command.item();
        return target != null && (target.block() != null || target.kind().equals("item")) ? Identifier.tryParse(target.id()) : null;
    }

    private static Entity entity(ServerLevel level, ResidentGaze.Target target, ServerPlayer player, Villager resident) {
        if (target == null || target.entity() == null) return null;
        var entity = level.getEntity(target.entity());
        return entity != null && entity != resident && entity.isAlive() && !entity.isSpectator()
            && entity.distanceToSqr(player) <= PLAYER_REACH_SQUARED && entity.distanceToSqr(resident) <= RESIDENT_REACH_SQUARED ? entity : null;
    }

    private static boolean nearBlock(ResidentGaze.Target target, ServerPlayer player, Villager resident) {
        return target != null && target.block() != null && player.level().isLoaded(target.pos())
            && target.pos().distToCenterSqr(player.position()) <= PLAYER_REACH_SQUARED
            && target.pos().distToCenterSqr(resident.position()) <= RESIDENT_REACH_SQUARED;
    }

    private static String accepted(boolean success, String reason) { return success ? null : reason; }
}
