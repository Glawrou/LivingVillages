package dev.livingvillages.math.vector;

/// Двумерный вектор с вещественными двойной точности компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
public record Vector2Double(double x, double y) implements Vector2<Vector2Double>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector2Double ZERO = new Vector2Double(0, 0);
    /// Вектор с единичными компонентами.
    public static final Vector2Double ONE = new Vector2Double(1, 1);

    /// Единичный вектор вдоль оси X.
    public static final Vector2Double UNIT_X = new Vector2Double(1, 0);
    /// Единичный вектор вдоль оси Y.
    public static final Vector2Double UNIT_Y = new Vector2Double(0, 1);

    private static final double _diagonalFactor = Math.sqrt(2.0) - 1.0;

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector2Double()
    {
        this(0.0, 0.0);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector2Double add(Vector2Double other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector2Double add(Vector2Double v1, Vector2Double v2)
    {
        return new Vector2Double(
                v1.x + v2.x,
                v1.y + v2.y
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector2Double sum(Vector2Double... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
        }

        return new Vector2Double(x, y);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector2Double subtract(Vector2Double other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector2Double subtract(Vector2Double v1, Vector2Double v2)
    {
        return new Vector2Double(
                v1.x - v2.x,
                v1.y - v2.y
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector2Double difference(Vector2Double... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
        }

        return new Vector2Double(x, y);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector2Double multiply(double factor)
    {
        return new Vector2Double(
                x * factor,
                y * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector2Double multiply(Vector2Double other)
    {
        return new Vector2Double(
                x * other.x,
                y * other.y
        );
    }

    /// Делит каждый компонент вектора на скаляр.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    public Vector2Double divide(double divisor)
    {
        return new Vector2Double(
                x / divisor,
                y / divisor
        );
    }

    /// Выполняет покомпонентное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    @Override
    public Vector2Double divide(Vector2Double other)
    {
        return new Vector2Double(
                x / other.x,
                y / other.y
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// @return Новый вектор, направленный противоположно текущему.
    @Override
    public Vector2Double negate()
    {
        return new Vector2Double(-x, -y);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    @Override
    public Vector2Double abs()
    {
        return new Vector2Double(
                Math.abs(x),
                Math.abs(y)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1; NaN сохраняется.
    @Override
    public Vector2Double sign()
    {
        return new Vector2Double(
                Math.signum(x),
                Math.signum(y)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector2Double min(Vector2Double other)
    {
        return new Vector2Double(
                Math.min(x, other.x),
                Math.min(y, other.y)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector2Double max(Vector2Double other)
    {
        return new Vector2Double(
                Math.max(x, other.x),
                Math.max(y, other.y)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public double minComponent()
    {
        return Math.min(x, y);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public double maxComponent()
    {
        return Math.max(x, y);
    }

    /// Ограничивает значения всех компонентов вектора заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector2Double clamp(double min, double max)
    {
        return new Vector2Double(
                Math.clamp(x, min, max),
                Math.clamp(y, min, max)
        );
    }

    /// Ограничивает значение каждого компонента независимым диапазоном.
    /// @param min Вектор минимальных допустимых значений.
    /// @param max Вектор максимальных допустимых значений.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы одного из диапазонов некорректны.
    @Override
    public Vector2Double clamp(Vector2Double min, Vector2Double max)
    {
        return new Vector2Double(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y)
        );
    }

    /// Округляет каждый компонент в сторону отрицательной бесконечности.
    /// @return Новый вектор с округлёнными вниз компонентами.
    public Vector2Double floor()
    {
        return new Vector2Double(
                Math.floor(x),
                Math.floor(y)
        );
    }

    /// Округляет каждый компонент в сторону положительной бесконечности.
    /// @return Новый вектор с округлёнными вверх компонентами.
    public Vector2Double ceil()
    {
        return new Vector2Double(
                Math.ceil(x),
                Math.ceil(y)
        );
    }

    /// Округляет каждый компонент до ближайшего целого числа.
    /// При равном расстоянии до двух целых чисел выбирается чётное.
    /// @return Новый вектор с округлёнными компонентами.
    public Vector2Double round()
    {
        return new Vector2Double(
                Math.rint(x),
                Math.rint(y)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public double lengthSquared()
    {
        return x * x + y * y;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public double length()
    {
        return Math.hypot(x, y);
    }

    /// Преобразует конечный ненулевой вектор в единичный с сохранением направления.
    /// @return Нормализованный вектор или ZERO для нулевого вектора.
    public Vector2Double normalize()
    {
        var scale = Math.max(Math.abs(x), Math.abs(y));

        if (scale == 0.0)
        {
            return ZERO;
        }

        var nx = x / scale;
        var ny = y / scale;
        var inverseLength = 1.0 / Math.sqrt(nx * nx + ny * ny);

        return new Vector2Double(
                nx * inverseLength,
                ny * inverseLength
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public double distanceSquared(Vector2Double other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static double distanceSquared(Vector2Double v1, Vector2Double v2)
    {
        var dx = v1.x - v2.x;
        var dy = v1.y - v2.y;

        return dx * dx + dy * dy;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public double distance(Vector2Double other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static double distance(Vector2Double v1, Vector2Double v2)
    {
        return Math.hypot(
                v1.x - v2.x,
                v1.y - v2.y
        );
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public double manhattanDistance(Vector2Double other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static double manhattanDistance(Vector2Double v1, Vector2Double v2)
    {
        return Math.abs(v1.x - v2.x)
                + Math.abs(v1.y - v2.y);
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public double chebyshevDistance(Vector2Double other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static double chebyshevDistance(Vector2Double v1, Vector2Double v2)
    {
        return Math.max(
                Math.abs(v1.x - v2.x),
                Math.abs(v1.y - v2.y)
        );
    }

    /// Вычисляет октильное расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Октильное расстояние.
    public double octileDistance(Vector2Double other)
    {
        return octileDistance(this, other);
    }

    /// Вычисляет октильное расстояние между двумя векторами.
    /// Стоимость прямого шага равна 1, диагонального — квадратному корню из 2.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Октильное расстояние.
    public static double octileDistance(Vector2Double v1, Vector2Double v2)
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
    public double dot(Vector2Double other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static double dot(Vector2Double v1, Vector2Double v2)
    {
        return v1.x * v2.x
                + v1.y * v2.y;
    }

    /// Вычисляет псевдоскалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public double cross(Vector2Double other)
    {
        return cross(this, other);
    }

    /// Вычисляет псевдоскалярное произведение двух двумерных векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public static double cross(Vector2Double v1, Vector2Double v2)
    {
        return v1.x * v2.y
                - v1.y * v2.x;
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector2Double project(Vector2Double other)
    {
        var scale = Math.max(Math.abs(other.x), Math.abs(other.y));

        if (scale == 0.0)
        {
            return ZERO;
        }

        var nx = other.x / scale;
        var ny = other.y / scale;
        var denominator = nx * nx + ny * ny;
        var factor = (x * nx + y * ny) / denominator;

        return new Vector2Double(
                nx * factor,
                ny * factor
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector2Double reject(Vector2Double other)
    {
        var scale = Math.max(Math.abs(other.x), Math.abs(other.y));

        if (scale == 0.0)
        {
            return this;
        }

        var nx = other.x / scale;
        var ny = other.y / scale;
        var denominator = nx * nx + ny * ny;
        var factor = (x * nx + y * ny) / denominator;

        return new Vector2Double(
                x - nx * factor,
                y - ny * factor
        );
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector2Double reflect(Vector2Double normal)
    {
        var scale = Math.max(Math.abs(normal.x), Math.abs(normal.y));

        if (scale == 0.0)
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var nx = normal.x / scale;
        var ny = normal.y / scale;
        var denominator = nx * nx + ny * ny;
        var factor = (x * nx + y * ny) / denominator;

        return new Vector2Double(
                x - 2.0 * (nx * factor),
                y - 2.0 * (ny * factor)
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов против часовой стрелки.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    @Override
    public Vector2Double perpendicularLeft()
    {
        return new Vector2Double(-y, x);
    }

    /// Поворачивает вектор на 90 градусов по часовой стрелке.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    @Override
    public Vector2Double perpendicularRight()
    {
        return new Vector2Double(y, -x);
    }

    /// Поворачивает вектор вокруг начала координат на заданный угол.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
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
    public double angle(Vector2Double other)
    {
        return Math.abs(signedAngle(other));
    }

    /// Вычисляет знаковый угол поворота от текущего вектора к другому.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от -PI до PI или NaN для нулевого вектора.
    public double signedAngle(Vector2Double other)
    {
        var scaleA = Math.max(Math.abs(x), Math.abs(y));
        var scaleB = Math.max(Math.abs(other.x), Math.abs(other.y));

        if (scaleA == 0.0 || scaleB == 0.0)
        {
            return Double.NaN;
        }

        var ax = x / scaleA;
        var ay = y / scaleA;

        var bx = other.x / scaleB;
        var by = other.y / scaleB;

        return Math.atan2(
                ax * by - ay * bx,
                ax * bx + ay * by
        );
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public Vector2Double lerp(Vector2Double other, double t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public static Vector2Double lerp(Vector2Double v1, Vector2Double v2, double t)
    {
        if (t == 0.0)
        {
            return v1;
        }

        if (t == 1.0)
        {
            return v2;
        }

        return new Vector2Double(
                lerpComponent(v1.x, v2.x, t),
                lerpComponent(v1.y, v2.y, t)
        );
    }

    private static double lerpComponent(double start, double end, double t)
    {
        if (start == end)
        {
            return start;
        }

        var difference = end - start;

        if (Double.isInfinite(difference)
                && Double.isFinite(start)
                && Double.isFinite(end))
        {
            return start * (1.0 - t) + end * t;
        }

        return Math.fma(difference, t, start);
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return x == 0.0 && y == 0.0;
    }

    /// Проверяет, являются ли все компоненты вектора конечными числами.
    /// @return true, если компоненты не содержат NaN или бесконечность.
    public boolean isFinite()
    {
        return Double.isFinite(x)
                && Double.isFinite(y);
    }

    /// Сравнивает соответствующие компоненты двух векторов с абсолютной погрешностью.
    /// @param other Вектор, с которым необходимо выполнить сравнение.
    /// @param epsilon Максимальная допустимая абсолютная разность компонентов.
    /// @return true, если разность каждой пары компонентов не превышает погрешность.
    /// @throws IllegalArgumentException Если погрешность отрицательная или не является конечным числом.
    public boolean approximatelyEquals(Vector2Double other, double epsilon)
    {
        if (!Double.isFinite(epsilon) || epsilon < 0.0)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }

        return Math.abs(x - other.x) <= epsilon
                && Math.abs(y - other.y) <= epsilon;
    }
}
