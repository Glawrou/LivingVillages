package dev.livingvillages.village;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.resident.voice.ResidentVoiceTarget;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/// Показывает рейтинг игрока в деревне выбранного жителя и даёт операторам изменить его.
@EventBusSubscriber(modid = "livingvillages")
final class VillageReputationCommand {
    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var score = Commands.argument("score", IntegerArgumentType.integer(VillageReputation.MIN, VillageReputation.MAX))
            .executes(context -> {
                var rating = new VillageReputation.Rating(IntegerArgumentType.getInteger(context, "score"));
                return show(context.getSource(), EntityArgument.getPlayer(context, "player"), rating);
            });
        var set = Commands.literal("set").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("player", EntityArgument.player()).then(score));
        event.getDispatcher().register(Commands.literal("lvreputation")
            .executes(context -> show(context.getSource(), context.getSource().getPlayerOrException(), null))
            .then(set));
    }

    private static int show(CommandSourceStack source, ServerPlayer player, VillageReputation.Rating requested)
            throws CommandSyntaxException {
        var sender = source.getPlayerOrException();
        var resident = ResidentVoiceTarget.inspecting(sender);
        if (resident == null) {
            source.sendFailure(Component.translatable("commands.livingvillages.reputation.no_resident"));
            return 0;
        }
        var level = sender.level();
        var villageId = Worker.state(resident, level).getStringOr("village", "");
        var villages = Plots.of(level).villages();
        var current = villages.reputation(villageId, player.getUUID());
        if (current == null) {
            source.sendFailure(Component.translatable("commands.livingvillages.reputation.no_village"));
            return 0;
        }
        if (requested != null) villages.setReputation(level, villageId, player.getUUID(), requested);
        var rating = requested == null ? current : requested;
        var rank = rating.rank();
        source.sendSuccess(() -> Component.translatable("commands.livingvillages.reputation.score", villages.name(villageId),
            player.getDisplayName(), rating.score(), Component.translatableWithFallback("livingvillages.reputation.rank."
                + rank.name().toLowerCase(java.util.Locale.ROOT), rank.displayName(false))), requested != null);
        return 1;
    }
}
