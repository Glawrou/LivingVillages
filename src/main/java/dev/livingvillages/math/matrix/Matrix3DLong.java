package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;

import java.util.Arrays;

/// Изменяемая трёхмерная матрица с компонентами типа long.
/// Хранит элементы в одномерном массиве в порядке X, Z, Y.
/// Высота вычисляется на основе длины массива, ширины и глубины.
/// Поддерживает знаковые и беззнаковые операции, побитовые преобразования,
/// геометрические преобразования и операции над областями.
/// Целочисленные арифметические операции допускают циклическое переполнение.
/// Компиляция и тестирование реализации не проводились.
public final class Matrix3DLong
{
    private final int _width;
    private final int _depth;
    private final long[] _cells;

    /// Создаёт матрицу, заполненную нулями.
    /// @param width Размер по оси X.
    /// @param height Размер по оси Y.
    /// @param depth Размер по оси Z.
    public Matrix3DLong(int width, int height, int depth)
    {
        _cells = new long[calculateLength(width, height, depth)];
        _width = width;
        _depth = depth;
    }

    /// Создаёт матрицу, заполненную указанным значением.
    /// @param width Размер по оси X.
    /// @param height Размер по оси Y.
    /// @param depth Размер по оси Z.
    /// @param value Начальное значение элементов.
    public Matrix3DLong(int width, int height, int depth, long value)
    {
        this(width, height, depth);

        if (value != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из копии одномерного массива.
    /// @param width Размер по оси X.
    /// @param height Размер по оси Y.
    /// @param depth Размер по оси Z.
    /// @param cells Элементы в порядке X, Z, Y.
    public Matrix3DLong(int width, int height, int depth, long[] cells)
    {
        if (cells.length != calculateLength(width, height, depth))
        {
            throw new IllegalArgumentException("Invalid array length.");
        }

        _width = width;
        _depth = depth;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix3DLong(Matrix3DLong other)
    {
        _width = other._width;
        _depth = other._depth;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу указанного размера.
    /// @param size Размеры по осям X, Y и Z.
    public Matrix3DLong(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт заполненную матрицу указанного размера.
    /// @param size Размеры по осям X, Y и Z.
    /// @param value Начальное значение элементов.
    public Matrix3DLong(Vector3Int size, long value)
    {
        this(size.x(), size.y(), size.z(), value);
    }

    /// Возвращает размер по оси X.
    /// @return Ширина матрицы.
    public int width()
    {
        return _width;
    }

    /// Возвращает размер по оси Y.
    /// @return Высота матрицы.
    public int height()
    {
        return _cells.length / layerSize();
    }

    /// Возвращает размер по оси Z.
    /// @return Глубина матрицы.
    public int depth()
    {
        return _depth;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров по осям X, Y и Z.
    public Vector3Int size()
    {
        return new Vector3Int(_width, height(), _depth);
    }

    /// Возвращает количество элементов.
    /// @return Длина внутреннего массива.
    public int length()
    {
        return _cells.length;
    }

    /// Возвращает количество элементов в горизонтальном слое XZ.
    /// @return Размер слоя.
    public int layerSize()
    {
        return _width * _depth;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Линейный индекс элемента.
    public int index(int x, int y, int z)
    {
        checkBounds(x, y, z);
        return indexUnchecked(x, y, z);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Позиция элемента.
    /// @return Линейный индекс элемента.
    public int index(Vector3Int position)
    {
        return index(position.x(), position.y(), position.z());
    }

    /// Преобразует координаты в индекс без проверки границ.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Линейный индекс элемента.
    public int indexUnchecked(int x, int y, int z)
    {
        return (y * _depth + z) * _width + x;
    }

    /// Возвращает координату X по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Координата X.
    public int x(int index)
    {
        checkIndex(index);
        return index % _width;
    }

    /// Возвращает координату Y по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Координата Y.
    public int y(int index)
    {
        checkIndex(index);
        return index / layerSize();
    }

    /// Возвращает координату Z по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Координата Z.
    public int z(int index)
    {
        checkIndex(index);
        return index / _width % _depth;
    }

    /// Преобразует линейный индекс в трёхмерную позицию.
    /// @param index Линейный индекс.
    /// @return Позиция элемента.
    public Vector3Int position(int index)
    {
        checkIndex(index);

        var row = index / _width;
        var y = row / _depth;

        return new Vector3Int(
                index - row * _width,
                y,
                row - y * _depth
        );
    }

    /// Возвращает элемент по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Значение элемента.
    public long get(int x, int y, int z)
    {
        return _cells[index(x, y, z)];
    }

    /// Возвращает элемент по позиции.
    /// @param position Позиция элемента.
    /// @return Значение элемента.
    public long get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает элемент по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Значение элемента.
    public long get(int index)
    {
        return _cells[index];
    }

    /// Возвращает элемент без проверки координат.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Значение элемента.
    public long getUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)];
    }

    /// Возвращает элемент или значение по умолчанию.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение элемента или defaultValue.
    public long getOrDefault(int x, int y, int z, long defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает элемент или значение по умолчанию.
    /// @param position Позиция элемента.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение элемента или defaultValue.
    public long getOrDefault(Vector3Int position, long defaultValue)
    {
        return getOrDefault(
                position.x(),
                position.y(),
                position.z(),
                defaultValue
        );
    }

    /// Устанавливает значение элемента.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    public void set(int x, int y, int z, long value)
    {
        _cells[index(x, y, z)] = value;
    }

    /// Устанавливает значение элемента по позиции.
    /// @param position Позиция элемента.
    /// @param value Новое значение.
    public void set(Vector3Int position, long value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс.
    /// @param value Новое значение.
    public void set(int index, long value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, int z, long value)
    {
        _cells[indexUnchecked(x, y, z)] = value;
    }

    /// Устанавливает значение, если координаты находятся внутри матрицы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, long value)
    {
        if (!contains(x, y, z))
        {
            return false;
        }

        setUnchecked(x, y, z, value);
        return true;
    }

    /// Устанавливает значение, если позиция находится внутри матрицы.
    /// @param position Позиция элемента.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(Vector3Int position, long value)
    {
        return trySet(position.x(), position.y(), position.z(), value);
    }

    /// Заменяет элемент и возвращает его предыдущее значение.
    /// @param index Линейный индекс.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public long getAndSet(int index, long value)
    {
        var previous = _cells[index];
        _cells[index] = value;

        return previous;
    }

    /// Заменяет элемент по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public long getAndSet(int x, int y, int z, long value)
    {
        return getAndSet(index(x, y, z), value);
    }

    /// Прибавляет значение к отдельному элементу.
    /// @param index Линейный индекс.
    /// @param value Прибавляемое значение.
    /// @return Новое значение элемента.
    public long addAt(int index, long value)
    {
        return _cells[index] += value;
    }

    /// Прибавляет значение к элементу по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Прибавляемое значение.
    /// @return Новое значение элемента.
    public long addAt(int x, int y, int z, long value)
    {
        return addAt(index(x, y, z), value);
    }

    /// Меняет местами два элемента.
    /// @param first Индекс первого элемента.
    /// @param second Индекс второго элемента.
    public void swap(int first, int second)
    {
        var value = _cells[first];
        _cells[first] = _cells[second];
        _cells[second] = value;
    }

    /// Меняет местами элементы по позициям.
    /// @param first Позиция первого элемента.
    /// @param second Позиция второго элемента.
    public void swap(Vector3Int first, Vector3Int second)
    {
        swap(index(first), index(second));
    }

    /// Меняет местами элементы по координатам.
    /// @param x1 Координата X первого элемента.
    /// @param y1 Координата Y первого элемента.
    /// @param z1 Координата Z первого элемента.
    /// @param x2 Координата X второго элемента.
    /// @param y2 Координата Y второго элемента.
    /// @param z2 Координата Z второго элемента.
    public void swap(int x1, int y1, int z1, int x2, int y2, int z2)
    {
        swap(index(x1, y1, z1), index(x2, y2, z2));
    }

    /// Заполняет матрицу указанным значением.
    /// @param value Значение заполнения.
    public void fill(long value)
    {
        Arrays.fill(_cells, value);
    }

    /// Обнуляет все элементы матрицы.
    public void clear()
    {
        Arrays.fill(_cells, 0L);
    }

    /// Обнуляет отдельный элемент.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    public void clear(int x, int y, int z)
    {
        set(x, y, z, 0L);
    }

    /// Заполняет линию вдоль оси X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Значение заполнения.
    public void fillLineX(int y, int z, long value)
    {
        checkY(y);
        checkZ(z);

        var offset = indexUnchecked(0, y, z);
        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, long value)
    {
        checkX(x);
        checkZ(z);

        var step = layerSize();

        for (var i = indexUnchecked(x, 0, z); i < _cells.length; i += step)
        {
            _cells[i] = value;
        }
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, long value)
    {
        checkX(x);
        checkY(y);

        var offset = indexUnchecked(x, y, 0);

        for (var z = 0; z < _depth; z++)
        {
            _cells[offset + z * _width] = value;
        }
    }

    /// Заполняет плоскость XY.
    /// @param z Координата плоскости.
    /// @param value Значение заполнения.
    public void fillPlaneXY(int z, long value)
    {
        checkZ(z);

        var step = layerSize();
        var offset = z * _width;
        var height = height();

        for (var y = 0; y < height; y++)
        {
            Arrays.fill(_cells, offset, offset + _width, value);
            offset += step;
        }
    }

    /// Заполняет непрерывный горизонтальный слой XZ.
    /// @param y Координата слоя.
    /// @param value Значение заполнения.
    public void fillPlaneXZ(int y, long value)
    {
        checkY(y);

        var layerSize = layerSize();
        var offset = y * layerSize;

        Arrays.fill(_cells, offset, offset + layerSize, value);
    }

    /// Заполняет плоскость YZ.
    /// @param x Координата плоскости.
    /// @param value Значение заполнения.
    public void fillPlaneYZ(int x, long value)
    {
        checkX(x);

        for (var i = x; i < _cells.length; i += _width)
        {
            _cells[i] = value;
        }
    }

    /// Заполняет прямоугольную трёхмерную область.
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
            long value)
    {
        checkRegion(x, y, z, width, height, depth);

        if (width == 0 || height == 0 || depth == 0)
        {
            return;
        }

        var layerSize = layerSize();

        if (width == _width && depth == _depth)
        {
            var offset = y * layerSize;
            Arrays.fill(_cells, offset, offset + height * layerSize, value);
            return;
        }

        if (width == _width)
        {
            var count = depth * _width;

            for (var dy = 0; dy < height; dy++)
            {
                var offset = indexUnchecked(0, y + dy, z);
                Arrays.fill(_cells, offset, offset + count, value);
            }

            return;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var offset = indexUnchecked(x, y + dy, z);

            for (var dz = 0; dz < depth; dz++)
            {
                Arrays.fill(_cells, offset, offset + width, value);
                offset += _width;
            }
        }
    }

    /// Заполняет область по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @param value Значение заполнения.
    public void fillRegion(Vector3Int position, Vector3Int size, long value)
    {
        fillRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z(),
                value
        );
    }

    /// Обнуляет прямоугольную область.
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
        fillRegion(x, y, z, width, height, depth, 0L);
    }

    /// Обнуляет область по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    public void clearRegion(Vector3Int position, Vector3Int size)
    {
        fillRegion(position, size, 0L);
    }

    /// Заполняет внешнюю поверхность матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(long value)
    {
        var height = height();

        if (_width <= 2 || height <= 2 || _depth <= 2)
        {
            fill(value);
            return;
        }

        fillPlaneXZ(0, value);
        fillPlaneXZ(height - 1, value);

        for (var y = 1; y < height - 1; y++)
        {
            var offset = y * layerSize();

            Arrays.fill(_cells, offset, offset + _width, value);

            var lastRow = offset + (_depth - 1) * _width;
            Arrays.fill(_cells, lastRow, lastRow + _width, value);

            for (var z = 1; z < _depth - 1; z++)
            {
                var row = offset + z * _width;

                _cells[row] = value;
                _cells[row + _width - 1] = value;
            }
        }
    }

    /// Заполняет угловые элементы матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(long value)
    {
        var maxX = _width - 1;
        var maxY = height() - 1;
        var maxZ = _depth - 1;

        setUnchecked(0, 0, 0, value);
        setUnchecked(maxX, 0, 0, value);
        setUnchecked(0, maxY, 0, value);
        setUnchecked(maxX, maxY, 0, value);
        setUnchecked(0, 0, maxZ, value);
        setUnchecked(maxX, 0, maxZ, value);
        setUnchecked(0, maxY, maxZ, value);
        setUnchecked(maxX, maxY, maxZ, value);
    }

    /// Заполняет главную пространственную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(long value)
    {
        var count = Math.min(_width, Math.min(height(), _depth));

        for (var i = 0; i < count; i++)
        {
            setUnchecked(i, i, i, value);
        }
    }

    /// Заменяет все вхождения указанного значения.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество найденных элементов.
    public int replace(long oldValue, long newValue)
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

    /// Возвращает копию линии вдоль оси X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Массив элементов линии.
    public long[] getLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var offset = indexUnchecked(0, y, z);

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает копию линии вдоль оси Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return Массив элементов линии.
    public long[] getLineY(int x, int z)
    {
        var result = new long[height()];
        copyLineY(x, z, result, 0);

        return result;
    }

    /// Возвращает копию линии вдоль оси Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Массив элементов линии.
    public long[] getLineZ(int x, int y)
    {
        var result = new long[_depth];
        copyLineZ(x, y, result, 0);

        return result;
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyLineX(int y, int z, long[] destination, int offset)
    {
        checkY(y);
        checkZ(z);
        checkArrayRange(destination.length, offset, _width);

        System.arraycopy(
                _cells,
                indexUnchecked(0, y, z),
                destination,
                offset,
                _width
        );
    }

    /// Копирует линию Y в существующий массив.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyLineY(int x, int z, long[] destination, int offset)
    {
        checkX(x);
        checkZ(z);

        var height = height();
        checkArrayRange(destination.length, offset, height);

        var source = indexUnchecked(x, 0, z);
        var step = layerSize();

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[source];
            source += step;
        }
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyLineZ(int x, int y, long[] destination, int offset)
    {
        checkX(x);
        checkY(y);
        checkArrayRange(destination.length, offset, _depth);

        var source = indexUnchecked(x, y, 0);

        for (var z = 0; z < _depth; z++)
        {
            destination[offset + z] = _cells[source];
            source += _width;
        }
    }

    /// Устанавливает элементы линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param values Массив новых значений.
    public void setLineX(int y, int z, long[] values)
    {
        checkY(y);
        checkZ(z);
        checkArrayLength(values.length, _width);

        System.arraycopy(
                values, 0,
                _cells, indexUnchecked(0, y, z),
                _width
        );
    }

    /// Устанавливает элементы линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param values Массив новых значений.
    public void setLineY(int x, int z, long[] values)
    {
        checkX(x);
        checkZ(z);

        var height = height();
        checkArrayLength(values.length, height);

        var offset = indexUnchecked(x, 0, z);
        var step = layerSize();

        for (var y = 0; y < height; y++)
        {
            _cells[offset] = values[y];
            offset += step;
        }
    }

    /// Устанавливает элементы линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param values Массив новых значений.
    public void setLineZ(int x, int y, long[] values)
    {
        checkX(x);
        checkY(y);
        checkArrayLength(values.length, _depth);

        var offset = indexUnchecked(x, y, 0);

        for (var z = 0; z < _depth; z++)
        {
            _cells[offset] = values[z];
            offset += _width;
        }
    }

    /// Возвращает копию плоскости XY в виде массива.
    /// Элементы расположены в порядке X, Y.
    /// @param z Координата плоскости.
    /// @return Массив элементов плоскости.
    public long[] getPlaneXY(int z)
    {
        checkZ(z);

        var height = height();
        var result = new long[_width * height];
        var step = layerSize();
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(
                    _cells, offset,
                    result, y * _width,
                    _width
            );

            offset += step;
        }

        return result;
    }

    /// Возвращает копию горизонтального слоя XZ.
    /// Элементы расположены в порядке X, Z.
    /// @param y Координата слоя.
    /// @return Массив элементов слоя.
    public long[] getPlaneXZ(int y)
    {
        checkY(y);

        var layerSize = layerSize();
        var offset = y * layerSize;

        return Arrays.copyOfRange(_cells, offset, offset + layerSize);
    }

    /// Возвращает копию плоскости YZ.
    /// Элементы расположены в порядке Y, Z.
    /// @param x Координата плоскости.
    /// @return Массив элементов плоскости.
    public long[] getPlaneYZ(int x)
    {
        checkX(x);

        var height = height();
        var result = new long[height * _depth];
        var step = layerSize();

        for (var z = 0; z < _depth; z++)
        {
            var source = indexUnchecked(x, 0, z);
            var target = z * height;

            for (var y = 0; y < height; y++)
            {
                result[target + y] = _cells[source];
                source += step;
            }
        }

        return result;
    }

    /// Устанавливает элементы плоскости XY.
    /// @param z Координата плоскости.
    /// @param values Элементы в порядке X, Y.
    public void setPlaneXY(int z, long[] values)
    {
        checkZ(z);

        var height = height();
        checkArrayLength(values.length, _width * height);

        var offset = z * _width;
        var step = layerSize();

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(
                    values, y * _width,
                    _cells, offset,
                    _width
            );

            offset += step;
        }
    }

    /// Устанавливает элементы горизонтального слоя XZ.
    /// @param y Координата слоя.
    /// @param values Элементы в порядке X, Z.
    public void setPlaneXZ(int y, long[] values)
    {
        checkY(y);

        var layerSize = layerSize();
        checkArrayLength(values.length, layerSize);

        System.arraycopy(
                values, 0,
                _cells, y * layerSize,
                layerSize
        );
    }

    /// Устанавливает элементы плоскости YZ.
    /// @param x Координата плоскости.
    /// @param values Элементы в порядке Y, Z.
    public void setPlaneYZ(int x, long[] values)
    {
        checkX(x);

        var height = height();
        checkArrayLength(values.length, height * _depth);

        var step = layerSize();

        for (var z = 0; z < _depth; z++)
        {
            var target = indexUnchecked(x, 0, z);
            var source = z * height;

            for (var y = 0; y < height; y++)
            {
                _cells[target] = values[source + y];
                target += step;
            }
        }
    }

    /// Меняет местами две плоскости XY.
    /// @param first Координата первой плоскости.
    /// @param second Координата второй плоскости.
    public void swapPlanesXY(int first, int second)
    {
        checkZ(first);
        checkZ(second);

        if (first == second)
        {
            return;
        }

        var height = height();
        var step = layerSize();
        var a = first * _width;
        var b = second * _width;

        for (var y = 0; y < height; y++)
        {
            swapRanges(a, b, _width);

            a += step;
            b += step;
        }
    }

    /// Меняет местами два горизонтальных слоя XZ.
    /// @param first Координата первого слоя.
    /// @param second Координата второго слоя.
    public void swapPlanesXZ(int first, int second)
    {
        checkY(first);
        checkY(second);

        if (first == second)
        {
            return;
        }

        var layerSize = layerSize();

        swapRanges(first * layerSize, second * layerSize, layerSize);
    }

    /// Меняет местами две плоскости YZ.
    /// @param first Координата первой плоскости.
    /// @param second Координата второй плоскости.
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

    /// Прибавляет значение ко всем элементам.
    /// @param value Прибавляемое значение.
    public void add(long value)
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

    /// Поэлементно складывает матрицы.
    /// @param other Прибавляемая матрица.
    public void add(Matrix3DLong other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += cells[i];
        }
    }

    /// Вычитает значение из всех элементов.
    /// @param value Вычитаемое значение.
    public void subtract(long value)
    {
        add(-value);
    }

    /// Поэлементно вычитает другую матрицу.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix3DLong other)
    {
        checkSize(other);

        if (this == other)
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

    /// Умножает все элементы на указанное значение.
    /// @param value Множитель.
    public void multiply(long value)
    {
        if (value == 1)
        {
            return;
        }

        if (value == 0)
        {
            clear();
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

    /// Поэлементно умножает матрицы.
    /// @param other Матрица множителей.
    public void multiplyElements(Matrix3DLong other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= cells[i];
        }
    }

    /// Делит все элементы на указанное значение.
    /// @param value Делитель.
    /// @throws ArithmeticException Если делитель равен нулю.
    public void divide(long value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero.");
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

    /// Поэлементно делит матрицы.
    /// Перед изменением проверяет все делители.
    /// @param other Матрица делителей.
    /// @throws ArithmeticException Если присутствует нулевой делитель.
    public void divideElements(Matrix3DLong other)
    {
        checkSize(other);

        if (other.containsValue(0L))
        {
            throw new ArithmeticException("Division by zero.");
        }

        if (this == other)
        {
            fill(1L);
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= cells[i];
        }
    }

    /// Делит элементы с округлением результата вниз.
    /// @param value Делитель.
    public void floorDivide(long value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero.");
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

    /// Вычисляет остаток от деления каждого элемента.
    /// @param value Делитель.
    public void remainder(long value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero.");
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

    /// Вычисляет неотрицательный остаток от деления.
    /// @param value Положительный модуль.
    public void modulo(long value)
    {
        if (value <= 0)
        {
            throw new IllegalArgumentException("Modulus must be positive.");
        }

        if (value == 1)
        {
            clear();
            return;
        }

        if ((value & (value - 1)) == 0)
        {
            and(value - 1);
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.floorMod(_cells[i], value);
        }
    }

    /// Выполняет беззнаковое деление элементов.
    /// Отрицательные long интерпретируются как значения от 2^63 до 2^64−1.
    /// @param value Беззнаковый делитель.
    public void divideUnsigned(long value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero.");
        }

        if (value == 1)
        {
            return;
        }

        if ((value & (value - 1)) == 0)
        {
            shiftRightUnsigned(Long.numberOfTrailingZeros(value));
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Long.divideUnsigned(_cells[i], value);
        }
    }

    /// Вычисляет беззнаковый остаток от деления.
    /// @param value Беззнаковый делитель.
    public void remainderUnsigned(long value)
    {
        if (value == 0)
        {
            throw new ArithmeticException("Division by zero.");
        }

        if ((value & (value - 1)) == 0)
        {
            and(value - 1);
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Long.remainderUnsigned(_cells[i], value);
        }
    }

    /// Меняет знак всех элементов.
    /// Long.MIN_VALUE сохраняет значение вследствие переполнения.
    public void negate()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = -_cells[i];
        }
    }

    /// Заменяет элементы их абсолютными значениями.
    /// Long.MIN_VALUE сохраняет значение вследствие переполнения.
    public void abs()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.abs(_cells[i]);
        }
    }

    /// Заменяет элементы значениями −1, 0 или 1 в зависимости от знака.
    public void sign()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Long.signum(_cells[i]);
        }
    }

    /// Возводит все элементы в квадрат.
    public void square()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];
            _cells[i] = value * value;
        }
    }

    /// Ограничивает элементы указанным диапазоном.
    /// @param min Минимальное значение.
    /// @param max Максимальное значение.
    public void clamp(long min, long max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range.");
        }

        if (min == max)
        {
            fill(min);
            return;
        }

        if (min == Long.MIN_VALUE && max == Long.MAX_VALUE)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(min, Math.min(max, _cells[i]));
        }
    }

    /// Ограничивает элементы беззнаковым диапазоном.
    /// @param min Минимальное беззнаковое значение.
    /// @param max Максимальное беззнаковое значение.
    public void clampUnsigned(long min, long max)
    {
        if (Long.compareUnsigned(min, max) > 0)
        {
            throw new IllegalArgumentException("Invalid unsigned range.");
        }

        if (min == max)
        {
            fill(min);
            return;
        }

        if (min == 0 && max == -1L)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Long.compareUnsigned(value, min) < 0)
            {
                _cells[i] = min;
            }
            else if (Long.compareUnsigned(value, max) > 0)
            {
                _cells[i] = max;
            }
        }
    }

    /// Выбирает минимальные значения соответствующих элементов.
    /// @param other Сравниваемая матрица.
    public void min(Matrix3DLong other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.min(_cells[i], cells[i]);
        }
    }

    /// Выбирает максимальные значения соответствующих элементов.
    /// @param other Сравниваемая матрица.
    public void max(Matrix3DLong other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(_cells[i], cells[i]);
        }
    }

    /// Применяет побитовую операцию AND ко всем элементам.
    /// @param mask Битовая маска.
    public void and(long mask)
    {
        if (mask == -1L)
        {
            return;
        }

        if (mask == 0)
        {
            clear();
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= mask;
        }
    }

    /// Выполняет поэлементную побитовую операцию AND.
    /// @param other Матрица битовых масок.
    public void and(Matrix3DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= cells[i];
        }
    }

    /// Применяет побитовую операцию OR ко всем элементам.
    /// @param mask Битовая маска.
    public void or(long mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == -1L)
        {
            fill(-1L);
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= mask;
        }
    }

    /// Выполняет поэлементную побитовую операцию OR.
    /// @param other Матрица битовых масок.
    public void or(Matrix3DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= cells[i];
        }
    }

    /// Применяет побитовую операцию XOR ко всем элементам.
    /// @param mask Битовая маска.
    public void xor(long mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == -1L)
        {
            not();
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= mask;
        }
    }

    /// Выполняет поэлементную побитовую операцию XOR.
    /// @param other Матрица битовых масок.
    public void xor(Matrix3DLong other)
    {
        checkSize(other);

        if (this == other)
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

    /// Инвертирует все биты каждого элемента.
    public void not()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~_cells[i];
        }
    }

    /// Сдвигает биты всех элементов влево.
    /// @param bits Количество битов от 0 до 63.
    public void shiftLeft(int bits)
    {
        checkBit(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] <<= bits;
        }
    }

    /// Сдвигает биты вправо с сохранением знака.
    /// @param bits Количество битов от 0 до 63.
    public void shiftRight(int bits)
    {
        checkBit(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] >>= bits;
        }
    }

    /// Сдвигает биты вправо с заполнением нулями.
    /// @param bits Количество битов от 0 до 63.
    public void shiftRightUnsigned(int bits)
    {
        checkBit(bits);

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] >>>= bits;
        }
    }

    /// Циклически сдвигает биты элементов влево.
    /// @param bits Количество битов сдвига.
    public void rotateBitsLeft(int bits)
    {
        bits &= 63;

        if (bits == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Long.rotateLeft(_cells[i], bits);
        }
    }

    /// Циклически сдвигает биты элементов вправо.
    /// @param bits Количество битов сдвига.
    public void rotateBitsRight(int bits)
    {
        rotateBitsLeft(-bits);
    }

    /// Возвращает значение отдельного бита.
    /// @param index Линейный индекс элемента.
    /// @param bit Индекс бита от 0 до 63.
    /// @return true, если бит установлен.
    public boolean getBit(int index, int bit)
    {
        checkBit(bit);
        return (_cells[index] & (1L << bit)) != 0;
    }

    /// Возвращает значение отдельного бита по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param bit Индекс бита от 0 до 63.
    /// @return true, если бит установлен.
    public boolean getBit(int x, int y, int z, int bit)
    {
        return getBit(index(x, y, z), bit);
    }

    /// Устанавливает или сбрасывает отдельный бит.
    /// @param index Линейный индекс элемента.
    /// @param bit Индекс бита от 0 до 63.
    /// @param value Новое состояние бита.
    public void setBit(int index, int bit, boolean value)
    {
        checkBit(bit);

        var mask = 1L << bit;

        if (value)
        {
            _cells[index] |= mask;
        }
        else
        {
            _cells[index] &= ~mask;
        }
    }

    /// Устанавливает отдельный бит по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param bit Индекс бита от 0 до 63.
    /// @param value Новое состояние бита.
    public void setBit(int x, int y, int z, int bit, boolean value)
    {
        setBit(index(x, y, z), bit, value);
    }

    /// Инвертирует отдельный бит элемента.
    /// @param index Линейный индекс элемента.
    /// @param bit Индекс бита от 0 до 63.
    /// @return Новое состояние бита.
    public boolean toggleBit(int index, int bit)
    {
        checkBit(bit);

        var mask = 1L << bit;

        _cells[index] ^= mask;

        return (_cells[index] & mask) != 0;
    }

    /// Инвертирует отдельный бит по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param bit Индекс бита от 0 до 63.
    /// @return Новое состояние бита.
    public boolean toggleBit(int x, int y, int z, int bit)
    {
        return toggleBit(index(x, y, z), bit);
    }

    /// Подсчитывает количество установленных битов во всей матрице.
    /// @return Общее количество единичных битов.
    public long countBits()
    {
        var count = 0L;

        for (var value : _cells)
        {
            count += Long.bitCount(value);
        }

        return count;
    }

    /// Подсчитывает элементы, содержащие все биты указанной маски.
    /// @param mask Битовая маска.
    /// @return Количество подходящих элементов.
    public int countMask(long mask)
    {
        if (mask == 0)
        {
            return _cells.length;
        }

        var count = 0;

        for (var value : _cells)
        {
            if ((value & mask) == mask)
            {
                count++;
            }
        }

        return count;
    }

    /// Возвращает минимальное знаковое значение.
    /// @return Минимальный элемент.
    public long min()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.min(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает максимальное знаковое значение.
    /// @return Максимальный элемент.
    public long max()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.max(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает минимальное беззнаковое значение.
    /// Результат хранится в битовом представлении unsigned long.
    /// @return Минимальный беззнаковый элемент.
    public long minUnsigned()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Long.compareUnsigned(value, result) < 0)
            {
                result = value;
            }
        }

        return result;
    }

    /// Возвращает максимальное беззнаковое значение.
    /// Результат хранится в битовом представлении unsigned long.
    /// @return Максимальный беззнаковый элемент.
    public long maxUnsigned()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Long.compareUnsigned(value, result) > 0)
            {
                result = value;
            }
        }

        return result;
    }

    /// Вычисляет сумму элементов с циклическим переполнением.
    /// @return Сумма по модулю 2^64.
    public long sum()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += value;
        }

        return result;
    }

    /// Вычисляет сумму с проверкой переполнения.
    /// @return Точная сумма элементов типа long.
    /// @throws ArithmeticException Если промежуточная сумма переполняется.
    public long sumExact()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result = Math.addExact(result, value);
        }

        return result;
    }

    /// Вычисляет сумму с использованием 128-битного аккумулятора.
    /// При преобразовании результата в double возможно округление.
    /// @return Сумма без целочисленного переполнения.
    public double sumDouble()
    {
        var low = 0L;
        var high = 0L;

        for (var value : _cells)
        {
            var previous = low;
            low += value;
            high += value >> 63;

            if (Long.compareUnsigned(low, previous) < 0)
            {
                high++;
            }
        }

        return signed128ToDouble(high, low);
    }

    /// Вычисляет сумму беззнаковых элементов.
    /// При преобразовании результата в double возможно округление.
    /// @return Беззнаковая сумма без целочисленного переполнения.
    public double sumUnsigned()
    {
        var low = 0L;
        var high = 0L;

        for (var value : _cells)
        {
            var previous = low;
            low += value;

            if (Long.compareUnsigned(low, previous) < 0)
            {
                high++;
            }
        }

        return Math.fma((double) high, 0x1.0p64, unsignedToDouble(low));
    }

    /// Вычисляет среднее арифметическое элементов.
    /// @return Среднее знаковое значение.
    public double average()
    {
        return sumDouble() / _cells.length;
    }

    /// Вычисляет среднее арифметическое беззнаковых элементов.
    /// @return Среднее беззнаковое значение.
    public double averageUnsigned()
    {
        return sumUnsigned() / _cells.length;
    }

    /// Вычисляет сумму квадратов элементов.
    /// @return Квадрат евклидовой нормы.
    public double normSquared()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            result = Math.fma((double) value, (double) value, result);
        }

        return result;
    }

    /// Вычисляет евклидову норму матрицы.
    /// @return Квадратный корень из суммы квадратов элементов.
    public double norm()
    {
        return Math.sqrt(normSquared());
    }

    /// Вычисляет скалярное произведение элементов двух матриц.
    /// @param other Вторая матрица.
    /// @return Сумма произведений соответствующих элементов.
    public double dot(Matrix3DLong other)
    {
        checkSize(other);

        var result = 0.0;
        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            result = Math.fma(
                    (double) _cells[i],
                    (double) cells[i],
                    result
            );
        }

        return result;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Вторая матрица.
    /// @return Сумма квадратов разностей элементов.
    public double distanceSquared(Matrix3DLong other)
    {
        checkSize(other);

        var result = 0.0;
        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = differenceDouble(_cells[i], cells[i]);

            result = Math.fma(difference, difference, result);
        }

        return result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// @param other Вторая матрица.
    /// @return Евклидово расстояние.
    public double distance(Matrix3DLong other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Вычисляет дисперсию генеральной совокупности.
    /// @return Средний квадрат отклонений от среднего.
    public double variance()
    {
        var origin = _cells[0];
        var mean = 0.0;
        var m2 = 0.0;
        var count = 0;

        for (var value : _cells)
        {
            var shifted = differenceDouble(value, origin);
            count++;

            var delta = shifted - mean;
            mean += delta / count;

            m2 = Math.fma(delta, shifted - mean, m2);
        }

        return Math.max(0.0, m2 / count);
    }

    /// Вычисляет стандартное отклонение элементов.
    /// @return Квадратный корень из дисперсии.
    public double standardDeviation()
    {
        return Math.sqrt(variance());
    }

    /// Вычисляет сумму элементов главной пространственной диагонали.
    /// Допускает циклическое переполнение.
    /// @return Сумма диагональных элементов.
    public long diagonalSum()
    {
        var count = Math.min(_width, Math.min(height(), _depth));
        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            result += getUnchecked(i, i, i);
        }

        return result;
    }

    /// Подсчитывает количество элементов с указанным значением.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(long value)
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

    /// Подсчитывает количество ненулевых элементов.
    /// @return Количество ненулевых элементов.
    public int countNonZero()
    {
        return _cells.length - count(0L);
    }

    /// Подсчитывает элементы внутри включительного диапазона.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    /// @return Количество подходящих элементов.
    public int countInRange(long min, long max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range.");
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

    /// Подсчитывает элементы внутри беззнакового диапазона.
    /// @param min Нижняя беззнаковая граница.
    /// @param max Верхняя беззнаковая граница.
    /// @return Количество подходящих элементов.
    public int countInRangeUnsigned(long min, long max)
    {
        if (Long.compareUnsigned(min, max) > 0)
        {
            throw new IllegalArgumentException("Invalid unsigned range.");
        }

        var result = 0;

        for (var value : _cells)
        {
            if (Long.compareUnsigned(value, min) >= 0
                    && Long.compareUnsigned(value, max) <= 0)
            {
                result++;
            }
        }

        return result;
    }

    /// Создаёт гистограмму значений указанного диапазона.
    /// Каждый индекс соответствует отдельному целочисленному значению.
    /// @param min Минимальное учитываемое значение.
    /// @param max Максимальное учитываемое значение.
    /// @return Массив частот.
    public int[] histogram(long min, long max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid range.");
        }

        var range = Math.subtractExact(max, min);
        var length = Math.toIntExact(Math.addExact(range, 1L));
        var result = new int[length];

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                result[(int) (value - min)]++;
            }
        }

        return result;
    }

    /// Создаёт приближённую гистограмму с заданным числом интервалов.
    /// @param min Нижняя граница диапазона.
    /// @param max Верхняя граница диапазона.
    /// @param bins Количество интервалов.
    /// @return Массив частот интервалов.
    public int[] histogram(long min, long max, int bins)
    {
        if (min > max || bins <= 0)
        {
            throw new IllegalArgumentException("Invalid histogram parameters.");
        }

        var result = new int[bins];

        if (min == max)
        {
            result[0] = count(min);
            return result;
        }

        var scale = bins / differenceDouble(max, min);

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                var offset = differenceDouble(value, min);
                var index = Math.min(bins - 1, (int) (offset * scale));

                result[index]++;
            }
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или −1.
    public int indexOf(long value)
    {
        for (var i = 0; i < _cells.length; i++)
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
    /// @return Линейный индекс или −1.
    public int lastIndexOf(long value)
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

    /// Находит первый элемент, содержащий все биты маски.
    /// @param mask Искомая битовая маска.
    /// @return Линейный индекс или −1.
    public int indexOfMask(long mask)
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

    /// Находит позицию первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Позиция элемента или null.
    public Vector3Int find(long value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Находит позицию первого элемента, содержащего все биты маски.
    /// @param mask Искомая битовая маска.
    /// @return Позиция элемента или null.
    public Vector3Int findMask(long mask)
    {
        var index = indexOfMask(mask);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие указанного значения.
    /// @param value Искомое значение.
    /// @return true, если значение присутствует.
    public boolean containsValue(long value)
    {
        return indexOf(value) >= 0;
    }

    /// Находит индекс первого минимального элемента.
    /// @return Линейный индекс минимального элемента.
    public int indexOfMin()
    {
        var index = 0;
        var min = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value < min)
            {
                min = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит индекс первого максимального элемента.
    /// @return Линейный индекс максимального элемента.
    public int indexOfMax()
    {
        var index = 0;
        var max = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value > max)
            {
                max = value;
                index = i;
            }
        }

        return index;
    }

    /// Отражает матрицу вдоль оси X без создания копии.
    public void flipX()
    {
        if (_width == 1)
        {
            return;
        }

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            reverseRange(offset, offset + _width);
        }
    }

    /// Отражает матрицу вдоль оси Y без создания копии.
    public void flipY()
    {
        var height = height();
        var layerSize = layerSize();

        for (var y = 0; y < height / 2; y++)
        {
            swapRanges(
                    y * layerSize,
                    (height - 1 - y) * layerSize,
                    layerSize
            );
        }
    }

    /// Отражает матрицу вдоль оси Z без создания копии.
    public void flipZ()
    {
        var height = height();
        var layerSize = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * layerSize;

            for (var z = 0; z < _depth / 2; z++)
            {
                swapRanges(
                        offset + z * _width,
                        offset + (_depth - 1 - z) * _width,
                        _width
                );
            }
        }
    }

    /// Меняет местами оси X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix3DLong transposeXY()
    {
        var height = height();
        var result = new Matrix3DLong(height, _width, _depth);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(y, x, z, _cells[source++]);
                }
            }
        }

        return result;
    }

    /// Меняет местами оси X и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DLong transposeXZ()
    {
        var height = height();
        var result = new Matrix3DLong(_depth, height, _width);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(z, y, x, _cells[source++]);
                }
            }
        }

        return result;
    }

    /// Меняет местами оси Y и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DLong transposeYZ()
    {
        var height = height();
        var result = new Matrix3DLong(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells, indexUnchecked(0, y, z),
                        result._cells, result.indexUnchecked(0, z, y),
                        _width
                );
            }
        }

        return result;
    }

    /// Меняет местами оси X и Y без создания копии.
    /// Требует одинакового размера по осям X и Y.
    public void transposeXYInPlace()
    {
        if (_width != height())
        {
            throw new IllegalStateException("Width must equal height.");
        }

        for (var z = 0; z < _depth; z++)
        {
            for (var y = 0; y < _width; y++)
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

    /// Меняет местами оси X и Z без создания копии.
    /// Требует одинакового размера по осям X и Z.
    public void transposeXZInPlace()
    {
        if (_width != _depth)
        {
            throw new IllegalStateException("Width must equal depth.");
        }

        var height = height();

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = z + 1; x < _width; x++)
                {
                    swap(
                            indexUnchecked(x, y, z),
                            indexUnchecked(z, y, x)
                    );
                }
            }
        }
    }

    /// Меняет местами оси Y и Z без создания копии.
    /// Требует одинакового размера по осям Y и Z.
    public void transposeYZInPlace()
    {
        if (height() != _depth)
        {
            throw new IllegalStateException("Height must equal depth.");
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

    /// Поворачивает матрицу на 90 градусов вокруг оси X.
    /// Использует правостороннее направление вращения.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateX90()
    {
        var height = height();
        var result = new Matrix3DLong(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells, indexUnchecked(0, y, z),
                        result._cells,
                        result.indexUnchecked(0, _depth - 1 - z, y),
                        _width
                );
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Y.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateY90()
    {
        var height = height();
        var result = new Matrix3DLong(_depth, height, _width);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(
                            z, y, _width - 1 - x,
                            _cells[source++]
                    );
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Z.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateZ90()
    {
        var height = height();
        var result = new Matrix3DLong(height, _width, _depth);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(
                            height - 1 - y, x, z,
                            _cells[source++]
                    );
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси X.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateX270()
    {
        var height = height();
        var result = new Matrix3DLong(_width, _depth, height);

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells, indexUnchecked(0, y, z),
                        result._cells,
                        result.indexUnchecked(0, z, height - 1 - y),
                        _width
                );
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Y.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateY270()
    {
        var height = height();
        var result = new Matrix3DLong(_depth, height, _width);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(
                            _depth - 1 - z, y, x,
                            _cells[source++]
                    );
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Z.
    /// @return Новая повёрнутая матрица.
    public Matrix3DLong rotateZ270()
    {
        var height = height();
        var result = new Matrix3DLong(height, _width, _depth);
        var source = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(
                            y, _width - 1 - x, z,
                            _cells[source++]
                    );
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси X.
    public void rotateX180()
    {
        var rows = _cells.length / _width;

        for (var row = 0; row < rows / 2; row++)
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
        var layerSize = layerSize();

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            reverseRange(offset, offset + layerSize);
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Z.
    public void rotateZ180()
    {
        var height = height();
        var layerSize = layerSize();

        for (var y = 0; y < height / 2; y++)
        {
            var firstLayer = y * layerSize;
            var secondLayer = (height - 1 - y) * layerSize;

            for (var z = 0; z < _depth; z++)
            {
                var first = firstLayer + z * _width;
                var second = secondLayer + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    swap(first + x, second + _width - 1 - x);
                }
            }
        }

        if ((height & 1) != 0)
        {
            var offset = height / 2 * layerSize;

            for (var z = 0; z < _depth; z++)
            {
                var row = offset + z * _width;
                reverseRange(row, row + _width);
            }
        }
    }

    /// Поворачивает матрицу вокруг X на 90 градусов без создания копии.
    /// Требует одинакового размера по осям Y и Z.
    public void rotateX90InPlace()
    {
        transposeYZInPlace();
        flipY();
    }

    /// Поворачивает матрицу вокруг Y на 90 градусов без создания копии.
    /// Требует одинакового размера по осям X и Z.
    public void rotateY90InPlace()
    {
        transposeXZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу вокруг Z на 90 градусов без создания копии.
    /// Требует одинакового размера по осям X и Y.
    public void rotateZ90InPlace()
    {
        transposeXYInPlace();
        flipX();
    }

    /// Поворачивает матрицу вокруг X на 270 градусов без создания копии.
    public void rotateX270InPlace()
    {
        transposeYZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу вокруг Y на 270 градусов без создания копии.
    public void rotateY270InPlace()
    {
        transposeXZInPlace();
        flipX();
    }

    /// Поворачивает матрицу вокруг Z на 270 градусов без создания копии.
    public void rotateZ270InPlace()
    {
        transposeXYInPlace();
        flipY();
    }

    /// Отражает матрицу одновременно вдоль всех трёх осей.
    public void reverse()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Новая матрица.
    public Matrix3DLong copy()
    {
        return new Matrix3DLong(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица такого же размера.
    public void copyFrom(Matrix3DLong other)
    {
        checkSize(other);

        if (this != other)
        {
            System.arraycopy(
                    other._cells, 0,
                    _cells, 0,
                    _cells.length
            );
        }
    }

    /// Создаёт копию прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Новая матрица указанной области.
    public Matrix3DLong subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DLong(width, height, depth);

        result.copyRegionUnchecked(
                this,
                x, y, z,
                0, 0, 0,
                width, height, depth
        );

        return result;
    }

    /// Создаёт копию области по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @return Новая матрица указанной области.
    public Matrix3DLong subMatrix(Vector3Int position, Vector3Int size)
    {
        return subMatrix(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z()
        );
    }

    /// Вставляет другую матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    public void paste(Matrix3DLong source, int x, int y, int z)
    {
        copyRegion(
                source,
                0, 0, 0,
                x, y, z,
                source._width, source.height(), source._depth
        );
    }

    /// Вставляет другую матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Начальная позиция.
    public void paste(Matrix3DLong source, Vector3Int position)
    {
        paste(source, position.x(), position.y(), position.z());
    }

    /// Копирует область между матрицами.
    /// Поддерживает перекрывающиеся области одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param sourceZ Начальная координата Z источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param targetZ Начальная координата Z назначения.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    public void copyRegion(
            Matrix3DLong source,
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

        if (width == 0 || height == 0 || depth == 0)
        {
            return;
        }

        copyRegionUnchecked(
                source,
                sourceX, sourceY, sourceZ,
                targetX, targetY, targetZ,
                width, height, depth
        );
    }

    /// Копирует область по векторам позиций и размера.
    /// @param source Исходная матрица.
    /// @param sourcePosition Начальная позиция источника.
    /// @param targetPosition Начальная позиция назначения.
    /// @param size Размер копируемой области.
    public void copyRegion(
            Matrix3DLong source,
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
                size.x(), size.y(), size.z()
        );
    }

    /// Создаёт матрицу нового размера с сохранением существующих элементов.
    /// Новые элементы заполняются нулями.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Матрица нового размера.
    public Matrix3DLong resize(int width, int height, int depth)
    {
        return resize(width, height, depth, 0L);
    }

    /// Создаёт матрицу нового размера с заполнением новых элементов.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых элементов.
    /// @return Матрица нового размера.
    public Matrix3DLong resize(
            int width, int height, int depth,
            long defaultValue)
    {
        var result = new Matrix3DLong(width, height, depth, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0, 0,
                0, 0, 0,
                Math.min(width, _width),
                Math.min(height, height()),
                Math.min(depth, _depth)
        );

        return result;
    }

    /// Изменяет размеры копии матрицы без изменения порядка элементов.
    /// Общее количество элементов должно сохраняться.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Матрица новой формы.
    public Matrix3DLong reshape(int width, int height, int depth)
    {
        return new Matrix3DLong(width, height, depth, _cells);
    }

    /// Масштабирует матрицу методом ближайшего соседа.
    /// Сохраняет исходные целочисленные значения без интерполяции.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Масштабированная матрица.
    public Matrix3DLong resample(int width, int height, int depth)
    {
        var result = new Matrix3DLong(width, height, depth);

        var sourceHeight = height();
        var xIndices = samplingIndices(_width, width);
        var yIndices = samplingIndices(sourceHeight, height);
        var zIndices = samplingIndices(_depth, depth);

        var target = 0;

        for (var y = 0; y < height; y++)
        {
            var sourceY = yIndices[y];

            for (var z = 0; z < depth; z++)
            {
                var offset = indexUnchecked(0, sourceY, zIndices[z]);

                for (var x = 0; x < width; x++)
                {
                    result._cells[target++] = _cells[offset + xIndices[x]];
                }
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DByte.
    /// Значения за пределами byte циклически переполняются.
    /// @return Новая матрица типа byte.
    public Matrix3DByte toMatrix3DByte()
    {
        var result = new Matrix3DByte(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (byte) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DShort.
    /// Значения за пределами short циклически переполняются.
    /// @return Новая матрица типа short.
    public Matrix3DShort toMatrix3DShort()
    {
        var result = new Matrix3DShort(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (short) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DInt.
    /// Значения за пределами int циклически переполняются.
    /// @return Новая матрица типа int.
    public Matrix3DInt toMatrix3DInt()
    {
        var result = new Matrix3DInt(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (int) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DFloat.
    /// Использует координаты для совместимости с порядком хранения X, Y, Z.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица типа float.
    public Matrix3DFloat toMatrix3DFloat()
    {
        var height = height();
        var result = new Matrix3DFloat(_width, height, _depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(x, y, z, (float) _cells[index++]);
                }
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DDouble.
    /// Использует координаты для совместимости с порядком хранения X, Y, Z.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица типа double.
    public Matrix3DDouble toMatrix3DDouble()
    {
        var height = height();
        var result = new Matrix3DDouble(_width, height, _depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result.setUnchecked(x, y, z, (double) _cells[index++]);
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу из знаковых компонентов byte.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix3DLong fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых компонентов byte.
    /// @param source Исходная матрица.
    /// @return Матрица со значениями от 0 до 255.
    public static Matrix3DLong fromMatrix3DByteUnsigned(Matrix3DByte source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i) & 0xFFL;
        }

        return result;
    }

    /// Создаёт матрицу из знаковых компонентов short.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix3DLong fromMatrix3DShort(Matrix3DShort source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых компонентов short.
    /// @param source Исходная матрица.
    /// @return Матрица со значениями от 0 до 65535.
    public static Matrix3DLong fromMatrix3DShortUnsigned(Matrix3DShort source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i) & 0xFFFFL;
        }

        return result;
    }

    /// Создаёт матрицу из знаковых компонентов int.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix3DLong fromMatrix3DInt(Matrix3DInt source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых компонентов int.
    /// @param source Исходная матрица.
    /// @return Матрица со значениями от 0 до 4294967295.
    public static Matrix3DLong fromMatrix3DIntUnsigned(Matrix3DInt source)
    {
        var result = new Matrix3DLong(
                source.width(), source.height(), source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Integer.toUnsignedLong(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из компонентов float.
    /// Дробная часть отбрасывается согласно правилам преобразования Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix3DLong fromMatrix3DFloat(Matrix3DFloat source)
    {
        var width = source.width();
        var height = source.height();
        var depth = source.depth();

        var result = new Matrix3DLong(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    result._cells[index++] = (long) source.getUnchecked(x, y, z);
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу из компонентов double.
    /// Дробная часть отбрасывается согласно правилам преобразования Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix3DLong fromMatrix3DDouble(Matrix3DDouble source)
    {
        var width = source.width();
        var height = source.height();
        var depth = source.depth();

        var result = new Matrix3DLong(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    result._cells[index++] = (long) source.getUnchecked(x, y, z);
                }
            }
        }

        return result;
    }

    /// Возвращает независимую копию внутреннего массива.
    /// @return Массив элементов в порядке X, Z, Y.
    public long[] toArray()
    {
        return _cells.clone();
    }

    /// Преобразует элементы в массив double.
    /// @return Массив вещественных значений.
    public double[] toDoubleArray()
    {
        var result = new double[_cells.length];

        for (var i = 0; i < _cells.length; i++)
        {
            result[i] = _cells[i];
        }

        return result;
    }

    /// Преобразует беззнаковые элементы в массив double.
    /// При преобразовании возможна потеря точности.
    /// @return Массив беззнаковых вещественных значений.
    public double[] toUnsignedDoubleArray()
    {
        var result = new double[_cells.length];

        for (var i = 0; i < _cells.length; i++)
        {
            result[i] = unsignedToDouble(_cells[i]);
        }

        return result;
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyTo(long[] destination, int offset)
    {
        checkArrayRange(destination.length, offset, _cells.length);

        System.arraycopy(
                _cells, 0,
                destination, offset,
                _cells.length
        );
    }

    /// Копирует содержимое массива в матрицу.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс чтения.
    public void copyFrom(long[] source, int offset)
    {
        checkArrayRange(source.length, offset, _cells.length);

        System.arraycopy(
                source, offset,
                _cells, 0,
                _cells.length
        );
    }

    /// Преобразует матрицу в трёхмерный массив.
    /// @return Массив с индексами [y][z][x].
    public long[][][] toArray3D()
    {
        var height = height();
        var result = new long[height][_depth][_width];
        var offset = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                System.arraycopy(
                        _cells, offset,
                        result[y][z], 0,
                        _width
                );

                offset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу из прямоугольного трёхмерного массива.
    /// @param values Исходный массив с индексами [y][z][x].
    /// @return Новая матрица.
    public static Matrix3DLong fromArray(long[][][] values)
    {
        if (values.length == 0
                || values[0] == null
                || values[0].length == 0
                || values[0][0] == null
                || values[0][0].length == 0)
        {
            throw new IllegalArgumentException("Array must not be empty.");
        }

        var height = values.length;
        var depth = values[0].length;
        var width = values[0][0].length;

        var result = new Matrix3DLong(width, height, depth);
        var offset = 0;

        for (var y = 0; y < height; y++)
        {
            var layer = values[y];

            if (layer == null || layer.length != depth)
            {
                throw new IllegalArgumentException("Array must be rectangular.");
            }

            for (var z = 0; z < depth; z++)
            {
                var row = layer[z];

                if (row == null || row.length != width)
                {
                    throw new IllegalArgumentException("Array must be rectangular.");
                }

                System.arraycopy(
                        row, 0,
                        result._cells, offset,
                        width
                );

                offset += width;
            }
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если координаты находятся внутри матрицы.
    public boolean contains(int x, int y, int z)
    {
        return (x | y | z) >= 0
                && x < _width
                && z < _depth
                && (long) y * layerSize() < _cells.length;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Проверяемая позиция.
    /// @return true, если позиция находится внутри матрицы.
    public boolean contains(Vector3Int position)
    {
        return contains(position.x(), position.y(), position.z());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Проверяемый индекс.
    /// @return true, если индекс находится внутри массива.
    public boolean contains(int index)
    {
        return index >= 0 && index < _cells.length;
    }

    /// Проверяет полное вхождение прямоугольной области в матрицу.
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
        return (x | y | z | width | height | depth) >= 0
                && x <= _width - width
                && y <= height() - height
                && z <= _depth - depth;
    }

    /// Проверяет полное вхождение области по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(Vector3Int position, Vector3Int size)
    {
        return containsRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z()
        );
    }

    /// Проверяет принадлежность элемента внешней поверхности.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если элемент находится на границе.
    public boolean isBorder(int x, int y, int z)
    {
        return contains(x, y, z)
                && (x == 0 || x == _width - 1
                || y == 0 || y == height() - 1
                || z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность элемента ребру матрицы.
    /// Угловые элементы также считаются частью рёбер.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если элемент находится на ребре.
    public boolean isEdge(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            return false;
        }

        var edgeX = x == 0 || x == _width - 1;
        var edgeY = y == 0 || y == height() - 1;
        var edgeZ = z == 0 || z == _depth - 1;

        return (edgeX && edgeY)
                || (edgeX && edgeZ)
                || (edgeY && edgeZ);
    }

    /// Проверяет принадлежность элемента углу матрицы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если элемент находится в углу.
    public boolean isCorner(int x, int y, int z)
    {
        return contains(x, y, z)
                && (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1)
                && (z == 0 || z == _depth - 1);
    }

    /// Проверяет равенство размеров по всем трём осям.
    /// @return true, если матрица имеет кубическую форму.
    public boolean isCube()
    {
        return _width == _depth && _width == height();
    }

    /// Проверяет равенство размеров двух матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DLong other)
    {
        return other != null
                && _width == other._width
                && _depth == other._depth
                && _cells.length == other._cells.length;
    }

    /// Проверяет, заполнена ли матрица нулями.
    /// @return true, если все элементы равны нулю.
    public boolean isZero()
    {
        return isFilled(0L);
    }

    /// Проверяет равенство всех элементов указанному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все элементы равны value.
    public boolean isFilled(long value)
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

    /// Проверяет наличие ненулевых элементов только на главной диагонали.
    /// @return true, если все внедиагональные элементы равны нулю.
    public boolean isDiagonal()
    {
        var height = height();
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    var value = _cells[index++];

                    if (value != 0 && (x != y || y != z))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси X.
    /// @return true, если противоположные элементы равны.
    public boolean isSymmetricX()
    {
        var half = _width / 2;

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

    /// Проверяет зеркальную симметрию вдоль оси Y.
    /// @return true, если противоположные слои равны.
    public boolean isSymmetricY()
    {
        var height = height();
        var layerSize = layerSize();

        for (var y = 0; y < height / 2; y++)
        {
            var first = y * layerSize;
            var second = (height - 1 - y) * layerSize;

            if (!Arrays.equals(
                    _cells, first, first + layerSize,
                    _cells, second, second + layerSize))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси Z.
    /// @return true, если противоположные ряды равны.
    public boolean isSymmetricZ()
    {
        var height = height();
        var layerSize = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * layerSize;

            for (var z = 0; z < _depth / 2; z++)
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

    /// Копирует область без повторной проверки границ.
    /// @param source Исходная матрица.
    /// @param sourceX Координата X источника.
    /// @param sourceY Координата Y источника.
    /// @param sourceZ Координата Z источника.
    /// @param targetX Координата X назначения.
    /// @param targetY Координата Y назначения.
    /// @param targetZ Координата Z назначения.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    private void copyRegionUnchecked(
            Matrix3DLong source,
            int sourceX, int sourceY, int sourceZ,
            int targetX, int targetY, int targetZ,
            int width, int height, int depth)
    {
        var sourceOffset = source.indexUnchecked(
                sourceX, sourceY, sourceZ
        );

        var targetOffset = indexUnchecked(
                targetX, targetY, targetZ
        );

        if (source == this && sourceOffset == targetOffset)
        {
            return;
        }

        var fullWidth = width == _width && width == source._width;

        if (fullWidth && depth == _depth && depth == source._depth)
        {
            System.arraycopy(
                    source._cells, sourceOffset,
                    _cells, targetOffset,
                    width * depth * height
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;
        var sourceLayerSize = source.layerSize();
        var targetLayerSize = layerSize();

        if (fullWidth)
        {
            var count = width * depth;

            for (var i = 0; i < height; i++)
            {
                var y = reverse ? height - 1 - i : i;

                System.arraycopy(
                        source._cells,
                        sourceOffset + y * sourceLayerSize,
                        _cells,
                        targetOffset + y * targetLayerSize,
                        count
                );
            }

            return;
        }

        for (var i = 0; i < height; i++)
        {
            var y = reverse ? height - 1 - i : i;
            var sourceLayer = sourceOffset + y * sourceLayerSize;
            var targetLayer = targetOffset + y * targetLayerSize;

            for (var j = 0; j < depth; j++)
            {
                var z = reverse ? depth - 1 - j : j;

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

    /// Меняет местами два неперекрывающихся диапазона.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество элементов.
    private void swapRanges(int first, int second, int count)
    {
        for (var i = 0; i < count; i++)
        {
            var value = _cells[first + i];

            _cells[first + i] = _cells[second + i];
            _cells[second + i] = value;
        }
    }

    /// Обращает порядок элементов указанного диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    private void reverseRange(int start, int end)
    {
        end--;

        while (start < end)
        {
            var value = _cells[start];

            _cells[start++] = _cells[end];
            _cells[end--] = value;
        }
    }

    /// Вычисляет индексы ближайших соседей для масштабирования.
    /// @param sourceSize Исходный размер оси.
    /// @param targetSize Новый размер оси.
    /// @return Массив индексов исходных элементов.
    private static int[] samplingIndices(int sourceSize, int targetSize)
    {
        var result = new int[targetSize];

        if (targetSize == 1)
        {
            result[0] = (sourceSize - 1) / 2;
            return result;
        }

        var denominator = targetSize - 1L;
        var sourceMax = sourceSize - 1L;

        for (var i = 0; i < targetSize; i++)
        {
            result[i] = (int) (
                    (i * sourceMax + denominator / 2) / denominator
            );
        }

        return result;
    }

    /// Преобразует беззнаковое 64-битное значение в double.
    /// @param value Беззнаковое битовое представление.
    /// @return Приближённое вещественное значение.
    private static double unsignedToDouble(long value)
    {
        if (value >= 0)
        {
            return value;
        }

        return (double) ((value >>> 1) | (value & 1L)) * 2.0;
    }

    /// Преобразует знаковое 128-битное число в double.
    /// @param high Старшие 64 бита.
    /// @param low Младшие 64 бита.
    /// @return Приближённое вещественное значение.
    private static double signed128ToDouble(long high, long low)
    {
        if (high >= 0)
        {
            return Math.fma(
                    (double) high,
                    0x1.0p64,
                    unsignedToDouble(low)
            );
        }

        var magnitudeLow = -low;
        var magnitudeHigh = ~high;

        if (magnitudeLow == 0)
        {
            magnitudeHigh++;
        }

        return -Math.fma(
                (double) magnitudeHigh,
                0x1.0p64,
                unsignedToDouble(magnitudeLow)
        );
    }

    /// Вычисляет разность long без целочисленного переполнения.
    /// Сохраняет малые разности между большими значениями.
    /// @param first Первое значение.
    /// @param second Второе значение.
    /// @return Разность в формате double.
    private static double differenceDouble(long first, long second)
    {
        var difference = first - second;

        if (((first ^ second) & (first ^ difference)) < 0)
        {
            return first < 0
                    ? -unsignedToDouble(second - first)
                    : unsignedToDouble(difference);
        }

        return difference;
    }

    /// Вычисляет количество элементов с проверкой переполнения.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param depth Глубина матрицы.
    /// @return Количество элементов.
    private static int calculateLength(int width, int height, int depth)
    {
        if (width <= 0 || height <= 0 || depth <= 0)
        {
            throw new IllegalArgumentException(
                    "Matrix dimensions must be positive."
            );
        }

        return Math.multiplyExact(
                Math.multiplyExact(width, depth),
                height
        );
    }

    /// Проверяет допустимость координат.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    private void checkBounds(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            throw new IndexOutOfBoundsException(
                    "Position outside matrix: " + x + ", " + y + ", " + z
            );
        }
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Проверяемый индекс.
    private void checkIndex(int index)
    {
        if (!contains(index))
        {
            throw new IndexOutOfBoundsException("Invalid index: " + index);
        }
    }

    /// Проверяет допустимость координаты X.
    /// @param x Координата X.
    private void checkX(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid X: " + x);
        }
    }

    /// Проверяет допустимость координаты Y.
    /// @param y Координата Y.
    private void checkY(int y)
    {
        if (y < 0 || (long) y * layerSize() >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid Y: " + y);
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата Z.
    private void checkZ(int z)
    {
        if (z < 0 || z >= _depth)
        {
            throw new IndexOutOfBoundsException("Invalid Z: " + z);
        }
    }

    /// Проверяет полное вхождение области в матрицу.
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
            throw new IndexOutOfBoundsException("Region outside matrix.");
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    private void checkSize(Matrix3DLong other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch.");
        }
    }

    /// Проверяет допустимость индекса бита.
    /// @param bit Индекс бита от 0 до 63.
    private static void checkBit(int bit)
    {
        if ((bit & ~63) != 0)
        {
            throw new IllegalArgumentException("Bit must be between 0 and 63.");
        }
    }

    /// Проверяет совпадение длины массива с ожидаемой.
    /// @param length Фактическая длина.
    /// @param expected Ожидаемая длина.
    private static void checkArrayLength(int length, int expected)
    {
        if (length != expected)
        {
            throw new IllegalArgumentException("Invalid array length.");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param length Длина массива.
    /// @param offset Начальный индекс.
    /// @param count Количество элементов.
    private static void checkArrayRange(int length, int offset, int count)
    {
        if ((offset | count) < 0 || offset > length - count)
        {
            throw new IndexOutOfBoundsException("Invalid array range.");
        }
    }

    /// Сравнивает размеры и содержимое матриц.
    /// @param object Сравниваемый объект.
    /// @return true, если матрицы равны.
    @Override
    public boolean equals(Object object)
    {
        if (this == object)
        {
            return true;
        }

        return object instanceof Matrix3DLong other
                && sameSize(other)
                && Arrays.equals(_cells, other._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении элементов.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        var result = _width;

        result = 31 * result + _depth;
        result = 31 * result + Arrays.hashCode(_cells);

        return result;
    }

    /// Возвращает строковое представление размеров матрицы.
    /// @return Строковое описание матрицы.
    @Override
    public String toString()
    {
        return "Matrix3DLong[" + _width
                + "x" + height()
                + "x" + _depth + "]";
    }
}
