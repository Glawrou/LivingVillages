package dev.livingvillages;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import java.util.List;

/** Две вкладки сведений о здании. Содержимое сундуков доступно только для чтения. */
@EventBusSubscriber(modid = "livingvillages", value = Dist.CLIENT)
final class HouseScreen extends Screen {
    private static final int WIDTH = 248;
    private static final int INK = 0xff363636;
    private CompoundTag info;
    private List<String> keys;
    private int first;
    private boolean residents;

    private HouseScreen(CompoundTag info) {
        super(label("house.name"));
        update(info);
    }

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(HouseReport.Message.ID, (packet, context) -> {
            var client = Minecraft.getInstance();
            var data = packet.info();
            if (data.getBooleanOr("open", false)) client.gui.setScreen(new HouseScreen(data));
            else if (client.gui.screen() instanceof HouseScreen screen
                && screen.info.getLongOr("sign", 0) == data.getLongOr("sign", 0)) screen.update(data);
        });
    }

    private static Component label(String key) { return Component.translatable("livingvillages." + key); }

    private void update(CompoundTag data) {
        info = data;
        keys = data.getCompoundOrEmpty("required").keySet().stream().sorted().toList();
        first = Math.min(first, Math.max(0, keys.size() - rows()));
    }

    private int rows() { return Math.clamp((height - 84) / 23, 2, 7); }
    private int left() { return (width - WIDTH) / 2; }
    private int top() { return (height - rows() * 23 - 43 + 28) / 2; }

    /** Оставляет симуляцию мира включённой, пока окно открыто. */
    @Override
    public boolean isPauseScreen() { return false; }

    /** Завершает обновления с сервера при закрытии окна. */
    @Override
    public void removed() {
        if (minecraft.getConnection() != null) ClientPacketDistributor.sendToServer(new HouseReport.Message(new CompoundTag()));
        super.removed();
    }

    /** Выбирает вкладку или позицию прокрутки по координатам клика. Возвращает признак обработки. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int x = (int)event.x() - left(), y = (int)event.y() - top();
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && y >= -28 && y < 0 && x >= 0 && x < 54) {
            residents = x >= 27;
            return true;
        }
        if (!residents && x >= WIDTH - 17 && x < WIDTH - 5 && y >= 34 && y < 34 + rows() * 23) {
            first = Math.clamp(Math.round((y - 34f) / (rows() * 23) * (keys.size() - rows())), 0, Math.max(0, keys.size() - rows()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Прокручивает список ресурсов вертикальным колесом и возвращает признак обработки. */
    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (residents || dy == 0) return false;
        first = Math.clamp(first - (int)Math.signum(dy), 0, Math.max(0, keys.size() - rows()));
        return true;
    }

    private static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean raised) {
        g.fill(x, y, x + w, y + h, raised ? 0xffffffff : 0xff373737);
        g.fill(x + 1, y + 1, x + w, y + h, raised ? 0xff555555 : 0xffffffff);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, raised ? 0xffc6c6c6 : 0xff8b8b8b);
    }

    private void tab(GuiGraphicsExtractor g, int index, boolean active, int mx, int my) {
        int x = left() + index * 27, y = top() - 28;
        var id = Identifier.withDefaultNamespace("container/creative_inventory/tab_top_"
            + (active ? "selected_" : "unselected_") + (index + 1));
        g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, 26, 32);
        g.item(new ItemStack(index == 0 ? Items.CRAFTING_TABLE : Items.VILLAGER_SPAWN_EGG), x + 5, y + 7);
        if (mx >= x && mx < x + 26 && my >= y && my < y + 28)
            g.setTooltipForNextFrame(index == 0 ? title : label("residents"), mx, my);
    }

    /** Готовит выбранную вкладку и подсказки по положению мыши для текущего кадра. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        int x = left(), y = top(), h = rows() * 23 + 43;
        tab(g, residents ? 0 : 1, false, mx, my);
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + h + 1, 0xff101010);
        bevel(g, x, y, WIDTH, h, true);
        tab(g, residents ? 1 : 0, true, mx, my);
        int tier = info.getIntOr("tier", 0);
        g.text(font, title.copy().append("  ").append(Component.translatable("livingvillages.house.level", tier)), x + 9, y + 8, INK, false);
        if (residents) inhabitant(g, x + 9, y + 24);
        else if (keys.isEmpty()) g.text(font, label("maximum"), x + 9, y + 24, INK, false);
        else {
            g.text(font, Component.translatable("livingvillages.upgrade", tier + 1), x + 9, y + 21, INK, false);
            int total = rows() * 23;
            int end = Math.min(keys.size(), first + rows());
            for (int i = first; i < end; i++) row(g, keys.get(i), x + 8, y + 34 + 23 * (i - first), mx, my);
            if (keys.size() > rows()) {
                bevel(g, x + WIDTH - 17, y + 34, 10, total, false);
                int handle = Math.max(14, total * rows() / keys.size());
                int offset = (total - handle) * first / (keys.size() - rows());
                bevel(g, x + WIDTH - 16, y + 34 + offset, 8, handle, true);
            }
        }
        super.extractRenderState(g, mx, my, partial);
    }

    private static ItemStack stack(String key) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(key)));
    }

    private void inhabitant(GuiGraphicsExtractor g, int x, int y) {
        g.text(font, label("residents"), x, y, INK, false);
        bevel(g, x, y + 16, 20, 20, false);
        g.item(stack(info.getStringOr("axe", "minecraft:air")), x + 2, y + 18);
        g.text(font, Routine.name(info.getIntOr("first", 0), info.getIntOr("last", 0)), x + 25, y + 16, INK, false);
        g.text(font, Component.translatable("profession.livingvillages.lumberjack"), x + 25, y + 28, INK, false);
        g.text(font, label("action." + Activity.action(info)), x + 25, y + 41, 0xff275522, false);
    }

    private void row(GuiGraphicsExtractor g, String key, int x, int y, int mx, int my) {
        var item = stack(key);
        int have = info.getCompoundOrEmpty("held").getIntOr(key, 0);
        int need = info.getCompoundOrEmpty("required").getIntOr(key, 1);
        bevel(g, x, y, 20, 20, false);
        g.item(item, x + 2, y + 2);
        String name = item.getHoverName().getString();
        String count = have + "/" + need;
        g.text(font, font.plainSubstrByWidth(name, 194 - font.width(count)), x + 24, y + 1, INK, false);
        g.text(font, count, x + 218 - font.width(count), y + 1, have >= need ? 0xff24551b : INK, false);
        var pipe = RenderPipelines.GUI_TEXTURED;
        g.blitSprite(pipe, Identifier.withDefaultNamespace("hud/experience_bar_background"), x + 24, y + 13, 182, 5);
        int fill = 182 * Math.min(have, need) / need;
        if (fill > 0) {
            g.enableScissor(x + 24, y + 13, x + 24 + fill, y + 18);
            g.blitSprite(pipe, Identifier.withDefaultNamespace("hud/experience_bar_progress"), x + 24, y + 13, 182, 5);
            g.disableScissor();
        }
        if (mx >= x && mx < x + 220 && my >= y && my < y + 20) g.setTooltipForNextFrame(item.getHoverName(), mx, my);
    }
}
