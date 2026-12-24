package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная битовая матрица на основе массива long.
/// Каждая ячейка занимает один бит и хранит значение true или false.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Высота вычисляется по количеству ячеек и ширине матрицы.
/// Поддерживает логические, статистические и геометрические операции,
/// работу со строками, столбцами и прямоугольными областями.
/// Неиспользуемые биты последнего элемента массива всегда обнулены.
/// Массовые логические операции обрабатывают до 64 ячеек одновременно.
public final class Matrix2DBit
{
    private final int _width;
    private final int _length;
    private final long[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DBit(int width, int height)
    {
        _length = calculateLength(width, height);
        _width = width;
        _cells = new long[calculateWordCount(_length)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DBit(int width, int height, boolean value)
    {
        this(width, height);

        if (value)
        {
            fill(true);
        }
    }

    /// Создаёт матрицу из массива упакованных битов.
    /// Неиспользуемые биты последнего элемента обнуляются.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param cells Исходный массив упакованных битов.
    public Matrix2DBit(int width, int height, long[] cells)
    {
        _length = calculateLength(width, height);
        _width = width;

        if (cells.length != calculateWordCount(_length))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _cells = cells.clone();

        clearUnusedBits();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix2DBit(Matrix2DBit other)
    {
        _width = other._width;
        _length = other._length;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DBit(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DBit(Vector2Int size, boolean value)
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
        return _length / _width;
    }

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    public Vector2Int size()
    {
        return new Vector2Int(_width, height());
    }

    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество битовых ячеек.
    public int length()
    {
        return _length;
    }

    /// Возвращает количество элементов внутреннего массива.
    /// @return Количество элементов типа long.
    public int wordCount()
    {
        return _cells.length;
    }

    /// Возвращает объём памяти, занимаемый упакованными данными.
    /// Не учитывает заголовки объектов и массивов JVM.
    /// @return Количество байт внутреннего массива.
    public long byteSize()
    {
        return (long)_cells.length * Long.BYTES;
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
    /// @return true, если бит установлен.
    public boolean get(int x, int y)
    {
        return getUnchecked(index(x, y));
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return true, если бит установлен.
    public boolean get(Vector2Int position)
    {
        return get(position.x(), position.y());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @return true, если бит установлен.
    public boolean get(int index)
    {
        checkIndex(index);

        return getUnchecked(index);
    }

    /// Возвращает значение без проверки линейного индекса.
    /// Индекс должен находиться внутри логического размера матрицы.
    /// @param index Линейный индекс ячейки.
    /// @return true, если бит установлен.
    public boolean getUnchecked(int index)
    {
        return (_cells[index >>> 6] & (1L << index)) != 0;
    }

    /// Возвращает значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если бит установлен.
    public boolean getUnchecked(int x, int y)
    {
        return getUnchecked(indexUnchecked(x, y));
    }

    /// Возвращает числовое значение ячейки.
    /// @param index Линейный индекс ячейки.
    /// @return 1, если бит установлен, иначе 0.
    public int getInt(int index)
    {
        checkIndex(index);

        return (int)((_cells[index >>> 6] >>> index) & 1L);
    }

    /// Возвращает числовое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return 1, если бит установлен, иначе 0.
    public int getInt(int x, int y)
    {
        var index = index(x, y);

        return (int)((_cells[index >>> 6] >>> index) & 1L);
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public boolean getOrDefault(int x, int y, boolean defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public boolean getOrDefault(Vector2Int position, boolean defaultValue)
    {
        return getOrDefault(position.x(), position.y(), defaultValue);
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    public void set(int x, int y, boolean value)
    {
        setUnchecked(index(x, y), value);
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение.
    public void set(Vector2Int position, boolean value)
    {
        set(position.x(), position.y(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение.
    public void set(int index, boolean value)
    {
        checkIndex(index);

        setUnchecked(index, value);
    }

    /// Устанавливает значение без проверки линейного индекса.
    /// Индекс должен находиться внутри логического размера матрицы.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение.
    public void setUnchecked(int index, boolean value)
    {
        var word = index >>> 6;
        var mask = 1L << index;

        if (value)
        {
            _cells[word] |= mask;
        }
        else
        {
            _cells[word] &= ~mask;
        }
    }

    /// Устанавливает значение без проверки координат.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, boolean value)
    {
        setUnchecked(indexUnchecked(x, y), value);
    }

    /// Устанавливает числовое значение ячейки.
    /// Нулевое значение преобразуется в false, остальные в true.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое числовое значение.
    public void setInt(int index, int value)
    {
        set(index, value != 0);
    }

    /// Устанавливает числовое значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое числовое значение.
    public void setInt(int x, int y, int value)
    {
        set(x, y, value != 0);
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, boolean value)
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
    public boolean trySet(Vector2Int position, boolean value)
    {
        return trySet(position.x(), position.y(), value);
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public boolean getAndSet(int index, boolean value)
    {
        checkIndex(index);

        var word = index >>> 6;
        var mask = 1L << index;
        var previous = _cells[word];

        _cells[word] = value
                ? previous | mask
                : previous & ~mask;

        return (previous & mask) != 0;
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public boolean getAndSet(int x, int y, boolean value)
    {
        return getAndSet(index(x, y), value);
    }

    /// Устанавливает бит ячейки в единицу.
    /// @param index Линейный индекс ячейки.
    public void set(int index)
    {
        checkIndex(index);

        _cells[index >>> 6] |= 1L << index;
    }

    /// Устанавливает бит ячейки в единицу.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    public void set(int x, int y)
    {
        var index = index(x, y);

        _cells[index >>> 6] |= 1L << index;
    }

    /// Устанавливает бит ячейки в единицу.
    /// @param position Координаты ячейки.
    public void set(Vector2Int position)
    {
        set(position.x(), position.y());
    }

    /// Обнуляет бит ячейки.
    /// @param index Линейный индекс ячейки.
    public void clear(int index)
    {
        checkIndex(index);

        _cells[index >>> 6] &= ~(1L << index);
    }

    /// Обнуляет бит ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    public void clear(int x, int y)
    {
        var index = index(x, y);

        _cells[index >>> 6] &= ~(1L << index);
    }

    /// Обнуляет бит ячейки.
    /// @param position Координаты ячейки.
    public void clear(Vector2Int position)
    {
        clear(position.x(), position.y());
    }

    /// Инвертирует значение ячейки.
    /// @param index Линейный индекс ячейки.
    public void toggle(int index)
    {
        checkIndex(index);

        toggleUnchecked(index);
    }

    /// Инвертирует значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    public void toggle(int x, int y)
    {
        toggleUnchecked(index(x, y));
    }

    /// Инвертирует значение ячейки.
    /// @param position Координаты ячейки.
    public void toggle(Vector2Int position)
    {
        toggle(position.x(), position.y());
    }

    /// Инвертирует значение без проверки индекса.
    /// @param index Линейный индекс ячейки.
    public void toggleUnchecked(int index)
    {
        _cells[index >>> 6] ^= 1L << index;
    }

    /// Инвертирует значение и возвращает предыдущее.
    /// @param index Линейный индекс ячейки.
    /// @return Предыдущее значение.
    public boolean getAndToggle(int index)
    {
        checkIndex(index);

        var word = index >>> 6;
        var mask = 1L << index;
        var previous = _cells[word];

        _cells[word] = previous ^ mask;

        return (previous & mask) != 0;
    }

    /// Обменивает значения двух ячеек.
    /// @param first Линейный индекс первой ячейки.
    /// @param second Линейный индекс второй ячейки.
    public void swap(int first, int second)
    {
        checkIndex(first);
        checkIndex(second);

        swapUnchecked(first, second);
    }

    /// Обменивает значения двух ячеек.
    /// @param first Координаты первой ячейки.
    /// @param second Координаты второй ячейки.
    public void swap(Vector2Int first, Vector2Int second)
    {
        swapUnchecked(index(first), index(second));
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
        swapUnchecked(
                index(firstX, firstY),
                index(secondX, secondY)
        );
    }

    /// Обменивает значения без проверки индексов.
    /// @param first Линейный индекс первой ячейки.
    /// @param second Линейный индекс второй ячейки.
    private void swapUnchecked(int first, int second)
    {
        var firstWord = first >>> 6;
        var secondWord = second >>> 6;
        var firstBit = first & 63;
        var secondBit = second & 63;

        var difference = (
                (_cells[firstWord] >>> firstBit)
                        ^ (_cells[secondWord] >>> secondBit)
        ) & 1L;

        _cells[firstWord] ^= difference << firstBit;
        _cells[secondWord] ^= difference << secondBit;
    }

    /// Возвращает упакованный элемент внутреннего массива.
    /// @param index Индекс элемента long.
    /// @return До 64 последовательных битов.
    public long getWord(int index)
    {
        return _cells[index];
    }

    /// Заменяет упакованный элемент внутреннего массива.
    /// Неиспользуемые биты последнего элемента обнуляются.
    /// @param index Индекс элемента long.
    /// @param value Новое упакованное значение.
    public void setWord(int index, long value)
    {
        _cells[index] = index == _cells.length - 1
                ? value & lastWordMask()
                : value;
    }

    /// Возвращает до 64 последовательных битов.
    /// Первый бит диапазона располагается в младшем бите результата.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @return Упакованные значения выбранных ячеек.
    public long getBits(int start, int count)
    {
        checkBitRange(start, count);

        return readBitsUnchecked(start, count);
    }

    /// Заменяет до 64 последовательных битов.
    /// Использует младшие биты переданного значения.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @param value Упакованные значения ячеек.
    public void setBits(int start, int count, long value)
    {
        checkBitRange(start, count);

        writeBitsUnchecked(start, count, value);
    }

    /// Заполняет все ячейки заданным значением.
    /// @param value Значение заполнения.
    public void fill(boolean value)
    {
        Arrays.fill(_cells, value ? -1L : 0L);

        if (value)
        {
            clearUnusedBits();
        }
    }

    /// Устанавливает все биты матрицы в единицу.
    public void setAll()
    {
        Arrays.fill(_cells, -1L);

        clearUnusedBits();
    }

    /// Обнуляет все ячейки матрицы.
    public void clear()
    {
        Arrays.fill(_cells, 0L);
    }

    /// Заполняет последовательный диапазон ячеек.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Значение заполнения.
    public void fillRange(int start, int end, boolean value)
    {
        checkRange(start, end);

        fillRangeUnchecked(start, end, value);
    }

    /// Устанавливает все биты последовательного диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    public void setRange(int start, int end)
    {
        fillRange(start, end, true);
    }

    /// Обнуляет последовательный диапазон ячеек.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    public void clearRange(int start, int end)
    {
        fillRange(start, end, false);
    }

    /// Инвертирует последовательный диапазон ячеек.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    public void toggleRange(int start, int end)
    {
        checkRange(start, end);

        toggleRangeUnchecked(start, end);
    }

    /// Заполняет диапазон без проверки границ.
    /// Обрабатывает полные элементы массива целиком.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Значение заполнения.
    private void fillRangeUnchecked(int start, int end, boolean value)
    {
        if (start == end)
        {
            return;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var firstMask = -1L << (start & 63);
        var lastMask = lowMask(((end - 1) & 63) + 1);

        if (firstWord == lastWord)
        {
            applyMask(firstWord, firstMask & lastMask, value);

            return;
        }

        applyMask(firstWord, firstMask, value);
        applyMask(lastWord, lastMask, value);

        Arrays.fill(
                _cells,
                firstWord + 1,
                lastWord,
                value ? -1L : 0L
        );
    }

    /// Инвертирует диапазон без проверки границ.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    private void toggleRangeUnchecked(int start, int end)
    {
        if (start == end)
        {
            return;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var firstMask = -1L << (start & 63);
        var lastMask = lowMask(((end - 1) & 63) + 1);

        if (firstWord == lastWord)
        {
            _cells[firstWord] ^= firstMask & lastMask;

            return;
        }

        _cells[firstWord] ^= firstMask;
        _cells[lastWord] ^= lastMask;

        for (var i = firstWord + 1; i < lastWord; i++)
        {
            _cells[i] = ~_cells[i];
        }
    }

    /// Заполняет строку матрицы.
    /// @param y Координата строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, boolean value)
    {
        checkRow(y);

        var start = y * _width;

        fillRangeUnchecked(start, start + _width, value);
    }

    /// Заполняет столбец матрицы.
    /// @param x Координата столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, boolean value)
    {
        checkColumn(x);

        if (_width == 1)
        {
            fill(value);

            return;
        }

        var height = height();

        var index = x;

        for (var y = 0; y < height; y++)
        {
            setUnchecked(index, value);
            index += _width;
        }
    }

    /// Инвертирует все ячейки строки.
    /// @param y Координата строки.
    public void toggleRow(int y)
    {
        checkRow(y);

        var start = y * _width;

        toggleRangeUnchecked(start, start + _width);
    }

    /// Инвертирует все ячейки столбца.
    /// @param x Координата столбца.
    public void toggleColumn(int x)
    {
        checkColumn(x);

        var height = height();

        var index = x;

        for (var y = 0; y < height; y++)
        {
            toggleUnchecked(index);
            index += _width;
        }
    }

    /// Заполняет прямоугольную область матрицы.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Значение заполнения.
    public void fillRegion(
            int x, int y,
            int width, int height,
            boolean value)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            fillRangeUnchecked(
                    offset,
                    offset + width * height,
                    value
            );

            return;
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            fillRangeUnchecked(start, start + width, value);
        }
    }

    /// Заполняет прямоугольную область матрицы.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector2Int position,
            Vector2Int size,
            boolean value)
    {
        fillRegion(
                position.x(), position.y(),
                size.x(), size.y(),
                value
        );
    }

    /// Устанавливает все биты прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void setRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, true);
    }

    /// Обнуляет прямоугольную область матрицы.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void clearRegion(int x, int y, int width, int height)
    {
        fillRegion(x, y, width, height, false);
    }

    /// Инвертирует прямоугольную область матрицы.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    public void toggleRegion(int x, int y, int width, int height)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            toggleRangeUnchecked(offset, offset + width * height);

            return;
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            toggleRangeUnchecked(start, start + width);
        }
    }

    /// Заполняет внешнюю границу матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(boolean value)
    {
        var height = height();

        if (_width <= 2 || height <= 2)
        {
            fill(value);

            return;
        }

        fillRangeUnchecked(0, _width, value);
        fillRangeUnchecked(_length - _width, _length, value);

        for (var y = 1; y < height - 1; y++)
        {
            var offset = y * _width;

            setUnchecked(offset, value);
            setUnchecked(offset + _width - 1, value);
        }
    }

    /// Заполняет угловые ячейки матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(boolean value)
    {
        setUnchecked(0, value);
        setUnchecked(_width - 1, value);
        setUnchecked(_length - _width, value);
        setUnchecked(_length - 1, value);
    }

    /// Заполняет главную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillDiagonal(boolean value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            setUnchecked(i, i, value);
        }
    }

    /// Заполняет побочную диагональ матрицы.
    /// @param value Значение заполнения.
    public void fillAntiDiagonal(boolean value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            setUnchecked(_width - 1 - i, i, value);
        }
    }

    /// Заменяет все вхождения заданного значения.
    /// @param oldValue Заменяемое значение.
    /// @param newValue Новое значение.
    /// @return Количество совпадений.
    public int replace(boolean oldValue, boolean newValue)
    {
        var count = count(oldValue);

        if (oldValue != newValue)
        {
            fill(newValue);
        }

        return count;
    }

    /// Возвращает независимую копию строки.
    /// @param y Координата строки.
    /// @return Массив значений строки.
    public boolean[] getRow(int y)
    {
        var result = new boolean[_width];

        copyRow(y, result, 0);

        return result;
    }

    /// Возвращает независимую копию столбца.
    /// @param x Координата столбца.
    /// @return Массив значений столбца.
    public boolean[] getColumn(int x)
    {
        var result = new boolean[height()];

        copyColumn(x, result, 0);

        return result;
    }

    /// Возвращает строку в упакованном виде.
    /// @param y Координата строки.
    /// @return Массив упакованных битов строки.
    public long[] getRowPacked(int y)
    {
        checkRow(y);

        var result = new long[calculateWordCount(_width)];

        copyRowPacked(y, result, 0);

        return result;
    }

    /// Возвращает столбец в упакованном виде.
    /// @param x Координата столбца.
    /// @return Массив упакованных битов столбца.
    public long[] getColumnPacked(int x)
    {
        checkColumn(x);

        var height = height();
        var result = new long[calculateWordCount(height)];

        for (var y = 0; y < height; y++)
        {
            if (getUnchecked(x, y))
            {
                result[y >>> 6] |= 1L << (y & 63);
            }
        }

        return result;
    }

    /// Возвращает строку в виде одного long.
    /// @param y Координата строки.
    /// @return Упакованные биты строки.
    /// @throws IllegalStateException Если ширина превышает 64.
    public long getRowMask(int y)
    {
        checkRow(y);

        if (_width > 64)
        {
            throw new IllegalStateException("Row exceeds 64 bits");
        }

        return readBitsUnchecked(y * _width, _width);
    }

    /// Возвращает столбец в виде одного long.
    /// @param x Координата столбца.
    /// @return Упакованные биты столбца.
    /// @throws IllegalStateException Если высота превышает 64.
    public long getColumnMask(int x)
    {
        checkColumn(x);

        var height = height();

        if (height > 64)
        {
            throw new IllegalStateException("Column exceeds 64 bits");
        }

        var result = 0L;

        for (var y = 0; y < height; y++)
        {
            var index = y * _width + x;
            var bit = (_cells[index >>> 6] >>> index) & 1L;

            result |= bit << y;
        }

        return result;
    }

    /// Заменяет строку упакованной битовой маской.
    /// @param y Координата строки.
    /// @param mask Новые значения строки.
    /// @throws IllegalStateException Если ширина превышает 64.
    public void setRowMask(int y, long mask)
    {
        checkRow(y);

        if (_width > 64)
        {
            throw new IllegalStateException("Row exceeds 64 bits");
        }

        writeBitsUnchecked(y * _width, _width, mask);
    }

    /// Заменяет столбец упакованной битовой маской.
    /// @param x Координата столбца.
    /// @param mask Новые значения столбца.
    /// @throws IllegalStateException Если высота превышает 64.
    public void setColumnMask(int x, long mask)
    {
        checkColumn(x);

        var height = height();

        if (height > 64)
        {
            throw new IllegalStateException("Column exceeds 64 bits");
        }

        for (var y = 0; y < height; y++)
        {
            setUnchecked(x, y, ((mask >>> y) & 1L) != 0);
        }
    }

    /// Копирует строку в существующий массив.
    /// @param y Координата строки.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyRow(int y, boolean[] destination, int offset)
    {
        checkRow(y);
        checkArrayRange(destination.length, offset, _width);

        var start = y * _width;

        for (var x = 0; x < _width; x++)
        {
            destination[offset + x] = getUnchecked(start + x);
        }
    }

    /// Копирует столбец в существующий массив.
    /// @param x Координата столбца.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyColumn(int x, boolean[] destination, int offset)
    {
        checkColumn(x);

        var height = height();

        checkArrayRange(destination.length, offset, height);

        for (var y = 0; y < height; y++)
        {
            destination[offset + y] = getUnchecked(x, y);
        }
    }

    /// Копирует строку в массив упакованных битов.
    /// @param y Координата строки.
    /// @param destination Целевой массив long.
    /// @param offset Начальный индекс элемента long.
    public void copyRowPacked(int y, long[] destination, int offset)
    {
        checkRow(y);

        var words = calculateWordCount(_width);

        checkArrayRange(destination.length, offset, words);

        var start = y * _width;

        if ((start & 63) == 0)
        {
            System.arraycopy(
                    _cells,
                    start >>> 6,
                    destination,
                    offset,
                    words
            );

            var remainder = _width & 63;

            if (remainder != 0)
            {
                destination[offset + words - 1] &= lowMask(remainder);
            }

            return;
        }

        var remaining = _width;

        for (var i = 0; i < words; i++)
        {
            var count = Math.min(64, remaining);

            destination[offset + i] = readBitsUnchecked(start, count);

            start += count;
            remaining -= count;
        }
    }

    /// Заменяет значения строки.
    /// @param y Координата строки.
    /// @param values Новые значения строки.
    public void setRow(int y, boolean[] values)
    {
        if (values.length != _width)
        {
            throw new IllegalArgumentException("Invalid row length");
        }

        copyRowFrom(y, values, 0);
    }

    /// Заменяет значения столбца.
    /// @param x Координата столбца.
    /// @param values Новые значения столбца.
    public void setColumn(int x, boolean[] values)
    {
        if (values.length != height())
        {
            throw new IllegalArgumentException("Invalid column length");
        }

        copyColumnFrom(x, values, 0);
    }

    /// Копирует часть массива в строку.
    /// @param y Координата строки.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyRowFrom(int y, boolean[] source, int offset)
    {
        checkRow(y);
        checkArrayRange(source.length, offset, _width);

        var start = y * _width;

        for (var x = 0; x < _width; x++)
        {
            setUnchecked(start + x, source[offset + x]);
        }
    }

    /// Копирует часть массива в столбец.
    /// @param x Координата столбца.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyColumnFrom(int x, boolean[] source, int offset)
    {
        checkColumn(x);

        var height = height();

        checkArrayRange(source.length, offset, height);

        for (var y = 0; y < height; y++)
        {
            setUnchecked(x, y, source[offset + y]);
        }
    }

    /// Заменяет строку массивом упакованных битов.
    /// @param y Координата строки.
    /// @param values Новые упакованные значения строки.
    public void setRowPacked(int y, long[] values)
    {
        if (values.length != calculateWordCount(_width))
        {
            throw new IllegalArgumentException("Invalid packed row length");
        }

        copyRowPackedFrom(y, values, 0);
    }

    /// Копирует упакованные биты в строку.
    /// @param y Координата строки.
    /// @param source Исходный массив long.
    /// @param offset Начальный индекс элемента long.
    public void copyRowPackedFrom(int y, long[] source, int offset)
    {
        checkRow(y);

        var words = calculateWordCount(_width);

        checkArrayRange(source.length, offset, words);

        var start = y * _width;

        if ((start & 63) == 0)
        {
            var fullWords = _width >>> 6;
            System.arraycopy(source, offset, _cells, start >>> 6, fullWords);
            var remainder = _width & 63;

            if (remainder != 0)
            {
                writeBitsUnchecked(start + (fullWords << 6), remainder, source[offset + fullWords]);
            }

            return;
        }

        var remaining = _width;

        for (var i = 0; i < words; i++)
        {
            var count = Math.min(64, remaining);

            writeBitsUnchecked(start, count, source[offset + i]);

            start += count;
            remaining -= count;
        }
    }

    /// Заменяет столбец массивом упакованных битов.
    /// @param x Координата столбца.
    /// @param values Новые упакованные значения столбца.
    public void setColumnPacked(int x, long[] values)
    {
        checkColumn(x);

        var height = height();

        if (values.length != calculateWordCount(height))
        {
            throw new IllegalArgumentException("Invalid packed column length");
        }

        for (var y = 0; y < height; y++)
        {
            var value = (values[y >>> 6] & (1L << (y & 63))) != 0;

            setUnchecked(x, y, value);
        }
    }

    /// Обменивает две строки матрицы.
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

        swapRangesUnchecked(
                first * _width,
                second * _width,
                _width
        );
    }

    /// Обменивает два столбца матрицы.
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

        var height = height();

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;

            swapUnchecked(offset + first, offset + second);
        }
    }

    /// Выполняет логическое AND со всеми ячейками.
    /// @param value Логический операнд.
    public void and(boolean value)
    {
        if (!value)
        {
            clear();
        }
    }

    /// Выполняет покомпонентное логическое AND.
    /// @param other Матрица логических операндов.
    public void and(Matrix2DBit other)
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

    /// Выполняет логическое OR со всеми ячейками.
    /// @param value Логический операнд.
    public void or(boolean value)
    {
        if (value)
        {
            setAll();
        }
    }

    /// Выполняет покомпонентное логическое OR.
    /// @param other Матрица логических операндов.
    public void or(Matrix2DBit other)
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

    /// Выполняет логическое XOR со всеми ячейками.
    /// @param value Логический операнд.
    public void xor(boolean value)
    {
        if (value)
        {
            not();
        }
    }

    /// Выполняет покомпонентное логическое XOR.
    /// @param other Матрица логических операндов.
    public void xor(Matrix2DBit other)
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

    /// Инвертирует все ячейки матрицы.
    public void not()
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~_cells[i];
        }

        clearUnusedBits();
    }

    /// Выполняет покомпонентное AND с инверсией другой матрицы.
    /// Удаляет биты, установленные в другой матрице.
    /// @param other Матрица исключаемых битов.
    public void andNot(Matrix2DBit other)
    {
        checkSize(other);

        if (other == this)
        {
            clear();

            return;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] &= ~other._cells[i];
        }
    }

    /// Выполняет покомпонентное логическое NAND.
    /// @param other Матрица логических операндов.
    public void nand(Matrix2DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~(_cells[i] & other._cells[i]);
        }

        clearUnusedBits();
    }

    /// Выполняет покомпонентное логическое NOR.
    /// @param other Матрица логических операндов.
    public void nor(Matrix2DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~(_cells[i] | other._cells[i]);
        }

        clearUnusedBits();
    }

    /// Выполняет покомпонентное логическое XNOR.
    /// Устанавливает биты в позициях с одинаковыми значениями.
    /// @param other Сравниваемая матрица.
    public void xnor(Matrix2DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~(_cells[i] ^ other._cells[i]);
        }

        clearUnusedBits();
    }

    /// Создаёт результат логического AND двух матриц.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица пересечения.
    public static Matrix2DBit and(Matrix2DBit first, Matrix2DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.and(second);

        return result;
    }

    /// Создаёт результат логического OR двух матриц.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица объединения.
    public static Matrix2DBit or(Matrix2DBit first, Matrix2DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.or(second);

        return result;
    }

    /// Создаёт результат логического XOR двух матриц.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица различающихся битов.
    public static Matrix2DBit xor(Matrix2DBit first, Matrix2DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.xor(second);

        return result;
    }

    /// Создаёт инвертированную копию матрицы.
    /// @param source Исходная матрица.
    /// @return Новая инвертированная матрица.
    public static Matrix2DBit not(Matrix2DBit source)
    {
        var result = source.copy();

        result.not();

        return result;
    }

    /// Подсчитывает установленные биты.
    /// Использует аппаратно оптимизируемую операцию Long.bitCount.
    /// @return Количество ячеек со значением true.
    public int countTrue()
    {
        var result = 0;

        for (var word : _cells)
        {
            result += Long.bitCount(word);
        }

        return result;
    }

    /// Подсчитывает неустановленные биты.
    /// @return Количество ячеек со значением false.
    public int countFalse()
    {
        return _length - countTrue();
    }

    /// Подсчитывает ячейки с заданным значением.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int count(boolean value)
    {
        return value ? countTrue() : countFalse();
    }

    /// Подсчитывает ненулевые ячейки.
    /// @return Количество установленных битов.
    public int countNonZero()
    {
        return countTrue();
    }

    /// Подсчитывает нулевые ячейки.
    /// @return Количество неустановленных битов.
    public int countZero()
    {
        return countFalse();
    }

    /// Вычисляет сумму числовых значений ячеек.
    /// @return Количество установленных битов.
    public int sum()
    {
        return countTrue();
    }

    /// Вычисляет среднее числовое значение ячеек.
    /// @return Доля установленных битов от 0 до 1.
    public double average()
    {
        return (double)countTrue() / _length;
    }

    /// Вычисляет плотность установленных битов.
    /// @return Доля заполненных ячеек от 0 до 1.
    public double density()
    {
        return average();
    }

    /// Вычисляет генеральную дисперсию битовых значений.
    /// @return Дисперсия значений матрицы.
    public double variance()
    {
        var probability = average();

        return probability * (1.0 - probability);
    }

    /// Вычисляет стандартное отклонение битовых значений.
    /// @return Квадратный корень из дисперсии.
    public double standardDeviation()
    {
        return Math.sqrt(variance());
    }

    /// Возвращает минимальное значение матрицы.
    /// @return true, если все биты установлены.
    public boolean min()
    {
        return isFull();
    }

    /// Возвращает максимальное значение матрицы.
    /// @return true, если установлен хотя бы один бит.
    public boolean max()
    {
        return !isZero();
    }

    /// Вычисляет распределение битовых значений.
    /// @return Массив из количества нулей и единиц.
    public int[] histogram()
    {
        var count = countTrue();

        return new int[] { _length - count, count };
    }

    /// Подсчитывает установленные биты диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return Количество установленных битов.
    public int countRange(int start, int end)
    {
        checkRange(start, end);

        return countRangeUnchecked(start, end);
    }

    /// Подсчитывает значения диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countRange(int start, int end, boolean value)
    {
        var count = countRange(start, end);

        return value ? count : end - start - count;
    }

    /// Подсчитывает установленные биты строки.
    /// @param y Координата строки.
    /// @return Количество установленных битов.
    public int countRow(int y)
    {
        checkRow(y);

        var start = y * _width;

        return countRangeUnchecked(start, start + _width);
    }

    /// Подсчитывает значения строки.
    /// @param y Координата строки.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countRow(int y, boolean value)
    {
        var count = countRow(y);

        return value ? count : _width - count;
    }

    /// Подсчитывает установленные биты столбца.
    /// @param x Координата столбца.
    /// @return Количество установленных битов.
    public int countColumn(int x)
    {
        checkColumn(x);

        var height = height();
        var result = 0;

        for (var y = 0; y < height; y++)
        {
            var index = y * _width + x;

            result += (int)(
                    (_cells[index >>> 6] >>> index) & 1L
            );
        }

        return result;
    }

    /// Подсчитывает значения столбца.
    /// @param x Координата столбца.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countColumn(int x, boolean value)
    {
        var count = countColumn(x);

        return value ? count : height() - count;
    }

    /// Подсчитывает установленные биты прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return Количество установленных битов.
    public int countRegion(int x, int y, int width, int height)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            return countRangeUnchecked(
                    offset,
                    offset + width * height
            );
        }

        var result = 0;

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            result += countRangeUnchecked(start, start + width);
        }

        return result;
    }

    /// Подсчитывает значения прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countRegion(
            int x, int y,
            int width, int height,
            boolean value)
    {
        var count = countRegion(x, y, width, height);

        return value ? count : width * height - count;
    }

    /// Подсчитывает биты, установленные одновременно в двух матрицах.
    /// @param other Сравниваемая матрица.
    /// @return Количество общих установленных битов.
    public int intersectionCount(Matrix2DBit other)
    {
        checkSize(other);

        var result = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += Long.bitCount(_cells[i] & other._cells[i]);
        }

        return result;
    }

    /// Подсчитывает биты, установленные хотя бы в одной матрице.
    /// @param other Сравниваемая матрица.
    /// @return Количество установленных битов объединения.
    public int unionCount(Matrix2DBit other)
    {
        checkSize(other);

        var result = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += Long.bitCount(_cells[i] | other._cells[i]);
        }

        return result;
    }

    /// Вычисляет скалярное произведение битовых матриц.
    /// @param other Матрица множителей.
    /// @return Количество общих установленных битов.
    public int dot(Matrix2DBit other)
    {
        return intersectionCount(other);
    }

    /// Вычисляет расстояние Хэмминга между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Количество различающихся ячеек.
    public int hammingDistance(Matrix2DBit other)
    {
        checkSize(other);

        var result = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += Long.bitCount(_cells[i] ^ other._cells[i]);
        }

        return result;
    }

    /// Вычисляет нормализованное расстояние Хэмминга.
    /// @param other Сравниваемая матрица.
    /// @return Доля различающихся ячеек от 0 до 1.
    public double normalizedHammingDistance(Matrix2DBit other)
    {
        return (double)hammingDistance(other) / _length;
    }

    /// Вычисляет коэффициент сходства Жаккара.
    /// Две пустые матрицы считаются полностью совпадающими.
    /// @param other Сравниваемая матрица.
    /// @return Коэффициент сходства от 0 до 1.
    public double jaccardSimilarity(Matrix2DBit other)
    {
        checkSize(other);

        var intersection = 0;
        var union = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            var first = _cells[i];
            var second = other._cells[i];

            intersection += Long.bitCount(first & second);
            union += Long.bitCount(first | second);
        }

        return union == 0 ? 1.0 : (double)intersection / union;
    }

    /// Проверяет наличие общих установленных битов.
    /// @param other Сравниваемая матрица.
    /// @return true, если существует хотя бы один общий бит.
    public boolean intersects(Matrix2DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            if ((_cells[i] & other._cells[i]) != 0)
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет наличие всех установленных битов другой матрицы.
    /// @param other Проверяемая матрица.
    /// @return true, если все её установленные биты присутствуют.
    public boolean containsAll(Matrix2DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            if ((other._cells[i] & ~_cells[i]) != 0)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет отсутствие общих установленных битов.
    /// @param other Сравниваемая матрица.
    /// @return true, если матрицы не пересекаются.
    public boolean isDisjoint(Matrix2DBit other)
    {
        return !intersects(other);
    }

    /// Находит первый установленный бит.
    /// @return Линейный индекс или -1.
    public int firstSetBit()
    {
        return nextSetBit(0);
    }

    /// Находит первый неустановленный бит.
    /// @return Линейный индекс или -1.
    public int firstClearBit()
    {
        return nextClearBit(0);
    }

    /// Находит последний установленный бит.
    /// @return Линейный индекс или -1.
    public int lastSetBit()
    {
        return previousSetBit(_length - 1);
    }

    /// Находит последний неустановленный бит.
    /// @return Линейный индекс или -1.
    public int lastClearBit()
    {
        return previousClearBit(_length - 1);
    }

    /// Находит следующий установленный бит.
    /// Пропускает пустые элементы массива целиком.
    /// @param start Начальный включительный индекс поиска.
    /// @return Линейный индекс или -1.
    public int nextSetBit(int start)
    {
        checkSearchStart(start);

        if (start == _length)
        {
            return -1;
        }

        var wordIndex = start >>> 6;
        var word = _cells[wordIndex] & (-1L << (start & 63));

        while (true)
        {
            if (word != 0)
            {
                return (wordIndex << 6)
                        + Long.numberOfTrailingZeros(word);
            }

            wordIndex++;

            if (wordIndex == _cells.length)
            {
                return -1;
            }

            word = _cells[wordIndex];
        }
    }

    /// Находит следующий неустановленный бит.
    /// Не учитывает неиспользуемые биты последнего элемента массива.
    /// @param start Начальный включительный индекс поиска.
    /// @return Линейный индекс или -1.
    public int nextClearBit(int start)
    {
        checkSearchStart(start);

        if (start == _length)
        {
            return -1;
        }

        var wordIndex = start >>> 6;
        var word = ~_cells[wordIndex] & (-1L << (start & 63));

        while (true)
        {
            if (word != 0)
            {
                var index = (wordIndex << 6)
                        + Long.numberOfTrailingZeros(word);

                return index < _length ? index : -1;
            }

            wordIndex++;

            if (wordIndex == _cells.length)
            {
                return -1;
            }

            word = ~_cells[wordIndex];
        }
    }

    /// Находит предыдущий установленный бит.
    /// @param start Начальный включительный индекс поиска.
    /// @return Линейный индекс или -1.
    public int previousSetBit(int start)
    {
        checkReverseSearchStart(start);

        if (start == -1)
        {
            return -1;
        }

        var wordIndex = start >>> 6;
        var word = _cells[wordIndex] & lowMask((start & 63) + 1);

        while (true)
        {
            if (word != 0)
            {
                return (wordIndex << 6)
                        + 63 - Long.numberOfLeadingZeros(word);
            }

            if (--wordIndex < 0)
            {
                return -1;
            }

            word = _cells[wordIndex];
        }
    }

    /// Находит предыдущий неустановленный бит.
    /// @param start Начальный включительный индекс поиска.
    /// @return Линейный индекс или -1.
    public int previousClearBit(int start)
    {
        checkReverseSearchStart(start);

        if (start == -1)
        {
            return -1;
        }

        var wordIndex = start >>> 6;
        var word = ~_cells[wordIndex] & lowMask((start & 63) + 1);

        while (true)
        {
            if (word != 0)
            {
                return (wordIndex << 6)
                        + 63 - Long.numberOfLeadingZeros(word);
            }

            if (--wordIndex < 0)
            {
                return -1;
            }

            word = ~_cells[wordIndex];
        }
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(boolean value)
    {
        return value ? firstSetBit() : firstClearBit();
    }

    /// Находит первое вхождение значения с заданной позиции.
    /// @param value Искомое значение.
    /// @param start Начальный включительный индекс поиска.
    /// @return Линейный индекс или -1.
    public int indexOf(boolean value, int start)
    {
        return value ? nextSetBit(start) : nextClearBit(start);
    }

    /// Находит последнее вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int lastIndexOf(boolean value)
    {
        return value ? lastSetBit() : lastClearBit();
    }

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector2Int find(boolean value)
    {
        var index = indexOf(value);

        return index < 0 ? null : position(index);
    }

    /// Проверяет наличие заданного значения.
    /// @param value Искомое значение.
    /// @return true, если значение существует.
    public boolean containsValue(boolean value)
    {
        return value ? !isZero() : !isFull();
    }

    /// Возвращает индексы всех установленных битов.
    /// @return Массив индексов в возрастающем порядке.
    public int[] getSetIndices()
    {
        var result = new int[countTrue()];
        var target = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result[target++] =
                        offset + Long.numberOfTrailingZeros(word);

                word &= word - 1;
            }
        }

        return result;
    }

    /// Возвращает индексы всех неустановленных битов.
    /// @return Массив индексов в возрастающем порядке.
    public int[] getClearIndices()
    {
        var result = new int[countFalse()];
        var target = 0;
        var last = _cells.length - 1;

        for (var i = 0; i < _cells.length; i++)
        {
            var word = ~_cells[i];
            var offset = i << 6;

            if (i == last)
            {
                word &= lastWordMask();
            }

            while (word != 0)
            {
                result[target++] =
                        offset + Long.numberOfTrailingZeros(word);

                word &= word - 1;
            }
        }

        return result;
    }

    /// Проверяет наличие установленных битов в диапазоне.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return true, если установлен хотя бы один бит.
    public boolean anyRange(int start, int end)
    {
        checkRange(start, end);

        if (start == end)
        {
            return false;
        }

        return hasBitUnchecked(start, end, true);
    }

    /// Проверяет заполненность диапазона.
    /// Пустой диапазон считается полностью заполненным.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return true, если все биты установлены.
    public boolean allRange(int start, int end)
    {
        checkRange(start, end);

        if (start == end)
        {
            return true;
        }

        return !hasBitUnchecked(start, end, false);
    }

    /// Проверяет наличие установленных битов в области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return true, если область содержит установленный бит.
    public boolean anyRegion(int x, int y, int width, int height)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            return hasBitUnchecked(offset, offset + width * height, true);
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            if (hasBitUnchecked(start, start + width, true))
            {
                return true;
            }
        }

        return false;
    }

    /// Проверяет заполненность прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return true, если все биты области установлены.
    public boolean allRegion(int x, int y, int width, int height)
    {
        checkRegion(x, y, width, height);

        var offset = indexUnchecked(x, y);

        if (width == _width)
        {
            return !hasBitUnchecked(offset, offset + width * height, false);
        }

        for (var row = 0; row < height; row++)
        {
            var start = offset + row * _width;

            if (hasBitUnchecked(start, start + width, false))
            {
                return false;
            }
        }

        return true;
    }

    /// Отражает матрицу по горизонтали.
    public void flipHorizontal()
    {
        if (_width == 1)
        {
            return;
        }

        var height = height();

        for (var y = 0; y < height; y++)
        {
            reverseRangeUnchecked(y * _width, _width);
        }
    }

    /// Отражает матрицу по вертикали.
    public void flipVertical()
    {
        var height = height();
        var half = height >>> 1;

        for (var y = 0; y < half; y++)
        {
            swapRangesUnchecked(
                    y * _width,
                    (height - 1 - y) * _width,
                    _width
            );
        }
    }

    /// Инвертирует координаты ячеек по оси X.
    public void flipX()
    {
        flipHorizontal();
    }

    /// Инвертирует координаты ячеек по оси Y.
    public void flipY()
    {
        flipVertical();
    }

    /// Создаёт транспонированную матрицу.
    /// Меняет местами координаты X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix2DBit transpose()
    {
        var height = height();
        var newWidth = height;
        var newHeight = _width;
        var result = new Matrix2DBit(newWidth, newHeight);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var y = index / _width;
                var x = index - y * _width;

                result.setUnchecked(x * height + y, true);

                word &= word - 1;
            }
        }

        return result;
    }

    /// Транспонирует квадратную матрицу без выделения нового массива.
    /// @throws IllegalStateException Если матрица не квадратная.
    public void transposeInPlace()
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        for (var y = 0; y < _width; y++)
        {
            for (var x = y + 1; x < _width; x++)
            {
                swapUnchecked(
                        y * _width + x,
                        x * _width + y
                );
            }
        }
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов против часовой стрелки.
    /// Использует декартову систему координат с осью Y вверх.
    /// @return Новая повёрнутая матрица.
    public Matrix2DBit rotateLeft()
    {
        var height = height();
        var newWidth = height;
        var newHeight = _width;
        var result = new Matrix2DBit(newWidth, newHeight);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var y = index / _width;
                var x = index - y * _width;

                result.setUnchecked(
                        height - 1 - y,
                        x,
                        true
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Создаёт матрицу, повёрнутую на 90 градусов по часовой стрелке.
    /// Использует декартову систему координат с осью Y вверх.
    /// @return Новая повёрнутая матрица.
    public Matrix2DBit rotateRight()
    {
        var height = height();
        var newWidth = height;
        var newHeight = _width;
        var result = new Matrix2DBit(newWidth, newHeight);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var y = index / _width;
                var x = index - y * _width;

                result.setUnchecked(
                        y,
                        _width - 1 - x,
                        true
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Поворачивает квадратную матрицу против часовой стрелки.
    /// Не выделяет новый массив.
    public void rotateLeftInPlace()
    {
        transposeInPlace();
        flipHorizontal();
    }

    /// Поворачивает квадратную матрицу по часовой стрелке.
    /// Не выделяет новый массив.
    public void rotateRightInPlace()
    {
        transposeInPlace();
        flipVertical();
    }

    /// Поворачивает матрицу на 180 градусов.
    /// Инвертирует линейный порядок битов.
    public void rotate180()
    {
        reverseRangeUnchecked(0, _length);
    }

    /// Инвертирует линейный порядок всех ячеек.
    public void reverse()
    {
        rotate180();
    }

    /// Создаёт матрицу со смещёнными координатами ячеек.
    /// Ячейки, вышедшие за границы, отбрасываются.
    /// Новые ячейки заполняются заданным значением.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @param defaultValue Значение новых ячеек.
    /// @return Новая смещённая матрица.
    public Matrix2DBit shift(int x, int y, boolean defaultValue)
    {
        var height = height();
        var result = new Matrix2DBit(_width, height, defaultValue);

        if (x <= -_width || x >= _width
                || y <= -height || y >= height)
        {
            return result;
        }

        var sourceX = Math.max(0, -x);
        var sourceY = Math.max(0, -y);
        var targetX = Math.max(0, x);
        var targetY = Math.max(0, y);

        var width = _width - Math.abs(x);
        var copyHeight = height - Math.abs(y);

        result.copyRegionUnchecked(
                this,
                sourceX, sourceY,
                targetX, targetY,
                width, copyHeight
        );

        return result;
    }

    /// Создаёт матрицу со смещёнными координатами ячеек.
    /// Новые ячейки заполняются нулями.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @return Новая смещённая матрица.
    public Matrix2DBit shift(int x, int y)
    {
        return shift(x, y, false);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DBit copy()
    {
        return new Matrix2DBit(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DBit other)
    {
        checkSize(other);

        if (other != this)
        {
            System.arraycopy(
                    other._cells,
                    0,
                    _cells,
                    0,
                    _cells.length
            );
        }
    }

    /// Создаёт копию прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @return Матрица выбранной области.
    public Matrix2DBit subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DBit(width, height);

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
    public Matrix2DBit subMatrix(Vector2Int position, Vector2Int size)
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
    public void paste(Matrix2DBit source, int x, int y)
    {
        copyRegion(
                source,
                0, 0,
                x, y,
                source._width, source.height()
        );
    }

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix2DBit source, Vector2Int position)
    {
        paste(source, position.x(), position.y());
    }

    /// Копирует последовательный диапазон битов между матрицами.
    /// Поддерживает перекрывающиеся диапазоны одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceIndex Начальный индекс источника.
    /// @param targetIndex Начальный индекс назначения.
    /// @param count Количество копируемых битов.
    public void copyRange(
            Matrix2DBit source,
            int sourceIndex,
            int targetIndex,
            int count)
    {
        checkArrayRange(source._length, sourceIndex, count);
        checkArrayRange(_length, targetIndex, count);

        copyRangeUnchecked(source, sourceIndex, targetIndex, count);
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
            Matrix2DBit source,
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
            Matrix2DBit source,
            Vector2Int sourcePosition,
            Vector2Int targetPosition,
            Vector2Int size)
    {
        copyRegion(
                source,
                sourcePosition.x(),
                sourcePosition.y(),
                targetPosition.x(),
                targetPosition.y(),
                size.x(),
                size.y()
        );
    }

    /// Копирует область без проверки границ.
    /// @param source Исходная матрица.
    /// @param sourceX Начальная координата X источника.
    /// @param sourceY Начальная координата Y источника.
    /// @param targetX Начальная координата X назначения.
    /// @param targetY Начальная координата Y назначения.
    /// @param width Ширина копируемой области.
    /// @param height Высота копируемой области.
    private void copyRegionUnchecked(
            Matrix2DBit source,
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
            copyRangeUnchecked(
                    source,
                    sourceOffset,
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
            copyRangeUnchecked(
                    source,
                    sourceOffset + y * source._width,
                    targetOffset + y * _width,
                    width
            );
        }
    }

    /// Копирует последовательный диапазон без проверки границ.
    /// Использует System.arraycopy для выровненных диапазонов.
    /// Остальные диапазоны обрабатываются блоками до 64 бит.
    /// @param source Исходная матрица.
    /// @param sourceIndex Начальный индекс источника.
    /// @param targetIndex Начальный индекс назначения.
    /// @param count Количество копируемых битов.
    private void copyRangeUnchecked(
            Matrix2DBit source,
            int sourceIndex,
            int targetIndex,
            int count)
    {
        if (count == 0
                || source == this && sourceIndex == targetIndex)
        {
            return;
        }

        if (((sourceIndex | targetIndex | count) & 63) == 0)
        {
            System.arraycopy(
                    source._cells,
                    sourceIndex >>> 6,
                    _cells,
                    targetIndex >>> 6,
                    count >>> 6
            );

            return;
        }

        var reverse = source == this
                && targetIndex > sourceIndex
                && targetIndex - sourceIndex < count;

        if (reverse)
        {
            var remaining = count;

            while (remaining > 0)
            {
                var bits = Math.min(64, remaining);

                remaining -= bits;

                var value = source.readBitsUnchecked(
                        sourceIndex + remaining,
                        bits
                );

                writeBitsUnchecked(
                        targetIndex + remaining,
                        bits,
                        value
                );
            }

            return;
        }

        var remaining = count;
        var sourceOffset = sourceIndex;
        var targetOffset = targetIndex;

        while (remaining > 0)
        {
            var bits = Math.min(64, remaining);
            var value = source.readBitsUnchecked(sourceOffset, bits);

            writeBitsUnchecked(targetOffset, bits, value);

            sourceOffset += bits;
            targetOffset += bits;
            remaining -= bits;
        }
    }

    /// Создаёт матрицу нового размера с сохранением общей области.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Матрица нового размера.
    public Matrix2DBit resize(int width, int height)
    {
        return resize(width, height, false);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DBit resize(
            int width,
            int height,
            boolean defaultValue)
    {
        var result = new Matrix2DBit(width, height, defaultValue);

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
    /// Сохраняет линейный порядок битов.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Независимая матрица новой формы.
    public Matrix2DBit reshape(int width, int height)
    {
        if (calculateLength(width, height) != _length)
        {
            throw new IllegalArgumentException("Matrix length mismatch");
        }

        return new Matrix2DBit(width, height, _cells);
    }

    /// Создаёт матрицу нового размера методом ближайшего соседа.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Масштабированная матрица.
    public Matrix2DBit resample(int width, int height)
    {
        var result = new Matrix2DBit(width, height);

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

        for (var y = 0; y < height; y++)
        {
            var sourceY = nearestIndex(y, height, sourceHeight);
            var sourceOffset = sourceY * _width;
            var targetOffset = y * width;
            var remaining = width;

            while (remaining > 0)
            {
                var count = Math.min(64, remaining);
                var startX = width - remaining;
                var word = 0L;

                for (var i = 0; i < count; i++)
                {
                    var index = sourceOffset + xIndices[startX + i];
                    var bit = (_cells[index >>> 6] >>> index) & 1L;

                    word |= bit << i;
                }

                result.writeBitsUnchecked(
                        targetOffset + startX,
                        count,
                        word
                );

                remaining -= count;
            }
        }

        return result;
    }

    /// Возвращает значение ближайшей ячейки к вещественной позиции.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Значение ближайшей ячейки.
    public boolean sampleNearest(double x, double y)
    {
        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height() - 1.0))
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
    public boolean sampleNearestClamped(double x, double y)
    {
        if (Double.isNaN(x) || Double.isNaN(y))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        var clampedX = Math.clamp(x, 0.0, _width - 1.0);
        var clampedY = Math.clamp(y, 0.0, height() - 1.0);

        return getUnchecked(
                (int)Math.round(clampedX),
                (int)Math.round(clampedY)
        );
    }

    /// Создаёт единичную битовую матрицу.
    /// @param size Ширина и высота матрицы.
    /// @return Квадратная матрица с установленной главной диагональю.
    public static Matrix2DBit identity(int size)
    {
        var result = new Matrix2DBit(size, size);

        result.fillDiagonal(true);

        return result;
    }

    /// Преобразует матрицу в Matrix2DByte.
    /// Установленные биты преобразуются в 1, остальные в 0.
    /// @return Новая матрица с компонентами byte.
    public Matrix2DByte toMatrix2DByte()
    {
        var result = new Matrix2DByte(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result.set(
                        offset + Long.numberOfTrailingZeros(word),
                        (byte)1
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DShort.
    /// @return Новая матрица со значениями 0 и 1.
    public Matrix2DShort toMatrix2DShort()
    {
        var result = new Matrix2DShort(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result.set(
                        offset + Long.numberOfTrailingZeros(word),
                        (short)1
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DInt.
    /// @return Новая матрица со значениями 0 и 1.
    public Matrix2DInt toMatrix2DInt()
    {
        var result = new Matrix2DInt(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result.set(
                        offset + Long.numberOfTrailingZeros(word),
                        1
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DFloat.
    /// @return Новая матрица со значениями 0.0 и 1.0.
    public Matrix2DFloat toMatrix2DFloat()
    {
        var result = new Matrix2DFloat(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result.set(
                        offset + Long.numberOfTrailingZeros(word),
                        1.0f
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix2DDouble.
    /// @return Новая матрица со значениями 0.0 и 1.0.
    public Matrix2DDouble toMatrix2DDouble()
    {
        var result = new Matrix2DDouble(_width, height());

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result.set(
                        offset + Long.numberOfTrailingZeros(word),
                        1.0
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix2DByte.
    /// Ненулевые значения преобразуются в установленные биты.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix2DShort.
    /// Ненулевые значения преобразуются в установленные биты.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DShort(Matrix2DShort source)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix2DInt.
    /// Ненулевые значения преобразуются в установленные биты.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DInt(Matrix2DInt source)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix2DFloat.
    /// Ненулевые значения, кроме NaN, преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DFloat(Matrix2DFloat source)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            var value = source.get(i);

            if (value != 0.0f && !Float.isNaN(value))
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix2DDouble.
    /// Ненулевые значения, кроме NaN, преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DDouble(Matrix2DDouble source)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            var value = source.get(i);

            if (value != 0.0 && !Double.isNaN(value))
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу по пороговому значению.
    /// Устанавливает биты для значений, не меньших порога.
    /// @param source Исходная матрица.
    /// @param threshold Пороговое значение.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DInt(
            Matrix2DInt source,
            int threshold)
    {
        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) >= threshold)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу по пороговому значению.
    /// Значения NaN не устанавливают биты.
    /// @param source Исходная матрица.
    /// @param threshold Пороговое значение.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DFloat(
            Matrix2DFloat source,
            float threshold)
    {
        if (Float.isNaN(threshold))
        {
            throw new IllegalArgumentException("Invalid threshold");
        }

        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) >= threshold)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу по пороговому значению.
    /// Значения NaN не устанавливают биты.
    /// @param source Исходная матрица.
    /// @param threshold Пороговое значение.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromMatrix2DDouble(
            Matrix2DDouble source,
            double threshold)
    {
        if (Double.isNaN(threshold))
        {
            throw new IllegalArgumentException("Invalid threshold");
        }

        var result = new Matrix2DBit(source.width(), source.height());

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) >= threshold)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Возвращает независимую копию массива упакованных битов.
    /// @return Одномерный массив элементов long.
    public long[] toArray()
    {
        return _cells.clone();
    }

    /// Возвращает независимый массив логических значений.
    /// @return Одномерный массив boolean.
    public boolean[] toBooleanArray()
    {
        var result = new boolean[_length];

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result[offset + Long.numberOfTrailingZeros(word)] = true;

                word &= word - 1;
            }
        }

        return result;
    }

    /// Возвращает независимый массив числовых значений.
    /// @return Одномерный массив byte со значениями 0 и 1.
    public byte[] toByteArray()
    {
        var result = new byte[_length];

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                result[offset + Long.numberOfTrailingZeros(word)] = 1;

                word &= word - 1;
            }
        }

        return result;
    }

    /// Возвращает массив битов, упакованных по 8 бит в byte.
    /// Младший бит первого байта соответствует первой ячейке.
    /// @return Компактный массив упакованных байтов.
    public byte[] toPackedByteArray()
    {
        var length = (int)((_length + 7L) >>> 3);
        var result = new byte[length];

        for (var i = 0; i < length; i++)
        {
            result[i] = (byte)(
                    _cells[i >>> 3] >>> ((i & 7) << 3)
            );
        }

        return result;
    }

    /// Создаёт матрицу из упакованного массива байтов.
    /// Младший бит первого байта соответствует первой ячейке.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param values Исходный массив упакованных байтов.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromPackedByteArray(
            int width,
            int height,
            byte[] values)
    {
        var result = new Matrix2DBit(width, height);
        var length = (int)((result._length + 7L) >>> 3);

        if (values.length != length)
        {
            throw new IllegalArgumentException("Invalid packed array length");
        }

        for (var i = 0; i < values.length; i++)
        {
            result._cells[i >>> 3] |=
                    (values[i] & 0xFFL) << ((i & 7) << 3);
        }

        result.clearUnusedBits();

        return result;
    }

    /// Копирует упакованные данные в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс элемента long.
    public void copyTo(long[] destination, int offset)
    {
        System.arraycopy(
                _cells,
                0,
                destination,
                offset,
                _cells.length
        );
    }

    /// Заменяет содержимое матрицы упакованными данными.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс элемента long.
    public void copyFrom(long[] source, int offset)
    {
        System.arraycopy(
                source,
                offset,
                _cells,
                0,
                _cells.length
        );

        clearUnusedBits();
    }

    /// Копирует логические значения в существующий массив.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyTo(boolean[] destination, int offset)
    {
        checkArrayRange(destination.length, offset, _length);

        for (var i = 0; i < _length; i++)
        {
            destination[offset + i] = getUnchecked(i);
        }
    }

    /// Заменяет содержимое матрицы логическими значениями.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(boolean[] source, int offset)
    {
        checkArrayRange(source.length, offset, _length);

        var remaining = _length;
        var sourceOffset = offset;

        for (var i = 0; i < _cells.length; i++)
        {
            var count = Math.min(64, remaining);
            var word = 0L;

            for (var bit = 0; bit < count; bit++)
            {
                if (source[sourceOffset + bit])
                {
                    word |= 1L << bit;
                }
            }

            _cells[i] = word;

            sourceOffset += count;
            remaining -= count;
        }
    }

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив boolean.
    public boolean[][] toArray2D()
    {
        var height = height();
        var result = new boolean[height][_width];

        for (var y = 0; y < height; y++)
        {
            copyRow(y, result[y], 0);
        }

        return result;
    }

    /// Создаёт битовую матрицу из одномерного массива.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param values Исходный массив значений.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromArray(
            int width,
            int height,
            boolean[] values)
    {
        var result = new Matrix2DBit(width, height);

        if (values.length != result._length)
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        result.copyFrom(values, 0);

        return result;
    }

    /// Создаёт битовую матрицу из двумерного массива формата [y][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая битовая матрица.
    public static Matrix2DBit fromArray(boolean[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DBit(width, height);

        for (var y = 0; y < height; y++)
        {
            var row = values[y];

            if (row.length != width)
            {
                throw new IllegalArgumentException("Invalid row dimensions");
            }

            result.copyRowFrom(y, row, 0);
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
                && (long)y * _width < _length;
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
        return index >= 0 && index < _length;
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

    /// Проверяет принадлежность прямоугольной области матрице.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(Vector2Int position, Vector2Int size)
    {
        return containsRegion(
                position.x(), position.y(),
                size.x(), size.y()
        );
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

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(Vector2Int position)
    {
        return isCorner(position.x(), position.y());
    }

    /// Проверяет принадлежность ячейки главной диагонали.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится на главной диагонали.
    public boolean isDiagonal(int x, int y)
    {
        return x == y && contains(x, y);
    }

    /// Проверяет равенство ширины и высоты матрицы.
    /// @return true, если матрица квадратная.
    public boolean isSquare()
    {
        return _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix2DBit other)
    {
        return _width == other._width
                && _length == other._length;
    }

    /// Проверяет отсутствие установленных битов.
    /// @return true, если все ячейки равны false.
    public boolean isZero()
    {
        for (var word : _cells)
        {
            if (word != 0)
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет отсутствие установленных битов.
    /// @return true, если матрица пустая.
    public boolean isEmpty()
    {
        return isZero();
    }

    /// Проверяет заполненность всей матрицы.
    /// @return true, если все логические биты установлены.
    public boolean isFull()
    {
        var last = _cells.length - 1;

        for (var i = 0; i < last; i++)
        {
            if (_cells[i] != -1L)
            {
                return false;
            }
        }

        return _cells[last] == lastWordMask();
    }

    /// Проверяет равенство всех ячеек заданному значению.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    public boolean isFilled(boolean value)
    {
        return value ? isFull() : isZero();
    }

    /// Проверяет заполненность строки.
    /// @param y Координата строки.
    /// @return true, если все биты строки установлены.
    public boolean isRowFull(int y)
    {
        checkRow(y);

        var start = y * _width;

        return allRange(start, start + _width);
    }

    /// Проверяет отсутствие установленных битов в строке.
    /// @param y Координата строки.
    /// @return true, если все биты строки равны нулю.
    public boolean isRowEmpty(int y)
    {
        checkRow(y);

        var start = y * _width;

        return !anyRange(start, start + _width);
    }

    /// Проверяет заполненность столбца.
    /// @param x Координата столбца.
    /// @return true, если все биты столбца установлены.
    public boolean isColumnFull(int x)
    {
        checkColumn(x);

        var height = height();

        for (var y = 0; y < height; y++)
        {
            if (!getUnchecked(x, y))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет отсутствие установленных битов в столбце.
    /// @param x Координата столбца.
    /// @return true, если все биты столбца равны нулю.
    public boolean isColumnEmpty(int x)
    {
        checkColumn(x);

        var height = height();

        for (var y = 0; y < height; y++)
        {
            if (getUnchecked(x, y))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию по оси X.
    /// @return true, если противоположные ячейки строк совпадают.
    public boolean isSymmetricX()
    {
        var height = height();
        var half = _width >>> 1;

        for (var y = 0; y < height; y++)
        {
            var offset = y * _width;
            var processed = 0;

            while (processed < half)
            {
                var count = Math.min(64, half - processed);

                var first = readBitsUnchecked(
                        offset + processed,
                        count
                );

                var second = readBitsUnchecked(
                        offset + _width - processed - count,
                        count
                );

                if (first != reverseBits(second, count))
                {
                    return false;
                }

                processed += count;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию по оси Y.
    /// @return true, если противоположные строки совпадают.
    public boolean isSymmetricY()
    {
        var height = height();
        var half = height >>> 1;

        for (var y = 0; y < half; y++)
        {
            var first = y * _width;
            var second = (height - 1 - y) * _width;

            if (!rangesEqualUnchecked(first, second, _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет центральную симметрию матрицы.
    /// @return true, если противоположные ячейки совпадают.
    public boolean isCentralSymmetric()
    {
        var half = _length >>> 1;
        var processed = 0;

        while (processed < half)
        {
            var count = Math.min(64, half - processed);

            var first = readBitsUnchecked(processed, count);

            var second = readBitsUnchecked(
                    _length - processed - count,
                    count
            );

            if (first != reverseBits(second, count))
            {
                return false;
            }

            processed += count;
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
            for (var x = y + 1; x < _width; x++)
            {
                if (getUnchecked(x, y) != getUnchecked(y, x))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет отсутствие установленных битов вне главной диагонали.
    /// @return true, если матрица диагональная и квадратная.
    public boolean isDiagonal()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;
            var diagonal = offset + y;

            if (anyRange(offset, diagonal)
                    || anyRange(diagonal + 1, offset + _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет принадлежность матрицы к единичным.
    /// @return true, если установлены только биты главной диагонали.
    public boolean isIdentity()
    {
        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;
            var diagonal = offset + y;

            if (!getUnchecked(diagonal)
                    || anyRange(offset, diagonal)
                    || anyRange(diagonal + 1, offset + _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Считывает до 64 бит без проверки границ.
    /// Поддерживает диапазоны, пересекающие границы элементов long.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @return Упакованные биты диапазона.
    private long readBitsUnchecked(int start, int count)
    {
        var wordIndex = start >>> 6;
        var shift = start & 63;
        var result = _cells[wordIndex] >>> shift;

        if (count > 64 - shift)
        {
            result |= _cells[wordIndex + 1] << (64 - shift);
        }

        return result & lowMask(count);
    }

    /// Записывает до 64 бит без проверки границ.
    /// Сохраняет значения ячеек за пределами диапазона.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @param value Упакованные значения.
    private void writeBitsUnchecked(int start, int count, long value)
    {
        var wordIndex = start >>> 6;
        var shift = start & 63;
        var firstCount = Math.min(count, 64 - shift);
        var firstMask = lowMask(firstCount) << shift;

        _cells[wordIndex] =
                (_cells[wordIndex] & ~firstMask)
                        | ((value << shift) & firstMask);

        var remaining = count - firstCount;

        if (remaining > 0)
        {
            var secondMask = lowMask(remaining);

            _cells[wordIndex + 1] =
                    (_cells[wordIndex + 1] & ~secondMask)
                            | ((value >>> firstCount) & secondMask);
        }
    }

    /// Проверяет наличие заданного бита только внутри указанного диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Искомое значение.
    /// @return true, если диапазон содержит заданное значение.
    private boolean hasBitUnchecked(int start, int end, boolean value)
    {
        if (start == end)
        {
            return false;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var firstMask = -1L << start;
        var lastMask = lowMask(((end - 1) & 63) + 1);
        var inversion = value ? 0L : -1L;

        if (firstWord == lastWord)
        {
            return ((_cells[firstWord] ^ inversion) & firstMask & lastMask) != 0;
        }

        if (((_cells[firstWord] ^ inversion) & firstMask) != 0)
        {
            return true;
        }

        for (var i = firstWord + 1; i < lastWord; i++)
        {
            if (_cells[i] != inversion)
            {
                return true;
            }
        }

        return ((_cells[lastWord] ^ inversion) & lastMask) != 0;
    }

    /// Подсчитывает установленные биты диапазона без проверки границ.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return Количество установленных битов.
    private int countRangeUnchecked(int start, int end)
    {
        if (start == end)
        {
            return 0;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var firstMask = -1L << (start & 63);
        var lastMask = lowMask(((end - 1) & 63) + 1);

        if (firstWord == lastWord)
        {
            return Long.bitCount(
                    _cells[firstWord] & firstMask & lastMask
            );
        }

        var result = Long.bitCount(_cells[firstWord] & firstMask)
                + Long.bitCount(_cells[lastWord] & lastMask);

        for (var i = firstWord + 1; i < lastWord; i++)
        {
            result += Long.bitCount(_cells[i]);
        }

        return result;
    }

    /// Обменивает два неперекрывающихся диапазона битов.
    /// Обрабатывает диапазоны блоками до 64 бит.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество обмениваемых битов.
    private void swapRangesUnchecked(int first, int second, int count)
    {
        if (first == second || count == 0)
        {
            return;
        }

        if (((first | second | count) & 63) == 0)
        {
            var firstWord = first >>> 6;
            var secondWord = second >>> 6;
            var words = count >>> 6;

            for (var i = 0; i < words; i++)
            {
                var value = _cells[firstWord + i];

                _cells[firstWord + i] = _cells[secondWord + i];
                _cells[secondWord + i] = value;
            }

            return;
        }

        var remaining = count;

        while (remaining > 0)
        {
            var bits = Math.min(64, remaining);
            var firstValue = readBitsUnchecked(first, bits);
            var secondValue = readBitsUnchecked(second, bits);

            writeBitsUnchecked(first, bits, secondValue);
            writeBitsUnchecked(second, bits, firstValue);

            first += bits;
            second += bits;
            remaining -= bits;
        }
    }

    /// Инвертирует порядок битов выбранного диапазона.
    /// Использует Long.reverse для обработки блоков до 64 бит.
    /// @param start Начальный индекс диапазона.
    /// @param count Количество битов.
    private void reverseRangeUnchecked(int start, int count)
    {
        var left = start;
        var right = start + count;
        var remaining = count;

        while (remaining > 64)
        {
            var bits = Math.min(64, remaining >>> 1);
            var first = readBitsUnchecked(left, bits);
            var second = readBitsUnchecked(right - bits, bits);

            writeBitsUnchecked(
                    left,
                    bits,
                    reverseBits(second, bits)
            );

            writeBitsUnchecked(
                    right - bits,
                    bits,
                    reverseBits(first, bits)
            );

            left += bits;
            right -= bits;
            remaining -= bits << 1;
        }

        if (remaining > 1)
        {
            var value = readBitsUnchecked(left, remaining);

            writeBitsUnchecked(
                    left,
                    remaining,
                    reverseBits(value, remaining)
            );
        }
    }

    /// Сравнивает два диапазона битов без проверки границ.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество сравниваемых битов.
    /// @return true, если диапазоны совпадают.
    private boolean rangesEqualUnchecked(
            int first,
            int second,
            int count)
    {
        var remaining = count;

        while (remaining > 0)
        {
            var bits = Math.min(64, remaining);

            if (readBitsUnchecked(first, bits)
                    != readBitsUnchecked(second, bits))
            {
                return false;
            }

            first += bits;
            second += bits;
            remaining -= bits;
        }

        return true;
    }

    /// Устанавливает или обнуляет выбранные биты элемента long.
    /// @param word Индекс элемента внутреннего массива.
    /// @param mask Битовая маска.
    /// @param value Новое значение выбранных битов.
    private void applyMask(int word, long mask, boolean value)
    {
        if (value)
        {
            _cells[word] |= mask;
        }
        else
        {
            _cells[word] &= ~mask;
        }
    }

    /// Создаёт маску из заданного количества младших единичных битов.
    /// @param count Количество битов от 0 до 64.
    /// @return Битовая маска.
    private static long lowMask(int count)
    {
        if (count == 0)
        {
            return 0L;
        }

        return -1L >>> (64 - count);
    }

    /// Инвертирует порядок младших битов значения.
    /// @param value Исходное упакованное значение.
    /// @param count Количество битов от 1 до 64.
    /// @return Значение с обратным порядком битов.
    private static long reverseBits(long value, int count)
    {
        return Long.reverse(value) >>> (64 - count);
    }

    /// Возвращает маску используемых битов последнего элемента массива.
    /// @return Маска допустимых битов.
    private long lastWordMask()
    {
        var remainder = _length & 63;

        return remainder == 0 ? -1L : lowMask(remainder);
    }

    /// Обнуляет неиспользуемые биты последнего элемента массива.
    private void clearUnusedBits()
    {
        _cells[_cells.length - 1] &= lastWordMask();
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

    /// Вычисляет количество элементов long для хранения битов.
    /// @param length Количество битовых ячеек.
    /// @return Необходимое количество элементов long.
    private static int calculateWordCount(int length)
    {
        return (int)((length + 63L) >>> 6);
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
        if (y < 0 || (long)y * _width >= _length)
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
    private void checkSize(Matrix2DBit other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет допустимость последовательного диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    private void checkRange(int start, int end)
    {
        if (start < 0 || end < start || end > _length)
        {
            throw new IndexOutOfBoundsException("Invalid bit range");
        }
    }

    /// Проверяет допустимость диапазона упакованных битов.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    private void checkBitRange(int start, int count)
    {
        if (count <= 0 || count > 64)
        {
            throw new IllegalArgumentException("Invalid bit count");
        }

        if (start < 0 || start > _length - count)
        {
            throw new IndexOutOfBoundsException("Invalid bit range");
        }
    }

    /// Проверяет допустимость начального индекса прямого поиска.
    /// @param start Начальный индекс поиска.
    private void checkSearchStart(int start)
    {
        if (start < 0 || start > _length)
        {
            throw new IndexOutOfBoundsException("Invalid search index");
        }
    }

    /// Проверяет допустимость начального индекса обратного поиска.
    /// @param start Начальный индекс поиска.
    private void checkReverseSearchStart(int start)
    {
        if (start < -1 || start >= _length)
        {
            throw new IndexOutOfBoundsException("Invalid search index");
        }
    }

    /// Проверяет допустимость диапазона массива.
    /// @param length Длина массива.
    /// @param offset Начальный индекс диапазона.
    /// @param count Количество элементов.
    private static void checkArrayRange(
            int length,
            int offset,
            int count)
    {
        if (offset < 0 || count < 0 || offset > length - count)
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
                || other instanceof Matrix2DBit matrix
                && sameSize(matrix)
                && Arrays.equals(_cells, matrix._cells);
    }

    /// Вычисляет хеш-код размеров и содержимого матрицы.
    /// Хеш-код изменяется при изменении содержимого.
    /// @return Хеш-код матрицы.
    @Override
    public int hashCode()
    {
        var result = 31 * _width + _length;

        return 31 * result + Arrays.hashCode(_cells);
    }

    /// Возвращает строковое представление матрицы.
    /// Установленные биты отображаются как 1, остальные как 0.
    /// @return Строка с размерами и значениями ячеек.
    @Override
    public String toString()
    {
        var height = height();
        var builder = new StringBuilder();

        builder.append("Matrix2DBit[")
                .append(_width)
                .append('x')
                .append(height)
                .append(']');

        for (var y = 0; y < height; y++)
        {
            builder.append('\n').append('[');

            var offset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                if (x != 0)
                {
                    builder.append(", ");
                }

                builder.append(
                        getUnchecked(offset + x) ? '1' : '0'
                );
            }

            builder.append(']');
        }

        return builder.toString();
    }
}
