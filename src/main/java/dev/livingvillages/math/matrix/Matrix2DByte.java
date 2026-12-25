package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная матрица на основе одномерного массива byte.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Высота хранится отдельно для быстрого доступа.
/// Поддерживает знаковые и беззнаковые значения, арифметические,
/// побитовые и геометрические операции, а также работу с областями.
/// Арифметические операции допускают циклическое переполнение byte.
@SuppressWarnings({"unused", "SuspiciousNameCombination"})
public final class Matrix2DByte implements Matrix2D
{
    private final int _width;
    private final int _height;
    private final byte[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DByte(int width, int height)
    {
        _width = width;
        _height = height;
        _cells = new byte[calculateLength(width, height)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DByte(int width, int height, byte value)
    {
        this(width, height);

        if (value != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из массива значений.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param cells Исходный массив значений.
    public Matrix2DByte(int width, int height, byte[] cells)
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
    public Matrix2DByte(Matrix2DByte other)
    {
        _width = other._width;
        _height = other._height;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DByte(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DByte(Vector2Int size, byte value)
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
    public byte get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public byte get(Vector2Int position)
    {
        return get(position.x(), position.y());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение ячейки.
    public byte get(int index)
    {
        return _cells[index];
    }

    /// Возвращает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение ячейки.
    public byte getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение от 0 до 255.
    public int getUnsigned(int x, int y)
    {
        return get(x, y) & 0xFF;
    }

    /// Возвращает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение от 0 до 255.
    public int getUnsigned(Vector2Int position)
    {
        return getUnsigned(position.x(), position.y());
    }

    /// Возвращает беззнаковое значение по индексу.
    /// @param index Линейный индекс ячейки.
    /// @return Значение от 0 до 255.
    public int getUnsigned(int index)
    {
        return _cells[index] & 0xFF;
    }

    /// Возвращает беззнаковое значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Значение от 0 до 255.
    public int getUnsignedUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)] & 0xFF;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public byte getOrDefault(int x, int y, byte defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public byte getOrDefault(Vector2Int position, byte defaultValue)
    {
        return getOrDefault(position.x(), position.y(), defaultValue);
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void set(int x, int y, byte value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector2Int position, byte value)
    {
        set(position.x(), position.y(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    public void set(int index, byte value)
    {
        _cells[index] = value;
    }

    /// Устанавливает значение без проверки координат.
    /// Координаты должны находиться внутри матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, byte value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Значение от 0 до 255.
    public void setUnsigned(int x, int y, int value)
    {
        checkUnsigned(value);

        set(x, y, (byte)value);
    }

    /// Устанавливает беззнаковое значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Значение от 0 до 255.
    public void setUnsigned(Vector2Int position, int value)
    {
        setUnsigned(position.x(), position.y(), value);
    }

    /// Устанавливает беззнаковое значение по индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Значение от 0 до 255.
    public void setUnsigned(int index, int value)
    {
        checkUnsigned(value);

        _cells[index] = (byte)value;
    }

    /// Устанавливает значение без проверки координат и диапазона.
    /// Значения за пределами byte циклически переполняются.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void setUnsignedUnchecked(int x, int y, int value)
    {
        _cells[indexUnchecked(x, y)] = (byte)value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, byte value)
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
    public boolean trySet(Vector2Int position, byte value)
    {
        return trySet(position.x(), position.y(), value);
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public byte getAndSet(int index, byte value)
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
    public byte getAndSet(int x, int y, byte value)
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
    public void fill(byte value)
    {
        Arrays.fill(_cells, value);
    }

    /// Заполняет матрицу беззнаковым значением.
    /// @param value Значение от 0 до 255.
    public void fillUnsigned(int value)
    {
        checkUnsigned(value);

        Arrays.fill(_cells, (byte)value);
    }

    /// Обнуляет все ячейки матрицы.
    @Override
    public void clear()
    {
        Arrays.fill(_cells, (byte)0);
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
    public void fillRow(int y, byte value)
    {
        checkRow(y);

        var start = y * _width;

        Arrays.fill(_cells, start, start + _width, value);
    }

    /// Заполняет столбец заданным значением.
    /// @param x Координата столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, byte value)
    {
        checkColumn(x);

        for (var i = x; i < _cells.length;)
        {
            _cells[i] = value;

            if (i >= _cells.length - _width)
            {
                break;
            }

            i += _width;
        }
    }

    /// Заполняет прямоугольную область заданным значением.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Значение заполнения.
    public void fillRegion(int x, int y, int width, int height, byte value)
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

    /// Обнуляет прямоугольную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void clearRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, (byte)0);
    }

    /// Заменяет все вхождения заданного значения.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество ячеек с исходным значением.
    public int replace(byte oldValue, byte newValue)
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
    /// @param y Координата строки.
    /// @return Массив значений строки.
    public byte[] getRow(int y)
    {
        checkRow(y);

        var start = y * _width;

        return Arrays.copyOfRange(_cells, start, start + _width);
    }

    /// Возвращает копию столбца.
    /// @param x Координата столбца.
    /// @return Массив значений столбца.
    public byte[] getColumn(int x)
    {
        checkColumn(x);

        var height = height();
        var result = new byte[height];

        for (var y = 0; y < height; y++)
        {
            result[y] = _cells[y * _width + x];
        }

        return result;
    }

    /// Копирует строку в существующий массив.
    /// @param y Координата строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyRow(int y, byte[] destination, int offset)
    {
        checkRow(y);

        System.arraycopy(_cells, y * _width, destination, offset, _width);
    }

    /// Копирует столбец в существующий массив.
    /// @param x Координата столбца.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyColumn(int x, byte[] destination, int offset)
    {
        checkColumn(x);

        var height = height();

        if (offset < 0 || offset > destination.length - height)
        {
            throw new IndexOutOfBoundsException("Invalid destination range");
        }

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = _cells[y * _width + x];
        }
    }

    /// Заменяет значения строки.
    /// @param y Координата строки.
    /// @param values Новые значения строки.
    public void setRow(int y, byte[] values)
    {
        checkRow(y);

        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid row length");
        }

        System.arraycopy(values, 0, _cells, y * _width, _width);
    }

    /// Заменяет значения столбца.
    /// @param x Координата столбца.
    /// @param values Новые значения столбца.
    public void setColumn(int x, byte[] values)
    {
        checkColumn(x);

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

    /// Обменивает значения двух строк.
    /// @param first Координата первой строки.
    /// @param second Координата второй строки.
    public void swapRows(int first, int second)
    {
        checkRow(first);
        checkRow(second);

        if (first == second)
        {
            return;
        }

        var firstOffset = first * _width;
        var secondOffset = second * _width;

        for (var x = 0; x < _width; x++)
        {
            var value = _cells[firstOffset + x];

            _cells[firstOffset + x] = _cells[secondOffset + x];
            _cells[secondOffset + x] = value;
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
            var value = _cells[offset + first];

            _cells[offset + first] = _cells[offset + second];
            _cells[offset + second] = value;
        }
    }

    /// Прибавляет скаляр ко всем ячейкам.
    /// Переполнение byte является циклическим.
    /// @param value Прибавляемое значение.
    public void add(int value)
    {
        if ((value & 0xFF) == 0)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)(_cells[i] + value);
        }
    }

    /// Покомпонентно складывает матрицы.
    /// Переполнение byte является циклическим.
    /// @param other Прибавляемая матрица.
    public void add(Matrix2DByte other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)(_cells[i] + other._cells[i]);
        }
    }

    /// Вычитает скаляр из всех ячеек.
    /// Переполнение byte является циклическим.
    /// @param value Вычитаемое значение.
    public void subtract(int value)
    {
        add(-value);
    }

    /// Покомпонентно вычитает матрицу.
    /// Переполнение byte является циклическим.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix2DByte other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)(_cells[i] - other._cells[i]);
        }
    }

    /// Умножает все ячейки на скаляр.
    /// Переполнение byte является циклическим.
    /// @param value Множитель.
    public void multiply(int value)
    {
        value &= 0xFF;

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
            _cells[i] = (byte)(_cells[i] * value);
        }
    }

    /// Покомпонентно умножает матрицы.
    /// Переполнение byte является циклическим.
    /// @param other Матрица множителей.
    public void multiplyElements(Matrix2DByte other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)(_cells[i] * other._cells[i]);
        }
    }

    /// Делит все знаковые значения на скаляр.
    /// Результаты округляются к нулю.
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

        if (value < -128 || value > 128)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)(_cells[i] / value);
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

        if (value > 255)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)((_cells[i] & 0xFF) / value);
        }
    }

    /// Инвертирует знаки всех ячеек.
    /// Минимальное значение byte циклически переполняется.
    public void negate()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = (byte)-_cells[i];
        }
    }

    /// Ограничивает знаковые значения заданным диапазоном.
    /// @param min Минимальное допустимое значение.
    /// @param max Максимальное допустимое значение.
    public void clamp(byte min, byte max)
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

        if (min == Byte.MIN_VALUE && max == Byte.MAX_VALUE)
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
    /// @param min Минимальное значение от 0 до 255.
    /// @param max Максимальное значение от 0 до 255.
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
            fill((byte)min);

            return;
        }

        if (min == 0 && max == 255)
        {
            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var value = _cells[i] & 0xFF;

            _cells[i] = (byte)(value < min ? min : Math.min(value, max));
        }
    }

    /// Применяет побитовое AND ко всем ячейкам.
    /// @param mask Битовая маска.
    public void and(byte mask)
    {
        if (mask == (byte)0xFF)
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
    public void and(Matrix2DByte other)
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
    public void or(byte mask)
    {
        if (mask == 0)
        {
            return;
        }

        if (mask == (byte)0xFF)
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
    public void or(Matrix2DByte other)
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
    public void xor(byte mask)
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
    public void xor(Matrix2DByte other)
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
            _cells[i] = (byte)~_cells[i];
        }
    }

    /// Возвращает минимальное знаковое значение.
    /// @return Минимальное значение матрицы.
    public byte min()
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
    public byte max()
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
    /// @return Минимальное значение от 0 до 255.
    public int minUnsigned()
    {
        var result = _cells[0] & 0xFF;

        for (var i = 1; i < _cells.length; i++)
        {
            result = Math.min(result, _cells[i] & 0xFF);
        }

        return result;
    }

    /// Возвращает максимальное беззнаковое значение.
    /// @return Максимальное значение от 0 до 255.
    public int maxUnsigned()
    {
        var result = _cells[0] & 0xFF;

        for (var i = 1; i < _cells.length; i++)
        {
            var value = _cells[i] & 0xFF;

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
            result += value & 0xFF;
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
    public int count(byte value)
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
        return _cells.length - count((byte)0);
    }

    /// Вычисляет частоту каждого беззнакового значения.
    /// @return Массив из 256 счётчиков значений.
    public int[] histogram()
    {
        var result = new int[256];

        for (var value : _cells)
        {
            result[value & 0xFF]++;
        }

        return result;
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(byte value)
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
    public int lastIndexOf(byte value)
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
    public Vector2Int find(byte value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(byte value)
    {
        return indexOf(value) >= 0;
    }

    /// Создаёт транспонированную матрицу.
    /// @return Новая матрица с переставленными осями.
    public Matrix2DByte transpose()
    {
        var height = height();
        var result = new Matrix2DByte(height, _width);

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

    /// Отражает матрицу относительно вертикальной оси.
    public void flipHorizontal()
    {
        var half = _width >> 1;

        for (var offset = 0; offset < _cells.length; offset += _width)
        {
            for (var x = 0; x < half; x++)
            {
                var first = offset + x;
                var second = offset + _width - 1 - x;
                var value = _cells[first];

                _cells[first] = _cells[second];
                _cells[second] = value;
            }
        }
    }

    /// Отражает матрицу относительно горизонтальной оси.
    public void flipVertical()
    {
        var height = height();
        var half = height >> 1;

        for (var y = 0; y < half; y++)
        {
            var first = y * _width;
            var second = (height - 1 - y) * _width;

            for (var x = 0; x < _width; x++)
            {
                var value = _cells[first + x];

                _cells[first + x] = _cells[second + x];
                _cells[second + x] = value;
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на +90 градусов.
    /// Ось Y направлена вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DByte rotateLeft()
    {
        var height = height();
        var result = new Matrix2DByte(height, _width);

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;
            var targetX = height - 1 - y;

            for (var x = 0; x < _width; x++)
            {
                result._cells[x * height + targetX] = _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов.
    /// Ось Y направлена вверх.
    /// @return Повёрнутая матрица.
    public Matrix2DByte rotateRight()
    {
        var height = height();
        var result = new Matrix2DByte(height, _width);

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                result._cells[(_width - 1 - x) * height + y] = _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов.
    public void rotate180()
    {
        var last = _cells.length - 1;
        var half = _cells.length >> 1;

        for (var i = 0; i < half; i++)
        {
            var opposite = last - i;
            var value = _cells[i];

            _cells[i] = _cells[opposite];
            _cells[opposite] = value;
        }
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DByte copy()
    {
        return new Matrix2DByte(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DByte other)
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
    public Matrix2DByte subMatrix(int x, int y, int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DByte(width, height);
        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            System.arraycopy(_cells, offset, result._cells, 0, result.length());

            return result;
        }

        for (var row = 0; row < height; row++)
        {
            System.arraycopy(
                    _cells,
                    offset + row * _width,
                    result._cells,
                    row * width,
                    width
            );
        }

        return result;
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param x Целевая координата X.
    /// @param y Целевая координата Y.
    public void paste(Matrix2DByte source, int x, int y)
    {
        copyRegion(source, 0, 0, x, y, source._width, source.height());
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
            Matrix2DByte source,
            int sourceX,
            int sourceY,
            int targetX,
            int targetY,
            int width,
            int height)
    {
        source.checkRegion(sourceX, sourceY, width, height);
        checkRegion(targetX, targetY, width, height);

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

        var reverse = source == this
                && targetY > sourceY
                && targetY - sourceY < height;

        if (reverse)
        {
            for (var row = height - 1; row >= 0; row--)
            {
                System.arraycopy(
                        source._cells,
                        sourceOffset + row * source._width,
                        _cells,
                        targetOffset + row * _width,
                        width
                );
            }

            return;
        }

        for (var row = 0; row < height; row++)
        {
            System.arraycopy(
                    source._cells,
                    sourceOffset + row * source._width,
                    _cells,
                    targetOffset + row * _width,
                    width
            );
        }
    }

    /// Создаёт матрицу нового размера.
    /// Сохраняет пересекающуюся область исходной матрицы.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица нового размера.
    public Matrix2DByte resize(int width, int height)
    {
        return resize(width, height, (byte)0);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DByte resize(int width, int height, byte defaultValue)
    {
        var result = new Matrix2DByte(width, height, defaultValue);
        var copyWidth = Math.min(_width, width);
        var copyHeight = Math.min(height(), height);

        if (width == _width)
        {
            System.arraycopy(
                    _cells,
                    0,
                    result._cells,
                    0,
                    copyWidth * copyHeight
            );

            return result;
        }

        for (var y = 0; y < copyHeight; y++)
        {
            System.arraycopy(
                    _cells,
                    y * _width,
                    result._cells,
                    y * width,
                    copyWidth
            );
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив значений.
    public byte[] toArray()
    {
        return _cells.clone();
    }

    /// Копирует содержимое матрицы в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(byte[] destination, int offset)
    {
        System.arraycopy(_cells, 0, destination, offset, _cells.length);
    }

    /// Заменяет содержимое матрицы значениями массива.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(byte[] source, int offset)
    {
        System.arraycopy(source, offset, _cells, 0, _cells.length);
    }

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив.
    public byte[][] toArray2D()
    {
        var height = height();
        var result = new byte[height][_width];

        for (var y = 0; y < height; y++)
        {
            System.arraycopy(_cells, y * _width, result[y], 0, _width);
        }

        return result;
    }

    /// Создаёт матрицу из двумерного массива формата [y][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая матрица.
    public static Matrix2DByte fromArray(byte[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var width = values[0].length;
        var height = values.length;
        var result = new Matrix2DByte(width, height);

        for (var y = 0; y < height; y++)
        {
            if (values[y].length != width)
            {
                throw new IllegalArgumentException("Non-rectangular array");
            }

            System.arraycopy(values[y], 0, result._cells, y * width, width);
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
    public boolean containsRegion(int x, int y, int width, int height)
    {
        return x >= 0
                && y >= 0
                && width > 0
                && height > 0
                && x <= _width - width
                && y <= height() - height;
    }

    /// Проверяет принадлежность ячейки границе матрицы.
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
                && (x == 0 || y == 0 || x == _width - 1 || y == height - 1);
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится в углу матрицы.
    @Override
    public boolean isCorner(int x, int y)
    {
        return contains(x, y)
                && (x == 0 || x == _width - 1)
                && (y == 0 || y == _height - 1);
    }

    /// Проверяет равенство ширины и высоты.
    /// @return true, если матрица квадратная.
    @Override
    public boolean isSquare()
    {
        return _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DByte other)
    {
        return _width == other._width
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// @return true, если матрица нулевая.
    @Override
    public boolean isZero()
    {
        return isFilled((byte)0);
    }

    /// Проверяет равенство всех ячеек заданному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    public boolean isFilled(byte value)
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

    /// Проверяет допустимость координаты строки.
    /// @param y Координата строки.
    /// @throws IndexOutOfBoundsException Если строка не существует.
    private void checkRow(int y)
    {
        if (y < 0 || y >= height())
        {
            throw new IndexOutOfBoundsException("Invalid row");
        }
    }

    /// Проверяет допустимость координаты столбца.
    /// @param x Координата столбца.
    /// @throws IndexOutOfBoundsException Если столбец не существует.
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
    /// @throws IndexOutOfBoundsException Если область выходит за границы.
    private void checkRegion(int x, int y, int width, int height)
    {
        if (!containsRegion(x, y, width, height))
        {
            throw new IndexOutOfBoundsException("Invalid region");
        }
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @throws IllegalArgumentException Если размеры не совпадают.
    private void checkSize(Matrix2DByte other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость беззнакового значения.
    /// @param value Проверяемое значение.
    /// @throws IllegalArgumentException Если значение вне диапазона 0–255.
    private static void checkUnsigned(int value)
    {
        if ((value & ~0xFF) != 0)
        {
            throw new IllegalArgumentException("Invalid unsigned byte");
        }
    }

    /// Сравнивает размеры и содержимое матриц.
    /// @param other Сравниваемый объект.
    /// @return true, если матрицы идентичны по содержимому.
    @Override
    public boolean equals(Object other)
    {
        return this == other
                || other instanceof Matrix2DByte matrix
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

        builder.append("Matrix2DByte[")
                .append(_width)
                .append('x')
                .append(height)
                .append(']');

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            builder.append('\n').append('[');

            for (var x = 0; x < _width; x++)
            {
                if (x != 0)
                {
                    builder.append(", ");
                }

                builder.append(_cells[offset + x]);
            }

            builder.append(']');
        }

        return builder.toString();
    }
}
