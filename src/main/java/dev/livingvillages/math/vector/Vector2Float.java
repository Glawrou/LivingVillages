package dev.livingvillages.math.vector;

/// Двумерный вектор с вещественными одинарной точности компонентами.
/// @param x Компонент по оси X.
/// @param y Компонент по оси Y.
public record Vector2Float(float x, float y) implements Vector2<Vector2Float>
{
    /// Вектор с нулевыми компонентами.
    public static final Vector2Float ZERO = new Vector2Float(0f, 0f);
    /// Вектор с единичными компонентами.
    public static final Vector2Float ONE = new Vector2Float(1f, 1f);

    /// Единичный вектор вдоль оси X.
    public static final Vector2Float UNIT_X = new Vector2Float(1f, 0f);
    /// Единичный вектор вдоль оси Y.
    public static final Vector2Float UNIT_Y = new Vector2Float(0f, 1f);

    private static final double _diagonalFactor = Math.sqrt(2.0) - 1.0;

    /// Создаёт вектор с нулевыми значениями компонентов.
    public Vector2Float()
    {
        this(0f, 0f);
    }

    // ==================== Arithmetic ====================

    /// Складывает текущий вектор с другим вектором.
    /// @param other Вектор, который необходимо прибавить.
    /// @return Новый вектор, являющийся результатом сложения.
    @Override
    public Vector2Float add(Vector2Float other)
    {
        return add(this, other);
    }

    /// Складывает два вектора.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Новый вектор, являющийся результатом сложения.
    public static Vector2Float add(Vector2Float v1, Vector2Float v2)
    {
        return new Vector2Float(
                v1.x + v2.x,
                v1.y + v2.y
        );
    }

    /// Складывает все переданные векторы в один.
    /// @param vectors Векторы, которые необходимо сложить.
    /// @return Результат сложения или ZERO, если последовательность пуста.
    public static Vector2Float sum(Vector2Float... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x += vector.x;
            y += vector.y;
        }

        return new Vector2Float((float)x, (float)y);
    }

    /// Вычитает другой вектор из текущего.
    /// @param other Вектор, который необходимо вычесть.
    /// @return Новый вектор, являющийся результатом вычитания.
    @Override
    public Vector2Float subtract(Vector2Float other)
    {
        return subtract(this, other);
    }

    /// Вычитает один вектор из другого.
    /// @param v1 Уменьшаемое.
    /// @param v2 Вычитаемое.
    /// @return Новый вектор, являющийся результатом вычитания.
    public static Vector2Float subtract(Vector2Float v1, Vector2Float v2)
    {
        return new Vector2Float(
                v1.x - v2.x,
                v1.y - v2.y
        );
    }

    /// Последовательно вычитает все последующие векторы из первого.
    /// @param vectors Векторы, над которыми необходимо выполнить вычитание.
    /// @return Результат вычитания или ZERO, если последовательность пуста.
    public static Vector2Float difference(Vector2Float... vectors)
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

        for (var i = 1; i < vectors.length; i++)
        {
            var vector = vectors[i];

            x -= vector.x;
            y -= vector.y;
        }

        return new Vector2Float((float)x, (float)y);
    }

    /// Умножает каждый компонент вектора на скаляр.
    /// @param factor Множитель.
    /// @return Новый вектор, являющийся результатом умножения.
    public Vector2Float multiply(float factor)
    {
        return new Vector2Float(
                x * factor,
                y * factor
        );
    }

    /// Выполняет покомпонентное умножение двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве множителей.
    /// @return Новый вектор, являющийся результатом умножения.
    @Override
    public Vector2Float multiply(Vector2Float other)
    {
        return new Vector2Float(
                x * other.x,
                y * other.y
        );
    }

    /// Делит каждый компонент вектора на скаляр.
    /// @param divisor Делитель.
    /// @return Новый вектор, являющийся результатом деления.
    public Vector2Float divide(float divisor)
    {
        return new Vector2Float(
                x / divisor,
                y / divisor
        );
    }

    /// Выполняет покомпонентное деление двух векторов.
    /// @param other Вектор, компоненты которого используются в качестве делителей.
    /// @return Новый вектор, являющийся результатом деления.
    @Override
    public Vector2Float divide(Vector2Float other)
    {
        return new Vector2Float(
                x / other.x,
                y / other.y
        );
    }

    /// Инвертирует направление вектора путём изменения знаков его компонентов.
    /// @return Новый вектор, направленный противоположно текущему.
    @Override
    public Vector2Float negate()
    {
        return new Vector2Float(-x, -y);
    }

    // ==================== Components ====================

    /// Получает абсолютные значения компонентов вектора.
    /// @return Новый вектор с абсолютными значениями компонентов.
    @Override
    public Vector2Float abs()
    {
        return new Vector2Float(
                Math.abs(x),
                Math.abs(y)
        );
    }

    /// Получает знаки компонентов вектора.
    /// @return Новый вектор с компонентами -1, 0 или 1; NaN сохраняется.
    @Override
    public Vector2Float sign()
    {
        return new Vector2Float(
                Math.signum(x),
                Math.signum(y)
        );
    }

    /// Выбирает минимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с минимальными значениями компонентов.
    @Override
    public Vector2Float min(Vector2Float other)
    {
        return new Vector2Float(
                Math.min(x, other.x),
                Math.min(y, other.y)
        );
    }

    /// Выбирает максимальное значение каждой пары соответствующих компонентов.
    /// @param other Вектор, с которым необходимо сравнить компоненты.
    /// @return Новый вектор с максимальными значениями компонентов.
    @Override
    public Vector2Float max(Vector2Float other)
    {
        return new Vector2Float(
                Math.max(x, other.x),
                Math.max(y, other.y)
        );
    }

    /// Получает минимальное значение среди компонентов вектора.
    /// @return Минимальное значение компонента.
    public float minComponent()
    {
        return Math.min(x, y);
    }

    /// Получает максимальное значение среди компонентов вектора.
    /// @return Максимальное значение компонента.
    public float maxComponent()
    {
        return Math.max(x, y);
    }

    /// Ограничивает значения всех компонентов заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    /// @return Новый вектор с ограниченными значениями компонентов.
    /// @throws IllegalArgumentException Если границы диапазона некорректны.
    public Vector2Float clamp(float min, float max)
    {
        return new Vector2Float(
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
    public Vector2Float clamp(Vector2Float min, Vector2Float max)
    {
        return new Vector2Float(
                Math.clamp(x, min.x, max.x),
                Math.clamp(y, min.y, max.y)
        );
    }

    /// Округляет каждый компонент в сторону отрицательной бесконечности.
    /// @return Новый вектор с округлёнными вниз компонентами.
    public Vector2Float floor()
    {
        return new Vector2Float(
                (float)Math.floor(x),
                (float)Math.floor(y)
        );
    }

    /// Округляет каждый компонент в сторону положительной бесконечности.
    /// @return Новый вектор с округлёнными вверх компонентами.
    public Vector2Float ceil()
    {
        return new Vector2Float(
                (float)Math.ceil(x),
                (float)Math.ceil(y)
        );
    }

    /// Округляет каждый компонент вектора до ближайшего целого числа.
    /// При равном расстоянии до двух целых чисел выбирается чётное.
    /// @return Новый вектор с округлёнными компонентами.
    public Vector2Float round()
    {
        return new Vector2Float(
                (float)Math.rint(x),
                (float)Math.rint(y)
        );
    }

    // ==================== Length ====================

    /// Вычисляет квадрат евклидовой длины вектора.
    /// @return Квадрат длины вектора.
    public float lengthSquared()
    {
        return (float)lengthSquaredDouble();
    }

    /// Вычисляет квадрат длины с двойной точностью.
    /// @return Квадрат длины вектора.
    private double lengthSquaredDouble()
    {
        return (double)x * x + (double)y * y;
    }

    /// Вычисляет евклидову длину вектора.
    /// @return Длина вектора.
    public float length()
    {
        return (float)Math.sqrt(lengthSquaredDouble());
    }

    /// Преобразует конечный ненулевой вектор в единичный с сохранением направления.
    /// @return Нормализованный вектор или ZERO для нулевого вектора.
    public Vector2Float normalize()
    {
        var lengthSquared = lengthSquaredDouble();

        if (lengthSquared == 0.0)
        {
            return ZERO;
        }

        var inverseLength = 1.0 / Math.sqrt(lengthSquared);

        return new Vector2Float(
                (float)(x * inverseLength),
                (float)(y * inverseLength)
        );
    }

    // ==================== Distance ====================

    /// Вычисляет квадрат евклидова расстояния между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Квадрат евклидова расстояния.
    public float distanceSquared(Vector2Float other)
    {
        return distanceSquared(this, other);
    }

    /// Вычисляет квадрат евклидова расстояния между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Квадрат евклидова расстояния.
    public static float distanceSquared(Vector2Float v1, Vector2Float v2)
    {
        return (float)distanceSquaredDouble(v1, v2);
    }

    /// Вычисляет квадрат расстояния с двойной точностью.
    private static double distanceSquaredDouble(Vector2Float v1, Vector2Float v2)
    {
        var dx = (double)v1.x - v2.x;
        var dy = (double)v1.y - v2.y;

        return dx * dx + dy * dy;
    }

    /// Вычисляет евклидово расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Евклидово расстояние.
    public float distance(Vector2Float other)
    {
        return distance(this, other);
    }

    /// Вычисляет евклидово расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Евклидово расстояние.
    public static float distance(Vector2Float v1, Vector2Float v2)
    {
        return (float)Math.sqrt(distanceSquaredDouble(v1, v2));
    }

    /// Вычисляет манхэттенское расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public float manhattanDistance(Vector2Float other)
    {
        return manhattanDistance(this, other);
    }

    /// Вычисляет манхэттенское расстояние между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Сумма абсолютных разностей соответствующих компонентов.
    public static float manhattanDistance(Vector2Float v1, Vector2Float v2)
    {
        return (float)(
                Math.abs((double)v1.x - v2.x)
                        + Math.abs((double)v1.y - v2.y)
        );
    }

    /// Вычисляет расстояние Чебышёва между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public float chebyshevDistance(Vector2Float other)
    {
        return chebyshevDistance(this, other);
    }

    /// Вычисляет расстояние Чебышёва между двумя векторами.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Максимальная абсолютная разность соответствующих компонентов.
    public static float chebyshevDistance(Vector2Float v1, Vector2Float v2)
    {
        return Math.max(
                Math.abs(v1.x - v2.x),
                Math.abs(v1.y - v2.y)
        );
    }

    /// Вычисляет октильное расстояние между текущим и другим вектором.
    /// @param other Вектор, до которого необходимо вычислить расстояние.
    /// @return Октильное расстояние.
    public float octileDistance(Vector2Float other)
    {
        return octileDistance(this, other);
    }

    /// Вычисляет октильное расстояние между двумя векторами.
    /// Стоимость прямого шага равна 1, диагонального — квадратному корню из 2.
    /// @param v1 Начальная точка.
    /// @param v2 Конечная точка.
    /// @return Октильное расстояние.
    public static float octileDistance(Vector2Float v1, Vector2Float v2)
    {
        var dx = Math.abs((double)v1.x - v2.x);
        var dy = Math.abs((double)v1.y - v2.y);

        return (float)(
                Math.max(dx, dy)
                        + _diagonalFactor * Math.min(dx, dy)
        );
    }

    // ==================== Vector Algebra ====================

    /// Вычисляет скалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Скалярное произведение векторов.
    public float dot(Vector2Float other)
    {
        return dot(this, other);
    }

    /// Вычисляет скалярное произведение двух векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Сумма произведений соответствующих компонентов.
    public static float dot(Vector2Float v1, Vector2Float v2)
    {
        return (float)dotDouble(v1, v2);
    }

    /// Вычисляет скалярное произведение с двойной точностью.
    private static double dotDouble(Vector2Float v1, Vector2Float v2)
    {
        return (double)v1.x * v2.x
                + (double)v1.y * v2.y;
    }

    /// Вычисляет псевдоскалярное произведение текущего и другого вектора.
    /// @param other Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public float cross(Vector2Float other)
    {
        return cross(this, other);
    }

    /// Вычисляет псевдоскалярное произведение двух двумерных векторов.
    /// @param v1 Первый вектор.
    /// @param v2 Второй вектор.
    /// @return Знаковая площадь параллелограмма.
    public static float cross(Vector2Float v1, Vector2Float v2)
    {
        return (float)crossDouble(v1, v2);
    }

    /// Вычисляет псевдоскалярное произведение с двойной точностью.
    private static double crossDouble(Vector2Float v1, Vector2Float v2)
    {
        return (double)v1.x * v2.y
                - (double)v1.y * v2.x;
    }

    /// Вычисляет ортогональную проекцию текущего вектора на другой вектор.
    /// @param other Вектор, на который необходимо выполнить проекцию.
    /// @return Вектор проекции или ZERO, если направление проекции нулевое.
    public Vector2Float project(Vector2Float other)
    {
        var denominator = other.lengthSquaredDouble();

        if (denominator == 0.0)
        {
            return ZERO;
        }

        var factor = dotDouble(this, other) / denominator;

        return new Vector2Float(
                (float)(other.x * factor),
                (float)(other.y * factor)
        );
    }

    /// Вычисляет составляющую текущего вектора, перпендикулярную другому вектору.
    /// @param other Вектор, относительно которого вычисляется перпендикулярная составляющая.
    /// @return Разность текущего вектора и его ортогональной проекции.
    public Vector2Float reject(Vector2Float other)
    {
        var denominator = other.lengthSquaredDouble();

        if (denominator == 0.0)
        {
            return this;
        }

        var factor = dotDouble(this, other) / denominator;

        return new Vector2Float(
                (float)(x - other.x * factor),
                (float)(y - other.y * factor)
        );
    }

    /// Отражает текущий вектор относительно поверхности, заданной нормалью.
    /// Нормаль не обязана быть единичной.
    /// @param normal Ненулевой вектор нормали отражающей поверхности.
    /// @return Новый вектор, являющийся результатом отражения.
    /// @throws IllegalArgumentException Если нормаль является нулевой.
    public Vector2Float reflect(Vector2Float normal)
    {
        var denominator = normal.lengthSquaredDouble();

        if (denominator == 0.0)
        {
            throw new IllegalArgumentException("Invalid normal");
        }

        var factor = 2.0 * dotDouble(this, normal) / denominator;

        return new Vector2Float(
                (float)(x - normal.x * factor),
                (float)(y - normal.y * factor)
        );
    }

    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов против часовой стрелки.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    @Override
    public Vector2Float perpendicularLeft()
    {
        return new Vector2Float(-y, x);
    }

    /// Поворачивает вектор на 90 градусов по часовой стрелке.
    /// @return Новый перпендикулярный вектор с сохранением длины.
    @Override
    public Vector2Float perpendicularRight()
    {
        return new Vector2Float(y, -x);
    }

    /// Поворачивает вектор вокруг начала координат на заданный угол.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param radians Угол поворота в радианах.
    /// @return Новый вектор, являющийся результатом поворота.
    public Vector2Float rotate(float radians)
    {
        var sin = Math.sin(radians);
        var cos = Math.cos(radians);

        return new Vector2Float(
                (float)(x * cos - y * sin),
                (float)(x * sin + y * cos)
        );
    }

    /// Вычисляет угол направления вектора относительно положительной оси X.
    /// @return Угол в радианах в диапазоне от -PI до PI.
    public float angle()
    {
        return (float)Math.atan2(y, x);
    }

    /// Вычисляет незнаковый угол между текущим и другим вектором.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от 0 до PI или NaN для нулевого вектора.
    public float angle(Vector2Float other)
    {
        return Math.abs(signedAngle(other));
    }

    /// Вычисляет знаковый угол поворота от текущего вектора к другому.
    /// Положительный угол соответствует повороту против часовой стрелки.
    /// @param other Вектор, относительно которого необходимо вычислить угол.
    /// @return Угол в радианах от -PI до PI или NaN для нулевого вектора.
    public float signedAngle(Vector2Float other)
    {
        if (isZero() || other.isZero())
        {
            return Float.NaN;
        }

        return (float)Math.atan2(
                crossDouble(this, other),
                dotDouble(this, other)
        );
    }

    // ==================== Interpolation ====================

    /// Выполняет линейную интерполяцию между текущим и другим вектором.
    /// @param other Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public Vector2Float lerp(Vector2Float other, float t)
    {
        return lerp(this, other, t);
    }

    /// Выполняет линейную интерполяцию между двумя векторами.
    /// Значения коэффициента за пределами диапазона от 0 до 1 используются для экстраполяции.
    /// @param v1 Начальный вектор интерполяции.
    /// @param v2 Конечный вектор интерполяции.
    /// @param t Коэффициент интерполяции.
    /// @return Новый вектор, являющийся результатом интерполяции.
    public static Vector2Float lerp(Vector2Float v1, Vector2Float v2, float t)
    {
        if (t == 0f)
        {
            return v1;
        }

        if (t == 1f)
        {
            return v2;
        }

        return new Vector2Float(
                (float)Math.fma((double)v2.x - v1.x, t, v1.x),
                (float)Math.fma((double)v2.y - v1.y, t, v1.y)
        );
    }

    // ==================== Conversion ====================

    /// Преобразует вектор с одинарной точностью в вектор с двойной точностью.
    /// @return Новый вектор с компонентами типа double.
    public Vector2Double toVector2Double()
    {
        return new Vector2Double(x, y);
    }

    /// Преобразует вектор в целочисленный путём отбрасывания дробной части.
    /// @return Новый целочисленный вектор.
    public Vector2Int toVector2Int()
    {
        return new Vector2Int(
                (int)x,
                (int)y
        );
    }

    // ==================== Validation ====================

    /// Проверяет, равны ли все компоненты вектора нулю.
    /// @return true, если вектор является нулевым, иначе false.
    @Override
    public boolean isZero()
    {
        return x == 0f && y == 0f;
    }

    /// Проверяет, являются ли все компоненты вектора конечными числами.
    /// @return true, если компоненты не содержат NaN или бесконечность.
    public boolean isFinite()
    {
        return Float.isFinite(x)
                && Float.isFinite(y);
    }

    /// Сравнивает соответствующие компоненты двух векторов с абсолютной погрешностью.
    /// @param other Вектор, с которым необходимо выполнить сравнение.
    /// @param epsilon Максимальная допустимая абсолютная разность компонентов.
    /// @return true, если разность каждой пары компонентов не превышает погрешность.
    /// @throws IllegalArgumentException Если погрешность отрицательная или не является конечным числом.
    public boolean approximatelyEquals(Vector2Float other, float epsilon)
    {
        if (!Float.isFinite(epsilon) || epsilon < 0f)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }

        return Math.abs((double)x - other.x) <= epsilon
                && Math.abs((double)y - other.y) <= epsilon;
    }
}
