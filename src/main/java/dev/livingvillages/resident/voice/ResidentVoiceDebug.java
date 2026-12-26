package dev.livingvillages.resident.voice;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Locale;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/// Подключает отладочный ввод для проверки серверных действий без моделей.
@EventBusSubscriber(modid = "livingvillages")
final class ResidentVoiceDebug {
    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        if (!Boolean.getBoolean("livingvillages.voice.debug")) return;
        event.getDispatcher().register(Commands.literal("lvvoice")
            .then(Commands.argument("text", StringArgumentType.greedyString()).executes(context -> {
                var source = context.getSource();
                if (!ResidentVoiceConfig.serverEnabled()) {
                    source.sendFailure(Component.literal("Resident voice interactions are disabled on this server"));
                    return 0;
                }
                var resident = ResidentVoiceTarget.inspecting(source.getPlayerOrException());
                if (resident == null) {
                    source.sendFailure(Component.literal("Look at an available Living Villages resident within 10 blocks"));
                    return 0;
                }
                var text = StringArgumentType.getString(context, "text");
                return ResidentVoiceActions.react(resident, interpret(text)) ? 1 : 0;
            })));
    }

    static ResidentVoiceActions.Intent interpret(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT).replaceFirst("[.!?]+$", "")) {
            case "есть еда", "у тебя есть еда", "do you have food" -> ResidentVoiceActions.Intent.CHECK_FOOD;
            case "какая", "какая еда", "show me food", "what kind" -> ResidentVoiceActions.Intent.SHOW_FOOD;
            case "согласись", "agree" -> ResidentVoiceActions.Intent.AGREE;
            case "откажись", "refuse" -> ResidentVoiceActions.Intent.REFUSE;
            default -> ResidentVoiceActions.Intent.IGNORE;
        };
    }
}
