package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор симплексного шума.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Использует градиентную интерполяцию внутри симплексов.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused"})
public final class SimplexNoise implements Noise
{
    /// Общий экземпляр генератора симплексного шума.
    public static final SimplexNoise INSTANCE = new SimplexNoise();

    private static final double _f2 = (Math.sqrt(3.0) - 1.0) / 2.0;
    private static final double _g2 = (3.0 - Math.sqrt(3.0)) / 6.0;

    private static final double _f3 = 1.0 / 3.0;
    private static final double _g3 = 1.0 / 6.0;

    private static final long _primeX = 0x9E3779B185EBCA87L;
    private static final long _primeY = 0xC2B2AE3D27D4EB4FL;
    private static final long _primeZ = 0x165667B19E3779F9L;
    private static final long _primeSeed = 0x85EBCA77C2B2AE63L;

    private static final int[][] _gradients =
            {
                    { 1,  1,  0},
                    {-1,  1,  0},
                    { 1, -1,  0},
                    {-1, -1,  0},

                    { 1,  0,  1},
                    {-1,  0,  1},
                    { 1,  0, -1},
                    {-1,  0, -1},

                    { 0,  1,  1},
                    { 0, -1,  1},
                    { 0,  1, -1},
                    { 0, -1, -1}
            };

    /// Запрещает создание дополнительных экземпляров генератора.
    private SimplexNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный симплексный шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный симплексный шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный симплексный шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный симплексный шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный симплексный шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный симплексный шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный симплексный шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный симплексный шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный симплексный шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный симплексный шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение симплексного шума типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный симплексный шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y)
    {
        var skew = (x + y) * _f2;

        var i = (long) Math.floor(x + skew);
        var j = (long) Math.floor(y + skew);

        var unskew = ((double) i + j) * _g2;

        var x0 = x - (i - unskew);
        var y0 = y - (j - unskew);

        var i1 = x0 > y0 ? 1 : 0;
        var j1 = x0 > y0 ? 0 : 1;

        var x1 = x0 - i1 + _g2;
        var y1 = y0 - j1 + _g2;

        var x2 = x0 - 1.0 + 2.0 * _g2;
        var y2 = y0 - 1.0 + 2.0 * _g2;

        var n0 = contribution(seed, i, j, x0, y0);
        var n1 = contribution(seed, i + i1, j + j1, x1, y1);
        var n2 = contribution(seed, i + 1, j + 1, x2, y2);

        return normalize(70.0 * (n0 + n1 + n2));
    }

    /// Вычисляет нормализованный трёхмерный симплексный шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y, double z)
    {
        var skew = (x + y + z) * _f3;

        var i = (long) Math.floor(x + skew);
        var j = (long) Math.floor(y + skew);
        var k = (long) Math.floor(z + skew);

        var unskew = ((double) i + j + k) * _g3;

        var x0 = x - (i - unskew);
        var y0 = y - (j - unskew);
        var z0 = z - (k - unskew);

        var rankX = 0;
        var rankY = 0;
        var rankZ = 0;

        if (x0 >= y0)
        {
            rankX++;
        }
        else
        {
            rankY++;
        }

        if (x0 >= z0)
        {
            rankX++;
        }
        else
        {
            rankZ++;
        }

        if (y0 >= z0)
        {
            rankY++;
        }
        else
        {
            rankZ++;
        }

        var i1 = rankX >= 2 ? 1 : 0;
        var j1 = rankY >= 2 ? 1 : 0;
        var k1 = rankZ >= 2 ? 1 : 0;

        var i2 = rankX >= 1 ? 1 : 0;
        var j2 = rankY >= 1 ? 1 : 0;
        var k2 = rankZ >= 1 ? 1 : 0;

        var x1 = x0 - i1 + _g3;
        var y1 = y0 - j1 + _g3;
        var z1 = z0 - k1 + _g3;

        var x2 = x0 - i2 + 2.0 * _g3;
        var y2 = y0 - j2 + 2.0 * _g3;
        var z2 = z0 - k2 + 2.0 * _g3;

        var x3 = x0 - 1.0 + 3.0 * _g3;
        var y3 = y0 - 1.0 + 3.0 * _g3;
        var z3 = z0 - 1.0 + 3.0 * _g3;

        var n0 = contribution(seed,
                i, j, k,
                x0, y0, z0);

        var n1 = contribution(seed,
                i + i1, j + j1, k + k1,
                x1, y1, z1);

        var n2 = contribution(seed,
                i + i2, j + j2, k + k2,
                x2, y2, z2);

        var n3 = contribution(seed,
                i + 1, j + 1, k + 1,
                x3, y3, z3);

        return normalize(32.0 * (n0 + n1 + n2 + n3));
    }

    // endregion

    // region Contribution

    /// Вычисляет вклад вершины двумерного симплекса.
    /// @param seed Зерно генерации.
    /// @param i Координата вершины по оси X.
    /// @param j Координата вершины по оси Y.
    /// @param x Смещение точки относительно вершины по оси X.
    /// @param y Смещение точки относительно вершины по оси Y.
    /// @return Взвешенное значение градиента вершины.
    private static double contribution(int seed, long i, long j, double x, double y)
    {
        var attenuation = 0.5 - x * x - y * y;

        if (attenuation <= 0.0)
        {
            return 0.0;
        }

        var gradient = _gradients[gradientIndex(seed, i, j, 0)];

        var dot = gradient[0] * x
                + gradient[1] * y;

        attenuation *= attenuation;

        return attenuation * attenuation * dot;
    }

    /// Вычисляет вклад вершины трёхмерного симплекса.
    /// @param seed Зерно генерации.
    /// @param i Координата вершины по оси X.
    /// @param j Координата вершины по оси Y.
    /// @param k Координата вершины по оси Z.
    /// @param x Смещение точки относительно вершины по оси X.
    /// @param y Смещение точки относительно вершины по оси Y.
    /// @param z Смещение точки относительно вершины по оси Z.
    /// @return Взвешенное значение градиента вершины.
    private static double contribution(int seed, long i, long j, long k, double x, double y, double z)
    {
        var attenuation = 0.6 - x * x - y * y - z * z;

        if (attenuation <= 0.0)
        {
            return 0.0;
        }

        var gradient = _gradients[gradientIndex(seed, i, j, k)];

        var dot = gradient[0] * x
                + gradient[1] * y
                + gradient[2] * z;

        attenuation *= attenuation;

        return attenuation * attenuation * dot;
    }

    // endregion

    // region Hashing

    /// Определяет индекс градиента вершины симплекса.
    /// @param seed Зерно генерации.
    /// @param x Координата вершины по оси X.
    /// @param y Координата вершины по оси Y.
    /// @param z Координата вершины по оси Z.
    /// @return Индекс градиента в массиве градиентов.
    private static int gradientIndex(int seed, long x, long y, long z)
    {
        var value = (long) seed * _primeSeed;

        value ^= hash(x * _primeX);
        value ^= hash(y * _primeY);
        value ^= hash(z * _primeZ);

        return (int) Long.remainderUnsigned(
                hash(value), _gradients.length);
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

    /// Преобразует исходное значение шума в диапазон [0, 1].
    /// @param value Исходное значение шума.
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