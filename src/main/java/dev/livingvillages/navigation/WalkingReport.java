package dev.livingvillages.navigation;

import dev.livingvillages.village.Plots;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/// Передаёт включившему отладку игроку оценки ближайших поверхностей из серверного кеша.
@EventBusSubscriber(modid = "livingvillages")
public final class WalkingReport {
    /// Радиус снимка поверхности вокруг игрока в блоках.
    public static final int RADIUS = 12;
    private record View(WalkingMap map, BlockPos center, long revision, byte[] cells) {}
    private static final WeakHashMap<ServerPlayer, View> VIEWERS = new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer, Boolean> VILLAGE = new WeakHashMap<>();

    /// Запрос слоя деревни. Режим 0 выключает слой, 1 запрашивает название, 2 также запрашивает геометрию.
    /// @param mode Режим отладочного слоя от 0 до 2.
    public record Inspect(int mode) implements CustomPacketPayload {
        static final Type<Inspect> ID = new Type<>(Identifier.parse("livingvillages:inspect"));
        /// Возвращает тип запроса сведений о деревне.
        @Override
        public Type<Inspect> type() { return ID; }
    }

    /// Запрос переключения карты предпочтений пути.
    /// @param enabled Запрошенное состояние функции.
    public record Toggle(boolean enabled) implements CustomPacketPayload {
        static final Type<Toggle> ID = new Type<>(Identifier.parse("livingvillages:walk_toggle"));
        /// Возвращает тип запроса на включение или выключение карты.
        @Override
        public Type<Toggle> type() { return ID; }
    }

    /// Снимок сетки поверхности или геометрии деревни.
    /// @param data Снимок оценки поверхности или геометрии деревни.
    public record Grid(CompoundTag data) implements CustomPacketPayload {
        /// Идентификатор пакета снимка на клиенте и сервере.
        public static final Type<Grid> ID = new Type<>(Identifier.parse("livingvillages:walk_grid"));
        /// Возвращает тип снимка окрестностей игрока.
        @Override
        public Type<Grid> type() { return ID; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Inspect.ID, ByteBufCodecs.VAR_INT.map(Inspect::new, Inspect::mode), (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                if (packet.mode() == 0) VILLAGE.remove(player);
                else VILLAGE.put(player, packet.mode() == 2);
            }
        });
        registrar.playToServer(Toggle.ID, ByteBufCodecs.BOOL.map(Toggle::new, Toggle::enabled), (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                if (packet.enabled()) VIEWERS.put(player, null);
                else VIEWERS.remove(player);
            }
        });
        registrar.playToClient(Grid.ID, ByteBufCodecs.COMPOUND_TAG.map(Grid::new, Grid::data));
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        if (VILLAGE.containsKey(player) && player.tickCount % 10 == 0) {
            var info = Plots.of(player.level()).villages().overview(player.blockPosition(), VILLAGE.get(player));
            info.putBoolean("village", true);
            PacketDistributor.sendToPlayer(player, new Grid(info));
        }
        if (!VIEWERS.containsKey(player)) return;
        var map = WalkingMap.existing(player.level());
        var center = player.blockPosition();
        var last = VIEWERS.get(player);
        long revision = map == null ? 0 : map.revision();
        boolean same = last != null && last.map() == map && last.center().equals(center);
        if (same && last.revision() == revision) return;
        int side = 2 * RADIUS + 1;
        var cells = new byte[side * side * 3];
        if (map != null) snapshot(player.level(), map, center, cells);
        VIEWERS.put(player, new View(map, center, revision, cells));
        if (same && java.util.Arrays.equals(cells, last.cells())) return;
        var tag = new CompoundTag();
        tag.putLong("center", center.asLong());
        tag.putByteArray("cells", cells);
        PacketDistributor.sendToPlayer(player, new Grid(tag));
    }

    private static void snapshot(net.minecraft.server.level.ServerLevel level, WalkingMap map, BlockPos center, byte[] cells) {
        int index = 0;
        for (int x = center.getX() - RADIUS; x <= center.getX() + RADIUS; x++) {
            for (int z = center.getZ() - RADIUS; z <= center.getZ() + RADIUS; z++, index += 3) {
                for (int i = 0; i <= 10; i++) {
                    int offset = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
                    int cell = map.reportCell(level, x, center.getY() + offset, z);
                    if (cell <= 0) continue;
                    cells[index] = (byte)(Math.max(0, map.score(level, x, center.getY() + offset, z, cell)) + 1);
                    cells[index + 1] = (byte)offset;
                    cells[index + 2] = (byte)(cell & 31);
                    break;
                }
            }
        }
    }
}
