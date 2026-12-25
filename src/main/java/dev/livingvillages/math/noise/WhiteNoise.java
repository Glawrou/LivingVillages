package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор белого шума.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused"})
public final class WhiteNoise implements Noise
{
    /// Общий экземпляр генератора белого шума.
    public static final WhiteNoise INSTANCE = new WhiteNoise();

    private static final long _primeX = 0x9E3779B185EBCA87L;
    private static final long _primeY = 0xC2B2AE3D27D4EB4FL;
    private static final long _primeZ = 0x165667B19E3779F9L;
    private static final long _primeSeed = 0x85EBCA77C2B2AE63L;

    /// Запрещает создание дополнительных экземпляров генератора.
    private WhiteNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный белый шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный белый шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный белый шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный белый шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный белый шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный белый шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный белый шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный белый шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный белый шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный белый шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение белого шума типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный белый шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1).
    private static double sample(int seed, double x, double y)
    {
        var value = (long) seed * _primeSeed;

        value ^= hash(coordinateBits(x) * _primeX);
        value ^= hash(coordinateBits(y) * _primeY);

        return normalize(hash(value));
    }

    /// Вычисляет нормализованный трёхмерный белый шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение шума в диапазоне [0, 1).
    private static double sample(int seed, double x, double y, double z)
    {
        var value = (long) seed * _primeSeed;

        value ^= hash(coordinateBits(x) * _primeX);
        value ^= hash(coordinateBits(y) * _primeY);
        value ^= hash(coordinateBits(z) * _primeZ);

        return normalize(hash(value));
    }

    // endregion

    // region Hashing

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

    /// Преобразует координату в битовое представление.
    /// Положительный и отрицательный ноль считаются равными.
    /// @param value Пространственная координата.
    /// @return Битовое представление координаты.
    private static long coordinateBits(double value)
    {
        return Double.doubleToLongBits(value == 0.0 ? 0.0 : value);
    }

    /// Преобразует хеш в нормализованное значение шума.
    /// @param value Исходный хеш.
    /// @return Значение в диапазоне [0, 1).
    private static double normalize(long value)
    {
        return (value >>> 11) * 0x1.0p-53;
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