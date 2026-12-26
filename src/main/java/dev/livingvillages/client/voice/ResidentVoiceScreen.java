package dev.livingvillages.client.voice;

import dev.livingvillages.diagnostics.ResidentDiagnosticsConfig;
import dev.livingvillages.resident.voice.ResidentVoiceConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/// Регистрирует клиентский экран настроек Living Villages.
@Mod(value = "livingvillages", dist = Dist.CLIENT)
public final class ResidentVoiceScreen {
    /// Подключает экран к кнопке настроек в списке модов.
    /// @param container контейнер Living Villages
    public ResidentVoiceScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new Settings(parent));
    }

    private static final class Settings extends Screen {
        private final Screen parent;

        private Settings(Screen parent) {
            super(Component.literal("Living Villages"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            var toggle = addRenderableWidget(Button.builder(label(), button -> {
                ResidentVoiceConfig.setClientEnabled(!ResidentVoiceConfig.clientEnabled());
                button.setMessage(label());
            }).bounds((width - 300) / 2, height / 2 - 62, 300, 20).build());
            toggle.active = ResidentVoiceConfig.hasVoiceChat();
            if (toggle.active) toggle.setTooltip(Tooltip.create(Component.translatable(
                minecraft.level != null && !ResidentVoiceConfig.serverEnabled()
                    ? "livingvillages.voice.server_disabled" : "livingvillages.voice.help")));
            var inputs = addRenderableWidget(Button.builder(text("input_settings"), button -> minecraft.gui.setScreen(new Inputs(this)))
                .bounds((width - 210) / 2, height / 2 - 36, 210, 20).build());
            inputs.active = toggle.active;
            var localServer = minecraft.getSingleplayerServer();
            var diagnostics = addRenderableWidget(Button.builder(diagnosticsLabel(), button -> {
                if (localServer == null) return;
                localServer.execute(() -> {
                    ResidentDiagnosticsConfig.setEnabled(!ResidentDiagnosticsConfig.enabled());
                    minecraft.execute(() -> button.setMessage(diagnosticsLabel()));
                });
            }).bounds((width - 250) / 2, height / 2 - 10, 250, 20).build());
            diagnostics.active = localServer != null;
            diagnostics.setTooltip(Tooltip.create(Component.translatable("livingvillages.diagnostics."
                + (diagnostics.active ? "path" : "server_settings"))));
            var voiceLog = addRenderableWidget(Button.builder(voiceLogLabel(), button -> {
                if (localServer == null) return;
                localServer.execute(() -> {
                    ResidentDiagnosticsConfig.setVoiceText(!ResidentDiagnosticsConfig.voiceText());
                    minecraft.execute(() -> button.setMessage(voiceLogLabel()));
                });
            }).bounds((width - 250) / 2, height / 2 + 16, 250, 20).build());
            voiceLog.active = localServer != null;
            voiceLog.setTooltip(Tooltip.create(Component.translatable("livingvillages.diagnostics.voice_text_help")));
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds((width - 150) / 2, height / 2 + 42, 150, 20).build());
        }

        private Component voiceLogLabel() {
            return Component.translatable(ResidentDiagnosticsConfig.voiceText() ? "livingvillages.diagnostics.voice_text_on"
                : "livingvillages.diagnostics.voice_text_off");
        }

        private Component diagnosticsLabel() {
            return Component.translatable(minecraft.level == null ? "livingvillages.diagnostics.title"
                : ResidentDiagnosticsConfig.enabled() ? "livingvillages.diagnostics.on" : "livingvillages.diagnostics.off");
        }

        private Component label() {
            if (!ResidentVoiceConfig.hasVoiceChat()) return Component.translatable("livingvillages.voice.requires_chat");
            return Component.translatable(ResidentVoiceConfig.clientEnabled()
                ? "livingvillages.voice.on" : "livingvillages.voice.off");
        }

        /// {@inheritDoc}
        @Override
        public void onClose() { minecraft.gui.setScreen(parent); }
    }

    private static final class Inputs extends Screen {
        private final Screen parent;
        private ResidentVoiceConfig.Input draft;
        private EditBox executable;
        private EditBox model;
        private EditBox microphone;
        private EditBox language;
        private EditBox floor;
        private EditBox normal;
        private EditBox shout;
        private StringWidget feedback;

        private Inputs(Screen parent) {
            super(text("input_settings"));
            this.parent = parent;
            draft = ResidentVoiceConfig.input();
        }

        @Override
        protected void init() {
            int w = Math.min(360, width - 24);
            int x = (width - w) / 2;
            int y = Math.max(8, (height - 218) / 2);
            executable = field("executable", draft.executable(), x, y, w);
            model = field("model_file", draft.model(), x, y + 33, w);
            microphone = field("microphone", draft.microphone(), x, y + 66, w - 75);
            addRenderableWidget(Button.builder(text("next_microphone"), button -> nextMicrophone())
                .bounds(x + w - 70, y + 78, 70, 19).build());
            language = field("language", draft.language(), x, y + 99, w);
            int part = (w - 12) / 3;
            floor = field("floor", Double.toString(draft.floor()), x, y + 132, part);
            normal = field("normal", Double.toString(draft.normalFrom()), x + part + 6, y + 132, part);
            shout = field("shout", Double.toString(draft.shoutFrom()), x + 2 * (part + 6), y + 132, part);
            feedback = addRenderableWidget(new StringWidget(x, y + 165, w, 20, text("invalid_input"), font));
            feedback.visible = false;
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
                .bounds(width / 2 - 105, y + 190, 100, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 5, y + 190, 100, 20).build());
        }

        private void nextMicrophone() {
            try {
                var names = ResidentAudioInput.names();
                int next = names.indexOf(microphone.getValue()) + 1;
                microphone.setValue(next < names.size() ? names.get(next) : "");
            } catch (IllegalArgumentException | SecurityException unavailable) {
                microphone.setValue("");
            }
        }

        private EditBox field(String key, String value, int x, int y, int width) {
            var label = text(key);
            addRenderableOnly(new StringWidget(x, y, Math.min(width, font.width(label)), 11, label, font));
            var box = addRenderableWidget(new EditBox(font, x, y + 12, width, 19, label));
            box.setMaxLength(1024);
            box.setValue(value);
            return box;
        }

        private void save() {
            try {
                draft = new ResidentVoiceConfig.Input(executable.getValue().strip(), model.getValue().strip(),
                    language.getValue().strip(), microphone.getValue().strip(), parse(floor), parse(normal), parse(shout));
                if (ResidentVoiceConfig.saveInput(draft)) {
                    onClose();
                    return;
                }
            } catch (NumberFormatException invalid) {
                // Показать ту же подсказку, что и при неверном порядке порогов.
            }
            feedback.visible = true;
        }

        private static double parse(EditBox field) { return Double.parseDouble(field.getValue().strip().replace(',', '.')); }

        /// {@inheritDoc}
        @Override
        public void onClose() { minecraft.gui.setScreen(parent); }
    }

    private static Component text(String key) { return Component.translatable("livingvillages.voice." + key); }
}
