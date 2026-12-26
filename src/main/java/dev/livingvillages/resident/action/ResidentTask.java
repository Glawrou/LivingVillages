package dev.livingvillages.resident.action;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;

/// Хранит ход временной команды и освобождает её ресурсы при завершении.
abstract class ResidentTask {
    abstract boolean advance(Villager worker, ServerLevel level, CompoundTag home);

    void finish(ServerLevel level) {}
}
