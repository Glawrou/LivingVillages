package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import java.util.Optional;

/** Хранит привязку к рабочему блоку и переносит билет точки интереса при переезде. */
final class Workplace {
    static void remember(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("bench")) return;
        assigned(worker, level).ifPresent(pos -> {
            data.putLong("bench", pos.asLong());
            if (level.isLoaded(pos)) Workstations.remember(data, level.getBlockState(pos));
        });
    }

    static Optional<BlockPos> assigned(Villager worker, ServerLevel level) {
        return worker.getBrain().getMemory(MemoryModuleType.JOB_SITE)
            .filter(site -> site.dimension().equals(level.dimension())).map(GlobalPos::pos);
    }

    static void releaseOldCandidate(Villager worker, ServerLevel level) {
        if (!worker.getVillagerData().profession().is(VillagerProfession.NONE)) return;
        var brain = worker.getBrain();
        var candidate = brain.getMemory(MemoryModuleType.POTENTIAL_JOB_SITE).orElse(null);
        if (candidate == null || !candidate.dimension().equals(level.dimension())) return;
        var manager = level.getPoiManager();
        if (manager.getType(candidate.pos()).filter(LivingVillages::obsoleteJobSite).isEmpty()) return;
        manager.release(candidate.pos());
        brain.eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
    }

    static void bind(Villager worker, ServerLevel level, CompoundTag data, BlockPos pos) {
        data.putLong("bench", pos.asLong());
        if (level.isLoaded(pos)) Workstations.remember(data, level.getBlockState(pos));
        var target = GlobalPos.of(level.dimension(), pos);
        level.getServer().execute(() -> {
            if (!worker.isAlive() || worker.level() != level || !level.isLoaded(pos)
                || data.getLongOr("bench", Long.MIN_VALUE) != pos.asLong()) return;
            var brain = worker.getBrain();
            var held = worker.getVillagerData().profession().value().heldJobSite();
            var claimed = level.getPoiManager().take(held, (type, candidate) -> candidate.equals(pos), pos, 1);
            if (claimed.isEmpty() || brain.getMemory(MemoryModuleType.JOB_SITE).filter(target::equals).isPresent()) return;
            worker.releasePoi(MemoryModuleType.JOB_SITE);
            brain.setMemory(MemoryModuleType.JOB_SITE, target);
        });
    }
}
