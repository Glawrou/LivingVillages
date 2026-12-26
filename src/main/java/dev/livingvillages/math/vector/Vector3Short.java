package dev.livingvillages.math.vector;

/// Трёхмерный вектор с короткими целочисленными компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
/// @param z Компонент по оси Z.
public record Vector3Short(short x, short y, short z) implements Vector3<Vector3Short, Vector2Short>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector3Short ZERO = new Vector3Short(0, 0, 0);
    /// Вектор с единичными компонентами.
    public static final Vector3Short ONE = new Vector3Short(1, 1, 1);

    /// Единичный вектор вдоль оси X.
    public static final Vector3Short UNIT_X = new Vector3Short(1, 0, 0);
    /// Единичный вектор вдоль оси Y.
    public static final Vector3Short UNIT_Y = new Vector3Short(0, 1, 0);
    /// Единичный вектор вдоль оси Z.
    public static final Vector3Short UNIT_Z = new Vector3Short(0, 0, 1);

    private static final double _faceDiagonalFactor = Math.sqrt(2.0) - 1.0;
    private static final double _spaceDiagonalFactor = Math.sqrt(3.0) - Math.sqrt(2.0);

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector3Short()
    {
        this((short)0, (short)0, (short)0);
    }

    /// Создаёт вектор из целочисленных компонентов.
    /// Значения за пределами диапазона short циклически переполняются.
    /// @param x Значение компонента X.
    /// @param y Значение компонента Y.
    /// @param z Значение компонента Z.
    public Vector3Short(int x, int y, int z)
    {
        this((short)x, (short)y, (short)z);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector3Short add(Vector3Short other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector3Short add(Vector3Short v1, Vector3Short v2)
    {
        return new Vector3Short(
                v1.x + v2.x,
                v1.y + v2.y,
                v1.z + v2.z
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector3Short sum(Vector3Short... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = (int)vectors[0].x;
        var y = (int)vectors[0].y;
        var z = (int)vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
            z += vector.z;
        }

        return new Vector3Short(x, y, z);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector3Short subtract(Vector3Short other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector3Short subtract(Vector3Short v1, Vector3Short v2)
    {
        return new Vector3Short(
                v1.x - v2.x,
                v1.y - v2.y,
                v1.z - v2.z
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector3Short difference(Vector3Short... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        if (vectors.length == 1)
        {
            return vectors[0];
        }

        var x = (int)vectors[0].x;
        var y = (int)vectors[0].y;
        var z = (int)vectors[0].z;

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
            z -= vector.z;
        }

        return new Vector3Short(x, y, z);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector3Short multiply(int factor)
    {
        return new Vector3Short(
                x * factor,
                y * factor,
                z * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector3Short multiply(Vector3Short other)
    {
        return new Vector3Short(
                x * other.x,
                y * other.y,
                z * other.z
        );
    }

    /// Делит каждый компонент вектора на скаляр с отбрасыванием дробной части.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector3Short divide(int divisor)
    {
        return new Vector3Short(
                x / divisor,
                y / divisor,
                z / divisor
        );
    }

    /// Выполняет покомпонентное целочисленное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если один из делителей равен нулю.
    @Override
    public Vector3Short divide(Vector3Short other)
    {
        return new Vector3Short(
                x / other.x,
                y / other.y,
                z / other.z
        );
    }

    /// Делит каждый компонент с округлением в сторону отрицательной бесконечности.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector3Short floorDivide(int divisor)
    {
        return new Vector3Short(
                Math.floorDiv(x, divisor),
                Math.floorDiv(y, divisor),
                Math.floorDiv(z, divisor)
        );
    }

    /// Вычисляет остаток от деления каждого компонента.
    /// @param divisor Делитель.
    /// @return Новый вектор с остатками от деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector3Short remainder(int divisor)
    {
        return new Vector3Short(
                x % divisor,
                y % divisor,
                z % divisor
        );
    }

    /// Вычисляет остаток от деления относительно положительного делителя.
    /// @param divisor Положительный делитель от 1 до 32768.
    /// @return Новый вектор с компонентами от 0 до divisor - 1.
    /// @throws IllegalArgumentException Если делитель выходит за допустимый диапазон.
    public Vector3Short modulo(int divisor)
    {
        if (divisor <= 0 || divisor > Short.MAX_VALUE + 1)
        {
            throw new IllegalArgumentException("Invalid divisor");
        }

        return new Vector3Short(
                Math.floorMod(x, divisor),
                Math.floorMod(y, divisor),
                Math.floorMod(z, divisor)
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// Значения за пределами диапазона short циклически переполняются.
    /// @return Новый вектор, направленный противоположно текущему.
    @Override
    public Vector3Short negate()
    {
        return new Vector3Short(-x, -y, -z);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    /// @throws ArithmeticException Если компонент равен Short.MIN_VALUE.
    @Override
    public Vector3Short abs()
    {
        if (x == Short.MIN_VALUE
                || y == Short.MIN_VALUE
                || z == Short.MIN_VALUE)
        {
            throw new ArithmeticException("Short overflow");
        }

        return new Vector3Short(
                Math.abs(x),
                Math.abs(y),
                Math.abs(z)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1.
    @Override
    public Vector3Short sign()
    {
        return new Vector3Short(
                Integer.signum(x),
                Integer.signum(y),
                Integer.signum(z)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector3Short min(Vector3Short other)
    {
        return new Vector3Short(
                Math.min(x, other.x),
                Math.min(y, other.y),
                Math.min(z, other.z)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector3Short max(Vector3Short other)
    {
        return new Vector3Short(
                Math.max(x, other.x),
                Math.max(y, other.y),
                Math.max(z, other.z)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public short minComponent()
    {
        return (short)Math.min(Math.min(x, y), z);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public short maxComponent()
    {
        return (short)Math.max(Math.max(x, y), z);
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector3Short clamp(int min, int max)
    {
        if (min < Short.MIN_VALUE || max > Short.MAX_VALUE || min > max)
        {
            throw new IllegalArgumentException("Invalid clamp range");
        }

        return new Vector3Short(
                Math.max(min, Math.min(max, x)),
                Math.max(min, Math.min(max, y)),
                Math.max(min, Math.min(max, z))
        );
    }

    /// Ограничивает значение каждого компонента независимым диапазоном.
    /// @param min Вектор минимальных допустимых значений.
    /// @param max Вектор максимальных допустимых значений.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы одного из диапазонов некорректны.
    @Override
    public Vector3Short clamp(Vector3Short min, Vector3Short max)
    {
        return new Vector3Short(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y),
                Math.clamp(z, min.z, max.z)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public long lengthSquared()
    {
        return (long)(x * x)
                + y * y
                + z * z;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public double length()
    {
        return Math.sqrt(lengthSquared());
    }

    /// Преобразует вектор в единичный с сохранением направления.
    /// @return Нормализованный вещественный вектор или ZERO.
    public Vector3Double normalize()
    {
        var lengthSquared = lengthSquared();

        if (lengthSquared == 0)
        {
            return Vector3Double.ZERO;
        }

        var inverseLength = 1.0 / Math.sqrt(lengthSquared);

        return new Vector3Double(
                x * inverseLength,
                y * inverseLength,
                z * inverseLength
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public long distanceSquared(Vector3Short other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static long distanceSquared(Vector3Short v1, Vector3Short v2)
    {
        var dx = v1.x - v2.x;
        var dy = v1.y - v2.y;
        var dz = v1.z - v2.z;

        return (long)dx * dx
                + (long)dy * dy
                + (long)dz * dz;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public double distance(Vector3Short other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static double distance(Vector3Short v1, Vector3Short v2)
    {
        return Math.sqrt(distanceSquared(v1, v2));
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public int manhattanDistance(Vector3Short other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static int manhattanDistance(Vector3Short v1, Vector3Short v2)
    {
        return Math.abs(v1.x - v2.x)
                + Math.abs(v1.y - v2.y)
                + Math.abs(v1.z - v2.z);
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public int chebyshevDistance(Vector3Short other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static int chebyshevDistance(Vector3Short v1, Vector3Short v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);
        var dz = Math.abs(v1.z - v2.z);

        return Math.max(Math.max(dx, dy), dz);
    }

    /// Вычисляет диагональное расстояние в трёхмерной сетке.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Диагональное расстояние с учётом длины пространственных шагов.
    public double diagonalDistance(Vector3Short other)
    {
        return diagonalDistance(this, other);
    }

    /// Вычисляет диагональное расстояние между двумя векторами.
    /// Стоимость шагов по одной, двум и трём осям равна 1, sqrt(2) и sqrt(3).
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Диагональное расстояние в трёхмерной сетке.
    public static double diagonalDistance(Vector3Short v1, Vector3Short v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);
        var dz = Math.abs(v1.z - v2.z);

        var min = Math.min(Math.min(dx, dy), dz);
        var max = Math.max(Math.max(dx, dy), dz);
        var mid = dx + dy + dz - min - max;

        return max
                + mid * _faceDiagonalFactor
                + min * _spaceDiagonalFactor;
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public long dot(Vector3Short other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static long dot(Vector3Short v1, Vector3Short v2)
    {
        return (long)(v1.x * v2.x)
                + v1.y * v2.y
                + v1.z * v2.z;
    }

    /// Вычисляет векторное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Вектор, перпендикулярный обоим исходным векторам.
    public Vector3Int cross(Vector3Short other)
    {
        return cross(this, other);
    }

    /// Вычисляет векторное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Вектор, направление которого определяется правилом правой руки.
    public static Vector3Int cross(Vector3Short v1, Vector3Short v2)
    {
        return new Vector3Int(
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
    public static long tripleProduct(
            Vector3Short v1,
            Vector3Short v2,
            Vector3Short v3)
    {
        var cx = v2.y * v3.z - v2.z * v3.y;
        var cy = v2.z * v3.x - v2.x * v3.z;
        var cz = v2.x * v3.y - v2.y * v3.x;

        return (long)v1.x * cx
                + (long)v1.y * cy
                + (long)v1.z * cz;
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector3Double project(Vector3Short other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0)
        {
            return Vector3Double.ZERO;
        }

        var factor = (double)dot(other) / denominator;

        return new Vector3Double(
                other.x * factor,
                other.y * factor,
                other.z * factor
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector3Double reject(Vector3Short other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0)
        {
            return toVector3Double();
        }

        return reject(other, denominator);
    }

    private Vector3Double reject(Vector3Short other, long denominator)
    {
        var numerator = dot(other);

        return new Vector3Double(
                (double)(x * denominator - other.x * numerator) / denominator,
                (double)(y * denominator - other.y * numerator) / denominator,
                (double)(z * denominator - other.z * numerator) / denominator
        );
    }

    /// Проецирует текущий вектор на плоскость, проходящую через начало координат.
    /// @param normal Ненулевой вектор нормали плоскости.
    /// @return Вектор, лежащий в заданной плоскости.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector3Double projectOnPlane(Vector3Short normal)
    {
        var denominator = normal.lengthSquared();

        if (denominator == 0)
        {
            throw new IllegalArgumentException("Invalid plane normal");
        }

        return reject(normal, denominator);
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector3Double reflect(Vector3Short normal)
    {
        var denominator = normal.lengthSquared();

        if (denominator == 0)
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var numerator = 2L * dot(normal);

        return new Vector3Double(
                (double)(x * denominator - normal.x * numerator) / denominator,
                (double)(y * denominator - normal.y * numerator) / denominator,
                (double)(z * denominator - normal.z * numerator) / denominator
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов вокруг оси X по правилу правой руки.
    /// Значения за пределами диапазона short циклически переполняются.
    /// @return Новый целочисленный вектор.
    public Vector3Short rotateX90()
    {
        return new Vector3Short(x, -z, y);
    }

    /// Поворачивает вектор на 90 градусов вокруг оси Y по правилу правой руки.
    /// Значения за пределами диапазона short циклически переполняются.
    /// @return Новый целочисленный вектор.
    public Vector3Short rotateY90()
    {
        return new Vector3Short(z, y, -x);
    }

    /// Поворачивает вектор на 90 градусов вокруг оси Z по правилу правой руки.
    /// Значения за пределами диапазона short циклически переполняются.
    /// @return Новый целочисленный вектор.
    public Vector3Short rotateZ90()
    {
        return new Vector3Short(-y, x, z);
    }

    /// Поворачивает вектор вокруг оси X по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вещественный вектор, являющийся результатом поворота.
    public Vector3Double rotateX(double radians)
    {
        if (radians == 0.0)
        {
            return toVector3Double();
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
    /// @return Новый вещественный вектор, являющийся результатом поворота.
    public Vector3Double rotateY(double radians)
    {
        if (radians == 0.0)
        {
            return toVector3Double();
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector3Double(
                x * cos + z * sin,
                y,
                z * cos - x * sin
        );
    }

    /// Поворачивает вектор вокруг оси Z по правилу правой руки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вещественный вектор, являющийся результатом поворота.
    public Vector3Double rotateZ(double radians)
    {
        if (radians == 0.0)
        {
            return toVector3Double();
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
    /// @param axis Ненулевой вектор оси вращения.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вещественный вектор, являющийся результатом поворота.
    /// @throws IllegalArgumentException Если ось является нулевой.
    public Vector3Double rotate(Vector3Short axis, double radians)
    {
        var lengthSquared = axis.lengthSquared();

        if (lengthSquared == 0)
        {
            throw new IllegalArgumentException("Invalid rotation axis");
        }

        if (radians == 0.0)
        {
            return toVector3Double();
        }

        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        var crossFactor = sin / Math.sqrt(lengthSquared);
        var dotFactor = dot(axis) * (1.0 - cos) / lengthSquared;

        var cx = axis.y * z - axis.z * y;
        var cy = axis.z * x - axis.x * z;
        var cz = axis.x * y - axis.y * x;

        return new Vector3Double(
                x * cos + cx * crossFactor + axis.x * dotFactor,
                y * cos + cy * crossFactor + axis.y * dotFactor,
                z * cos + cz * crossFactor + axis.z * dotFactor
        );
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN, если один из векторов нулевой.
    public double angle(Vector3Short other)
    {
        if (isZero() || other.isZero())
        {
            return Double.NaN;
        }

        var cx = y * other.z - z * other.y;
        var cy = z * other.x - x * other.z;
        var cz = x * other.y - y * other.x;

        var crossLength = Math.sqrt(
                (double)cx * cx
                        + (double)cy * cy
                        + (double)cz * cz
        );

        return Math.atan2(crossLength, dot(other));
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вещественный вектор, являющийся результатом интерполяции.
    public Vector3Double lerp(Vector3Short other, double t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вещественный вектор, являющийся результатом интерполяции.
    public static Vector3Double lerp(Vector3Short v1, Vector3Short v2, double t)
    {
        return new Vector3Double(
                Math.fma(v2.x - v1.x, t, v1.x),
                Math.fma(v2.y - v1.y, t, v1.y),
                Math.fma(v2.z - v1.z, t, v1.z)
        );
    }

    // ==================== Conversion ====================

    /// Преобразует вектор в целочисленный вектор с компонентами типа int.
    /// @return Новый целочисленный вектор.
    public Vector3Int toVector3Int()
    {
        return new Vector3Int(x, y, z);
    }

    /// Преобразует целочисленный вектор в вектор с одинарной точностью.
    /// @return Новый вектор с компонентами типа float.
    public Vector3Float toVector3Float()
    {
        return new Vector3Float(x, y, z);
    }

    /// Преобразует целочисленный вектор в вектор с двойной точностью.
    /// @return Новый вектор с компонентами типа double.
    public Vector3Double toVector3Double()
    {
        return new Vector3Double(x, y, z);
    }

    /// Преобразует трёхмерный вектор в двумерный путём проекции на плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    public Vector2Short toVector2Short()
    {
        return toXZ();
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XY.
    /// @return Новый двумерный вектор, содержащий компоненты X и Y.
    @Override
    public Vector2Short toXY()
    {
        return new Vector2Short(x, y);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость XZ.
    /// @return Новый двумерный вектор, содержащий компоненты X и Z.
    @Override
    public Vector2Short toXZ()
    {
        return new Vector2Short(x, z);
    }

    /// Проецирует трёхмерный вектор на координатную плоскость YZ.
    /// @return Новый двумерный вектор, содержащий компоненты Y и Z.
    @Override
    public Vector2Short toYZ()
    {
        return new Vector2Short(y, z);
    }

    // ==================== Packing ====================

    /// Упаковывает три 16-битных компонента в одно 64-битное число.
    /// Старшие 16 бит результата остаются нулевыми.
    /// @return Целое число, содержащее все компоненты вектора.
    public long pack()
    {
        return ((x & 0xFFFFL) << 32)
                | ((y & 0xFFFFL) << 16)
                | (z & 0xFFFFL);
    }

    /// Восстанавливает вектор из упакованного 64-битного числа.
    /// Старшие 16 бит числа игнорируются.
    /// @param packed Упакованное представление вектора.
    /// @return Новый вектор с восстановленными компонентами.
    public static Vector3Short unpack(long packed)
    {
        return new Vector3Short(
                (short)(packed >>> 32),
                (short)(packed >>> 16),
                (short)packed
        );
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return (x | y | z) == 0;
    }

    /// Получает количество ненулевых компонентов вектора.
    /// @return Количество ненулевых компонентов от 0 до 3.
    public int nonZeroComponents()
    {
        return (x != 0 ? 1 : 0)
                + (y != 0 ? 1 : 0)
                + (z != 0 ? 1 : 0);
    }

    /// Проверяет, параллелен ли ненулевой вектор одной из координатных осей.
    /// @return true, если ровно один компонент ненулевой, иначе false.
    public boolean isAxisAligned()
    {
        return nonZeroComponents() == 1;
    }

    /// Проверяет, направлен ли вектор по диагонали координатной плоскости.
    /// @return true, если два компонента ненулевые и равны по абсолютному значению, иначе false.
    public boolean isFaceDiagonal()
    {
        var ax = Math.abs(x);
        var ay = Math.abs(y);
        var az = Math.abs(z);

        return (ax == 0 && ay != 0 && ay == az)
                || (ay == 0 && ax != 0 && ax == az)
                || (az == 0 && ax != 0 && ax == ay);
    }

    /// Проверяет, направлен ли вектор по пространственной диагонали куба.
    /// @return true, если все компоненты ненулевые и равны по абсолютному значению, иначе false.
    public boolean isSpaceDiagonal()
    {
        var ax = Math.abs(x);

        return ax != 0
                && ax == Math.abs(y)
                && ax == Math.abs(z);
    }

    /// Проверяет, направлен ли вектор по диагонали координатной сетки.
    /// @return true, если вектор является диагональю плоскости или куба, иначе false.
    public boolean isDiagonal()
    {
        var ax = Math.abs(x);
        var ay = Math.abs(y);
        var az = Math.abs(z);

        if (ax == 0)
        {
            return ay != 0 && ay == az;
        }

        if (ay == 0)
        {
            return ax == az;
        }

        if (az == 0)
        {
            return ax == ay;
        }

        return ax == ay && ay == az;
    }

    /// Проверяет, является ли вектор единичным в метрике Чебышёва.
    /// @return true, если вектор соответствует одному из 26 направлений сетки, иначе false.
    public boolean isUnitStep()
    {
        return x >= -1 && x <= 1
                && y >= -1 && y <= 1
                && z >= -1 && z <= 1
                && !isZero();
    }

    /// Проверяет, помещаются ли целочисленные компоненты в диапазон типа short.
    /// @param x Значение компонента X.
    /// @param y Значение компонента Y.
    /// @param z Значение компонента Z.
    /// @return true, если все компоненты помещаются в допустимый диапазон, иначе false.
    public static boolean fits(int x, int y, int z)
    {
        return x == (short)x
                && y == (short)y
                && z == (short)z;
    }
}
