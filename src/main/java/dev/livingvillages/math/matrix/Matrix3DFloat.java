package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;
import java.util.Arrays;

/// Изменяемая трёхмерная матрица на основе одномерного массива float.
/// Ячейки располагаются последовательно вдоль осей X, Y и Z.
/// Ширина, высота, глубина и размер слоя хранятся отдельно.
/// Поддерживает арифметические, статистические и геометрические
/// операции, нормализацию, трилинейную интерполяцию,
/// работу с линиями, плоскостями и объёмными областями.
/// Вычисления выполняются с точностью чисел с плавающей точкой
/// одинарной точности с использованием double при необходимости.
@SuppressWarnings({"unused", "SuspiciousNameCombination", "SpellCheckingInspection"})
public final class Matrix3DFloat implements Matrix3D
{
    private final int _width;
    private final int _height;
    private final int _depth;
    private final int _layerSize;
    private final float[] _cells;

    /// Создаёт трёхмерную матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    public Matrix3DFloat(int width, int height, int depth)
    {
        _width = width;
        _height = height;
        _depth = depth;
        _layerSize = calculateLayerSize(width, height);
        _cells = new float[calculateLength(_layerSize, depth)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param value Начальное значение ячеек.
    public Matrix3DFloat(int width, int height, int depth, float value)
    {
        this(width, height, depth);

        if (Float.floatToRawIntBits(value) != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param cells Исходный массив значений.
    public Matrix3DFloat(int width, int height, int depth, float[] cells)
    {
        _width = width;
        _height = height;
        _depth = depth;
        _layerSize = calculateLayerSize(width, height);

        if (cells.length != calculateLength(_layerSize, depth))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix3DFloat(Matrix3DFloat other)
    {
        _width = other._width;
        _height = other._height;
        _depth = other._depth;
        _layerSize = other._layerSize;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix3DFloat(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix3DFloat(Vector3Int size, float value)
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

    /// Возвращает количество ячеек одного слоя XY.
    /// @return Площадь слоя.
    public int layerSize()
    {
        return _layerSize;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    @Override
    public Vector3Int size()
    {
        return new Vector3Int(_width, height(), depth());
    }

    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество ячеек.
    @Override
    public int length()
    {
        return _cells.length;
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
        return z * _layerSize + y * _width + x;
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

        return index % _layerSize / _width;
    }

    /// Возвращает координату Z по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Z.
    @Override
    public int z(int index)
    {
        checkIndex(index);

        return index / _layerSize;
    }

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
    @Override
    public Vector3Int position(int index)
    {
        checkIndex(index);

        var z = index / _layerSize;
        var remainder = index - z * _layerSize;
        var y = remainder / _width;
        var x = remainder - y * _width;

        return new Vector3Int(x, y, z);
    }

    /// Возвращает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public float get(int x, int y, int z)
    {
        return _cells[index(x, y, z)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public float get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение ячейки.
    public float get(int index)
    {
        return _cells[index];
    }

    /// Возвращает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Значение ячейки.
    public float getUnchecked(int x, int y, int z)
    {
        return _cells[indexUnchecked(x, y, z)];
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public float getOrDefault(int x, int y, int z, float defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public float getOrDefault(Vector3Int position, float defaultValue)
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
    public void set(int x, int y, int z, float value)
    {
        _cells[index(x, y, z)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector3Int position, float value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    public void set(int index, float value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, int z, float value)
    {
        _cells[indexUnchecked(x, y, z)] = value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, float value)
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
    public boolean trySet(Vector3Int position, float value)
    {
        return trySet(position.x(), position.y(), position.z(), value);
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public float getAndSet(int index, float value)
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
    public float getAndSet(int x, int y, int z, float value)
    {
        return getAndSet(index(x, y, z), value);
    }

    /// Прибавляет значение к одной ячейке.
    /// @param index Линейный индекс ячейки.
    /// @param value Прибавляемое значение.
    public void addAt(int index, float value)
    {
        _cells[index] += value;
    }

    /// Прибавляет значение к одной ячейке.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, int z, float value)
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

    /// Заполняет матрицу заданным значением.
    /// @param value Значение заполнения.
    public void fill(float value)
    {
        Arrays.fill(_cells, value);
    }

    /// Обнуляет все ячейки матрицы.
    @Override
    public void clear()
    {
        Arrays.fill(_cells, 0.0f);
    }

    /// Обнуляет одну ячейку.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    public void clear(int x, int y, int z)
    {
        _cells[index(x, y, z)] = 0.0f;
    }

    /// Заполняет линию вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineX(int y, int z, float value)
    {
        checkY(y);
        checkZ(z);

        var offset = z * _layerSize + y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, float value)
    {
        checkX(x);
        checkZ(z);

        var offset = z * _layerSize;
        var end = offset + _layerSize;

        for (var i = offset; i < end; i += _width)
        {
            _cells[i + x] = value;
        }
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, float value)
    {
        checkX(x);
        checkY(y);

        var offset = y * _width + x;

        for (var i = 0; i < _cells.length; i += _layerSize)
        {
            _cells[i + offset] = value;
        }
    }

    /// Заполняет плоскость XY.
    /// @param z Координата слоя по оси Z.
    /// @param value Значение заполнения.
    public void fillPlaneXY(int z, float value)
    {
        checkZ(z);

        var offset = z * _layerSize;

        Arrays.fill(_cells, offset, offset + _layerSize, value);
    }

    /// Заполняет плоскость XZ.
    /// @param y Координата слоя по оси Y.
    /// @param value Значение заполнения.
    public void fillPlaneXZ(int y, float value)
    {
        checkY(y);

        var rowOffset = y * _width;

        for (var offset = 0; offset < _cells.length; offset += _layerSize)
        {
            var start = offset + rowOffset;

            Arrays.fill(_cells, start, start + _width, value);
        }
    }

    /// Заполняет плоскость YZ.
    /// @param x Координата слоя по оси X.
    /// @param value Значение заполнения.
    public void fillPlaneYZ(int x, float value)
    {
        checkX(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную объёмную область.
    /// Использует непрерывное заполнение при совпадении размеров слоёв.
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
            float value)
    {
        checkRegion(x, y, z, width, height, depth);

        var offset = indexUnchecked(x, y, z);

        if (width == _width && height == height())
        {
            Arrays.fill(
                    _cells,
                    offset,
                    offset + _layerSize * depth,
                    value
            );

            return;
        }

        if (width == _width)
        {
            var length = width * height;

            for (var layer = 0; layer < depth; layer++)
            {
                var start = offset + layer * _layerSize;

                Arrays.fill(_cells, start, start + length, value);
            }

            return;
        }

        for (var layer = 0; layer < depth; layer++)
        {
            var layerOffset = offset + layer * _layerSize;

            for (var row = 0; row < height; row++)
            {
                var start = layerOffset + row * _width;

                Arrays.fill(_cells, start, start + width, value);
            }
        }
    }

    /// Заполняет объёмную область.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector3Int position,
            Vector3Int size,
            float value)
    {
        fillRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z(),
                value
        );
    }

    /// Обнуляет прямоугольную объёмную область.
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
        fillRegion(x, y, z, width, height, depth, 0.0f);
    }

    /// Заполняет внешнюю поверхность матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(float value)
    {
        var height = height();
        var depth = depth();

        if (_width <= 2 || height <= 2 || depth <= 2)
        {
            fill(value);

            return;
        }

        var lastLayer = _cells.length - _layerSize;

        Arrays.fill(_cells, 0, _layerSize, value);
        Arrays.fill(_cells, lastLayer, _cells.length, value);

        for (var offset = _layerSize; offset < lastLayer; offset += _layerSize)
        {
            var lastRow = offset + _layerSize - _width;

            Arrays.fill(_cells, offset, offset + _width, value);
            Arrays.fill(_cells, lastRow, lastRow + _width, value);

            for (var row = offset + _width; row < lastRow; row += _width)
            {
                _cells[row] = value;
                _cells[row + _width - 1] = value;
            }
        }
    }

    /// Заполняет восемь углов матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(float value)
    {
        var lastX = _width - 1;
        var lastY = _layerSize - _width;
        var lastZ = _cells.length - _layerSize;

        _cells[0] = value;
        _cells[lastX] = value;
        _cells[lastY] = value;
        _cells[lastY + lastX] = value;

        _cells[lastZ] = value;
        _cells[lastZ + lastX] = value;
        _cells[lastZ + lastY] = value;
        _cells[_cells.length - 1] = value;
    }

    /// Заполняет главную пространственную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(float value)
    {
        var count = Math.min(_width, Math.min(height(), depth()));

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
    public int replace(float oldValue, float newValue)
    {
        var bits = Float.floatToIntBits(oldValue);
        var count = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            if (Float.floatToIntBits(_cells[i]) == bits)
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
    public int replaceNonFinite(float value)
    {
        if (!Float.isFinite(value))
        {
            throw new IllegalArgumentException("Value must be finite");
        }

        var count = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            if (!Float.isFinite(_cells[i]))
            {
                _cells[i] = value;
                count++;
            }
        }

        return count;
    }

    /// Возвращает копию линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public float[] getLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var offset = z * _layerSize + y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает копию линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @return Массив значений линии.
    public float[] getLineY(int x, int z)
    {
        var result = new float[height()];

        copyLineY(x, z, result, 0);

        return result;
    }

    /// Возвращает копию линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Массив значений линии.
    public float[] getLineZ(int x, int y)
    {
        var result = new float[depth()];

        copyLineZ(x, y, result, 0);

        return result;
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineX(int y, int z, float[] destination, int offset)
    {
        checkY(y);
        checkZ(z);

        System.arraycopy(
                _cells,
                z * _layerSize + y * _width,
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
    public void copyLineY(int x, int z, float[] destination, int offset)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        checkArrayRange(destination, offset, height);

        var source = z * _layerSize + x;

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[source + y * _width];
        }
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineZ(int x, int y, float[] destination, int offset)
    {
        checkX(x);
        checkY(y);

        var depth = depth();

        checkArrayRange(destination, offset, depth);

        var source = y * _width + x;

        for (var z = 0; z < depth; z++)
        {
            destination[offset + z] = _cells[source + z * _layerSize];
        }
    }

    /// Заменяет значения линии вдоль оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineX(int y, int z, float[] values)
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
                z * _layerSize + y * _width,
                _width
        );
    }

    /// Заменяет значения линии вдоль оси Y.
    /// @param x Координата по оси X.
    /// @param z Координата по оси Z.
    /// @param values Новые значения линии.
    public void setLineY(int x, int z, float[] values)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        if (values.length != height)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var offset = z * _layerSize + x;

        for (var y = 0; y < height; y++)
        {
            _cells[offset + y * _width] = values[y];
        }
    }

    /// Заменяет значения линии вдоль оси Z.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param values Новые значения линии.
    public void setLineZ(int x, int y, float[] values)
    {
        checkX(x);
        checkY(y);

        var depth = depth();

        if (values.length != depth)
        {
            throw new IllegalArgumentException("Invalid line length");
        }

        var offset = y * _width + x;

        for (var z = 0; z < depth; z++)
        {
            _cells[offset + z * _layerSize] = values[z];
        }
    }

    /// Создаёт двумерную копию плоскости XY.
    /// @param z Координата слоя по оси Z.
    /// @return Двумерная матрица плоскости.
    public Matrix2DFloat getPlaneXY(int z)
    {
        checkZ(z);

        var result = new Matrix2DFloat(_width, height());

        result.copyFrom(_cells, z * _layerSize);

        return result;
    }

    /// Создаёт двумерную копию плоскости XZ.
    /// @param y Координата слоя по оси Y.
    /// @return Двумерная матрица плоскости.
    public Matrix2DFloat getPlaneXZ(int y)
    {
        checkY(y);

        var depth = depth();
        var result = new Matrix2DFloat(_width, depth);
        var rowOffset = y * _width;

        for (var z = 0; z < depth; z++)
        {
            var source = z * _layerSize + rowOffset;
            var target = z * _width;

            for (var x = 0; x < _width; x++)
            {
                result.set(target + x, _cells[source + x]);
            }
        }

        return result;
    }

    /// Создаёт двумерную копию плоскости YZ.
    /// @param x Координата слоя по оси X.
    /// @return Двумерная матрица плоскости.
    public Matrix2DFloat getPlaneYZ(int x)
    {
        checkX(x);

        var height = height();
        var depth = depth();
        var result = new Matrix2DFloat(height, depth);
        var target = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            result.set(target++, _cells[offset + x]);
        }

        return result;
    }

    /// Заменяет плоскость XY двумерной матрицей.
    /// @param z Координата слоя по оси Z.
    /// @param source Исходная двумерная матрица.
    public void setPlaneXY(int z, Matrix2DFloat source)
    {
        checkZ(z);

        if (source.width() != _width || source.height() != height())
        {
            throw new IllegalArgumentException("Plane size mismatch");
        }

        source.copyTo(_cells, z * _layerSize);
    }

    /// Заменяет плоскость XZ двумерной матрицей.
    /// @param y Координата слоя по оси Y.
    /// @param source Исходная двумерная матрица.
    public void setPlaneXZ(int y, Matrix2DFloat source)
    {
        checkY(y);

        var depth = depth();

        if (source.width() != _width || source.height() != depth)
        {
            throw new IllegalArgumentException("Plane size mismatch");
        }

        var offset = y * _width;

        for (var z = 0; z < depth; z++)
        {
            source.copyRow(z, _cells, z * _layerSize + offset);
        }
    }

    /// Заменяет плоскость YZ двумерной матрицей.
    /// @param x Координата слоя по оси X.
    /// @param source Исходная двумерная матрица.
    public void setPlaneYZ(int x, Matrix2DFloat source)
    {
        checkX(x);

        if (source.width() != height() || source.height() != depth())
        {
            throw new IllegalArgumentException("Plane size mismatch");
        }

        var index = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = source.get(index++);
        }
    }

    /// Обменивает две плоскости XY.
    /// @param first Координата Z первой плоскости.
    /// @param second Координата Z второй плоскости.
    public void swapPlanesXY(int first, int second)
    {
        checkZ(first);
        checkZ(second);

        if (first != second)
        {
            swapRanges(
                    first * _layerSize,
                    second * _layerSize,
                    _layerSize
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

        if (first == second)
        {
            return;
        }

        var firstOffset = first * _width;
        var secondOffset = second * _width;

        for (var offset = 0; offset < _cells.length; offset += _layerSize)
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
    /// @param value Прибавляемое значение.
    public void add(float value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += value;
        }
    }

    /// Покомпонентно складывает матрицы.
    /// @param other Прибавляемая матрица.
    public void add(Matrix3DFloat other)
    {
        checkSize(other);


        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += other._cells[i];
        }
    }

    /// Вычитает скаляр из всех ячеек.
    /// @param value Вычитаемое значение.
    public void subtract(float value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= value;
        }
    }

    /// Покомпонентно вычитает матрицы.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix3DFloat other)
    {
        checkSize(other);


        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= other._cells[i];
        }
    }

    /// Умножает все ячейки на скаляр.
    /// @param value Множитель.
    public void multiply(float value)
    {
        if (value == 1.0f)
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
    public void multiply(Matrix3DFloat other)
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
    public void divide(float value)
    {
        if (value == 1.0f)
        {
            return;
        }

        if (value == -1.0f)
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
    public void divide(Matrix3DFloat other)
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
    public void multiplyAdd(float multiplier, float offset)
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
            _cells[i] = 1.0f / _cells[i];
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
            _cells[i] = (float)Math.sqrt(_cells[i]);
        }
    }

    /// Возводит все значения в заданную степень.
    /// @param exponent Показатель степени.
    public void pow(float exponent)
    {
        if (exponent == 1.0f)
        {
            return;
        }

        if (exponent == 0.0f)
        {
            fill(1.0f);

            return;
        }

        if (exponent == 2.0f)
        {
            square();

            return;
        }

        if (exponent == -1.0f)
        {
            reciprocal();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)Math.pow(_cells[i], exponent);
        }
    }

    /// Округляет значения вниз до ближайшего целого.
    public void floor()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)Math.floor(_cells[i]);
        }
    }

    /// Округляет значения вверх до ближайшего целого.
    public void ceil()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)Math.ceil(_cells[i]);
        }
    }

    /// Округляет значения до ближайшего целого.
    /// При равном расстоянии выбирает чётное значение.
    public void round()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)Math.rint(_cells[i]);
        }
    }

    /// Ограничивает значения заданным диапазоном.
    /// Значения NaN сохраняются.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    public void clamp(float min, float max)
    {
        checkRange(min, max);

        if (min == 0.0f && max == 0.0f && Float.compare(min, max) > 0)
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
        clamp(0.0f, 1.0f);
    }

    /// Покомпонентно выбирает минимальные значения.
    /// @param other Сравниваемая матрица.
    public void min(Matrix3DFloat other)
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
    public void max(Matrix3DFloat other)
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
    public void lerp(Matrix3DFloat other, float t)
    {
        checkSize(other);

        if (t == 0.0f)
        {
            return;
        }

        if (t == 1.0f)
        {
            copyFrom(other);

            return;
        }


        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)lerpValue(_cells[i], other._cells[i], t);
        }
    }

    /// Создаёт результат линейной интерполяции двух матриц.
    /// @param first Начальная матрица.
    /// @param second Конечная матрица.
    /// @param t Коэффициент интерполяции.
    /// @return Новая матрица.
    public static Matrix3DFloat lerp(
            Matrix3DFloat first,
            Matrix3DFloat second,
            float t)
    {
        var result = first.copy();

        result.lerp(second, t);

        return result;
    }

    /// Выполняет трилинейную интерполяцию восьми соседних ячеек.
    /// Промежуточные вычисления выполняются в double.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Интерполированное значение.
    public float sampleTrilinear(float x, float y, float z)
    {
        var height = height();
        var depth = depth();

        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height - 1.0
                && z >= 0.0 && z <= depth - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return sampleTrilinearUnchecked(x, y, z, height, depth);
    }

    /// Выполняет трилинейную интерполяцию с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Интерполированное значение.
    public float sampleTrilinearClamped(float x, float y, float z)
    {
        if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var height = height();
        var depth = depth();

        return sampleTrilinearUnchecked(
                Math.clamp(x, 0.0, _width - 1.0),
                Math.clamp(y, 0.0, height - 1.0),
                Math.clamp(z, 0.0, depth - 1.0),
                height,
                depth
        );
    }

    /// Выполняет трилинейную интерполяцию без проверки координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @param height Высота матрицы.
    /// @param depth Глубина матрицы.
    /// @return Интерполированное значение.
    private float sampleTrilinearUnchecked(
            double x, double y, double z,
            int height, int depth)
    {
        var x0 = (int)x;
        var y0 = (int)y;
        var z0 = (int)z;

        var x1 = Math.min(x0 + 1, _width - 1);
        var y1 = Math.min(y0 + 1, height - 1);
        var z1 = Math.min(z0 + 1, depth - 1);

        var tx = x - x0;
        var ty = y - y0;
        var tz = z - z0;

        var offset00 = z0 * _layerSize + y0 * _width;
        var offset01 = z0 * _layerSize + y1 * _width;
        var offset10 = z1 * _layerSize + y0 * _width;
        var offset11 = z1 * _layerSize + y1 * _width;

        var c00 = lerpValue(
                _cells[offset00 + x0],
                _cells[offset00 + x1],
                tx
        );

        var c01 = lerpValue(
                _cells[offset01 + x0],
                _cells[offset01 + x1],
                tx
        );

        var c10 = lerpValue(
                _cells[offset10 + x0],
                _cells[offset10 + x1],
                tx
        );

        var c11 = lerpValue(
                _cells[offset11 + x0],
                _cells[offset11 + x1],
                tx
        );

        var c0 = lerpValue(c00, c01, ty);
        var c1 = lerpValue(c10, c11, ty);

        return (float)lerpValue(c0, c1, tz);
    }

    /// Переносит значения из одного диапазона в другой.
    /// Значения вне исходного диапазона экстраполируются.
    /// @param sourceMin Минимум исходного диапазона.
    /// @param sourceMax Максимум исходного диапазона.
    /// @param targetMin Минимум целевого диапазона.
    /// @param targetMax Максимум целевого диапазона.
    public void remap(
            float sourceMin,
            float sourceMax,
            float targetMin,
            float targetMax)
    {
        checkFiniteRange(sourceMin, sourceMax);
        checkFiniteRange(targetMin, targetMax);

        if (sourceMin == sourceMax)
        {
            throw new IllegalArgumentException("Empty source range");
        }

        var scale = ((double)targetMax - targetMin)
                / ((double)sourceMax - sourceMin);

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
                _cells[i] = (float)Math.fma(
                        (double)value - sourceMin,
                        scale,
                        targetMin
                );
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

        if (!Float.isFinite(min))
        {
            throw new IllegalStateException("Matrix contains non-finite values");
        }

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Float.isFinite(value))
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

        if (min == 0.0f && max == 1.0f)
        {
            return;
        }

        var inverseRange = 1.0 / ((double)max - min);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)(((double)_cells[i] - min) * inverseRange);
        }
    }

    /// Нормализует матрицу по евклидовой норме.
    /// Нулевая матрица остаётся неизменной.
    /// Матрица должна содержать только конечные значения.
    public void normalizeL2()
    {
        var squared = normSquared();

        if (!Double.isFinite(squared))
        {
            throw new IllegalStateException("Matrix contains non-finite values");
        }

        if (squared == 0.0 || squared == 1.0)
        {
            return;
        }

        var inverseLength = 1.0 / Math.sqrt(squared);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (float)(_cells[i] * inverseLength);
        }
    }

    /// Возвращает минимальное значение.
    /// Возвращает NaN при наличии NaN в матрице.
    /// @return Минимальное значение матрицы.
    public float min()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.min(result, _cells[i]);
        }

        return result;
    }

    /// Возвращает максимальное значение.
    /// Возвращает NaN при наличии NaN в матрице.
    /// @return Максимальное значение матрицы.
    public float max()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.max(result, _cells[i]);
        }

        return result;
    }

    /// Вычисляет сумму значений.
    /// Использует промежуточное накопление в double.
    /// @return Сумма всех ячеек.
    public double sum()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            result += value;
        }

        return result;
    }

    /// Вычисляет среднее арифметическое.
    /// @return Среднее значение ячеек.
    public double average()
    {
        return sum() / _cells.length;
    }

    /// Вычисляет генеральную дисперсию значений.
    /// Использует двухпроходный алгоритм с накоплением в double.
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

    /// Вычисляет стандартное отклонение.
    /// @return Квадратный корень из дисперсии.
    public double standardDeviation()
    {
        return Math.sqrt(variance());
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
        var result = 0.0;

        for (var value : _cells)
        {
            result += (double)value * value;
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
    /// @param other Матрица множителей.
    /// @return Сумма произведений соответствующих ячеек.
    public double dot(Matrix3DFloat other)
    {
        checkSize(other);

        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += (double)_cells[i] * other._cells[i];
        }

        return result;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма квадратов разностей ячеек.
    public double distanceSquared(Matrix3DFloat other)
    {
        checkSize(other);

        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = (double)_cells[i] - other._cells[i];

            result += difference * difference;
        }

        return result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Расстояние между матрицами.
    public double distance(Matrix3DFloat other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Подсчитывает ячейки с заданным значением.
    /// NaN совпадает с NaN, положительный и отрицательный нули различаются.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(float value)
    {
        var bits = Float.floatToIntBits(value);
        var result = 0;

        for (var cell : _cells)
        {
            if (Float.floatToIntBits(cell) == bits)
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
            if (value != 0.0f)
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
            if (Float.isFinite(value))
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
    public int countInRange(float min, float max)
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
    public int[] histogram(float min, float max, int bins)
    {
        checkFiniteRange(min, max);

        if (min == max || bins <= 0)
        {
            throw new IllegalArgumentException("Invalid histogram parameters");
        }

        var result = new int[bins];
        var scale = bins / ((double)max - min);

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                var index = (int)(((double)value - min) * scale);

                result[Math.min(index, bins - 1)]++;
            }
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(float value)
    {
        var bits = Float.floatToIntBits(value);

        for (var i = 0; i < _cells.length; i++)
        {
            if (Float.floatToIntBits(_cells[i]) == bits)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит последнее вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int lastIndexOf(float value)
    {
        var bits = Float.floatToIntBits(value);

        for (var i = _cells.length - 1; i >= 0; i--)
        {
            if (Float.floatToIntBits(_cells[i]) == bits)
            {
                return i;
            }
        }

        return -1;
    }

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector3Int find(float value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(float value)
    {
        return indexOf(value) >= 0;
    }

    /// Находит индекс минимального значения.
    /// NaN игнорируется.
    /// @return Индекс первого минимума или -1, если все значения NaN.
    public int indexOfMin()
    {
        var index = -1;
        var result = Float.POSITIVE_INFINITY;

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Float.isNaN(value) && (index < 0 || value < result))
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
        var result = Float.NEGATIVE_INFINITY;

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (!Float.isNaN(value) && (index < 0 || value > result))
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
        var height = height();
        var half = height >> 1;

        for (var offset = 0; offset < _cells.length; offset += _layerSize)
        {
            for (var y = 0; y < half; y++)
            {
                swapRanges(
                        offset + y * _width,
                        offset + (height - 1 - y) * _width,
                        _width
                );
            }
        }
    }

    /// Инвертирует координаты ячеек по оси Z.
    public void flipZ()
    {
        var depth = depth();
        var half = depth >> 1;

        for (var z = 0; z < half; z++)
        {
            swapRanges(
                    z * _layerSize,
                    (depth - 1 - z) * _layerSize,
                    _layerSize
            );
        }
    }

    /// Создаёт матрицу с переставленными осями X и Y.
    /// @return Новая матрица.
    public Matrix3DFloat transposeXY()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(height, _width, depth);

        for (var layer = 0; layer < _cells.length; layer += _layerSize)
        {
            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[layer + x * height + y] = _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями X и Z.
    /// @return Новая матрица.
    public Matrix3DFloat transposeXZ()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(depth, height, _width);

        for (var z = 0; z < depth; z++)
        {
            var layer = z * _layerSize;

            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;
                var targetOffset = y * depth + z;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[x * result._layerSize + targetOffset] =
                            _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу с переставленными осями Y и Z.
    /// Использует копирование непрерывных линий X.
    /// @return Новая матрица.
    public Matrix3DFloat transposeYZ()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(_width, depth, height);

        for (var z = 0; z < depth; z++)
        {
            var sourceOffset = z * _layerSize;
            var targetOffset = z * _width;

            for (var y = 0; y < height; y++)
            {
                System.arraycopy(
                        _cells,
                        sourceOffset + y * _width,
                        result._cells,
                        y * result._layerSize + targetOffset,
                        _width
                );
            }
        }

        return result;
    }

    /// Переставляет оси X и Y без выделения массива.
    /// Размеры осей X и Y должны совпадать.
    public void transposeXYInPlace()
    {
        if (_width != height())
        {
            throw new IllegalStateException("Axis dimensions must match");
        }

        for (var layer = 0; layer < _cells.length; layer += _layerSize)
        {
            for (var y = 0; y < _width; y++)
            {
                var offset = layer + y * _width;

                for (var x = y + 1; x < _width; x++)
                {
                    swap(offset + x, layer + x * _width + y);
                }
            }
        }
    }

    /// Переставляет оси X и Z без выделения массива.
    /// Размеры осей X и Z должны совпадать.
    public void transposeXZInPlace()
    {
        if (_width != depth())
        {
            throw new IllegalStateException("Axis dimensions must match");
        }

        var height = height();

        for (var z = 0; z < _width; z++)
        {
            var layer = z * _layerSize;

            for (var y = 0; y < height; y++)
            {
                var offset = y * _width;

                for (var x = z + 1; x < _width; x++)
                {
                    swap(
                            layer + offset + x,
                            x * _layerSize + offset + z
                    );
                }
            }
        }
    }

    /// Переставляет оси Y и Z без выделения массива.
    /// Размеры осей Y и Z должны совпадать.
    public void transposeYZInPlace()
    {
        var height = height();

        if (height != depth())
        {
            throw new IllegalStateException("Axis dimensions must match");
        }

        for (var z = 0; z < height; z++)
        {
            var layer = z * _layerSize;

            for (var y = z + 1; y < height; y++)
            {
                swapRanges(
                        layer + y * _width,
                        y * _layerSize + z * _width,
                        _width
                );
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг X.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateX90()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(_width, depth, height);

        for (var z = 0; z < depth; z++)
        {
            var sourceOffset = z * _layerSize;
            var targetY = (depth - 1 - z) * _width;

            for (var y = 0; y < height; y++)
            {
                System.arraycopy(
                        _cells,
                        sourceOffset + y * _width,
                        result._cells,
                        y * result._layerSize + targetY,
                        _width
                );
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг Y.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateY90()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(depth, height, _width);

        for (var z = 0; z < depth; z++)
        {
            var layer = z * _layerSize;

            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;
                var targetOffset = y * depth + z;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[(_width - 1 - x) * result._layerSize
                            + targetOffset] = _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов вокруг Z.
    /// Использует правостороннюю систему координат.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateZ90()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(height, _width, depth);

        for (var layer = 0; layer < _cells.length; layer += _layerSize)
        {
            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;
                var targetX = height - 1 - y;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[layer + x * height + targetX] =
                            _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов вокруг X.
    /// Не выделяет дополнительный массив.
    public void rotateX180()
    {
        flipY();
        flipZ();
    }

    /// Поворачивает матрицу на 180 градусов вокруг Y.
    /// Не выделяет дополнительный массив.
    public void rotateY180()
    {
        flipX();
        flipZ();
    }

    /// Поворачивает матрицу на 180 градусов вокруг Z.
    /// Не выделяет дополнительный массив.
    public void rotateZ180()
    {
        for (var offset = 0; offset < _cells.length; offset += _layerSize)
        {
            reverseRange(offset, _layerSize);
        }
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг X.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateX270()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(_width, depth, height);

        for (var z = 0; z < depth; z++)
        {
            var sourceOffset = z * _layerSize;
            var targetY = z * _width;

            for (var y = 0; y < height; y++)
            {
                System.arraycopy(
                        _cells,
                        sourceOffset + y * _width,
                        result._cells,
                        (height - 1 - y) * result._layerSize + targetY,
                        _width
                );
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг Y.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateY270()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(depth, height, _width);

        for (var z = 0; z < depth; z++)
        {
            var layer = z * _layerSize;
            var targetX = depth - 1 - z;

            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;
                var targetOffset = y * depth + targetX;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[x * result._layerSize + targetOffset] =
                            _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов вокруг Z.
    /// @return Повёрнутая матрица.
    public Matrix3DFloat rotateZ270()
    {
        var height = height();
        var depth = depth();
        var result = new Matrix3DFloat(height, _width, depth);

        for (var layer = 0; layer < _cells.length; layer += _layerSize)
        {
            for (var y = 0; y < height; y++)
            {
                var offset = layer + y * _width;

                for (var x = 0; x < _width; x++)
                {
                    result._cells[layer + (_width - 1 - x) * height + y] =
                            _cells[offset + x];
                }
            }
        }

        return result;
    }

    /// Поворачивает матрицу на +90 градусов вокруг X без выделения массива.
    /// Размеры осей Y и Z должны совпадать.
    public void rotateX90InPlace()
    {
        transposeYZInPlace();
        flipY();
    }

    /// Поворачивает матрицу на +90 градусов вокруг Y без выделения массива.
    /// Размеры осей X и Z должны совпадать.
    public void rotateY90InPlace()
    {
        transposeXZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на +90 градусов вокруг Z без выделения массива.
    /// Размеры осей X и Y должны совпадать.
    public void rotateZ90InPlace()
    {
        transposeXYInPlace();
        flipX();
    }

    /// Поворачивает матрицу на -90 градусов вокруг X без выделения массива.
    /// Размеры осей Y и Z должны совпадать.
    public void rotateX270InPlace()
    {
        transposeYZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на -90 градусов вокруг Y без выделения массива.
    /// Размеры осей X и Z должны совпадать.
    public void rotateY270InPlace()
    {
        transposeXZInPlace();
        flipX();
    }

    /// Поворачивает матрицу на -90 градусов вокруг Z без выделения массива.
    /// Размеры осей X и Y должны совпадать.
    public void rotateZ270InPlace()
    {
        transposeXYInPlace();
        flipY();
    }

    /// Инвертирует координаты по всем трём осям.
    public void reverse()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix3DFloat copy()
    {
        return new Matrix3DFloat(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix3DFloat other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(other._cells, 0, _cells, 0, _cells.length);
        }
    }

    /// Создаёт копию прямоугольной объёмной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Матрица выбранной области.
    public Matrix3DFloat subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DFloat(width, height, depth);

        result.copyRegionUnchecked(
                this,
                x, y, z,
                0, 0, 0,
                width, height, depth
        );

        return result;
    }

    /// Создаёт копию прямоугольной объёмной области.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return Матрица выбранной области.
    public Matrix3DFloat subMatrix(Vector3Int position, Vector3Int size)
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
    public void paste(Matrix3DFloat source, int x, int y, int z)
    {
        copyRegion(
                source,
                0, 0, 0,
                x, y, z,
                source._width,
                source.height(),
                source.depth()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix3DFloat source, Vector3Int position)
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
            Matrix3DFloat source,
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
            Matrix3DFloat source,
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

    /// Копирует область без проверки границ.
    /// Использует непрерывное копирование слоёв или строк.
    /// При перекрытии областей выбирает безопасное направление копирования.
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
            Matrix3DFloat source,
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

        var fullWidth = width == _width && width == source._width;

        if (fullWidth
                && height == height()
                && height == source.height())
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset,
                    _cells,
                    targetOffset,
                    _layerSize * depth
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;

        var firstZ = reverse ? depth - 1 : 0;
        var endZ = reverse ? -1 : depth;
        var step = reverse ? -1 : 1;

        if (fullWidth)
        {
            var length = width * height;

            for (var z = firstZ; z != endZ; z += step)
            {
                System.arraycopy(
                        source._cells,
                        sourceOffset + z * source._layerSize,
                        _cells,
                        targetOffset + z * _layerSize,
                        length
                );
            }

            return;
        }

        var firstY = reverse ? height - 1 : 0;
        var endY = reverse ? -1 : height;

        for (var z = firstZ; z != endZ; z += step)
        {
            var sourceLayer = sourceOffset + z * source._layerSize;
            var targetLayer = targetOffset + z * _layerSize;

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
    public Matrix3DFloat resize(int width, int height, int depth)
    {
        return resize(width, height, depth, 0.0f);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix3DFloat resize(
            int width,
            int height,
            int depth,
            float defaultValue)
    {
        var result = new Matrix3DFloat(width, height, depth, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0, 0,
                0, 0, 0,
                Math.min(_width, width),
                Math.min(height(), height),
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
    public Matrix3DFloat resample(int width, int height, int depth)
    {
        var result = new Matrix3DFloat(width, height, depth);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        var sourceHeight = height();
        var sourceDepth = depth();

        var scaleX = width > 1
                ? (_width - 1.0) / (width - 1)
                : 0.0;

        var scaleY = height > 1
                ? (sourceHeight - 1.0) / (height - 1)
                : 0.0;

        var scaleZ = depth > 1
                ? (sourceDepth - 1.0) / (depth - 1)
                : 0.0;

        var offsetX = width == 1 ? (_width - 1.0) * 0.5 : 0.0;
        var offsetY = height == 1 ? (sourceHeight - 1.0) * 0.5 : 0.0;
        var offsetZ = depth == 1 ? (sourceDepth - 1.0) * 0.5 : 0.0;

        var xIndices = new int[width];
        var xWeights = new double[width];

        for (var x = 0; x < width; x++)
        {
            var sourceX = Math.min(
                    _width - 1.0,
                    x * scaleX + offsetX
            );

            xIndices[x] = (int)sourceX;
            xWeights[x] = sourceX - xIndices[x];
        }

        var targetIndex = 0;

        for (var z = 0; z < depth; z++)
        {
            var sourceZ = Math.min(
                    sourceDepth - 1.0,
                    z * scaleZ + offsetZ
            );

            var z0 = (int)sourceZ;
            var z1 = Math.min(z0 + 1, sourceDepth - 1);
            var tz = sourceZ - z0;

            var layer0 = z0 * _layerSize;
            var layer1 = z1 * _layerSize;

            for (var y = 0; y < height; y++)
            {
                var sourceY = Math.min(
                        sourceHeight - 1.0,
                        y * scaleY + offsetY
                );

                var y0 = (int)sourceY;
                var y1 = Math.min(y0 + 1, sourceHeight - 1);
                var ty = sourceY - y0;

                var offset00 = layer0 + y0 * _width;
                var offset01 = layer0 + y1 * _width;
                var offset10 = layer1 + y0 * _width;
                var offset11 = layer1 + y1 * _width;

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

                    var c01 = lerpValue(
                            _cells[offset01 + x0],
                            _cells[offset01 + x1],
                            tx
                    );

                    var c10 = lerpValue(
                            _cells[offset10 + x0],
                            _cells[offset10 + x1],
                            tx
                    );

                    var c11 = lerpValue(
                            _cells[offset11 + x0],
                            _cells[offset11 + x1],
                            tx
                    );

                    var c0 = lerpValue(c00, c01, ty);
                    var c1 = lerpValue(c10, c11, ty);

                    result._cells[targetIndex++] = (float)lerpValue(c0, c1, tz);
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
    public Matrix3DFloat reshape(int width, int height, int depth)
    {
        return new Matrix3DFloat(width, height, depth, _cells);
    }

    /// Преобразует матрицу в Matrix3DByte.
    /// Использует стандартное сужающее преобразование Java.
    /// @return Новая матрица с компонентами byte.
    public Matrix3DByte toMatrix3DByte()
    {
        var result = new Matrix3DByte(_width, height(), depth());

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
        var result = new Matrix3DShort(_width, height(), depth());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (short)_cells[i]);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix3DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами float.
    public static Matrix3DFloat fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DFloat(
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
    public static Matrix3DFloat fromMatrix3DByteUnsigned(Matrix3DByte source)
    {
        var result = new Matrix3DFloat(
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
    /// @return Новая матрица с компонентами float.
    public static Matrix3DFloat fromMatrix3DShort(Matrix3DShort source)
    {
        var result = new Matrix3DFloat(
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
    public static Matrix3DFloat fromMatrix3DShortUnsigned(Matrix3DShort source)
    {
        var result = new Matrix3DFloat(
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

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Y, Z.
    public float[] toArray()
    {
        return _cells.clone();
    }

    /// Преобразует значения в массив double.
    /// @return Независимый массив повышенной точности.
    public double[] toDoubleArray()
    {
        var result = new double[_cells.length];

        for (var i = 0; i < _cells.length; i++)
        {
            result[i] = _cells[i];
        }

        return result;
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(float[] destination, int offset)
    {
        System.arraycopy(_cells, 0, destination, offset, _cells.length);
    }

    /// Заменяет содержимое матрицы значениями массива.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(float[] source, int offset)
    {
        System.arraycopy(source, offset, _cells, 0, _cells.length);
    }

    /// Создаёт трёхмерный массив в формате [z][y][x].
    /// @return Независимый трёхмерный массив.
    public float[][][] toArray3D()
    {
        var height = height();
        var depth = depth();
        var result = new float[depth][height][_width];

        for (var z = 0; z < depth; z++)
        {
            var layer = z * _layerSize;

            for (var y = 0; y < height; y++)
            {
                System.arraycopy(
                        _cells,
                        layer + y * _width,
                        result[z][y],
                        0,
                        _width
                );
            }
        }

        return result;
    }

    /// Создаёт матрицу из массива формата [z][y][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая матрица.
    public static Matrix3DFloat fromArray(float[][][] values)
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

        var result = new Matrix3DFloat(width, height, depth);

        for (var z = 0; z < depth; z++)
        {
            var layer = values[z];

            if (layer.length != height)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            var offset = z * result._layerSize;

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
                        offset + y * width,
                        width
                );
            }
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// Не выполняет деление для вычисления высоты и глубины.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если координаты допустимы.
    @Override
    public boolean contains(int x, int y, int z)
    {
        return (x | y | z) >= 0
                && x < _width
                && (long)y * _width < _layerSize
                && (long)z * _layerSize < _cells.length;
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

    /// Проверяет принадлежность объёмной области матрице.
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
                && z <= depth() - depth;
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param z Координата по оси Z.
    /// @return true, если ячейка находится на поверхности.
    @Override
    public boolean isBorder(int x, int y, int z)
    {
        var height = height();
        var depth = depth();

        return (x | y | z) >= 0
                && x < _width
                && y < height
                && z < depth
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1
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
        if (!contains(x, y, z))
        {
            return false;
        }

        var borderX = x == 0 || x == _width - 1;
        var borderY = y == 0 || y == height() - 1;
        var borderZ = z == 0 || z == depth() - 1;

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
                && (y == 0 || y == height() - 1)
                && (z == 0 || z == depth() - 1);
    }

    /// Проверяет равенство размеров по всем трём осям.
    /// @return true, если матрица кубическая.
    @Override
    public boolean isCube()
    {
        return (long)_width * _width == _layerSize
                && (long)_layerSize * _width == _cells.length;
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DFloat other)
    {
        return _width == other._width
                && _layerSize == other._layerSize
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
            if (value != 0.0f)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет близость всех ячеек к нулю.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если все значения близки к нулю.
    public boolean isZero(float epsilon)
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
    public boolean isFilled(float value)
    {
        var bits = Float.floatToIntBits(value);

        for (var cell : _cells)
        {
            if (Float.floatToIntBits(cell) != bits)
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
            if (!Float.isFinite(value))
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
            if (Float.isNaN(value))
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
            if (Float.isInfinite(value))
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет симметричность относительно перестановки осей X и Y.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricXY()
    {
        return isSymmetricXY(0.0f);
    }

    /// Проверяет симметричность относительно перестановки осей X и Y.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricXY(float epsilon)
    {
        checkEpsilon(epsilon);

        if (_width != height())
        {
            return false;
        }

        for (var layer = 0; layer < _cells.length; layer += _layerSize)
        {
            for (var y = 0; y < _width; y++)
            {
                var offset = layer + y * _width;

                for (var x = y; x < _width; x++)
                {
                    if (approximatelyDifferent(
                            _cells[offset + x],
                            _cells[layer + x * _width + y],
                            epsilon))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметричность относительно перестановки осей X и Z.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricXZ()
    {
        return isSymmetricXZ(0.0f);
    }

    /// Проверяет симметричность относительно перестановки осей X и Z.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricXZ(float epsilon)
    {
        checkEpsilon(epsilon);

        if (_width != depth())
        {
            return false;
        }

        var height = height();

        for (var z = 0; z < _width; z++)
        {
            var layer = z * _layerSize;

            for (var y = 0; y < height; y++)
            {
                var offset = y * _width;

                for (var x = z; x < _width; x++)
                {
                    if (approximatelyDifferent(
                            _cells[layer + offset + x],
                            _cells[x * _layerSize + offset + z],
                            epsilon))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметричность относительно перестановки осей Y и Z.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricYZ()
    {
        return isSymmetricYZ(0.0f);
    }

    /// Проверяет симметричность относительно перестановки осей Y и Z.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetricYZ(float epsilon)
    {
        checkEpsilon(epsilon);

        var height = height();

        if (height != depth())
        {
            return false;
        }

        for (var z = 0; z < height; z++)
        {
            for (var y = z; y < height; y++)
            {
                var first = z * _layerSize + y * _width;
                var second = y * _layerSize + z * _width;

                for (var x = 0; x < _width; x++)
                {
                    if (approximatelyDifferent(
                            _cells[first + x],
                            _cells[second + x],
                            epsilon))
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
            Matrix3DFloat other,
            float epsilon)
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
    /// Сохраняет точные значения в конечных точках интерполяции.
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

        return Math.fma(second - first, t, first);
    }

    /// Сравнивает два значения с абсолютной погрешностью.
    /// @param first Первое значение.
    /// @param second Второе значение.
    /// @param epsilon Допустимая погрешность.
    /// @return true, если значения различаются.
    private static boolean approximatelyDifferent(
            float first,
            float second,
            float epsilon)
    {
        return !(first == second
                || Math.abs((double)first - second) <= epsilon);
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

    /// Вычисляет количество ячеек слоя XY.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @return Количество ячеек слоя.
    /// @throws IllegalArgumentException Если размеры неположительные.
    /// @throws ArithmeticException Если произведение превышает диапазон int.
    private static int calculateLayerSize(int width, int height)
    {
        if (width <= 0 || height <= 0)
        {
            throw new IllegalArgumentException("Invalid matrix dimensions");
        }

        return Math.multiplyExact(width, height);
    }

    /// Вычисляет общее количество ячеек матрицы.
    /// @param layerSize Количество ячеек слоя.
    /// @param depth Глубина матрицы.
    /// @return Количество ячеек матрицы.
    /// @throws IllegalArgumentException Если глубина неположительная.
    /// @throws ArithmeticException Если произведение превышает диапазон int.
    private static int calculateLength(int layerSize, int depth)
    {
        if (depth <= 0)
        {
            throw new IllegalArgumentException("Invalid matrix dimensions");
        }

        return Math.multiplyExact(layerSize, depth);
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
        if (y < 0 || (long)y * _width >= _layerSize)
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата по оси Z.
    private void checkZ(int z)
    {
        if (z < 0 || (long)z * _layerSize >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid Z coordinate");
        }
    }

    /// Проверяет допустимость прямоугольной объёмной области.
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
    private void checkSize(Matrix3DFloat other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость диапазона значений.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    private static void checkRange(float min, float max)
    {
        if (!(min <= max))
        {
            throw new IllegalArgumentException("Invalid range");
        }
    }

    /// Проверяет допустимость конечного диапазона.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
    private static void checkFiniteRange(float min, float max)
    {
        if (!Float.isFinite(min)
                || !Float.isFinite(max)
                || min > max)
        {
            throw new IllegalArgumentException("Invalid finite range");
        }
    }

    /// Проверяет допустимость абсолютной погрешности.
    /// @param epsilon Проверяемая погрешность.
    private static void checkEpsilon(float epsilon)
    {
        if (!Float.isFinite(epsilon) || epsilon < 0.0f)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param array Проверяемый массив.
    /// @param offset Начальный индекс диапазона.
    /// @param length Длина диапазона.
    private static void checkArrayRange(
            float[] array,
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
                || other instanceof Matrix3DFloat matrix
                && sameSize(matrix)
                && Arrays.equals(_cells, matrix._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении содержимого.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        var result = 31 * _width + _layerSize;

        return 31 * result + Arrays.hashCode(_cells);
    }

    /// Возвращает строковое представление матрицы.
    /// @return Строка с размерами и значениями ячеек.
    @Override
    public String toString()
    {
        var height = height();
        var depth = depth();
        var builder = new StringBuilder();
        var index = 0;

        builder.append("Matrix3DFloat[")
                .append(_width)
                .append('x')
                .append(height)
                .append('x')
                .append(depth)
                .append(']');

        for (var z = 0; z < depth; z++)
        {
            builder.append("\nZ=").append(z);

            for (var y = 0; y < height; y++)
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
