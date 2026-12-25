package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная матрица на основе одномерного массива short.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Ширина и высота хранятся в отдельных полях.
/// Поддерживает знаковые и беззнаковые значения, арифметические,
/// побитовые и геометрические операции, а также работу с областями.
/// Арифметические операции допускают циклическое переполнение short.
@SuppressWarnings({"unused", "SuspiciousNameCombination", "GrazieInspection"})
public final class Matrix2DShort implements Matrix2D
{
    private final int _width;
    private final int _height;
    private final short[] _cells;

    /// Создаёт двумерную матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DShort(int width, int height)
    {
        _width = width;
        _height = height;
        _cells = new short[calculateLength(width, height)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DShort(int width, int height, short value)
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
    public Matrix2DShort(int width, int height, short[] cells)
    {
        if (cells.length != calculateLength(width, height))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _width = width;
        _height = height;
        _cells = cells.clone();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix2DShort(Matrix2DShort other)
    {
        _width = other._width;
        _height = other._height;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DShort(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DShort(Vector2Int size, short value)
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
        return _height;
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
    public short get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public short get(Vector2Int position)
    {
        return get(position.x(), position.y());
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
    /// @return Значение ячейки.
    public short getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(int x, int y)
    {
        return get(x, y) & 0xFFFF;
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(Vector2Int position)
    {
        return getUnsigned(position.x(), position.y());
    }

    /// Возвращает беззнаковое значение по индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение от 0 до 65535.
    public int getUnsigned(int index)
    {
        return _cells[index] & 0xFFFF;
    }

    /// Возвращает беззнаковое значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение от 0 до 65535.
    public int getUnsignedUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)] & 0xFFFF;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public short getOrDefault(int x, int y, short defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public short getOrDefault(Vector2Int position, short defaultValue)
    {
        return getOrDefault(position.x(), position.y(), defaultValue);
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void set(int x, int y, short value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector2Int position, short value)
    {
        set(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, short value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение от 0 до 65535.
    public void setUnsigned(int x, int y, int value)
    {
        checkUnsigned(value);

        set(x, y, (short)value);
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Значение от 0 до 65535.
    public void setUnsigned(Vector2Int position, int value)
    {
        setUnsigned(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    public void setUnsignedUnchecked(int x, int y, int value)
    {
        _cells[indexUnchecked(x, y)] = (short)value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, short value)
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
    public boolean trySet(Vector2Int position, short value)
    {
        return trySet(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public short getAndSet(int x, int y, short value)
    {
        return getAndSet(index(x, y), value);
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
    /// @param x2 Координата X второй ячейки.
    /// @param y2 Координата Y второй ячейки.
    public void swap(int x1, int y1, int x2, int y2)
    {
        swap(index(x1, y1), index(x2, y2));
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
    @Override
    public void clear()
    {
        Arrays.fill(_cells, (short)0);
    }

    /// Обнуляет одну ячейку.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    public void clear(int x, int y)
    {
        _cells[index(x, y)] = 0;
    }

    /// Заполняет строку заданным значением.
    /// @param y Индекс строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, short value)
    {
        checkY(y);

        var offset = y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет столбец заданным значением.
    /// @param x Индекс столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, short value)
    {
        checkX(x);

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            _cells[offset + x] = value;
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
            short value)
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

    /// Обнуляет прямоугольную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void clearRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, (short)0);
    }

    /// Заполняет внешнюю границу матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(short value)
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

    /// Заполняет главную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillDiagonal(short value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[i * _width + i] = value;
        }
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

    /// Возвращает копию строки.
    /// @param y Индекс строки.
    /// @return Массив значений строки.
    public short[] getRow(int y)
    {
        checkY(y);

        var offset = y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает копию столбца.
    /// @param x Индекс столбца.
    /// @return Массив значений столбца.
    public short[] getColumn(int x)
    {
        checkX(x);

        var height = height();
        var result = new short[height];

        for (var y = 0; y < height; y++)
        {
            result[y] = _cells[y * _width + x];
        }

        return result;
    }

    /// Заменяет значения строки.
    /// @param y Индекс строки.
    /// @param values Новые значения строки.
    public void setRow(int y, short[] values)
    {
        checkY(y);

        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid row length");
        }

        System.arraycopy(values, 0, _cells, y * _width, _width);
    }

    /// Заменяет значения столбца.
    /// @param x Индекс столбца.
    /// @param values Новые значения столбца.
    public void setColumn(int x, short[] values)
    {
        checkX(x);

        var height = height();

        if (values.length != height)
        {
            throw new IllegalArgumentException("Invalid column length");
        }

        for (var y = 0; y < height; y++)
        {
            _cells[y * _width + x] = values[y];
        }
    }

    /// Копирует строку в существующий массив.
    /// @param y Индекс строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyRow(int y, short[] destination, int offset)
    {
        checkY(y);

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
    public void copyColumn(int x, short[] destination, int offset)
    {
        checkX(x);

        var height = height();

        checkArrayRange(destination, offset, height);

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[y * _width + x];
        }
    }

    /// Обменивает значения двух строк.
    /// @param first Индекс первой строки.
    /// @param second Индекс второй строки.
    public void swapRows(int first, int second)
    {
        checkY(first);
        checkY(second);

        if (first == second)
        {
            return;
        }

        swapRanges(first * _width, second * _width, _width);
    }

    /// Обменивает значения двух столбцов.
    /// @param first Индекс первого столбца.
    /// @param second Индекс второго столбца.
    public void swapColumns(int first, int second)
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
    public void add(Matrix2DShort other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] + other._cells[i]);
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
    public void subtract(Matrix2DShort other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] - other._cells[i]);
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
    public void multiplyElements(Matrix2DShort other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (short)(_cells[i] * other._cells[i]);
        }
    }

    /// Выполняет математическое умножение матриц.
    /// Ширина текущей матрицы должна совпадать с высотой другой.
    /// Результаты сохраняются с циклическим переполнением short.
    /// @param other Правая матрица.
    /// @return Новая матрица произведения.
    public Matrix2DShort multiply(Matrix2DShort other)
    {
        if (_width != other.height())
        {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }

        var height = height();
        var targetWidth = other._width;
        var result = new Matrix2DShort(targetWidth, height);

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

                var rightOffset = k * targetWidth;

                for (var x = 0; x < targetWidth; x++)
                {
                    result._cells[targetOffset + x] = (short)(
                            result._cells[targetOffset + x]
                                    + value * other._cells[rightOffset + x]);
                }
            }
        }

        return result;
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

            _cells[i] = (short)(value < min ? min : Math.min(value, max));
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
    public void and(Matrix2DShort other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= other._cells[i];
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
    public void or(Matrix2DShort other)
    {
        checkSize(other);

        if (other == this)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] |= other._cells[i];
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
    public void xor(Matrix2DShort other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] ^= other._cells[i];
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

            result = Math.min(result, value);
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

    /// Вычисляет сумму значений главной диагонали.
    /// @return Сумма диагональных элементов.
    public long trace()
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        var result = 0L;

        for (var i = 0; i < _width; i++)
        {
            result += _cells[i * _width + i];
        }

        return result;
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
    public Vector2Int find(short value)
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

        for (var y = 0; y < half; y++)
        {
            swapRanges(
                    y * _width,
                    (height - 1 - y) * _width,
                    _width
            );
        }
    }

    /// Создаёт транспонированную матрицу.
    /// Меняет местами координаты X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix2DShort transpose()
    {
        var height = height();
        var result = new Matrix2DShort(height, _width);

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

    /// Транспонирует квадратную матрицу без выделения памяти.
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
                var first = offset + x;
                var second = x * _width + y;
                var value = _cells[first];

                _cells[first] = _cells[second];
                _cells[second] = value;
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов.
    /// Использует декартову систему координат.
    /// @return Повёрнутая матрица.
    public Matrix2DShort rotate90()
    {
        var height = height();
        var result = new Matrix2DShort(height, _width);

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;
            var targetX = height - 1 - y;

            for (var x = 0; x < _width; x++)
            {
                result._cells[x * height + targetX] =
                        _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов без выделения памяти.
    public void rotate180()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов.
    /// Использует декартову систему координат.
    /// @return Повёрнутая матрица.
    public Matrix2DShort rotate270()
    {
        var height = height();
        var result = new Matrix2DShort(height, _width);

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                result._cells[(_width - 1 - x) * height + y] =
                        _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Поворачивает квадратную матрицу на +90 градусов.
    /// Не выделяет дополнительную память.
    /// @throws IllegalStateException Если матрица не квадратная.
    public void rotate90InPlace()
    {
        transposeInPlace();
        flipX();
    }

    /// Поворачивает квадратную матрицу на -90 градусов.
    /// Не выделяет дополнительную память.
    /// @throws IllegalStateException Если матрица не квадратная.
    public void rotate270InPlace()
    {
        transposeInPlace();
        flipY();
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DShort copy()
    {
        return new Matrix2DShort(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DShort other)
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
    public Matrix2DShort subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DShort(width, height);

        result.copyRegionUnchecked(
                this,
                x, y,
                0, 0,
                width, height
        );

        return result;
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Целевая координата X.
    /// @param y Целевая координата Y.
    public void paste(Matrix2DShort source, int x, int y)
    {
        copyRegion(
                source,
                0, 0,
                x, y,
                source._width,
                source.height()
        );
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
            Matrix2DShort source,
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

    /// Копирует прямоугольную область без проверки границ.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    private void copyRegionUnchecked(
            Matrix2DShort source,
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

    /// Создаёт матрицу нового размера.
    /// Сохраняет пересекающуюся область исходной матрицы.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица нового размера.
    public Matrix2DShort resize(int width, int height)
    {
        return resize(width, height, (short)0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DShort resize(
            int width,
            int height,
            short defaultValue)
    {
        var result = new Matrix2DShort(width, height, defaultValue);

        result.copyRegionUnchecked(
                this,
                0, 0,
                0, 0,
                Math.min(_width, width),
                Math.min(height(), height)
        );

        return result;
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Независимая матрица новой формы.
    public Matrix2DShort reshape(int width, int height)
    {
        return new Matrix2DShort(width, height, _cells);
    }

    /// Создаёт единичную квадратную матрицу.
    /// @param size Количество строк и столбцов.
    /// @return Матрица с единицами на главной диагонали.
    public static Matrix2DShort identity(int size)
    {
        var result = new Matrix2DShort(size, size);

        result.fillDiagonal((short)1);

        return result;
    }

    /// Преобразует матрицу в Matrix2DByte.
    /// Значения за пределами byte циклически переполняются.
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

    /// Создаёт матрицу из Matrix2DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами short.
    public static Matrix2DShort fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DShort(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DByte.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 255.
    public static Matrix2DShort fromMatrix2DByteUnsigned(Matrix2DByte source)
    {
        var result = new Matrix2DShort(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = (short)source.getUnsigned(i);
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Y.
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

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив.
    public short[][] toArray2D()
    {
        var height = height();
        var result = new short[height][_width];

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
    public static Matrix2DShort fromArray(short[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DShort(width, height);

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
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если координаты допустимы.
    @Override
    public boolean contains(int x, int y)
    {
        return x >= 0
                && x < _width
                && y >= 0
                && y < height();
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
        return x >= 0
                && y >= 0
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

        return x >= 0
                && x < _width
                && y >= 0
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

    /// Проверяет равенство ширины и высоты матрицы.
    /// @return true, если матрица квадратная.
    @Override
    public boolean isSquare()
    {
        return _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DShort other)
    {
        return _width == other._width
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// @return true, если матрица нулевая.
    @Override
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

    /// Проверяет, является ли матрица диагональной.
    /// @return true, если матрица квадратная и вне диагонали только нули.
    public boolean isDiagonal()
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
                if (x != y && _cells[offset + x] != 0)
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет, является ли матрица единичной.
    /// @return true, если на диагонали единицы, а остальные ячейки нулевые.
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
                if (_cells[offset + x] != (x == y ? 1 : 0))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет симметричность относительно главной диагонали.
    /// @return true, если матрица квадратная и симметричная.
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

    /// Обменивает два диапазона массива, которые не пересекаются.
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
    /// @throws IndexOutOfBoundsException Если координаты недопустимы.
    private void checkBounds(int x, int y)
    {
        if (!contains(x, y))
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

    /// Проверяет допустимость прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @throws IndexOutOfBoundsException Если область выходит за границы.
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
    /// @throws IllegalArgumentException Если размеры не совпадают.
    private void checkSize(Matrix2DShort other)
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
    private static void checkArrayRange(
            short[] array,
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
                || other instanceof Matrix2DShort matrix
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

        builder.append("Matrix2DShort[")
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
