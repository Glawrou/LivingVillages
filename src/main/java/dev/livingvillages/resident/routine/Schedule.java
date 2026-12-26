package dev.livingvillages.resident.routine;

/// Описывает суточный распорядок жителя в игровых часах.
/// @param wake Час подъёма от 5 до 7 включительно.
/// @param hours Длительность работы от 6 до 10 игровых часов включительно.
/// @param bedtime Час начала сна, от окончания работы до 24 включительно.
/// @param efficiency Процент эффективности работы от 80 до 100 включительно.
public record Schedule(int wake, int hours, int bedtime, int efficiency) {
    /// Периоды суточного распорядка жителя.
    public enum Activity {
        /// Сон.
        SLEEP,
        /// Рабочая смена.
        WORK,
        /// Свободное время.
        LEISURE
    }

    /// Проверяет и сохраняет параметры распорядка.
    /// @param wake Час подъёма от 5 до 7 включительно.
    /// @param hours Длительность рабочего дня от 6 до 10 игровых часов.
    /// @param bedtime Час сна от конца рабочего дня до 24 включительно.
    /// @param efficiency Процент эффективности работы от 80 до 100 включительно.
    /// @throws IllegalArgumentException Если значения за пределами допустимых диапазонов.
    public Schedule {
        if (wake < 5 || wake > 7 || hours < 6 || hours > 10 || bedtime < wake + hours
            || bedtime > 24 || efficiency < 80 || efficiency > 100) {
            throw new IllegalArgumentException("Invalid worker schedule");
        }
    }

    /// Выбирает занятие по времени суток.
    /// @param time Время мира в игровых тактах. Нулевой такт суток соответствует шести часам утра.
    /// @return Текущий период распорядка.
    public Activity at(long time) {
        int hour = (Math.floorMod(time, 24000) / 1000 + 6) % 24;
        if (hour < wake || hour >= bedtime) return Activity.SLEEP;
        return hour < wake + hours ? Activity.WORK : Activity.LEISURE;
    }
}
