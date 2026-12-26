package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Общий интерфейс детерминированных генераторов шума.
/// Тип результата соответствует типу компонентов вектора.
/// Одинаковые входные параметры всегда возвращают одинаковый результат.
/// @see WhiteNoise
@SuppressWarnings({"unused", "SpellCheckingInspection"})
public interface Noise
{
    double DEFAULT_FACTOR = 1.0;
    double DEFAULT_SCALE = 1.0;

    // region Vector2Byte

    /// Вычисляет двумерный шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector2Byte position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector2Byte position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector2Byte position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector2Byte position, Vector2Byte clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector2Byte position, double factor, Vector2Byte clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector2Short

    /// Вычисляет двумерный шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector2Short position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector2Short position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector2Short position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector2Short position, Vector2Short clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector2Short position, double factor, Vector2Short clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector2Int

    /// Вычисляет двумерный шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector2Int position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector2Int position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector2Int position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector2Int position, Vector2Int clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector2Int position, double factor, Vector2Int clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector2Float

    /// Вычисляет двумерный шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector2Float position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector2Float position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector2Float position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector2Float position, Vector2Float clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector2Float position, double factor, Vector2Float clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector2Double

    /// Вычисляет двумерный шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector2Double position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector2Double position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector2Double position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector2Double position, Vector2Double clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector2Double position, double factor, Vector2Double clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector3Byte

    /// Вычисляет трёхмерный шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector3Byte position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector3Byte position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector3Byte position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Byte.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector3Byte position, Vector2Byte clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    default byte getPoint(int seed, Vector3Byte position, double factor, Vector2Byte clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector3Short

    /// Вычисляет трёхмерный шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector3Short position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector3Short position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector3Short position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Short.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector3Short position, Vector2Short clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    default short getPoint(int seed, Vector3Short position, double factor, Vector2Short clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector3Int

    /// Вычисляет трёхмерный шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector3Int position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector3Int position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector3Int position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Int.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector3Int position, Vector2Int clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    default int getPoint(int seed, Vector3Int position, double factor, Vector2Int clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector3Float

    /// Вычисляет трёхмерный шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector3Float position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector3Float position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector3Float position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Float.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector3Float position, Vector2Float clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    default float getPoint(int seed, Vector3Float position, double factor, Vector2Float clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion

    // region Vector3Double

    /// Вычисляет трёхмерный шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp);

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector3Double position)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector3Double position, double factor)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector3Double position, double factor, double scale)
    {
        return getPoint(seed, position, factor, scale, Vector2Double.ZERO);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Множитель значения по умолчанию равен 1.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector3Double position, Vector2Double clamp)
    {
        return getPoint(seed, position, DEFAULT_FACTOR, DEFAULT_SCALE, clamp);
    }

    /// Вычисляет значение шума в указанной точке.
    /// Пространственный масштаб по умолчанию равен 1.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param clamp Границы результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    default double getPoint(int seed, Vector3Double position, double factor, Vector2Double clamp)
    {
        return getPoint(seed, position, factor, DEFAULT_SCALE, clamp);
    }

    // endregion
}