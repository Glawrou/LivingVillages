package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор приближённого синего шума.
/// Подавляет низкие пространственные частоты белого шума.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused"})
public final class BlueNoise implements Noise
{
    /// Общий экземпляр генератора синего шума.
    public static final BlueNoise INSTANCE = new BlueNoise();

    private static final long _primeX = 0x9E3779B185EBCA87L;
    private static final long _primeY = 0xC2B2AE3D27D4EB4FL;
    private static final long _primeZ = 0x165667B19E3779F9L;
    private static final long _primeSeed = 0x85EBCA77C2B2AE63L;

    /// Запрещает создание дополнительных экземпляров генератора.
    private BlueNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный синий шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный синий шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный синий шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный синий шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный синий шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный синий шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный синий шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный синий шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный синий шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный синий шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение синего шума типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный синий шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y)
    {
        var cellX = (long) Math.floor(x);
        var cellY = (long) Math.floor(y);

        var center = white(seed, cellX, cellY, 0);

        var neighbors = white(seed, cellX - 1, cellY, 0)
                + white(seed, cellX + 1, cellY, 0)
                + white(seed, cellX, cellY - 1, 0)
                + white(seed, cellX, cellY + 1, 0);

        var average = neighbors / 4.0;

        return normalize(center - average);
    }

    /// Вычисляет нормализованный трёхмерный синий шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y, double z)
    {
        var cellX = (long) Math.floor(x);
        var cellY = (long) Math.floor(y);
        var cellZ = (long) Math.floor(z);

        var center = white(seed, cellX, cellY, cellZ);

        var neighbors = white(seed, cellX - 1, cellY, cellZ)
                + white(seed, cellX + 1, cellY, cellZ)
                + white(seed, cellX, cellY - 1, cellZ)
                + white(seed, cellX, cellY + 1, cellZ)
                + white(seed, cellX, cellY, cellZ - 1)
                + white(seed, cellX, cellY, cellZ + 1);

        var average = neighbors / 6.0;

        return normalize(center - average);
    }

    // endregion

    // region Hashing

    /// Вычисляет исходное значение белого шума в ячейке.
    /// @param seed Зерно генерации.
    /// @param x Координата ячейки по оси X.
    /// @param y Координата ячейки по оси Y.
    /// @param z Координата ячейки по оси Z.
    /// @return Значение белого шума в диапазоне [0, 1).
    private static double white(int seed, long x, long y, long z)
    {
        var value = (long) seed * _primeSeed;

        value ^= hash(x * _primeX);
        value ^= hash(y * _primeY);
        value ^= hash(z * _primeZ);

        return (hash(value) >>> 11) * 0x1.0p-53;
    }

    /// Перемешивает биты целочисленного значения.
    /// @param value Исходное значение.
    /// @return Хеш исходного значения.
    private static long hash(long value)
    {
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;

        return value;
    }

    /// Преобразует отфильтрованное значение в диапазон [0, 1].
    /// @param value Значение шума в диапазоне [-1, 1].
    /// @return Нормализованное значение шума.
    private static double normalize(double value)
    {
        return Math.clamp(value * 0.5 + 0.5, 0.0, 1.0);
    }

    // endregion

    // region Conversion

    /// Преобразует нормализованный шум в byte.
    /// @param value Нормализованное значение шума.
    /// @param factor Множитель значения шума.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    private static byte toByte(double value, double factor, Vector2Byte clamp)
    {
        var result = Math.floor(value * 128.0 * factor);

        if (!clamp.isZero())
        {
            result = Math.clamp(result, clamp.x(), clamp.y());
        }

        return (byte) Math.clamp(result, Byte.MIN_VALUE, Byte.MAX_VALUE);
    }

    /// Преобразует нормализованный шум в short.
    /// @param value Нормализованное значение шума.
    /// @param factor Множитель значения шума.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    private static short toShort(double value, double factor, Vector2Short clamp)
    {
        var result = Math.floor(value * 32768.0 * factor);

        if (!clamp.isZero())
        {
            result = Math.clamp(result, clamp.x(), clamp.y());
        }

        return (short) Math.clamp(result, Short.MIN_VALUE, Short.MAX_VALUE);
    }

    /// Преобразует нормализованный шум в int.
    /// @param value Нормализованное значение шума.
    /// @param factor Множитель значения шума.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    private static int toInt(double value, double factor, Vector2Int clamp)
    {
        var result = Math.floor(value * 2147483648.0 * factor);

        if (!clamp.isZero())
        {
            result = Math.clamp(result, clamp.x(), clamp.y());
        }

        return (int) Math.clamp(result, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /// Преобразует нормализованный шум в float.
    /// @param value Нормализованное значение шума.
    /// @param factor Множитель значения шума.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    private static float toFloat(double value, double factor, Vector2Float clamp)
    {
        var result = value * factor;

        if (!clamp.isZero())
        {
            result = Math.clamp(result, clamp.x(), clamp.y());
        }

        return (float) Math.clamp(result, -Float.MAX_VALUE, Float.MAX_VALUE);
    }

    /// Преобразует нормализованный шум в double.
    /// @param value Нормализованное значение шума.
    /// @param factor Множитель значения шума.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    private static double toDouble(double value, double factor, Vector2Double clamp)
    {
        var result = value * factor;

        if (!clamp.isZero())
        {
            result = Math.clamp(result, clamp.x(), clamp.y());
        }

        return result;
    }

    // endregion
}