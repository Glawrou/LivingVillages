package dev.livingvillages.construction;

import dev.livingvillages.LivingVillages;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.site.PlotLayout;
import dev.livingvillages.stock.Equipment;
import dev.livingvillages.stock.TradeCargo;
import dev.livingvillages.stock.VillageStock;
import dev.livingvillages.trade.Quarry;
import dev.livingvillages.trade.Trade;
import dev.livingvillages.village.Plots;
import dev.livingvillages.village.VillageHouse;
import dev.livingvillages.workstation.Workstations;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/// Передаёт только сводку запасов дома, к табличке которого подошёл игрок.
@EventBusSubscriber(modid = "livingvillages")
public final class HouseReport {
    /// Снимок сведений о доме. Пустой снимок от клиента закрывает просмотр.
    /// @param info Снимок сведений о доме для клиентского экрана.
    public record Message(CompoundTag info) implements CustomPacketPayload {
        /// Идентификатор пакета со сведениями о доме.
        public static final Type<Message> ID = new Type<>(Identifier.parse("livingvillages:house"));
        /// Возвращает идентификатор пакета сведений о доме.
        @Override
        public Type<Message> type() { return ID; }
    }

    private record Session(BlockPos pos, UUID owner) {}
    private static final Map<ServerPlayer, Session> OPEN = new WeakHashMap<>();

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(Message.ID, ByteBufCodecs.COMPOUND_TAG.map(Message::new, Message::info),
            (message, context) -> OPEN.remove(context.player()));
    }

    @SubscribeEvent
    static void click(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
            || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SignBlock)) return;
        var plots = Plots.of(player.level());
        var owner = plots.ownerAt(event.getPos());
        if (owner == null) owner = plots.tradePlots().houseOwner(event.getPos());
        if (owner == null) return;
        var session = new Session(event.getPos().immutable(), owner);
        if (!send(player, session, true)) return;
        OPEN.put(player, session);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    static void update(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        var session = OPEN.get(player);
        if (session != null && !send(player, session, false)) OPEN.remove(player);
    }

    private static boolean send(ServerPlayer player, Session session, boolean open) {
        var level = player.level();
        var pos = session.pos();
        if (!pos.closerToCenterThan(player.position(), 8) || !level.isLoaded(pos)
            || !(level.getBlockState(pos).getBlock() instanceof SignBlock)
            || !(level.getEntity(session.owner()) instanceof Villager worker)) return false;
        var trade = LivingVillages.trade(worker);
        if (!LivingVillages.isWorker(worker) && trade == null) return false;
        var data = Worker.state(worker, level);
        if (data.getIntOr("tier", 0) == 0 || !data.contains("plot")) return false;
        var current = Blueprint.current(data);
        var layout = PlotLayout.of(data);
        if (current.parts().stream().noneMatch(p -> p.state().getBlock() instanceof SignBlock
            && layout.origin().offset(p.offset()).equals(pos))) return false;
        var info = new CompoundTag();
        info.putLong("sign", pos.asLong());
        info.putBoolean("open", open);
        info.putInt("tier", current.tier());
        info.put("flag", Plots.of(level).villages().flag(data.getStringOr("village", "")));
        info.putInt("first", data.getIntOr("first", 0));
        info.putInt("last", data.getIntOr("last", 0));
        info.putString("activity", Activity.action(data));
        if (trade != null) {
            info.putString("trade", trade.id());
            info.putString("axe", id(trade == Trade.MINER ? Quarry.tool(worker).getItem() : trade.tool()));
            tradeRequirements(level, worker, data, current, info);
            PacketDistributor.sendToPlayer(player, new Message(info));
            return true;
        }
        info.putString("axe", id(Equipment.axe(data).getItem()));
        var seat = Plots.of(level).villages().resident(layout.origin(), VillageHouse.Role.ARCHER);
        if (seat.contains("bed")) info.put("archer", archerInfo(level, seat));
        requirements(worker, data, current, info);
        PacketDistributor.sendToPlayer(player, new Message(info));
        return true;
    }

    private static CompoundTag archerInfo(net.minecraft.server.level.ServerLevel level, CompoundTag seat) {
        var info = new CompoundTag();
        if (!seat.contains("resident")) {
            info.putString("activity", "vacant");
            return info;
        }
        var id = UUID.fromString(seat.getStringOr("resident", ""));
        if (level.getEntity(id) instanceof Villager archer) {
            var data = Worker.state(archer, level);
            info.putString("activity", data.contains("adultAt") ? "child" : Activity.action(data));
            info.putInt("first", data.getIntOr("first", 0));
            info.putInt("last", data.getIntOr("last", 8));
        } else {
            info.putString("activity", "away");
            if (seat.contains("first")) {
                info.putInt("first", seat.getIntOr("first", 0));
                info.putInt("last", seat.getIntOr("last", 8));
            }
        }
        return info;
    }

    private static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }

    private static void tradeRequirements(net.minecraft.server.level.ServerLevel level, Villager worker,
            CompoundTag data, Blueprint current, CompoundTag info) {
        var trade = current.trade();
        int next = Workstations.woodenTrade(data) ? trade.next(current.tier()) : current.tier();
        if (next == 0) return;
        var needed = TradeHouseWork.materialCost(current, Blueprint.series(data).tradeTarget(next));
        var required = new CompoundTag();
        var held = new CompoundTag();
        var village = data.getStringOr("village", "");
        var sources = Plots.of(level).villages().stock().findMaterials(level, village, needed, pos -> true);
        var cargo = new TradeCargo(level, data.getCompoundOrEmpty("tradeProject"));
        needed.forEach((item, count) -> {
            int amount = sources.stream().filter(source -> Furnishings.accepts(item, new net.minecraft.world.item.ItemStack(source.item())))
                .mapToInt(VillageStock.Source::count).sum();
            required.putInt(id(item), count);
            held.putInt(id(item), amount + Furnishings.count(cargo, item) + Furnishings.count(worker.getInventory(), item));
        });
        if (trade == Trade.MINER && next != current.tier()) {
            String pick = id(Quarry.required(next));
            required.putInt(pick, 1);
            held.putInt(pick, Quarry.rank(worker) >= Equipment.requiredRank(next) ? 1 : 0);
        }
        info.put("required", required);
        info.put("held", held);
    }

    private static void requirements(Villager worker, CompoundTag data, Blueprint current, CompoundTag info) {
        var level = (net.minecraft.server.level.ServerLevel)worker.level();
        Container stock = new HouseSites(level, worker, data).inventory();
        if (data.contains("moving")) {
            var temp = new TemporaryStorage(worker, level, data).contents();
            if (temp != null) stock = stock == null ? temp : new CompoundContainer(stock, temp);
        }
        var bench = new HouseSites(level, worker, data).bench();
        if (level.isLoaded(bench) && level.getBlockState(bench).is(Blocks.CRAFTING_TABLE)) {
            var item = LivingVillages.workstations().chopping().asItem();
            var required = new CompoundTag();
            required.putInt(id(item), 1);
            var held = new CompoundTag();
            held.putInt(id(item), (stock == null ? 0 : stock.countItem(item)) + worker.getInventory().countItem(item));
            info.put("required", required);
            info.put("held", held);
            return;
        }
        if (current.tier() == Blueprint.LAST) return;
        var next = Blueprint.series(data).at(current.tier() + 1);
        var cost = new HashMap<>(Upgrade.between(current, next).needed());
        int boxes = stock == null || data.contains("moving") ? 0 : TemporaryStorage.required(stock, current);
        cost.merge(current.wood().block("planks").asItem(), 8 * boxes, Integer::sum);
        cost.put(Items.CHEST, next.chests().size() - current.chests().size());
        var required = new CompoundTag();
        var held = new CompoundTag();
        for (var entry : cost.entrySet()) {
            if (entry.getValue() <= 0) continue;
            String key = id(entry.getKey());
            required.putInt(key, entry.getValue());
            held.putInt(key, stock == null ? 0 : Furnishings.count(stock, entry.getKey()));
        }
        String axe = id(Equipment.required(next.tier()));
        required.putInt(axe, 1);
        held.putInt(axe, Equipment.nextTier(data) == 0 ? 0 : 1);
        info.put("required", required);
        info.put("held", held);
    }
}
