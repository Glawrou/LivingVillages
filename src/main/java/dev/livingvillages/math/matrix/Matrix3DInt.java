
package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;
import java.util.Arrays;

/// Изменяемая трёхмерная матрица на основе одномерного массива int.
/// Ячейки располагаются последовательно вдоль осей X, Z и Y.
/// Высота вычисляется по длине массива, ширине и глубине матрицы.
/// Поддерживает знаковые и беззнаковые значения, арифметические,
/// побитовые, статистические и геометрические операции,
/// работу с линиями, плоскостями и объёмными областями.
/// Арифметические операции допускают циклическое переполнение int.
public final class Matrix3DInt
{
    private final int _width;
    private final int _depth;
    private final int[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    public Matrix3DInt(int width, int height, int depth)
    {
        _cells = new int[calculateLength(width, height, depth)];
        _width = width;
        _depth = depth;
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param value Начальное значение ячеек.
    public Matrix3DInt(int width, int height, int depth, int value)
    {
        this(width, height, depth);

        if (value != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param cells Исходный массив значений.
    public Matrix3DInt(int width, int height, int depth, int[] cells)
    {
        if (cells.length != calculateLength(width, height, depth))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _width = width;
        _depth = depth;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix3DInt(Matrix3DInt other)
    {
        _width = other._width;
        _depth = other._depth;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix3DInt(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix3DInt(Vector3Int size, int value)
    {
        this(size.x(), size.y(), size.z(), value);
    }

    /// Возвращает ширину матрицы.
    /// @return Количество ячеек по оси X.
    public int width()
    {
        return _width;
    }

    /// Возвращает высоту матрицы.
    /// @return Количество ячеек по оси Y.
    public int height()
    {
        return _cells.length / layerSize();
    }

    /// Возвращает глубину матрицы.
    /// @return Количество ячеек по оси Z.
    public int depth()
    {
        return _depth;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    public Vector3Int size()
    {
        return new Vector3Int(_width, height(), _depth);
    }

    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество ячеек.
    public int length()
    {
        return _cells.length;
    }

    /// Возвращает количество ячеек горизонтального слоя XZ.
    /// @return Размер горизонтального слоя.
    public int layerSize()
    {
        return _width * _depth;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Линейный индекс ячейки.
    public int index(int x, int y, int z)
    {
        checkBounds(x, y, z);

        return indexUnchecked(x, y, z);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Координаты ячейки.
    /// @return Линейный индекс ячейки.
    public int index(Vector3Int position)
    {
        return index(position.x(), position.y(), position.z());
    }

    /// Преобразует координаты в индекс без проверки границ.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Линейный индекс ячейки.
    public int indexUnchecked(int x, int y, int z)
    {
        return (y * _depth + z) * _width + x;
    }

    /// Возвращает координату X по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси X.
    public int x(int index)
    {
        checkIndex(index);

        return index % _width;
    }

    /// Возвращает координату Y по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Y.
    public int y(int index)
    {
        checkIndex(index);

        return index / layerSize();
    }

    /// Возвращает координату Z по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Z.
    public int z(int index)
    {
        checkIndex(index);

        return index / _width % _depth;
    }

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
    public Vector3Int position(int index)
    {
        checkIndex(index);

        var row = index / _width;
        var y = row / _depth;
        var z = row - y * _depth;
        var x = index - row * _width;

        return new Vector3Int(x, y, z);
    }

    /// Возвращает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public int get(int x, int y, int z)
    {
        return _cells[index(x, y, z)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public int get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение ячейки.
    public int get(int index)
    {
        return _cells[index];
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение от 0 до 4294967295.
    public long getUnsigned(int x, int y, int z)
    {
        return Integer.toUnsignedLong(_cells[index(x, y, z)]);
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Беззнаковое значение.
    public long getUnsigned(Vector3Int position)
    {
        return getUnsigned(position.x(), position.y(), position.z());
    }

    /// Возвращает беззнаковое значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Беззнаковое значение.
    public long getUnsigned(int index)
    {
        return Integer.toUnsignedLong(_cells[index]);
    }

    /// Возвращает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public int getUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)];
    }

    /// Возвращает беззнаковое значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Беззнаковое значение.
    public long getUnsignedUnchecked(int x, int y, int z)
    {
        return Integer.toUnsignedLong(
                _cells[indexUnchecked(x, y, z)]
        );
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public int getOrDefault(int x, int y, int z, int defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public int getOrDefault(Vector3Int position, int defaultValue)
    {
        return getOrDefault(
                position.x(),
                position.y(),
                position.z(),
                defaultValue
        );
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение.
    public void set(int x, int y, int z, int value)
    {
        _cells[index(x, y, z)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение.
    public void set(Vector3Int position, int value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение.
    public void set(int index, int value)
    {
        _cells[index] = value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Значение от 0 до 4294967295.
    public void setUnsigned(int x, int y, int z, long value)
    {
        checkUnsigned(value);

        _cells[index(x, y, z)] = (int)value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое беззнаковое значение.
    public void setUnsigned(Vector3Int position, long value)
    {
        setUnsigned(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает беззнаковое значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое беззнаковое значение.
    public void setUnsigned(int index, long value)
    {
        checkUnsigned(value);

        _cells[index] = (int)value;
    }

    /// Устанавливает значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, int z, int value)
    {
        _cells[indexUnchecked(x, y, z)] = value;
    }

    /// Устанавливает беззнаковое значение без проверки координат и диапазона.
    /// Сохраняет младшие 32 бита переданного значения.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение.
    public void setUnsignedUnchecked(int x, int y, int z, long value)
    {
        _cells[indexUnchecked(x, y, z)] = (int)value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, int value)
    {
        if (!contains(x, y, z))
        {
            return false;
        }

        setUnchecked(x, y, z, value);

        return true;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param position Координаты ячейки.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(Vector3Int position, int value)
    {
        return trySet(position.x(), position.y(), position.z(), value);
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public int getAndSet(int index, int value)
    {
        var previous = _cells[index];

        _cells[index] = value;

        return previous;
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public int getAndSet(int x, int y, int z, int value)
    {
        return getAndSet(index(x, y, z), value);
    }

    /// Прибавляет значение к одной ячейке.
    /// @param index Линейный индекс ячейки.
    /// @param value Прибавляемое значение.
    public void addAt(int index, int value)
    {
        _cells[index] += value;
    }

    /// Прибавляет значение к одной ячейке.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, int z, int value)
    {
        _cells[index(x, y, z)] += value;
    }

    /// Вычитает значение из одной ячейки.
    /// @param index Линейный индекс ячейки.
    /// @param value Вычитаемое значение.
    public void subtractAt(int index, int value)
    {
        _cells[index] -= value;
    }

    /// Вычитает значение из одной ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Вычитаемое значение.
    public void subtractAt(int x, int y, int z, int value)
    {
        _cells[index(x, y, z)] -= value;
    }

    /// Обменивает значения двух ячеек.
    /// @param first Линейный индекс первой ячейки.
    /// @param second Линейный индекс второй ячейки.
    public void swap(int first, int second)
    {
        var value = _cells[first];
        var other = _cells[second];

        _cells[first] = other;
        _cells[second] = value;
    }

    /// Обменивает значения двух ячеек.
    /// @param first Координаты первой ячейки.
    /// @param second Координаты второй ячейки.
    public void swap(Vector3Int first, Vector3Int second)
    {
        swap(index(first), index(second));
    }

    /// Обменивает значения двух ячеек.
    /// @param firstX Координата X первой ячейки.
    /// @param firstY Координата Y первой ячейки.
    /// @param firstZ Координата Z первой ячейки.
    /// @param secondX Координата X второй ячейки.
    /// @param secondY Координата Y второй ячейки.
    /// @param secondZ Координата Z второй ячейки.
    public void swap(
            int firstX, int firstY, int firstZ,
            int secondX, int secondY, int secondZ)
    {
        swap(
                index(firstX, firstY, firstZ),
                index(secondX, secondY, secondZ)
        );
    }

    /// Заполняет матрицу заданным значением.
    /// @param value Значение заполнения.
    public void fill(int value)
    {
        Arrays.fill(_cells, value);
    }

    /// Заполняет матрицу беззнаковым значением.
    /// @param value Значение от 0 до 4294967295.
    public void fillUnsigned(long value)
    {
        checkUnsigned(value);

        Arrays.fill(_cells, (int)value);
    }

    /// Обнуляет все ячейки матрицы.
    public void clear()
    {
        Arrays.fill(_cells, 0);
    }

    /// Обнуляет одну ячейку.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    public void clear(int x, int y, int z)
    {
        _cells[index(x, y, z)] = 0;
    }

    /// Заполняет линию вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineX(int y, int z, int value)
    {
        var offset = index(0, y, z);

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, int value)
    {
        var offset = index(x, 0, z);
        var stride = layerSize();
        var height = height();

        for (var y = 0; y < height; y++)
        {
            _cells[offset + y * stride] = value;
        }
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, int value)
    {
        var offset = index(x, y, 0);

        for (var z = 0; z < _depth; z++)
        {
            _cells[offset + z * _width] = value;
        }
    }

    /// Заполняет плоскость XY.
    /// @param z Координата плоскости по оси Z.
    /// @param value Значение заполнения.
    public void fillPlaneXY(int z, int value)
    {
        checkZ(z);

        var stride = layerSize();
        var offset = z * _width;
        var height = height();

        for (var y = 0; y < height; y++)
        {
            var start = offset + y * stride;

            Arrays.fill(_cells, start, start + _width, value);
        }
    }

    /// Заполняет горизонтальную плоскость XZ.
    /// @param y Координата плоскости по оси Y.
    /// @param value Значение заполнения.
    public void fillPlaneXZ(int y, int value)
    {
        checkY(y);

        var stride = layerSize();
        var offset = y * stride;

        Arrays.fill(_cells, offset, offset + stride, value);
    }

    /// Заполняет плоскость YZ.
    /// @param x Координата плоскости по оси X.
    /// @param value Значение заполнения.
    public void fillPlaneYZ(int x, int value)
    {
        checkX(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную трёхмерную область.
    /// Использует непрерывное заполнение массива при совпадении размеров слоёв.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @param value Значение заполнения.
    public void fillRegion(
            int x, int y, int z,
            int width, int height, int depth,
            int value)
    {
        checkRegion(x, y, z, width, height, depth);

        var offset = indexUnchecked(x, y, z);
        var stride = layerSize();

        if (width == _width && depth == _depth)
        {
            Arrays.fill(
                    _cells,
                    offset,
                    offset + height * stride,
                    value
            );

            return;
        }

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * stride;

                Arrays.fill(_cells, start, start + count, value);
            }

            return;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layer = offset + dy * stride;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layer + dz * _width;

                Arrays.fill(_cells, start, start + width, value);
            }
        }
    }

    /// Заполняет прямоугольную трёхмерную область.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(Vector3Int position, Vector3Int size, int value)
    {
        fillRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z(),
                value
        );
    }

    /// Обнуляет прямоугольную трёхмерную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    public void clearRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        fillRegion(x, y, z, width, height, depth, 0);
    }

    /// Заполняет внешнюю поверхность матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(int value)
    {
        var height = height();

        if (_width <= 2 || height <= 2 || _depth <= 2)
        {
            fill(value);

            return;
        }

        var stride = layerSize();
        var lastLayer = _cells.length - stride;

        Arrays.fill(_cells, 0, stride, value);
        Arrays.fill(_cells, lastLayer, _cells.length, value);

        for (var y = 1; y < height - 1; y++)
        {
            var offset = y * stride;
            var lastRow = offset + stride - _width;

            Arrays.fill(_cells, offset, offset + _width, value);
            Arrays.fill(_cells, lastRow, lastRow + _width, value);

            for (var z = 1; z < _depth - 1; z++)
            {
                var row = offset + z * _width;

                _cells[row] = value;
                _cells[row + _width - 1] = value;
            }
        }
    }

    /// Заполняет рёбра матрицы.
    /// @param value Значение заполнения.
    public void fillEdges(int value)
    {
        var lastX = _width - 1;
        var lastY = height() - 1;
        var lastZ = _depth - 1;

        fillLineX(0, 0, value);
        fillLineX(0, lastZ, value);
        fillLineX(lastY, 0, value);
        fillLineX(lastY, lastZ, value);

        fillLineY(0, 0, value);
        fillLineY(lastX, 0, value);
        fillLineY(0, lastZ, value);
        fillLineY(lastX, lastZ, value);

        fillLineZ(0, 0, value);
        fillLineZ(lastX, 0, value);
        fillLineZ(0, lastY, value);
        fillLineZ(lastX, lastY, value);
    }

    /// Заполняет угловые ячейки матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(int value)
    {
        var lastX = _width - 1;
        var lastY = height() - 1;
        var lastZ = _depth - 1;

        setUnchecked(0, 0, 0, value);
        setUnchecked(lastX, 0, 0, value);
        setUnchecked(0, lastY, 0, value);
        setUnchecked(lastX, lastY, 0, value);

        setUnchecked(0, 0, lastZ, value);
        setUnchecked(lastX, 0, lastZ, value);
        setUnchecked(0, lastY, lastZ, value);
        setUnchecked(lastX, lastY, lastZ, value);
    }

    /// Заполняет главную пространственную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(int value)
    {
        var count = Math.min(_width, Math.min(height(), _depth));

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(i, i, i)] = value;
        }
    }

    /// Заменяет все вхождения заданного значения.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество совпадений.
    public int replace(int oldValue, int newValue)
    {
        if (oldValue == newValue)
        {
            return count(oldValue);
        }

        var count = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            if (_cells[i] == oldValue)
            {
                _cells[i] = newValue;
                count++;
            }
        }

        return count;
    }

    /// Возвращает независимую копию линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public int[] getLineX(int y, int z)
    {
        var offset = index(0, y, z);

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает независимую копию линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public int[] getLineY(int x, int z)
    {
        var result = new int[height()];

        copyLineY(x, z, result, 0);

        return result;
    }

    /// Возвращает независимую копию линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Массив значений линии.
    public int[] getLineZ(int x, int y)
    {
        var result = new int[_depth];

        copyLineZ(x, y, result, 0);

        return result;
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineX(int y, int z, int[] destination, int offset)
    {
        System.arraycopy(
                _cells,
                index(0, y, z),
                destination,
                offset,
                _width
        );
    }

    /// Копирует линию Y в существующий массив.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineY(int x, int z, int[] destination, int offset)
    {
        var start = index(x, 0, z);
        var height = height();
        var stride = layerSize();

        checkArrayRange(destination, offset, height);

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[start + y * stride];
        }
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineZ(int x, int y, int[] destination, int offset)
    {
        var start = index(x, y, 0);

        checkArrayRange(destination, offset, _depth);

        for (var z = 0; z < _depth; z++)
        {
            destination[offset + z] = _cells[start + z * _width];
        }
    }

    /// Заменяет значения линии X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineX(int y, int z, int[] values)
    {
        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        copyLineXFrom(y, z, values, 0);
    }

    /// Заменяет значения линии Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineY(int x, int z, int[] values)
    {
        if (values.length != height())
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        copyLineYFrom(x, z, values, 0);
    }

    /// Заменяет значения линии Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param values Новые значения линии.
    public void setLineZ(int x, int y, int[] values)
    {
        if (values.length != _depth)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        copyLineZFrom(x, y, values, 0);
    }

    /// Копирует часть массива в линию X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineXFrom(int y, int z, int[] source, int offset)
    {
        System.arraycopy(
                source,
                offset,
                _cells,
                index(0, y, z),
                _width
        );
    }

    /// Копирует часть массива в линию Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineYFrom(int x, int z, int[] source, int offset)
    {
        var start = index(x, 0, z);
        var height = height();
        var stride = layerSize();

        checkArrayRange(source, offset, height);

        for (var y = 0; y < height; y++)
        {
            _cells[start + y * stride] = source[offset + y];
        }
    }

    /// Копирует часть массива в линию Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineZFrom(int x, int y, int[] source, int offset)
    {
        var start = index(x, y, 0);

        checkArrayRange(source, offset, _depth);

        for (var z = 0; z < _depth; z++)
        {
            _cells[start + z * _width] = source[offset + z];
        }
    }

    /// Возвращает независимую копию плоскости XY.
    /// @param z Координата плоскости по оси Z.
    /// @return Двумерная матрица с осями X и Y.
    public Matrix2DInt getPlaneXY(int z)
    {
        checkZ(z);

        var height = height();
        var result = new Matrix2DInt(_width, height);
        var stride = layerSize();
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            result.copyRowFrom(y, _cells, offset + y * stride);
        }

        return result;
    }

    /// Возвращает независимую копию плоскости XZ.
    /// @param y Координата плоскости по оси Y.
    /// @return Двумерная матрица с осями X и Z.
    public Matrix2DInt getPlaneXZ(int y)
    {
        checkY(y);

        var result = new Matrix2DInt(_width, _depth);

        result.copyFrom(_cells, y * layerSize());

        return result;
    }

    /// Возвращает независимую копию плоскости YZ.
    /// @param x Координата плоскости по оси X.
    /// @return Двумерная матрица с осями Y и Z.
    public Matrix2DInt getPlaneYZ(int x)
    {
        checkX(x);

        var height = height();
        var stride = layerSize();
        var result = new Matrix2DInt(height, _depth);

        for (var z = 0; z < _depth; z++)
        {
            var offset = z * _width + x;
            var target = z * height;

            for (var y = 0; y < height; y++)
            {
                result.set(target + y, _cells[offset + y * stride]);
            }
        }

        return result;
    }

    /// Заменяет содержимое плоскости XY.
    /// @param z Координата плоскости по оси Z.
    /// @param values Исходная двумерная матрица.
    public void setPlaneXY(int z, Matrix2DInt values)
    {
        checkZ(z);

        var height = height();

        if (values.width() != _width || values.height() != height)
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        var stride = layerSize();
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            values.copyRow(y, _cells, offset + y * stride);
        }
    }

    /// Заменяет содержимое плоскости XZ.
    /// @param y Координата плоскости по оси Y.
    /// @param values Исходная двумерная матрица.
    public void setPlaneXZ(int y, Matrix2DInt values)
    {
        checkY(y);

        if (values.width() != _width || values.height() != _depth)
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        values.copyTo(_cells, y * layerSize());
    }

    /// Заменяет содержимое плоскости YZ.
    /// @param x Координата плоскости по оси X.
    /// @param values Исходная двумерная матрица.
    public void setPlaneYZ(int x, Matrix2DInt values)
    {
        checkX(x);

        var height = height();

        if (values.width() != height || values.height() != _depth)
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        var stride = layerSize();

        for (var z = 0; z < _depth; z++)
        {
            var offset = z * _width + x;
            var source = z * height;

            for (var y = 0; y < height; y++)
            {
                _cells[offset + y * stride] = values.get(source + y);
            }
        }
    }

    /// Обменивает две плоскости XY.
    /// @param first Координата Z первой плоскости.
    /// @param second Координата Z второй плоскости.
    public void swapPlanesXY(int first, int second)
    {
        checkZ(first);
        checkZ(second);

        if (first == second)
        {
            return;
        }

        var height = height();
        var stride = layerSize();
        var firstOffset = first * _width;
        var secondOffset = second * _width;

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            swapRanges(
                    offset + firstOffset,
                    offset + secondOffset,
                    _width
            );
        }
    }

    /// Обменивает две плоскости XZ.
    /// @param first Координата Y первой плоскости.
    /// @param second Координата Y второй плоскости.
    public void swapPlanesXZ(int first, int second)
    {
        checkY(first);
        checkY(second);

        if (first != second)
        {
            var stride = layerSize();

            swapRanges(first * stride, second * stride, stride);
        }
    }

    /// Обменивает две плоскости YZ.
    /// @param first Координата X первой плоскости.
    /// @param second Координата X второй плоскости.
    public void swapPlanesYZ(int first, int second)
    {
        checkX(first);
        checkX(second);

        if (first == second)
        {
            return;
        }

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            swap(offset + first, offset + second);
        }
    }

    /// Прибавляет скаляр ко всем ячейкам.
    /// @param value Прибавляемое значение.
    public void add(int value)
    {
        if (value == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += value;
        }
    }

    /// Покомпонентно складывает матрицы.
    /// @param other Прибавляемая матрица.
    public void add(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += cells[i];
        }
    }

    /// Вычитает скаляр из всех ячеек.
    /// @param value Вычитаемое значение.
    public void subtract(int value)
    {
        if (value == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= value;
        }
    }

    /// Покомпонентно вычитает матрицы.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= cells[i];
        }
    }

    /// Умножает все ячейки на скаляр.
    /// @param value Множитель.
    public void multiply(int value)
    {
        if (value == 0)
        {
            clear();

            return;
        }

        if (value == 1)
        {
            return;
        }

        if (value == -1)
        {
            negate();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= value;
        }
    }

    /// Покомпонентно умножает матрицы.
    /// @param other Матрица множителей.
    public void multiplyElements(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= cells[i];
        }
    }

    /// Покомпонентно умножает матрицы.
    /// @param other Матрица множителей.
    public void multiply(Matrix3DInt other)
    {
        multiplyElements(other);
    }

    /// Делит все ячейки на скаляр с округлением к нулю.
    /// @param value Делитель.
    /// @throws ArithmeticException При делении на ноль.
    public void divide(int value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero");
        }

        if (value == 1)
        {
            return;
        }

        if (value == -1)
        {
            negate();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= value;
        }
    }

    /// Покомпонентно делит матрицы.
    /// Проверяет все делители до изменения содержимого.
    /// @param other Матрица делителей.
    /// @throws ArithmeticException При наличии нулевого делителя.
    public void divide(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var value : cells)
        {
            if (value == 0)
            {
                throw new ArithmeticException("Division by zero");
            }
        }

        if (other == this)
        {
            fill(1);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= cells[i];
        }
    }

    /// Делит беззнаковые значения ячеек на скаляр.
    /// @param value Беззнаковый делитель.
    public void divideUnsigned(long value)
    {
        checkUnsigned(value);

        if (value == 0)
        {
            throw new ArithmeticException("Division by zero");
        }

        if (value == 1)
        {
            return;
        }

        var divisor = (int)value;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.divideUnsigned(_cells[i], divisor);
        }
    }

    /// Покомпонентно делит беззнаковые значения матриц.
    /// @param other Матрица беззнаковых делителей.
    public void divideUnsigned(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var value : cells)
        {
            if (value == 0)
            {
                throw new ArithmeticException("Division by zero");
            }
        }

        if (other == this)
        {
            fill(1);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.divideUnsigned(_cells[i], cells[i]);
        }
    }

    /// Делит все ячейки с округлением вниз.
    /// @param value Делитель.
    public void floorDivide(int value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero");
        }

        if (value == 1)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.floorDiv(_cells[i], value);
        }
    }

    /// Заменяет значения остатками от деления.
    /// @param value Делитель.
    public void remainder(int value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero");
        }

        if (value == 1 || value == -1)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] %= value;
        }
    }

    /// Заменяет значения беззнаковыми остатками от деления.
    /// @param value Беззнаковый делитель.
    public void remainderUnsigned(long value)
    {
        checkUnsigned(value);

        if (value == 0)
        {
            throw new ArithmeticException("Division by zero");
        }

        if (value == 1)
        {
            clear();

            return;
        }

        var divisor = (int)value;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.remainderUnsigned(_cells[i], divisor);
        }
    }

    /// Заменяет значения неотрицательными остатками от деления.
    /// @param modulus Положительный модуль.
    public void modulo(int modulus)
    {
        if (modulus <= 0)
        {
            throw new IllegalArgumentException("Invalid modulus");
        }

        if (modulus == 1)
        {
            clear();

            return;
        }

        if ((modulus & (modulus - 1)) == 0)
        {
            and(modulus - 1);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.floorMod(_cells[i], modulus);
        }
    }

    /// Умножает все значения на скаляр и прибавляет смещение.
    /// @param multiplier Множитель.
    /// @param offset Прибавляемое значение.
    public void multiplyAdd(int multiplier, int offset)
    {
        if (multiplier == 0)
        {
            fill(offset);

            return;
        }

        if (multiplier == 1)
        {
            add(offset);

            return;
        }

        if (offset == 0)
        {
            multiply(multiplier);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = _cells[i] * multiplier + offset;
        }
    }

    /// Инвертирует знаки всех ячеек.
    /// Integer.MIN_VALUE остаётся неизменным вследствие переполнения.
    public void negate()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = -_cells[i];
        }
    }

    /// Заменяет значения их абсолютными величинами.
    /// Проверяет отсутствие Integer.MIN_VALUE до изменения матрицы.
    /// @throws ArithmeticException Если абсолютное значение не помещается в int.
    public void abs()
    {
        if (containsValue(Integer.MIN_VALUE))
        {
            throw new ArithmeticException("Integer overflow");
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.abs(_cells[i]);
        }
    }

    /// Заменяет значения их знаками: -1, 0 или 1.
    public void sign()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.signum(_cells[i]);
        }
    }

    /// Возводит все значения в квадрат.
    /// Результаты за пределами int циклически переполняются.
    public void square()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            _cells[i] = value * value;
        }
    }

    /// Ограничивает значения заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    public void clamp(int min, int max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        if (min == max)
        {
            fill(min);

            return;
        }

        if (min == Integer.MIN_VALUE && max == Integer.MAX_VALUE)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(min, Math.min(max, _cells[i]));
        }
    }

    /// Ограничивает беззнаковые значения заданным диапазоном.
    /// @param min Минимальное беззнаковое значение.
    /// @param max Максимальное беззнаковое значение.
    public void clampUnsigned(long min, long max)
    {
        checkUnsigned(min);
        checkUnsigned(max);

        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        if (min == max)
        {
            fill((int)min);

            return;
        }

        if (min == 0 && max == 0xFFFFFFFFL)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = Integer.toUnsignedLong(_cells[i]);

            _cells[i] = (int)Math.max(min, Math.min(max, value));
        }
    }

    /// Покомпонентно выбирает минимальные значения.
    /// @param other Сравниваемая матрица.
    public void min(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.min(_cells[i], cells[i]);
        }
    }

    /// Покомпонентно выбирает максимальные значения.
    /// @param other Сравниваемая матрица.
    public void max(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(_cells[i], cells[i]);
        }
    }

    /// Покомпонентно выбирает минимальные беззнаковые значения.
    /// @param other Сравниваемая матрица.
    public void minUnsigned(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            if (Integer.compareUnsigned(_cells[i], cells[i]) > 0)
            {
                _cells[i] = cells[i];
            }
        }
    }

    /// Покомпонентно выбирает максимальные беззнаковые значения.
    /// @param other Сравниваемая матрица.
    public void maxUnsigned(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            if (Integer.compareUnsigned(_cells[i], cells[i]) < 0)
            {
                _cells[i] = cells[i];
            }
        }
    }

    /// Выполняет побитовое AND со всеми ячейками.
    /// @param mask Битовая маска.
    public void and(int mask)
    {
        if (mask == 0)
        {
            clear();

            return;
        }

        if (mask == -1)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= mask;
        }
    }

    /// Выполняет покомпонентное побитовое AND.
    /// @param other Матрица битовых масок.
    public void and(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= cells[i];
        }
    }

    /// Выполняет побитовое OR со всеми ячейками.
    /// @param mask Битовая маска.
    public void or(int mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == -1)
        {
            fill(-1);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= mask;
        }
    }

    /// Выполняет покомпонентное побитовое OR.
    /// @param other Матрица битовых масок.
    public void or(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= cells[i];
        }
    }

    /// Выполняет побитовое XOR со всеми ячейками.
    /// @param mask Битовая маска.
    public void xor(int mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == -1)
        {
            not();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= mask;
        }
    }

    /// Выполняет покомпонентное побитовое XOR.
    /// @param other Матрица битовых масок.
    public void xor(Matrix3DInt other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= cells[i];
        }
    }

    /// Инвертирует все биты каждой ячейки.
    public void not()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~_cells[i];
        }
    }

    /// Выполняет побитовый сдвиг всех ячеек влево.
    /// @param bits Количество битов сдвига от 0 до 31.
    public void shiftLeft(int bits)
    {
        checkBitIndex(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] <<= bits;
        }
    }

    /// Выполняет арифметический сдвиг всех ячеек вправо.
    /// @param bits Количество битов сдвига от 0 до 31.
    public void shiftRight(int bits)
    {
        checkBitIndex(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] >>= bits;
        }
    }

    /// Выполняет логический сдвиг всех ячеек вправо.
    /// @param bits Количество битов сдвига от 0 до 31.
    public void shiftRightUnsigned(int bits)
    {
        checkBitIndex(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] >>>= bits;
        }
    }

    /// Циклически сдвигает биты всех ячеек влево.
    /// @param bits Количество битов сдвига.
    public void rotateBitsLeft(int bits)
    {
        if ((bits & 31) == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.rotateLeft(_cells[i], bits);
        }
    }

    /// Циклически сдвигает биты всех ячеек вправо.
    /// @param bits Количество битов сдвига.
    public void rotateBitsRight(int bits)
    {
        if ((bits & 31) == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Integer.rotateRight(_cells[i], bits);
        }
    }

    /// Проверяет состояние отдельного бита ячейки.
    /// @param index Линейный индекс ячейки.
    /// @param bit Индекс бита от 0 до 31.
    /// @return true, если бит установлен.
    public boolean getBit(int index, int bit)
    {
        checkBitIndex(bit);

        return (_cells[index] & (1 << bit)) != 0;
    }

    /// Проверяет состояние отдельного бита ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param bit Индекс бита от 0 до 31.
    /// @return true, если бит установлен.
    public boolean getBit(int x, int y, int z, int bit)
    {
        return getBit(index(x, y, z), bit);
    }

    /// Устанавливает состояние отдельного бита ячейки.
    /// @param index Линейный индекс ячейки.
    /// @param bit Индекс бита от 0 до 31.
    /// @param value Новое состояние бита.
    public void setBit(int index, int bit, boolean value)
    {
        checkBitIndex(bit);

        var mask = 1 << bit;

        if (value)
        {
            _cells[index] |= mask;
        }
        else
        {
            _cells[index] &= ~mask;
        }
    }

    /// Устанавливает состояние отдельного бита ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param bit Индекс бита от 0 до 31.
    /// @param value Новое состояние бита.
    public void setBit(int x, int y, int z, int bit, boolean value)
    {
        setBit(index(x, y, z), bit, value);
    }

    /// Инвертирует отдельный бит ячейки.
    /// @param index Линейный индекс ячейки.
    /// @param bit Индекс бита от 0 до 31.
    public void toggleBit(int index, int bit)
    {
        checkBitIndex(bit);

        _cells[index] ^= 1 << bit;
    }

    /// Инвертирует отдельный бит ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param bit Индекс бита от 0 до 31.
    public void toggleBit(int x, int y, int z, int bit)
    {
        toggleBit(index(x, y, z), bit);
    }

    /// Возвращает минимальное знаковое значение.
    /// @return Минимальное значение матрицы.
    public int min()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.min(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает максимальное знаковое значение.
    /// @return Максимальное значение матрицы.
    public int max()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.max(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает минимальное беззнаковое значение.
    /// @return Минимальное беззнаковое значение матрицы.
    public long minUnsigned()
    {
        return Integer.toUnsignedLong(_cells[indexOfMinUnsigned()]);
    }

    /// Возвращает максимальное беззнаковое значение.
    /// @return Максимальное беззнаковое значение матрицы.
    public long maxUnsigned()
    {
        return Integer.toUnsignedLong(_cells[indexOfMaxUnsigned()]);
    }

    /// Возвращает максимальное абсолютное значение.
    /// @return Максимальный модуль значения ячейки.
    public long maxAbs()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result = Math.max(result, Math.abs((long)value));
        }

        return result;
    }

    /// Вычисляет сумму всех значений без переполнения.
    /// @return Сумма всех ячеек.
    public long sum()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += value;
        }

        return result;
    }

    /// Вычисляет сумму всех беззнаковых значений без переполнения.
    /// @return Сумма беззнаковых значений.
    public long sumUnsigned()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += Integer.toUnsignedLong(value);
        }

        return result;
    }

    /// Вычисляет сумму абсолютных значений.
    /// @return Сумма модулей всех ячеек.
    public long sumAbs()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += Math.abs((long)value);
        }

        return result;
    }

    /// Вычисляет среднее арифметическое.
    /// @return Среднее значение ячеек.
    public double average()
    {
        return (double)sum() / _cells.length;
    }

    /// Вычисляет среднее арифметическое беззнаковых значений.
    /// @return Среднее беззнаковое значение.
    public double averageUnsigned()
    {
        return (double)sumUnsigned() / _cells.length;
    }

    /// Вычисляет генеральную дисперсию значений.
    /// @return Средний квадрат отклонения от среднего.
    public double variance()
    {
        var mean = average();
        var result = 0.0;

        for (var value : _cells)
        {
            var difference = value - mean;

            result += difference * difference;
        }

        return result / _cells.length;
    }

    /// Вычисляет стандартное отклонение значений.
    /// @return Квадратный корень из генеральной дисперсии.
    public double standardDeviation()
    {
        return Math.sqrt(variance());
    }

    /// Вычисляет квадрат евклидовой нормы матрицы.
    /// @return Сумма квадратов всех ячеек.
    public double normSquared()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            result += (long)value * value;
        }

        return result;
    }

    /// Вычисляет евклидову норму матрицы.
    /// @return Квадратный корень из суммы квадратов ячеек.
    public double norm()
    {
        return Math.sqrt(normSquared());
    }

    /// Вычисляет скалярное произведение матриц.
    /// Использует компенсированное суммирование для уменьшения погрешности.
    /// @param other Матрица множителей.
    /// @return Сумма произведений соответствующих ячеек.
    public double dot(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0.0;
        var compensation = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            var product = (double)((long)_cells[i] * cells[i]);
            var next = result + product;

            compensation += Math.abs(result) >= Math.abs(product)
                    ? (result - next) + product
                    : (product - next) + result;

            result = next;
        }

        return result + compensation;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма квадратов разностей ячеек.
    public double distanceSquared(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = (double)((long)_cells[i] - cells[i]);

            result += difference * difference;
        }

        return result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Расстояние между матрицами.
    public double distance(Matrix3DInt other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Вычисляет манхэттенское расстояние между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма абсолютных разностей ячеек.
    public long manhattanDistance(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0L;

        for (var i = 0; i < _cells.length; i++)
        {
            result += Math.abs((long)_cells[i] - cells[i]);
        }

        return result;
    }

    /// Вычисляет расстояние Чебышёва между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Максимальная абсолютная разность ячеек.
    public long chebyshevDistance(Matrix3DInt other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0L;

        for (var i = 0; i < _cells.length; i++)
        {
            result = Math.max(
                    result,
                    Math.abs((long)_cells[i] - cells[i])
            );
        }

        return result;
    }

    /// Вычисляет сумму значений главной пространственной диагонали.
    /// @return Сумма диагональных ячеек.
    public long diagonalSum()
    {
        var count = Math.min(_width, Math.min(height(), _depth));
        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            result += _cells[indexUnchecked(i, i, i)];
        }

        return result;
    }

    /// Вычисляет сумму значений линии X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Сумма значений линии.
    public long lineSumX(int y, int z)
    {
        var offset = index(0, y, z);
        var end = offset + _width;
        var result = 0L;

        for (var i = offset; i < end; i++)
        {
            result += _cells[i];
        }

        return result;
    }

    /// Вычисляет сумму значений линии Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @return Сумма значений линии.
    public long lineSumY(int x, int z)
    {
        var offset = index(x, 0, z);
        var stride = layerSize();
        var height = height();
        var result = 0L;

        for (var y = 0; y < height; y++)
        {
            result += _cells[offset + y * stride];
        }

        return result;
    }

    /// Вычисляет сумму значений линии Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Сумма значений линии.
    public long lineSumZ(int x, int y)
    {
        var offset = index(x, y, 0);
        var result = 0L;

        for (var z = 0; z < _depth; z++)
        {
            result += _cells[offset + z * _width];
        }

        return result;
    }

    /// Вычисляет сумму значений плоскости XY.
    /// @param z Координата плоскости по оси Z.
    /// @return Сумма значений плоскости.
    public long planeSumXY(int z)
    {
        checkZ(z);

        var height = height();
        var stride = layerSize();
        var offset = z * _width;
        var result = 0L;

        for (var y = 0; y < height; y++)
        {
            var start = offset + y * stride;
            var end = start + _width;

            for (var i = start; i < end; i++)
            {
                result += _cells[i];
            }
        }

        return result;
    }

    /// Вычисляет сумму значений плоскости XZ.
    /// @param y Координата плоскости по оси Y.
    /// @return Сумма значений плоскости.
    public long planeSumXZ(int y)
    {
        checkY(y);

        var stride = layerSize();
        var offset = y * stride;
        var end = offset + stride;
        var result = 0L;

        for (var i = offset; i < end; i++)
        {
            result += _cells[i];
        }

        return result;
    }

    /// Вычисляет сумму значений плоскости YZ.
    /// @param x Координата плоскости по оси X.
    /// @return Сумма значений плоскости.
    public long planeSumYZ(int x)
    {
        checkX(x);

        var result = 0L;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            result += _cells[offset + x];
        }

        return result;
    }

    /// Подсчитывает ячейки с заданным значением.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(int value)
    {
        var result = 0;

        for (var cell : _cells)
        {
            if (cell == value)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ненулевые ячейки.
    /// @return Количество ненулевых ячеек.
    public int countNonZero()
    {
        var result = 0;

        for (var value : _cells)
        {
            if (value != 0)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает нулевые ячейки.
    /// @return Количество нулевых ячеек.
    public int countZero()
    {
        return _cells.length - countNonZero();
    }

    /// Подсчитывает установленные биты во всех ячейках.
    /// @return Общее количество единичных битов.
    public long countBits()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += Integer.bitCount(value);
        }

        return result;
    }

    /// Подсчитывает ячейки с установленным битом.
    /// @param bit Индекс бита от 0 до 31.
    /// @return Количество подходящих ячеек.
    public int countBit(int bit)
    {
        checkBitIndex(bit);

        return countAnyMask(1 << bit);
    }

    /// Подсчитывает ячейки, содержащие все биты маски.
    /// @param mask Битовая маска.
    /// @return Количество подходящих ячеек.
    public int countMask(int mask)
    {
        if (mask == 0)
        {
            return _cells.length;
        }

        var result = 0;

        for (var value : _cells)
        {
            if ((value & mask) == mask)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ячейки, содержащие хотя бы один бит маски.
    /// @param mask Битовая маска.
    /// @return Количество подходящих ячеек.
    public int countAnyMask(int mask)
    {
        if (mask == 0)
        {
            return 0;
        }

        var result = 0;

        for (var value : _cells)
        {
            if ((value & mask) != 0)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ячейки в заданном диапазоне.
    /// @param min Нижняя включительная граница.
    /// @param max Верхняя включительная граница.
    /// @return Количество подходящих ячеек.
    public int countInRange(int min, int max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        var result = 0;

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает беззнаковые значения в заданном диапазоне.
    /// @param min Нижняя беззнаковая граница.
    /// @param max Верхняя беззнаковая граница.
    /// @return Количество подходящих ячеек.
    public int countInRangeUnsigned(long min, long max)
    {
        checkUnsigned(min);
        checkUnsigned(max);

        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        var result = 0;

        for (var cell : _cells)
        {
            var value = Integer.toUnsignedLong(cell);

            if (value >= min && value <= max)
            {
                result++;
            }
        }

        return result;
    }

    /// Вычисляет распределение значений по заданному диапазону.
    /// Значения вне диапазона игнорируются.
    /// @param min Минимальное учитываемое значение.
    /// @param max Максимальное учитываемое значение.
    /// @return Массив счётчиков, где индекс равен value - min.
    public int[] histogram(int min, int max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        var length = (long)max - min + 1;

        if (length > Integer.MAX_VALUE)
        {
            throw new IllegalArgumentException("Histogram is too large");
        }

        var result = new int[(int)length];

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                result[(int)((long)value - min)]++;
            }
        }

        return result;
    }

    /// Вычисляет распределение значений по интервалам.
    /// @param min Нижняя граница диапазона.
    /// @param max Верхняя граница диапазона.
    /// @param bins Количество интервалов.
    /// @return Массив счётчиков интервалов.
    public int[] histogram(int min, int max, int bins)
    {
        if (min > max || bins <= 0)
        {
            throw new IllegalArgumentException("Invalid histogram parameters");
        }

        var result = new int[bins];
        var range = (long)max - min + 1;

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                var index = ((long)value - min) * bins / range;

                result[(int)index]++;
            }
        }

        return result;
    }

    /// Вычисляет распределение установленных битов.
    /// @return Массив из 32 счётчиков для каждого бита.
    public int[] bitHistogram()
    {
        var result = new int[32];

        for (var cell : _cells)
        {
            var bits = cell;

            while (bits != 0)
            {
                result[Integer.numberOfTrailingZeros(bits)]++;

                bits &= bits - 1;
            }
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(int value)
    {
        return indexOf(value, 0);
    }

    /// Находит первое вхождение значения начиная с указанного индекса.
    /// @param value Искомое значение.
    /// @param start Начальный индекс поиска.
    /// @return Линейный индекс или -1.
    public int indexOf(int value, int start)
    {
        if (start < 0 || start > _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid start index");
        }

        for (var i = start; i < _cells.length; i++)
        {
            if (_cells[i] == value)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит последнее вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int lastIndexOf(int value)
    {
        for (var i = _cells.length - 1; i >= 0; i--)
        {
            if (_cells[i] == value)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector3Int find(int value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(int value)
    {
        return indexOf(value) >= 0;
    }

    /// Находит индекс минимального значения.
    /// @return Индекс первого минимального значения.
    public int indexOfMin()
    {
        var index = 0;
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value < result)
            {
                result = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит индекс максимального значения.
    /// @return Индекс первого максимального значения.
    public int indexOfMax()
    {
        var index = 0;
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value > result)
            {
                result = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит индекс минимального беззнакового значения.
    /// @return Индекс первого минимального беззнакового значения.
    public int indexOfMinUnsigned()
    {
        var index = 0;
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Integer.compareUnsigned(value, result) < 0)
            {
                result = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит индекс максимального беззнакового значения.
    /// @return Индекс первого максимального беззнакового значения.
    public int indexOfMaxUnsigned()
    {
        var index = 0;
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Integer.compareUnsigned(value, result) > 0)
            {
                result = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит первую ячейку, содержащую все биты маски.
    /// @param mask Битовая маска.
    /// @return Линейный индекс или -1.
    public int indexOfMask(int mask)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            if ((_cells[i] & mask) == mask)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит первую ячейку, содержащую хотя бы один бит маски.
    /// @param mask Битовая маска.
    /// @return Линейный индекс или -1.
    public int indexOfAnyMask(int mask)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            if ((_cells[i] & mask) != 0)
            {
                return i;
            }
        }

        return -1;
    }

    /// Инвертирует координаты ячеек по оси X.
    public void flipX()
    {
        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            reverseRange(offset, _width);
        }
    }

    /// Инвертирует координаты ячеек по оси Y.
    public void flipY()
    {
        var stride = layerSize();
        var height = height();
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            swapRanges(
                    y * stride,
                    (height - 1 - y) * stride,
                    stride
            );
        }
    }

    /// Инвертирует координаты ячеек по оси Z.
    public void flipZ()
    {
        var stride = layerSize();
        var height = height();
        var half = _depth >> 1;

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < half; z++)
            {
                swapRanges(
                        offset + z * _width,
                        offset + (_depth - 1 - z) * _width,
                        _width
                );
            }
        }
    }

    /// Инвертирует координаты ячеек по всем трём осям.
    public void flip()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт матрицу с переставленными осями X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix3DInt transposeXY()
    {
        var height = height();
        var result = new Matrix3DInt(height, _width, _depth);
        var target = result._cells;
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[(x * _depth + z) * height + y] =
                            _cells[index++];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями X и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DInt transposeXZ()
    {
        var height = height();
        var result = new Matrix3DInt(_depth, height, _width);
        var target = result._cells;
        var stride = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < _depth; z++)
            {
                var source = offset + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + x * _depth + z] =
                            _cells[source + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями Y и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DInt transposeYZ()
    {
        var height = height();
        var result = new Matrix3DInt(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells,
                        indexUnchecked(0, y, z),
                        result._cells,
                        result.indexUnchecked(0, z, y),
                        _width
                );
            }
        }

        return result;
    }

    /// Меняет местами оси X и Y без выделения массива.
    /// @throws IllegalStateException Если ширина и высота не совпадают.
    public void transposeXYInPlace()
    {
        if (_width != height())
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        for (var y = 0; y < _width; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = y + 1; x < _width; x++)
                {
                    swap(
                            indexUnchecked(x, y, z),
                            indexUnchecked(y, x, z)
                    );
                }
            }
        }
    }

    /// Меняет местами оси X и Z без выделения массива.
    /// @throws IllegalStateException Если ширина и глубина не совпадают.
    public void transposeXZInPlace()
    {
        if (_width != _depth)
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        var height = height();
        var stride = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < _depth; z++)
            {
                for (var x = z + 1; x < _width; x++)
                {
                    swap(
                            offset + z * _width + x,
                            offset + x * _width + z
                    );
                }
            }
        }
    }

    /// Меняет местами оси Y и Z без выделения массива.
    /// @throws IllegalStateException Если высота и глубина не совпадают.
    public void transposeYZInPlace()
    {
        if (height() != _depth)
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        for (var y = 0; y < _depth; y++)
        {
            for (var z = y + 1; z < _depth; z++)
            {
                swapRanges(
                        indexUnchecked(0, y, z),
                        indexUnchecked(0, z, y),
                        _width
                );
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов вокруг оси X.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateX90()
    {
        var height = height();
        var result = new Matrix3DInt(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells,
                        indexUnchecked(0, y, z),
                        result._cells,
                        result.indexUnchecked(0, _depth - 1 - z, y),
                        _width
                );
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов вокруг оси Y.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateY90()
    {
        var height = height();
        var result = new Matrix3DInt(_depth, height, _width);
        var target = result._cells;
        var stride = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < _depth; z++)
            {
                var source = offset + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + (_width - 1 - x) * _depth + z] =
                            _cells[source + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов вокруг оси Z.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateZ90()
    {
        var height = height();
        var result = new Matrix3DInt(height, _width, _depth);
        var target = result._cells;
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            var targetX = height - 1 - y;

            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[(x * _depth + z) * height + targetX] =
                            _cells[index++];
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси X.
    public void rotateX180()
    {
        var rows = _cells.length / _width;
        var half = rows >> 1;

        for (var row = 0; row < half; row++)
        {
            swapRanges(
                    row * _width,
                    (rows - 1 - row) * _width,
                    _width
            );
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Y.
    public void rotateY180()
    {
        var stride = layerSize();

        for (var offset = 0; offset < _cells.length; offset += stride)
        {
            reverseRange(offset, stride);
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Z.
    public void rotateZ180()
    {
        flipY();
        flipX();
    }

    /// Создаёт матрицу, повёрнутую на 270 градусов вокруг оси X.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateX270()
    {
        var height = height();
        var result = new Matrix3DInt(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells,
                        indexUnchecked(0, y, z),
                        result._cells,
                        result.indexUnchecked(0, z, height - 1 - y),
                        _width
                );
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 270 градусов вокруг оси Y.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateY270()
    {
        var height = height();
        var result = new Matrix3DInt(_depth, height, _width);
        var target = result._cells;
        var stride = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < _depth; z++)
            {
                var source = offset + z * _width;
                var targetX = _depth - 1 - z;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + x * _depth + targetX] =
                            _cells[source + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 270 градусов вокруг оси Z.
    /// @return Повёрнутая матрица.
    public Matrix3DInt rotateZ270()
    {
        var height = height();
        var result = new Matrix3DInt(height, _width, _depth);
        var target = result._cells;
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[((_width - 1 - x) * _depth + z) * height + y] =
                            _cells[index++];
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси X без выделения массива.
    public void rotateX90InPlace()
    {
        transposeYZInPlace();
        flipY();
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Y без выделения массива.
    public void rotateY90InPlace()
    {
        transposeXZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Z без выделения массива.
    public void rotateZ90InPlace()
    {
        transposeXYInPlace();
        flipX();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси X без выделения массива.
    public void rotateX270InPlace()
    {
        transposeYZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Y без выделения массива.
    public void rotateY270InPlace()
    {
        transposeXZInPlace();
        flipX();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Z без выделения массива.
    public void rotateZ270InPlace()
    {
        transposeXYInPlace();
        flipY();
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix3DInt copy()
    {
        return new Matrix3DInt(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix3DInt other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(other._cells, 0, _cells, 0, _cells.length);
        }
    }

    /// Создаёт копию прямоугольной трёхмерной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Матрица выбранной области.
    public Matrix3DInt subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DInt(width, height, depth);

        result.copyRegionUnchecked(
                this,
                x, y, z,
                0, 0, 0,
                width, height, depth
        );

        return result;
    }

    /// Создаёт копию прямоугольной трёхмерной области.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return Матрица выбранной области.
    public Matrix3DInt subMatrix(Vector3Int position, Vector3Int size)
    {
        return subMatrix(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Целевая координата X.
    /// @param y Целевая координата Y.
    /// @param z Целевая координата Z.
    public void paste(Matrix3DInt source, int x, int y, int z)
    {
        copyRegion(
                source,
                0, 0, 0,
                x, y, z,
                source._width, source.height(), source._depth
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix3DInt source, Vector3Int position)
    {
        paste(source, position.x(), position.y(), position.z());
    }

    /// Копирует трёхмерную область между матрицами.
    /// Поддерживает перекрывающиеся области одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param sourceZ Начальная координата Z источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param targetZ Начальная координата Z назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    /// @param depth Глубина копируемой области.
    public void copyRegion(
            Matrix3DInt source,
            int sourceX, int sourceY, int sourceZ,
            int targetX, int targetY, int targetZ,
            int width, int height, int depth)
    {
        source.checkRegion(
                sourceX, sourceY, sourceZ,
                width, height, depth
        );

        checkRegion(
                targetX, targetY, targetZ,
                width, height, depth
        );

        copyRegionUnchecked(
                source,
                sourceX, sourceY, sourceZ,
                targetX, targetY, targetZ,
                width, height, depth
        );
    }

    /// Копирует трёхмерную область между матрицами.
    /// @param source Исходная матрица.
    /// @param sourcePosition Начальная позиция источника.
    /// @param targetPosition Начальная позиция назначения.
    /// @param size Размеры копируемой области.
    public void copyRegion(
            Matrix3DInt source,
            Vector3Int sourcePosition,
            Vector3Int targetPosition,
            Vector3Int size)
    {
        copyRegion(
                source,
                sourcePosition.x(),
                sourcePosition.y(),
                sourcePosition.z(),
                targetPosition.x(),
                targetPosition.y(),
                targetPosition.z(),
                size.x(),
                size.y(),
                size.z()
        );
    }

    /// Копирует трёхмерную область без проверки границ.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param sourceZ Начальная координата Z источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param targetZ Начальная координата Z назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    /// @param depth Глубина копируемой области.
    private void copyRegionUnchecked(
            Matrix3DInt source,
            int sourceX, int sourceY, int sourceZ,
            int targetX, int targetY, int targetZ,
            int width, int height, int depth)
    {
        var sourceOffset = source.indexUnchecked(sourceX, sourceY, sourceZ);
        var targetOffset = indexUnchecked(targetX, targetY, targetZ);

        if (source == this && sourceOffset == targetOffset)
        {
            return;
        }

        var sourceStride = source.layerSize();
        var targetStride = layerSize();
        var fullWidth = width == _width && width == source._width;

        if (fullWidth && depth == _depth && depth == source._depth)
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset,
                    _cells,
                    targetOffset,
                    width * depth * height
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;
        var firstY = reverse ? height - 1 : 0;
        var endY = reverse ? -1 : height;
        var step = reverse ? -1 : 1;

        if (fullWidth)
        {
            var count = width * depth;

            for (var y = firstY; y != endY; y += step)
            {
                System.arraycopy(
                        source._cells,
                        sourceOffset + y * sourceStride,
                        _cells,
                        targetOffset + y * targetStride,
                        count
                );
            }

            return;
        }

        var firstZ = reverse ? depth - 1 : 0;
        var endZ = reverse ? -1 : depth;

        for (var y = firstY; y != endY; y += step)
        {
            var sourceLayer = sourceOffset + y * sourceStride;
            var targetLayer = targetOffset + y * targetStride;

            for (var z = firstZ; z != endZ; z += step)
            {
                System.arraycopy(
                        source._cells,
                        sourceLayer + z * source._width,
                        _cells,
                        targetLayer + z * _width,
                        width
                );
            }
        }
    }

    /// Создаёт матрицу нового размера с сохранением пересекающейся области.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Матрица нового размера.
    public Matrix3DInt resize(int width, int height, int depth)
    {
        return resize(width, height, depth, 0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix3DInt resize(
            int width, int height, int depth,
            int defaultValue)
    {
        var result = new Matrix3DInt(width, height, depth, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0, 0,
                0, 0, 0,
                Math.min(_width, width),
                Math.min(height(), height),
                Math.min(_depth, depth)
        );

        return result;
    }

    /// Создаёт матрицу нового размера методом ближайшего соседа.
    /// Сохраняет исходные целочисленные значения без интерполяции.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Масштабированная матрица.
    public Matrix3DInt resample(int width, int height, int depth)
    {
        var result = new Matrix3DInt(width, height, depth);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        var sourceHeight = height();
        var sourceStride = layerSize();
        var xIndices = new int[width];
        var zOffsets = new int[depth];

        for (var x = 0; x < width; x++)
        {
            xIndices[x] = nearestIndex(x, width, _width);
        }

        for (var z = 0; z < depth; z++)
        {
            zOffsets[z] = nearestIndex(z, depth, _depth) * _width;
        }

        var target = result._cells;
        var targetIndex = 0;

        for (var y = 0; y < height; y++)
        {
            var sourceY = nearestIndex(y, height, sourceHeight);
            var sourceLayer = sourceY * sourceStride;

            for (var z = 0; z < depth; z++)
            {
                var sourceOffset = sourceLayer + zOffsets[z];

                for (var x = 0; x < width; x++)
                {
                    target[targetIndex++] =
                            _cells[sourceOffset + xIndices[x]];
                }
            }
        }

        return result;
    }

    /// Возвращает значение ближайшей ячейки к вещественной позиции.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Значение ближайшей ячейки.
    public int sampleNearest(double x, double y, double z)
    {
        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height() - 1.0
                && z >= 0.0 && z <= _depth - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return getUnchecked(
                (int)Math.round(x),
                (int)Math.round(y),
                (int)Math.round(z)
        );
    }

    /// Возвращает значение ближайшей ячейки с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Значение ближайшей допустимой ячейки.
    public int sampleNearestClamped(double x, double y, double z)
    {
        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var clampedX = Math.max(0.0, Math.min(_width - 1.0, x));
        var clampedY = Math.max(0.0, Math.min(height() - 1.0, y));
        var clampedZ = Math.max(0.0, Math.min(_depth - 1.0, z));

        return getUnchecked(
                (int)Math.round(clampedX),
                (int)Math.round(clampedY),
                (int)Math.round(clampedZ)
        );
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Независимая матрица новой формы.
    public Matrix3DInt reshape(int width, int height, int depth)
    {
        return new Matrix3DInt(width, height, depth, _cells);
    }

    /// Преобразует матрицу в Matrix3DByte.
    /// Сохраняет младшие 8 бит каждого значения.
    /// @return Новая матрица с компонентами byte.
    public Matrix3DByte toMatrix3DByte()
    {
        var result = new Matrix3DByte(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (byte)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DShort.
    /// Сохраняет младшие 16 бит каждого значения.
    /// @return Новая матрица с компонентами short.
    public Matrix3DShort toMatrix3DShort()
    {
        var result = new Matrix3DShort(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (short)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DFloat.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица с компонентами float.
    public Matrix3DFloat toMatrix3DFloat()
    {
        var result = new Matrix3DFloat(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (float)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DDouble без потери точности.
    /// @return Новая матрица с компонентами double.
    public Matrix3DDouble toMatrix3DDouble()
    {
        var result = new Matrix3DDouble(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (double)_cells[i]);
        }

        return result;
    }

    /// Преобразует беззнаковые значения в Matrix3DDouble.
    /// @return Новая матрица со значениями от 0 до 4294967295.
    public Matrix3DDouble toMatrix3DDoubleUnsigned()
    {
        var result = new Matrix3DDouble(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (double)Integer.toUnsignedLong(_cells[i]));
        }

        return result;
    }

    /// Создаёт матрицу из знаковых значений Matrix3DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix3DInt fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix3DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 255.
    public static Matrix3DInt fromMatrix3DByteUnsigned(Matrix3DByte source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Byte.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из знаковых значений Matrix3DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix3DInt fromMatrix3DShort(Matrix3DShort source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix3DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 65535.
    public static Matrix3DInt fromMatrix3DShortUnsigned(Matrix3DShort source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Short.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DFloat.
    /// Использует стандартное сужающее преобразование Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix3DInt fromMatrix3DFloat(Matrix3DFloat source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (int)source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DDouble.
    /// Использует стандартное сужающее преобразование Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix3DInt fromMatrix3DDouble(Matrix3DDouble source)
    {
        var result = new Matrix3DInt(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (int)source.get(i);
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив значений.
    public int[] toArray()
    {
        return _cells.clone();
    }

    /// Возвращает массив беззнаковых значений.
    /// @return Независимый массив значений типа long.
    public long[] toUnsignedArray()
    {
        var result = new long[_cells.length];

        for (var i = 0; i < _cells.length; i++)
        {
            result[i] = Integer.toUnsignedLong(_cells[i]);
        }

        return result;
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(int[] destination, int offset)
    {
        System.arraycopy(_cells, 0, destination, offset, _cells.length);
    }

    /// Заменяет содержимое матрицы значениями массива.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(int[] source, int offset)
    {
        System.arraycopy(source, offset, _cells, 0, _cells.length);
    }

    /// Создаёт трёхмерный массив в формате [y][z][x].
    /// @return Независимый трёхмерный массив.
    public int[][][] toArray3D()
    {
        var height = height();
        var result = new int[height][_depth][_width];
        var offset = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells,
                        offset,
                        result[y][z],
                        0,
                        _width
                );

                offset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу из массива формата [y][z][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая матрица.
    public static Matrix3DInt fromArray(int[][][] values)
    {
        if (values.length == 0
                || values[0].length == 0
                || values[0][0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var depth = values[0].length;
        var width = values[0][0].length;
        var result = new Matrix3DInt(width, height, depth);
        var offset = 0;

        for (var y = 0; y < height; y++)
        {
            var layer = values[y];

            if (layer.length != depth)
            {
                throw new IllegalArgumentException("Invalid layer dimensions");
            }

            for (var z = 0; z < depth; z++)
            {
                var row = layer[z];

                if (row.length != width)
                {
                    throw new IllegalArgumentException("Invalid row dimensions");
                }

                System.arraycopy(
                        row,
                        0,
                        result._cells,
                        offset,
                        width
                );

                offset += width;
            }
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// Не выполняет деление для вычисления высоты.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если координаты допустимы.
    public boolean contains(int x, int y, int z)
    {
        return (x | y | z) >= 0
                && x < _width
                && z < _depth
                && (long)y * layerSize() < _cells.length;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Координаты ячейки.
    /// @return true, если позиция допустима.
    public boolean contains(Vector3Int position)
    {
        return contains(position.x(), position.y(), position.z());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @return true, если индекс допустим.
    public boolean contains(int index)
    {
        return index >= 0 && index < _cells.length;
    }

    /// Проверяет принадлежность трёхмерной области матрице.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        return (x | y | z) >= 0
                && width > 0
                && height > 0
                && depth > 0
                && x <= _width - width
                && y <= height() - height
                && z <= _depth - depth;
    }

    /// Проверяет принадлежность трёхмерной области матрице.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(Vector3Int position, Vector3Int size)
    {
        return containsRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z()
        );
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на поверхности.
    public boolean isBorder(int x, int y, int z)
    {
        var height = height();

        return (x | y | z) >= 0
                && x < _width
                && y < height
                && z < _depth
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1
                || z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится на поверхности.
    public boolean isBorder(Vector3Int position)
    {
        return isBorder(position.x(), position.y(), position.z());
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// Угловые ячейки также считаются частью рёбер.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на ребре.
    public boolean isEdge(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            return false;
        }

        var borderX = x == 0 || x == _width - 1;
        var borderY = y == 0 || y == height() - 1;
        var borderZ = z == 0 || z == _depth - 1;

        return (borderX && borderY)
                || (borderX && borderZ)
                || (borderY && borderZ);
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится на ребре.
    public boolean isEdge(Vector3Int position)
    {
        return isEdge(position.x(), position.y(), position.z());
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(int x, int y, int z)
    {
        return (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1)
                && (z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(Vector3Int position)
    {
        return isCorner(position.x(), position.y(), position.z());
    }

    /// Проверяет равенство размеров всех трёх осей.
    /// @return true, если матрица кубическая.
    public boolean isCube()
    {
        return _width == _depth && _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DInt other)
    {
        return _width == other._width
                && _depth == other._depth
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// @return true, если матрица нулевая.
    public boolean isZero()
    {
        return isFilled(0);
    }

    /// Проверяет равенство всех ячеек заданному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    public boolean isFilled(int value)
    {
        for (var cell : _cells)
        {
            if (cell != value)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет принадлежность всех значений заданному диапазону.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    /// @return true, если все значения находятся внутри диапазона.
    public boolean isInRange(int min, int max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range");
        }

        for (var value : _cells)
        {
            if (value < min || value > max)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет возможность преобразования в byte без потери данных.
    /// @return true, если все значения помещаются в byte.
    public boolean fitsByte()
    {
        return isInRange(Byte.MIN_VALUE, Byte.MAX_VALUE);
    }

    /// Проверяет возможность преобразования в short без потери данных.
    /// @return true, если все значения помещаются в short.
    public boolean fitsShort()
    {
        return isInRange(Short.MIN_VALUE, Short.MAX_VALUE);
    }

    /// Проверяет возможность представления значений беззнаковым byte.
    /// @return true, если все значения находятся в диапазоне от 0 до 255.
    public boolean fitsUnsignedByte()
    {
        for (var value : _cells)
        {
            if ((value & ~0xFF) != 0)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет возможность представления значений беззнаковым short.
    /// @return true, если все значения находятся в диапазоне от 0 до 65535.
    public boolean fitsUnsignedShort()
    {
        for (var value : _cells)
        {
            if ((value & ~0xFFFF) != 0)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет возможность преобразования в float без потери точности.
    /// @return true, если все значения точно представимы в float.
    public boolean fitsFloat()
    {
        for (var value : _cells)
        {
            if ((double)(float)value != value)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию относительно центральной плоскости YZ.
    /// @return true, если зеркальные ячейки по оси X совпадают.
    public boolean isSymmetricX()
    {
        var half = _width >> 1;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            for (var x = 0; x < half; x++)
            {
                if (_cells[offset + x]
                        != _cells[offset + _width - 1 - x])
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию относительно центральной плоскости XZ.
    /// @return true, если зеркальные ячейки по оси Y совпадают.
    public boolean isSymmetricY()
    {
        var height = height();
        var stride = layerSize();
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            var first = y * stride;
            var second = (height - 1 - y) * stride;

            if (!Arrays.equals(
                    _cells, first, first + stride,
                    _cells, second, second + stride))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию относительно центральной плоскости XY.
    /// @return true, если зеркальные ячейки по оси Z совпадают.
    public boolean isSymmetricZ()
    {
        var height = height();
        var stride = layerSize();
        var half = _depth >> 1;

        for (var y = 0; y < height; y++)
        {
            var offset = y * stride;

            for (var z = 0; z < half; z++)
            {
                var first = offset + z * _width;
                var second = offset + (_depth - 1 - z) * _width;

                if (!Arrays.equals(
                        _cells, first, first + _width,
                        _cells, second, second + _width))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет центральную симметрию матрицы.
    /// @return true, если противоположные ячейки совпадают.
    public boolean isCentralSymmetric()
    {
        var half = _cells.length >> 1;
        var last = _cells.length - 1;

        for (var i = 0; i < half; i++)
        {
            if (_cells[i] != _cells[last - i])
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет симметрию при перестановке осей X и Y.
    /// @return true, если матрица равна своей транспозиции XY.
    public boolean isSymmetricXY()
    {
        if (_width != height())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = y + 1; x < _width; x++)
                {
                    if (getUnchecked(x, y, z) != getUnchecked(y, x, z))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметрию при перестановке осей X и Z.
    /// @return true, если матрица равна своей транспозиции XZ.
    public boolean isSymmetricXZ()
    {
        if (_width != _depth)
        {
            return false;
        }

        var height = height();

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = z + 1; x < _width; x++)
                {
                    if (getUnchecked(x, y, z) != getUnchecked(z, y, x))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметрию при перестановке осей Y и Z.
    /// @return true, если матрица равна своей транспозиции YZ.
    public boolean isSymmetricYZ()
    {
        if (height() != _depth)
        {
            return false;
        }

        for (var y = 0; y < _depth; y++)
        {
            for (var z = y + 1; z < _depth; z++)
            {
                var first = indexUnchecked(0, y, z);
                var second = indexUnchecked(0, z, y);

                if (!Arrays.equals(
                        _cells, first, first + _width,
                        _cells, second, second + _width))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Вычисляет ближайший индекс исходной оси при масштабировании.
    /// @param index Индекс целевой оси.
    /// @param targetSize Размер целевой оси.
    /// @param sourceSize Размер исходной оси.
    /// @return Индекс ближайшей исходной ячейки.
    private static int nearestIndex(
            int index,
            int targetSize,
            int sourceSize)
    {
        if (targetSize == 1)
        {
            return sourceSize / 2;
        }

        var denominator = targetSize - 1L;
        var numerator = (long)index * (sourceSize - 1L);

        return (int)((numerator + denominator / 2) / denominator);
    }

    /// Обменивает два неперекрывающихся диапазона массива.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param length Количество обмениваемых ячеек.
    private void swapRanges(int first, int second, int length)
    {
        for (var i = 0; i < length; i++)
        {
            var value = _cells[first + i];

            _cells[first + i] = _cells[second + i];
            _cells[second + i] = value;
        }
    }

    /// Инвертирует порядок ячеек в диапазоне массива.
    /// @param offset Начальный индекс диапазона.
    /// @param length Длина диапазона.
    private void reverseRange(int offset, int length)
    {
        var first = offset;
        var last = offset + length - 1;

        while (first < last)
        {
            var value = _cells[first];

            _cells[first++] = _cells[last];
            _cells[last--] = value;
        }
    }

    /// Вычисляет общее количество ячеек матрицы.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param depth Глубина матрицы.
    /// @return Количество ячеек.
    /// @throws IllegalArgumentException Если размеры неположительные.
    /// @throws ArithmeticException Если произведение превышает диапазон int.
    private static int calculateLength(int width, int height, int depth)
    {
        if (width <= 0 || height <= 0 || depth <= 0)
        {
            throw new IllegalArgumentException("Invalid matrix dimensions");
        }

        return Math.multiplyExact(
                Math.multiplyExact(width, depth),
                height
        );
    }

    /// Проверяет допустимость координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    private void checkBounds(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс ячейки.
    private void checkIndex(int index)
    {
        if (!contains(index))
        {
            throw new IndexOutOfBoundsException("Invalid index");
        }
    }

    /// Проверяет допустимость координаты X.
    /// @param x Координата по оси X.
    private void checkX(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid X coordinate");
        }
    }

    /// Проверяет допустимость координаты Y.
    /// @param y Координата по оси Y.
    private void checkY(int y)
    {
        if (y < 0 || (long)y * layerSize() >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата по оси Z.
    private void checkZ(int z)
    {
        if (z < 0 || z >= _depth)
        {
            throw new IndexOutOfBoundsException("Invalid Z coordinate");
        }
    }

    /// Проверяет допустимость трёхмерной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    private void checkRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        if (!containsRegion(x, y, z, width, height, depth))
        {
            throw new IndexOutOfBoundsException("Invalid region");
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    private void checkSize(Matrix3DInt other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость беззнакового значения int.
    /// @param value Проверяемое значение.
    private static void checkUnsigned(long value)
    {
        if ((value & ~0xFFFFFFFFL) != 0)
        {
            throw new IllegalArgumentException("Invalid unsigned value");
        }
    }

    /// Проверяет допустимость индекса бита.
    /// @param bit Индекс бита от 0 до 31.
    private static void checkBitIndex(int bit)
    {
        if ((bit & ~31) != 0)
        {
            throw new IllegalArgumentException("Invalid bit index");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param array Проверяемый массив.
    /// @param offset Начальный индекс диапазона.
    /// @param length Длина диапазона.
    private static void checkArrayRange(
            int[] array,
            int offset,
            int length)
    {
        if (offset < 0 || length < 0 || offset > array.length - length)
        {
            throw new IndexOutOfBoundsException("Invalid array range");
        }
    }

    /// Сравнивает размеры и содержимое матриц.
    /// @param other Сравниваемый объект.
    /// @return true, если матрицы идентичны по содержимому.
    @Override
    public boolean equals(Object other)
    {
        return this == other
                || other instanceof Matrix3DInt matrix
                && sameSize(matrix)
                && Arrays.equals(_cells, matrix._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении содержимого.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        var result = 31 * _width + _depth;

        return 31 * result + Arrays.hashCode(_cells);
    }

    /// Возвращает строковое представление матрицы.
    /// @return Строка с размерами и значениями ячеек.
    @Override
    public String toString()
    {
        var height = height();
        var builder = new StringBuilder();
        var index = 0;

        builder.append("Matrix3DInt[")
                .append(_width)
                .append('x')
                .append(height)
                .append('x')
                .append(_depth)
                .append(']');

        for (var y = 0; y < height; y++)
        {
            builder.append("\nY=").append(y);

            for (var z = 0; z < _depth; z++)
            {
                builder.append('\n').append('[');

                for (var x = 0; x < _width; x++)
                {
                    if (x != 0)
                    {
                        builder.append(", ");
                    }

                    builder.append(_cells[index++]);
                }

                builder.append(']');
            }
        }

        return builder.toString();
    }
}
