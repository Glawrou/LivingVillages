package dev.livingvillages.client;

import dev.livingvillages.ResidentVoiceConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Регистрирует клиентский экран настройки голосовых разговоров. */
@Mod(value = "livingvillages", dist = Dist.CLIENT)
public final class ResidentVoiceScreen {
    /**
     * Подключает экран к кнопке настроек в списке модов.
     * @param container контейнер Living Villages
     */
    public ResidentVoiceScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new Settings(parent));
    }

    private static final class Settings extends Screen {
        private final Screen parent;

        private Settings(Screen parent) {
            super(Component.translatable("livingvillages.voice.title"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            var toggle = addRenderableWidget(Button.builder(label(), button -> {
                ResidentVoiceConfig.setClientEnabled(!ResidentVoiceConfig.clientEnabled());
                button.setMessage(label());
            }).bounds((width - 300) / 2, height / 2 - 24, 300, 20).build());
            toggle.active = ResidentVoiceConfig.hasVoiceChat();
            if (toggle.active) toggle.setTooltip(Tooltip.create(Component.translatable(
                minecraft.level != null && !ResidentVoiceConfig.serverEnabled()
                    ? "livingvillages.voice.server_disabled" : "livingvillages.voice.help")));
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds((width - 150) / 2, height / 2 + 12, 150, 20).build());
        }

        private Component label() {
            if (!ResidentVoiceConfig.hasVoiceChat()) return Component.translatable("livingvillages.voice.requires_chat");
            return Component.translatable(ResidentVoiceConfig.clientEnabled()
                ? "livingvillages.voice.on" : "livingvillages.voice.off");
        }

        @Override
        public void onClose() { minecraft.gui.setScreen(parent); }
    }
}
