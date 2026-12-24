package dev.livingvillages.math.vector;

public record Vector2Int(int x, int y) implements Vector2<Vector2Int>
{
    public static final Vector2Int ZERO = new Vector2Int(0, 0);
    public static final Vector2Int ONE = new Vector2Int(1, 1);

    public static final Vector2Int UNIT_X = new Vector2Int(1, 0);
    public static final Vector2Int UNIT_Y = new Vector2Int(0, 1);

    private static final double SQRT_2 = Math.sqrt(2.0);

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector2Int()
    {
        this(0, 0);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector2Int add(Vector2Int other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Вектор, к которому необходимо прибавить.
    /// @param v2 Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector2Int add(Vector2Int v1, Vector2Int v2)
    {
        return new Vector2Int(
                v1.x + v2.x,
                v1.y + v2.y
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или нулевой вектор, если последовательность пуста.
    public static Vector2Int sum(Vector2Int... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        var x = vectors[0].x;
        var y = vectors[0].y;

        for (var i = 1; i < vectors.length; i++)
        {
            x += vectors[i].x;
            y += vectors[i].y;
        }

        return new Vector2Int(x, y);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    public Vector2Int subtract(Vector2Int other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector2Int subtract(Vector2Int v1, Vector2Int v2)
    {
        return new Vector2Int(
                v1.x - v2.x,
                v1.y - v2.y
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или нулевой вектор, если последовательность пуста.
    public static Vector2Int difference(Vector2Int... vectors)
    {
        if (vectors.length == 0)
        {
            return ZERO;
        }

        var x = vectors[0].x;
        var y = vectors[0].y;

        for (var i = 1; i < vectors.length; i++)
        {
            x -= vectors[i].x;
            y -= vectors[i].y;
        }

        return new Vector2Int(x, y);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector2Int multiply(int factor)
    {
        return new Vector2Int(
                x * factor,
                y * factor
        );
    }

    /// Выполняет поэлементное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом поэлементного умножения.
    public Vector2Int multiply(Vector2Int other)
    {
        return new Vector2Int(
                x * other.x,
                y * other.y
        );
    }

    /// Делит каждый компонент вектора на скаляр с отбрасыванием дробной части.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Int divide(int divisor)
    {
        return new Vector2Int(
                x / divisor,
                y / divisor
        );
    }

    /// Выполняет поэлементное целочисленное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом поэлементного деления.
    /// @throws ArithmeticException Если один из делителей равен нулю.
    public Vector2Int divide(Vector2Int other)
    {
        return new Vector2Int(
                x / other.x,
                y / other.y
        );
    }

    /// Делит каждый компонент вектора с округлением в сторону отрицательной бесконечности.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Int floorDivide(int divisor)
    {
        return new Vector2Int(
                Math.floorDiv(x, divisor),
                Math.floorDiv(y, divisor)
        );
    }

    /// Вычисляет остаток от деления каждого компонента.
    /// @param divisor Делитель.
    /// @return Новый вектор с остатками от деления.
    /// @throws ArithmeticException Если делитель равен нулю.
    public Vector2Int remainder(int divisor)
    {
        return new Vector2Int(
                x % divisor,
                y % divisor
        );
    }

    /// Вычисляет остаток от деления относительно положительного делителя.
    /// @param divisor Положительный делитель.
    /// @return Новый вектор с компонентами от 0 до divisor - 1.
    /// @throws IllegalArgumentException Если делитель меньше или равен нулю.
    public Vector2Int modulo(int divisor)
    {
        if (divisor <= 0)
        {
            throw new IllegalArgumentException("Invalid divisor");
        }

        return new Vector2Int(
                Math.floorMod(x, divisor),
                Math.floorMod(y, divisor)
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// @return Новый вектор, направленный противоположно текущему.
    public Vector2Int negate()
    {
        return new Vector2Int(-x, -y);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    /// @throws ArithmeticException Если компонент равен Integer.MIN_VALUE.
    public Vector2Int abs()
    {
        return new Vector2Int(
                Math.absExact(x),
                Math.absExact(y)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1.
    public Vector2Int sign()
    {
        return new Vector2Int(
                Integer.signum(x),
                Integer.signum(y)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    public Vector2Int min(Vector2Int other)
    {
        return new Vector2Int(
                Math.min(x, other.x),
                Math.min(y, other.y)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    public Vector2Int max(Vector2Int other)
    {
        return new Vector2Int(
                Math.max(x, other.x),
                Math.max(y, other.y)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public int minComponent()
    {
        return Math.min(x, y);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public int maxComponent()
    {
        return Math.max(x, y);
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector2Int clamp(int min, int max)
    {
        return new Vector2Int(
                Math.clamp(x, min, max),
                Math.clamp(y, min, max)
        );
    }

    /// Ограничивает значение каждого компонента независимым диапазоном.
    /// @param min Вектор минимальных допустимых значений.
    /// @param max Вектор максимальных допустимых значений.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы одного из диапазонов некорректны.
    public Vector2Int clamp(Vector2Int min, Vector2Int max)
    {
        return new Vector2Int(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public double lengthSquared()
    {
        return (double)x * x
                + (double)y * y;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public double length()
    {
        return Math.sqrt(lengthSquared());
    }

    /// Преобразует вектор в единичный с сохранением направления.
    /// @return Нормализованный вещественный вектор или нулевой вектор.
    public Vector2Double normalize()
    {
        var length = length();

        if (length == 0.0)
        {
            return Vector2Double.ZERO;
        }

        return new Vector2Double(
                x / length,
                y / length
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public double distanceSquared(Vector2Int other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static double distanceSquared(Vector2Int v1, Vector2Int v2)
    {
        var dx = (double)v1.x - v2.x;
        var dy = (double)v1.y - v2.y;

        return dx * dx + dy * dy;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public double distance(Vector2Int other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static double distance(Vector2Int v1, Vector2Int v2)
    {
        return Math.sqrt(distanceSquared(v1, v2));
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public long manhattanDistance(Vector2Int other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static long manhattanDistance(Vector2Int v1, Vector2Int v2)
    {
        return Math.abs((long)v1.x - v2.x)
                + Math.abs((long)v1.y - v2.y);
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public long chebyshevDistance(Vector2Int other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static long chebyshevDistance(Vector2Int v1, Vector2Int v2)
    {
        return Math.max(
                Math.abs((long)v1.x - v2.x),
                Math.abs((long)v1.y - v2.y)
        );
    }

    /// Вычисляет октильное расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Октильное расстояние.
    public double octileDistance(Vector2Int other)
    {
        return octileDistance(this, other);
    }

    /// Вычисляет октильное расстояние между двумя векторами.
    /// Стоимость прямого шага равна 1, диагонального — квадратному корню из 2.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Октильное расстояние.
    public static double octileDistance(Vector2Int v1, Vector2Int v2)
    {
        var dx = Math.abs((long)v1.x - v2.x);
        var dy = Math.abs((long)v1.y - v2.y);

        return Math.max(dx, dy)
                + (SQRT_2 - 1.0) * Math.min(dx, dy);
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public double dot(Vector2Int other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static double dot(Vector2Int v1, Vector2Int v2)
    {
        return (double)v1.x * v2.x
                + (double)v1.y * v2.y;
    }

    /// Вычисляет псевдоскалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Знаковая площадь параллелограмма, образованного двумя векторами.
    public long cross(Vector2Int other)
    {
        return cross(this, other);
    }

    /// Вычисляет псевдоскалярное произведение двух двумерных векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Знаковая площадь параллелограмма, образованного двумя векторами.
    public static long cross(Vector2Int v1, Vector2Int v2)
    {
        return (long)v1.x * v2.y
                - (long)v1.y * v2.x;
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или нулевой вектор, если направление проекции нулевое.
    public Vector2Double project(Vector2Int other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0.0)
        {
            return Vector2Double.ZERO;
        }

        var factor = dot(other) / denominator;

        return new Vector2Double(
                other.x * factor,
                other.y * factor
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector2Double reject(Vector2Int other)
    {
        var denominator = other.lengthSquared();

        if (denominator == 0.0)
        {
            return toVector2Double();
        }

        var factor = dot(other) / denominator;

        return new Vector2Double(
                x - other.x * factor,
                y - other.y * factor
        );
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// @param normal Ненулевой вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector2Double reflect(Vector2Int normal)
    {
        var denominator = normal.lengthSquared();

        if (denominator == 0.0)
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var factor = 2.0 * dot(normal) / denominator;

        return new Vector2Double(
                x - normal.x * factor,
                y - normal.y * factor
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов против часовой стрелки.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    public Vector2Int perpendicularLeft()
    {
        return new Vector2Int(-y, x);
    }

    /// Поворачивает вектор на 90 градусов по часовой стрелке.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    public Vector2Int perpendicularRight()
    {
        return new Vector2Int(y, -x);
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

    /// Вычисляет угол направления вектора относительно положительного направления оси X.
    /// @return Угол в радианах в диапазоне от -PI до PI.
    public double angle()
    {
        return Math.atan2(y, x);
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN, если один из векторов нулевой.
    public double angle(Vector2Int other)
    {
        return Math.abs(signedAngle(other));
    }

    /// Вычисляет знаковый угол поворота от текущего вектора к другому.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от -PI до PI или NaN, если один из векторов нулевой.
    public double signedAngle(Vector2Int other)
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
    public Vector2Double lerp(Vector2Int other, double t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вещественный вектор, являющийся результатом интерполяции.
    public static Vector2Double lerp(
            Vector2Int v1,
            Vector2Int v2,
            double t)
    {
        return new Vector2Double(
                v1.x + ((double)v2.x - v1.x) * t,
                v1.y + ((double)v2.y - v1.y) * t
        );
    }

    // ==================== Conversion ====================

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

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    public boolean isZero()
    {
        return x == 0 && y == 0;
    }

    /// Проверяет, параллелен ли ненулевой вектор одной из координатных осей.
    /// @return true, если ровно один компонент вектора равен нулю, иначе false.
    public boolean isAxisAligned()
    {
        return (x == 0) != (y == 0);
    }

    /// Проверяет, направлен ли ненулевой вектор по диагонали координатной сетки.
    /// @return true, если абсолютные значения компонентов равны и не равны нулю, иначе false.
    public boolean isDiagonal()
    {
        return x != 0
                && Math.abs((long)x) == Math.abs((long)y);
    }

    /// Проверяет, является ли вектор единичным в метрике Чебышёва.
    /// @return true, если вектор соответствует одному из восьми направлений сетки, иначе false.
    public boolean isUnitStep()
    {
        return !isZero()
                && x >= -1 && x <= 1
                && y >= -1 && y <= 1;
    }
}
