package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная матрица на основе одномерного массива int.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Высота вычисляется по длине массива и ширине матрицы.
/// Поддерживает знаковые и беззнаковые значения, арифметические,
/// побитовые, статистические и геометрические операции,
/// а также работу с прямоугольными областями.
/// Арифметические операции допускают циклическое переполнение int.
public final class Matrix2DInt
{
    private final int _width;
    private final int[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DInt(int width, int height)
    {
        _cells = new int[calculateLength(width, height)];
        _width = width;
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DInt(int width, int height, int value)
    {
        this(width, height);

        if (value != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param cells Исходный массив значений.
    public Matrix2DInt(int width, int height, int[] cells)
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
    public Matrix2DInt(Matrix2DInt other)
    {
        _width = other._width;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DInt(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DInt(Vector2Int size, int value)
    {
        this(size.x(), size.y(), value);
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
        return _cells.length / _width;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    public Vector2Int size()
    {
        return new Vector2Int(_width, height());
    }

    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество ячеек.
    public int length()
    {
        return _cells.length;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Линейный индекс ячейки.
    public int index(int x, int y)
    {
        checkBounds(x, y);

        return indexUnchecked(x, y);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Координаты ячейки.
    /// @return Линейный индекс ячейки.
    public int index(Vector2Int position)
    {
        return index(position.x(), position.y());
    }

    /// Преобразует координаты в индекс без проверки границ.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Линейный индекс ячейки.
    public int indexUnchecked(int x, int y)
    {
        return y * _width + x;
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

        return index / _width;
    }

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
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
    public int get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public int get(Vector2Int position)
    {
        return get(position.x(), position.y());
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
    /// @return Значение в диапазоне от 0 до 4294967295.
    public long getUnsigned(int x, int y)
    {
        return Integer.toUnsignedLong(_cells[index(x, y)]);
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Беззнаковое значение.
    public long getUnsigned(Vector2Int position)
    {
        return getUnsigned(position.x(), position.y());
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
    /// @return Значение ячейки.
    public int getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает беззнаковое значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Беззнаковое значение.
    public long getUnsignedUnchecked(int x, int y)
    {
        return Integer.toUnsignedLong(_cells[indexUnchecked(x, y)]);
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public int getOrDefault(int x, int y, int defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public int getOrDefault(Vector2Int position, int defaultValue)
    {
        return getOrDefault(
                position.x(),
                position.y(),
                defaultValue
        );
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    public void set(int x, int y, int value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение.
    public void set(Vector2Int position, int value)
    {
        set(position.x(), position.y(), value);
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
    /// @param value Значение в диапазоне от 0 до 4294967295.
    public void setUnsigned(int x, int y, long value)
    {
        checkUnsigned(value);

        _cells[index(x, y)] = (int)value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое беззнаковое значение.
    public void setUnsigned(Vector2Int position, long value)
    {
        setUnsigned(position.x(), position.y(), value);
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
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, int value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает беззнаковое значение без проверки координат и диапазона.
    /// Сохраняет младшие 32 бита переданного значения.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    public void setUnsignedUnchecked(int x, int y, long value)
    {
        _cells[indexUnchecked(x, y)] = (int)value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int value)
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
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(Vector2Int position, int value)
    {
        return trySet(position.x(), position.y(), value);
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
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public int getAndSet(int x, int y, int value)
    {
        return getAndSet(index(x, y), value);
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
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, int value)
    {
        _cells[index(x, y)] += value;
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
    /// @param value Вычитаемое значение.
    public void subtractAt(int x, int y, int value)
    {
        _cells[index(x, y)] -= value;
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
    public void swap(
            int firstX, int firstY,
            int secondX, int secondY)
    {
        swap(
                index(firstX, firstY),
                index(secondX, secondY)
        );
    }

    /// Заполняет матрицу заданным значением.
    /// @param value Значение заполнения.
    public void fill(int value)
    {
        Arrays.fill(_cells, value);
    }

    /// Заполняет матрицу беззнаковым значением.
    /// @param value Значение в диапазоне от 0 до 4294967295.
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
    public void clear(int x, int y)
    {
        _cells[index(x, y)] = 0;
    }

    /// Заполняет строку заданным значением.
    /// @param y Координата строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, int value)
    {
        checkRow(y);

        var offset = y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет столбец заданным значением.
    /// @param x Координата столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, int value)
    {
        checkColumn(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
        }
    }

    /// Заполняет прямоугольную область.
    /// При совпадении ширины использует непрерывное заполнение массива.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Значение заполнения.
    public void fillRegion(
            int x, int y,
            int width, int height,
            int value)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            Arrays.fill(
                    _cells,
                    offset,
                    offset + width * height,
                    value
            );

            return;
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            Arrays.fill(_cells, start, start + width, value);
        }
    }

    /// Заполняет прямоугольную область.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector2Int position,
            Vector2Int size,
            int value)
    {
        fillRegion(
                position.x(), position.y(),
                size.x(), size.y(),
                value
        );
    }

    /// Обнуляет прямоугольную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void clearRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, 0);
    }

    /// Заполняет внешнюю границу матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(int value)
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

    /// Заполняет угловые ячейки матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(int value)
    {
        _cells[0] = value;
        _cells[_width - 1] = value;
        _cells[_cells.length - _width] = value;
        _cells[_cells.length - 1] = value;
    }

    /// Заполняет главную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillDiagonal(int value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(i, i)] = value;
        }
    }

    /// Заполняет побочную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillAntiDiagonal(int value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(_width - 1 - i, i)] = value;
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

    /// Возвращает независимую копию строки.
    /// @param y Координата строки.
    /// @return Массив значений строки.
    public int[] getRow(int y)
    {
        checkRow(y);

        var offset = y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает независимую копию столбца.
    /// @param x Координата столбца.
    /// @return Массив значений столбца.
    public int[] getColumn(int x)
    {
        checkColumn(x);

        var result = new int[height()];
        var index = 0;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            result[index++] = _cells[offset + x];
        }

        return result;
    }

    /// Копирует строку в существующий массив.
    /// @param y Координата строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyRow(int y, int[] destination, int offset)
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
    /// @param x Координата столбца.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyColumn(int x, int[] destination, int offset)
    {
        checkColumn(x);
        checkArrayRange(destination, offset, height());

        var index = offset;

        for (var row = 0; row < _cells.length; row += _width)
        {
            destination[index++] = _cells[row + x];
        }
    }

    /// Заменяет значения строки.
    /// @param y Координата строки.
    /// @param values Новые значения строки.
    public void setRow(int y, int[] values)
    {
        checkRow(y);

        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid row length");
        }

        System.arraycopy(values, 0, _cells, y * _width, _width);
    }

    /// Копирует часть массива в строку матрицы.
    /// @param y Координата строки.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyRowFrom(int y, int[] source, int offset)
    {
        checkRow(y);

        System.arraycopy(source, offset, _cells, y * _width, _width);
    }

    /// Заменяет значения столбца.
    /// @param x Координата столбца.
    /// @param values Новые значения столбца.
    public void setColumn(int x, int[] values)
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

    /// Копирует часть массива в столбец матрицы.
    /// @param x Координата столбца.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyColumnFrom(int x, int[] source, int offset)
    {
        checkColumn(x);
        checkArrayRange(source, offset, height());

        var index = offset;

        for (var row = 0; row < _cells.length; row += _width)
        {
            _cells[row + x] = source[index++];
        }
    }

    /// Обменивает значения двух строк.
    /// @param first Координата первой строки.
    /// @param second Координата второй строки.
    public void swapRows(int first, int second)
    {
        checkRow(first);
        checkRow(second);

        if (first != second)
        {
            swapRanges(first * _width, second * _width, _width);
        }
    }

    /// Обменивает значения двух столбцов.
    /// @param first Координата первого столбца.
    /// @param second Координата второго столбца.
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
    public void add(Matrix2DInt other)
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
    public void subtract(Matrix2DInt other)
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
    public void multiplyElements(Matrix2DInt other)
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
    public void multiply(Matrix2DInt other)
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
    public void divide(Matrix2DInt other)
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
    public void divideUnsigned(Matrix2DInt other)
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
    /// Знак результата соответствует знаку делимого.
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
    public void min(Matrix2DInt other)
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
    public void max(Matrix2DInt other)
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
    public void minUnsigned(Matrix2DInt other)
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
    public void maxUnsigned(Matrix2DInt other)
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
    public void and(Matrix2DInt other)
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
    public void or(Matrix2DInt other)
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
    public void xor(Matrix2DInt other)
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
    /// Сохраняет знаковый бит.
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
    /// Освободившиеся старшие биты заполняются нулями.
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
    /// @param bit Индекс бита от 0 до 31.
    /// @return true, если бит установлен.
    public boolean getBit(int x, int y, int bit)
    {
        return getBit(index(x, y), bit);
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
    /// @param bit Индекс бита от 0 до 31.
    /// @param value Новое состояние бита.
    public void setBit(int x, int y, int bit, boolean value)
    {
        setBit(index(x, y), bit, value);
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
    /// @param bit Индекс бита от 0 до 31.
    public void toggleBit(int x, int y, int bit)
    {
        toggleBit(index(x, y), bit);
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
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Integer.compareUnsigned(value, result) < 0)
            {
                result = value;
            }
        }

        return Integer.toUnsignedLong(result);
    }

    /// Возвращает максимальное беззнаковое значение.
    /// @return Максимальное беззнаковое значение матрицы.
    public long maxUnsigned()
    {
        var result = _cells[0];

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i];

            if (Integer.compareUnsigned(value, result) > 0)
            {
                result = value;
            }
        }

        return Integer.toUnsignedLong(result);
    }

    /// Возвращает максимальное абсолютное значение.
    /// Использует long для представления модуля Integer.MIN_VALUE.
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

    /// Вычисляет сумму абсолютных значений без переполнения.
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
    /// Использует double для предотвращения целочисленного переполнения.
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
    /// Отдельные произведения вычисляются точно в long.
    /// Итоговая сумма представляется приближённым значением double.
    /// @param other Матрица множителей.
    /// @return Сумма произведений соответствующих ячеек.
    public double dot(Matrix2DInt other)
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
    public double distanceSquared(Matrix2DInt other)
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
    public double distance(Matrix2DInt other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Вычисляет манхэттенское расстояние между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма абсолютных разностей ячеек.
    public long manhattanDistance(Matrix2DInt other)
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
    public long chebyshevDistance(Matrix2DInt other)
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

    /// Вычисляет сумму значений главной диагонали.
    /// @return Сумма диагональных ячеек.
    public long diagonalSum()
    {
        var count = Math.min(_width, height());
        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            result += _cells[indexUnchecked(i, i)];
        }

        return result;
    }

    /// Вычисляет сумму значений побочной диагонали.
    /// @return Сумма диагональных ячеек.
    public long antiDiagonalSum()
    {
        var count = Math.min(_width, height());
        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            result += _cells[indexUnchecked(_width - 1 - i, i)];
        }

        return result;
    }

    /// Вычисляет сумму значений строки.
    /// @param y Координата строки.
    /// @return Сумма значений строки.
    public long rowSum(int y)
    {
        checkRow(y);

        var offset = y * _width;
        var end = offset + _width;
        var result = 0L;

        for (var i = offset; i < end; i++)
        {
            result += _cells[i];
        }

        return result;
    }

    /// Вычисляет сумму значений столбца.
    /// @param x Координата столбца.
    /// @return Сумма значений столбца.
    public long columnSum(int x)
    {
        checkColumn(x);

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

        var mask = 1 << bit;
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
    /// Границы диапазона включаются.
    /// @param min Нижняя граница.
    /// @param max Верхняя граница.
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
    /// Каждому целому значению соответствует отдельный счётчик.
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
    /// Не требует выделения отдельного счётчика для каждого значения int.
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

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector2Int find(int value)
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

    /// Создаёт транспонированную матрицу.
    /// Меняет местами оси X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix2DInt transpose()
    {
        var height = height();
        var result = new Matrix2DInt(height, _width);
        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                target[x * height + y] = _cells[offset + x];
            }
        }

        return result;
    }

    /// Транспонирует квадратную матрицу без выделения массива.
    /// @throws IllegalStateException Если матрица не квадратная.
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

    /// Создаёт матрицу, повёрнутую на 90 градусов против часовой стрелки.
    /// Использует декартову систему координат с осью Y вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DInt rotateLeft()
    {
        var height = height();
        var result = new Matrix2DInt(height, _width);
        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;
            var targetX = height - 1 - y;

            for (var x = 0; x < _width; x++)
            {
                target[x * height + targetX] = _cells[offset + x];
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов по часовой стрелке.
    /// Использует декартову систему координат с осью Y вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DInt rotateRight()
    {
        var height = height();
        var result = new Matrix2DInt(height, _width);
        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                target[(_width - 1 - x) * height + y] =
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
    public void rotate180()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DInt copy()
    {
        return new Matrix2DInt(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DInt other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(other._cells, 0, _cells, 0, _cells.length);
        }
    }

    /// Создаёт копию прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return Матрица выбранной области.
    public Matrix2DInt subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DInt(width, height);

        result.copyRegionUnchecked(
                this,
                x, y,
                0, 0,
                width, height
        );

        return result;
    }

    /// Создаёт копию прямоугольной области.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return Матрица выбранной области.
    public Matrix2DInt subMatrix(Vector2Int position, Vector2Int size)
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
    public void paste(Matrix2DInt source, int x, int y)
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
    public void paste(Matrix2DInt source, Vector2Int position)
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
            Matrix2DInt source,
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
            Matrix2DInt source,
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
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    private void copyRegionUnchecked(
            Matrix2DInt source,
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
    public Matrix2DInt resize(int width, int height)
    {
        return resize(width, height, 0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DInt resize(
            int width, int height,
            int defaultValue)
    {
        var result = new Matrix2DInt(width, height, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0,
                0, 0,
                Math.min(_width, width),
                Math.min(height(), height)
        );

        return result;
    }

    /// Изменяет размер матрицы методом ближайшего соседа.
    /// Сохраняет исходные целочисленные значения без интерполяции.
    /// При размере оси 1 выбирает ближайшую ячейку к центру.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Масштабированная матрица.
    public Matrix2DInt resample(int width, int height)
    {
        var result = new Matrix2DInt(width, height);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        var sourceHeight = height();
        var xIndices = new int[width];

        for (var x = 0; x < width; x++)
        {
            xIndices[x] = nearestIndex(x, width, _width);
        }

        var target = result._cells;
        var targetIndex = 0;

        for (var y = 0; y < height; y++)
        {
            var sourceY = nearestIndex(y, height, sourceHeight);
            var sourceOffset = sourceY * _width;

            for (var x = 0; x < width; x++)
            {
                target[targetIndex++] =
                        _cells[sourceOffset + xIndices[x]];
            }
        }

        return result;
    }

    /// Возвращает значение ближайшей ячейки к вещественной позиции.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Значение ближайшей ячейки.
    public int sampleNearest(double x, double y)
    {
        var height = height();

        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return getUnchecked(
                (int)Math.round(x),
                (int)Math.round(y)
        );
    }

    /// Возвращает значение ближайшей ячейки с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Значение ближайшей допустимой ячейки.
    public int sampleNearestClamped(double x, double y)
    {
        if (Double.isNaN(x) || Double.isNaN(y))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var clampedX = Math.max(0.0, Math.min(_width - 1.0, x));
        var clampedY = Math.max(0.0, Math.min(height() - 1.0, y));

        return getUnchecked(
                (int)Math.round(clampedX),
                (int)Math.round(clampedY)
        );
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Независимая матрица новой формы.
    public Matrix2DInt reshape(int width, int height)
    {
        return new Matrix2DInt(width, height, _cells);
    }

    /// Создаёт результат математического умножения матриц.
    /// Ширина первой матрицы должна совпадать с высотой второй.
    /// Результаты за пределами int циклически переполняются.
    /// @param other Матрица правого множителя.
    /// @return Новая матрица произведения.
    public Matrix2DInt matrixMultiply(Matrix2DInt other)
    {
        if (_width != other.height())
        {
            throw new IllegalArgumentException("Matrix dimensions mismatch");
        }

        var height = height();
        var targetWidth = other._width;
        var result = new Matrix2DInt(targetWidth, height);
        var target = result._cells;
        var cells = other._cells;

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;
            var targetOffset = y * targetWidth;

            for (var k = 0; k < _width; k++)
            {
                var value = _cells[sourceOffset + k];

                if (value == 0)
                {
                    continue;
                }

                var otherOffset = k * targetWidth;

                for (var x = 0; x < targetWidth; x++)
                {
                    target[targetOffset + x] +=
                            value * cells[otherOffset + x];
                }
            }
        }

        return result;
    }

    /// Создаёт результат математического умножения двух матриц.
    /// @param first Матрица левого множителя.
    /// @param second Матрица правого множителя.
    /// @return Новая матрица произведения.
    public static Matrix2DInt matrixMultiply(
            Matrix2DInt first,
            Matrix2DInt second)
    {
        return first.matrixMultiply(second);
    }

    /// Создаёт единичную квадратную матрицу.
    /// @param size Размер матрицы.
    /// @return Матрица с единицами на главной диагонали.
    public static Matrix2DInt identity(int size)
    {
        var result = new Matrix2DInt(size, size);

        result.fillDiagonal(1);

        return result;
    }

    /// Создаёт диагональную квадратную матрицу.
    /// @param values Значения главной диагонали.
    /// @return Новая диагональная матрица.
    public static Matrix2DInt diagonal(int... values)
    {
        var size = values.length;
        var result = new Matrix2DInt(size, size);

        for (var i = 0; i < size; i++)
        {
            result._cells[result.indexUnchecked(i, i)] = values[i];
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DByte.
    /// Сохраняет младшие 8 бит каждого значения.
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
    /// Сохраняет младшие 16 бит каждого значения.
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

    /// Преобразует матрицу в Matrix2DDouble без потери точности.
    /// @return Новая матрица с компонентами double.
    public Matrix2DDouble toMatrix2DDouble()
    {
        var result = new Matrix2DDouble(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (double)_cells[i]);
        }

        return result;
    }

    /// Преобразует беззнаковые значения в Matrix2DDouble.
    /// @return Новая матрица со значениями от 0 до 4294967295.
    public Matrix2DDouble toMatrix2DDoubleUnsigned()
    {
        var result = new Matrix2DDouble(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (double)Integer.toUnsignedLong(_cells[i]));
        }

        return result;
    }

    /// Создаёт матрицу из знаковых значений Matrix2DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix2DInt fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 255.
    public static Matrix2DInt fromMatrix2DByteUnsigned(Matrix2DByte source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Byte.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из знаковых значений Matrix2DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix2DInt fromMatrix2DShort(Matrix2DShort source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 65535.
    public static Matrix2DInt fromMatrix2DShortUnsigned(Matrix2DShort source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Short.toUnsignedInt(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DFloat.
    /// Использует стандартное сужающее преобразование Java.
    /// Дробная часть отбрасывается, NaN преобразуется в ноль.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix2DInt fromMatrix2DFloat(Matrix2DFloat source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (int)source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DDouble.
    /// Использует стандартное сужающее преобразование Java.
    /// Дробная часть отбрасывается, NaN преобразуется в ноль.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами int.
    public static Matrix2DInt fromMatrix2DDouble(Matrix2DDouble source)
    {
        var result = new Matrix2DInt(source.width(), source.height());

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

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив.
    public int[][] toArray2D()
    {
        var height = height();
        var result = new int[height][_width];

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
    public static Matrix2DInt fromArray(int[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DInt(width, height);

        for (var y = 0; y < height; y++)
        {
            var row = values[y];

            if (row.length != width)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            System.arraycopy(
                    row,
                    0,
                    result._cells,
                    y * width,
                    width
            );
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// Не выполняет деление для вычисления высоты.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если координаты допустимы.
    public boolean contains(int x, int y)
    {
        return (x | y) >= 0
                && x < _width
                && (long)y * _width < _cells.length;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Координаты ячейки.
    /// @return true, если позиция допустима.
    public boolean contains(Vector2Int position)
    {
        return contains(position.x(), position.y());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @return true, если индекс допустим.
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
    public boolean isBorder(int x, int y)
    {
        var height = height();

        return (x | y) >= 0
                && x < _width
                && y < height
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1);
    }

    /// Проверяет принадлежность ячейки внешней границе.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится на границе.
    public boolean isBorder(Vector2Int position)
    {
        return isBorder(position.x(), position.y());
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(int x, int y)
    {
        return (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1);
    }

    /// Проверяет равенство ширины и высоты матрицы.
    /// @return true, если матрица квадратная.
    public boolean isSquare()
    {
        return (long)_width * _width == _cells.length;
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DInt other)
    {
        return _width == other._width
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// @return true, если матрица нулевая.
    public boolean isZero()
    {
        for (var value : _cells)
        {
            if (value != 0)
            {
                return false;
            }
        }

        return true;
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

    /// Проверяет зеркальную симметрию по оси X.
    /// @return true, если зеркальные столбцы совпадают.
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

    /// Проверяет зеркальную симметрию по оси Y.
    /// @return true, если зеркальные строки совпадают.
    public boolean isSymmetricY()
    {
        var height = height();
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            var first = y * _width;
            var second = (height - 1 - y) * _width;

            if (!Arrays.equals(
                    _cells, first, first + _width,
                    _cells, second, second + _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет симметрию относительно главной диагонали.
    /// @return true, если квадратная матрица равна своей транспозиции.
    public boolean isSymmetric()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y + 1; x < _width; x++)
            {
                if (_cells[offset + x] != _cells[x * _width + y])
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к диагональным.
    /// @return true, если матрица квадратная и внедиагональные значения нулевые.
    public boolean isDiagonal()
    {
        if (!isSquare())
        {
            return false;
        }

        var index = 0;

        for (var y = 0; y < _width; y++)
        {
            for (var x = 0; x < _width; x++)
            {
                var value = _cells[index++];

                if (x != y && value != 0)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к единичным.
    /// @return true, если главная диагональ содержит единицы, а остальные ячейки нули.
    public boolean isIdentity()
    {
        if (!isSquare())
        {
            return false;
        }

        var index = 0;

        for (var y = 0; y < _width; y++)
        {
            for (var x = 0; x < _width; x++)
            {
                if (_cells[index++] != (x == y ? 1 : 0))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к верхним треугольным.
    /// @return true, если все значения ниже главной диагонали равны нулю.
    public boolean isUpperTriangular()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 1; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < y; x++)
            {
                if (_cells[offset + x] != 0)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к нижним треугольным.
    /// @return true, если все значения выше главной диагонали равны нулю.
    public boolean isLowerTriangular()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y + 1; x < _width; x++)
            {
                if (_cells[offset + x] != 0)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Вычисляет ближайший индекс исходной оси при масштабировании.
    /// Использует целочисленную арифметику без переполнения.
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

    /// Проверяет допустимость координаты строки.
    /// @param y Координата строки.
    private void checkRow(int y)
    {
        if (y < 0 || (long)y * _width >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid row");
        }
    }

    /// Проверяет допустимость координаты столбца.
    /// @param x Координата столбца.
    private void checkColumn(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid column");
        }
    }

    /// Проверяет допустимость прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    private void checkRegion(
            int x, int y,
            int width, int height)
    {
        if (!containsRegion(x, y, width, height))
        {
            throw new IndexOutOfBoundsException("Invalid region");
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    private void checkSize(Matrix2DInt other)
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
                || other instanceof Matrix2DInt matrix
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

        builder.append("Matrix2DInt[")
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
