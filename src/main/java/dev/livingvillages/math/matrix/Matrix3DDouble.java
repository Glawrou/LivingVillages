package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;
import java.util.Arrays;

/// Изменяемая трёхмерная матрица на основе одномерного массива double.
/// Поддерживает арифметические, статистические и геометрические
/// операции, нормализацию, трилинейную интерполяцию,
/// работу с линиями, плоскостями и объёмными областями.
/// Использует числа с плавающей точкой двойной точности.
@SuppressWarnings({"unused", "SuspiciousNameCombination", "SpellCheckingInspection"})
public final class Matrix3DDouble implements Matrix3D
{
    private final int _width;
    private final int _height;
    private final int _depth;
    private final double[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    public Matrix3DDouble(int width, int height, int depth)
    {
        _cells = new double[calculateLength(width, height, depth)];
        _width = width;
        _height = height;
        _depth = depth;
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param value Начальное значение ячеек.
    public Matrix3DDouble(int width, int height, int depth, double value)
    {
        this(width, height, depth);

        if (Double.doubleToRawLongBits(value) != 0L)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param cells Исходный массив значений.
    public Matrix3DDouble(int width, int height, int depth, double[] cells)
    {
        if (cells.length != calculateLength(width, height, depth))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _width = width;
        _height = height;
        _depth = depth;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix3DDouble(Matrix3DDouble other)
    {
        _width = other._width;
        _height = other._height;
        _depth = other._depth;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix3DDouble(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix3DDouble(Vector3Int size, double value)
    {
        this(size.x(), size.y(), size.z(), value);
    }

    /// Возвращает ширину матрицы.
    /// @return Количество ячеек по оси X.
    @Override
    public int width()
    {
        return _width;
    }

    /// Возвращает высоту матрицы.
    /// @return Количество ячеек по оси Y.
    @Override
    public int height()
    {
        return _height;
    }

    /// Возвращает глубину матрицы.
    /// @return Количество ячеек по оси Z.
    @Override
    public int depth()
    {
        return _depth;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    @Override
    public Vector3Int size()
    {
        return new Vector3Int(_width, _height, depth());
    }

    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество ячеек.
    @Override
    public int length()
    {
        return _cells.length;
    }

    /// Возвращает количество ячеек в плоскости XY.
    /// @return Произведение ширины и высоты.
    public int planeSize()
    {
        return _width * _height;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Линейный индекс ячейки.
    @Override
    public int index(int x, int y, int z)
    {
        checkBounds(x, y, z);

        return indexUnchecked(x, y, z);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Координаты ячейки.
    /// @return Линейный индекс ячейки.
    @Override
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
    @Override
    public int indexUnchecked(int x, int y, int z)
    {
        return (z * _height + y) * _width + x;
    }

    /// Возвращает координату X по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси X.
    @Override
    public int x(int index)
    {
        checkIndex(index);

        return index % _width;
    }

    /// Возвращает координату Y по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Y.
    @Override
    public int y(int index)
    {
        checkIndex(index);

        return index / _width % _height;
    }

    /// Возвращает координату Z по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Z.
    @Override
    public int z(int index)
    {
        checkIndex(index);

        return index / planeSize();
    }

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
    @Override
    public Vector3Int position(int index)
    {
        checkIndex(index);

        var row = index / _width;
        var z = row / _height;

        return new Vector3Int(
                index - row * _width,
                row - z * _height,
                z
        );
    }

    /// Возвращает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public double get(int x, int y, int z)
    {
        return _cells[index(x, y, z)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public double get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение ячейки.
    public double get(int index)
    {
        return _cells[index];
    }

    /// Возвращает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public double getUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)];
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public double getOrDefault(int x, int y, int z, double defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public double getOrDefault(Vector3Int position, double defaultValue)
    {
        return getOrDefault(
                position.x(), position.y(), position.z(),
                defaultValue
        );
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    public void set(int x, int y, int z, double value)
    {
        _cells[index(x, y, z)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector3Int position, double value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    public void set(int index, double value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, int z, double value)
    {
        _cells[indexUnchecked(x, y, z)] = value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, double value)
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
    public boolean trySet(Vector3Int position, double value)
    {
        return trySet(
                position.x(), position.y(), position.z(),
                value
        );
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public double getAndSet(int index, double value)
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
    public double getAndSet(int x, int y, int z, double value)
    {
        return getAndSet(index(x, y, z), value);
    }

    /// Прибавляет значение к одной ячейке.
    /// @param index Линейный индекс ячейки.
    /// @param value Прибавляемое значение.
    public void addAt(int index, double value)
    {
        _cells[index] += value;
    }

    /// Прибавляет значение к одной ячейке.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, int z, double value)
    {
        _cells[index(x, y, z)] += value;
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
    public void fill(double value)
    {
        Arrays.fill(_cells, value);
    }

    /// Обнуляет все ячейки матрицы.
    @Override
    public void clear()
    {
        Arrays.fill(_cells, 0.0);
    }

    /// Обнуляет одну ячейку.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    public void clear(int x, int y, int z)
    {
        _cells[index(x, y, z)] = 0.0;
    }

    /// Заполняет линию вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineX(int y, int z, double value)
    {
        checkY(y);
        checkZ(z);

        var offset = indexUnchecked(0, y, z);

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, double value)
    {
        checkX(x);
        checkZ(z);

        var offset = z * planeSize();

        for (var y = 0; y < _height; y++)
        {
            _cells[offset + y * _width + x] = value;
        }
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, double value)
    {
        checkX(x);
        checkY(y);

        var plane = planeSize();
        var offset = y * _width + x;

        for (var i = 0; i < _cells.length; i += plane)
        {
            _cells[i + offset] = value;
        }
    }

    /// Заполняет плоскость XY.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillXY(int z, double value)
    {
        checkZ(z);

        var plane = planeSize();
        var offset = z * plane;

        Arrays.fill(_cells, offset, offset + plane, value);
    }

    /// Заполняет плоскость XZ.
    /// @param y Координата по оси Y.
    /// @param value Значение заполнения.
    public void fillXZ(int y, double value)
    {
        checkY(y);

        var plane = planeSize();
        var offset = y * _width;

        for (var i = 0; i < _cells.length; i += plane)
        {
            var start = i + offset;

            Arrays.fill(_cells, start, start + _width, value);
        }
    }

    /// Заполняет плоскость YZ.
    /// @param x Координата по оси X.
    /// @param value Значение заполнения.
    public void fillYZ(int x, double value)
    {
        checkX(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную трёхмерную область.
    /// Использует непрерывное заполнение при совпадении размеров.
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
            double value)
    {
        checkRegion(x, y, z, width, height, depth);

        var plane = planeSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && height == _height)
        {
            Arrays.fill(_cells, offset, offset + plane * depth, value);

            return;
        }

        if (width == _width)
        {
            var length = width * height;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = offset + dz * plane;

                Arrays.fill(_cells, start, start + length, value);
            }

            return;
        }

        for (var dz = 0; dz < depth; dz++)
        {
            var layerOffset = offset + dz * plane;

            for (var dy = 0; dy < height; dy++)
            {
                var start = layerOffset + dy * _width;

                Arrays.fill(_cells, start, start + width, value);
            }
        }
    }

    /// Заполняет прямоугольную трёхмерную область.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector3Int position,
            Vector3Int size,
            double value)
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
        fillRegion(x, y, z, width, height, depth, 0.0);
    }

    /// Заполняет шесть внешних граней матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(double value)
    {
        var depth = depth();

        if (_width <= 2 || _height <= 2 || depth <= 2)
        {
            fill(value);

            return;
        }

        var plane = planeSize();
        var lastPlane = _cells.length - plane;

        Arrays.fill(_cells, 0, plane, value);
        Arrays.fill(_cells, lastPlane, _cells.length, value);

        for (var offset = plane; offset < lastPlane; offset += plane)
        {
            Arrays.fill(
                    _cells,
                    offset,
                    offset + _width,
                    value
            );

            Arrays.fill(
                    _cells,
                    offset + plane - _width,
                    offset + plane,
                    value
            );

            for (var y = 1; y < _height - 1; y++)
            {
                var row = offset + y * _width;

                _cells[row] = value;
                _cells[row + _width - 1] = value;
            }
        }
    }

    /// Заполняет восемь углов матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(double value)
    {
        var plane = planeSize();
        var lastPlane = _cells.length - plane;
        var lastRow = plane - _width;

        _cells[0] = value;
        _cells[_width - 1] = value;
        _cells[lastRow] = value;
        _cells[plane - 1] = value;

        _cells[lastPlane] = value;
        _cells[lastPlane + _width - 1] = value;
        _cells[lastPlane + lastRow] = value;
        _cells[_cells.length - 1] = value;
    }

    /// Заполняет главную пространственную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(double value)
    {
        var count = Math.min(Math.min(_width, _height), depth());

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(i, i, i)] = value;
        }
    }

    /// Заменяет все вхождения заданного значения.
    /// NaN совпадает с NaN, положительный и отрицательный нули различаются.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество совпадений.
    public int replace(double oldValue, double newValue)
    {
        var bits = Double.doubleToLongBits(oldValue);
        var count = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            if (Double.doubleToLongBits(_cells[i]) == bits)
            {
                _cells[i] = newValue;
                count++;
            }
        }

        return count;
    }

    /// Заменяет все значения NaN и бесконечности.
    /// @param value Новое конечное значение.
    /// @return Количество заменённых ячеек.
    public int replaceNonFinite(double value)
    {
        if (!Double.isFinite(value))
        {
            throw new IllegalArgumentException("Value must be finite");
        }

        var count = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            if (!Double.isFinite(_cells[i]))
            {
                _cells[i] = value;
                count++;
            }
        }

        return count;
    }

    /// Возвращает независимую копию линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public double[] getLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var offset = indexUnchecked(0, y, z);

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает независимую копию линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public double[] getLineY(int x, int z)
    {
        checkX(x);
        checkZ(z);

        var result = new double[_height];
        var offset = z * planeSize() + x;

        for (var y = 0; y < _height; y++)
        {
            result[y] = _cells[offset + y * _width];
        }

        return result;
    }

    /// Возвращает независимую копию линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Массив значений линии.
    public double[] getLineZ(int x, int y)
    {
        checkX(x);
        checkY(y);

        var result = new double[depth()];
        var plane = planeSize();
        var offset = y * _width + x;

        for (var z = 0; z < result.length; z++)
        {
            result[z] = _cells[offset + z * plane];
        }

        return result;
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineX(
            int y, int z,
            double[] destination, int offset)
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
    public void copyLineY(
            int x, int z,
            double[] destination, int offset)
    {
        checkX(x);
        checkZ(z);
        checkArrayRange(destination, offset, _height);

        var start = z * planeSize() + x;

        for (var y = 0; y < _height; y++)
        {
            destination[offset + y] = _cells[start + y * _width];
        }
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineZ(
            int x, int y,
            double[] destination, int offset)
    {
        checkX(x);
        checkY(y);

        var depth = depth();

        checkArrayRange(destination, offset, depth);

        var plane = planeSize();
        var start = y * _width + x;

        for (var z = 0; z < depth; z++)
        {
            destination[offset + z] = _cells[start + z * plane];
        }
    }

    /// Заменяет значения линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineX(int y, int z, double[] values)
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
    public void setLineY(int x, int z, double[] values)
    {
        checkX(x);
        checkZ(z);

        if (values.length != _height)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var offset = z * planeSize() + x;

        for (var y = 0; y < _height; y++)
        {
            _cells[offset + y * _width] = values[y];
        }
    }

    /// Заменяет значения линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param values Новые значения линии.
    public void setLineZ(int x, int y, double[] values)
    {
        checkX(x);
        checkY(y);

        if (values.length != depth())
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var plane = planeSize();
        var offset = y * _width + x;

        for (var z = 0; z < values.length; z++)
        {
            _cells[offset + z * plane] = values[z];
        }
    }

    /// Возвращает независимую копию плоскости XY.
    /// @param z Координата по оси Z.
    /// @return Двумерная матрица размером width × height.
    public Matrix2DDouble getXY(int z)
    {
        checkZ(z);

        var result = new Matrix2DDouble(_width, _height);
        var plane = planeSize();
        var offset = z * plane;

        for (var i = 0; i < plane; i++)
        {
            result.set(i, _cells[offset + i]);
        }

        return result;
    }

    /// Возвращает независимую копию плоскости XZ.
    /// @param y Координата по оси Y.
    /// @return Двумерная матрица размером width × depth.
    public Matrix2DDouble getXZ(int y)
    {
        checkY(y);

        var result = new Matrix2DDouble(_width, depth());
        var plane = planeSize();
        var offset = y * _width;
        var targetIndex = 0;

        for (var i = 0; i < _cells.length; i += plane)
        {
            var start = i + offset;

            for (var x = 0; x < _width; x++)
            {
                result.set(targetIndex++, _cells[start + x]);
            }
        }

        return result;
    }

    /// Возвращает независимую копию плоскости YZ.
    /// @param x Координата по оси X.
    /// @return Двумерная матрица размером height × depth.
    public Matrix2DDouble getYZ(int x)
    {
        checkX(x);

        var result = new Matrix2DDouble(_height, depth());
        var targetIndex = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            result.set(targetIndex++, _cells[offset + x]);
        }

        return result;
    }

    /// Заменяет значения плоскости XY.
    /// @param z Координата по оси Z.
    /// @param source Исходная двумерная матрица.
    public void setXY(int z, Matrix2DDouble source)
    {
        checkZ(z);

        if (source.width() != _width || source.height() != _height)
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        source.copyTo(_cells, z * planeSize());
    }

    /// Заменяет значения плоскости XZ.
    /// @param y Координата по оси Y.
    /// @param source Исходная двумерная матрица.
    public void setXZ(int y, Matrix2DDouble source)
    {
        checkY(y);

        var depth = depth();

        if (source.width() != _width || source.height() != depth)
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        var plane = planeSize();
        var offset = y * _width;

        for (var z = 0; z < depth; z++)
        {
            source.copyRow(z, _cells, offset + z * plane);
        }
    }

    /// Заменяет значения плоскости YZ.
    /// @param x Координата по оси X.
    /// @param source Исходная двумерная матрица.
    public void setYZ(int x, Matrix2DDouble source)
    {
        checkX(x);

        if (source.width() != _height || source.height() != depth())
        {
            throw new IllegalArgumentException("Invalid plane dimensions");
        }

        var sourceIndex = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = source.get(sourceIndex++);
        }
    }

    /// Обменивает две плоскости XY.
    /// @param first Координата Z первой плоскости.
    /// @param second Координата Z второй плоскости.
    public void swapXY(int first, int second)
    {
        checkZ(first);
        checkZ(second);

        if (first != second)
        {
            var plane = planeSize();

            swapRanges(first * plane, second * plane, plane);
        }
    }

    /// Обменивает две плоскости XZ.
    /// @param first Координата Y первой плоскости.
    /// @param second Координата Y второй плоскости.
    public void swapXZ(int first, int second)
    {
        checkY(first);
        checkY(second);

        if (first == second)
        {
            return;
        }

        var plane = planeSize();
        var firstOffset = first * _width;
        var secondOffset = second * _width;

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            swapRanges(
                    offset + firstOffset,
                    offset + secondOffset,
                    _width
            );
        }
    }

    /// Обменивает две плоскости YZ.
    /// @param first Координата X первой плоскости.
    /// @param second Координата X второй плоскости.
    public void swapYZ(int first, int second)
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
    public void add(double value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += value;
        }
    }

    /// Покомпонентно складывает матрицы.
    /// @param other Прибавляемая матрица.
    public void add(Matrix3DDouble other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += other._cells[i];
        }
    }

    /// Вычитает скаляр из всех ячеек.
    /// @param value Вычитаемое значение.
    public void subtract(double value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= value;
        }
    }

    /// Покомпонентно вычитает матрицы.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix3DDouble other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= other._cells[i];
        }
    }

    /// Умножает все ячейки на скаляр.
    /// @param value Множитель.
    public void multiply(double value)
    {
        if (value == 1.0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= value;
        }
    }

    /// Покомпонентно умножает матрицы.
    /// @param other Матрица множителей.
    public void multiply(Matrix3DDouble other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= other._cells[i];
        }
    }

    /// Делит все ячейки на скаляр.
    /// Деление на ноль выполняется по правилам IEEE 754.
    /// @param value Делитель.
    public void divide(double value)
    {
        if (value == 1.0)
        {
            return;
        }

        if (value == -1.0)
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
    /// @param other Матрица делителей.
    public void divide(Matrix3DDouble other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= other._cells[i];
        }
    }

    /// Умножает ячейки на скаляр и прибавляет смещение.
    /// Использует одну операцию округления.
    /// @param multiplier Множитель.
    /// @param offset Прибавляемое значение.
    public void multiplyAdd(double multiplier, double offset)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.fma(_cells[i], multiplier, offset);
        }
    }

    /// Инвертирует знаки всех ячеек.
    public void negate()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = -_cells[i];
        }
    }

    /// Заменяет значения их абсолютными величинами.
    public void abs()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.abs(_cells[i]);
        }
    }

    /// Заменяет значения их знаками.
    /// Сохраняет NaN и знак нулевых значений.
    public void sign()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.signum(_cells[i]);
        }
    }

    /// Заменяет значения обратными величинами.
    public void reciprocal()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = 1.0 / _cells[i];
        }
    }

    /// Возводит все значения в квадрат.
    public void square()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            _cells[i] = value * value;
        }
    }

    /// Вычисляет квадратный корень каждой ячейки.
    /// Отрицательные значения преобразуются в NaN.
    public void sqrt()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.sqrt(_cells[i]);
        }
    }

    /// Возводит все значения в заданную степень.
    /// @param exponent Показатель степени.
    public void pow(double exponent)
    {
        if (exponent == 1.0)
        {
            return;
        }

        if (exponent == 0.0)
        {
            fill(1.0);

            return;
        }

        if (exponent == 2.0)
        {
            square();

            return;
        }

        if (exponent == -1.0)
        {
            reciprocal();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.pow(_cells[i], exponent);
        }
    }

    /// Округляет значения вниз до ближайшего целого.
    public void floor()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.floor(_cells[i]);
        }
    }

    /// Округляет значения вверх до ближайшего целого.
    public void ceil()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.ceil(_cells[i]);
        }
    }

    /// Округляет значения до ближайшего целого.
    /// При равном расстоянии выбирает чётное значение.
    public void round()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.rint(_cells[i]);
        }
    }

    /// Ограничивает значения заданным диапазоном.
    /// Значения NaN сохраняются.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    public void clamp(double min, double max)
    {
        checkRange(min, max);

        if (min == 0.0 && max == 0.0 && Double.compare(min, max) > 0)
        {
            max = min;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.clamp(_cells[i], min, max);
        }
    }

    /// Ограничивает значения диапазоном от 0 до 1.
    public void saturate()
    {
        clamp(0.0, 1.0);
    }

    /// Покомпонентно выбирает минимальные значения.
    /// @param other Сравниваемая матрица.
    public void min(Matrix3DDouble other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.min(_cells[i], other._cells[i]);
        }
    }

    /// Покомпонентно выбирает максимальные значения.
    /// @param other Сравниваемая матрица.
    public void max(Matrix3DDouble other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(_cells[i], other._cells[i]);
        }
    }

    /// Выполняет линейную интерполяцию между матрицами.
    /// Поддерживает экстраполяцию.
    /// @param other Целевая матрица.
    /// @param t Коэффициент интерполяции.
    public void lerp(Matrix3DDouble other, double t)
    {
        checkSize(other);

        if (t == 0.0)
        {
            return;
        }

        if (t == 1.0)
        {
            copyFrom(other);

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = lerpValue(_cells[i], other._cells[i], t);
        }
    }

    /// Создаёт результат линейной интерполяции двух матриц.
    /// @param first Начальная матрица.
    /// @param second Конечная матрица.
    /// @param t Коэффициент интерполяции.
    /// @return Новая матрица.
    public static Matrix3DDouble lerp(
            Matrix3DDouble first,
            Matrix3DDouble second,
            double t)
    {
        var result = first.copy();

        result.lerp(second, t);

        return result;
    }

    /// Выполняет трилинейную интерполяцию восьми соседних ячеек.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Интерполированное значение.
    public double sampleTrilinear(double x, double y, double z)
    {
        var depth = depth();

        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= _height - 1.0
                && z >= 0.0 && z <= depth - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return sampleTrilinearUnchecked(x, y, z, depth);
    }

    /// Выполняет трилинейную интерполяцию с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Интерполированное значение.
    public double sampleTrilinearClamped(double x, double y, double z)
    {
        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var depth = depth();

        return sampleTrilinearUnchecked(
                Math.clamp(x, 0.0, _width - 1.0),
                Math.clamp(y, 0.0, _height - 1.0),
                Math.clamp(z, 0.0, depth - 1.0),
                depth
        );
    }

    /// Выполняет трилинейную интерполяцию без проверки координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @param depth Глубина матрицы.
    /// @return Интерполированное значение.
    private double sampleTrilinearUnchecked(
            double x, double y, double z,
            int depth)
    {
        var x0 = (int)x;
        var y0 = (int)y;
        var z0 = (int)z;

        var x1 = Math.min(x0 + 1, _width - 1);
        var y1 = Math.min(y0 + 1, _height - 1);
        var z1 = Math.min(z0 + 1, depth - 1);

        var tx = x - x0;
        var ty = y - y0;
        var tz = z - z0;

        var plane = planeSize();

        var offset00 = z0 * plane + y0 * _width;
        var offset10 = z0 * plane + y1 * _width;
        var offset01 = z1 * plane + y0 * _width;
        var offset11 = z1 * plane + y1 * _width;

        var c00 = lerpValue(
                _cells[offset00 + x0],
                _cells[offset00 + x1],
                tx
        );

        var c10 = lerpValue(
                _cells[offset10 + x0],
                _cells[offset10 + x1],
                tx
        );

        var c01 = lerpValue(
                _cells[offset01 + x0],
                _cells[offset01 + x1],
                tx
        );

        var c11 = lerpValue(
                _cells[offset11 + x0],
                _cells[offset11 + x1],
                tx
        );

        return lerpValue(
                lerpValue(c00, c10, ty),
                lerpValue(c01, c11, ty),
                tz
        );
    }

    /// Переносит значения из одного диапазона в другой.
    /// Значения вне исходного диапазона экстраполируются.
    /// @param sourceMin Минимум исходного диапазона.
    /// @param sourceMax Максимум исходного диапазона.
    /// @param targetMin Минимум целевого диапазона.
    /// @param targetMax Максимум целевого диапазона.
    public void remap(
            double sourceMin,
            double sourceMax,
            double targetMin,
            double targetMax)
    {
        checkFiniteRange(sourceMin, sourceMax);
        checkFiniteRange(targetMin, targetMax);

        if (sourceMin == sourceMax)
        {
            throw new IllegalArgumentException("Empty source range");
        }

        var range = sourceMax - sourceMin;
        var overflow = Double.isInfinite(range);

        if (overflow)
        {
            range = sourceMax * 0.5 - sourceMin * 0.5;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (value == sourceMin)
            {
                _cells[i] = targetMin;
            }
            else if (value == sourceMax)
            {
                _cells[i] = targetMax;
            }
            else
            {
                var difference = value - sourceMin;
                var t = overflow
                        ? (value * 0.5 - sourceMin * 0.5) / range
                        : difference / range;

                if (!overflow
                        && Double.isInfinite(difference)
                        && Double.isFinite(value))
                {
                    t = (value * 0.5 - sourceMin * 0.5)
                            / (range * 0.5);
                }

                _cells[i] = lerpValue(targetMin, targetMax, t);
            }
        }
    }

    /// Нормализует значения в диапазон от 0 до 1.
    /// Матрица должна содержать только конечные значения.
    /// Матрица с одинаковыми значениями обнуляется.
    public void normalize()
    {
        var min = _cells[0];
        var max = min;

        if (!Double.isFinite(min))
        {
            throw new IllegalStateException("Matrix contains non-finite values");
        }

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Double.isFinite(value))
            {
                throw new IllegalStateException("Matrix contains non-finite values");
            }

            if (value < min)
            {
                min = value;
            }

            if (value > max)
            {
                max = value;
            }
        }

        if (min == max)
        {
            clear();

            return;
        }

        if (min == 0.0 && max == 1.0)
        {
            return;
        }

        var range = max - min;

        if (Double.isInfinite(range))
        {
            var halfMin = min * 0.5;
            var halfRange = max * 0.5 - halfMin;

            for (var i = 0; i < _cells.length; i++)
            {
                _cells[i] = (_cells[i] * 0.5 - halfMin) / halfRange;
            }

            return;
        }

        var inverseRange = 1.0 / range;

        if (Double.isFinite(inverseRange))
        {
            for (var i = 0; i < _cells.length; i++)
            {
                _cells[i] = Math.min(
                        1.0,
                        (_cells[i] - min) * inverseRange
                );
            }
        }
        else
        {
            for (var i = 0; i < _cells.length; i++)
            {
                _cells[i] = (_cells[i] - min) / range;
            }
        }
    }

    /// Нормализует матрицу по евклидовой норме.
    /// Использует масштабирование для предотвращения переполнения.
    /// Нулевая матрица остаётся неизменной.
    public void normalizeL2()
    {
        var scale = maxAbs();

        if (!Double.isFinite(scale))
        {
            throw new IllegalStateException("Matrix contains non-finite values");
        }

        if (scale == 0.0)
        {
            return;
        }

        var squared = 0.0;

        for (var value : _cells)
        {
            var normalized = value / scale;

            squared += normalized * normalized;
        }

        var inverseLength = 1.0 / Math.sqrt(squared);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (_cells[i] / scale) * inverseLength;
        }
    }

    /// Возвращает минимальное значение матрицы.
    /// Возвращает NaN при наличии NaN в матрице.
    /// @return Минимальное значение.
    public double min()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.min(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает максимальное значение матрицы.
    /// Возвращает NaN при наличии NaN в матрице.
    /// @return Максимальное значение.
    public double max()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.max(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает максимальное абсолютное значение.
    /// @return Максимальный модуль значения ячейки.
    public double maxAbs()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            result = Math.max(result, Math.abs(value));
        }

        return result;
    }

    /// Вычисляет сумму всех значений.
    /// Использует компенсированное суммирование.
    /// @return Сумма всех ячеек.
    public double sum()
    {
        var result = 0.0;
        var compensation = 0.0;
        var simpleSum = 0.0;

        for (var value : _cells)
        {
            simpleSum += value;

            var corrected = value - compensation;
            var next = result + corrected;

            compensation = (next - result) - corrected;
            result = next;
        }

        var correctedResult = result - compensation;

        return Double.isNaN(correctedResult)
                && Double.isInfinite(simpleSum)
                ? simpleSum
                : correctedResult;
    }

    /// Вычисляет среднее арифметическое.
    /// Использует масштабирование при переполнении суммы.
    /// @return Среднее значение ячеек.
    public double average()
    {
        var total = sum();

        if (Double.isFinite(total))
        {
            return total / _cells.length;
        }

        var scale = maxAbs();

        if (!Double.isFinite(scale))
        {
            return total / _cells.length;
        }

        var result = 0.0;
        var compensation = 0.0;

        for (var value : _cells)
        {
            var corrected = value / scale - compensation;
            var next = result + corrected;

            compensation = (next - result) - corrected;
            result = next;
        }

        return ((result - compensation) / _cells.length) * scale;
    }

    /// Вычисляет генеральную дисперсию значений.
    /// @return Средний квадрат отклонения от среднего.
    public double variance()
    {
        var deviation = standardDeviation();

        return deviation * deviation;
    }

    /// Вычисляет стандартное отклонение.
    /// Использует масштабирование для уменьшения риска переполнения.
    /// @return Квадратный корень из генеральной дисперсии.
    public double standardDeviation()
    {
        var scale = maxAbs();

        if (!Double.isFinite(scale))
        {
            return Double.NaN;
        }

        if (scale == 0.0)
        {
            return 0.0;
        }

        var mean = average() / scale;
        var result = 0.0;

        for (var value : _cells)
        {
            var difference = value / scale - mean;

            result += difference * difference;
        }

        return Math.sqrt(result / _cells.length) * scale;
    }

    /// Вычисляет сумму абсолютных значений.
    /// @return Сумма модулей всех ячеек.
    public double sumAbs()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            result += Math.abs(value);
        }

        return result;
    }

    /// Вычисляет квадрат евклидовой нормы.
    /// @return Сумма квадратов всех ячеек.
    public double normSquared()
    {
        var result = norm();

        return result * result;
    }

    /// Вычисляет евклидову норму матрицы.
    /// Использует масштабирование для предотвращения промежуточного переполнения.
    /// @return Квадратный корень из суммы квадратов ячеек.
    public double norm()
    {
        var scale = maxAbs();

        if (scale == 0.0 || !Double.isFinite(scale))
        {
            return scale;
        }

        var result = 0.0;

        for (var value : _cells)
        {
            var normalized = value / scale;

            result += normalized * normalized;
        }

        return Math.sqrt(result) * scale;
    }

    /// Вычисляет скалярное произведение матриц.
    /// @param other Матрица множителей.
    /// @return Сумма произведений соответствующих ячеек.
    public double dot(Matrix3DDouble other)
    {
        checkSize(other);

        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            result = Math.fma(_cells[i], other._cells[i], result);
        }

        return result;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма квадратов разностей ячеек.
    public double distanceSquared(Matrix3DDouble other)
    {
        var result = distance(other);

        return result * result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// Использует масштабированное накопление квадратов.
    /// @param other Сравниваемая матрица.
    /// @return Расстояние между матрицами.
    public double distance(Matrix3DDouble other)
    {
        checkSize(other);

        var scale = 0.0;
        var squared = 1.0;
        var infinite = false;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = Math.abs(_cells[i] - other._cells[i]);

            if (Double.isNaN(difference))
            {
                return Double.NaN;
            }

            if (Double.isInfinite(difference))
            {
                infinite = true;

                continue;
            }

            if (difference == 0.0)
            {
                continue;
            }

            if (difference > scale)
            {
                var ratio = scale / difference;

                squared = 1.0 + squared * ratio * ratio;
                scale = difference;
            }
            else
            {
                var ratio = difference / scale;

                squared += ratio * ratio;
            }
        }

        return infinite
                ? Double.POSITIVE_INFINITY
                : scale * Math.sqrt(squared);
    }

    /// Вычисляет сумму значений главной пространственной диагонали.
    /// @return Сумма диагональных ячеек.
    public double diagonalSum()
    {
        var count = Math.min(Math.min(_width, _height), depth());
        var result = 0.0;

        for (var i = 0; i < count; i++)
        {
            result += _cells[indexUnchecked(i, i, i)];
        }

        return result;
    }

    /// Подсчитывает ячейки с заданным значением.
    /// NaN совпадает с NaN, положительный и отрицательный нули различаются.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(double value)
    {
        var bits = Double.doubleToLongBits(value);
        var result = 0;

        for (var cell : _cells)
        {
            if (Double.doubleToLongBits(cell) == bits)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ненулевые ячейки.
    /// Положительный и отрицательный нули считаются нулевыми.
    /// @return Количество ненулевых ячеек.
    public int countNonZero()
    {
        var result = 0;

        for (var value : _cells)
        {
            if (value != 0.0)
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ячейки с конечными значениями.
    /// @return Количество конечных значений.
    public int countFinite()
    {
        var result = 0;

        for (var value : _cells)
        {
            if (Double.isFinite(value))
            {
                result++;
            }
        }

        return result;
    }

    /// Подсчитывает ячейки в заданном диапазоне.
    /// Границы диапазона включаются.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    /// @return Количество подходящих ячеек.
    public int countInRange(double min, double max)
    {
        checkRange(min, max);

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

    /// Вычисляет распределение значений по интервалам.
    /// Значения вне диапазона и NaN игнорируются.
    /// @param min Нижняя граница диапазона.
    /// @param max Верхняя граница диапазона.
    /// @param bins Количество интервалов.
    /// @return Массив счётчиков интервалов.
    public int[] histogram(double min, double max, int bins)
    {
        checkFiniteRange(min, max);

        if (min == max || bins <= 0)
        {
            throw new IllegalArgumentException("Invalid histogram parameters");
        }

        var result = new int[bins];
        var range = max - min;
        var overflow = Double.isInfinite(range);

        if (overflow)
        {
            range = max * 0.5 - min * 0.5;
        }

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                var normalized = overflow
                        ? (value * 0.5 - min * 0.5) / range
                        : (value - min) / range;

                var index = (int)(normalized * bins);

                result[Math.min(index, bins - 1)]++;
            }
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(double value)
    {
        var bits = Double.doubleToLongBits(value);

        for (var i = 0; i < _cells.length; i++)
        {
            if (Double.doubleToLongBits(_cells[i]) == bits)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит последнее вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int lastIndexOf(double value)
    {
        var bits = Double.doubleToLongBits(value);

        for (var i = _cells.length - 1; i >= 0; i--)
        {
            if (Double.doubleToLongBits(_cells[i]) == bits)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector3Int find(double value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(double value)
    {
        return indexOf(value) >= 0;
    }

    /// Находит индекс минимального значения.
    /// NaN игнорируется.
    /// @return Индекс первого минимума или -1, если все значения NaN.
    public int indexOfMin()
    {
        var index = -1;
        var result = Double.POSITIVE_INFINITY;

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Double.isNaN(value) && (index < 0 || value < result))
            {
                result = value;
                index = i;
            }
        }

        return index;
    }

    /// Находит индекс максимального значения.
    /// NaN игнорируется.
    /// @return Индекс первого максимума или -1, если все значения NaN.
    public int indexOfMax()
    {
        var index = -1;
        var result = Double.NEGATIVE_INFINITY;

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Double.isNaN(value) && (index < 0 || value > result))
            {
                result = value;
                index = i;
            }
        }

        return index;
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
        var plane = planeSize();
        var half = _height >> 1;

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            for (var y = 0; y < half; y++)
            {
                swapRanges(
                        offset + y * _width,
                        offset + (_height - 1 - y) * _width,
                        _width
                );
            }
        }
    }

    /// Инвертирует координаты ячеек по оси Z.
    public void flipZ()
    {
        var depth = depth();
        var plane = planeSize();
        var half = depth >> 1;

        for (var z = 0; z < half; z++)
        {
            swapRanges(
                    z * plane,
                    (depth - 1 - z) * plane,
                    plane
            );
        }
    }

    /// Создаёт матрицу с переставленными осями X и Y.
    /// @return Транспонированная матрица.
    public Matrix3DDouble transposeXY()
    {
        var depth = depth();
        var result = new Matrix3DDouble(_height, _width, depth);
        var plane = planeSize();

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            for (var y = 0; y < _height; y++)
            {
                var row = offset + y * _width;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[offset + x * _height + y] =
                            _cells[row + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями X и Z.
    /// @return Транспонированная матрица.
    public Matrix3DDouble transposeXZ()
    {
        var depth = depth();
        var result = new Matrix3DDouble(depth, _height, _width);
        var sourceIndex = 0;

        for (var z = 0; z < depth; z++)
        {
            for (var y = 0; y < _height; y++)
            {
                for (var x = 0; x < _width; x++)
                {
                    result._cells[(x * _height + y) * depth + z] =
                            _cells[sourceIndex++];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями Y и Z.
    /// @return Транспонированная матрица.
    public Matrix3DDouble transposeYZ()
    {
        var depth = depth();
        var result = new Matrix3DDouble(_width, depth, _height);
        var sourceOffset = 0;

        for (var z = 0; z < depth; z++)
        {
            for (var y = 0; y < _height; y++)
            {
                System.arraycopy(
                        _cells,
                        sourceOffset,
                        result._cells,
                        (y * depth + z) * _width,
                        _width
                );

                sourceOffset += _width;
            }
        }

        return result;
    }

    /// Переставляет оси X и Y без выделения массива.
    /// Ширина и высота должны совпадать.
    public void transposeXYInPlace()
    {
        if (_width != _height)
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        var plane = planeSize();

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            for (var y = 0; y < _height; y++)
            {
                for (var x = y + 1; x < _width; x++)
                {
                    swap(
                            offset + y * _width + x,
                            offset + x * _width + y
                    );
                }
            }
        }
    }

    /// Переставляет оси X и Z без выделения массива.
    /// Ширина и глубина должны совпадать.
    public void transposeXZInPlace()
    {
        var depth = depth();

        if (_width != depth)
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        for (var z = 0; z < depth; z++)
        {
            for (var y = 0; y < _height; y++)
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

    /// Переставляет оси Y и Z без выделения массива.
    /// Высота и глубина должны совпадать.
    public void transposeYZInPlace()
    {
        var depth = depth();

        if (_height != depth)
        {
            throw new IllegalStateException("Axis dimensions mismatch");
        }

        for (var z = 0; z < depth; z++)
        {
            for (var y = z + 1; y < _height; y++)
            {
                swapRanges(
                        indexUnchecked(0, y, z),
                        indexUnchecked(0, z, y),
                        _width
                );
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг оси X.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateX90()
    {
        var result = transposeYZ();

        result.flipY();

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг оси Y.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateY90()
    {
        var result = transposeXZ();

        result.flipZ();

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг оси Z.
    /// Использует правило правой руки.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateZ90()
    {
        var result = transposeXY();

        result.flipX();

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг оси X.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateXNegative90()
    {
        var result = transposeYZ();

        result.flipZ();

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг оси Y.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateYNegative90()
    {
        var result = transposeXZ();

        result.flipX();

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг оси Z.
    /// @return Повёрнутая матрица.
    public Matrix3DDouble rotateZNegative90()
    {
        var result = transposeXY();

        result.flipY();

        return result;
    }

    /// Поворачивает матрицу на +90 градусов вокруг оси X.
    /// Высота и глубина должны совпадать.
    public void rotateX90InPlace()
    {
        transposeYZInPlace();
        flipY();
    }

    /// Поворачивает матрицу на +90 градусов вокруг оси Y.
    /// Ширина и глубина должны совпадать.
    public void rotateY90InPlace()
    {
        transposeXZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на +90 градусов вокруг оси Z.
    /// Ширина и высота должны совпадать.
    public void rotateZ90InPlace()
    {
        transposeXYInPlace();
        flipX();
    }

    /// Поворачивает матрицу на -90 градусов вокруг оси X.
    /// Высота и глубина должны совпадать.
    public void rotateXNegative90InPlace()
    {
        transposeYZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на -90 градусов вокруг оси Y.
    /// Ширина и глубина должны совпадать.
    public void rotateYNegative90InPlace()
    {
        transposeXZInPlace();
        flipX();
    }

    /// Поворачивает матрицу на -90 градусов вокруг оси Z.
    /// Ширина и высота должны совпадать.
    public void rotateZNegative90InPlace()
    {
        transposeXYInPlace();
        flipY();
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси X.
    public void rotateX180()
    {
        flipY();
        flipZ();
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Y.
    public void rotateY180()
    {
        flipX();
        flipZ();
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Z.
    public void rotateZ180()
    {
        var plane = planeSize();

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            reverseRange(offset, plane);
        }
    }

    /// Инвертирует координаты одновременно по трём осям.
    public void reverse()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix3DDouble copy()
    {
        return new Matrix3DDouble(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix3DDouble other)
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
    public Matrix3DDouble subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DDouble(width, height, depth);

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
    public Matrix3DDouble subMatrix(Vector3Int position, Vector3Int size)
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
    public void paste(Matrix3DDouble source, int x, int y, int z)
    {
        copyRegion(
                source,
                0, 0, 0,
                x, y, z,
                source._width,
                source._height,
                source.depth()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix3DDouble source, Vector3Int position)
    {
        paste(source, position.x(), position.y(), position.z());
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
            Matrix3DDouble source,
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

    /// Копирует прямоугольную область между матрицами.
    /// @param source Исходная матрица.
    /// @param sourcePosition Начальная позиция источника.
    /// @param targetPosition Начальная позиция назначения.
    /// @param size Размеры копируемой области.
    public void copyRegion(
            Matrix3DDouble source,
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

    /// Копирует прямоугольную область без проверки границ.
    /// Использует непрерывное копирование при совпадении размеров.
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
            Matrix3DDouble source,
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

        var sourcePlane = source.planeSize();
        var targetPlane = planeSize();

        if (width == _width
                && width == source._width
                && height == _height
                && height == source._height)
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset,
                    _cells,
                    targetOffset,
                    targetPlane * depth
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;

        var firstZ = reverse ? depth - 1 : 0;
        var endZ = reverse ? -1 : depth;
        var step = reverse ? -1 : 1;

        if (width == _width && width == source._width)
        {
            var length = width * height;

            for (var z = firstZ; z != endZ; z += step)
            {
                System.arraycopy(
                        source._cells,
                        sourceOffset + z * sourcePlane,
                        _cells,
                        targetOffset + z * targetPlane,
                        length
                );
            }

            return;
        }

        var firstY = reverse ? height - 1 : 0;
        var endY = reverse ? -1 : height;

        for (var z = firstZ; z != endZ; z += step)
        {
            var sourceLayer = sourceOffset + z * sourcePlane;
            var targetLayer = targetOffset + z * targetPlane;

            for (var y = firstY; y != endY; y += step)
            {
                System.arraycopy(
                        source._cells,
                        sourceLayer + y * source._width,
                        _cells,
                        targetLayer + y * _width,
                        width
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
    public Matrix3DDouble resize(int width, int height, int depth)
    {
        return resize(width, height, depth, 0.0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix3DDouble resize(
            int width, int height, int depth,
            double defaultValue)
    {
        var result = new Matrix3DDouble(
                width, height, depth,
                defaultValue
        );

        result.copyRegionUnchecked(
                this,
                0, 0, 0,
                0, 0, 0,
                Math.min(_width, width),
                Math.min(_height, height),
                Math.min(depth(), depth)
        );

        return result;
    }

    /// Изменяет размер матрицы с трилинейной интерполяцией.
    /// Крайние ячейки соответствуют краям исходной матрицы.
    /// При размере оси 1 используется центр исходной оси.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Интерполированная матрица.
    public Matrix3DDouble resample(int width, int height, int depth)
    {
        var result = new Matrix3DDouble(width, height, depth);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        var sourceDepth = depth();
        var plane = planeSize();

        var xIndices = new int[width];
        var xWeights = new double[width];

        var yIndices = new int[height];
        var yWeights = new double[height];

        calculateSamplingAxis(_width, width, xIndices, xWeights);
        calculateSamplingAxis(_height, height, yIndices, yWeights);

        var scaleZ = depth > 1
                ? (sourceDepth - 1.0) / (depth - 1)
                : 0.0;

        var offsetZ = depth == 1
                ? (sourceDepth - 1.0) * 0.5
                : 0.0;

        var targetIndex = 0;

        for (var z = 0; z < depth; z++)
        {
            var sourceZ = depth > 1 && z == depth - 1
                    ? sourceDepth - 1.0
                    : Math.min(
                    sourceDepth - 1.0,
                    z * scaleZ + offsetZ
            );

            var z0 = (int)sourceZ;
            var z1 = Math.min(z0 + 1, sourceDepth - 1);
            var tz = sourceZ - z0;

            var plane0 = z0 * plane;
            var plane1 = z1 * plane;

            for (var y = 0; y < height; y++)
            {
                var y0 = yIndices[y];
                var y1 = Math.min(y0 + 1, _height - 1);
                var ty = yWeights[y];

                var row0 = y0 * _width;
                var row1 = y1 * _width;

                var offset00 = plane0 + row0;
                var offset10 = plane0 + row1;
                var offset01 = plane1 + row0;
                var offset11 = plane1 + row1;

                for (var x = 0; x < width; x++)
                {
                    var x0 = xIndices[x];
                    var x1 = Math.min(x0 + 1, _width - 1);
                    var tx = xWeights[x];

                    var c00 = lerpValue(
                            _cells[offset00 + x0],
                            _cells[offset00 + x1],
                            tx
                    );

                    var c10 = lerpValue(
                            _cells[offset10 + x0],
                            _cells[offset10 + x1],
                            tx
                    );

                    var c01 = lerpValue(
                            _cells[offset01 + x0],
                            _cells[offset01 + x1],
                            tx
                    );

                    var c11 = lerpValue(
                            _cells[offset11 + x0],
                            _cells[offset11 + x1],
                            tx
                    );

                    result._cells[targetIndex++] = lerpValue(
                            lerpValue(c00, c10, ty),
                            lerpValue(c01, c11, ty),
                            tz
                    );
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Независимая матрица новой формы.
    public Matrix3DDouble reshape(int width, int height, int depth)
    {
        return new Matrix3DDouble(width, height, depth, _cells);
    }

    /// Преобразует матрицу в Matrix3DByte.
    /// Использует стандартное сужающее преобразование Java.
    /// @return Новая матрица с компонентами byte.
    public Matrix3DByte toMatrix3DByte()
    {
        var result = new Matrix3DByte(_width, _height, depth());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (byte)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DShort.
    /// Использует стандартное сужающее преобразование Java.
    /// @return Новая матрица с компонентами short.
    public Matrix3DShort toMatrix3DShort()
    {
        var result = new Matrix3DShort(_width, _height, depth());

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
        var result = new Matrix3DFloat(_width, _height, depth());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (float)_cells[i]);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix3DDouble fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DDouble(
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
    public static Matrix3DDouble fromMatrix3DByteUnsigned(
            Matrix3DByte source)
    {
        var result = new Matrix3DDouble(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Byte.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DShort.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix3DDouble fromMatrix3DShort(Matrix3DShort source)
    {
        var result = new Matrix3DDouble(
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

    /// Создаёт матрицу из беззнаковых значений Matrix3DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 65535.
    public static Matrix3DDouble fromMatrix3DShortUnsigned(
            Matrix3DShort source)
    {
        var result = new Matrix3DDouble(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Short.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DFloat.
    /// Преобразование конечных значений выполняется без потери точности.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix3DDouble fromMatrix3DFloat(Matrix3DFloat source)
    {
        var result = new Matrix3DDouble(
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

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Y, Z.
    public double[] toArray()
    {
        return _cells.clone();
    }

    /// Преобразует значения в массив float.
    /// При преобразовании возможна потеря точности.
    /// @return Независимый массив пониженной точности.
    public float[] toFloatArray()
    {
        var result = new float[_cells.length];

        for (var i = 0; i < _cells.length; i++)
        {
            result[i] = (float)_cells[i];
        }

        return result;
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(double[] destination, int offset)
    {
        System.arraycopy(_cells, 0, destination, offset, _cells.length);
    }

    /// Заменяет содержимое матрицы значениями массива.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(double[] source, int offset)
    {
        System.arraycopy(source, offset, _cells, 0, _cells.length);
    }

    /// Создаёт трёхмерный массив в формате [z][y][x].
    /// @return Независимый трёхмерный массив.
    public double[][][] toArray3D()
    {
        var depth = depth();
        var result = new double[depth][_height][_width];
        var offset = 0;

        for (var z = 0; z < depth; z++)
        {
            for (var y = 0; y < _height; y++)
            {
                System.arraycopy(
                        _cells,
                        offset,
                        result[z][y],
                        0,
                        _width
                );

                offset += _width;
            }
        }

        return result;
    }

    /// Создаёт матрицу из массива формата [z][y][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая матрица.
    public static Matrix3DDouble fromArray(double[][][] values)
    {
        if (values.length == 0
                || values[0].length == 0
                || values[0][0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var depth = values.length;
        var height = values[0].length;
        var width = values[0][0].length;

        var result = new Matrix3DDouble(width, height, depth);
        var offset = 0;

        for (var z = 0; z < depth; z++)
        {
            var layer = values[z];

            if (layer.length != height)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            for (var y = 0; y < height; y++)
            {
                var row = layer[y];

                if (row.length != width)
                {
                    throw new IllegalArgumentException("Non-rectangular array");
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
    /// Не выполняет деление для вычисления глубины.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если координаты допустимы.
    @Override
    public boolean contains(int x, int y, int z)
    {
        return (x | y | z) >= 0
                && x < _width
                && y < _height
                && z < _depth;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Координаты ячейки.
    /// @return true, если позиция допустима.
    @Override
    public boolean contains(Vector3Int position)
    {
        return contains(position.x(), position.y(), position.z());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @return true, если индекс допустим.
    @Override
    public boolean contains(int index)
    {
        return index >= 0 && index < _cells.length;
    }

    /// Проверяет принадлежность прямоугольной области матрице.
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
                && y <= _height - height
                && z <= depth() - depth;
    }

    /// Проверяет принадлежность ячейки внешней границе.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на внешней границе.
    @Override
    public boolean isBorder(int x, int y, int z)
    {
        var depth = depth();

        return (x | y | z) >= 0
                && x < _width
                && y < _height
                && z < depth
                && (x == 0 || x == _width - 1
                || y == 0 || y == _height - 1
                || z == 0 || z == depth - 1);
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// Угловые ячейки также считаются частью рёбер.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на ребре.
    @Override
    public boolean isEdge(int x, int y, int z)
    {
        var depth = depth();

        if ((x | y | z) < 0
                || x >= _width
                || y >= _height
                || z >= depth)
        {
            return false;
        }

        var borderX = x == 0 || x == _width - 1;
        var borderY = y == 0 || y == _height - 1;
        var borderZ = z == 0 || z == depth - 1;

        return (borderX && borderY)
                || (borderX && borderZ)
                || (borderY && borderZ);
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится в углу.
    @Override
    public boolean isCorner(int x, int y, int z)
    {
        return (x == 0 || x == _width - 1)
                && (y == 0 || y == _height - 1)
                && (z == 0 || z == depth() - 1);
    }

    /// Проверяет равенство размеров по всем осям.
    /// @return true, если матрица имеет форму куба.
    @Override
    public boolean isCube()
    {
        return _width == _height
                && (long)planeSize() * _width == _cells.length;
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DDouble other)
    {
        return _width == other._width
                && _height == other._height
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// Положительный и отрицательный нули считаются равными.
    /// @return true, если матрица нулевая.
    @Override
    public boolean isZero()
    {
        for (var value : _cells)
        {
            if (value != 0.0)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет близость всех ячеек к нулю.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если все значения близки к нулю.
    public boolean isZero(double epsilon)
    {
        checkEpsilon(epsilon);

        for (var value : _cells)
        {
            if (!(Math.abs(value) <= epsilon))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет равенство всех ячеек заданному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    public boolean isFilled(double value)
    {
        var bits = Double.doubleToLongBits(value);

        for (var cell : _cells)
        {
            if (Double.doubleToLongBits(cell) != bits)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет конечность всех значений.
    /// @return true, если матрица не содержит NaN и бесконечности.
    public boolean isFinite()
    {
        for (var value : _cells)
        {
            if (!Double.isFinite(value))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет наличие значений NaN.
    /// @return true, если хотя бы одна ячейка содержит NaN.
    public boolean hasNaN()
    {
        for (var value : _cells)
        {
            if (Double.isNaN(value))
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет наличие бесконечных значений.
    /// @return true, если хотя бы одна ячейка содержит бесконечность.
    public boolean hasInfinity()
    {
        for (var value : _cells)
        {
            if (Double.isInfinite(value))
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет зеркальную симметрию вдоль оси X.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricX()
    {
        return isSymmetricX(0.0);
    }

    /// Проверяет зеркальную симметрию вдоль оси X.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricX(double epsilon)
    {
        checkEpsilon(epsilon);

        var half = _width >> 1;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            for (var x = 0; x < half; x++)
            {
                if (approximatelyDifferent(
                        _cells[offset + x],
                        _cells[offset + _width - 1 - x],
                        epsilon))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси Y.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricY()
    {
        return isSymmetricY(0.0);
    }

    /// Проверяет зеркальную симметрию вдоль оси Y.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricY(double epsilon)
    {
        checkEpsilon(epsilon);

        var plane = planeSize();
        var half = _height >> 1;

        for (var offset = 0; offset < _cells.length; offset += plane)
        {
            for (var y = 0; y < half; y++)
            {
                var first = offset + y * _width;
                var second = offset + (_height - 1 - y) * _width;

                if (approximatelyDifferentRanges(
                        first, second, _width, epsilon))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси Z.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricZ()
    {
        return isSymmetricZ(0.0);
    }

    /// Проверяет зеркальную симметрию вдоль оси Z.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricZ(double epsilon)
    {
        checkEpsilon(epsilon);

        var depth = depth();
        var plane = planeSize();
        var half = depth >> 1;

        for (var z = 0; z < half; z++)
        {
            if (approximatelyDifferentRanges(
                    z * plane,
                    (depth - 1 - z) * plane,
                    plane,
                    epsilon))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к пространственно-диагональным.
    /// @return true, если все значения вне главной диагонали равны нулю.
    public boolean isDiagonal()
    {
        return isDiagonal(0.0);
    }

    /// Проверяет принадлежность матрицы к пространственно-диагональным.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если внедиагональные значения близки к нулю.
    public boolean isDiagonal(double epsilon)
    {
        checkEpsilon(epsilon);

        var depth = depth();
        var index = 0;

        for (var z = 0; z < depth; z++)
        {
            for (var y = 0; y < _height; y++)
            {
                for (var x = 0; x < _width; x++)
                {
                    var value = _cells[index++];

                    if ((x != y || y != z)
                            && !(Math.abs(value) <= epsilon))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Сравнивает матрицы с заданной абсолютной погрешностью.
    /// NaN не считается равным другому значению.
    /// @param other Сравниваемая матрица.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если размеры и значения совпадают.
    public boolean approximatelyEquals(
            Matrix3DDouble other,
            double epsilon)
    {
        checkEpsilon(epsilon);

        if (!sameSize(other))
        {
            return false;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            if (approximatelyDifferent(_cells[i], other._cells[i], epsilon))
            {
                return false;
            }
        }

        return true;
    }

    /// Выполняет линейную интерполяцию двух значений.
    /// Сохраняет конечные точки и учитывает переполнение разности.
    /// @param first Начальное значение.
    /// @param second Конечное значение.
    /// @param t Коэффициент интерполяции.
    /// @return Интерполированное значение.
    private static double lerpValue(double first, double second, double t)
    {
        if (t == 0.0)
        {
            return first;
        }

        if (t == 1.0)
        {
            return second;
        }

        if (first == second && Double.isFinite(t))
        {
            return first;
        }

        if (!Double.isFinite(first) || !Double.isFinite(second))
        {
            return (1.0 - t) * first + t * second;
        }

        var difference = second - first;

        if (Double.isFinite(difference))
        {
            return Math.fma(difference, t, first);
        }

        return Math.fma(
                second * 0.5 - first * 0.5,
                t,
                first * 0.5
        ) * 2.0;
    }

    /// Вычисляет индексы и коэффициенты интерполяции вдоль одной оси.
    /// @param sourceSize Размер исходной оси.
    /// @param targetSize Размер целевой оси.
    /// @param indices Массив исходных индексов.
    /// @param weights Массив коэффициентов интерполяции.
    private static void calculateSamplingAxis(
            int sourceSize,
            int targetSize,
            int[] indices,
            double[] weights)
    {
        var scale = targetSize > 1
                ? (sourceSize - 1.0) / (targetSize - 1)
                : 0.0;

        var offset = targetSize == 1
                ? (sourceSize - 1.0) * 0.5
                : 0.0;

        for (var i = 0; i < targetSize; i++)
        {
            var coordinate = targetSize > 1 && i == targetSize - 1
                    ? sourceSize - 1.0
                    : Math.min(
                    sourceSize - 1.0,
                    i * scale + offset
            );

            indices[i] = (int)coordinate;
            weights[i] = coordinate - indices[i];
        }
    }

    /// Сравнивает два значения с абсолютной погрешностью.
    /// @param first Первое значение.
    /// @param second Второе значение.
    /// @param epsilon Допустимая погрешность.
    /// @return true, если значения различаются.
    private static boolean approximatelyDifferent(
            double first,
            double second,
            double epsilon)
    {
        return first != second
                && !(Math.abs(first - second) <= epsilon);
    }

    /// Сравнивает два диапазона массива с абсолютной погрешностью.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param length Количество сравниваемых ячеек.
    /// @param epsilon Допустимая погрешность.
    /// @return true, если соответствующие значения различаются.
    private boolean approximatelyDifferentRanges(
            int first,
            int second,
            int length,
            double epsilon)
    {
        for (var i = 0; i < length; i++)
        {
            if (approximatelyDifferent(
                    _cells[first + i],
                    _cells[second + i],
                    epsilon))
            {
                return true;
            }
        }

        return false;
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
                Math.multiplyExact(width, height),
                depth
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
        if (y < 0 || y >= _height)
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата по оси Z.
    private void checkZ(int z)
    {
        if (z < 0 || (long)z * planeSize() >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid Z coordinate");
        }
    }

    /// Проверяет допустимость прямоугольной области.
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
    private void checkSize(Matrix3DDouble other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость диапазона значений.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    private static void checkRange(double min, double max)
    {
        if (!(min <= max))
        {
            throw new IllegalArgumentException("Invalid range");
        }
    }

    /// Проверяет допустимость конечного диапазона.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    private static void checkFiniteRange(double min, double max)
    {
        if (!Double.isFinite(min)
                || !Double.isFinite(max)
                || min > max)
        {
            throw new IllegalArgumentException("Invalid finite range");
        }
    }

    /// Проверяет допустимость абсолютной погрешности.
    /// @param epsilon Проверяемая погрешность.
    private static void checkEpsilon(double epsilon)
    {
        if (!Double.isFinite(epsilon) || epsilon < 0.0)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param array Проверяемый массив.
    /// @param offset Начальный индекс диапазона.
    /// @param length Длина диапазона.
    private static void checkArrayRange(
            double[] array,
            int offset,
            int length)
    {
        if (offset < 0 || length < 0 || offset > array.length - length)
        {
            throw new IndexOutOfBoundsException("Invalid array range");
        }
    }

    /// Сравнивает размеры и содержимое матриц.
    /// NaN совпадает с NaN, положительный и отрицательный нули различаются.
    /// @param other Сравниваемый объект.
    /// @return true, если матрицы идентичны по содержимому.
    @Override
    public boolean equals(Object other)
    {
        return this == other
                || other instanceof Matrix3DDouble matrix
                && sameSize(matrix)
                && Arrays.equals(_cells, matrix._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении содержимого.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        var result = _width;

        result = 31 * result + _height;
        result = 31 * result + Arrays.hashCode(_cells);

        return result;
    }

    /// Возвращает строковое представление матрицы.
    /// @return Строка с размерами и значениями ячеек.
    @Override
    public String toString()
    {
        var depth = depth();
        var builder = new StringBuilder();
        var index = 0;

        builder.append("Matrix3DDouble[")
                .append(_width)
                .append('x')
                .append(_height)
                .append('x')
                .append(depth)
                .append(']');

        for (var z = 0; z < depth; z++)
        {
            builder.append("\nZ = ").append(z);

            for (var y = 0; y < _height; y++)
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
