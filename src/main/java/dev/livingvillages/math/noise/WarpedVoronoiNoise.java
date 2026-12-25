package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор искажённого шума Вороного.
/// Формирует пространственные сети посредством искажения границ ячеек.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused", "SpellCheckingInspection"})
public final class WarpedVoronoiNoise implements Noise
{
    /// Общий экземпляр генератора искажённого шума Вороного.
    public static final WarpedVoronoiNoise INSTANCE = new WarpedVoronoiNoise();

    private static final long _primeX = 0x9E3779B185EBCA87L;
    private static final long _primeY = 0xC2B2AE3D27D4EB4FL;
    private static final long _primeZ = 0x165667B19E3779F9L;
    private static final long _primeSeed = 0x85EBCA77C2B2AE63L;

    private static final double _warpStrength = 0.75;
    private static final double _warpFrequency = 0.5;
    private static final double _edgeWidth = 0.15;

    /// Запрещает создание дополнительных экземпляров генератора.
    private WarpedVoronoiNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный искажённый шум Вороного типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный искажённый шум Вороного типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный искажённый шум Вороного типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный искажённый шум Вороного типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный искажённый шум Вороного типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный искажённый шум Вороного типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный искажённый шум Вороного типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный искажённый шум Вороного типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный искажённый шум Вороного типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный искажённый шум Вороного типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение шума типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный искажённый шум Вороного.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y)
    {
        var position = new Vector2Double(x, y);

        var warpX = SimplexNoise.INSTANCE.getPoint(
                seed ^ 0x68E31DA4,
                position,
                1.0,
                _warpFrequency);

        var warpY = SimplexNoise.INSTANCE.getPoint(
                seed ^ 0xB5297A4D,
                position,
                1.0,
                _warpFrequency);

        var warpedX = x + (warpX * 2.0 - 1.0) * _warpStrength;
        var warpedY = y + (warpY * 2.0 - 1.0) * _warpStrength;

        return voronoi(seed, warpedX, warpedY);
    }

    /// Вычисляет нормализованный трёхмерный искажённый шум Вороного.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y, double z)
    {
        var position = new Vector3Double(x, y, z);

        var warpX = SimplexNoise.INSTANCE.getPoint(
                seed ^ 0x68E31DA4,
                position,
                1.0,
                _warpFrequency);

        var warpY = SimplexNoise.INSTANCE.getPoint(
                seed ^ 0xB5297A4D,
                position,
                1.0,
                _warpFrequency);

        var warpZ = SimplexNoise.INSTANCE.getPoint(
                seed ^ 0x1B56C4E9,
                position,
                1.0,
                _warpFrequency);

        var warpedX = x + (warpX * 2.0 - 1.0) * _warpStrength;
        var warpedY = y + (warpY * 2.0 - 1.0) * _warpStrength;
        var warpedZ = z + (warpZ * 2.0 - 1.0) * _warpStrength;

        return voronoi(seed, warpedX, warpedY, warpedZ);
    }

    // endregion

    // region Voronoi

    /// Вычисляет границы двумерных ячеек Вороного.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Нормализованная интенсивность границы ячейки.
    private static double voronoi(int seed, double x, double y)
    {
        var cellX = (long) Math.floor(x);
        var cellY = (long) Math.floor(y);

        var localX = x - cellX;
        var localY = y - cellY;

        var firstDistance = Double.POSITIVE_INFINITY;
        var secondDistance = Double.POSITIVE_INFINITY;

        for (var offsetY = -2; offsetY <= 2; offsetY++)
        {
            for (var offsetX = -2; offsetX <= 2; offsetX++)
            {
                var boundX = cellDistance(localX, offsetX);
                var boundY = cellDistance(localY, offsetY);

                var bound = boundX * boundX
                        + boundY * boundY;

                if (bound >= secondDistance)
                {
                    continue;
                }

                var value = cellHash(
                        seed,
                        cellX + offsetX,
                        cellY + offsetY,
                        0);

                var pointX = offsetX + random(value);
                var pointY = offsetY + random(hash(value + _primeY));

                var dx = localX - pointX;
                var dy = localY - pointY;

                var distance = dx * dx + dy * dy;

                if (distance < firstDistance)
                {
                    secondDistance = firstDistance;
                    firstDistance = distance;
                }
                else if (distance < secondDistance)
                {
                    secondDistance = distance;
                }
            }
        }

        return edge(firstDistance, secondDistance);
    }

    /// Вычисляет границы трёхмерных ячеек Вороного.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Нормализованная интенсивность границы ячейки.
    private static double voronoi(int seed, double x, double y, double z)
    {
        var cellX = (long) Math.floor(x);
        var cellY = (long) Math.floor(y);
        var cellZ = (long) Math.floor(z);

        var localX = x - cellX;
        var localY = y - cellY;
        var localZ = z - cellZ;

        var firstDistance = Double.POSITIVE_INFINITY;
        var secondDistance = Double.POSITIVE_INFINITY;

        for (var offsetZ = -2; offsetZ <= 2; offsetZ++)
        {
            for (var offsetY = -2; offsetY <= 2; offsetY++)
            {
                for (var offsetX = -2; offsetX <= 2; offsetX++)
                {
                    var boundX = cellDistance(localX, offsetX);
                    var boundY = cellDistance(localY, offsetY);
                    var boundZ = cellDistance(localZ, offsetZ);

                    var bound = boundX * boundX
                            + boundY * boundY
                            + boundZ * boundZ;

                    if (bound >= secondDistance)
                    {
                        continue;
                    }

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

                    var distance = dx * dx
                            + dy * dy
                            + dz * dz;

                    if (distance < firstDistance)
                    {
                        secondDistance = firstDistance;
                        firstDistance = distance;
                    }
                    else if (distance < secondDistance)
                    {
                        secondDistance = distance;
                    }
                }
            }
        }

        return edge(firstDistance, secondDistance);
    }

    // endregion

    // region Distance

    /// Вычисляет минимальное расстояние до ячейки по одной оси.
    /// @param position Локальная координата точки.
    /// @param offset Смещение проверяемой ячейки.
    /// @return Минимальное расстояние до ячейки.
    private static double cellDistance(double position, int offset)
    {
        if (position < offset)
        {
            return offset - position;
        }

        if (position > offset + 1.0)
        {
            return position - offset - 1.0;
        }

        return 0.0;
    }

    /// Вычисляет интенсивность границы между ячейками Вороного.
    /// @param firstDistance Квадрат расстояния до ближайшей точки.
    /// @param secondDistance Квадрат расстояния до второй ближайшей точки.
    /// @return Интенсивность границы в диапазоне [0, 1].
    private static double edge(double firstDistance, double secondDistance)
    {
        var first = Math.sqrt(firstDistance);
        var second = Math.sqrt(secondDistance);

        var difference = second - first;

        var value = Math.clamp(
                1.0 - difference / _edgeWidth,
                0.0,
                1.0);

        return value * value * (3.0 - 2.0 * value);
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