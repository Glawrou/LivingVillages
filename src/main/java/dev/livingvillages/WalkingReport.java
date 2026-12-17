package dev.livingvillages;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Передаёт включившему отладку игроку оценки ближайших поверхностей из серверного кеша. */
@EventBusSubscriber(modid = "livingvillages")
final class WalkingReport {
    static final int RADIUS = 12;
    private static final Set<ServerPlayer> VIEWERS = Collections.newSetFromMap(new WeakHashMap<>());

    record Toggle(boolean enabled) implements CustomPacketPayload {
        static final Type<Toggle> ID = new Type<>(Identifier.parse("livingvillages:walk_toggle"));
        /** Возвращает тип запроса на включение или выключение карты. */
        @Override
        public Type<Toggle> type() { return ID; }
    }

    record Grid(CompoundTag data) implements CustomPacketPayload {
        static final Type<Grid> ID = new Type<>(Identifier.parse("livingvillages:walk_grid"));
        /** Возвращает тип снимка окрестностей игрока. */
        @Override
        public Type<Grid> type() { return ID; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Toggle.ID, ByteBufCodecs.BOOL.map(Toggle::new, Toggle::enabled), (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                if (packet.enabled()) VIEWERS.add(player);
                else VIEWERS.remove(player);
            }
        });
        registrar.playToClient(Grid.ID, ByteBufCodecs.COMPOUND_TAG.map(Grid::new, Grid::data));
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !VIEWERS.contains(player)) return;
        var level = player.level();
        var center = player.blockPosition();
        var map = Plots.of(level).walking();
        int side = 2 * RADIUS + 1;
        var cells = new byte[side * side * 3];
        int index = 0;
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++, index += 3) {
                var column = center.offset(x, 0, z);
                if (!level.isLoaded(column)) continue;
                for (int i = 0; i <= 10; i++) {
                    int offset = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
                    var feet = column.above(offset);
                    int height = surface(level, feet);
                    if (height < 0) continue;
                    cells[index] = (byte)(Math.max(0, map.score(level, feet)) + 1);
                    cells[index + 1] = (byte)offset;
                    cells[index + 2] = (byte)height;
                    break;
                }
            }
        }
        var tag = new CompoundTag();
        tag.putLong("center", center.asLong());
        tag.putByteArray("cells", cells);
        PacketDistributor.sendToPlayer(player, new Grid(tag));
    }

    private static int surface(ServerLevel level, BlockPos feet) {
        var floor = level.getBlockState(feet.below());
        boolean ladder = level.getBlockState(feet).is(Blocks.LADDER);
        if (!ladder && !WalkingMap.furniture(floor) && !floor.isFaceSturdy(level, feet.below(), Direction.UP)
            && !floor.is(BlockTags.STAIRS) && !floor.is(Blocks.DIRT_PATH) && !floor.is(BlockTags.SLABS)) return -1;
        if (!ladder && (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
            || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
            || !level.getFluidState(feet).isEmpty())) return -1;
        if (ladder) return 16;
        var shape = floor.getCollisionShape(level, feet.below());
        return shape.isEmpty() ? -1 : (int)Math.round(16 * shape.max(Direction.Axis.Y));
    }
}
