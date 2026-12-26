package dev.livingvillages.resident;

/// Один шаг хозяйства с проверкой доступности ресурсов в момент операции.
public interface Economy {
    /// Продолжает следующий этап хозяйственной работы.
    /// @param workTicks Доступный прогресс работы в сотых долях игрового такта.
    /// @return true, если хозяйственная работа заняла текущий такт.
    boolean advance(long workTicks);
}
