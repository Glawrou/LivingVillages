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
        List<Component> lines = List.of(
            hanging ? Component.translatable("livingvillages.house.top") : Component.empty(),
            Component.translatable(trade == null
                ? (hanging ? "livingvillages.house.bottom" : "livingvillages.house.name")
                : "livingvillages.house." + trade.id()),
            Component.translatable("livingvillages.house.level", tier), Component.empty());
        return new SignText(lines, lines, DyeColor.BLACK, false);
    }

    static void write(ServerLevel level, BlockPos pos, int tier) {
        write(level, pos, tier, null);
    }

    static void write(ServerLevel level, BlockPos pos, int tier, Trade trade) {
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            sign.setText(text(tier, sign instanceof HangingSignBlockEntity, trade), SignTextSlot.FRONT);
        }
    }
}
