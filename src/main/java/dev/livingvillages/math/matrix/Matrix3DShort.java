package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;
import java.util.Arrays;

/// Изменяемая трёхмерная матрица на основе одномерного массива short.
/// Ячейки располагаются последовательно вдоль осей X, Z и Y.
/// Высота вычисляется по длине массива, ширине и глубине матрицы.
/// Поддерживает знаковые и беззнаковые значения, арифметические,
/// побитовые и геометрические операции, работу с линиями,
/// плоскостями и объёмными областями.
/// Арифметические операции допускают циклическое переполнение short.
public final class Matrix3DShort
{
    private final int _width;
    private final int _depth;
    private final short[] _cells;

    /// Создаёт трёхмерную матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    public Matrix3DShort(int width, int height, int depth)
    {
        _width = width;
        _depth = depth;
        _cells = new short[calculateLength(width, height, depth)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param value Начальное значение ячеек.
    public Matrix3DShort(int width, int height, int depth, short value)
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
    /// @param cells Исходный массив значений в порядке X, Z, Y.
    public Matrix3DShort(int width, int height, int depth, short[] cells)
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
    public Matrix3DShort(Matrix3DShort other)
    {
        _width = other._width;
        _depth = other._depth;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix3DShort(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix3DShort(Vector3Int size, short value)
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
    /// @return Площадь горизонтального слоя.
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
    public short get(int x, int y, int z)
    {
        return _cells[index(x, y, z)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public short get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение ячейки.
    public short get(int index)
    {
        return _cells[index];
    }

    /// Возвращает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public short getUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)];
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(int x, int y, int z)
    {
        return get(x, y, z) & 0xFFFF;
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(Vector3Int position)
    {
        return getUnsigned(position.x(), position.y(), position.z());
    }

    /// Возвращает беззнаковое значение по индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(int index)
    {
        return _cells[index] & 0xFFFF;
    }

    /// Возвращает беззнаковое значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение от 0 до 65535.
    public int getUnsignedUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)] & 0xFFFF;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public short getOrDefault(int x, int y, int z, short defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public short getOrDefault(Vector3Int position, short defaultValue)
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
    /// @param value Новое значение ячейки.
    public void set(int x, int y, int z, short value)
    {
        _cells[index(x, y, z)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector3Int position, short value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    public void set(int index, short value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, int z, short value)
    {
        _cells[indexUnchecked(x, y, z)] = value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Значение от 0 до 65535.
    public void setUnsigned(int x, int y, int z, int value)
    {
        checkUnsigned(value);

        set(x, y, z, (short)value);
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Значение от 0 до 65535.
    public void setUnsigned(Vector3Int position, int value)
    {
        setUnsigned(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает беззнаковое значение по индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Значение от 0 до 65535.
    public void setUnsigned(int index, int value)
    {
        checkUnsigned(value);

        _cells[index] = (short)value;
    }

    /// Устанавливает значение без проверки координат и диапазона.
    /// Сохраняет младшие 16 бит значения.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    public void setUnsignedUnchecked(int x, int y, int z, int value)
    {
        _cells[indexUnchecked(x, y, z)] = (short)value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, short value)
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
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(Vector3Int position, short value)
    {
        return trySet(position.x(), position.y(), position.z(), value);
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public short getAndSet(int index, short value)
    {
        var previous = _cells[index];

        _cells[index] = value;

        return previous;
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public short getAndSet(int x, int y, int z, short value)
    {
        return getAndSet(index(x, y, z), value);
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
    /// @param x1 Координата X первой ячейки.
    /// @param y1 Координата Y первой ячейки.
    /// @param z1 Координата Z первой ячейки.
    /// @param x2 Координата X второй ячейки.
    /// @param y2 Координата Y второй ячейки.
    /// @param z2 Координата Z второй ячейки.
    public void swap(
            int x1, int y1, int z1,
            int x2, int y2, int z2)
    {
        swap(index(x1, y1, z1), index(x2, y2, z2));
    }

    /// Заполняет матрицу заданным значением.
    /// @param value Значение заполнения.
    public void fill(short value)
    {
        Arrays.fill(_cells, value);
    }

    /// Заполняет матрицу беззнаковым значением.
    /// @param value Значение от 0 до 65535.
    public void fillUnsigned(int value)
    {
        checkUnsigned(value);

        Arrays.fill(_cells, (short)value);
    }

    /// Обнуляет все ячейки матрицы.
    public void clear()
    {
        Arrays.fill(_cells, (short)0);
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
    public void fillLineX(int y, int z, short value)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        Arrays.fill(_cells, start, start + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, short value)
    {
        checkX(x);
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var offset = z * _width + x;

        for (var y = 0; y < height; y++)
        {
            _cells[y * layerSize + offset] = value;
        }
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, short value)
    {
        checkX(x);
        checkY(y);

        var offset = y * layerSize() + x;

        for (var z = 0; z < _depth; z++)
        {
            _cells[offset + z * _width] = value;
        }
    }

    /// Заполняет плоскость XY заданным значением.
    /// @param z Координата плоскости по оси Z.
    /// @param value Значение заполнения.
    public void fillPlaneXY(int z, short value)
    {
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            var start = y * layerSize + offset;

            Arrays.fill(_cells, start, start + _width, value);
        }
    }

    /// Заполняет горизонтальную плоскость XZ.
    /// @param y Координата плоскости по оси Y.
    /// @param value Значение заполнения.
    public void fillPlaneXZ(int y, short value)
    {
        checkY(y);

        var layerSize = layerSize();
        var start = y * layerSize;

        Arrays.fill(_cells, start, start + layerSize, value);
    }

    /// Заполняет плоскость YZ заданным значением.
    /// @param x Координата плоскости по оси X.
    /// @param value Значение заполнения.
    public void fillPlaneYZ(int x, short value)
    {
        checkX(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную пространственную область.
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
            short value)
    {
        checkRegion(x, y, z, width, height, depth);

        var layerSize = layerSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && depth == _depth)
        {
            Arrays.fill(
                    _cells,
                    offset,
                    offset + layerSize * height,
                    value
            );

            return;
        }

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * layerSize;

                Arrays.fill(_cells, start, start + count, value);
            }

            return;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layerOffset = offset + dy * layerSize;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layerOffset + dz * _width;

                Arrays.fill(_cells, start, start + width, value);
            }
        }
    }

    /// Обнуляет прямоугольную пространственную область.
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
        fillRegion(x, y, z, width, height, depth, (short)0);
    }

    /// Заменяет все вхождения заданного значения.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество ячеек с исходным значением.
    public int replace(short oldValue, short newValue)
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
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public short[] getLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var offset = indexUnchecked(0, y, z);

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает копию линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public short[] getLineY(int x, int z)
    {
        checkX(x);
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var result = new short[height];
        var offset = z * _width + x;

        for (var y = 0; y < height; y++)
        {
            result[y] = _cells[y * layerSize + offset];
        }

        return result;
    }

    /// Возвращает копию линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Массив значений линии.
    public short[] getLineZ(int x, int y)
    {
        checkX(x);
        checkY(y);

        var result = new short[_depth];
        var offset = y * layerSize() + x;

        for (var z = 0; z < _depth; z++)
        {
            result[z] = _cells[offset + z * _width];
        }

        return result;
    }

    /// Заменяет значения линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineX(int y, int z, short[] values)
    {
        checkY(y);
        checkZ(z);

        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        System.arraycopy(
                values,
                0,
                _cells,
                indexUnchecked(0, y, z),
                _width
        );
    }

    /// Заменяет значения линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineY(int x, int z, short[] values)
    {
        checkX(x);
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;

        if (values.length != height)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var offset = z * _width + x;

        for (var y = 0; y < height; y++)
        {
            _cells[y * layerSize + offset] = values[y];
        }
    }

    /// Заменяет значения линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param values Новые значения линии.
    public void setLineZ(int x, int y, short[] values)
    {
        checkX(x);
        checkY(y);

        if (values.length != _depth)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var offset = y * layerSize() + x;

        for (var z = 0; z < _depth; z++)
        {
            _cells[offset + z * _width] = values[z];
        }
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineX(int y, int z, short[] destination, int offset)
    {
        checkY(y);
        checkZ(z);

        System.arraycopy(
                _cells,
                indexUnchecked(0, y, z),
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
    public void copyLineY(int x, int z, short[] destination, int offset)
    {
        checkX(x);
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;

        checkArrayRange(destination, offset, height);

        var sourceOffset = z * _width + x;

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[y * layerSize + sourceOffset];
        }
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineZ(int x, int y, short[] destination, int offset)
    {
        checkX(x);
        checkY(y);
        checkArrayRange(destination, offset, _depth);

        var sourceOffset = y * layerSize() + x;

        for (var z = 0; z < _depth; z++)
        {
            destination[offset + z] = _cells[sourceOffset + z * _width];
        }
    }

    /// Возвращает копию плоскости XY.
    /// Использует массив short вместо отдельного класса Matrix2DShort.
    /// @param z Координата плоскости по оси Z.
    /// @return Массив значений в порядке X, Y.
    public short[] getPlaneXY(int z)
    {
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var result = new short[_width * height];
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(
                    _cells,
                    y * layerSize + offset,
                    result,
                    y * _width,
                    _width
            );
        }

        return result;
    }

    /// Возвращает копию горизонтальной плоскости XZ.
    /// @param y Координата плоскости по оси Y.
    /// @return Массив значений в порядке X, Z.
    public short[] getPlaneXZ(int y)
    {
        checkY(y);

        var layerSize = layerSize();
        var offset = y * layerSize;

        return Arrays.copyOfRange(_cells, offset, offset + layerSize);
    }

    /// Возвращает копию плоскости YZ.
    /// @param x Координата плоскости по оси X.
    /// @return Массив значений в порядке Y, Z.
    public short[] getPlaneYZ(int x)
    {
        checkX(x);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var result = new short[height * _depth];

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * layerSize + x;

            for (var z = 0; z < _depth; z++)
            {
                result[z * height + y] =
                        _cells[sourceOffset + z * _width];
            }
        }

        return result;
    }

    /// Заменяет значения плоскости XY.
    /// @param z Координата плоскости по оси Z.
    /// @param values Исходный массив в порядке X, Y.
    public void setPlaneXY(int z, short[] values)
    {
        checkZ(z);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;

        if (values.length != _width * height)
        {
            throw new IllegalArgumentException("Invalid plane length");
        }

        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(
                    values,
                    y * _width,
                    _cells,
                    y * layerSize + offset,
                    _width
            );
        }
    }

    /// Заменяет значения горизонтальной плоскости XZ.
    /// @param y Координата плоскости по оси Y.
    /// @param values Исходный массив в порядке X, Z.
    public void setPlaneXZ(int y, short[] values)
    {
        checkY(y);

        var layerSize = layerSize();

        if (values.length != layerSize)
        {
            throw new IllegalArgumentException("Invalid plane length");
        }

        System.arraycopy(
                values,
                0,
                _cells,
                y * layerSize,
                layerSize
        );
    }

    /// Заменяет значения плоскости YZ.
    /// @param x Координата плоскости по оси X.
    /// @param values Исходный массив в порядке Y, Z.
    public void setPlaneYZ(int x, short[] values)
    {
        checkX(x);

        var layerSize = layerSize();
        var height = _cells.length / layerSize;

        if (values.length != height * _depth)
        {
            throw new IllegalArgumentException("Invalid plane length");
        }

        for (var y = 0; y < height; y++)
        {
            var targetOffset = y * layerSize + x;

            for (var z = 0; z < _depth; z++)
            {
                _cells[targetOffset + z * _width] =
                        values[z * height + y];
            }
        }
    }

    /// Обменивает значения двух плоскостей XY.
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

        var layerSize = layerSize();
        var firstOffset = first * _width;
        var secondOffset = second * _width;

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            swapRanges(
                    offset + firstOffset,
                    offset + secondOffset,
                    _width
            );
        }
    }

    /// Обменивает значения двух горизонтальных плоскостей XZ.
    /// @param first Координата Y первой плоскости.
    /// @param second Координата Y второй плоскости.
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

    /// Обменивает значения двух плоскостей YZ.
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
            var value = _cells[offset + first];

            _cells[offset + first] = _cells[offset + second];
            _cells[offset + second] = value;
        }
    }

    /// Прибавляет скаляр ко всем ячейкам.
    /// Переполнение short является циклическим.
    /// @param value Прибавляемое значение.
    public void add(int value)
    {
        if ((value & 0xFFFF) == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] + value);
        }
    }

    /// Покомпонентно складывает матрицы.
    /// Переполнение short является циклическим.
    /// @param other Прибавляемая матрица.
    public void add(Matrix3DShort other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] + cells[i]);
        }
    }

    /// Вычитает скаляр из всех ячеек.
    /// Переполнение short является циклическим.
    /// @param value Вычитаемое значение.
    public void subtract(int value)
    {
        add(-value);
    }

    /// Покомпонентно вычитает матрицу.
    /// Переполнение short является циклическим.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix3DShort other)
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
            _cells[i] = (short)(_cells[i] - cells[i]);
        }
    }

    /// Умножает все ячейки на скаляр.
    /// Переполнение short является циклическим.
    /// @param value Множитель.
    public void multiply(int value)
    {
        value &= 0xFFFF;

        if (value == 1)
        {
            return;
        }

        if (value == 0)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] * value);
        }
    }

    /// Покомпонентно умножает матрицы.
    /// Переполнение short является циклическим.
    /// @param other Матрица множителей.
    public void multiplyElements(Matrix3DShort other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] * cells[i]);
        }
    }

    /// Делит все знаковые значения на скаляр.
    /// Результаты округляются к нулю.
    /// Переполнение short является циклическим.
    /// @param value Делитель.
    /// @throws ArithmeticException Если делитель равен нулю.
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

        if (value < Short.MIN_VALUE || value > Short.MAX_VALUE + 1)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] / value);
        }
    }

    /// Делит все беззнаковые значения на скаляр.
    /// @param value Положительный делитель.
    /// @throws IllegalArgumentException Если делитель неположительный.
    public void divideUnsigned(int value)
    {
        if (value <= 0)
        {
            throw new IllegalArgumentException("Invalid divisor");
        }

        if (value == 1)
        {
            return;
        }

        if (value > 0xFFFF)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)((_cells[i] & 0xFFFF) / value);
        }
    }

    /// Инвертирует знаки всех ячеек.
    /// Минимальное значение short циклически переполняется.
    public void negate()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)-_cells[i];
        }
    }

    /// Ограничивает знаковые значения заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    public void clamp(short min, short max)
    {
        if (min > max)
        {
            throw new IllegalArgumentException("Invalid clamp range");
        }

        if (min == max)
        {
            fill(min);

            return;
        }

        if (min == Short.MIN_VALUE && max == Short.MAX_VALUE)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            _cells[i] = value < min ? min : value > max ? max : value;
        }
    }

    /// Ограничивает беззнаковые значения заданным диапазоном.
    /// @param min Минимальное значение от 0 до 65535.
    /// @param max Максимальное значение от 0 до 65535.
    public void clampUnsigned(int min, int max)
    {
        checkUnsigned(min);
        checkUnsigned(max);

        if (min > max)
        {
            throw new IllegalArgumentException("Invalid clamp range");
        }

        if (min == max)
        {
            fill((short)min);

            return;
        }

        if (min == 0 && max == 0xFFFF)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i] & 0xFFFF;

            _cells[i] = (short)(value < min ? min : value > max ? max : value);
        }
    }

    /// Применяет побитовое AND ко всем ячейкам.
    /// @param mask Битовая маска.
    public void and(short mask)
    {
        if (mask == (short)0xFFFF)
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

    /// Выполняет покомпонентное побитовое AND.
    /// @param other Матрица битовых масок.
    public void and(Matrix3DShort other)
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

    /// Применяет побитовое OR ко всем ячейкам.
    /// @param mask Битовая маска.
    public void or(short mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == (short)0xFFFF)
        {
            fill(mask);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= mask;
        }
    }

    /// Выполняет покомпонентное побитовое OR.
    /// @param other Матрица битовых масок.
    public void or(Matrix3DShort other)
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

    /// Применяет побитовое XOR ко всем ячейкам.
    /// @param mask Битовая маска.
    public void xor(short mask)
    {
        if (mask == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= mask;
        }
    }

    /// Выполняет покомпонентное побитовое XOR.
    /// @param other Матрица битовых масок.
    public void xor(Matrix3DShort other)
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
            _cells[i] = (short)~_cells[i];
        }
    }

    /// Возвращает минимальное знаковое значение.
    /// @return Минимальное значение матрицы.
    public short min()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value < result)
            {
                result = value;
            }
        }

        return result;
    }

    /// Возвращает максимальное знаковое значение.
    /// @return Максимальное значение матрицы.
    public short max()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value > result)
            {
                result = value;
            }
        }

        return result;
    }

    /// Возвращает минимальное беззнаковое значение.
    /// @return Минимальное значение от 0 до 65535.
    public int minUnsigned()
    {
        var result = _cells[0] & 0xFFFF;

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i] & 0xFFFF;

            if (value < result)
            {
                result = value;
            }
        }

        return result;
    }

    /// Возвращает максимальное беззнаковое значение.
    /// @return Максимальное значение от 0 до 65535.
    public int maxUnsigned()
    {
        var result = _cells[0] & 0xFFFF;

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i] & 0xFFFF;

            if (value > result)
            {
                result = value;
            }
        }

        return result;
    }

    /// Вычисляет сумму знаковых значений.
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

    /// Вычисляет сумму беззнаковых значений.
    /// @return Сумма всех ячеек.
    public long sumUnsigned()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += value & 0xFFFF;
        }

        return result;
    }

    /// Вычисляет среднее знаковое значение.
    /// @return Среднее арифметическое ячеек.
    public double average()
    {
        return (double)sum() / _cells.length;
    }

    /// Вычисляет среднее беззнаковое значение.
    /// @return Среднее арифметическое ячеек.
    public double averageUnsigned()
    {
        return (double)sumUnsigned() / _cells.length;
    }

    /// Подсчитывает ячейки с заданным значением.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(short value)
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
        return _cells.length - count((short)0);
    }

    /// Вычисляет частоту каждого беззнакового значения.
    /// Выделяет массив из 65536 элементов int.
    /// @return Массив счётчиков значений от 0 до 65535.
    public int[] histogram()
    {
        var result = new int[1 << Short.SIZE];

        for (var value : _cells)
        {
            result[value & 0xFFFF]++;
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(short value)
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
    /// @return Линейный индекс или -1.
    public int lastIndexOf(short value)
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
    public Vector3Int find(short value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(short value)
    {
        return indexOf(value) >= 0;
    }

    /// Инвертирует координаты ячеек по оси X.
    public void flipX()
    {
        var half = _width >> 1;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            var last = offset + _width - 1;

            for (var x = 0; x < half; x++)
            {
                var first = offset + x;
                var second = last - x;
                var value = _cells[first];

                _cells[first] = _cells[second];
                _cells[second] = value;
            }
        }
    }

    /// Инвертирует координаты ячеек по оси Y.
    public void flipY()
    {
        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            swapRanges(
                    y * layerSize,
                    (height - 1 - y) * layerSize,
                    layerSize
            );
        }
    }

    /// Инвертирует координаты ячеек по оси Z.
    public void flipZ()
    {
        var layerSize = layerSize();
        var half = _depth >> 1;

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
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

    /// Создаёт матрицу с переставленными осями X и Y.
    /// @return Новая матрица с координатами (y, x, z).
    public Matrix3DShort transposeXY()
    {
        var height = height();
        var result = new Matrix3DShort(height, _width, _depth);
        var target = result._cells;
        var sourceIndex = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[(x * _depth + z) * height + y] =
                            _cells[sourceIndex++];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями X и Z.
    /// @return Новая матрица с координатами (z, y, x).
    public Matrix3DShort transposeXZ()
    {
        var height = height();
        var layerSize = layerSize();
        var result = new Matrix3DShort(_depth, height, _width);
        var target = result._cells;

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            for (var z = 0; z < _depth; z++)
            {
                var row = offset + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + x * _depth + z] = _cells[row + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями Y и Z.
    /// @return Новая матрица с координатами (x, z, y).
    public Matrix3DShort transposeYZ()
    {
        var height = height();
        var result = new Matrix3DShort(_width, _depth, height);
        var target = result._cells;
        var sourceOffset = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                var targetOffset = (z * height + y) * _width;

                System.arraycopy(
                        _cells,
                        sourceOffset,
                        target,
                        targetOffset,
                        _width
                );

                sourceOffset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг X.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateX90()
    {
        var height = height();
        var result = new Matrix3DShort(_width, _depth, height);
        var target = result._cells;
        var sourceOffset = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                var targetOffset =
                        ((_depth - 1 - z) * height + y) * _width;

                System.arraycopy(
                        _cells,
                        sourceOffset,
                        target,
                        targetOffset,
                        _width
                );

                sourceOffset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг Y.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateY90()
    {
        var height = height();
        var layerSize = layerSize();
        var result = new Matrix3DShort(_depth, height, _width);
        var target = result._cells;

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            for (var z = 0; z < _depth; z++)
            {
                var sourceOffset = offset + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + (_width - 1 - x) * _depth + z] =
                            _cells[sourceOffset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг Z.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateZ90()
    {
        var height = height();
        var result = new Matrix3DShort(height, _width, _depth);
        var target = result._cells;
        var sourceIndex = 0;

        for (var y = 0; y < height; y++)
        {
            var targetX = height - 1 - y;

            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[(x * _depth + z) * height + targetX] =
                            _cells[sourceIndex++];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг X.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateX270()
    {
        var height = height();
        var result = new Matrix3DShort(_width, _depth, height);
        var target = result._cells;
        var sourceOffset = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                var targetOffset =
                        (z * height + height - 1 - y) * _width;

                System.arraycopy(
                        _cells,
                        sourceOffset,
                        target,
                        targetOffset,
                        _width
                );

                sourceOffset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг Y.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateY270()
    {
        var height = height();
        var layerSize = layerSize();
        var result = new Matrix3DShort(_depth, height, _width);
        var target = result._cells;

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            for (var z = 0; z < _depth; z++)
            {
                var sourceOffset = offset + z * _width;
                var targetX = _depth - 1 - z;

                for (var x = 0; x < _width; x++)
                {
                    target[offset + x * _depth + targetX] =
                            _cells[sourceOffset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг Z.
    /// @return Повёрнутая матрица.
    public Matrix3DShort rotateZ270()
    {
        var height = height();
        var result = new Matrix3DShort(height, _width, _depth);
        var target = result._cells;
        var sourceIndex = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = 0; x < _width; x++)
                {
                    target[((_width - 1 - x) * _depth + z) * height + y] =
                            _cells[sourceIndex++];
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов вокруг X.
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

    /// Поворачивает матрицу на 180 градусов вокруг Y.
    public void rotateY180()
    {
        var layerSize = layerSize();

        for (var offset = 0; offset < _cells.length; offset += layerSize)
        {
            reverseRange(offset, layerSize);
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг Z.
    public void rotateZ180()
    {
        var layerSize = layerSize();
        var height = _cells.length / layerSize;
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            var firstLayer = y * layerSize;
            var secondLayer = (height - 1 - y) * layerSize;

            for (var z = 0; z < _depth; z++)
            {
                var firstRow = firstLayer + z * _width;
                var secondRow = secondLayer + z * _width + _width - 1;

                for (var x = 0; x < _width; x++)
                {
                    var first = firstRow + x;
                    var second = secondRow - x;
                    var value = _cells[first];

                    _cells[first] = _cells[second];
                    _cells[second] = value;
                }
            }
        }

        if ((height & 1) != 0)
        {
            var layerOffset = half * layerSize;

            for (var z = 0; z < _depth; z++)
            {
                reverseRange(layerOffset + z * _width, _width);
            }
        }
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix3DShort copy()
    {
        return new Matrix3DShort(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix3DShort other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(other._cells, 0, _cells, 0, _cells.length);
        }
    }

    /// Создаёт копию прямоугольной пространственной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Матрица выбранной области.
    public Matrix3DShort subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DShort(width, height, depth);

        result.copyRegionUnchecked(
                this,
                x, y, z,
                0, 0, 0,
                width, height, depth
        );

        return result;
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Целевая координата X.
    /// @param y Целевая координата Y.
    /// @param z Целевая координата Z.
    public void paste(Matrix3DShort source, int x, int y, int z)
    {
        copyRegion(
                source,
                0, 0, 0,
                x, y, z,
                source._width,
                source.height(),
                source._depth
        );
    }

    /// Копирует прямоугольную область между матрицами.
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
            Matrix3DShort source,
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

    /// Копирует пространственную область без проверки границ.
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
            Matrix3DShort source,
            int sourceX, int sourceY, int sourceZ,
            int targetX, int targetY, int targetZ,
            int width, int height, int depth)
    {
        var sourceLayerSize = source.layerSize();
        var targetLayerSize = layerSize();

        var sourceOffset = source.indexUnchecked(sourceX, sourceY, sourceZ);
        var targetOffset = indexUnchecked(targetX, targetY, targetZ);

        if (source == this && sourceOffset == targetOffset)
        {
            return;
        }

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
        var rows = fullWidth ? 1 : depth;
        var count = fullWidth ? width * depth : width;

        if (reverse)
        {
            for (var y = height - 1; y >= 0; y--)
            {
                var sourceLayer = sourceOffset + y * sourceLayerSize;
                var targetLayer = targetOffset + y * targetLayerSize;

                for (var z = rows - 1; z >= 0; z--)
                {
                    System.arraycopy(
                            source._cells,
                            sourceLayer + z * source._width,
                            _cells,
                            targetLayer + z * _width,
                            count
                    );
                }
            }

            return;
        }

        for (var y = 0; y < height; y++)
        {
            var sourceLayer = sourceOffset + y * sourceLayerSize;
            var targetLayer = targetOffset + y * targetLayerSize;

            for (var z = 0; z < rows; z++)
            {
                System.arraycopy(
                        source._cells,
                        sourceLayer + z * source._width,
                        _cells,
                        targetLayer + z * _width,
                        count
                );
            }
        }
    }

    /// Создаёт матрицу нового размера.
    /// Сохраняет пересекающуюся область исходной матрицы.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Матрица нового размера.
    public Matrix3DShort resize(int width, int height, int depth)
    {
        return resize(width, height, depth, (short)0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix3DShort resize(
            int width,
            int height,
            int depth,
            short defaultValue)
    {
        var result = new Matrix3DShort(width, height, depth, defaultValue);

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

    /// Преобразует матрицу в Matrix3DByte.
    /// Значения за пределами byte циклически переполняются.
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

    /// Создаёт матрицу из Matrix3DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами short.
    public static Matrix3DShort fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DShort(
                source.width(),
                source.height(),
                source.depth()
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
    public static Matrix3DShort fromMatrix3DByteUnsigned(Matrix3DByte source)
    {
        var result = new Matrix3DShort(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (short)source.getUnsigned(i);
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Z, Y.
    public short[] toArray()
    {
        return _cells.clone();
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(short[] destination, int offset)
    {
        System.arraycopy(_cells, 0, destination, offset, _cells.length);
    }

    /// Заменяет содержимое матрицы значениями массива.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(short[] source, int offset)
    {
        System.arraycopy(source, offset, _cells, 0, _cells.length);
    }

    /// Создаёт трёхмерный массив в формате [y][z][x].
    /// @return Независимый трёхмерный массив.
    public short[][][] toArray3D()
    {
        var height = height();
        var result = new short[height][_depth][_width];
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
    public static Matrix3DShort fromArray(short[][][] values)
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

        var result = new Matrix3DShort(width, height, depth);
        var offset = 0;

        for (var y = 0; y < height; y++)
        {
            if (values[y].length != depth)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            for (var z = 0; z < depth; z++)
            {
                var row = values[y][z];

                if (row.length != width)
                {
                    throw new IllegalArgumentException("Non-rectangular array");
                }

                System.arraycopy(row, 0, result._cells, offset, width);

                offset += width;
            }
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если координаты допустимы.
    public boolean contains(int x, int y, int z)
    {
        return x >= 0
                && x < _width
                && z >= 0
                && z < _depth
                && y >= 0
                && y < height();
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

    /// Проверяет принадлежность пространственной области матрице.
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
        return x >= 0
                && y >= 0
                && z >= 0
                && width > 0
                && height > 0
                && depth > 0
                && x <= _width - width
                && z <= _depth - depth
                && y <= height() - height;
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на границе.
    public boolean isBorder(int x, int y, int z)
    {
        var height = height();

        return x >= 0
                && x < _width
                && y >= 0
                && y < height
                && z >= 0
                && z < _depth
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1
                || z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// Угловые ячейки также считаются частью ребра.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на ребре.
    public boolean isEdge(int x, int y, int z)
    {
        var height = height();

        if (x < 0 || x >= _width
                || y < 0 || y >= height
                || z < 0 || z >= _depth)
        {
            return false;
        }

        var borderX = x == 0 || x == _width - 1;
        var borderY = y == 0 || y == height - 1;
        var borderZ = z == 0 || z == _depth - 1;

        return borderX && (borderY || borderZ)
                || borderY && borderZ;
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(int x, int y, int z)
    {
        return (x == 0 || x == _width - 1)
                && (z == 0 || z == _depth - 1)
                && (y == 0 || y == height() - 1);
    }

    /// Проверяет равенство всех размеров матрицы.
    /// @return true, если матрица имеет форму куба.
    public boolean isCube()
    {
        return _width == _depth && _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DShort other)
    {
        return _width == other._width
                && _depth == other._depth
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// @return true, если матрица нулевая.
    public boolean isZero()
    {
        return isFilled((short)0);
    }

    /// Проверяет равенство всех ячеек заданному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    public boolean isFilled(short value)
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
    /// @param length Количество ячеек диапазона.
    private void reverseRange(int offset, int length)
    {
        var half = length >> 1;
        var last = offset + length - 1;

        for (var i = 0; i < half; i++)
        {
            var first = offset + i;
            var second = last - i;
            var value = _cells[first];

            _cells[first] = _cells[second];
            _cells[second] = value;
        }
    }

    /// Вычисляет количество ячеек матрицы.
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
    /// @throws IndexOutOfBoundsException Если координаты недопустимы.
    private void checkBounds(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @throws IndexOutOfBoundsException Если индекс недопустим.
    private void checkIndex(int index)
    {
        if (!contains(index))
        {
            throw new IndexOutOfBoundsException("Invalid index");
        }
    }

    /// Проверяет допустимость координаты X.
    /// @param x Координата по оси X.
    /// @throws IndexOutOfBoundsException Если координата недопустима.
    private void checkX(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid X coordinate");
        }
    }

    /// Проверяет допустимость координаты Y.
    /// @param y Координата по оси Y.
    /// @throws IndexOutOfBoundsException Если координата недопустима.
    private void checkY(int y)
    {
        if (y < 0 || y >= height())
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата по оси Z.
    /// @throws IndexOutOfBoundsException Если координата недопустима.
    private void checkZ(int z)
    {
        if (z < 0 || z >= _depth)
        {
            throw new IndexOutOfBoundsException("Invalid Z coordinate");
        }
    }

    /// Проверяет допустимость пространственной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @throws IndexOutOfBoundsException Если область выходит за границы.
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
    /// @throws IllegalArgumentException Если размеры не совпадают.
    private void checkSize(Matrix3DShort other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость беззнакового значения.
    /// @param value Проверяемое значение.
    /// @throws IllegalArgumentException Если значение вне диапазона 0–65535.
    private static void checkUnsigned(int value)
    {
        if ((value & ~0xFFFF) != 0)
        {
            throw new IllegalArgumentException("Invalid unsigned short");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param array Проверяемый массив.
    /// @param offset Начальный индекс диапазона.
    /// @param length Длина диапазона.
    /// @throws IndexOutOfBoundsException Если диапазон недопустим.
    private static void checkArrayRange(short[] array, int offset, int length)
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
                || other instanceof Matrix3DShort matrix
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

        builder.append("Matrix3DShort[")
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
