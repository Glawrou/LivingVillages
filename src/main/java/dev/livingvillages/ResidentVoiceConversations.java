package dev.livingvillages;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Проверяет адресата и порядок реплик на серверном потоке. */
@EventBusSubscriber(modid = "livingvillages")
final class ResidentVoiceConversations {
    private static final Map<ServerPlayer, Conversation> ACTIVE = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> NEXT_OPEN = new WeakHashMap<>();
    private static final int MIN_REQUEST_TICKS = 10;
    private static final int SESSION_EXPIRY_TICKS = 20 * 75;

    private static final class Conversation {
        private final UUID id;
        private final UUID resident;
        private final ServerLevel level;
        private long expiresAt;
        private long nextRequest;
        private int lastSequence;

        private Conversation(UUID id, UUID resident, ServerLevel level) {
            this.id = id;
            this.resident = resident;
            this.level = level;
            this.expiresAt = level.getGameTime() + SESSION_EXPIRY_TICKS;
        }
    }

    private ResidentVoiceConversations() {}

    static void change(ServerPlayer player, ResidentVoicePackets.Conversation packet) {
        if (!packet.open()) {
            var current = ACTIVE.get(player);
            if (current != null && current.id.equals(packet.session())) ACTIVE.remove(player);
            return;
        }
        long now = player.level().getGameTime();
        if (!ResidentVoiceConfig.serverEnabled() || now < NEXT_OPEN.getOrDefault(player, now)) {
            reply(player, packet.session(), 0, false, 0);
            return;
        }
        NEXT_OPEN.put(player, now + 4);
        var resident = ResidentVoiceTarget.lookingAt(player);
        boolean accepted = resident != null && resident.getUUID().equals(packet.resident());
        if (accepted) ACTIVE.put(player, new Conversation(packet.session(), packet.resident(), player.level()));
        reply(player, packet.session(), 0, accepted, 0);
    }

    static void receive(ServerPlayer player, ResidentVoicePackets.Line packet) {
        var state = ACTIVE.get(player);
        if (state == null || !state.id.equals(packet.session()) || !state.resident.equals(packet.resident())) {
            reply(player, packet.session(), packet.sequence(), false, 0);
            return;
        }
        long now = player.level().getGameTime();
        var volumes = ResidentVoicePackets.Volume.values();
        var resident = target(player, state);
        if (resident == null || packet.sequence() <= state.lastSequence || now < state.nextRequest
            || packet.volume() < 0 || packet.volume() >= volumes.length || packet.text().isBlank()
            || player.distanceToSqr(resident) > volumes[packet.volume()].rangeSquared()) {
            reply(player, state.id, packet.sequence(), false, 0);
            return;
        }
        state.lastSequence = packet.sequence();
        state.nextRequest = now + MIN_REQUEST_TICKS;
        state.expiresAt = now + SESSION_EXPIRY_TICKS;
        boolean acted = ResidentVoiceActions.react(resident, ResidentVoiceDebug.interpret(packet.text()));
        reply(player, state.id, packet.sequence(), true, acted ? ResidentGestures.DURATION : 0);
    }

    private static Villager target(ServerPlayer player, Conversation state) {
        if (!ResidentVoiceConfig.serverEnabled() || player.level() != state.level
            || state.expiresAt <= state.level.getGameTime()) return null;
        var resident = ResidentVoiceTarget.lookingAt(player);
        return resident != null && state.resident.equals(resident.getUUID()) ? resident : null;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var state = ACTIVE.get(player);
        if (state != null && target(player, state) == null) {
            ACTIVE.remove(player);
            reply(player, state.id, -1, false, 0);
        }
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ACTIVE.remove(player);
            NEXT_OPEN.remove(player);
        }
    }

    private static void reply(ServerPlayer player, UUID session, int sequence, boolean accepted, int gestureTicks) {
        PacketDistributor.sendToPlayer(player, new ResidentVoicePackets.Reply(session, sequence, accepted, gestureTicks));
    }
}
