package dev.livingvillages.math.geometry.bounds;

import dev.livingvillages.math.vector.Vector2Double;
import dev.livingvillages.math.vector.Vector2Int;

/// Целочисленная прямоугольная область с включённым минимумом и исключённым максимумом.
/// @param min Минимальная точка по обеим осям включительно.
/// @param max Максимальная точка по обеим осям исключительно.
public record Bounds2Int(
        Vector2Int min,
        Vector2Int max)
        implements Bounds<Bounds2Int, Vector2Int>
{
    /// Пустая область в начале координат.
    public static final Bounds2Int EMPTY =
            new Bounds2Int(Vector2Int.ZERO, Vector2Int.ZERO);

    // region Constructors

    /// Создаёт область по минимальной и максимальной точкам.
    /// @param min Минимальная точка включительно.
    /// @param max Максимальная точка исключительно.
    public Bounds2Int
    {
        if (min.x() > max.x() || min.y() > max.y())
        {
            throw new IllegalArgumentException("Invalid bounds");
        }
    }

    /// Создаёт пустую область в начале координат.
    public Bounds2Int()
    {
        this(Vector2Int.ZERO, Vector2Int.ZERO);
    }

    // endregion

    // region Factory

    /// Создаёт область по минимальной точке и размерам.
    /// @param min Минимальная точка.
    /// @param size Размеры области.
    /// @return Новая область.
    public static Bounds2Int fromMinSize(
            Vector2Int min,
            Vector2Int size)
    {
        if (size.x() < 0 || size.y() < 0)
        {
            throw new IllegalArgumentException("Negative size");
        }

        return new Bounds2Int(
                min,
                addExact(min, size)
        );
    }

    /// Создаёт минимальную область, содержащую все точки.
    /// @param points Массив точек.
    /// @return Новая ограничивающая область.
    public static Bounds2Int fromPoints(Vector2Int... points)
    {
        if (points.length == 0)
        {
            return EMPTY;
        }

        var min = points[0];
        var max = points[0];

        for (var point : points)
        {
            min = min.min(point);
            max = max.max(point);
        }

        return new Bounds2Int(
                min,
                addExact(max, Vector2Int.ONE)
        );
    }

    // endregion

    // region Properties

    /// Возвращает ширину области.
    /// @return Размер по оси X.
    public int width()
    {
        return Math.subtractExact(max.x(), min.x());
    }

    /// Возвращает высоту области.
    /// @return Размер по оси Y.
    public int height()
    {
        return Math.subtractExact(max.y(), min.y());
    }

    /// Возвращает размеры области.
    /// @return Вектор размеров.
    public Vector2Int size()
    {
        return new Vector2Int(width(), height());
    }

    /// Возвращает геометрический центр области.
    /// @return Вектор центральной точки.
    public Vector2Double center()
    {
        return new Vector2Double(
                ((double) min.x() + max.x()) * 0.5,
                ((double) min.y() + max.y()) * 0.5
        );
    }

    /// Возвращает половину размеров области.
    /// @return Вектор полуразмеров.
    public Vector2Double extents()
    {
        return new Vector2Double(
                width() * 0.5,
                height() * 0.5
        );
    }

    /// Возвращает площадь области.
    /// @return Количество ячеек области.
    public long area()
    {
        return (long) width() * height();
    }

    /// Возвращает геометрический периметр области.
    /// @return Суммарная длина сторон.
    public long perimeter()
    {
        return isEmpty()
                ? 0
                : 2L * (width() + (long) height());
    }

    /// Возвращает длину диагонали области.
    /// @return Евклидова длина диагонали.
    public double diagonal()
    {
        return Math.hypot(width(), height());
    }

    /// Возвращает угловые ячейки области.
    /// @return Массив координат угловых ячеек.
    public Vector2Int[] corners()
    {
        if (isEmpty())
        {
            return new Vector2Int[0];
        }

        var last = max.subtract(Vector2Int.ONE);

        return new Vector2Int[]
                {
                        min,
                        new Vector2Int(last.x(), min.y()),
                        new Vector2Int(min.x(), last.y()),
                        last
                };
    }

    // endregion

    // region Validation

    /// Проверяет принадлежность точки области.
    /// @param point Проверяемая точка.
    /// @return true, если область содержит точку.
    @Override
    public boolean contains(Vector2Int point)
    {
        return point.x() >= min.x()
                && point.x() < max.x()
                && point.y() >= min.y()
                && point.y() < max.y();
    }

    /// Проверяет полное содержание другой области.
    /// @param other Проверяемая область.
    /// @return true, если область содержит другую область.
    @Override
    public boolean contains(Bounds2Int other)
    {
        return other.isEmpty()
                || (!isEmpty()
                && other.min.x() >= min.x()
                && other.min.y() >= min.y()
                && other.max.x() <= max.x()
                && other.max.y() <= max.y());
    }

    /// Проверяет пересечение областей.
    /// @param other Проверяемая область.
    /// @return true, если области имеют общие ячейки.
    @Override
    public boolean intersects(Bounds2Int other)
    {
        return !isEmpty()
                && !other.isEmpty()
                && min.x() < other.max.x()
                && max.x() > other.min.x()
                && min.y() < other.max.y()
                && max.y() > other.min.y();
    }

    /// Проверяет соприкосновение границ областей.
    /// @param other Проверяемая область.
    /// @return true, если области соприкасаются без пересечения.
    @Override
    public boolean touches(Bounds2Int other)
    {
        return !isEmpty()
                && !other.isEmpty()
                && !intersects(other)
                && min.x() <= other.max.x()
                && max.x() >= other.min.x()
                && min.y() <= other.max.y()
                && max.y() >= other.min.y();
    }

    /// Проверяет принадлежность точки границе области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится на границе.
    @Override
    public boolean isBorder(Vector2Int point)
    {
        return contains(point)
                && (point.x() == min.x()
                || point.x() == max.x() - 1
                || point.y() == min.y()
                || point.y() == max.y() - 1);
    }

    /// Проверяет принадлежность точки углу области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится в углу.
    @Override
    public boolean isCorner(Vector2Int point)
    {
        return contains(point)
                && (point.x() == min.x()
                || point.x() == max.x() - 1)
                && (point.y() == min.y()
                || point.y() == max.y() - 1);
    }

    /// Проверяет, является ли область пустой.
    /// @return true, если область не содержит ячеек.
    @Override
    public boolean isEmpty()
    {
        return min.x() == max.x()
                || min.y() == max.y();
    }

    /// Проверяет, является ли область квадратом.
    /// @return true, если ширина и высота равны.
    public boolean isSquare()
    {
        return !isEmpty() && width() == height();
    }

    // endregion

    // region Operations

    /// Возвращает область пересечения.
    /// @param other Область для пересечения.
    /// @return Общая область или EMPTY.
    @Override
    public Bounds2Int intersection(Bounds2Int other)
    {
        if (!intersects(other))
        {
            return EMPTY;
        }

        return new Bounds2Int(
                min.max(other.min),
                max.min(other.max)
        );
    }

    /// Объединяет две области.
    /// @param other Область для объединения.
    /// @return Минимальная область, содержащая обе области.
    @Override
    public Bounds2Int union(Bounds2Int other)
    {
        if (isEmpty())
        {
            return other;
        }

        if (other.isEmpty())
        {
            return this;
        }

        return new Bounds2Int(
                min.min(other.min),
                max.max(other.max)
        );
    }

    /// Расширяет область до включения заданной точки.
    /// @param point Точка для включения.
    /// @return Новая ограничивающая область.
    @Override
    public Bounds2Int encapsulate(Vector2Int point)
    {
        return union(fromMinSize(point, Vector2Int.ONE));
    }

    /// Равномерно расширяет область.
    /// @param amount Величина расширения с каждой стороны.
    /// @return Новая расширенная область.
    public Bounds2Int expand(int amount)
    {
        return expand(new Vector2Int(amount, amount));
    }

    /// Расширяет область по каждой оси.
    /// @param amount Вектор расширения с каждой стороны.
    /// @return Новая расширенная область.
    @Override
    public Bounds2Int expand(Vector2Int amount)
    {
        validateAmount(amount);

        return new Bounds2Int(
                subtractExact(min, amount),
                addExact(max, amount)
        );
    }

    /// Равномерно сужает область.
    /// @param amount Величина сужения с каждой стороны.
    /// @return Новая суженная область.
    public Bounds2Int shrink(int amount)
    {
        return shrink(new Vector2Int(amount, amount));
    }

    /// Сужает область по каждой оси.
    /// @param amount Вектор сужения с каждой стороны.
    /// @return Новая суженная область или EMPTY.
    @Override
    public Bounds2Int shrink(Vector2Int amount)
    {
        validateAmount(amount);

        if (2L * amount.x() >= width()
                || 2L * amount.y() >= height())
        {
            return EMPTY;
        }

        return new Bounds2Int(
                addExact(min, amount),
                subtractExact(max, amount)
        );
    }

    /// Перемещает область без изменения размеров.
    /// @param offset Вектор смещения.
    /// @return Новая перемещённая область.
    @Override
    public Bounds2Int translate(Vector2Int offset)
    {
        return new Bounds2Int(
                addExact(min, offset),
                addExact(max, offset)
        );
    }

    // endregion

    // region Distance

    /// Возвращает ближайшую ячейку области.
    /// @param point Исходная точка.
    /// @return Координаты ближайшей ячейки.
    public Vector2Int closestPoint(Vector2Int point)
    {
        if (isEmpty())
        {
            throw new IllegalStateException("Empty bounds");
        }

        return point.clamp(
                min,
                max.subtract(Vector2Int.ONE)
        );
    }

    /// Возвращает квадрат расстояния до ближайшей ячейки.
    /// @param point Исходная точка.
    /// @return Квадрат евклидова расстояния.
    public double distanceSquared(Vector2Int point)
    {
        var closest = closestPoint(point);

        var dx = (double) point.x() - closest.x();
        var dy = (double) point.y() - closest.y();

        return dx * dx + dy * dy;
    }

    /// Возвращает расстояние до ближайшей ячейки.
    /// @param point Исходная точка.
    /// @return Евклидово расстояние.
    public double distance(Vector2Int point)
    {
        return Math.sqrt(distanceSquared(point));
    }

    /// Возвращает квадрат минимального расстояния между ячейками областей.
    /// @param other Другая область.
    /// @return Квадрат минимального расстояния.
    public double distanceSquared(Bounds2Int other)
    {
        if (isEmpty() || other.isEmpty())
        {
            throw new IllegalStateException("Empty bounds");
        }

        var dx = Math.max(0L, Math.max(
                (long) min.x() - other.max.x() + 1,
                (long) other.min.x() - max.x() + 1
        ));

        var dy = Math.max(0L, Math.max(
                (long) min.y() - other.max.y() + 1,
                (long) other.min.y() - max.y() + 1
        ));

        return (double) dx * dx + (double) dy * dy;
    }

    /// Возвращает минимальное расстояние между ячейками областей.
    /// @param other Другая область.
    /// @return Евклидово расстояние.
    public double distance(Bounds2Int other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    // endregion

    // region Internal

    /// Возвращает текущий экземпляр области.
    /// @return Текущая область.
    @Override
    public Bounds2Int self()
    {
        return this;
    }

    /// Складывает векторы с проверкой переполнения.
    /// @param a Первый вектор.
    /// @param b Второй вектор.
    /// @return Результат сложения.
    private static Vector2Int addExact(
            Vector2Int a,
            Vector2Int b)
    {
        return new Vector2Int(
                Math.addExact(a.x(), b.x()),
                Math.addExact(a.y(), b.y())
        );
    }

    /// Вычитает векторы с проверкой переполнения.
    /// @param a Исходный вектор.
    /// @param b Вычитаемый вектор.
    /// @return Результат вычитания.
    private static Vector2Int subtractExact(
            Vector2Int a,
            Vector2Int b)
    {
        return new Vector2Int(
                Math.subtractExact(a.x(), b.x()),
                Math.subtractExact(a.y(), b.y())
        );
    }

    /// Проверяет допустимость величины изменения границ.
    /// @param amount Вектор изменения границ.
    private static void validateAmount(Vector2Int amount)
    {
        if (amount.x() < 0 || amount.y() < 0)
        {
            throw new IllegalArgumentException("Negative amount");
        }
    }

    // endregion
}