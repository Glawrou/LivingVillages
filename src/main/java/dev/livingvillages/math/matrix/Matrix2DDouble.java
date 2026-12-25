package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная матрица на основе одномерного массива double.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Высота вычисляется по длине массива и ширине матрицы.
/// Поддерживает арифметические, статистические и геометрические
/// операции, нормализацию, интерполяцию и работу с областями.
/// Использует числа с плавающей точкой двойной точности.
@SuppressWarnings({"unused", "SuspiciousNameCombination", "SpellCheckingInspection"})
public final class Matrix2DDouble implements Matrix2D
{
    private final int _width;
    private final double[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DDouble(int width, int height)
    {
        _cells = new double[calculateLength(width, height)];
        _width = width;
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DDouble(int width, int height, double value)
    {
        this(width, height);

        if (Double.doubleToRawLongBits(value) != 0L)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param cells Исходный массив значений.
    public Matrix2DDouble(int width, int height, double[] cells)
    {
        if (cells.length != calculateLength(width, height))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _width = width;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix2DDouble(Matrix2DDouble other)
    {
        _width = other._width;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DDouble(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DDouble(Vector2Int size, double value)
    {
        this(size.x(), size.y(), value);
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
        return _cells.length / _width;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    @Override
    public Vector2Int size()
    {
        return new Vector2Int(_width, height());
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
    /// @return Линейный индекс ячейки.
    @Override
    public int index(int x, int y)
    {
        checkBounds(x, y);

        return indexUnchecked(x, y);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Координаты ячейки.
    /// @return Линейный индекс ячейки.
    @Override
    public int index(Vector2Int position)
    {
        return index(position.x(), position.y());
    }

    /// Преобразует координаты в индекс без проверки границ.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Линейный индекс ячейки.
    @Override
    public int indexUnchecked(int x, int y)
    {
        return y * _width + x;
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

        return index / _width;
    }

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
    @Override
    public Vector2Int position(int index)
    {
        checkIndex(index);

        var y = index / _width;

        return new Vector2Int(index - y * _width, y);
    }

    /// Возвращает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение ячейки.
    public double get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public double get(Vector2Int position)
    {
        return get(position.x(), position.y());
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
    /// @return Значение ячейки.
    public double getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public double getOrDefault(int x, int y, double defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public double getOrDefault(Vector2Int position, double defaultValue)
    {
        return getOrDefault(position.x(), position.y(), defaultValue);
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void set(int x, int y, double value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector2Int position, double value)
    {
        set(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, double value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, double value)
    {
        if (!contains(x, y))
        {
            return false;
        }

        setUnchecked(x, y, value);

        return true;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(Vector2Int position, double value)
    {
        return trySet(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public double getAndSet(int x, int y, double value)
    {
        return getAndSet(index(x, y), value);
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
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, double value)
    {
        _cells[index(x, y)] += value;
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
    public void swap(Vector2Int first, Vector2Int second)
    {
        swap(index(first), index(second));
    }

    /// Обменивает значения двух ячеек.
    /// @param firstX Координата X первой ячейки.
    /// @param firstY Координата Y первой ячейки.
    /// @param secondX Координата X второй ячейки.
    /// @param secondY Координата Y второй ячейки.
    public void swap(int firstX, int firstY, int secondX, int secondY)
    {
        swap(index(firstX, firstY), index(secondX, secondY));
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
    public void clear(int x, int y)
    {
        _cells[index(x, y)] = 0.0;
    }

    /// Заполняет строку заданным значением.
    /// @param y Индекс строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, double value)
    {
        checkRow(y);

        var offset = y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет столбец заданным значением.
    /// @param x Индекс столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, double value)
    {
        checkColumn(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную область матрицы.
    /// При совпадении ширины использует непрерывное заполнение массива.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Значение заполнения.
    public void fillRegion(
            int x, int y,
            int width, int height,
            double value)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            Arrays.fill(_cells, offset, offset + width * height, value);

            return;
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            Arrays.fill(_cells, start, start + width, value);
        }
    }

    /// Заполняет прямоугольную область матрицы.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector2Int position,
            Vector2Int size,
            double value)
    {
        fillRegion(
                position.x(), position.y(),
                size.x(), size.y(),
                value
        );
    }

    /// Обнуляет прямоугольную область матрицы.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void clearRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, 0.0);
    }

    /// Заполняет внешние границы матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(double value)
    {
        var height = height();

        if (_width <= 2 || height <= 2)
        {
            fill(value);

            return;
        }

        var lastRow = _cells.length - _width;

        Arrays.fill(_cells, 0, _width, value);
        Arrays.fill(_cells, lastRow, _cells.length, value);

        for (var offset = _width; offset < lastRow; offset += _width)
        {
            _cells[offset] = value;
            _cells[offset + _width - 1] = value;
        }
    }

    /// Заполняет четыре угла матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(double value)
    {
        _cells[0] = value;
        _cells[_width - 1] = value;
        _cells[_cells.length - _width] = value;
        _cells[_cells.length - 1] = value;
    }

    /// Заполняет главную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillDiagonal(double value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[i * _width + i] = value;
        }
    }

    /// Заполняет побочную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillAntiDiagonal(double value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[i * _width + _width - 1 - i] = value;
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

    /// Возвращает независимую копию строки.
    /// @param y Индекс строки.
    /// @return Массив значений строки.
    public double[] getRow(int y)
    {
        checkRow(y);

        var offset = y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает независимую копию столбца.
    /// @param x Индекс столбца.
    /// @return Массив значений столбца.
    public double[] getColumn(int x)
    {
        checkColumn(x);

        var result = new double[height()];
        var index = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            result[index++] = _cells[offset + x];
        }

        return result;
    }

    /// Копирует строку в существующий массив.
    /// @param y Индекс строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyRow(int y, double[] destination, int offset)
    {
        checkRow(y);

        System.arraycopy(
                _cells,
                y * _width,
                destination,
                offset,
                _width
        );
    }

    /// Копирует столбец в существующий массив.
    /// @param x Индекс столбца.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyColumn(int x, double[] destination, int offset)
    {
        checkColumn(x);
        checkArrayRange(destination, offset, height());

        for (var i = 0; i < _cells.length; i += _width)
        {
            destination[offset++] = _cells[i + x];
        }
    }

    /// Заменяет значения строки.
    /// @param y Индекс строки.
    /// @param values Новые значения строки.
    public void setRow(int y, double[] values)
    {
        checkRow(y);

        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid row length");
        }

        System.arraycopy(values, 0, _cells, y * _width, _width);
    }

    /// Заменяет значения столбца.
    /// @param x Индекс столбца.
    /// @param values Новые значения столбца.
    public void setColumn(int x, double[] values)
    {
        checkColumn(x);

        if (values.length != height())
        {
            throw new IllegalArgumentException("Invalid column length");
        }

        var index = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = values[index++];
        }
    }

    /// Обменивает две строки матрицы.
    /// @param first Индекс первой строки.
    /// @param second Индекс второй строки.
    public void swapRows(int first, int second)
    {
        checkRow(first);
        checkRow(second);

        if (first != second)
        {
            swapRanges(first * _width, second * _width, _width);
        }
    }

    /// Обменивает два столбца матрицы.
    /// @param first Индекс первого столбца.
    /// @param second Индекс второго столбца.
    public void swapColumns(int first, int second)
    {
        checkColumn(first);
        checkColumn(second);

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
    public void add(double value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += value;
        }
    }

    /// Покомпонентно складывает матрицы.
    /// @param other Прибавляемая матрица.
    public void add(Matrix2DDouble other)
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
    public void subtract(Matrix2DDouble other)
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
    public void multiply(Matrix2DDouble other)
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
    public void divide(Matrix2DDouble other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= other._cells[i];
        }
    }

    /// Выполняет классическое матричное умножение.
    /// Ширина первой матрицы должна совпадать с высотой второй.
    /// @param other Правая матрица.
    /// @return Новая матрица, являющаяся результатом умножения.
    public Matrix2DDouble matrixMultiply(Matrix2DDouble other)
    {
        if (_width != other.height())
        {
            throw new IllegalArgumentException("Matrix dimensions mismatch");
        }

        var height = height();
        var targetWidth = other._width;
        var result = new Matrix2DDouble(targetWidth, height);
        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;
            var targetOffset = y * targetWidth;

            for (var k = 0; k < _width; k++)
            {
                var value = _cells[sourceOffset + k];
                var rightOffset = k * targetWidth;

                for (var x = 0; x < targetWidth; x++)
                {
                    result._cells[targetOffset + x] = Math.fma(
                            value,
                            other._cells[rightOffset + x],
                            result._cells[targetOffset + x]
                    );
                }
            }
        }

        return result;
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
    public void min(Matrix2DDouble other)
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
    public void max(Matrix2DDouble other)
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
    public void lerp(Matrix2DDouble other, double t)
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
    public static Matrix2DDouble lerp(
            Matrix2DDouble first,
            Matrix2DDouble second,
            double t)
    {
        var result = first.copy();

        result.lerp(second, t);

        return result;
    }

    /// Выполняет билинейную интерполяцию четырёх соседних ячеек.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Интерполированное значение.
    public double sampleBilinear(double x, double y)
    {
        var height = height();

        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return sampleBilinearUnchecked(x, y, height);
    }

    /// Выполняет билинейную интерполяцию с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Интерполированное значение.
    public double sampleBilinearClamped(double x, double y)
    {
        if (Double.isNaN(x) || Double.isNaN(y))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var height = height();

        return sampleBilinearUnchecked(
                Math.clamp(x, 0.0, _width - 1.0),
                Math.clamp(y, 0.0, height - 1.0),
                height
        );
    }

    /// Выполняет билинейную интерполяцию без проверки координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param height Высота матрицы.
    /// @return Интерполированное значение.
    private double sampleBilinearUnchecked(double x, double y, int height)
    {
        var x0 = (int)x;
        var y0 = (int)y;

        var x1 = Math.min(x0 + 1, _width - 1);
        var y1 = Math.min(y0 + 1, height - 1);

        var tx = x - x0;
        var ty = y - y0;

        var offset0 = y0 * _width;
        var offset1 = y1 * _width;

        var first = lerpValue(
                _cells[offset0 + x0],
                _cells[offset0 + x1],
                tx
        );

        var second = lerpValue(
                _cells[offset1 + x0],
                _cells[offset1 + x1],
                tx
        );

        return lerpValue(first, second, ty);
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
                double t;

                if (overflow)
                {
                    t = (value * 0.5 - sourceMin * 0.5) / range;
                }
                else if (Double.isInfinite(difference)
                        && Double.isFinite(value))
                {
                    t = (value * 0.5 - sourceMin * 0.5)
                            / (range * 0.5);
                }
                else
                {
                    t = difference / range;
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
                _cells[i] = (_cells[i] - min) * inverseRange;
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
    /// Использует компенсированное суммирование для уменьшения погрешности.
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
    /// Использует масштабирование для уменьшения риска переполнения.
    /// @return Средний квадрат отклонения от среднего.
    public double variance()
    {
        var deviation = standardDeviation();

        return deviation * deviation;
    }

    /// Вычисляет стандартное отклонение.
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
    public double dot(Matrix2DDouble other)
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
    public double distanceSquared(Matrix2DDouble other)
    {
        var result = distance(other);

        return result * result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// Использует масштабированное накопление квадратов.
    /// @param other Сравниваемая матрица.
    /// @return Расстояние между матрицами.
    public double distance(Matrix2DDouble other)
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

    /// Вычисляет след квадратной матрицы.
    /// @return Сумма значений главной диагонали.
    public double trace()
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        var result = 0.0;

        for (var i = 0; i < _width; i++)
        {
            result += _cells[i * _width + i];
        }

        return result;
    }

    /// Создаёт единичную квадратную матрицу.
    /// @param size Размер матрицы.
    /// @return Матрица с единицами на главной диагонали.
    public static Matrix2DDouble identity(int size)
    {
        var result = new Matrix2DDouble(size, size);

        result.fillDiagonal(1.0);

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
    public Vector2Int find(double value)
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
    public void flipHorizontal()
    {
        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            reverseRange(offset, _width);
        }
    }

    /// Инвертирует координаты ячеек по оси Y.
    public void flipVertical()
    {
        var height = height();
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            swapRanges(
                    y * _width,
                    (height - 1 - y) * _width,
                    _width
            );
        }
    }

    /// Создаёт матрицу с переставленными осями X и Y.
    /// @return Транспонированная матрица.
    public Matrix2DDouble transpose()
    {
        var height = height();
        var result = new Matrix2DDouble(height, _width);
        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                result._cells[x * height + y] = _cells[offset + x];
            }
        }

        return result;
    }

    /// Транспонирует квадратную матрицу без выделения массива.
    public void transposeInPlace()
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y + 1; x < _width; x++)
            {
                swap(offset + x, x * _width + y);
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов против часовой стрелки.
    /// Использует систему координат с осью Y, направленной вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DDouble rotateLeft()
    {
        var height = height();
        var result = new Matrix2DDouble(height, _width);
        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;
            var targetX = height - 1 - y;

            for (var x = 0; x < _width; x++)
            {
                result._cells[x * height + targetX] = _cells[offset + x];
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов по часовой стрелке.
    /// Использует систему координат с осью Y, направленной вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DDouble rotateRight()
    {
        var height = height();
        var result = new Matrix2DDouble(height, _width);
        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                result._cells[(_width - 1 - x) * height + y] =
                        _cells[offset + x];
            }
        }

        return result;
    }

    /// Поворачивает квадратную матрицу против часовой стрелки.
    /// Не выделяет дополнительный массив.
    public void rotateLeftInPlace()
    {
        transposeInPlace();
        flipHorizontal();
    }

    /// Поворачивает квадратную матрицу по часовой стрелке.
    /// Не выделяет дополнительный массив.
    public void rotateRightInPlace()
    {
        transposeInPlace();
        flipVertical();
    }

    /// Поворачивает матрицу на 180 градусов.
    /// Не выделяет дополнительный массив.
    public void rotate180()
    {
        reverseRange(0, _cells.length);
    }

    /// Инвертирует линейный порядок всех ячеек.
    public void reverse()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DDouble copy()
    {
        return new Matrix2DDouble(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DDouble other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(other._cells, 0, _cells, 0, _cells.length);
        }
    }

    /// Создаёт копию прямоугольной области матрицы.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return Матрица выбранной области.
    public Matrix2DDouble subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DDouble(width, height);

        result.copyRegionUnchecked(
                this,
                x, y,
                0, 0,
                width, height
        );

        return result;
    }

    /// Создаёт копию прямоугольной области матрицы.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return Матрица выбранной области.
    public Matrix2DDouble subMatrix(Vector2Int position, Vector2Int size)
    {
        return subMatrix(
                position.x(), position.y(),
                size.x(), size.y()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Целевая координата X.
    /// @param y Целевая координата Y.
    public void paste(Matrix2DDouble source, int x, int y)
    {
        copyRegion(
                source,
                0, 0,
                x, y,
                source._width,
                source.height()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix2DDouble source, Vector2Int position)
    {
        paste(source, position.x(), position.y());
    }

    /// Копирует прямоугольную область между матрицами.
    /// Поддерживает перекрывающиеся области одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    public void copyRegion(
            Matrix2DDouble source,
            int sourceX, int sourceY,
            int targetX, int targetY,
            int width, int height)
    {
        source.checkRegion(sourceX, sourceY, width, height);
        checkRegion(targetX, targetY, width, height);

        copyRegionUnchecked(
                source,
                sourceX, sourceY,
                targetX, targetY,
                width, height
        );
    }

    /// Копирует прямоугольную область между матрицами.
    /// @param source Исходная матрица.
    /// @param sourcePosition Начальная позиция источника.
    /// @param targetPosition Начальная позиция назначения.
    /// @param size Размеры копируемой области.
    public void copyRegion(
            Matrix2DDouble source,
            Vector2Int sourcePosition,
            Vector2Int targetPosition,
            Vector2Int size)
    {
        copyRegion(
                source,
                sourcePosition.x(), sourcePosition.y(),
                targetPosition.x(), targetPosition.y(),
                size.x(), size.y()
        );
    }

    /// Копирует прямоугольную область без проверки границ.
    /// Использует непрерывное копирование при совпадении ширины.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    private void copyRegionUnchecked(
            Matrix2DDouble source,
            int sourceX, int sourceY,
            int targetX, int targetY,
            int width, int height)
    {
        var sourceOffset = source.indexUnchecked(sourceX, sourceY);
        var targetOffset = indexUnchecked(targetX, targetY);

        if (source == this && sourceOffset == targetOffset)
        {
            return;
        }

        if (width == _width && width == source._width)
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset,
                    _cells,
                    targetOffset,
                    width * height
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;
        var first = reverse ? height - 1 : 0;
        var end = reverse ? -1 : height;
        var step = reverse ? -1 : 1;

        for (var y = first; y != end; y += step)
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset + y * source._width,
                    _cells,
                    targetOffset + y * _width,
                    width
            );
        }
    }

    /// Создаёт матрицу нового размера.
    /// Сохраняет пересекающуюся область исходной матрицы.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица нового размера.
    public Matrix2DDouble resize(int width, int height)
    {
        return resize(width, height, 0.0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DDouble resize(
            int width,
            int height,
            double defaultValue)
    {
        var result = new Matrix2DDouble(width, height, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0,
                0, 0,
                Math.min(_width, width),
                Math.min(height(), height)
        );

        return result;
    }

    /// Изменяет размер матрицы с билинейной интерполяцией.
    /// Крайние ячейки соответствуют краям исходной матрицы.
    /// При размере оси 1 используется центр исходной оси.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Интерполированная матрица.
    public Matrix2DDouble resample(int width, int height)
    {
        var result = new Matrix2DDouble(width, height);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        var sourceHeight = height();

        var scaleX = width > 1
                ? (_width - 1.0) / (width - 1)
                : 0.0;

        var scaleY = height > 1
                ? (sourceHeight - 1.0) / (height - 1)
                : 0.0;

        var offsetX = width == 1 ? (_width - 1.0) * 0.5 : 0.0;
        var offsetY = height == 1 ? (sourceHeight - 1.0) * 0.5 : 0.0;

        var xIndices = new int[width];
        var xWeights = new double[width];

        for (var x = 0; x < width; x++)
        {
            var sourceX = width > 1 && x == width - 1
                    ? _width - 1.0
                    : Math.min(_width - 1.0, x * scaleX + offsetX);

            xIndices[x] = (int)sourceX;
            xWeights[x] = sourceX - xIndices[x];
        }

        var targetIndex = 0;

        for (var y = 0; y < height; y++)
        {
            var sourceY = height > 1 && y == height - 1
                    ? sourceHeight - 1.0
                    : Math.min(
                    sourceHeight - 1.0,
                    y * scaleY + offsetY
            );

            var y0 = (int)sourceY;
            var y1 = Math.min(y0 + 1, sourceHeight - 1);
            var ty = sourceY - y0;

            var offset0 = y0 * _width;
            var offset1 = y1 * _width;

            for (var x = 0; x < width; x++)
            {
                var x0 = xIndices[x];
                var x1 = Math.min(x0 + 1, _width - 1);
                var tx = xWeights[x];

                var first = lerpValue(
                        _cells[offset0 + x0],
                        _cells[offset0 + x1],
                        tx
                );

                var second = lerpValue(
                        _cells[offset1 + x0],
                        _cells[offset1 + x1],
                        tx
                );

                result._cells[targetIndex++] = lerpValue(first, second, ty);
            }
        }

        return result;
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Независимая матрица новой формы.
    public Matrix2DDouble reshape(int width, int height)
    {
        return new Matrix2DDouble(width, height, _cells);
    }

    /// Преобразует матрицу в Matrix2DByte.
    /// Использует стандартное сужающее преобразование Java.
    /// @return Новая матрица с компонентами byte.
    public Matrix2DByte toMatrix2DByte()
    {
        var result = new Matrix2DByte(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (byte)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DShort.
    /// Использует стандартное сужающее преобразование Java.
    /// @return Новая матрица с компонентами short.
    public Matrix2DShort toMatrix2DShort()
    {
        var result = new Matrix2DShort(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (short)_cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DFloat.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица с компонентами float.
    public Matrix2DFloat toMatrix2DFloat()
    {
        var result = new Matrix2DFloat(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (float)_cells[i]);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix2DDouble fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DDouble(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 255.
    public static Matrix2DDouble fromMatrix2DByteUnsigned(Matrix2DByte source)
    {
        var result = new Matrix2DDouble(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Byte.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DShort.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix2DDouble fromMatrix2DShort(Matrix2DShort source)
    {
        var result = new Matrix2DDouble(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 65535.
    public static Matrix2DDouble fromMatrix2DShortUnsigned(Matrix2DShort source)
    {
        var result = new Matrix2DDouble(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Short.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DFloat.
    /// Преобразование конечных значений выполняется без потери точности.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами double.
    public static Matrix2DDouble fromMatrix2DFloat(Matrix2DFloat source)
    {
        var result = new Matrix2DDouble(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Y.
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

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив.
    public double[][] toArray2D()
    {
        var height = height();
        var result = new double[height][_width];

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(
                    _cells,
                    y * _width,
                    result[y],
                    0,
                    _width
            );
        }

        return result;
    }

    /// Создаёт матрицу из массива формата [y][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая матрица.
    public static Matrix2DDouble fromArray(double[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DDouble(width, height);

        for (var y = 0; y < height; y++)
        {
            var row = values[y];

            if (row.length != width)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            System.arraycopy(row, 0, result._cells, y * width, width);
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// Не выполняет деление для вычисления высоты.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если координаты допустимы.
    @Override
    public boolean contains(int x, int y)
    {
        return (x | y) >= 0
                && x < _width
                && (long)y * _width < _cells.length;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Координаты ячейки.
    /// @return true, если позиция допустима.
    @Override
    public boolean contains(Vector2Int position)
    {
        return contains(position.x(), position.y());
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
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(
            int x, int y,
            int width, int height)
    {
        return (x | y) >= 0
                && width > 0
                && height > 0
                && x <= _width - width
                && y <= height() - height;
    }

    /// Проверяет принадлежность ячейки внешней границе.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится на границе.
    @Override
    public boolean isBorder(int x, int y)
    {
        var height = height();

        return (x | y) >= 0
                && x < _width
                && y < height
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1);
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится в углу.
    @Override
    public boolean isCorner(int x, int y)
    {
        return (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1);
    }

    /// Проверяет равенство ширины и высоты.
    /// @return true, если матрица квадратная.
    @Override
    public boolean isSquare()
    {
        return (long)_width * _width == _cells.length;
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DDouble other)
    {
        return _width == other._width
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

    /// Проверяет симметричность квадратной матрицы.
    /// @return true, если матрица симметрична.
    public boolean isSymmetric()
    {
        return isSymmetric(0.0);
    }

    /// Проверяет симметричность квадратной матрицы.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetric(double epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y; x < _width; x++)
            {
                if (approximatelyDifferent(
                        _cells[offset + x],
                        _cells[x * _width + y],
                        epsilon))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к диагональным.
    /// @return true, если все значения вне главной диагонали равны нулю.
    public boolean isDiagonal()
    {
        return isDiagonal(0.0);
    }

    /// Проверяет принадлежность матрицы к диагональным.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если значения вне главной диагонали близки к нулю.
    public boolean isDiagonal(double epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                if (x != y && !(Math.abs(_cells[offset + x]) <= epsilon))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к единичным.
    /// @return true, если матрица единичная.
    public boolean isIdentity()
    {
        return isIdentity(0.0);
    }

    /// Проверяет принадлежность матрицы к единичным.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если матрица близка к единичной.
    public boolean isIdentity(double epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                var expected = x == y ? 1.0 : 0.0;

                if (approximatelyDifferent(
                        _cells[offset + x],
                        expected,
                        epsilon))
                {
                    return false;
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
            Matrix2DDouble other,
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

    /// Сравнивает два значения с абсолютной погрешностью.
    /// @param first Первое значение.
    /// @param second Второе значение.
    /// @param epsilon Допустимая погрешность.
    /// @return true, если значения различаются с учётом погрешности.
    private static boolean approximatelyDifferent(
            double first,
            double second,
            double epsilon)
    {
        return first != second
                && !(Math.abs(first - second) <= epsilon);
    }

    /// Обменивает два диапазона массива без пересечения.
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
    /// @return Количество ячеек.
    /// @throws IllegalArgumentException Если размеры неположительные.
    /// @throws ArithmeticException Если произведение превышает диапазон int.
    private static int calculateLength(int width, int height)
    {
        if (width <= 0 || height <= 0)
        {
            throw new IllegalArgumentException("Invalid matrix dimensions");
        }

        return Math.multiplyExact(width, height);
    }

    /// Проверяет допустимость координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    private void checkBounds(int x, int y)
    {
        if (!contains(x, y))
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

    /// Проверяет допустимость индекса строки.
    /// @param y Индекс строки.
    private void checkRow(int y)
    {
        if (y < 0 || (long)y * _width >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid row index");
        }
    }

    /// Проверяет допустимость индекса столбца.
    /// @param x Индекс столбца.
    private void checkColumn(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid column index");
        }
    }

    /// Проверяет допустимость прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    private void checkRegion(int x, int y, int width, int height)
    {
        if (!containsRegion(x, y, width, height))
        {
            throw new IndexOutOfBoundsException("Invalid region");
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    private void checkSize(Matrix2DDouble other)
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
                || other instanceof Matrix2DDouble matrix
                && sameSize(matrix)
                && Arrays.equals(_cells, matrix._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении содержимого.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        return 31 * _width + Arrays.hashCode(_cells);
    }

    /// Возвращает строковое представление матрицы.
    /// @return Строка с размерами и значениями ячеек.
    @Override
    public String toString()
    {
        var height = height();
        var builder = new StringBuilder();
        var index = 0;

        builder.append("Matrix2DDouble[")
                .append(_width)
                .append('x')
                .append(height)
                .append(']');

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

        return builder.toString();
    }
}
