package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;

import java.util.Arrays;

/// Изменяемая двумерная матрица с компонентами типа long.
/// Хранит элементы в одномерном массиве в порядке X, Y.
/// Ширина и высота хранятся отдельно.
/// Поддерживает знаковые и беззнаковые арифметические операции,
/// побитовые операции, статистику, геометрические преобразования
/// и операции над прямоугольными областями.
/// Целочисленные операции допускают циклическое переполнение.
/// Компиляция и тестирование реализации не проводились.
@SuppressWarnings({"unused", "SpellCheckingInspection", "GrazieInspection"})
public final class Matrix2DLong implements Matrix2D
{
    private final int _width;
    private final int _height;
    private final long[] _cells;

    /// Создаёт матрицу, заполненную нулями.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    public Matrix2DLong(int width, int height)
    {
        _cells = new long[calculateLength(width, height)];
        _width = width;
        _height = height;
    }

    /// Создаёт матрицу, заполненную указанным значением.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param value Начальное значение элементов.
    public Matrix2DLong(int width, int height, long value)
    {
        this(width, height);

        if (value != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из копии одномерного массива.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param cells Элементы в порядке X, Y.
    public Matrix2DLong(int width, int height, long[] cells)
    {
        if (cells.length != calculateLength(width, height))
        {
            throw new IllegalArgumentException("Invalid array length.");
        }

        _width = width;
        _height = height;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix2DLong(Matrix2DLong other)
    {
        _width = other._width;
        _height = other._height;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу указанного размера.
    /// @param size Размеры по осям X и Y.
    public Matrix2DLong(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт заполненную матрицу указанного размера.
    /// @param size Размеры по осям X и Y.
    /// @param value Начальное значение элементов.
    public Matrix2DLong(Vector2Int size, long value)
    {
        this(size.x(), size.y(), value);
    }

    /// Возвращает ширину матрицы.
    /// @return Размер по оси X.
    @Override
    public int width()
    {
        return _width;
    }

    /// Возвращает высоту матрицы.
    /// @return Размер по оси Y.
    @Override
    public int height()
    {
        return _height;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров по осям X и Y.
    @Override
    public Vector2Int size()
    {
        return new Vector2Int(_width, height());
    }

    /// Возвращает количество элементов.
    /// @return Длина внутреннего массива.
    @Override
    public int length()
    {
        return _cells.length;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Линейный индекс.
    @Override
    public int index(int x, int y)
    {
        checkBounds(x, y);
        return indexUnchecked(x, y);
    }

    /// Преобразует позицию в линейный индекс.
    /// @param position Позиция элемента.
    /// @return Линейный индекс.
    @Override
    public int index(Vector2Int position)
    {
        return index(position.x(), position.y());
    }

    /// Преобразует координаты в индекс без проверки границ.
    /// @param x Допустимая координата X.
    /// @param y Допустимая координата Y.
    /// @return Линейный индекс.
    @Override
    public int indexUnchecked(int x, int y)
    {
        return y * _width + x;
    }

    /// Возвращает координату X по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Координата X.
    @Override
    public int x(int index)
    {
        checkIndex(index);
        return index % _width;
    }

    /// Возвращает координату Y по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Координата Y.
    @Override
    public int y(int index)
    {
        checkIndex(index);
        return index / _width;
    }

    /// Преобразует линейный индекс в позицию.
    /// @param index Линейный индекс.
    /// @return Позиция элемента.
    @Override
    public Vector2Int position(int index)
    {
        checkIndex(index);

        var y = index / _width;

        return new Vector2Int(index - y * _width, y);
    }

    /// Возвращает элемент по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Значение элемента.
    public long get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает элемент по позиции.
    /// @param position Позиция элемента.
    /// @return Значение элемента.
    public long get(Vector2Int position)
    {
        return get(position.x(), position.y());
    }

    /// Возвращает элемент по линейному индексу.
    /// @param index Линейный индекс.
    /// @return Значение элемента.
    public long get(int index)
    {
        return _cells[index];
    }

    /// Возвращает элемент без проверки координат.
    /// @param x Допустимая координата X.
    /// @param y Допустимая координата Y.
    /// @return Значение элемента.
    public long getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает элемент или значение по умолчанию.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение элемента или defaultValue.
    public long getOrDefault(int x, int y, long defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает элемент или значение по умолчанию.
    /// @param position Позиция элемента.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение элемента или defaultValue.
    public long getOrDefault(Vector2Int position, long defaultValue)
    {
        return getOrDefault(
                position.x(),
                position.y(),
                defaultValue
        );
    }

    /// Устанавливает значение элемента.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param value Новое значение.
    public void set(int x, int y, long value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение элемента по позиции.
    /// @param position Позиция элемента.
    /// @param value Новое значение.
    public void set(Vector2Int position, long value)
    {
        set(position.x(), position.y(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс.
    /// @param value Новое значение.
    public void set(int index, long value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// @param x Допустимая координата X.
    /// @param y Допустимая координата Y.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, long value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает значение, если координаты допустимы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, long value)
    {
        if (!contains(x, y))
        {
            return false;
        }

        setUnchecked(x, y, value);
        return true;
    }

    /// Устанавливает значение, если позиция допустима.
    /// @param position Позиция элемента.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(Vector2Int position, long value)
    {
        return trySet(position.x(), position.y(), value);
    }

    /// Заменяет элемент и возвращает предыдущее значение.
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
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public long getAndSet(int x, int y, long value)
    {
        return getAndSet(index(x, y), value);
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
    /// @param value Прибавляемое значение.
    /// @return Новое значение элемента.
    public long addAt(int x, int y, long value)
    {
        return addAt(index(x, y), value);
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
    public void swap(Vector2Int first, Vector2Int second)
    {
        swap(index(first), index(second));
    }

    /// Меняет местами элементы по координатам.
    /// @param x1 Координата X первого элемента.
    /// @param y1 Координата Y первого элемента.
    /// @param x2 Координата X второго элемента.
    /// @param y2 Координата Y второго элемента.
    public void swap(int x1, int y1, int x2, int y2)
    {
        swap(index(x1, y1), index(x2, y2));
    }

    /// Заполняет матрицу указанным значением.
    /// @param value Значение заполнения.
    public void fill(long value)
    {
        Arrays.fill(_cells, value);
    }

    /// Обнуляет все элементы матрицы.
    @Override
    public void clear()
    {
        Arrays.fill(_cells, 0L);
    }

    /// Обнуляет отдельный элемент.
    /// @param x Координата X.
    /// @param y Координата Y.
    public void clear(int x, int y)
    {
        set(x, y, 0L);
    }

    /// Заполняет указанную строку.
    /// @param y Индекс строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, long value)
    {
        checkRow(y);

        var offset = y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет указанный столбец.
    /// @param x Индекс столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, long value)
    {
        checkColumn(x);

        for (var y = 0; y < _height; y++)
        {
            _cells[y * _width + x] = value;
        }
    }

    /// Заполняет прямоугольную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Значение заполнения.
    public void fillRegion(
            int x, int y,
            int width, int height,
            long value)
    {
        checkRegion(x, y, width, height);

        if (width == 0 || height == 0)
        {
            return;
        }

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
            Arrays.fill(_cells, offset, offset + width, value);
            offset += _width;
        }
    }

    /// Заполняет область по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector2Int position,
            Vector2Int size,
            long value)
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
        fillRegion(x, y, width, height, 0L);
    }

    /// Обнуляет область по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    public void clearRegion(Vector2Int position, Vector2Int size)
    {
        fillRegion(position, size, 0L);
    }

    /// Заполняет внешнюю границу матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(long value)
    {

        if (_width <= 2 || _height <= 2)
        {
            fill(value);
            return;
        }

        Arrays.fill(_cells, 0, _width, value);

        Arrays.fill(
                _cells,
                _cells.length - _width,
                _cells.length,
                value
        );

        for (var y = 1; y < _height - 1; y++)
        {
            var offset = y * _width;

            _cells[offset] = value;
            _cells[offset + _width - 1] = value;
        }
    }

    /// Заполняет угловые элементы.
    /// @param value Значение заполнения.
    public void fillCorners(long value)
    {
        _cells[0] = value;
        _cells[_width - 1] = value;
        _cells[_cells.length - _width] = value;
        _cells[_cells.length - 1] = value;
    }

    /// Заполняет главную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(long value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(i, i)] = value;
        }
    }

    /// Заполняет побочную диагональ.
    /// @param value Значение заполнения.
    public void fillAntiDiagonal(long value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[indexUnchecked(_width - 1 - i, i)] = value;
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

    /// Возвращает независимую копию строки.
    /// @param y Индекс строки.
    /// @return Массив элементов строки.
    public long[] getRow(int y)
    {
        checkRow(y);

        var offset = y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает независимую копию столбца.
    /// @param x Индекс столбца.
    /// @return Массив элементов столбца.
    public long[] getColumn(int x)
    {
        checkColumn(x);

        var result = new long[_height];

        for (var y = 0; y < _height; y++)
        {
            result[y] = _cells[y * _width + x];
        }

        return result;
    }

    /// Копирует строку в существующий массив.
    /// @param y Индекс строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyRow(int y, long[] destination, int offset)
    {
        checkRow(y);
        checkArrayRange(destination.length, offset, _width);

        System.arraycopy(
                _cells, y * _width,
                destination, offset,
                _width
        );
    }

    /// Копирует столбец в существующий массив.
    /// @param x Индекс столбца.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс записи.
    public void copyColumn(int x, long[] destination, int offset)
    {
        checkColumn(x);

        checkArrayRange(destination.length, offset, _height);

        for (var y = 0; y < _height; y++)
        {
            destination[offset + y] = _cells[y * _width + x];
        }
    }

    /// Устанавливает элементы строки.
    /// @param y Индекс строки.
    /// @param values Массив новых значений.
    public void setRow(int y, long[] values)
    {
        checkArrayLength(values.length, _width);
        copyRowFrom(y, values, 0);
    }

    /// Устанавливает элементы столбца.
    /// @param x Индекс столбца.
    /// @param values Массив новых значений.
    public void setColumn(int x, long[] values)
    {
        checkArrayLength(values.length, height());
        copyColumnFrom(x, values, 0);
    }

    /// Копирует элементы массива в указанную строку.
    /// @param y Индекс строки.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс чтения.
    public void copyRowFrom(int y, long[] source, int offset)
    {
        checkRow(y);
        checkArrayRange(source.length, offset, _width);

        System.arraycopy(
                source, offset,
                _cells, y * _width,
                _width
        );
    }

    /// Копирует элементы массива в указанный столбец.
    /// @param x Индекс столбца.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс чтения.
    public void copyColumnFrom(int x, long[] source, int offset)
    {
        checkColumn(x);

        checkArrayRange(source.length, offset, _height);

        for (var y = 0; y < _height; y++)
        {
            _cells[y * _width + x] = source[offset + y];
        }
    }

    /// Меняет местами две строки.
    /// @param first Индекс первой строки.
    /// @param second Индекс второй строки.
    public void swapRows(int first, int second)
    {
        checkRow(first);
        checkRow(second);

        if (first != second)
        {
            swapRanges(
                    first * _width,
                    second * _width,
                    _width
            );
        }
    }

    /// Меняет местами два столбца.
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
    public void add(Matrix2DLong other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] += other._cells[i];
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
    public void subtract(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            clear();
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= other._cells[i];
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
    public void multiplyElements(Matrix2DLong other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= other._cells[i];
        }
    }

    /// Выполняет классическое матричное умножение.
    /// Количество столбцов текущей матрицы должно совпадать
    /// с количеством строк второй матрицы.
    /// Исходные матрицы не изменяются.
    /// @param other Правая матрица.
    /// @return Новая матрица, являющаяся результатом умножения.
    public Matrix2DLong matrixMultiply(Matrix2DLong other)
    {
        if (_width != other.height())
        {
            throw new IllegalArgumentException(
                    "Incompatible matrix dimensions."
            );
        }

        var resultWidth = other._width;
        var resultHeight = height();
        var result = new Matrix2DLong(resultWidth, resultHeight);

        for (var y = 0; y < resultHeight; y++)
        {
            var sourceOffset = y * _width;
            var targetOffset = y * resultWidth;

            for (var k = 0; k < _width; k++)
            {
                var value = _cells[sourceOffset + k];

                if (value == 0)
                {
                    continue;
                }

                var otherOffset = k * resultWidth;

                for (var x = 0; x < resultWidth; x++)
                {
                    result._cells[targetOffset + x] +=
                            value * other._cells[otherOffset + x];
                }
            }
        }

        return result;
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
    public void divideElements(Matrix2DLong other)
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

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= other._cells[i];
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

        if (value == -1)
        {
            negate();
            return;
        }

        if (value > 0 && (value & (value - 1)) == 0)
        {
            shiftRight(Long.numberOfTrailingZeros(value));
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
            throw new IllegalArgumentException(
                    "Modulus must be positive."
            );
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
            _cells[i] = Math.clamp(_cells[i], min, max);
        }
    }

    /// Ограничивает элементы беззнаковым диапазоном.
    /// @param min Минимальное беззнаковое значение.
    /// @param max Максимальное беззнаковое значение.
    public void clampUnsigned(long min, long max)
    {
        if (Long.compareUnsigned(min, max) > 0)
        {
            throw new IllegalArgumentException(
                    "Invalid unsigned range."
            );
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
    public void min(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.min(_cells[i], other._cells[i]);
        }
    }

    /// Выбирает максимальные значения соответствующих элементов.
    /// @param other Сравниваемая матрица.
    public void max(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(_cells[i], other._cells[i]);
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
    public void and(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= other._cells[i];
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
    public void or(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= other._cells[i];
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
    public void xor(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            clear();
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= other._cells[i];
        }
    }

    /// Сбрасывает биты, присутствующие в указанной маске.
    /// @param mask Битовая маска.
    public void andNot(long mask)
    {
        and(~mask);
    }

    /// Сбрасывает биты, присутствующие в соответствующих элементах.
    /// @param other Матрица битовых масок.
    public void andNot(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            clear();
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= ~other._cells[i];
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
        var distance = bits & 63;

        if (distance == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Long.rotateLeft(_cells[i], distance);
        }
    }

    /// Циклически сдвигает биты элементов вправо.
    /// @param bits Количество битов сдвига.
    public void rotateBitsRight(int bits)
    {
        rotateBitsLeft(-bits);
    }

    /// Возвращает состояние отдельного бита.
    /// @param index Линейный индекс элемента.
    /// @param bit Индекс бита от 0 до 63.
    /// @return true, если бит установлен.
    public boolean getBit(int index, int bit)
    {
        checkBit(bit);

        return (_cells[index] & (1L << bit)) != 0;
    }

    /// Возвращает состояние отдельного бита по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param bit Индекс бита от 0 до 63.
    /// @return true, если бит установлен.
    public boolean getBit(int x, int y, int bit)
    {
        return getBit(index(x, y), bit);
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
    /// @param bit Индекс бита от 0 до 63.
    /// @param value Новое состояние бита.
    public void setBit(int x, int y, int bit, boolean value)
    {
        setBit(index(x, y), bit, value);
    }

    /// Инвертирует отдельный бит элемента.
    /// @param index Линейный индекс элемента.
    /// @param bit Индекс бита от 0 до 63.
    /// @return Новое состояние бита.
    public boolean toggleBit(int index, int bit)
    {
        checkBit(bit);

        var mask = 1L << bit;

        return ((_cells[index] ^= mask) & mask) != 0;
    }

    /// Инвертирует отдельный бит по координатам.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param bit Индекс бита от 0 до 63.
    /// @return Новое состояние бита.
    public boolean toggleBit(int x, int y, int bit)
    {
        return toggleBit(index(x, y), bit);
    }

    /// Подсчитывает количество установленных битов.
    /// @return Общее количество единичных битов.
    public long countBits()
    {
        var result = 0L;

        for (var value : _cells)
        {
            result += Long.bitCount(value);
        }

        return result;
    }

    /// Подсчитывает элементы, содержащие все биты маски.
    /// @param mask Битовая маска.
    /// @return Количество подходящих элементов.
    public int countMask(long mask)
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
    /// @return Минимальный элемент в битовом представлении long.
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
    /// @return Максимальный элемент в битовом представлении long.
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

        return Math.fma(
                (double) high,
                0x1.0p64,
                unsignedToDouble(low)
        );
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
    /// @return Квадрат нормы Фробениуса.
    public double normSquared()
    {
        var result = 0.0;

        for (var value : _cells)
        {
            var component = (double) value;

            result = Math.fma(component, component, result);
        }

        return result;
    }

    /// Вычисляет норму Фробениуса.
    /// @return Квадратный корень из суммы квадратов элементов.
    public double norm()
    {
        return Math.sqrt(normSquared());
    }

    /// Вычисляет скалярное произведение элементов двух матриц.
    /// @param other Вторая матрица.
    /// @return Сумма произведений соответствующих элементов.
    public double dot(Matrix2DLong other)
    {
        checkSize(other);

        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            result = Math.fma(
                    (double) _cells[i],
                    (double) other._cells[i],
                    result
            );
        }

        return result;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Вторая матрица.
    /// @return Сумма квадратов разностей элементов.
    public double distanceSquared(Matrix2DLong other)
    {
        checkSize(other);

        if (this == other)
        {
            return 0.0;
        }

        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = differenceDouble(
                    _cells[i],
                    other._cells[i]
            );

            result = Math.fma(difference, difference, result);
        }

        return result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// @param other Вторая матрица.
    /// @return Евклидово расстояние.
    public double distance(Matrix2DLong other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Вычисляет дисперсию генеральной совокупности.
    /// Использует алгоритм Уэлфорда со смещённым началом отсчёта.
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

    /// Вычисляет стандартное отклонение.
    /// @return Квадратный корень из дисперсии.
    public double standardDeviation()
    {
        return Math.sqrt(variance());
    }

    /// Вычисляет сумму элементов главной диагонали.
    /// Допускает циклическое переполнение.
    /// @return Сумма диагональных элементов.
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

    /// Вычисляет след квадратной матрицы.
    /// @return Сумма элементов главной диагонали.
    public long trace()
    {
        checkSquare();

        return diagonalSum();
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

        if (min == max)
        {
            return count(min);
        }

        if (min == Long.MIN_VALUE && max == Long.MAX_VALUE)
        {
            return _cells.length;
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
            throw new IllegalArgumentException(
                    "Invalid unsigned range."
            );
        }

        if (min == max)
        {
            return count(min);
        }

        if (min == 0 && max == -1L)
        {
            return _cells.length;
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
            throw new IllegalArgumentException(
                    "Invalid histogram parameters."
            );
        }

        var result = new int[bins];

        if (min == max || bins == 1)
        {
            result[0] = countInRange(min, max);
            return result;
        }

        var scale = bins / differenceDouble(max, min);

        for (var value : _cells)
        {
            if (value >= min && value <= max)
            {
                var offset = differenceDouble(value, min);
                var index = Math.min(
                        bins - 1,
                        (int) (offset * scale)
                );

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

    /// Находит первое вхождение начиная с указанного индекса.
    /// @param value Искомое значение.
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или −1.
    public int indexOf(long value, int start)
    {
        if (start < 0 || start > _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid start index.");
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
        if (mask == 0)
        {
            return 0;
        }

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
    public Vector2Int find(long value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Находит позицию первого элемента, содержащего все биты маски.
    /// @param mask Искомая битовая маска.
    /// @return Позиция элемента или null.
    public Vector2Int findMask(long mask)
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
    public void flipHorizontal()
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
    public void flipVertical()
    {

        for (var y = 0; y < _height / 2; y++)
        {
            swapRanges(
                    y * _width,
                    (_height - 1 - y) * _width,
                    _width
            );
        }
    }

    /// Отражает матрицу вдоль оси X.
    public void flipX()
    {
        flipHorizontal();
    }

    /// Отражает матрицу вдоль оси Y.
    public void flipY()
    {
        flipVertical();
    }

    /// Транспонирует матрицу, меняя местами оси X и Y.
    /// @return Новая транспонированная матрица.
    @SuppressWarnings("SuspiciousNameCombination")
    public Matrix2DLong transpose()
    {
        var newWidth = height();
        var newHeight = _width;
        var result = new Matrix2DLong(newWidth, newHeight);

        for (var y = 0; y < newWidth; y++)
        {
            var source = y * _width;
            var target = y;

            for (var x = 0; x < newHeight; x++)
            {
                result._cells[target] = _cells[source + x];
                target += newWidth;
            }
        }

        return result;
    }

    /// Транспонирует квадратную матрицу без создания копии.
    public void transposeInPlace()
    {
        checkSquare();

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y + 1; x < _width; x++)
            {
                swap(offset + x, x * _width + y);
            }
        }
    }

    /// Поворачивает матрицу на 90 градусов против часовой стрелки.
    /// Ось Y направлена вверх.
    /// @return Новая повёрнутая матрица.
    @SuppressWarnings("SuspiciousNameCombination")
    public Matrix2DLong rotateLeft()
    {
        var newWidth = height();
        var newHeight = _width;
        var result = new Matrix2DLong(newWidth, newHeight);

        for (var y = 0; y < newWidth; y++)
        {
            var source = y * _width;
            var target = newWidth - 1 - y;

            for (var x = 0; x < newHeight; x++)
            {
                result._cells[target] = _cells[source + x];
                target += newWidth;
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 90 градусов по часовой стрелке.
    /// Ось Y направлена вверх.
    /// @return Новая повёрнутая матрица.
    @SuppressWarnings("SuspiciousNameCombination")
    public Matrix2DLong rotateRight()
    {
        var newWidth = height();
        var newHeight = _width;
        var result = new Matrix2DLong(newWidth, newHeight);

        for (var y = 0; y < newWidth; y++)
        {
            var source = y * _width;
            var target = (newHeight - 1) * newWidth + y;

            for (var x = 0; x < newHeight; x++)
            {
                result._cells[target] = _cells[source + x];
                target -= newWidth;
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 90 градусов против часовой стрелки.
    /// @return Новая повёрнутая матрица.
    public Matrix2DLong rotate90()
    {
        return rotateLeft();
    }

    /// Поворачивает матрицу на 270 градусов против часовой стрелки.
    /// @return Новая повёрнутая матрица.
    public Matrix2DLong rotate270()
    {
        return rotateRight();
    }

    /// Поворачивает квадратную матрицу на 90 градусов влево.
    /// Не создаёт дополнительную матрицу.
    public void rotateLeftInPlace()
    {
        rotateSquareInPlace(true);
    }

    /// Поворачивает квадратную матрицу на 90 градусов вправо.
    /// Не создаёт дополнительную матрицу.
    public void rotateRightInPlace()
    {
        rotateSquareInPlace(false);
    }

    /// Поворачивает квадратную матрицу на 90 градусов.
    public void rotate90InPlace()
    {
        rotateLeftInPlace();
    }

    /// Поворачивает квадратную матрицу на 270 градусов.
    public void rotate270InPlace()
    {
        rotateRightInPlace();
    }

    /// Поворачивает матрицу на 180 градусов без создания копии.
    public void rotate180()
    {
        reverseRange(0, _cells.length);
    }

    /// Отражает матрицу одновременно вдоль обеих осей.
    public void reverse()
    {
        rotate180();
    }

    /// Создаёт сдвинутую копию матрицы.
    /// Освободившиеся элементы заполняются нулями.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @return Новая матрица.
    public Matrix2DLong shift(int x, int y)
    {
        return shift(x, y, 0L);
    }

    /// Создаёт сдвинутую копию матрицы.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @param defaultValue Значение освободившихся элементов.
    /// @return Новая матрица.
    public Matrix2DLong shift(int x, int y, long defaultValue)
    {
        if ((x | y) == 0)
        {
            return copy();
        }

        var result = new Matrix2DLong(_width, _height, defaultValue);

        if (x <= -_width || x >= _width
                || y <= -_height || y >= _height)
        {
            return result;
        }

        var sourceX = Math.max(0, -x);
        var sourceY = Math.max(0, -y);
        var targetX = Math.max(0, x);
        var targetY = Math.max(0, y);

        var copyWidth = _width - Math.abs(x);
        var copyHeight = _height - Math.abs(y);

        result.copyRegionUnchecked(
                this,
                sourceX, sourceY,
                targetX, targetY,
                copyWidth, copyHeight
        );

        return result;
    }

    /// Создаёт независимую копию матрицы.
    /// @return Новая матрица.
    public Matrix2DLong copy()
    {
        return new Matrix2DLong(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица такого же размера.
    public void copyFrom(Matrix2DLong other)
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
    /// @param width Положительная ширина области.
    /// @param height Положительная высота области.
    /// @return Новая матрица указанной области.
    public Matrix2DLong subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DLong(width, height);

        result.copyRegionUnchecked(
                this,
                x, y,
                0, 0,
                width, height
        );

        return result;
    }

    /// Создаёт копию области по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @return Новая матрица указанной области.
    public Matrix2DLong subMatrix(
            Vector2Int position,
            Vector2Int size)
    {
        return subMatrix(
                position.x(), position.y(),
                size.x(), size.y()
        );
    }

    /// Вставляет другую матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    public void paste(Matrix2DLong source, int x, int y)
    {
        copyRegion(
                source,
                0, 0,
                x, y,
                source._width, source.height()
        );
    }

    /// Вставляет другую матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Начальная позиция.
    public void paste(Matrix2DLong source, Vector2Int position)
    {
        paste(source, position.x(), position.y());
    }

    /// Копирует область между матрицами.
    /// Поддерживает перекрывающиеся области одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void copyRegion(
            Matrix2DLong source,
            int sourceX, int sourceY,
            int targetX, int targetY,
            int width, int height)
    {
        source.checkRegion(sourceX, sourceY, width, height);
        checkRegion(targetX, targetY, width, height);

        if (width == 0 || height == 0)
        {
            return;
        }

        copyRegionUnchecked(
                source,
                sourceX, sourceY,
                targetX, targetY,
                width, height
        );
    }

    /// Копирует область по векторам позиций и размера.
    /// @param source Исходная матрица.
    /// @param sourcePosition Начальная позиция источника.
    /// @param targetPosition Начальная позиция назначения.
    /// @param size Размер копируемой области.
    public void copyRegion(
            Matrix2DLong source,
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

    /// Создаёт матрицу нового размера с сохранением элементов.
    /// Новые элементы заполняются нулями.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица нового размера.
    public Matrix2DLong resize(int width, int height)
    {
        return resize(width, height, 0L);
    }

    /// Создаёт матрицу нового размера с заполнением новых элементов.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых элементов.
    /// @return Матрица нового размера.
    public Matrix2DLong resize(
            int width,
            int height,
            long defaultValue)
    {
        var result = new Matrix2DLong(width, height, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0,
                0, 0,
                Math.min(width, _width),
                Math.min(height, height())
        );

        return result;
    }

    /// Изменяет размеры копии без изменения порядка элементов.
    /// Общее количество элементов должно сохраняться.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица новой формы.
    public Matrix2DLong reshape(int width, int height)
    {
        return new Matrix2DLong(width, height, _cells);
    }

    /// Масштабирует матрицу методом ближайшего соседа.
    /// Сохраняет целочисленные значения без интерполяции.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Масштабированная матрица.
    public Matrix2DLong resample(int width, int height)
    {
        var result = new Matrix2DLong(width, height);

        if (width == _width && height == height())
        {
            result.copyFrom(this);
            return result;
        }

        var sourceHeight = height();
        var xIndices = samplingIndices(_width, width);
        var target = 0;

        for (var y = 0; y < height; y++)
        {
            var sourceY = nearestIndex(y, sourceHeight, height);
            var sourceOffset = sourceY * _width;

            for (var x = 0; x < width; x++)
            {
                result._cells[target++] =
                        _cells[sourceOffset + xIndices[x]];
            }
        }

        return result;
    }

    /// Возвращает значение ближайшего элемента.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Значение ближайшего элемента.
    public long sampleNearest(double x, double y)
    {

        if (!Double.isFinite(x) || !Double.isFinite(y)
                || x < 0.0 || x > _width - 1.0
                || y < 0.0 || y > _height - 1.0)
        {
            throw new IndexOutOfBoundsException(
                    "Position outside matrix."
            );
        }

        return getUnchecked(
                (int) Math.round(x),
                (int) Math.round(y)
        );
    }

    /// Возвращает ближайший элемент с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Значение ближайшего элемента.
    public long sampleNearestClamped(double x, double y)
    {
        if (Double.isNaN(x) || Double.isNaN(y))
        {
            throw new IllegalArgumentException("Invalid coordinates.");
        }

        return getUnchecked(
                (int) Math.round(
                        Math.clamp(x, 0.0, _width - 1.0)
                ),
                (int) Math.round(
                        Math.clamp(y, 0.0, height() - 1.0)
                )
        );
    }

    /// Создаёт единичную квадратную матрицу.
    /// @param size Размер матрицы.
    /// @return Матрица с единицами на главной диагонали.
    public static Matrix2DLong identity(int size)
    {
        var result = new Matrix2DLong(size, size);

        result.fillDiagonal(1L);

        return result;
    }

    /// Преобразует матрицу в Matrix2DByte.
    /// Значения за пределами byte циклически переполняются.
    /// @return Новая матрица типа byte.
    public Matrix2DByte toMatrix2DByte()
    {
        var result = new Matrix2DByte(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (byte) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DShort.
    /// Значения за пределами short циклически переполняются.
    /// @return Новая матрица типа short.
    public Matrix2DShort toMatrix2DShort()
    {
        var result = new Matrix2DShort(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (short) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DInt.
    /// Значения за пределами int циклически переполняются.
    /// @return Новая матрица типа int.
    public Matrix2DInt toMatrix2DInt()
    {
        var result = new Matrix2DInt(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (int) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DFloat.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица типа float.
    public Matrix2DFloat toMatrix2DFloat()
    {
        var result = new Matrix2DFloat(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (float) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DDouble.
    /// При преобразовании возможна потеря точности.
    /// @return Новая матрица типа double.
    public Matrix2DDouble toMatrix2DDouble()
    {
        var result = new Matrix2DDouble(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            result.set(i, (double) _cells[i]);
        }

        return result;
    }

    /// Преобразует матрицу в битовую матрицу.
    /// Ненулевые элементы преобразуются в true.
    /// @return Новая битовая матрица.
    public Matrix2DBit toMatrix2DBit()
    {
        var result = new Matrix2DBit(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            if (_cells[i] != 0)
            {
                result.set(i, true);
            }
        }

        return result;
    }

    /// Преобразует матрицу в битовую по указанному порогу.
    /// @param threshold Минимальное значение для установки бита.
    /// @return Новая битовая матрица.
    public Matrix2DBit toMatrix2DBit(long threshold)
    {
        var result = new Matrix2DBit(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            if (_cells[i] >= threshold)
            {
                result.set(i, true);
            }
        }

        return result;
    }

    /// Создаёт матрицу из знаковых компонентов byte.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix2DLong fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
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
    public static Matrix2DLong fromMatrix2DByteUnsigned(
            Matrix2DByte source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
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
    public static Matrix2DLong fromMatrix2DShort(Matrix2DShort source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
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
    public static Matrix2DLong fromMatrix2DShortUnsigned(
            Matrix2DShort source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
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
    public static Matrix2DLong fromMatrix2DInt(Matrix2DInt source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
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
    public static Matrix2DLong fromMatrix2DIntUnsigned(
            Matrix2DInt source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = Integer.toUnsignedLong(source.get(i));
        }

        return result;
    }

    /// Создаёт матрицу из компонентов float.
    /// Преобразование выполняется согласно правилам Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix2DLong fromMatrix2DFloat(Matrix2DFloat source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (long) source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из компонентов double.
    /// Преобразование выполняется согласно правилам Java.
    /// @param source Исходная матрица.
    /// @return Новая матрица типа long.
    public static Matrix2DLong fromMatrix2DDouble(
            Matrix2DDouble source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (long) source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из битовых компонентов.
    /// false преобразуется в 0, true преобразуется в 1.
    /// @param source Исходная битовая матрица.
    /// @return Новая матрица типа long.
    public static Matrix2DLong fromMatrix2DBit(Matrix2DBit source)
    {
        var result = new Matrix2DLong(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i) ? 1L : 0L;
        }

        return result;
    }

    /// Возвращает независимую копию внутреннего массива.
    /// @return Массив элементов в порядке X, Y.
    public long[] toArray()
    {
        return _cells.clone();
    }

    /// Преобразует элементы в массив double.
    /// При преобразовании возможна потеря точности.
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

    /// Преобразует матрицу в двумерный массив.
    /// @return Массив с индексами [y][x].
    public long[][] toArray2D()
    {
        var result = new long[_height][_width];

        for (var y = 0; y < _height; y++)
        {
            System.arraycopy(
                    _cells, y * _width,
                    result[y], 0,
                    _width
            );
        }

        return result;
    }

    /// Создаёт матрицу из прямоугольного двумерного массива.
    /// @param values Исходный массив с индексами [y][x].
    /// @return Новая матрица.
    public static Matrix2DLong fromArray(long[][] values)
    {
        if (values.length == 0
                || values[0] == null
                || values[0].length == 0)
        {
            throw new IllegalArgumentException(
                    "Array must not be empty."
            );
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DLong(width, height);

        for (var y = 0; y < height; y++)
        {
            var row = values[y];

            if (row == null || row.length != width)
            {
                throw new IllegalArgumentException(
                        "Array must be rectangular."
                );
            }

            System.arraycopy(
                    row, 0,
                    result._cells, y * width,
                    width
            );
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если координаты находятся внутри матрицы.
    @Override
    public boolean contains(int x, int y)
    {
        return (x | y) >= 0
                && x < _width
                && y < _height;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Проверяемая позиция.
    /// @return true, если позиция находится внутри матрицы.
    @Override
    public boolean contains(Vector2Int position)
    {
        return contains(position.x(), position.y());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Проверяемый индекс.
    /// @return true, если индекс находится внутри массива.
    @Override
    public boolean contains(int index)
    {
        return index >= 0 && index < _cells.length;
    }

    /// Проверяет полное вхождение прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(
            int x, int y,
            int width, int height)
    {
        return (x | y | width | height) >= 0
                && x <= _width - width
                && y <= height() - height;
    }

    /// Проверяет полное вхождение области по позиции и размеру.
    /// @param position Начальная позиция.
    /// @param size Размер области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(
            Vector2Int position,
            Vector2Int size)
    {
        return containsRegion(
                position.x(), position.y(),
                size.x(), size.y()
        );
    }

    /// Проверяет принадлежность элемента внешней границе.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если элемент находится на границе.
    @Override
    public boolean isBorder(int x, int y)
    {
        return contains(x, y)
                && (x == 0 || x == _width - 1
                || y == 0 || y == height() - 1);
    }

    /// Проверяет принадлежность позиции внешней границе.
    /// @param position Проверяемая позиция.
    /// @return true, если позиция находится на границе.
    public boolean isBorder(Vector2Int position)
    {
        return isBorder(position.x(), position.y());
    }

    /// Проверяет принадлежность элемента углу матрицы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если элемент находится в углу.
    @Override
    public boolean isCorner(int x, int y)
    {
        return contains(x, y)
                && (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1);
    }

    /// Проверяет принадлежность позиции углу матрицы.
    /// @param position Проверяемая позиция.
    /// @return true, если позиция находится в углу.
    public boolean isCorner(Vector2Int position)
    {
        return isCorner(position.x(), position.y());
    }

    /// Проверяет принадлежность элемента главной диагонали.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если элемент находится на главной диагонали.
    public boolean isDiagonal(int x, int y)
    {
        return x == y && contains(x, y);
    }

    /// Проверяет равенство ширины и высоты.
    /// @return true, если матрица квадратная.
    @Override
    public boolean isSquare()
    {
        return _width == _height;
    }

    /// Проверяет равенство размеров двух матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DLong other)
    {
        return other != null
                && _width == other._width
                && _cells.length == other._cells.length;
    }

    /// Проверяет, заполнена ли матрица нулями.
    /// @return true, если все элементы равны нулю.
    @Override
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

    /// Проверяет заполненность указанной строки.
    /// @param y Индекс строки.
    /// @param value Проверяемое значение.
    /// @return true, если все элементы строки равны value.
    public boolean isRowFilled(int y, long value)
    {
        checkRow(y);

        var offset = y * _width;
        var end = offset + _width;

        for (var i = offset; i < end; i++)
        {
            if (_cells[i] != value)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет заполненность указанного столбца.
    /// @param x Индекс столбца.
    /// @param value Проверяемое значение.
    /// @return true, если все элементы столбца равны value.
    public boolean isColumnFilled(int x, long value)
    {
        checkColumn(x);

        for (var y = 0; y < _height; y++)
        {
            if (_cells[y * _width + x] != value)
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

        for (var y = 0; y < _height; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                if (x != y && _cells[offset + x] != 0)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет, является ли матрица единичной.
    /// @return true, если матрица квадратная и содержит единицы
    /// на главной диагонали и нули в остальных элементах.
    public boolean isIdentity()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                var expected = x == y ? 1L : 0L;

                if (_cells[offset + x] != expected)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет симметричность относительно главной диагонали.
    /// @return true, если матрица квадратная и равна транспонированной.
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

    /// Проверяет зеркальную симметрию вдоль оси X.
    /// @return true, если противоположные столбцы равны.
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
    /// @return true, если противоположные строки равны.
    public boolean isSymmetricY()
    {

        for (var y = 0; y < _height / 2; y++)
        {
            var first = y * _width;
            var second = (_height - 1 - y) * _width;

            if (!Arrays.equals(
                    _cells, first, first + _width,
                    _cells, second, second + _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет центральную симметрию матрицы.
    /// @return true, если поворот на 180 градусов не изменяет матрицу.
    public boolean isCentralSymmetric()
    {
        var half = _cells.length / 2;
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

    /// Копирует область без повторной проверки границ.
    /// @param source Исходная матрица.
    /// @param sourceX Координата X источника.
    /// @param sourceY Координата Y источника.
    /// @param targetX Координата X назначения.
    /// @param targetY Координата Y назначения.
    /// @param width Ширина области.
    /// @param height Высота области.
    private void copyRegionUnchecked(
            Matrix2DLong source,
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
                    source._cells, sourceOffset,
                    _cells, targetOffset,
                    width * height
            );

            return;
        }

        if (source == this && targetOffset > sourceOffset)
        {
            for (var y = height - 1; y >= 0; y--)
            {
                System.arraycopy(
                        source._cells,
                        sourceOffset + y * source._width,
                        _cells,
                        targetOffset + y * _width,
                        width
                );
            }

            return;
        }

        for (var y = 0; y < height; y++)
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

    /// Поворачивает квадратную матрицу циклической перестановкой элементов.
    /// Каждый перемещаемый элемент записывается один раз.
    /// @param left true для поворота влево, false для поворота вправо.
    private void rotateSquareInPlace(boolean left)
    {
        checkSquare();

        var last = _width - 1;
        var half = _width / 2;

        for (var layer = 0; layer < half; layer++)
        {
            var end = last - layer;

            for (var i = layer; i < end; i++)
            {
                var opposite = last - i;

                var a = indexUnchecked(i, layer);
                var b = indexUnchecked(end, i);
                var c = indexUnchecked(opposite, end);
                var d = indexUnchecked(layer, opposite);

                var value = _cells[a];

                if (left)
                {
                    _cells[a] = _cells[d];
                    _cells[d] = _cells[c];
                    _cells[c] = _cells[b];
                    _cells[b] = value;
                }
                else
                {
                    _cells[a] = _cells[b];
                    _cells[b] = _cells[c];
                    _cells[c] = _cells[d];
                    _cells[d] = value;
                }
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

    /// Вычисляет индекс ближайшего исходного элемента.
    /// @param index Индекс элемента новой матрицы.
    /// @param sourceSize Исходный размер оси.
    /// @param targetSize Новый размер оси.
    /// @return Индекс ближайшего исходного элемента.
    private static int nearestIndex(
            int index,
            int sourceSize,
            int targetSize)
    {
        if (targetSize == 1)
        {
            return (sourceSize - 1) / 2;
        }

        var denominator = targetSize - 1L;
        var sourceMax = sourceSize - 1L;

        return (int) (
                (index * sourceMax + denominator / 2) / denominator
        );
    }

    /// Вычисляет индексы ближайших соседей для масштабирования.
    /// @param sourceSize Исходный размер оси.
    /// @param targetSize Новый размер оси.
    /// @return Массив индексов исходных элементов.
    private static int[] samplingIndices(
            int sourceSize,
            int targetSize)
    {
        var result = new int[targetSize];

        if (targetSize == 1)
        {
            result[0] = (sourceSize - 1) / 2;
            return result;
        }

        var denominator = targetSize - 1L;
        var sourceMax = sourceSize - 1L;
        var numerator = denominator / 2;

        for (var i = 0; i < targetSize; i++)
        {
            result[i] = (int) (numerator / denominator);
            numerator += sourceMax;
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
    /// @return Количество элементов.
    private static int calculateLength(int width, int height)
    {
        if (width <= 0 || height <= 0)
        {
            throw new IllegalArgumentException(
                    "Matrix dimensions must be positive."
            );
        }

        return Math.multiplyExact(width, height);
    }

    /// Проверяет допустимость координат.
    /// @param x Координата X.
    /// @param y Координата Y.
    private void checkBounds(int x, int y)
    {
        if (!contains(x, y))
        {
            throw new IndexOutOfBoundsException(
                    "Position outside matrix: " + x + ", " + y
            );
        }
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Проверяемый индекс.
    private void checkIndex(int index)
    {
        if (!contains(index))
        {
            throw new IndexOutOfBoundsException(
                    "Invalid index: " + index
            );
        }
    }

    /// Проверяет допустимость индекса строки.
    /// @param y Индекс строки.
    private void checkRow(int y)
    {
        if (y < 0 || (long) y * _width >= _cells.length)
        {
            throw new IndexOutOfBoundsException(
                    "Invalid row: " + y
            );
        }
    }

    /// Проверяет допустимость индекса столбца.
    /// @param x Индекс столбца.
    private void checkColumn(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException(
                    "Invalid column: " + x
            );
        }
    }

    /// Проверяет полное вхождение области в матрицу.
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
            throw new IndexOutOfBoundsException(
                    "Region outside matrix."
            );
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    private void checkSize(Matrix2DLong other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException(
                    "Matrix size mismatch."
            );
        }
    }

    /// Проверяет квадратную форму матрицы.
    private void checkSquare()
    {
        if (!isSquare())
        {
            throw new IllegalStateException(
                    "Matrix must be square."
            );
        }
    }

    /// Проверяет допустимость индекса бита.
    /// @param bit Индекс бита от 0 до 63.
    private static void checkBit(int bit)
    {
        if ((bit & ~63) != 0)
        {
            throw new IllegalArgumentException(
                    "Bit must be between 0 and 63."
            );
        }
    }

    /// Проверяет совпадение длины массива с ожидаемой.
    /// @param length Фактическая длина.
    /// @param expected Ожидаемая длина.
    private static void checkArrayLength(int length, int expected)
    {
        if (length != expected)
        {
            throw new IllegalArgumentException(
                    "Invalid array length."
            );
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param length Длина массива.
    /// @param offset Начальный индекс.
    /// @param count Количество элементов.
    private static void checkArrayRange(
            int length,
            int offset,
            int count)
    {
        if ((offset | count) < 0 || offset > length - count)
        {
            throw new IndexOutOfBoundsException(
                    "Invalid array range."
            );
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

        return object instanceof Matrix2DLong other
                && sameSize(other)
                && Arrays.equals(_cells, other._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении элементов.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        return 31 * _width + Arrays.hashCode(_cells);
    }

    /// Возвращает строковое представление размеров матрицы.
    /// @return Строковое описание матрицы.
    @Override
    public String toString()
    {
        return "Matrix2DLong[" + _width + "x" + height() + "]";
    }
}
