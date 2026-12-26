package dev.livingvillages.math.vector;

/// Трёхмерный вектор с вещественными одинарной точности компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
/// @param z Компонент по оси Z.
public record Vector3Float(float x, float y, float z) implements Vector3<Vector3Float, Vector2Float>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector3Float ZERO = new Vector3Float(0f, 0f, 0f);
    /// Вектор с единичными компонентами.
    public static final Vector3Float ONE = new Vector3Float(1f, 1f, 1f);

    /// Единичный вектор вдоль оси X.
    public static final Vector3Float UNIT_X = new Vector3Float(1f, 0f, 0f);
    /// Единичный вектор вдоль оси Y.
    public static final Vector3Float UNIT_Y = new Vector3Float(0f, 1f, 0f);
    /// Единичный вектор вдоль оси Z.
    public static final Vector3Float UNIT_Z = new Vector3Float(0f, 0f, 1f);

    private static final double _faceDiagonalFactor = Math.sqrt(2.0) - 1.0;
    private static final double _spaceDiagonalFactor = Math.sqrt(3.0) - Math.sqrt(2.0);

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector3Float()
    {
        this(0f, 0f, 0f);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector3Float add(Vector3Float other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector3Float add(Vector3Float v1, Vector3Float v2)
    {
        return new Vector3Float(
                v1.x + v2.x,
                v1.y + v2.y,
                v1.z + v2.z
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector3Float sum(Vector3Float... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = (double)vectors[0].x;
        var y = (double)vectors[0].y;
        var z = (double)vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
            z += vector.z;
        }

        return new Vector3Float(
                (float)x,
                (float)y,
                (float)z
        );
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector3Float subtract(Vector3Float other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector3Float subtract(Vector3Float v1, Vector3Float v2)
    {
        return new Vector3Float(
                v1.x - v2.x,
                v1.y - v2.y,
                v1.z - v2.z
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector3Float difference(Vector3Float... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = (double)vectors[0].x;
        var y = (double)vectors[0].y;
        var z = (double)vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
            z -= vector.z;
        }

        return new Vector3Float(
                (float)x,
                (float)y,
                (float)z
        );
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector3Float multiply(float factor)
    {
        return new Vector3Float(
                x * factor,
                y * factor,
                z * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector3Float multiply(Vector3Float other)
    {
        return new Vector3Float(
                x * other.x,
                y * other.y,
                z * other.z
        );
    }

    /// Делит каждый компонент вектора на скаляр.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    public Vector3Float divide(float divisor)
    {
        return new Vector3Float(
                x / divisor,
                y / divisor,
                z / divisor
        );
    }

    /// Выполняет покомпонентное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    @Override
    public Vector3Float divide(Vector3Float other)
    {
        return new Vector3Float(
                x / other.x,
                y / other.y,
                z / other.z
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// @return Новый вектор, направленный противоположно текущему.
    @Override
    public Vector3Float negate()
    {
        return new Vector3Float(-x, -y, -z);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    @Override
    public Vector3Float abs()
    {
        return new Vector3Float(
                Math.abs(x),
                Math.abs(y),
                Math.abs(z)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1 для конечных значений.
    @Override
    public Vector3Float sign()
    {
        return new Vector3Float(
                Math.signum(x),
                Math.signum(y),
                Math.signum(z)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector3Float min(Vector3Float other)
    {
        return new Vector3Float(
                Math.min(x, other.x),
                Math.min(y, other.y),
                Math.min(z, other.z)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector3Float max(Vector3Float other)
    {
        return new Vector3Float(
                Math.max(x, other.x),
                Math.max(y, other.y),
                Math.max(z, other.z)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public float minComponent()
    {
        return Math.min(Math.min(x, y), z);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public float maxComponent()
    {
        return Math.max(Math.max(x, y), z);
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector3Float clamp(float min, float max)
    {
        return new Vector3Float(
                Math.clamp(x, min, max),
                Math.clamp(y, min, max),
                Math.clamp(z, min, max)
        );
    }

    /// Ограничивает значение каждого компонента независимым диапазоном.
    /// @param min Вектор минимальных допустимых значений.
    /// @param max Вектор максимальных допустимых значений.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы одного из диапазонов некорректны.
    @Override
    public Vector3Float clamp(Vector3Float min, Vector3Float max)
    {
        return new Vector3Float(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y),
                Math.clamp(z, min.z, max.z)
        );
    }

    /// Округляет каждый компонент в сторону отрицательной бесконечности.
    /// @return Новый вектор с округлёнными вниз компонентами.
    public Vector3Float floor()
    {
        return new Vector3Float(
                (float)Math.floor(x),
                (float)Math.floor(y),
                (float)Math.floor(z)
        );
    }

    /// Округляет каждый компонент в сторону положительной бесконечности.
    /// @return Новый вектор с округлёнными вверх компонентами.
    public Vector3Float ceil()
    {
        return new Vector3Float(
                (float)Math.ceil(x),
                (float)Math.ceil(y),
                (float)Math.ceil(z)
        );
    }

    /// Округляет каждый компонент до ближайшего целого числа.
    /// При равном расстоянии до двух целых чисел выбирается чётное.
    /// @return Новый вектор с округлёнными компонентами.
    public Vector3Float round()
    {
        return new Vector3Float(
                (float)Math.rint(x),
                (float)Math.rint(y),
                (float)Math.rint(z)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора с двойной точностью.
    /// @return Квадрат длины вектора.
    private double lengthSquaredDouble()
    {
        return (double)x * x
                + (double)y * y
                + (double)z * z;
    }

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public float lengthSquared()
    {
        return (float)lengthSquaredDouble();
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public float length()
    {
        return (float)Math.sqrt(lengthSquaredDouble());
    }

    /// Преобразует конечный ненулевой вектор в единичный с сохранением направления.
    /// @return Нормализованный вектор или ZERO, если исходный вектор нулевой.
    public Vector3Float normalize()
    {
        var lengthSquared = lengthSquaredDouble();

        if (lengthSquared == 0.0)
        {
            return ZERO;
        }

        var inverseLength = 1.0 / Math.sqrt(lengthSquared);

        return new Vector3Float(
                (float)(x * inverseLength),
                (float)(y * inverseLength),
                (float)(z * inverseLength)
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между двумя векторами с двойной точностью.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    private static double distanceSquaredDouble(Vector3Float v1, Vector3Float v2)
    {
        var dx = (double)v1.x - v2.x;
        var dy = (double)v1.y - v2.y;
        var dz = (double)v1.z - v2.z;

        return dx * dx + dy * dy + dz * dz;
    }

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public float distanceSquared(Vector3Float other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static float distanceSquared(Vector3Float v1, Vector3Float v2)
    {
        return (float)distanceSquaredDouble(v1, v2);
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public float distance(Vector3Float other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static float distance(Vector3Float v1, Vector3Float v2)
    {
        return (float)Math.sqrt(distanceSquaredDouble(v1, v2));
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public float manhattanDistance(Vector3Float other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static float manhattanDistance(Vector3Float v1, Vector3Float v2)
    {
        return (float)(
                Math.abs((double)v1.x - v2.x)
                        + Math.abs((double)v1.y - v2.y)
                        + Math.abs((double)v1.z - v2.z)
        );
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public float chebyshevDistance(Vector3Float other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static float chebyshevDistance(Vector3Float v1, Vector3Float v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);
        var dz = Math.abs(v1.z - v2.z);

        return Math.max(Math.max(dx, dy), dz);
    }

    /// Вычисляет диагональное расстояние в трёхмерной сетке.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Диагональное расстояние с учётом длины пространственных шагов.
    public float diagonalDistance(Vector3Float other)
    {
        return diagonalDistance(this, other);
    }

    /// Вычисляет диагональное расстояние между двумя векторами.
    /// Стоимость шагов по одной, двум и трём осям равна 1, sqrt(2) и sqrt(3).
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Диагональное расстояние в трёхмерной сетке.
    public static float diagonalDistance(Vector3Float v1, Vector3Float v2)
    {
        var dx = Math.abs((double)v1.x - v2.x);
        var dy = Math.abs((double)v1.y - v2.y);
        var dz = Math.abs((double)v1.z - v2.z);

        var minXY = Math.min(dx, dy);
        var maxXY = Math.max(dx, dy);

        var min = Math.min(minXY, dz);
        var max = Math.max(maxXY, dz);
        var mid = Math.max(minXY, Math.min(maxXY, dz));

        return (float)(
                max
                        + mid * _faceDiagonalFactor
                        + min * _spaceDiagonalFactor
        );
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение двух векторов с двойной точностью.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Скалярное произведение векторов.
    private static double dotDouble(Vector3Float v1, Vector3Float v2)
    {
        return (double)v1.x * v2.x
                + (double)v1.y * v2.y
                + (double)v1.z * v2.z;
    }

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public float dot(Vector3Float other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static float dot(Vector3Float v1, Vector3Float v2)
    {
        return (float)dotDouble(v1, v2);
    }

    /// Вычисляет векторное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Вектор, перпендикулярный обоим исходным векторам.
    public Vector3Float cross(Vector3Float other)
    {
        return cross(this, other);
    }

    /// Вычисляет векторное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Вектор, направление которого определяется правилом правой руки.
    public static Vector3Float cross(Vector3Float v1, Vector3Float v2)
    {
        return new Vector3Float(
                (float)((double)v1.y * v2.z - (double)v1.z * v2.y),
                (float)((double)v1.z * v2.x - (double)v1.x * v2.z),
                (float)((double)v1.x * v2.y - (double)v1.y * v2.x)
        );
    }

    /// Вычисляет смешанное произведение трёх векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @param v3 Третий вектор.
    /// @return Знаковый объём параллелепипеда, образованного тремя векторами.
    public static float tripleProduct(
            Vector3Float v1,
            Vector3Float v2,
            Vector3Float v3)
    {
        var cx = (double)v2.y * v3.z - (double)v2.z * v3.y;
        var cy = (double)v2.z * v3.x - (double)v2.x * v3.z;
        var cz = (double)v2.x * v3.y - (double)v2.y * v3.x;

        return (float)(
                v1.x * cx
                        + v1.y * cy
                        + v1.z * cz
        );
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector3Float project(Vector3Float other)
    {
        var denominator = other.lengthSquaredDouble();

        if (denominator == 0.0)
        {
            return ZERO;
        }

        var factor = dotDouble(this, other) / denominator;

        return new Vector3Float(
                (float)(other.x * factor),
                (float)(other.y * factor),
                (float)(other.z * factor)
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector3Float reject(Vector3Float other)
    {
        var denominator = other.lengthSquaredDouble();

        if (denominator == 0.0)
        {
            return this;
        }

        return reject(other, denominator);
    }

    private Vector3Float reject(Vector3Float other, double denominator)
    {
        var factor = dotDouble(this, other) / denominator;

        return new Vector3Float(
                (float)Math.fma(-other.x, factor, x),
                (float)Math.fma(-other.y, factor, y),
                (float)Math.fma(-other.z, factor, z)
        );
    }

    /// Проецирует текущий вектор на плоскость, проходящую через начало координат.
    /// @param normal Ненулевой конечный вектор нормали плоскости.
    /// @return Вектор, лежащий в заданной плоскости.
    /// @throws IllegalArgumentException Если нормаль нулевая или не является конечной.
    public Vector3Float projectOnPlane(Vector3Float normal)
    {
        var denominator = normal.lengthSquaredDouble();

        if (denominator == 0.0 || !Double.isFinite(denominator))
        {
            throw new IllegalArgumentException("Invalid plane normal");
        }

        return reject(normal, denominator);
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой конечный вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль нулевая или не является конечной.
    public Vector3Float reflect(Vector3Float normal)
    {
        var denominator = normal.lengthSquaredDouble();

        if (denominator == 0.0 || !Double.isFinite(denominator))
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var factor = 2.0 * dotDouble(this, normal) / denominator;

        return new Vector3Float(
                (float)Math.fma(-normal.x, factor, x),
                (float)Math.fma(-normal.y, factor, y),
                (float)Math.fma(-normal.z, factor, z)
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор вокруг оси X по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Float rotateX(float radians)
    {
        if (radians == 0f)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Float(
                x,
                (float)(y * cos - z * sin),
                (float)(y * sin + z * cos)
        );
    }

    /// Поворачивает вектор вокруг оси Y по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Float rotateY(float radians)
    {
        if (radians == 0f)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Float(
                (float)(x * cos + z * sin),
                y,
                (float)(-x * sin + z * cos)
        );
    }

    /// Поворачивает вектор вокруг оси Z по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Float rotateZ(float radians)
    {
        if (radians == 0f)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Float(
                (float)(x * cos - y * sin),
                (float)(x * sin + y * cos),
                z
        );
    }

    /// Поворачивает вектор вокруг произвольной оси по формуле Родрига.
    /// @param axis Ненулевой конечный вектор оси вращения.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    /// @throws IllegalArgumentException Если ось нулевая или не является конечной.
    public Vector3Float rotate(Vector3Float axis, float radians)
    {
        var lengthSquared = axis.lengthSquaredDouble();

        if (lengthSquared == 0.0 || !Double.isFinite(lengthSquared))
        {
            throw new IllegalArgumentException("Invalid rotation axis");
        }

        if (radians == 0f)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        var crossFactor = sin / Math.sqrt(lengthSquared);
        var dotFactor = dotDouble(this, axis) * (1.0 - cos) / lengthSquared;

        var cx = (double)axis.y * z - (double)axis.z * y;
        var cy = (double)axis.z * x - (double)axis.x * z;
        var cz = (double)axis.x * y - (double)axis.y * x;

        return new Vector3Float(
                (float)(x * cos + cx * crossFactor + axis.x * dotFactor),
                (float)(y * cos + cy * crossFactor + axis.y * dotFactor),
                (float)(z * cos + cz * crossFactor + axis.z * dotFactor)
        );
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN, если один из векторов нулевой или неконечный.
    public float angle(Vector3Float other)
    {
        if (isZero() || other.isZero()
                || !isFinite() || !other.isFinite())
        {
            return Float.NaN;
        }

        var cx = (double)y * other.z - (double)z * other.y;
        var cy = (double)z * other.x - (double)x * other.z;
        var cz = (double)x * other.y - (double)y * other.x;

        var crossLength = Math.sqrt(
                cx * cx + cy * cy + cz * cz
        );

        return (float)Math.atan2(
                crossLength,
                dotDouble(this, other)
        );
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public Vector3Float lerp(Vector3Float other, float t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public static Vector3Float lerp(Vector3Float v1, Vector3Float v2, float t)
    {
        if (t == 0f)
        {
            return v1;
        }

        if (t == 1f)
        {
            return v2;
        }

        return new Vector3Float(
                (float)Math.fma((double)v2.x - v1.x, t, v1.x),
                (float)Math.fma((double)v2.y - v1.y, t, v1.y),
                (float)Math.fma((double)v2.z - v1.z, t, v1.z)
        );
    }

    // ==================== Conversion ====================

    /// Преобразует вектор с одинарной точностью в вектор с двойной точностью.
    /// @return Новый вектор с компонентами типа double.
    public Vector3Double toVector3Double()
    {
        return new Vector3Double(x, y, z);
    }

    /// Преобразует вектор в целочисленный путём отбрасывания дробной части.
    /// @return Новый целочисленный вектор.
    public Vector3Int toVector3Int()
    {
        return new Vector3Int(
                (int)x,
                (int)y,
                (int)z
        );
    }

    /// Преобразует трёхмерный вектор в двумерный путём проекции на плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    public Vector2Float toVector2Float()
    {
        return toXZ();
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XY.
    /// @return Новый двумерный вектор, содержащий компоненты X и Y.
    @Override
    public Vector2Float toXY()
    {
        return new Vector2Float(x, y);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    @Override
    public Vector2Float toXZ()
    {
        return new Vector2Float(x, z);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость YZ.
    /// @return Новый двумерный вектор, содержащий компоненты Y и Z.
    @Override
    public Vector2Float toYZ()
    {
        return new Vector2Float(y, z);
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return x == 0f && y == 0f && z == 0f;
    }

    /// Проверяет, являются ли все компоненты вектора конечными числами.
    /// @return true, если компоненты не содержат NaN или бесконечность, иначе false.
    public boolean isFinite()
    {
        return Float.isFinite(x)
                && Float.isFinite(y)
                && Float.isFinite(z);
    }

    /// Сравнивает соответствующие компоненты двух векторов с заданной абсолютной погрешностью.
    /// @param other Вектор, с которым необходимо выполнить сравнение.
    /// @param epsilon Максимальная допустимая абсолютная разность компонентов.
    /// @return true, если разность каждой пары компонентов не превышает допустимую погрешность, иначе false.
    /// @throws IllegalArgumentException Если погрешность отрицательная или не является конечным числом.
    public boolean approximatelyEquals(Vector3Float other, float epsilon)
    {
        if (!Float.isFinite(epsilon) || epsilon < 0f)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }

        return Math.abs((double)x - other.x) <= epsilon
                && Math.abs((double)y - other.y) <= epsilon
                && Math.abs((double)z - other.z) <= epsilon;
    }
}
