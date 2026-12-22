package dev.livingvillages;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Хранит согласие игрока и разрешение администратора для голосового режима. */
public final class ResidentVoiceConfig {
    private static final ModConfigSpec CLIENT;
    private static final ModConfigSpec SERVER;
    private static final ModConfigSpec.BooleanValue LISTEN;
    private static final ModConfigSpec.BooleanValue ALLOW;

    static {
        var client = new ModConfigSpec.Builder();
        LISTEN = client.comment("Allow the microphone for resident conversations. Requires Simple Voice Chat.")
            .define("enabled", false);
        CLIENT = client.build();
        var server = new ModConfigSpec.Builder();
        ALLOW = server.comment("Allow voice interactions with residents on this server.").define("enabled", false);
        SERVER = server.build();
    }

    private ResidentVoiceConfig() {}

    static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT, "livingvillages-voice-client.toml");
        container.registerConfig(ModConfig.Type.SYNCED, SERVER, "livingvillages-voice-server.toml");
    }

    /** @return загружен ли Simple Voice Chat в текущем процессе Minecraft */
    public static boolean hasVoiceChat() {
        return ModList.get().isLoaded("voicechat");
    }

    /** @return разрешил ли игрок голосовое общение на клиенте с Simple Voice Chat */
    public static boolean clientEnabled() {
        return hasVoiceChat() && CLIENT.isLoaded() && LISTEN.get();
    }

    /**
     * Сохраняет клиентское согласие. Включение требует Simple Voice Chat.
     * @param enabled разрешён ли захват микрофона для разговора с жителями
     */
    public static void setClientEnabled(boolean enabled) {
        if (!CLIENT.isLoaded() || (enabled && !hasVoiceChat())) return;
        LISTEN.set(enabled);
        CLIENT.save();
    }

    /** @return разрешено ли голосовое общение настройками текущего сервера */
    public static boolean serverEnabled() {
        return SERVER.isLoaded() && ALLOW.get();
    }
}
