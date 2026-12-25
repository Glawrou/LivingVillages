package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор шума Габора.
/// Формирует шум посредством суммирования локальных волновых импульсов.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused"})
public final class GaborNoise implements Noise
{
    /// Общий экземпляр генератора шума Габора.
    public static final GaborNoise INSTANCE = new GaborNoise();

    private static final long _primeX = 0x9E3779B185EBCA87L;
    private static final long _primeY = 0xC2B2AE3D27D4EB4FL;
    private static final long _primeZ = 0x165667B19E3779F9L;
    private static final long _primeSeed = 0x85EBCA77C2B2AE63L;

    private static final double _frequency = 2.0;
    private static final double _bandwidth = 2.0;
    private static final double _radius = 1.0;
    private static final double _radiusSquared = _radius * _radius;
    private static final double _twoPi = 2.0 * Math.PI;

    /// Запрещает создание дополнительных экземпляров генератора.
    private GaborNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный шум Габора типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный шум Габора типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный шум Габора типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный шум Габора типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный шум Габора типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный шум Габора типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный шум Габора типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный шум Габора типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный шум Габора типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный шум Габора типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума Габора типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный шум Габора.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y)
    {
        var cellX = (long) Math.floor(x);
        var cellY = (long) Math.floor(y);

        var localX = x - cellX;
        var localY = y - cellY;

        var result = 0.0;

        for (var offsetY = -1; offsetY <= 1; offsetY++)
        {
            for (var offsetX = -1; offsetX <= 1; offsetX++)
            {
                var value = cellHash(
                        seed,
                        cellX + offsetX,
                        cellY + offsetY,
                        0);

                var pointX = offsetX + random(value);
                var pointY = offsetY + random(hash(value + _primeY));

                var dx = localX - pointX;
                var dy = localY - pointY;

                var distanceSquared = dx * dx + dy * dy;

                if (distanceSquared >= _radiusSquared)
                {
                    continue;
                }

                var angle = random(hash(value + _primeZ)) * _twoPi;
                var phase = random(hash(value + _primeSeed)) * _twoPi;

                var directionX = StrictMath.cos(angle);
                var directionY = StrictMath.sin(angle);

                var projection = dx * directionX
                        + dy * directionY;

                result += kernel(distanceSquared, projection, phase);
            }
        }

        return normalize(result);
    }

    /// Вычисляет нормализованный трёхмерный шум Габора.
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

        var localX = x - cellX;
        var localY = y - cellY;
        var localZ = z - cellZ;

        var result = 0.0;

        for (var offsetZ = -1; offsetZ <= 1; offsetZ++)
        {
            for (var offsetY = -1; offsetY <= 1; offsetY++)
            {
                for (var offsetX = -1; offsetX <= 1; offsetX++)
                {
                    var value = cellHash(
                            seed,
                            cellX + offsetX,
                            cellY + offsetY,
                            cellZ + offsetZ);

                    var pointX = offsetX + random(value);
                    var pointY = offsetY + random(hash(value + _primeY));
                    var pointZ = offsetZ + random(hash(value + _primeZ));

                    var dx = localX - pointX;
                    var dy = localY - pointY;
                    var dz = localZ - pointZ;

                    var distanceSquared = dx * dx
                            + dy * dy
                            + dz * dz;

                    if (distanceSquared >= _radiusSquared)
                    {
                        continue;
                    }

                    var azimuth = random(hash(value + _primeX)) * _twoPi;
                    var directionZ = random(hash(value + _primeSeed)) * 2.0 - 1.0;

                    var horizontal = StrictMath.sqrt(
                            Math.max(0.0, 1.0 - directionZ * directionZ));

                    var directionX = horizontal * StrictMath.cos(azimuth);
                    var directionY = horizontal * StrictMath.sin(azimuth);

                    var phase = random(hash(value + _primeSeed + _primeX)) * _twoPi;

                    var projection = dx * directionX
                            + dy * directionY
                            + dz * directionZ;

                    result += kernel(distanceSquared, projection, phase);
                }
            }
        }

        return normalize(result);
    }

    // endregion

    // region Kernel

    /// Вычисляет вклад локального импульса Габора.
    /// @param distanceSquared Квадрат расстояния до центра импульса.
    /// @param projection Проекция смещения на направление волны.
    /// @param phase Начальная фаза волны.
    /// @return Взвешенное значение волнового импульса.
    private static double kernel(double distanceSquared, double projection, double phase)
    {
        var envelope = StrictMath.exp(
                -Math.PI * _bandwidth * _bandwidth * distanceSquared);

        var wave = StrictMath.cos(
                _twoPi * _frequency * projection + phase);

        var attenuation = 1.0 - distanceSquared / _radiusSquared;

        attenuation *= attenuation;

        return envelope * wave * attenuation;
    }

    /// Преобразует сумму импульсов в диапазон [0, 1].
    /// @param value Суммарное значение импульсов.
    /// @return Нормализованное значение шума.
    private static double normalize(double value)
    {
        return 0.5 + 0.5 * StrictMath.tanh(value);
    }

    // endregion

    // region Hashing

    /// Вычисляет детерминированный хеш пространственной ячейки.
    /// @param seed Зерно генерации.
    /// @param x Координата ячейки по оси X.
    /// @param y Координата ячейки по оси Y.
    /// @param z Координата ячейки по оси Z.
    /// @return Хеш пространственной ячейки.
    private static long cellHash(int seed, long x, long y, long z)
    {
        var value = (long) seed * _primeSeed;

        value ^= hash(x * _primeX);
        value ^= hash(y * _primeY);
        value ^= hash(z * _primeZ);

        return hash(value);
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

    /// Преобразует хеш в псевдослучайное значение.
    /// @param value Исходный хеш.
    /// @return Значение в диапазоне [0, 1).
    private static double random(long value)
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