package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.*;
import java.util.List;

/** Сохраняет на табличке ключи перевода. Язык выбирает каждый клиент. */
final class HouseSign {
    static SignText text(int tier, boolean hanging) {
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

    static void write(ServerLevel level, BlockPos pos, int tier) {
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
