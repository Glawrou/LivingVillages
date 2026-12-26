package dev.livingvillages.math.vector;

/// Трёхмерный вектор с вещественными двойной точности компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
/// @param z Компонент по оси Z.
public record Vector3Double(double x, double y, double z) implements Vector3<Vector3Double, Vector2Double>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector3Double ZERO = new Vector3Double(0, 0, 0);
    /// Вектор с единичными компонентами.
    public static final Vector3Double ONE = new Vector3Double(1, 1, 1);

    /// Единичный вектор вдоль оси X.
    public static final Vector3Double UNIT_X = new Vector3Double(1, 0, 0);
    /// Единичный вектор вдоль оси Y.
    public static final Vector3Double UNIT_Y = new Vector3Double(0, 1, 0);
    /// Единичный вектор вдоль оси Z.
    public static final Vector3Double UNIT_Z = new Vector3Double(0, 0, 1);

    private static final double _faceDiagonalFactor = Math.sqrt(2.0) - 1.0;
    private static final double _spaceDiagonalFactor = Math.sqrt(3.0) - Math.sqrt(2.0);

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector3Double()
    {
        this(0.0, 0.0, 0.0);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector3Double add(Vector3Double other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector3Double add(Vector3Double v1, Vector3Double v2)
    {
        return new Vector3Double(
                v1.x + v2.x,
                v1.y + v2.y,
                v1.z + v2.z
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector3Double sum(Vector3Double... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = vectors[0].x;
        var y = vectors[0].y;
        var z = vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
            z += vector.z;
        }

        return new Vector3Double(x, y, z);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector3Double subtract(Vector3Double other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector3Double subtract(Vector3Double v1, Vector3Double v2)
    {
        return new Vector3Double(
                v1.x - v2.x,
                v1.y - v2.y,
                v1.z - v2.z
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector3Double difference(Vector3Double... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = vectors[0].x;
        var y = vectors[0].y;
        var z = vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
            z -= vector.z;
        }

        return new Vector3Double(x, y, z);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector3Double multiply(double factor)
    {
        return new Vector3Double(
                x * factor,
                y * factor,
                z * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector3Double multiply(Vector3Double other)
    {
        return new Vector3Double(
                x * other.x,
                y * other.y,
                z * other.z
        );
    }

    /// Делит каждый компонент вектора на скаляр.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    public Vector3Double divide(double divisor)
    {
        return new Vector3Double(
                x / divisor,
                y / divisor,
                z / divisor
        );
    }

    /// Выполняет покомпонентное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    @Override
    public Vector3Double divide(Vector3Double other)
    {
        return new Vector3Double(
                x / other.x,
                y / other.y,
                z / other.z
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// @return Новый вектор, направленный противоположно текущему.
    @Override
    public Vector3Double negate()
    {
        return new Vector3Double(-x, -y, -z);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    @Override
    public Vector3Double abs()
    {
        return new Vector3Double(
                Math.abs(x),
                Math.abs(y),
                Math.abs(z)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1 для конечных значений.
    @Override
    public Vector3Double sign()
    {
        return new Vector3Double(
                Math.signum(x),
                Math.signum(y),
                Math.signum(z)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector3Double min(Vector3Double other)
    {
        return new Vector3Double(
                Math.min(x, other.x),
                Math.min(y, other.y),
                Math.min(z, other.z)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector3Double max(Vector3Double other)
    {
        return new Vector3Double(
                Math.max(x, other.x),
                Math.max(y, other.y),
                Math.max(z, other.z)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public double minComponent()
    {
        return Math.min(Math.min(x, y), z);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public double maxComponent()
    {
        return Math.max(Math.max(x, y), z);
    }

    /// Получает максимальное абсолютное значение среди компонентов вектора.
    /// @return Максимальное абсолютное значение компонента.
    private double maxAbsComponent()
    {
        return Math.max(
                Math.max(Math.abs(x), Math.abs(y)),
                Math.abs(z)
        );
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector3Double clamp(double min, double max)
    {
        return new Vector3Double(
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
    public Vector3Double clamp(Vector3Double min, Vector3Double max)
    {
        return new Vector3Double(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y),
                Math.clamp(z, min.z, max.z)
        );
    }

    /// Округляет каждый компонент в сторону отрицательной бесконечности.
    /// @return Новый вектор с округлёнными вниз компонентами.
    public Vector3Double floor()
    {
        return new Vector3Double(
                Math.floor(x),
                Math.floor(y),
                Math.floor(z)
        );
    }

    /// Округляет каждый компонент в сторону положительной бесконечности.
    /// @return Новый вектор с округлёнными вверх компонентами.
    public Vector3Double ceil()
    {
        return new Vector3Double(
                Math.ceil(x),
                Math.ceil(y),
                Math.ceil(z)
        );
    }

    /// Округляет каждый компонент до ближайшего целого числа.
    /// При равном расстоянии до двух целых чисел выбирается чётное.
    /// @return Новый вектор с округлёнными компонентами.
    public Vector3Double round()
    {
        return new Vector3Double(
                Math.rint(x),
                Math.rint(y),
                Math.rint(z)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public double lengthSquared()
    {
        return x * x + y * y + z * z;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public double length()
    {
        return hypot(x, y, z);
    }

    /// Вычисляет евклидову длину трёх компонентов.
    private static double hypot(double x, double y, double z)
    {
        var squared = x * x + y * y + z * z;

        if (squared >= Double.MIN_NORMAL && Double.isFinite(squared))
        {
            return Math.sqrt(squared);
        }

        var scale = Math.max(
                Math.max(Math.abs(x), Math.abs(y)),
                Math.abs(z)
        );

        if (scale == 0.0)
        {
            return 0.0;
        }

        if (!Double.isFinite(scale))
        {
            return Math.hypot(Math.hypot(x, y), z);
        }

        var nx = x / scale;
        var ny = y / scale;
        var nz = z / scale;

        return scale * Math.sqrt(nx * nx + ny * ny + nz * nz);
    }

    /// Преобразует конечный ненулевой вектор в единичный с сохранением направления.
    /// @return Нормализованный вектор или ZERO, если исходный вектор нулевой.
    public Vector3Double normalize()
    {
        var scale = maxAbsComponent();

        if (scale == 0.0)
        {
            return ZERO;
        }

        var nx = x / scale;
        var ny = y / scale;
        var nz = z / scale;

        var inverseLength = 1.0 / Math.sqrt(
                nx * nx + ny * ny + nz * nz
        );

        return new Vector3Double(
                nx * inverseLength,
                ny * inverseLength,
                nz * inverseLength
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public double distanceSquared(Vector3Double other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static double distanceSquared(Vector3Double v1, Vector3Double v2)
    {
        var dx = v1.x - v2.x;
        var dy = v1.y - v2.y;
        var dz = v1.z - v2.z;

        return dx * dx + dy * dy + dz * dz;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public double distance(Vector3Double other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static double distance(Vector3Double v1, Vector3Double v2)
    {
        return hypot(
                v1.x - v2.x,
                v1.y - v2.y,
                v1.z - v2.z
        );
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public double manhattanDistance(Vector3Double other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static double manhattanDistance(Vector3Double v1, Vector3Double v2)
    {
        return Math.abs(v1.x - v2.x)
                + Math.abs(v1.y - v2.y)
                + Math.abs(v1.z - v2.z);
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public double chebyshevDistance(Vector3Double other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static double chebyshevDistance(Vector3Double v1, Vector3Double v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);
        var dz = Math.abs(v1.z - v2.z);

        return Math.max(Math.max(dx, dy), dz);
    }

    /// Вычисляет диагональное расстояние в трёхмерной сетке.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Диагональное расстояние с учётом длины пространственных шагов.
    public double diagonalDistance(Vector3Double other)
    {
        return diagonalDistance(this, other);
    }

    /// Вычисляет диагональное расстояние между двумя векторами.
    /// Стоимость шагов по одной, двум и трём осям равна 1, sqrt(2) и sqrt(3).
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Диагональное расстояние в трёхмерной сетке.
    public static double diagonalDistance(Vector3Double v1, Vector3Double v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);
        var dz = Math.abs(v1.z - v2.z);

        var minXY = Math.min(dx, dy);
        var maxXY = Math.max(dx, dy);

        var min = Math.min(minXY, dz);
        var max = Math.max(maxXY, dz);
        var mid = Math.max(minXY, Math.min(maxXY, dz));

        return max
                + mid * _faceDiagonalFactor
                + min * _spaceDiagonalFactor;
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public double dot(Vector3Double other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static double dot(Vector3Double v1, Vector3Double v2)
    {
        return v1.x * v2.x
                + v1.y * v2.y
                + v1.z * v2.z;
    }

    /// Вычисляет векторное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Вектор, перпендикулярный обоим исходным векторам.
    public Vector3Double cross(Vector3Double other)
    {
        return cross(this, other);
    }

    /// Вычисляет векторное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Вектор, направление которого определяется правилом правой руки.
    public static Vector3Double cross(Vector3Double v1, Vector3Double v2)
    {
        return new Vector3Double(
                v1.y * v2.z - v1.z * v2.y,
                v1.z * v2.x - v1.x * v2.z,
                v1.x * v2.y - v1.y * v2.x
        );
    }

    /// Вычисляет смешанное произведение трёх векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @param v3 Третий вектор.
    /// @return Знаковый объём параллелепипеда, образованного тремя векторами.
    public static double tripleProduct(
            Vector3Double v1,
            Vector3Double v2,
            Vector3Double v3)
    {
        return v1.x * (v2.y * v3.z - v2.z * v3.y)
                + v1.y * (v2.z * v3.x - v2.x * v3.z)
                + v1.z * (v2.x * v3.y - v2.y * v3.x);
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector3Double project(Vector3Double other)
    {
        var scale = other.maxAbsComponent();

        if (scale == 0.0)
        {
            return ZERO;
        }

        var nx = other.x / scale;
        var ny = other.y / scale;
        var nz = other.z / scale;

        var denominator = nx * nx + ny * ny + nz * nz;

        var factor = x * (nx / denominator)
                + y * (ny / denominator)
                + z * (nz / denominator);

        return new Vector3Double(
                nx * factor,
                ny * factor,
                nz * factor
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector3Double reject(Vector3Double other)
    {
        var scale = other.maxAbsComponent();

        if (scale == 0.0)
        {
            return this;
        }

        return reject(other, scale);
    }

    private Vector3Double reject(Vector3Double other, double scale)
    {
        var nx = other.x / scale;
        var ny = other.y / scale;
        var nz = other.z / scale;

        var denominator = nx * nx + ny * ny + nz * nz;

        var factor = x * (nx / denominator)
                + y * (ny / denominator)
                + z * (nz / denominator);

        return new Vector3Double(
                Math.fma(-nx, factor, x),
                Math.fma(-ny, factor, y),
                Math.fma(-nz, factor, z)
        );
    }

    /// Проецирует текущий вектор на плоскость, проходящую через начало координат.
    /// @param normal Ненулевой конечный вектор нормали плоскости.
    /// @return Вектор, лежащий в заданной плоскости.
    /// @throws IllegalArgumentException Если нормаль нулевая или не является конечной.
    public Vector3Double projectOnPlane(Vector3Double normal)
    {
        var scale = normal.maxAbsComponent();

        if (scale == 0.0 || !Double.isFinite(scale))
        {
            throw new IllegalArgumentException("Invalid plane normal");
        }

        return reject(normal, scale);
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой конечный вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль нулевая или не является конечной.
    public Vector3Double reflect(Vector3Double normal)
    {
        var scale = normal.maxAbsComponent();

        if (scale == 0.0 || !Double.isFinite(scale))
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var nx = normal.x / scale;
        var ny = normal.y / scale;
        var nz = normal.z / scale;

        var denominator = nx * nx + ny * ny + nz * nz;

        var factor = x * (nx / denominator)
                + y * (ny / denominator)
                + z * (nz / denominator);

        return new Vector3Double(
                Math.fma(-2.0 * nx, factor, x),
                Math.fma(-2.0 * ny, factor, y),
                Math.fma(-2.0 * nz, factor, z)
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор вокруг оси X по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Double rotateX(double radians)
    {
        if (radians == 0.0)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Double(
                x,
                y * cos - z * sin,
                y * sin + z * cos
        );
    }

    /// Поворачивает вектор вокруг оси Y по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Double rotateY(double radians)
    {
        if (radians == 0.0)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Double(
                x * cos + z * sin,
                y,
                -x * sin + z * cos
        );
    }

    /// Поворачивает вектор вокруг оси Z по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector3Double rotateZ(double radians)
    {
        if (radians == 0.0)
        {
            return this;
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Double(
                x * cos - y * sin,
                x * sin + y * cos,
                z
        );
    }

    /// Поворачивает вектор вокруг произвольной оси по формуле Родрига.
    /// @param axis Ненулевой конечный вектор оси вращения.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    /// @throws IllegalArgumentException Если ось нулевая или не является конечной.
    public Vector3Double rotate(Vector3Double axis, double radians)
    {
        var scale = axis.maxAbsComponent();

        if (scale == 0.0 || !Double.isFinite(scale))
        {
            throw new IllegalArgumentException("Invalid rotation axis");
        }

        if (radians == 0.0)
        {
            return this;
        }

        var nx = axis.x / scale;
        var ny = axis.y / scale;
        var nz = axis.z / scale;

        var lengthSquared = nx * nx + ny * ny + nz * nz;

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        var crossFactor = sin / Math.sqrt(lengthSquared);
        var dotFactor = (1.0 - cos) / lengthSquared;

        var factor = x * (nx * dotFactor)
                + y * (ny * dotFactor)
                + z * (nz * dotFactor);

        return new Vector3Double(
                x * cos + (ny * z - nz * y) * crossFactor + nx * factor,
                y * cos + (nz * x - nx * z) * crossFactor + ny * factor,
                z * cos + (nx * y - ny * x) * crossFactor + nz * factor
        );
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN, если один из векторов нулевой или неконечный.
    public double angle(Vector3Double other)
    {
        var scaleA = maxAbsComponent();
        var scaleB = other.maxAbsComponent();

        if (scaleA == 0.0 || scaleB == 0.0
                || !Double.isFinite(scaleA)
                || !Double.isFinite(scaleB))
        {
            return Double.NaN;
        }

        var ax = x / scaleA;
        var ay = y / scaleA;
        var az = z / scaleA;

        var bx = other.x / scaleB;
        var by = other.y / scaleB;
        var bz = other.z / scaleB;

        var cx = ay * bz - az * by;
        var cy = az * bx - ax * bz;
        var cz = ax * by - ay * bx;

        var crossLength = hypot(cx, cy, cz);
        var dot = ax * bx + ay * by + az * bz;

        return Math.atan2(crossLength, dot);
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public Vector3Double lerp(Vector3Double other, double t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public static Vector3Double lerp(Vector3Double v1, Vector3Double v2, double t)
    {
        if (t == 0.0)
        {
            return v1;
        }

        if (t == 1.0)
        {
            return v2;
        }

        return new Vector3Double(
                lerpComponent(v1.x, v2.x, t),
                lerpComponent(v1.y, v2.y, t),
                lerpComponent(v1.z, v2.z, t)
        );
    }

    private static double lerpComponent(double start, double end, double t)
    {
        if (start == end && Double.isFinite(t))
        {
            return start;
        }

        var difference = end - start;

        if (Double.isInfinite(difference)
                && Double.isFinite(start)
                && Double.isFinite(end))
        {
            return Math.fma(start, 1.0 - t, end * t);
        }

        return Math.fma(difference, t, start);
    }

    // ==================== Conversion ====================

    /// Преобразует трёхмерный вектор в двумерный путём проекции на плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    public Vector2Double toVector2Double()
    {
        return toXZ();
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XY.
    /// @return Новый двумерный вектор, содержащий компоненты X и Y.
    @Override
    public Vector2Double toXY()
    {
        return new Vector2Double(x, y);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    @Override
    public Vector2Double toXZ()
    {
        return new Vector2Double(x, z);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость YZ.
    /// @return Новый двумерный вектор, содержащий компоненты Y и Z.
    @Override
    public Vector2Double toYZ()
    {
        return new Vector2Double(y, z);
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return x == 0.0 && y == 0.0 && z == 0.0;
    }

    /// Проверяет, являются ли все компоненты вектора конечными числами.
    /// @return true, если компоненты не содержат NaN или бесконечность, иначе false.
    public boolean isFinite()
    {
        return Double.isFinite(x)
                && Double.isFinite(y)
                && Double.isFinite(z);
    }

    /// Сравнивает соответствующие компоненты двух векторов с заданной абсолютной погрешностью.
    /// @param other Вектор, с которым необходимо выполнить сравнение.
    /// @param epsilon Максимальная допустимая абсолютная разность компонентов.
    /// @return true, если разность каждой пары компонентов не превышает допустимую погрешность, иначе false.
    /// @throws IllegalArgumentException Если погрешность отрицательная или не является конечным числом.
    public boolean approximatelyEquals(Vector3Double other, double epsilon)
    {
        if (!Double.isFinite(epsilon) || epsilon < 0.0)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }

        return Math.abs(x - other.x) <= epsilon
                && Math.abs(y - other.y) <= epsilon
                && Math.abs(z - other.z) <= epsilon;
    }
}
