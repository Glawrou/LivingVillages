package dev.livingvillages.resident.voice;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/// Хранит согласие игрока и разрешение администратора для голосового режима.
public final class ResidentVoiceConfig {
    private static final ModConfigSpec CLIENT;
    private static final ModConfigSpec SERVER;
    private static final ModConfigSpec MODEL_SERVER;
    private static final ModConfigSpec.BooleanValue LISTEN;
    private static final ModConfigSpec.BooleanValue ALLOW;
    private static final ModConfigSpec.ConfigValue<String> WHISPER_EXECUTABLE;
    private static final ModConfigSpec.ConfigValue<String> WHISPER_MODEL;
    private static final ModConfigSpec.ConfigValue<String> LANGUAGE;
    private static final ModConfigSpec.ConfigValue<String> MICROPHONE;
    private static final ModConfigSpec.DoubleValue SPEECH_FLOOR;
    private static final ModConfigSpec.DoubleValue NORMAL_FROM;
    private static final ModConfigSpec.DoubleValue SHOUT_FROM;
    private static final ModConfigSpec.ConfigValue<String> LLAMA_EXECUTABLE;
    private static final ModConfigSpec.ConfigValue<String> FUNCTION_MODEL;
    private static final ModConfigSpec.IntValue MODEL_THREADS;
    private static final ModConfigSpec.BooleanValue FOOD_GIFTS;

    static {
        var client = new ModConfigSpec.Builder();
        LISTEN = client.comment("Allow the microphone for resident conversations. Requires Simple Voice Chat.")
            .define("enabled", false);
        WHISPER_EXECUTABLE = client.comment("Path to a local whisper-server executable from whisper.cpp.")
            .define("whisperExecutable", "");
        WHISPER_MODEL = client.comment("Path to a multilingual whisper.cpp model such as ggml-tiny.bin.")
            .define("whisperModel", "");
        LANGUAGE = client.comment("Whisper language code such as ru, en or auto.").define("language", "auto");
        MICROPHONE = client.comment("Exact Java Sound mixer name. Leave empty to use the default input.")
            .define("microphone", "");
        SPEECH_FLOOR = client.comment("Minimum speech level in dBFS. Calibrate for your microphone.")
            .defineInRange("speechFloor", -53.0, -90.0, -3.0);
        NORMAL_FROM = client.comment("Minimum normal-voice level in dBFS. Calibrate for your microphone.")
            .defineInRange("normalFrom", -34.0, -89.0, -2.0);
        SHOUT_FROM = client.comment("Minimum shout level in dBFS. Calibrate for your microphone.")
            .defineInRange("shoutFrom", -16.0, -88.0, -1.0);
        CLIENT = client.build();
        var server = new ModConfigSpec.Builder();
        ALLOW = server.comment("Allow voice interactions with residents on this server.").define("enabled", false);
        SERVER = server.build();
        var modelServer = new ModConfigSpec.Builder();
        LLAMA_EXECUTABLE = modelServer.comment("Path to a local llama-server executable.").define("llamaExecutable", "");
        FUNCTION_MODEL = modelServer.comment("Path to a FunctionGemma GGUF with its tool-call chat template.")
            .define("functionModel", "");
        MODEL_THREADS = modelServer.comment("CPU threads used by llama-server.").defineInRange("threads", 2, 1, 16);
        FOOD_GIFTS = modelServer.comment("Allow one surplus food gift per resident per Minecraft day.")
            .define("allowFoodGifts", false);
        MODEL_SERVER = modelServer.build();
    }

    private ResidentVoiceConfig() {}

    /// Регистрирует конфигурацию голосового общения.
    /// @param container Контейнер мода.
    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT, "livingvillages-voice-client.toml");
        container.registerConfig(ModConfig.Type.SYNCED, SERVER, "livingvillages-voice-server.toml");
        container.registerConfig(ModConfig.Type.LOCAL, MODEL_SERVER, "livingvillages-voice-model.toml");
    }

    /// @return загружен ли Simple Voice Chat в текущем процессе Minecraft
    public static boolean hasVoiceChat() {
        return ModList.get().isLoaded("voicechat");
    }

    /// @return разрешил ли игрок голосовое общение на клиенте с Simple Voice Chat
    public static boolean clientEnabled() {
        return hasVoiceChat() && CLIENT.isLoaded() && LISTEN.get();
    }

    /// Сохраняет клиентское согласие. Включение требует Simple Voice Chat.
    /// @param enabled разрешён ли захват микрофона для разговора с жителями
    public static void setClientEnabled(boolean enabled) {
        if (!CLIENT.isLoaded() || (enabled && !hasVoiceChat())) return;
        LISTEN.set(enabled);
        CLIENT.save();
    }

    /// @return разрешено ли голосовое общение настройками текущего сервера
    public static boolean serverEnabled() {
        return SERVER.isLoaded() && ALLOW.get();
    }

    /// Снимок настроек ввода, привязанный к одному локальному процессу распознавания.
    /// @param executable путь к локальному whisper-server
    /// @param model путь к весам Whisper
    /// @param language язык распознавания или {@code auto}
    /// @param microphone имя микшера или пустая строка для системного входа
    /// @param floor минимальный уровень речи в dBFS
    /// @param normalFrom нижний порог обычной речи в dBFS
    /// @param shoutFrom нижний порог крика в dBFS
    public record Input(String executable, String model, String language, String microphone,
                        double floor, double normalFrom, double shoutFrom) {
        /// @return заполнены ли пути и заданы ли возрастающие пороги
        public boolean configured() {
            return !executable.isBlank() && !model.isBlank() && valid();
        }

        private boolean valid() {
            return language.matches("auto|[a-z]{2,3}") && floor >= -90 && floor <= -3
                && normalFrom >= -89 && normalFrom <= -2 && shoutFrom >= -88 && shoutFrom <= -1
                && floor < normalFrom && normalFrom < shoutFrom;
        }
    }

    /// @return снимок настроек микрофона и распознавания для включённого клиента
    public static Input input() {
        return new Input(WHISPER_EXECUTABLE.get().strip(), WHISPER_MODEL.get().strip(), LANGUAGE.get().strip(),
            MICROPHONE.get().strip(), SPEECH_FLOOR.get(), NORMAL_FROM.get(), SHOUT_FROM.get());
    }

    /// Сохраняет поля микрофона и распознавания, если язык и пороги допустимы.
    /// @param input новые настройки локального клиента
    /// @return сохранены ли настройки
    public static boolean saveInput(Input input) {
        if (!CLIENT.isLoaded() || !input.valid()) return false;
        WHISPER_EXECUTABLE.set(input.executable());
        WHISPER_MODEL.set(input.model());
        LANGUAGE.set(input.language());
        MICROPHONE.set(input.microphone());
        SPEECH_FLOOR.set(input.floor());
        NORMAL_FROM.set(input.normalFrom());
        SHOUT_FROM.set(input.shoutFrom());
        CLIENT.save();
        return true;
    }

    record Model(String executable, String weights, int threads) {
        boolean configured() { return !executable.isBlank() && !weights.isBlank(); }
    }

    static Model model() {
        return new Model(LLAMA_EXECUTABLE.get().strip(), FUNCTION_MODEL.get().strip(), MODEL_THREADS.get());
    }

    static boolean foodGifts() { return MODEL_SERVER.isLoaded() && FOOD_GIFTS.get(); }
}
