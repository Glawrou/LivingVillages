package dev.livingvillages.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.pathfinder.Path;

/// Запоминает выбранную точку подхода и лучший результат, чтобы отличать обход от хождения по кругу.
public final class RouteProgress {
    private static final int STALL_TICKS = 50;
    private static final int RETRY_TICKS = 120;
    private final CompoundTag state;
    private final long now;

    /// Использует переданное состояние маршрута и текущий игровой тик.
    /// @param state Изменяемое состояние подхода.
    /// @param now Текущее время мира в игровых тактах.
    public RouteProgress(CompoundTag state, long now) {
        this.state = state;
        this.now = now;
    }

    /// Возвращает выбранную позицию подхода или null.
    /// @return Позиция подхода или null, если она ещё не выбрана.
    public BlockPos target() {
        return state.contains("stand") ? BlockPos.of(state.getLongOr("stand", 0)) : null;
    }

    /// Проверяет, действует ли задержка после недавней неудачи.
    /// @return true, пока действует задержка после неудачной попытки.
    public boolean hasFailures() {
        return now < state.getLongOr("retry", 0);
    }

    /// Проверяет срок задержки для указанной позиции.
    /// @param pos Проверяемая позиция в блоках мира.
    /// @return true, если к позиции пока не следует прокладывать путь.
    public boolean coolingDown(BlockPos pos) {
        return now < state.getLongOr(Long.toString(pos.asLong()), 0);
    }

    /// Запоминает позицию и сбрасывает прогресс для новой цели.
    /// @param pos Новая позиция подхода.
    public void select(BlockPos pos) {
        if (pos.equals(target())) return;
        state.putLong("stand", pos.asLong());
        state.putLong("since", now);
        state.remove("best");
        state.remove("remaining");
    }

    /// Проверяет прогресс жителя по пути, который может отсутствовать. Откладывает цель при остановке.
    /// @param worker Житель, который движется к цели.
    /// @param path Текущий путь или null.
    /// @return true, если движение остановилось и цель отложена.
    public boolean stalled(Villager worker, Path path) {
        var goal = target();
        if (goal == null) return false;
        var feet = worker.blockPosition();
        // Вертикальные колебания при прыжке сами по себе не считаются продвижением.
        double distance = feet.atY(goal.getY()).distSqr(goal);
        boolean closer = distance < state.getDoubleOr("best", Double.MAX_VALUE);
        if (closer) state.putDouble("best", distance);
        boolean following = path != null && !path.isDone() && goal.equals(path.getTarget());
        int remaining = following ? path.getNodeCount() - path.getNextNodeIndex() : Integer.MAX_VALUE;
        boolean advanced = remaining < state.getIntOr("remaining", Integer.MAX_VALUE);
        if (advanced) state.putInt("remaining", remaining);
        if (closer || advanced) state.putLong("since", now);
        if (now - state.getLongOr("since", now) < STALL_TICKS) return false;
        state.putLong("retry", now + RETRY_TICKS);
        state.putLong(Long.toString(goal.asLong()), now + RETRY_TICKS);
        state.remove("stand");
        return true;
    }
}
