package dev.livingvillages.client;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.entity.SignText;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;

/** Сбрасывает кеш локализованных строк табличек после загрузки языка клиента. */
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
public final class HouseSignLanguage {
    private static volatile int revision;
    private static final Map<SignText, SignText> LEGACY_HANGING = new WeakHashMap<>();

    private HouseSignLanguage() {}

    @SubscribeEvent
    static void register(AddClientReloadListenersEvent event) {
        var key = Identifier.parse("livingvillages:house_sign_language");
        event.addListener(key, (ResourceManagerReloadListener) resources -> revision++);
        event.addDependency(VanillaClientListeners.LANGUAGE, key);
    }

    /**
     * Возвращает номер загрузки ресурсов языка на клиенте.
     * @return номер версии кеша строк
     */
    public static int revision() { return revision; }

    /**
     * Распознаёт табличку дома по ключу строки с уровнем.
     * @param text текст одной стороны таблички
     * @return принадлежит ли табличка дому мода
     */
    public static boolean houseText(SignText text) {
        return text != null && text.getMessages(false).get(2).getContents() instanceof TranslatableContents content
            && content.getKey().equals("livingvillages.house.level");
    }

    /**
     * Раскладывает старую длинную надпись подвесной таблички на две строки для клиента.
     * @param text надпись одной стороны
     * @return текст для отрисовки с сохранённым цветом и уровнем дома
     */
    public static SignText hangingText(SignText text) {
        if (!houseText(text)) return text;
        var lines = text.getMessages(false);
        if (!(lines.get(1).getContents() instanceof TranslatableContents content)) return text;
        String key = content.getKey();
        if (!key.equals("livingvillages.house.miner") && !key.equals("livingvillages.house.wheat_farmer")) return text;
        return LEGACY_HANGING.computeIfAbsent(text, old -> {
            var heading = Component.translatable(key + ".top");
            var title = Component.translatable(key + ".bottom");
            var filtered = old.getMessages(true);
            return new SignText(List.of(heading, title, lines.get(2), lines.get(3)),
                List.of(heading, title, filtered.get(2), filtered.get(3)), old.getColor(), old.hasGlowingText());
        });
    }
}
