package dev.livingvillages;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройка журнала жителей, которой управляет локальный мир или выделенный сервер. */
public final class ResidentDiagnosticsConfig {
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Write resident diagnostics to logs/livingvillages/residents.txt inside this world save.")
            .define("enabled", false);
        SPEC = builder.build();
    }

    private ResidentDiagnosticsConfig() {}

    static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, SPEC, "livingvillages-diagnostics.toml");
    }

    /** @return включена ли запись журнала для загруженной конфигурации */
    public static boolean enabled() { return SPEC.isLoaded() && ENABLED.get(); }

    /**
     * Сохраняет настройку журнала на потоке локального сервера.
     * @param enabled записывать ли журнал жителей в папку мира
     */
    public static void setEnabled(boolean enabled) {
        if (!SPEC.isLoaded()) return;
        ENABLED.set(enabled);
        SPEC.save();
    }
}
