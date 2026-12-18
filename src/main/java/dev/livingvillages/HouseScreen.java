package dev.livingvillages;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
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
    private static final int TRACK_X = WIDTH - 19;
    private static final int TRACK_Y = 34;
    private static final int THUMB_WIDTH = 12;
    private static final int THUMB_HEIGHT = 15;
    private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/creative_inventory/scroller");
    private static final int INK = 0xff363636;
    private CompoundTag info;
    private List<String> keys;
    private int first;
    private double grab = -1;
    private double fraction;
    private boolean residents;
    private ItemStack banner = ItemStack.EMPTY;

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
        banner = banner(data.getCompoundOrEmpty("flag"));
        keys = data.getCompoundOrEmpty("required").keySet().stream().sorted().toList();
        clampScroll();
    }

    private int lastStart() { return Math.max(0, keys.size() - rows()); }
    private int travel() { return rows() * 23 - 2 - THUMB_HEIGHT; }

    private void clampScroll() {
        int limit = lastStart();
        if (limit == 0) grab = -1;
        first = grab < 0 ? Math.min(first, limit) : (int)Math.round(fraction * limit);
    }

    private int thumbOffset() {
        double position = grab < 0 ? (double)first / lastStart() : fraction;
        return (int)Math.round(position * travel());
    }

    private void dragTo(double mouseY) {
        fraction = Math.clamp((mouseY - top() - TRACK_Y - 1 - grab) / travel(), 0.0, 1.0);
        first = (int)Math.round(fraction * lastStart());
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
            grab = -1;
            residents = x >= 27;
            return true;
        }
        if (!residents && lastStart() > 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT
            && x >= TRACK_X && x < TRACK_X + THUMB_WIDTH + 2 && y >= TRACK_Y && y < TRACK_Y + rows() * 23) {
            double offset = event.y() - top() - TRACK_Y - 1 - thumbOffset();
            grab = offset >= 0 && offset < THUMB_HEIGHT ? offset : THUMB_HEIGHT / 2.0;
            dragTo(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Перемещает ползунок за указателем даже за пределами дорожки. Возвращает признак обработки движения. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (grab < 0 || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseDragged(event, dx, dy);
        dragTo(event.y());
        return true;
    }

    /** Завершает прокрутку при отпускании левой кнопки и возвращает признак обработки события. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (grab < 0 || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseReleased(event);
        grab = -1;
        return true;
    }

    /** Прокручивает список ресурсов вертикальным колесом и возвращает признак обработки. */
    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (residents || dy == 0 || grab >= 0 || lastStart() == 0) return false;
        first = Math.clamp(first - (int)Math.signum(dy), 0, lastStart());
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
        clampScroll();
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
                bevel(g, x + TRACK_X, y + TRACK_Y, THUMB_WIDTH + 2, total, false);
                g.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER, x + TRACK_X + 1,
                    y + TRACK_Y + 1 + thumbOffset(), THUMB_WIDTH, THUMB_HEIGHT);
            }
        }
        super.extractRenderState(g, mx, my, partial);
    }

    private static ItemStack stack(String key) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(key)));
    }

    private static ItemStack banner(CompoundTag flag) {
        var level = Minecraft.getInstance().level;
        if (level == null || !flag.contains("base")) return ItemStack.EMPTY;
        var stack = stack("minecraft:" + flag.getStringOr("base", "white") + "_banner");
        var registry = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        var layers = new BannerPatternLayers.Builder();
        var ink = DyeColor.byName(flag.getStringOr("ink", ""), DyeColor.BLACK);
        for (int i = 0; i < flag.getIntOr("layers", 0); i++) {
            var pattern = Identifier.parse("minecraft:" + flag.getStringOr("layer" + i, "cross"));
            layers.addIfRegistered(registry, ResourceKey.create(Registries.BANNER_PATTERN, pattern), ink);
        }
        stack.set(DataComponents.BANNER_PATTERNS, layers.build());
        return stack;
    }

    private void inhabitant(GuiGraphicsExtractor g, int x, int y) {
        if (!banner.isEmpty()) {
            var name = Component.translatable(info.getCompoundOrEmpty("flag").getStringOr("name", ""));
            g.item(banner, x + 214, y - 4);
            g.text(font, name, x + 211 - font.width(name), y, INK, false);
        }
        g.text(font, label("residents"), x, y, INK, false);
        resident(g, x, y + 13, info, "lumberjack", stack(info.getStringOr("axe", "minecraft:air")));
        if (info.contains("archer"))
            resident(g, x, y + 37, info.getCompoundOrEmpty("archer"), "archer", new ItemStack(Items.BOW));
    }

    private void resident(GuiGraphicsExtractor g, int x, int y, CompoundTag person, String job, ItemStack icon) {
        bevel(g, x, y, 20, 20, false);
        g.item(icon, x + 2, y + 2);
        var title = Component.translatable("profession.livingvillages." + job);
        if (person.contains("first")) title.append(" · ").append(
            Routine.name(person.getIntOr("first", 0), person.getIntOr("last", 0)));
        g.text(font, title, x + 25, y + 1, INK, false);
        g.text(font, label("action." + Activity.action(person)), x + 25, y + 11, 0xff275522, false);
    }

    private void row(GuiGraphicsExtractor g, String key, int x, int y, int mx, int my) {
        var item = stack(key);
        int have = info.getCompoundOrEmpty("held").getIntOr(key, 0);
        int need = info.getCompoundOrEmpty("required").getIntOr(key, 1);
        bevel(g, x, y, 20, 20, false);
        g.item(item, x + 2, y + 2);
        var description = switch (key) {
            case "minecraft:white_bed" -> label("any_bed");
            case "minecraft:white_carpet" -> label("any_carpet");
            default -> item.getHoverName();
        };
        String name = description.getString();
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
        if (mx >= x && mx < x + 220 && my >= y && my < y + 20) g.setTooltipForNextFrame(description, mx, my);
    }
}
