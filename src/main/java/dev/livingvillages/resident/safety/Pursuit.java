package dev.livingvillages.resident.safety;

import dev.livingvillages.site.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/// Отсекает тупиковые пути и запоминает недоступных противников отдельно для каждого защитника.
public final class Pursuit {
    private final Villager worker;
    private final CompoundTag state;
    private final long now;

    /// Подготавливает поиск пути к существу с текущим состоянием и временем.
    /// @param worker Житель, выполняющий действие.
    /// @param state Состояние преследования жителя.
    /// @param now Текущее время мира в игровых тактах.
    public Pursuit(Villager worker, CompoundTag state, long now) {
        this.worker = worker;
        this.state = state;
        this.now = now;
    }

    /// Проверяет возможность продолжить преследование цели.
    /// @param enemy Существо, выбранное целью.
    /// @return true для доступной цели.
    public boolean available(LivingEntity enemy) {
        if (worker.distanceToSqr(enemy) <= Melee.REACH_SQUARED) return true;
        var failed = state.getCompoundOrEmpty("unreachable").getCompoundOrEmpty(enemy.getStringUUID());
        return now >= failed.getLongOr("until", 0)
            || enemy.blockPosition().distSqr(BlockPos.of(failed.getLongOr("pos", 0))) >= 9;
    }

    /// Продолжает навигацию к существу в допустимой области.
    /// @param enemy Существо, выбранное целью.
    /// @param area Рабочая область или подсистема, для которой выполняется операция.
    /// @return true, если преследование продолжается.
    public boolean follow(LivingEntity enemy, Territory area) {
        var nav = worker.getNavigation();
        String id = enemy.getStringUUID();
        double distance = worker.distanceToSqr(enemy);
        if (!id.equals(state.getStringOr("chasing", ""))) {
            state.putString("chasing", id);
            state.putDouble("closest", Double.MAX_VALUE);
            state.remove("repath");
        }
        if (distance + 1 < state.getDoubleOr("closest", Double.MAX_VALUE)) {
            state.putDouble("closest", distance);
            state.putLong("progressUntil", now + 80);
        }
        if (now >= state.getLongOr("progressUntil", 0)) return abandon(enemy);
        if (!nav.isDone() && now < state.getLongOr("repath", 0)) return true;
        var path = nav.createPath(enemy.blockPosition(), 0);
        if (!area.containsPath(path) || path.getEndNode() == null
            || Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()).distanceToSqr(enemy.position()) > Melee.REACH_SQUARED
            || !nav.moveTo(path, Territory.speed(1.3))) return abandon(enemy);
        state.putLong("repath", now + 10);
        return true;
    }

    boolean abandon(LivingEntity enemy) {
        var failed = state.getCompoundOrEmpty("unreachable");
        for (String key : java.util.List.copyOf(failed.keySet())) {
            if (failed.getCompoundOrEmpty(key).getLongOr("until", 0) <= now) failed.remove(key);
        }
        var entry = new CompoundTag();
        entry.putLong("pos", enemy.blockPosition().asLong());
        entry.putLong("until", now + 600);
        failed.put(enemy.getStringUUID(), entry);
        state.put("unreachable", failed);
        state.remove("chasing");
        state.remove("threat");
        worker.getNavigation().stop();
        return false;
    }
}
