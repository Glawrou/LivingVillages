package dev.livingvillages.math.noise;

import dev.livingvillages.math.vector.*;

/// Детерминированный генератор хребтового шума.
/// Формирует выраженные гребни посредством преобразования симплексного шума.
/// Использует несколько октав с различными частотами и амплитудами.
/// Поддерживает двумерное и трёхмерное пространство.
/// Тип результата соответствует типу компонентов вектора.
/// Не хранит изменяемое состояние.
@SuppressWarnings({"unused", "SpellCheckingInspection"})
public final class RidgedNoise implements Noise
{
    /// Общий экземпляр генератора хребтового шума.
    public static final RidgedNoise INSTANCE = new RidgedNoise();

    private static final int _octaves = 4;
    private static final double _lacunarity = 2.0;
    private static final double _persistence = 0.5;
    private static final double _sharpness = 2.0;
    private static final double _gain = 2.0;
    private static final int _seedStep = 0x9E3779B9;

    /// Запрещает создание дополнительных экземпляров генератора.
    private RidgedNoise()
    {
    }

    // region Vector2

    /// Вычисляет двумерный хребтовый шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа byte.
    @Override
    public byte getPoint(int seed, Vector2Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет двумерный хребтовый шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа short.
    @Override
    public short getPoint(int seed, Vector2Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет двумерный хребтовый шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа int.
    @Override
    public int getPoint(int seed, Vector2Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет двумерный хребтовый шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа float.
    @Override
    public float getPoint(int seed, Vector2Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет двумерный хребтовый шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа double.
    @Override
    public double getPoint(int seed, Vector2Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Vector3

    /// Вычисляет трёхмерный хребтовый шум типа byte.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа byte.
    @Override
    public byte getPoint(int seed, Vector3Byte position, double factor, double scale, Vector2Byte clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toByte(value, factor, clamp);
    }

    /// Вычисляет трёхмерный хребтовый шум типа short.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа short.
    @Override
    public short getPoint(int seed, Vector3Short position, double factor, double scale, Vector2Short clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toShort(value, factor, clamp);
    }

    /// Вычисляет трёхмерный хребтовый шум типа int.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа int.
    @Override
    public int getPoint(int seed, Vector3Int position, double factor, double scale, Vector2Int clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toInt(value, factor, clamp);
    }

    /// Вычисляет трёхмерный хребтовый шум типа float.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа float.
    @Override
    public float getPoint(int seed, Vector3Float position, double factor, double scale, Vector2Float clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toFloat(value, factor, clamp);
    }

    /// Вычисляет трёхмерный хребтовый шум типа double.
    /// @param seed Зерно генерации.
    /// @param position Координаты точки.
    /// @param factor Множитель значения шума.
    /// @param scale Множитель пространственных координат.
    /// @param clamp Диапазон результата или ZERO без ограничения.
    /// @return Значение хребтового шума типа double.
    @Override
    public double getPoint(int seed, Vector3Double position, double factor, double scale, Vector2Double clamp)
    {
        var value = sample(seed, position.x() * scale, position.y() * scale, position.z() * scale);

        return toDouble(value, factor, clamp);
    }

    // endregion

    // region Sampling

    /// Вычисляет нормализованный двумерный хребтовый шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y)
    {
        var position = new Vector2Double(x, y);

        var result = 0.0;
        var frequency = 1.0;
        var amplitude = 1.0;
        var totalAmplitude = 0.0;
        var weight = 1.0;

        for (var octave = 0; octave < _octaves; octave++)
        {
            var octaveSeed = seed + octave * _seedStep;

            var value = SimplexNoise.INSTANCE.getPoint(
                    octaveSeed,
                    position,
                    1.0,
                    frequency);

            var signal = ridge(value) * weight;

            result += signal * amplitude;
            totalAmplitude += amplitude;

            weight = Math.clamp(signal * _gain, 0.0, 1.0);

            frequency *= _lacunarity;
            amplitude *= _persistence;
        }

        return Math.clamp(result / totalAmplitude, 0.0, 1.0);
    }

    /// Вычисляет нормализованный трёхмерный хребтовый шум.
    /// @param seed Зерно генерации.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение шума в диапазоне [0, 1].
    private static double sample(int seed, double x, double y, double z)
    {
        var position = new Vector3Double(x, y, z);

        var result = 0.0;
        var frequency = 1.0;
        var amplitude = 1.0;
        var totalAmplitude = 0.0;
        var weight = 1.0;

        for (var octave = 0; octave < _octaves; octave++)
        {
            var octaveSeed = seed + octave * _seedStep;

            var value = SimplexNoise.INSTANCE.getPoint(
                    octaveSeed,
                    position,
                    1.0,
                    frequency);

            var signal = ridge(value) * weight;

            result += signal * amplitude;
            totalAmplitude += amplitude;

            weight = Math.clamp(signal * _gain, 0.0, 1.0);

            frequency *= _lacunarity;
            amplitude *= _persistence;
        }

        return Math.clamp(result / totalAmplitude, 0.0, 1.0);
    }

    // endregion

    // region Ridge

    /// Преобразует нормализованный шум в хребтовый сигнал.
    /// @param value Исходное значение шума в диапазоне [0, 1].
    /// @return Значение хребтового сигнала в диапазоне [0, 1].
    private static double ridge(double value)
    {
        var signedValue = value * 2.0 - 1.0;
        var result = 1.0 - Math.abs(signedValue);

        result = Math.clamp(result, 0.0, 1.0);

        return StrictMath.pow(result, _sharpness);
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