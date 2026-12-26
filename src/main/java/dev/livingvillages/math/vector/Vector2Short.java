package dev.livingvillages.math.vector;

/// Двумерный вектор с короткими целочисленными компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
public record Vector2Short(short x, short y) implements Vector2<Vector2Short>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector2Short ZERO = new Vector2Short(0, 0);
    /// Вектор с единичными компонентами.
    public static final Vector2Short ONE = new Vector2Short(1, 1);

    /// Единичный вектор вдоль оси X.
    public static final Vector2Short UNIT_X = new Vector2Short(1, 0);
    /// Единичный вектор вдоль оси Y.
    public static final Vector2Short UNIT_Y = new Vector2Short(0, 1);

    private static final double _diagonalFactor = Math.sqrt(2.0) - 1.0;

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector2Short()
    {
        this((short)0, (short)0);
    }

    /// Создаёт вектор из целочисленных компонентов.
    /// При выходе за диапазон short происходит циклическое переполнение.
    /// @param x Значение компонента X.
    /// @param y Значение компонента Y.
    public Vector2Short(int x, int y)
    {
        this((short)x, (short)y);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector2Short add(Vector2Short other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector2Short add(Vector2Short v1, Vector2Short v2)
    {
        return new Vector2Short(
                v1.x + v2.x,
                v1.y + v2.y
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector2Short sum(Vector2Short... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
        }

        return new Vector2Short(x, y);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector2Short subtract(Vector2Short other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector2Short subtract(Vector2Short v1, Vector2Short v2)
    {
        return new Vector2Short(
                v1.x - v2.x,
                v1.y - v2.y
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector2Short difference(Vector2Short... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
        }

        return new Vector2Short(x, y);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector2Short multiply(int factor)
    {
        return new Vector2Short(
                x * factor,
                y * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector2Short multiply(Vector2Short other)
    {
        return new Vector2Short(
                x * other.x,
                y * other.y
        );
    }

    /// Делит каждый компонент вектора на скаляр с отбрасыванием дробной части.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Short divide(int divisor)
    {
        return new Vector2Short(
                x / divisor,
                y / divisor
        );
    }

    /// Выполняет покомпонентное целочисленное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если один из делителей равен нулю.
    @Override
    public Vector2Short divide(Vector2Short other)
    {
        return new Vector2Short(
                x / other.x,
                y / other.y
        );
    }

    /// Делит каждый компонент с округлением в сторону отрицательной бесконечности.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Short floorDivide(int divisor)
    {
        return new Vector2Short(
                Math.floorDiv(x, divisor),
                Math.floorDiv(y, divisor)
        );
    }

    /// Вычисляет остаток от деления каждого компонента.
    /// @param divisor Делитель.
    /// @return Новый вектор с остатками от деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Short remainder(int divisor)
    {
        return new Vector2Short(
                x % divisor,
                y % divisor
        );
    }

    /// Вычисляет неотрицательный остаток от деления каждого компонента.
    /// @param divisor Положительный делитель от 1 до 32768.
    /// @return Новый вектор с компонентами от 0 до divisor - 1.
    /// @throws IllegalArgumentException Если делитель выходит за допустимый диапазон.
    public Vector2Short modulo(int divisor)
    {
        if (divisor <= 0 || divisor > Short.MAX_VALUE + 1)
        {
            throw new IllegalArgumentException("Invalid divisor");
        }

        return new Vector2Short(
                Math.floorMod(x, divisor),
                Math.floorMod(y, divisor)
        );
    }

    /// Инвертирует знаки компонентов с циклическим переполнением.
    /// @return Новый вектор с инвертированными компонентами.
    @Override
    public Vector2Short negate()
    {
        return new Vector2Short(-x, -y);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    /// @throws ArithmeticException Если компонент равен Short.MIN_VALUE.
    @Override
    public Vector2Short abs()
    {
        if (x == Short.MIN_VALUE || y == Short.MIN_VALUE)
        {
            throw new ArithmeticException("Short overflow");
        }

        return new Vector2Short(
                Math.abs(x),
                Math.abs(y)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1.
    @Override
    public Vector2Short sign()
    {
        return new Vector2Short(
                Integer.signum(x),
                Integer.signum(y)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector2Short min(Vector2Short other)
    {
        return new Vector2Short(
                Math.min(x, other.x),
                Math.min(y, other.y)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector2Short max(Vector2Short other)
    {
        return new Vector2Short(
                Math.max(x, other.x),
                Math.max(y, other.y)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public short minComponent()
    {
        return x < y ? x : y;
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public short maxComponent()
    {
        return x > y ? x : y;
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector2Short clamp(int min, int max)
    {
        if (min < Short.MIN_VALUE || max > Short.MAX_VALUE || min > max)
        {
            throw new IllegalArgumentException("Invalid clamp range");
        }

        return new Vector2Short(
                Math.max(min, Math.min(x, max)),
                Math.max(min, Math.min(y, max))
        );
    }

    /// Ограничивает значение каждого компонента независимым диапазоном.
    /// @param min Вектор минимальных допустимых значений.
    /// @param max Вектор максимальных допустимых значений.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы одного из диапазонов некорректны.
    @Override
    public Vector2Short clamp(Vector2Short min, Vector2Short max)
    {
        return new Vector2Short(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public long lengthSquared()
    {
        return (long)(x * x)
                + y * y;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public double length()
    {
        return Math.sqrt(lengthSquared());
    }

    /// Преобразует вектор в единичный с сохранением направления.
    /// @return Нормализованный вещественный вектор или ZERO для нулевого вектора.
    public Vector2Double normalize()
    {
        var lengthSquared = lengthSquared();

        if (lengthSquared == 0)
        {
            return Vector2Double.ZERO;
        }

        var inverseLength = 1.0 / Math.sqrt(lengthSquared);

        return new Vector2Double(
                x * inverseLength,
                y * inverseLength
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public long distanceSquared(Vector2Short other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static long distanceSquared(Vector2Short v1, Vector2Short v2)
    {
        var dx = v1.x - v2.x;
        var dy = v1.y - v2.y;

        return (long)dx * dx
                + (long)dy * dy;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public double distance(Vector2Short other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static double distance(Vector2Short v1, Vector2Short v2)
    {
        return Math.sqrt(distanceSquared(v1, v2));
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public int manhattanDistance(Vector2Short other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static int manhattanDistance(Vector2Short v1, Vector2Short v2)
    {
        return Math.abs(v1.x - v2.x)
                + Math.abs(v1.y - v2.y);
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public int chebyshevDistance(Vector2Short other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static int chebyshevDistance(Vector2Short v1, Vector2Short v2)
    {
        return Math.max(
                Math.abs(v1.x - v2.x),
                Math.abs(v1.y - v2.y)
        );
    }

    /// Вычисляет октильное расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Октильное расстояние.
    public double octileDistance(Vector2Short other)
    {
        return octileDistance(this, other);
    }

    /// Вычисляет октильное расстояние между двумя векторами.
    /// Стоимость прямого шага равна 1, диагонального — квадратному корню из 2.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Октильное расстояние.
    public static double octileDistance(Vector2Short v1, Vector2Short v2)
    {
        var dx = Math.abs(v1.x - v2.x);
        var dy = Math.abs(v1.y - v2.y);

        return Math.max(dx, dy)
                + _diagonalFactor * Math.min(dx, dy);
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public long dot(Vector2Short other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static long dot(Vector2Short v1, Vector2Short v2)
    {
        return (long)(v1.x * v2.x)
                + v1.y * v2.y;
    }

    /// Вычисляет псевдоскалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public int cross(Vector2Short other)
    {
        return cross(this, other);
    }

    /// Вычисляет псевдоскалярное произведение двух двумерных векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public static int cross(Vector2Short v1, Vector2Short v2)
    {
        return v1.x * v2.y
                - v1.y * v2.x;
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector2Double project(Vector2Short other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0)
        {
            return Vector2Double.ZERO;
        }

        var factor = (double)dot(other) / denominator;

        return new Vector2Double(
                other.x * factor,
                other.y * factor
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector2Double reject(Vector2Short other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0)
        {
            return toVector2Double();
        }

        var factor = (double)cross(other) / denominator;

        return new Vector2Double(
                other.y * factor,
                -other.x * factor
        );
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector2Double reflect(Vector2Short normal)
    {
        var denominator = normal.lengthSquared();

        if (denominator == 0)
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var factor = 2.0 * dot(normal) / denominator;

        return new Vector2Double(
                Math.fma(-normal.x, factor, x),
                Math.fma(-normal.y, factor, y)
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов против часовой стрелки.
    /// При выходе за диапазон short происходит циклическое переполнение.
    /// @return Новый перпендикулярный вектор.
    @Override
    public Vector2Short perpendicularLeft()
    {
        return new Vector2Short(-y, x);
    }

    /// Поворачивает вектор на 90 градусов по часовой стрелке.
    /// При выходе за диапазон short происходит циклическое переполнение.
    /// @return Новый перпендикулярный вектор.
    @Override
    public Vector2Short perpendicularRight()
    {
        return new Vector2Short(y, -x);
    }

    /// Поворачивает вектор вокруг начала координат на заданный угол.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вещественный вектор, являющийся результатом поворота.
    public Vector2Double rotate(double radians)
    {
        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector2Double(
                x * cos - y * sin,
                x * sin + y * cos
        );
    }

    /// Вычисляет угол направления вектора относительно положительной оси X.
    /// @return Угол в радианах в диапазоне от -PI до PI.
    public double angle()
    {
        return Math.atan2(y, x);
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN для нулевого вектора.
    public double angle(Vector2Short other)
    {
        return Math.abs(signedAngle(other));
    }

    /// Вычисляет знаковый угол поворота от текущего вектора к другому.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от -PI до PI или NaN для нулевого вектора.
    public double signedAngle(Vector2Short other)
    {
        if (isZero() || other.isZero())
        {
            return Double.NaN;
        }

        return Math.atan2(
                cross(other),
                dot(other)
        );
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вещественный вектор, являющийся результатом интерполяции.
    public Vector2Double lerp(Vector2Short other, double t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вещественный вектор, являющийся результатом интерполяции.
    public static Vector2Double lerp(Vector2Short v1, Vector2Short v2, double t)
    {
        return new Vector2Double(
                Math.fma(v2.x - v1.x, t, v1.x),
                Math.fma(v2.y - v1.y, t, v1.y)
        );
    }

    // ==================== Conversion ====================

    /// Преобразует вектор в целочисленный вектор с компонентами типа int.
    /// @return Новый целочисленный вектор.
    public Vector2Int toVector2Int()
    {
        return new Vector2Int(x, y);
    }

    /// Преобразует целочисленный вектор в вектор с одинарной точностью.
    /// @return Новый вектор с компонентами типа float.
    public Vector2Float toVector2Float()
    {
        return new Vector2Float(x, y);
    }

    /// Преобразует целочисленный вектор в вектор с двойной точностью.
    /// @return Новый вектор с компонентами типа double.
    public Vector2Double toVector2Double()
    {
        return new Vector2Double(x, y);
    }

    /// Преобразует двумерный вектор в трёхмерный, используя плоскость XZ.
    /// @param height Значение компонента Y трёхмерного вектора.
    /// @return Новый трёхмерный целочисленный вектор.
    public Vector3Int toVector3Int(int height)
    {
        return new Vector3Int(x, height, y);
    }

    // ==================== Packing ====================

    /// Упаковывает два 16-битных компонента в одно 32-битное число.
    /// @return Целое число, содержащее оба компонента вектора.
    public int pack()
    {
        return (x << 16) | (y & 0xFFFF);
    }

    /// Восстанавливает вектор из упакованного 32-битного числа.
    /// @param packed Упакованное представление вектора.
    /// @return Новый вектор с восстановленными компонентами.
    public static Vector2Short unpack(int packed)
    {
        return new Vector2Short(
                (short)(packed >> 16),
                (short)packed
        );
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return (x | y) == 0;
    }

    /// Проверяет, параллелен ли ненулевой вектор одной из координатных осей.
    /// @return true, если ровно один компонент равен нулю, иначе false.
    public boolean isAxisAligned()
    {
        return (x == 0) != (y == 0);
    }

    /// Проверяет, направлен ли ненулевой вектор по диагонали координатной сетки.
    /// @return true, если абсолютные значения компонентов равны и не равны нулю, иначе false.
    public boolean isDiagonal()
    {
        return x != 0 && (x == y || x == -y);
    }

    /// Проверяет, является ли вектор единичным в метрике Чебышёва.
    /// @return true, если вектор соответствует одному из восьми направлений сетки, иначе false.
    public boolean isUnitStep()
    {
        return !isZero()
                && x >= -1 && x <= 1
                && y >= -1 && y <= 1;
    }

    /// Проверяет, помещаются ли целочисленные компоненты в диапазон типа short.
    /// @param x Значение компонента X.
    /// @param y Значение компонента Y.
    /// @return true, если оба компонента помещаются в допустимый диапазон, иначе false.
    public static boolean fits(int x, int y)
    {
        return x == (short)x && y == (short)y;
    }
}
