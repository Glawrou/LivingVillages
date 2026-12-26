package dev.livingvillages.math.geometry.bounds;

import dev.livingvillages.math.vector.Vector2Int;
import dev.livingvillages.math.vector.Vector3Double;
import dev.livingvillages.math.vector.Vector3Int;

/// Целочисленный параллелепипед с включённым минимумом и исключённым максимумом.
/// @param min Минимальная точка по трём осям включительно.
/// @param max Максимальная точка по трём осям исключительно.
public record Bounds3Int(
        Vector3Int min,
        Vector3Int max)
        implements Bounds<Bounds3Int, Vector3Int>
{
    /// Пустая область в начале координат.
    public static final Bounds3Int EMPTY =
            new Bounds3Int(Vector3Int.ZERO, Vector3Int.ZERO);

    // region Constructors

    /// Создаёт область по минимальной и максимальной точкам.
    /// @param min Минимальная точка включительно.
    /// @param max Максимальная точка исключительно.
    public Bounds3Int
    {
        if (min.x() > max.x()
                || min.y() > max.y()
                || min.z() > max.z())
        {
            throw new IllegalArgumentException("Invalid bounds");
        }
    }

    /// Создаёт пустую область в начале координат.
    public Bounds3Int()
    {
        this(Vector3Int.ZERO, Vector3Int.ZERO);
    }

    // endregion

    // region Factory

    /// Создаёт область по минимальной точке и размерам.
    /// @param min Минимальная точка.
    /// @param size Размеры области.
    /// @return Новая область.
    public static Bounds3Int fromMinSize(
            Vector3Int min,
            Vector3Int size)
    {
        if (size.x() < 0 || size.y() < 0 || size.z() < 0)
        {
            throw new IllegalArgumentException("Negative size");
        }

        return new Bounds3Int(
                min,
                addExact(min, size)
        );
    }

    /// Создаёт минимальную область, содержащую все точки.
    /// @param points Массив точек.
    /// @return Новая ограничивающая область.
    public static Bounds3Int fromPoints(Vector3Int... points)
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

        return new Bounds3Int(
                min,
                addExact(max, Vector3Int.ONE)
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

    /// Возвращает глубину области.
    /// @return Размер по оси Z.
    public int depth()
    {
        return Math.subtractExact(max.z(), min.z());
    }

    /// Возвращает размеры области.
    /// @return Вектор размеров.
    public Vector3Int size()
    {
        return new Vector3Int(width(), height(), depth());
    }

    /// Возвращает геометрический центр области.
    /// @return Вектор центральной точки.
    public Vector3Double center()
    {
        return new Vector3Double(
                ((double) min.x() + max.x()) * 0.5,
                ((double) min.y() + max.y()) * 0.5,
                ((double) min.z() + max.z()) * 0.5
        );
    }

    /// Возвращает половину размеров области.
    /// @return Вектор полуразмеров.
    public Vector3Double extents()
    {
        return new Vector3Double(
                width() * 0.5,
                height() * 0.5,
                depth() * 0.5
        );
    }

    /// Возвращает объём области.
    /// @return Количество ячеек области.
    public long volume()
    {
        if (isEmpty())
        {
            return 0;
        }

        return Math.multiplyExact(
                Math.multiplyExact((long) width(), height()),
                depth()
        );
    }

    /// Возвращает клетку по линейному индексу, где быстрее всего меняется X, затем Z и затем Y.
    /// @param index Индекс клетки от нуля.
    /// @param descendingY true для обхода горизонтальных слоёв от верхнего к нижнему.
    /// @return Целочисленные координаты клетки внутри области.
    /// @throws IndexOutOfBoundsException Если индекс отрицателен или клетка не входит в область.
    /// @throws ArithmeticException Если размер по одной из осей превышает диапазон int.
    public Vector3Int cellAt(long index, boolean descendingY)
    {
        if (index < 0 || isEmpty())
        {
            throw new IndexOutOfBoundsException(Long.toString(index));
        }
        int width = width();
        long layer = (long) width * depth();
        long yOffset = index / layer;
        if (yOffset >= height())
        {
            throw new IndexOutOfBoundsException(Long.toString(index));
        }
        return new Vector3Int(
                min.x() + (int) (index % width),
                descendingY ? max.y() - 1 - (int) yOffset : min.y() + (int) yOffset,
                min.z() + (int) (index % layer / width)
        );
    }

    /// Возвращает площадь поверхности области.
    /// @return Суммарная площадь всех граней.
    public long surfaceArea()
    {
        if (isEmpty())
        {
            return 0;
        }

        var width = (long) width();
        var height = (long) height();
        var depth = (long) depth();

        var xy = width * height;
        var xz = width * depth;
        var yz = height * depth;

        return Math.multiplyExact(
                2L,
                Math.addExact(Math.addExact(xy, xz), yz)
        );
    }

    /// Возвращает длину пространственной диагонали.
    /// @return Евклидова длина диагонали.
    public double diagonal()
    {
        return Math.hypot(
                Math.hypot(width(), height()),
                depth()
        );
    }

    /// Возвращает угловые ячейки области.
    /// @return Массив координат угловых ячеек.
    public Vector3Int[] corners()
    {
        if (isEmpty())
        {
            return new Vector3Int[0];
        }

        var last = max.subtract(Vector3Int.ONE);

        return new Vector3Int[]
                {
                        min,
                        new Vector3Int(last.x(), min.y(), min.z()),
                        new Vector3Int(min.x(), last.y(), min.z()),
                        new Vector3Int(min.x(), min.y(), last.z()),
                        new Vector3Int(last.x(), last.y(), min.z()),
                        new Vector3Int(last.x(), min.y(), last.z()),
                        new Vector3Int(min.x(), last.y(), last.z()),
                        last
                };
    }

    // endregion

    // region Validation

    /// Проверяет принадлежность точки области.
    /// @param point Проверяемая точка.
    /// @return true, если область содержит точку.
    @Override
    public boolean contains(Vector3Int point)
    {
        return point.x() >= min.x()
                && point.x() < max.x()
                && point.y() >= min.y()
                && point.y() < max.y()
                && point.z() >= min.z()
                && point.z() < max.z();
    }

    /// Проверяет полное содержание другой области.
    /// @param other Проверяемая область.
    /// @return true, если область содержит другую область.
    @Override
    public boolean contains(Bounds3Int other)
    {
        return other.isEmpty()
                || (!isEmpty()
                && other.min.x() >= min.x()
                && other.min.y() >= min.y()
                && other.min.z() >= min.z()
                && other.max.x() <= max.x()
                && other.max.y() <= max.y()
                && other.max.z() <= max.z());
    }

    /// Проверяет пересечение областей.
    /// @param other Проверяемая область.
    /// @return true, если области имеют общие ячейки.
    @Override
    public boolean intersects(Bounds3Int other)
    {
        return !isEmpty()
                && !other.isEmpty()
                && min.x() < other.max.x()
                && max.x() > other.min.x()
                && min.y() < other.max.y()
                && max.y() > other.min.y()
                && min.z() < other.max.z()
                && max.z() > other.min.z();
    }

    /// Проверяет соприкосновение границ областей.
    /// @param other Проверяемая область.
    /// @return true, если области соприкасаются без пересечения.
    @Override
    public boolean touches(Bounds3Int other)
    {
        return !isEmpty()
                && !other.isEmpty()
                && !intersects(other)
                && min.x() <= other.max.x()
                && max.x() >= other.min.x()
                && min.y() <= other.max.y()
                && max.y() >= other.min.y()
                && min.z() <= other.max.z()
                && max.z() >= other.min.z();
    }

    /// Проверяет принадлежность точки границе области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится на границе.
    @Override
    public boolean isBorder(Vector3Int point)
    {
        return contains(point) && borderAxes(point) >= 1;
    }

    /// Проверяет принадлежность точки ребру области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится на ребре или в углу.
    public boolean isEdge(Vector3Int point)
    {
        return contains(point) && borderAxes(point) >= 2;
    }

    /// Проверяет принадлежность точки углу области.
    /// @param point Проверяемая точка.
    /// @return true, если точка находится в углу.
    @Override
    public boolean isCorner(Vector3Int point)
    {
        return contains(point) && borderAxes(point) == 3;
    }

    /// Проверяет, является ли область пустой.
    /// @return true, если область не содержит ячеек.
    @Override
    public boolean isEmpty()
    {
        return min.x() == max.x()
                || min.y() == max.y()
                || min.z() == max.z();
    }

    /// Проверяет, является ли область кубом.
    /// @return true, если все размеры области равны.
    public boolean isCube()
    {
        if (isEmpty())
        {
            return false;
        }

        var width = width();

        return width == height() && width == depth();
    }

    // endregion

    // region Operations

    /// Возвращает область пересечения.
    /// @param other Область для пересечения.
    /// @return Общая область или EMPTY.
    @Override
    public Bounds3Int intersection(Bounds3Int other)
    {
        if (!intersects(other))
        {
            return EMPTY;
        }

        return new Bounds3Int(
                min.max(other.min),
                max.min(other.max)
        );
    }

    /// Объединяет две области.
    /// @param other Область для объединения.
    /// @return Минимальная область, содержащая обе области.
    @Override
    public Bounds3Int union(Bounds3Int other)
    {
        if (isEmpty())
        {
            return other;
        }

        if (other.isEmpty())
        {
            return this;
        }

        return new Bounds3Int(
                min.min(other.min),
                max.max(other.max)
        );
    }

    /// Расширяет область до включения заданной точки.
    /// @param point Точка для включения.
    /// @return Новая ограничивающая область.
    @Override
    public Bounds3Int encapsulate(Vector3Int point)
    {
        return union(fromMinSize(point, Vector3Int.ONE));
    }

    /// Равномерно расширяет область.
    /// @param amount Величина расширения с каждой стороны.
    /// @return Новая расширенная область.
    public Bounds3Int expand(int amount)
    {
        return expand(new Vector3Int(amount, amount, amount));
    }

    /// Расширяет область по каждой оси.
    /// @param amount Вектор расширения с каждой стороны.
    /// @return Новая расширенная область.
    @Override
    public Bounds3Int expand(Vector3Int amount)
    {
        validateAmount(amount);

        return new Bounds3Int(
                subtractExact(min, amount),
                addExact(max, amount)
        );
    }

    /// Равномерно сужает область.
    /// @param amount Величина сужения с каждой стороны.
    /// @return Новая суженная область.
    public Bounds3Int shrink(int amount)
    {
        return shrink(new Vector3Int(amount, amount, amount));
    }

    /// Сужает область по каждой оси.
    /// @param amount Вектор сужения с каждой стороны.
    /// @return Новая суженная область или EMPTY.
    @Override
    public Bounds3Int shrink(Vector3Int amount)
    {
        validateAmount(amount);

        if (2L * amount.x() >= width()
                || 2L * amount.y() >= height()
                || 2L * amount.z() >= depth())
        {
            return EMPTY;
        }

        return new Bounds3Int(
                addExact(min, amount),
                subtractExact(max, amount)
        );
    }

    /// Перемещает область без изменения размеров.
    /// @param offset Вектор смещения.
    /// @return Новая перемещённая область.
    @Override
    public Bounds3Int translate(Vector3Int offset)
    {
        return new Bounds3Int(
                addExact(min, offset),
                addExact(max, offset)
        );
    }

    // endregion

    // region Distance

    /// Возвращает ближайшую ячейку области.
    /// @param point Исходная точка.
    /// @return Координаты ближайшей ячейки.
    public Vector3Int closestPoint(Vector3Int point)
    {
        if (isEmpty())
        {
            throw new IllegalStateException("Empty bounds");
        }

        return point.clamp(
                min,
                max.subtract(Vector3Int.ONE)
        );
    }

    /// Возвращает квадрат расстояния до ближайшей ячейки.
    /// @param point Исходная точка.
    /// @return Квадрат евклидова расстояния.
    public double distanceSquared(Vector3Int point)
    {
        var closest = closestPoint(point);

        var dx = (double) point.x() - closest.x();
        var dy = (double) point.y() - closest.y();
        var dz = (double) point.z() - closest.z();

        return dx * dx + dy * dy + dz * dz;
    }

    /// Возвращает расстояние до ближайшей ячейки.
    /// @param point Исходная точка.
    /// @return Евклидово расстояние.
    public double distance(Vector3Int point)
    {
        return Math.sqrt(distanceSquared(point));
    }

    /// Возвращает квадрат минимального расстояния между ячейками областей.
    /// @param other Другая область.
    /// @return Квадрат минимального расстояния.
    public double distanceSquared(Bounds3Int other)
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

        var dz = Math.max(0L, Math.max(
                (long) min.z() - other.max.z() + 1,
                (long) other.min.z() - max.z() + 1
        ));

        return (double) dx * dx
                + (double) dy * dy
                + (double) dz * dz;
    }

    /// Возвращает минимальное расстояние между ячейками областей.
    /// @param other Другая область.
    /// @return Евклидово расстояние.
    public double distance(Bounds3Int other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    // endregion

    // region Projection

    /// Проецирует область на плоскость XY.
    /// @return Двумерная область.
    public Bounds2Int toXY()
    {
        if (isEmpty())
        {
            return Bounds2Int.EMPTY;
        }

        return new Bounds2Int(
                new Vector2Int(min.x(), min.y()),
                new Vector2Int(max.x(), max.y())
        );
    }

    /// Проецирует область на плоскость XZ.
    /// @return Двумерная область.
    public Bounds2Int toXZ()
    {
        if (isEmpty())
        {
            return Bounds2Int.EMPTY;
        }

        return new Bounds2Int(
                new Vector2Int(min.x(), min.z()),
                new Vector2Int(max.x(), max.z())
        );
    }

    /// Проецирует область на плоскость YZ.
    /// @return Двумерная область.
    public Bounds2Int toYZ()
    {
        if (isEmpty())
        {
            return Bounds2Int.EMPTY;
        }

        return new Bounds2Int(
                new Vector2Int(min.y(), min.z()),
                new Vector2Int(max.y(), max.z())
        );
    }

    // endregion

    // region Internal

    /// Возвращает текущий экземпляр области.
    /// @return Текущая область.
    @Override
    public Bounds3Int self()
    {
        return this;
    }

    /// Возвращает количество осей, по которым точка находится на границе.
    /// @param point Проверяемая точка.
    /// @return Количество граничных осей.
    private int borderAxes(Vector3Int point)
    {
        var count = 0;

        if (point.x() == min.x() || point.x() == max.x() - 1)
        {
            count++;
        }

        if (point.y() == min.y() || point.y() == max.y() - 1)
        {
            count++;
        }

        if (point.z() == min.z() || point.z() == max.z() - 1)
        {
            count++;
        }

        return count;
    }

    /// Складывает векторы с проверкой переполнения.
    /// @param a Первый вектор.
    /// @param b Второй вектор.
    /// @return Результат сложения.
    private static Vector3Int addExact(
            Vector3Int a,
            Vector3Int b)
    {
        return new Vector3Int(
                Math.addExact(a.x(), b.x()),
                Math.addExact(a.y(), b.y()),
                Math.addExact(a.z(), b.z())
        );
    }

    /// Вычитает векторы с проверкой переполнения.
    /// @param a Исходный вектор.
    /// @param b Вычитаемый вектор.
    /// @return Результат вычитания.
    private static Vector3Int subtractExact(
            Vector3Int a,
            Vector3Int b)
    {
        return new Vector3Int(
                Math.subtractExact(a.x(), b.x()),
                Math.subtractExact(a.y(), b.y()),
                Math.subtractExact(a.z(), b.z())
        );
    }

    /// Проверяет допустимость величины изменения границ.
    /// @param amount Вектор изменения границ.
    private static void validateAmount(Vector3Int amount)
    {
        if (amount.x() < 0 || amount.y() < 0 || amount.z() < 0)
        {
            throw new IllegalArgumentException("Negative amount");
        }
    }

    // endregion
}
