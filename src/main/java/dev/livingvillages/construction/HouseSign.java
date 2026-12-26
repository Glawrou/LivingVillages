package dev.livingvillages.construction;

import dev.livingvillages.trade.Trade;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.*;

/// Сохраняет на табличке ключи перевода. Язык выбирает каждый клиент.
public final class HouseSign {
    /// Собирает стандартное содержимое таблички дома.
    /// @param tier Уровень дома или оборудования.
    /// @param hanging true для подвесной таблички.
    /// @return Четыре строки текста таблички Minecraft.
    public static SignText text(int tier, boolean hanging) {
        return text(tier, hanging, null);
    }

    private static SignText text(int tier, boolean hanging, Trade trade) {
        String key = trade == null ? "livingvillages.house" : "livingvillages.house." + trade.id();
        List<Component> lines = List.of(
            hanging ? Component.translatable(key + ".top") : Component.empty(),
            Component.translatable(hanging ? key + ".bottom" : trade == null ? key + ".name" : key),
            Component.translatable("livingvillages.house.level", tier), Component.empty());
        return new SignText(lines, lines, DyeColor.BLACK, false);
    }

    /// Записывает название и уровень дома на установленную табличку.
    /// @param level Серверное измерение.
    /// @param pos Позиция блока в мире.
    /// @param tier Уровень дома или оборудования.
    public static void write(ServerLevel level, BlockPos pos, int tier) {
        write(level, pos, tier, null);
    }

    static void write(ServerLevel level, BlockPos pos, int tier, Trade trade) {
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            boolean hanging = sign instanceof HangingSignBlockEntity;
            var labels = text(tier, hanging, trade);
            sign.setText(labels, SignTextSlot.FRONT);
            if (hanging) sign.setText(labels, SignTextSlot.BACK);
        }
    }
}
