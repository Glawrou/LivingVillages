package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector3Int;
import java.util.Arrays;

/// Изменяемая трёхмерная битовая матрица на основе массива long.
/// Каждая ячейка занимает один бит и хранит значение true или false.
/// Ячейки располагаются последовательно вдоль осей X, Z и Y.
/// Высота вычисляется по общему количеству ячеек, ширине и глубине.
/// Поддерживает логические, статистические и геометрические операции,
/// работу с линиями, плоскостями и прямоугольными областями.
/// Массовые операции обрабатывают до 64 ячеек одновременно.
/// Неиспользуемые биты последнего элемента массива обнуляются.
/// Методы без проверки границ требуют корректных индексов.
/// Компиляция, проверки IDE и тестирование не проводились.
public final class Matrix3DBit
{
    private final int _width;
    private final int _depth;
    private final int _length;
    private final long[] _cells;

    /// Создаёт матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    public Matrix3DBit(int width, int height, int depth)
    {
        _length = calculateLength(width, height, depth);
        _width = width;
        _depth = depth;
        _cells = new long[calculateWordCount(_length)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param value Начальное значение ячеек.
    public Matrix3DBit(
            int width,
            int height,
            int depth,
            boolean value)
    {
        this(width, height, depth);

        if (value)
        {
            setAll();
        }
    }

    /// Создаёт матрицу из массива упакованных битов.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param depth Количество ячеек по оси Z.
    /// @param cells Исходный массив упакованных битов.
    public Matrix3DBit(
            int width,
            int height,
            int depth,
            long[] cells)
    {
        _length = calculateLength(width, height, depth);
        _width = width;
        _depth = depth;

        if (cells.length != calculateWordCount(_length))
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        _cells = cells.clone();

        clearUnusedBits();
    }

    /// Создаёт независимую копию матрицы.
    /// @param other Исходная матрица.
    public Matrix3DBit(Matrix3DBit other)
    {
        _width = other._width;
        _depth = other._depth;
        _length = other._length;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix3DBit(Vector3Int size)
    {
        this(size.x(), size.y(), size.z());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix3DBit(Vector3Int size, boolean value)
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
        return _length / layerSize();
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
    /// @return Общее количество битовых ячеек.
    public int length()
    {
        return _length;
    }

    /// Возвращает количество ячеек горизонтального слоя XZ.
    /// @return Количество ячеек одного слоя.
    public int layerSize()
    {
        return _width * _depth;
    }

    /// Возвращает количество элементов внутреннего массива.
    /// @return Количество элементов типа long.
    public int wordCount()
    {
        return _cells.length;
    }

    /// Возвращает объём памяти упакованных данных.
    /// Не учитывает заголовки объектов JVM.
    /// @return Количество байт внутреннего массива.
    public long byteSize()
    {
        return (long)_cells.length * Long.BYTES;
    }

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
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
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Линейный индекс ячейки.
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

    /// Преобразует линейный индекс в координаты.
    /// @param index Линейный индекс.
    /// @return Координаты ячейки.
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

    /// Возвращает значение ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если бит установлен.
    public boolean get(int x, int y, int z)
    {
        return getUnchecked(index(x, y, z));
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return true, если бит установлен.
    public boolean get(Vector3Int position)
    {
        return get(position.x(), position.y(), position.z());
    }

    /// Возвращает значение по линейному индексу.
    /// @param index Линейный индекс.
    /// @return true, если бит установлен.
    public boolean get(int index)
    {
        checkIndex(index);

        return getUnchecked(index);
    }

    /// Возвращает значение без проверки индекса.
    /// @param index Линейный индекс.
    /// @return true, если бит установлен.
    public boolean getUnchecked(int index)
    {
        return (_cells[index >>> 6] & (1L << index)) != 0;
    }

    /// Возвращает значение без проверки координат.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если бит установлен.
    public boolean getUnchecked(int x, int y, int z)
    {
        return getUnchecked(indexUnchecked(x, y, z));
    }

    /// Возвращает числовое значение ячейки.
    /// @param index Линейный индекс.
    /// @return 1 или 0.
    public int getInt(int index)
    {
        checkIndex(index);

        return (int)((_cells[index >>> 6] >>> index) & 1L);
    }

    /// Возвращает числовое значение ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return 1 или 0.
    public int getInt(int x, int y, int z)
    {
        return getInt(index(x, y, z));
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public boolean getOrDefault(
            int x,
            int y,
            int z,
            boolean defaultValue)
    {
        return contains(x, y, z)
                ? getUnchecked(x, y, z)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public boolean getOrDefault(
            Vector3Int position,
            boolean defaultValue)
    {
        return getOrDefault(
                position.x(),
                position.y(),
                position.z(),
                defaultValue
        );
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    public void set(int x, int y, int z, boolean value)
    {
        setUnchecked(index(x, y, z), value);
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение.
    public void set(Vector3Int position, boolean value)
    {
        set(position.x(), position.y(), position.z(), value);
    }

    /// Устанавливает значение по линейному индексу.
    /// @param index Линейный индекс.
    /// @param value Новое значение.
    public void set(int index, boolean value)
    {
        checkIndex(index);

        setUnchecked(index, value);
    }

    /// Устанавливает значение без проверки индекса.
    /// @param index Линейный индекс.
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
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    public void setUnchecked(int x, int y, int z, boolean value)
    {
        setUnchecked(indexUnchecked(x, y, z), value);
    }

    /// Устанавливает числовое значение ячейки.
    /// Нулевое значение преобразуется в false.
    /// @param index Линейный индекс.
    /// @param value Новое числовое значение.
    public void setInt(int index, int value)
    {
        set(index, value != 0);
    }

    /// Устанавливает числовое значение ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое числовое значение.
    public void setInt(int x, int y, int z, int value)
    {
        set(x, y, z, value != 0);
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, int z, boolean value)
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
    /// @param value Новое значение.
    /// @return true, если значение установлено.
    public boolean trySet(Vector3Int position, boolean value)
    {
        return trySet(
                position.x(),
                position.y(),
                position.z(),
                value
        );
    }

    /// Заменяет значение ячейки и возвращает предыдущее.
    /// @param index Линейный индекс.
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
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Новое значение.
    /// @return Предыдущее значение.
    public boolean getAndSet(int x, int y, int z, boolean value)
    {
        return getAndSet(index(x, y, z), value);
    }

    /// Устанавливает бит ячейки.
    /// @param index Линейный индекс.
    public void set(int index)
    {
        checkIndex(index);

        _cells[index >>> 6] |= 1L << index;
    }

    /// Устанавливает бит ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    public void set(int x, int y, int z)
    {
        set(x, y, z, true);
    }

    /// Устанавливает бит ячейки.
    /// @param position Координаты ячейки.
    public void set(Vector3Int position)
    {
        set(position, true);
    }

    /// Обнуляет бит ячейки.
    /// @param index Линейный индекс.
    public void clear(int index)
    {
        checkIndex(index);

        _cells[index >>> 6] &= ~(1L << index);
    }

    /// Обнуляет бит ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    public void clear(int x, int y, int z)
    {
        set(x, y, z, false);
    }

    /// Обнуляет бит ячейки.
    /// @param position Координаты ячейки.
    public void clear(Vector3Int position)
    {
        set(position, false);
    }

    /// Инвертирует значение ячейки.
    /// @param index Линейный индекс.
    public void toggle(int index)
    {
        checkIndex(index);

        toggleUnchecked(index);
    }

    /// Инвертирует значение ячейки.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    public void toggle(int x, int y, int z)
    {
        toggleUnchecked(index(x, y, z));
    }

    /// Инвертирует значение ячейки.
    /// @param position Координаты ячейки.
    public void toggle(Vector3Int position)
    {
        toggle(position.x(), position.y(), position.z());
    }

    /// Инвертирует значение без проверки индекса.
    /// @param index Линейный индекс.
    public void toggleUnchecked(int index)
    {
        _cells[index >>> 6] ^= 1L << index;
    }

    /// Инвертирует значение и возвращает предыдущее.
    /// @param index Линейный индекс.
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
    /// @param first Индекс первой ячейки.
    /// @param second Индекс второй ячейки.
    public void swap(int first, int second)
    {
        checkIndex(first);
        checkIndex(second);

        swapUnchecked(first, second);
    }

    /// Обменивает значения двух ячеек.
    /// @param first Координаты первой ячейки.
    /// @param second Координаты второй ячейки.
    public void swap(Vector3Int first, Vector3Int second)
    {
        swapUnchecked(index(first), index(second));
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
        swapUnchecked(
                index(firstX, firstY, firstZ),
                index(secondX, secondY, secondZ)
        );
    }

    /// Обменивает значения без проверки индексов.
    /// @param first Индекс первой ячейки.
    /// @param second Индекс второй ячейки.
    private void swapUnchecked(int first, int second)
    {
        var firstWord = first >>> 6;
        var secondWord = second >>> 6;

        var difference = (
                (_cells[firstWord] >>> first)
                        ^ (_cells[secondWord] >>> second)
        ) & 1L;

        _cells[firstWord] ^= difference << first;
        _cells[secondWord] ^= difference << second;
    }

    /// Возвращает элемент внутреннего массива.
    /// @param index Индекс элемента long.
    /// @return До 64 последовательных битов.
    public long getWord(int index)
    {
        return _cells[index];
    }

    /// Заменяет элемент внутреннего массива.
    /// @param index Индекс элемента long.
    /// @param value Новое упакованное значение.
    public void setWord(int index, long value)
    {
        _cells[index] = index == _cells.length - 1
                ? value & lastWordMask()
                : value;
    }

    /// Возвращает до 64 последовательных битов.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @return Упакованные значения ячеек.
    public long getBits(int start, int count)
    {
        checkBitRange(start, count);

        return readBitsUnchecked(start, count);
    }

    /// Заменяет до 64 последовательных битов.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @param value Новые упакованные значения.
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

    /// Устанавливает все биты матрицы.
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

    /// Устанавливает биты последовательного диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    public void setRange(int start, int end)
    {
        fillRange(start, end, true);
    }

    /// Обнуляет биты последовательного диапазона.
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

    /// Заполняет линию вдоль оси X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Значение заполнения.
    public void fillLineX(int y, int z, boolean value)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        fillRangeUnchecked(start, start + _width, value);
    }

    /// Заполняет линию вдоль оси Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param value Значение заполнения.
    public void fillLineY(int x, int z, boolean value)
    {
        checkX(x);
        checkZ(z);

        fillStrided(
                z * _width + x,
                layerSize(),
                height(),
                value
        );
    }

    /// Заполняет линию вдоль оси Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param value Значение заполнения.
    public void fillLineZ(int x, int y, boolean value)
    {
        checkX(x);
        checkY(y);

        fillStrided(
                y * layerSize() + x,
                _width,
                _depth,
                value
        );
    }

    /// Инвертирует линию вдоль оси X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    public void toggleLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        toggleRangeUnchecked(start, start + _width);
    }

    /// Инвертирует линию вдоль оси Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    public void toggleLineY(int x, int z)
    {
        checkX(x);
        checkZ(z);

        toggleStrided(
                z * _width + x,
                layerSize(),
                height()
        );
    }

    /// Инвертирует линию вдоль оси Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    public void toggleLineZ(int x, int y)
    {
        checkX(x);
        checkY(y);

        toggleStrided(
                y * layerSize() + x,
                _width,
                _depth
        );
    }

    /// Заполняет плоскость XY.
    /// @param z Координата плоскости.
    /// @param value Значение заполнения.
    public void fillPlaneXY(int z, boolean value)
    {
        checkZ(z);

        var height = height();
        var layer = layerSize();
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            var start = y * layer + offset;

            fillRangeUnchecked(start, start + _width, value);
        }
    }

    /// Заполняет горизонтальную плоскость XZ.
    /// @param y Координата плоскости.
    /// @param value Значение заполнения.
    public void fillPlaneXZ(int y, boolean value)
    {
        checkY(y);

        var layer = layerSize();
        var start = y * layer;

        fillRangeUnchecked(start, start + layer, value);
    }

    /// Заполняет плоскость YZ.
    /// @param x Координата плоскости.
    /// @param value Значение заполнения.
    public void fillPlaneYZ(int x, boolean value)
    {
        checkX(x);

        fillStrided(x, _width, _length / _width, value);
    }

    /// Инвертирует плоскость XY.
    /// @param z Координата плоскости.
    public void togglePlaneXY(int z)
    {
        checkZ(z);

        var height = height();
        var layer = layerSize();
        var offset = z * _width;

        for (var y = 0; y < height; y++)
        {
            var start = y * layer + offset;

            toggleRangeUnchecked(start, start + _width);
        }
    }

    /// Инвертирует горизонтальную плоскость XZ.
    /// @param y Координата плоскости.
    public void togglePlaneXZ(int y)
    {
        checkY(y);

        var layer = layerSize();
        var start = y * layer;

        toggleRangeUnchecked(start, start + layer);
    }

    /// Инвертирует плоскость YZ.
    /// @param x Координата плоскости.
    public void togglePlaneYZ(int x)
    {
        checkX(x);

        toggleStrided(x, _width, _length / _width);
    }

    /// Заполняет прямоугольную область матрицы.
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
            boolean value)
    {
        checkRegion(x, y, z, width, height, depth);

        var layer = layerSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && depth == _depth)
        {
            fillRangeUnchecked(
                    offset,
                    offset + layer * height,
                    value
            );

            return;
        }

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * layer;

                fillRangeUnchecked(start, start + count, value);
            }

            return;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layerOffset = offset + dy * layer;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layerOffset + dz * _width;

                fillRangeUnchecked(start, start + width, value);
            }
        }
    }

    /// Заполняет прямоугольную область матрицы.
    /// @param position Начальная позиция.
    /// @param size Размеры области.
    /// @param value Значение заполнения.
    public void fillRegion(
            Vector3Int position,
            Vector3Int size,
            boolean value)
    {
        fillRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z(),
                value
        );
    }

    /// Устанавливает биты прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    public void setRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        fillRegion(x, y, z, width, height, depth, true);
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
        fillRegion(x, y, z, width, height, depth, false);
    }

    /// Инвертирует прямоугольную область.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    public void toggleRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var layer = layerSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && depth == _depth)
        {
            toggleRangeUnchecked(offset, offset + layer * height);

            return;
        }

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * layer;

                toggleRangeUnchecked(start, start + count);
            }

            return;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layerOffset = offset + dy * layer;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layerOffset + dz * _width;

                toggleRangeUnchecked(start, start + width);
            }
        }
    }

    /// Заполняет внешнюю поверхность матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(boolean value)
    {
        var height = height();

        if (_width <= 2 || height <= 2 || _depth <= 2)
        {
            fill(value);

            return;
        }

        var layer = layerSize();

        fillRangeUnchecked(0, layer, value);
        fillRangeUnchecked(_length - layer, _length, value);

        for (var y = 1; y < height - 1; y++)
        {
            var offset = y * layer;

            fillRangeUnchecked(
                    offset,
                    offset + _width,
                    value
            );

            fillRangeUnchecked(
                    offset + layer - _width,
                    offset + layer,
                    value
            );

            for (var z = 1; z < _depth - 1; z++)
            {
                var start = offset + z * _width;

                setUnchecked(start, value);
                setUnchecked(start + _width - 1, value);
            }
        }
    }

    /// Заполняет угловые ячейки матрицы.
    /// @param value Значение заполнения.
    public void fillCorners(boolean value)
    {
        var lastX = _width - 1;
        var lastY = height() - 1;
        var lastZ = _depth - 1;

        setUnchecked(0, 0, 0, value);
        setUnchecked(lastX, 0, 0, value);
        setUnchecked(0, lastY, 0, value);
        setUnchecked(lastX, lastY, 0, value);
        setUnchecked(0, 0, lastZ, value);
        setUnchecked(lastX, 0, lastZ, value);
        setUnchecked(0, lastY, lastZ, value);
        setUnchecked(lastX, lastY, lastZ, value);
    }

    /// Заполняет главную пространственную диагональ.
    /// @param value Значение заполнения.
    public void fillDiagonal(boolean value)
    {
        var count = Math.min(_width, Math.min(height(), _depth));

        for (var i = 0; i < count; i++)
        {
            setUnchecked(i, i, i, value);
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

    /// Возвращает линию вдоль оси X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Независимый массив значений.
    public boolean[] getLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        return readLine(indexUnchecked(0, y, z), 1, _width);
    }

    /// Возвращает линию вдоль оси Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return Независимый массив значений.
    public boolean[] getLineY(int x, int z)
    {
        checkX(x);
        checkZ(z);

        return readLine(
                indexUnchecked(x, 0, z),
                layerSize(),
                height()
        );
    }

    /// Возвращает линию вдоль оси Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Независимый массив значений.
    public boolean[] getLineZ(int x, int y)
    {
        checkX(x);
        checkY(y);

        return readLine(
                indexUnchecked(x, y, 0),
                _width,
                _depth
        );
    }

    /// Возвращает линию X в упакованном виде.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Массив упакованных битов.
    public long[] getLineXPacked(int y, int z)
    {
        checkY(y);
        checkZ(z);

        return readPackedLine(
                indexUnchecked(0, y, z),
                1,
                _width
        );
    }

    /// Возвращает линию Y в упакованном виде.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return Массив упакованных битов.
    public long[] getLineYPacked(int x, int z)
    {
        checkX(x);
        checkZ(z);

        return readPackedLine(
                indexUnchecked(x, 0, z),
                layerSize(),
                height()
        );
    }

    /// Возвращает линию Z в упакованном виде.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Массив упакованных битов.
    public long[] getLineZPacked(int x, int y)
    {
        checkX(x);
        checkY(y);

        return readPackedLine(
                indexUnchecked(x, y, 0),
                _width,
                _depth
        );
    }

    /// Возвращает линию X в виде одного long.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Упакованная битовая маска.
    public long getLineXMask(int y, int z)
    {
        checkY(y);
        checkZ(z);
        checkMaskLength(_width);

        return readBitsUnchecked(
                indexUnchecked(0, y, z),
                _width
        );
    }

    /// Возвращает линию Y в виде одного long.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return Упакованная битовая маска.
    public long getLineYMask(int x, int z)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        checkMaskLength(height);

        return readStridedMask(
                indexUnchecked(x, 0, z),
                layerSize(),
                height
        );
    }

    /// Возвращает линию Z в виде одного long.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Упакованная битовая маска.
    public long getLineZMask(int x, int y)
    {
        checkX(x);
        checkY(y);
        checkMaskLength(_depth);

        return readStridedMask(
                indexUnchecked(x, y, 0),
                _width,
                _depth
        );
    }

    /// Заменяет линию X упакованной маской.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param mask Новые значения линии.
    public void setLineXMask(int y, int z, long mask)
    {
        checkY(y);
        checkZ(z);
        checkMaskLength(_width);

        writeBitsUnchecked(
                indexUnchecked(0, y, z),
                _width,
                mask
        );
    }

    /// Заменяет линию Y упакованной маской.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param mask Новые значения линии.
    public void setLineYMask(int x, int z, long mask)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        checkMaskLength(height);

        writeStridedMask(
                indexUnchecked(x, 0, z),
                layerSize(),
                height,
                mask
        );
    }

    /// Заменяет линию Z упакованной маской.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param mask Новые значения линии.
    public void setLineZMask(int x, int y, long mask)
    {
        checkX(x);
        checkY(y);
        checkMaskLength(_depth);

        writeStridedMask(
                indexUnchecked(x, y, 0),
                _width,
                _depth,
                mask
        );
    }

    /// Заменяет значения линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param values Новые значения линии.
    public void setLineX(int y, int z, boolean[] values)
    {
        checkY(y);
        checkZ(z);
        checkLineLength(values.length, _width);

        writeLine(
                indexUnchecked(0, y, z),
                1,
                values,
                0,
                _width
        );
    }

    /// Заменяет значения линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param values Новые значения линии.
    public void setLineY(int x, int z, boolean[] values)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        checkLineLength(values.length, height);

        writeLine(
                indexUnchecked(x, 0, z),
                layerSize(),
                values,
                0,
                height
        );
    }

    /// Заменяет значения линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param values Новые значения линии.
    public void setLineZ(int x, int y, boolean[] values)
    {
        checkX(x);
        checkY(y);
        checkLineLength(values.length, _depth);

        writeLine(
                indexUnchecked(x, y, 0),
                _width,
                values,
                0,
                _depth
        );
    }

    /// Заменяет линию X упакованными значениями.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param values Упакованные биты линии.
    public void setLineXPacked(int y, int z, long[] values)
    {
        checkY(y);
        checkZ(z);

        writePackedLine(
                indexUnchecked(0, y, z),
                1,
                _width,
                values
        );
    }

    /// Заменяет линию Y упакованными значениями.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param values Упакованные биты линии.
    public void setLineYPacked(int x, int z, long[] values)
    {
        checkX(x);
        checkZ(z);

        writePackedLine(
                indexUnchecked(x, 0, z),
                layerSize(),
                height(),
                values
        );
    }

    /// Заменяет линию Z упакованными значениями.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param values Упакованные биты линии.
    public void setLineZPacked(int x, int y, long[] values)
    {
        checkX(x);
        checkY(y);

        writePackedLine(
                indexUnchecked(x, y, 0),
                _width,
                _depth,
                values
        );
    }

    /// Копирует линию X в существующий массив.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineX(
            int y, int z,
            boolean[] destination,
            int offset)
    {
        checkY(y);
        checkZ(z);

        copyLineTo(
                indexUnchecked(0, y, z),
                1,
                _width,
                destination,
                offset
        );
    }

    /// Копирует линию Y в существующий массив.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineY(
            int x, int z,
            boolean[] destination,
            int offset)
    {
        checkX(x);
        checkZ(z);

        copyLineTo(
                indexUnchecked(x, 0, z),
                layerSize(),
                height(),
                destination,
                offset
        );
    }

    /// Копирует линию Z в существующий массив.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    public void copyLineZ(
            int x, int y,
            boolean[] destination,
            int offset)
    {
        checkX(x);
        checkY(y);

        copyLineTo(
                indexUnchecked(x, y, 0),
                _width,
                _depth,
                destination,
                offset
        );
    }

    /// Копирует значения массива в линию X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineXFrom(
            int y, int z,
            boolean[] source,
            int offset)
    {
        checkY(y);
        checkZ(z);
        checkArrayRange(source.length, offset, _width);

        writeLine(
                indexUnchecked(0, y, z),
                1,
                source,
                offset,
                _width
        );
    }

    /// Копирует значения массива в линию Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineYFrom(
            int x, int z,
            boolean[] source,
            int offset)
    {
        checkX(x);
        checkZ(z);

        var height = height();

        checkArrayRange(source.length, offset, height);

        writeLine(
                indexUnchecked(x, 0, z),
                layerSize(),
                source,
                offset,
                height
        );
    }

    /// Копирует значения массива в линию Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyLineZFrom(
            int x, int y,
            boolean[] source,
            int offset)
    {
        checkX(x);
        checkY(y);
        checkArrayRange(source.length, offset, _depth);

        writeLine(
                indexUnchecked(x, y, 0),
                _width,
                source,
                offset,
                _depth
        );
    }

    /// Возвращает независимую копию плоскости XY.
    /// @param z Координата плоскости.
    /// @return Двумерная битовая матрица.
    public Matrix2DBit getPlaneXY(int z)
    {
        checkZ(z);

        var height = height();
        var layer = layerSize();
        var result = new Matrix2DBit(_width, height);

        for (var y = 0; y < height; y++)
        {
            var source = y * layer + z * _width;
            var target = y * _width;

            for (var x = 0; x < _width;)
            {
                var count = Math.min(64, _width - x);

                result.setBits(
                        target + x,
                        count,
                        readBitsUnchecked(source + x, count)
                );

                x += count;
            }
        }

        return result;
    }

    /// Возвращает независимую копию плоскости XZ.
    /// @param y Координата плоскости.
    /// @return Двумерная матрица с координатами X и Z.
    public Matrix2DBit getPlaneXZ(int y)
    {
        checkY(y);

        var newHeight = _depth;
        var result = new Matrix2DBit(_width, newHeight);
        var layer = layerSize();
        var offset = y * layer;

        for (var i = 0; i < result.wordCount(); i++)
        {
            var start = i << 6;
            var count = Math.min(64, layer - start);

            result.setWord(
                    i,
                    readBitsUnchecked(offset + start, count)
            );
        }

        return result;
    }

    /// Возвращает независимую копию плоскости YZ.
    /// Ось X результата соответствует исходной оси Y.
    /// Ось Y результата соответствует исходной оси Z.
    /// @param x Координата плоскости.
    /// @return Двумерная битовая матрица.
    public Matrix2DBit getPlaneYZ(int x)
    {
        checkX(x);

        var newWidth = height();
        var newHeight = _depth;
        var result = new Matrix2DBit(newWidth, newHeight);
        var layer = layerSize();

        for (var z = 0; z < _depth; z++)
        {
            var source = z * _width + x;

            for (var y = 0; y < newWidth;)
            {
                var count = Math.min(64, newWidth - y);

                result.setBits(
                        z * newWidth + y,
                        count,
                        readStridedMask(
                                source + y * layer,
                                layer,
                                count
                        )
                );

                y += count;
            }
        }

        return result;
    }

    /// Заменяет плоскость XY.
    /// @param z Координата плоскости.
    /// @param source Исходная двумерная матрица.
    public void setPlaneXY(int z, Matrix2DBit source)
    {
        checkZ(z);

        var height = height();

        checkPlaneSize(source, _width, height);

        var layer = layerSize();

        for (var y = 0; y < height; y++)
        {
            var target = y * layer + z * _width;
            var offset = y * _width;

            for (var x = 0; x < _width;)
            {
                var count = Math.min(64, _width - x);

                writeBitsUnchecked(
                        target + x,
                        count,
                        source.getBits(offset + x, count)
                );

                x += count;
            }
        }
    }

    /// Заменяет плоскость XZ.
    /// @param y Координата плоскости.
    /// @param source Исходная двумерная матрица.
    public void setPlaneXZ(int y, Matrix2DBit source)
    {
        checkY(y);
        checkPlaneSize(source, _width, _depth);

        var layer = layerSize();
        var offset = y * layer;

        for (var i = 0; i < source.wordCount(); i++)
        {
            var start = i << 6;
            var count = Math.min(64, layer - start);

            writeBitsUnchecked(
                    offset + start,
                    count,
                    source.getWord(i)
            );
        }
    }

    /// Заменяет плоскость YZ.
    /// @param x Координата плоскости.
    /// @param source Исходная двумерная матрица.
    public void setPlaneYZ(int x, Matrix2DBit source)
    {
        checkX(x);

        var height = height();

        checkPlaneSize(source, height, _depth);

        var layer = layerSize();

        for (var z = 0; z < _depth; z++)
        {
            var target = z * _width + x;

            for (var y = 0; y < height;)
            {
                var count = Math.min(64, height - y);

                writeStridedMask(
                        target + y * layer,
                        layer,
                        count,
                        source.getBits(z * height + y, count)
                );

                y += count;
            }
        }
    }

    /// Обменивает две плоскости XY.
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
        var layer = layerSize();

        for (var y = 0; y < height; y++)
        {
            var offset = y * layer;

            swapRangesUnchecked(
                    offset + first * _width,
                    offset + second * _width,
                    _width
            );
        }
    }

    /// Обменивает две плоскости XZ.
    /// @param first Координата первой плоскости.
    /// @param second Координата второй плоскости.
    public void swapPlanesXZ(int first, int second)
    {
        checkY(first);
        checkY(second);

        var layer = layerSize();

        swapRangesUnchecked(
                first * layer,
                second * layer,
                layer
        );
    }

    /// Обменивает две плоскости YZ.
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

        for (var offset = 0; offset < _length; offset += _width)
        {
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
    public void and(Matrix3DBit other)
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
    public void or(Matrix3DBit other)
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
    public void xor(Matrix3DBit other)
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

    /// Исключает биты, установленные в другой матрице.
    /// @param other Матрица исключаемых битов.
    public void andNot(Matrix3DBit other)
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
    public void nand(Matrix3DBit other)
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
    public void nor(Matrix3DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~(_cells[i] | other._cells[i]);
        }

        clearUnusedBits();
    }

    /// Выполняет покомпонентное логическое XNOR.
    /// @param other Сравниваемая матрица.
    public void xnor(Matrix3DBit other)
    {
        checkSize(other);

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = ~(_cells[i] ^ other._cells[i]);
        }

        clearUnusedBits();
    }

    /// Создаёт результат логического AND.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица пересечения.
    public static Matrix3DBit and(
            Matrix3DBit first,
            Matrix3DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.and(second);

        return result;
    }

    /// Создаёт результат логического OR.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица объединения.
    public static Matrix3DBit or(
            Matrix3DBit first,
            Matrix3DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.or(second);

        return result;
    }

    /// Создаёт результат логического XOR.
    /// @param first Первая матрица.
    /// @param second Вторая матрица.
    /// @return Новая матрица различающихся битов.
    public static Matrix3DBit xor(
            Matrix3DBit first,
            Matrix3DBit second)
    {
        first.checkSize(second);

        var result = first.copy();

        result.xor(second);

        return result;
    }

    /// Создаёт инвертированную копию матрицы.
    /// @param source Исходная матрица.
    /// @return Новая инвертированная матрица.
    public static Matrix3DBit not(Matrix3DBit source)
    {
        var result = source.copy();

        result.not();

        return result;
    }

    /// Подсчитывает установленные биты.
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
    /// @return Доля установленных битов.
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

    /// Вычисляет стандартное отклонение.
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
    /// @return Массив количества нулей и единиц.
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

    /// Подсчитывает установленные биты линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return Количество установленных битов.
    public int countLineX(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        return countRangeUnchecked(start, start + _width);
    }

    /// Подсчитывает установленные биты линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return Количество установленных битов.
    public int countLineY(int x, int z)
    {
        checkX(x);
        checkZ(z);

        return countStrided(
                indexUnchecked(x, 0, z),
                layerSize(),
                height()
        );
    }

    /// Подсчитывает установленные биты линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return Количество установленных битов.
    public int countLineZ(int x, int y)
    {
        checkX(x);
        checkY(y);

        return countStrided(
                indexUnchecked(x, y, 0),
                _width,
                _depth
        );
    }

    /// Подсчитывает значения линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countLineX(int y, int z, boolean value)
    {
        var count = countLineX(y, z);

        return value ? count : _width - count;
    }

    /// Подсчитывает значения линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countLineY(int x, int z, boolean value)
    {
        var count = countLineY(x, z);

        return value ? count : height() - count;
    }

    /// Подсчитывает значения линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countLineZ(int x, int y, boolean value)
    {
        var count = countLineZ(x, y);

        return value ? count : _depth - count;
    }

    /// Подсчитывает установленные биты плоскости XY.
    /// @param z Координата плоскости.
    /// @return Количество установленных битов.
    public int countPlaneXY(int z)
    {
        checkZ(z);

        var height = height();
        var layer = layerSize();
        var result = 0;

        for (var y = 0; y < height; y++)
        {
            var start = y * layer + z * _width;

            result += countRangeUnchecked(start, start + _width);
        }

        return result;
    }

    /// Подсчитывает установленные биты плоскости XZ.
    /// @param y Координата плоскости.
    /// @return Количество установленных битов.
    public int countPlaneXZ(int y)
    {
        checkY(y);

        var layer = layerSize();
        var start = y * layer;

        return countRangeUnchecked(start, start + layer);
    }

    /// Подсчитывает установленные биты плоскости YZ.
    /// @param x Координата плоскости.
    /// @return Количество установленных битов.
    public int countPlaneYZ(int x)
    {
        checkX(x);

        return countStrided(x, _width, _length / _width);
    }

    /// Подсчитывает установленные биты прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Количество установленных битов.
    public int countRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var layer = layerSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && depth == _depth)
        {
            return countRangeUnchecked(
                    offset,
                    offset + layer * height
            );
        }

        var result = 0;

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * layer;

                result += countRangeUnchecked(start, start + count);
            }

            return result;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layerOffset = offset + dy * layer;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layerOffset + dz * _width;

                result += countRangeUnchecked(start, start + width);
            }
        }

        return result;
    }

    /// Подсчитывает значения прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @param value Искомое значение.
    /// @return Количество совпадений.
    public int countRegion(
            int x, int y, int z,
            int width, int height, int depth,
            boolean value)
    {
        var count = countRegion(x, y, z, width, height, depth);

        return value ? count : width * height * depth - count;
    }

    /// Подсчитывает общие установленные биты двух матриц.
    /// @param other Сравниваемая матрица.
    /// @return Количество общих установленных битов.
    public int intersectionCount(Matrix3DBit other)
    {
        checkSize(other);

        var result = 0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += Long.bitCount(_cells[i] & other._cells[i]);
        }

        return result;
    }

    /// Подсчитывает установленные биты объединения.
    /// @param other Сравниваемая матрица.
    /// @return Количество установленных битов объединения.
    public int unionCount(Matrix3DBit other)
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
    public int dot(Matrix3DBit other)
    {
        return intersectionCount(other);
    }

    /// Вычисляет расстояние Хэмминга.
    /// @param other Сравниваемая матрица.
    /// @return Количество различающихся ячеек.
    public int hammingDistance(Matrix3DBit other)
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
    /// @return Доля различающихся ячеек.
    public double normalizedHammingDistance(Matrix3DBit other)
    {
        return (double)hammingDistance(other) / _length;
    }

    /// Вычисляет коэффициент сходства Жаккара.
    /// Две пустые матрицы считаются полностью совпадающими.
    /// @param other Сравниваемая матрица.
    /// @return Коэффициент сходства от 0 до 1.
    public double jaccardSimilarity(Matrix3DBit other)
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
    /// @return true, если матрицы пересекаются.
    public boolean intersects(Matrix3DBit other)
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
    public boolean containsAll(Matrix3DBit other)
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
    public boolean isDisjoint(Matrix3DBit other)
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
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или -1.
    public int nextSetBit(int start)
    {
        checkSearchStart(start);

        return nextBitUnchecked(start, _length, true);
    }

    /// Находит следующий неустановленный бит.
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или -1.
    public int nextClearBit(int start)
    {
        checkSearchStart(start);

        return nextBitUnchecked(start, _length, false);
    }

    /// Находит предыдущий установленный бит.
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или -1.
    public int previousSetBit(int start)
    {
        checkReverseSearchStart(start);

        return previousBitUnchecked(start, true);
    }

    /// Находит предыдущий неустановленный бит.
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или -1.
    public int previousClearBit(int start)
    {
        checkReverseSearchStart(start);

        return previousBitUnchecked(start, false);
    }

    /// Находит первое вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int indexOf(boolean value)
    {
        return nextBitUnchecked(0, _length, value);
    }

    /// Находит первое вхождение значения с заданной позиции.
    /// @param value Искомое значение.
    /// @param start Начальный включительный индекс.
    /// @return Линейный индекс или -1.
    public int indexOf(boolean value, int start)
    {
        checkSearchStart(start);

        return nextBitUnchecked(start, _length, value);
    }

    /// Находит первое вхождение значения внутри диапазона.
    /// @param value Искомое значение.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return Линейный индекс или -1.
    public int indexOf(boolean value, int start, int end)
    {
        checkRange(start, end);

        return nextBitUnchecked(start, end, value);
    }

    /// Находит последнее вхождение значения.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    public int lastIndexOf(boolean value)
    {
        return previousBitUnchecked(_length - 1, value);
    }

    /// Находит координаты первого вхождения значения.
    /// @param value Искомое значение.
    /// @return Координаты ячейки или null.
    public Vector3Int find(boolean value)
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

    /// Возвращает индексы установленных битов.
    /// @return Массив индексов в возрастающем порядке.
    public int[] getSetIndices()
    {
        return collectIndices(true);
    }

    /// Возвращает индексы неустановленных битов.
    /// @return Массив индексов в возрастающем порядке.
    public int[] getClearIndices()
    {
        return collectIndices(false);
    }

    /// Проверяет наличие установленных битов в диапазоне.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return true, если установлен хотя бы один бит.
    public boolean anyRange(int start, int end)
    {
        checkRange(start, end);

        return nextBitUnchecked(start, end, true) >= 0;
    }

    /// Проверяет заполненность диапазона.
    /// Пустой диапазон считается заполненным.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @return true, если все биты установлены.
    public boolean allRange(int start, int end)
    {
        checkRange(start, end);

        return nextBitUnchecked(start, end, false) < 0;
    }

    /// Проверяет наличие установленных битов в области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return true, если область содержит установленный бит.
    public boolean anyRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        return containsRegionValue(
                x, y, z,
                width, height, depth,
                true
        );
    }

    /// Проверяет заполненность прямоугольной области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return true, если все биты области установлены.
    public boolean allRegion(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        return !containsRegionValue(
                x, y, z,
                width, height, depth,
                false
        );
    }

    /// Отражает матрицу вдоль оси X.
    public void flipX()
    {
        if (_width == 1)
        {
            return;
        }

        for (var offset = 0; offset < _length; offset += _width)
        {
            reverseRangeUnchecked(offset, _width);
        }
    }

    /// Отражает матрицу вдоль оси Y.
    public void flipY()
    {
        var height = height();
        var layer = layerSize();
        var half = height >>> 1;

        for (var y = 0; y < half; y++)
        {
            swapRangesUnchecked(
                    y * layer,
                    (height - 1 - y) * layer,
                    layer
            );
        }
    }

    /// Отражает матрицу вдоль оси Z.
    public void flipZ()
    {
        var height = height();
        var layer = layerSize();
        var half = _depth >>> 1;

        for (var y = 0; y < height; y++)
        {
            var offset = y * layer;

            for (var z = 0; z < half; z++)
            {
                swapRangesUnchecked(
                        offset + z * _width,
                        offset + (_depth - 1 - z) * _width,
                        _width
                );
            }
        }
    }

    /// Меняет местами оси X и Y.
    /// @return Новая транспонированная матрица.
    public Matrix3DBit transposeXY()
    {
        return transform(1, 0, 2, 0);
    }

    /// Меняет местами оси X и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DBit transposeXZ()
    {
        return transform(2, 1, 0, 0);
    }

    /// Меняет местами оси Y и Z.
    /// @return Новая транспонированная матрица.
    public Matrix3DBit transposeYZ()
    {
        return transform(0, 2, 1, 0);
    }

    /// Меняет местами оси X и Y без выделения новой матрицы.
    /// @throws IllegalStateException Если размеры осей различаются.
    public void transposeXYInPlace()
    {
        checkEqualAxes(_width, height());

        for (var z = 0; z < _depth; z++)
        {
            for (var y = 0; y < _width; y++)
            {
                for (var x = y + 1; x < _width; x++)
                {
                    swapUnchecked(
                            indexUnchecked(x, y, z),
                            indexUnchecked(y, x, z)
                    );
                }
            }
        }
    }

    /// Меняет местами оси X и Z без выделения новой матрицы.
    /// @throws IllegalStateException Если размеры осей различаются.
    public void transposeXZInPlace()
    {
        checkEqualAxes(_width, _depth);

        var height = height();

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = z + 1; x < _width; x++)
                {
                    swapUnchecked(
                            indexUnchecked(x, y, z),
                            indexUnchecked(z, y, x)
                    );
                }
            }
        }
    }

    /// Меняет местами оси Y и Z без выделения новой матрицы.
    /// @throws IllegalStateException Если размеры осей различаются.
    public void transposeYZInPlace()
    {
        checkEqualAxes(height(), _depth);

        for (var y = 0; y < _depth; y++)
        {
            for (var z = y + 1; z < _depth; z++)
            {
                swapRangesUnchecked(
                        indexUnchecked(0, y, z),
                        indexUnchecked(0, z, y),
                        _width
                );
            }
        }
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси X.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateX90()
    {
        return transform(0, 2, 1, 2);
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Y.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateY90()
    {
        return transform(2, 1, 0, 4);
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Z.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateZ90()
    {
        return transform(1, 0, 2, 1);
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси X.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateX270()
    {
        return transform(0, 2, 1, 4);
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Y.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateY270()
    {
        return transform(2, 1, 0, 1);
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Z.
    /// @return Новая повёрнутая матрица.
    public Matrix3DBit rotateZ270()
    {
        return transform(1, 0, 2, 2);
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси X.
    /// Не выделяет новую матрицу.
    public void rotateX90InPlace()
    {
        transposeYZInPlace();
        flipY();
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Y.
    /// Не выделяет новую матрицу.
    public void rotateY90InPlace()
    {
        transposeXZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на 90 градусов вокруг оси Z.
    /// Не выделяет новую матрицу.
    public void rotateZ90InPlace()
    {
        transposeXYInPlace();
        flipX();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси X.
    /// Не выделяет новую матрицу.
    public void rotateX270InPlace()
    {
        transposeYZInPlace();
        flipZ();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Y.
    /// Не выделяет новую матрицу.
    public void rotateY270InPlace()
    {
        transposeXZInPlace();
        flipX();
    }

    /// Поворачивает матрицу на 270 градусов вокруг оси Z.
    /// Не выделяет новую матрицу.
    public void rotateZ270InPlace()
    {
        transposeXYInPlace();
        flipY();
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси X.
    public void rotateX180()
    {
        var rows = _length / _width;
        var half = rows >>> 1;

        for (var row = 0; row < half; row++)
        {
            swapRangesUnchecked(
                    row * _width,
                    (rows - 1 - row) * _width,
                    _width
            );
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Y.
    public void rotateY180()
    {
        var layer = layerSize();

        for (var offset = 0; offset < _length; offset += layer)
        {
            reverseRangeUnchecked(offset, layer);
        }
    }

    /// Поворачивает матрицу на 180 градусов вокруг оси Z.
    public void rotateZ180()
    {
        var height = height();
        var layer = layerSize();
        var half = height >>> 1;

        for (var y = 0; y < half; y++)
        {
            var first = y * layer;
            var second = (height - 1 - y) * layer;

            for (var z = 0; z < _depth; z++)
            {
                var offset = z * _width;

                swapReversedRangesUnchecked(
                        first + offset,
                        second + offset,
                        _width
                );
            }
        }

        if ((height & 1) != 0)
        {
            var offset = half * layer;

            for (var z = 0; z < _depth; z++)
            {
                reverseRangeUnchecked(
                        offset + z * _width,
                        _width
                );
            }
        }
    }

    /// Инвертирует линейный порядок всех ячеек.
    public void reverse()
    {
        reverseRangeUnchecked(0, _length);
    }

    /// Создаёт матрицу со смещёнными координатами.
    /// Ячейки за пределами матрицы отбрасываются.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @param z Смещение по оси Z.
    /// @param defaultValue Значение новых ячеек.
    /// @return Новая смещённая матрица.
    public Matrix3DBit shift(
            int x, int y, int z,
            boolean defaultValue)
    {
        var height = height();

        var result = new Matrix3DBit(
                _width,
                height,
                _depth,
                defaultValue
        );

        if (x <= -_width || x >= _width
                || y <= -height || y >= height
                || z <= -_depth || z >= _depth)
        {
            return result;
        }

        result.copyRegionUnchecked(
                this,
                Math.max(0, -x),
                Math.max(0, -y),
                Math.max(0, -z),
                Math.max(0, x),
                Math.max(0, y),
                Math.max(0, z),
                _width - Math.abs(x),
                height - Math.abs(y),
                _depth - Math.abs(z)
        );

        return result;
    }

    /// Создаёт матрицу со смещёнными координатами.
    /// Новые ячейки заполняются нулями.
    /// @param x Смещение по оси X.
    /// @param y Смещение по оси Y.
    /// @param z Смещение по оси Z.
    /// @return Новая смещённая матрица.
    public Matrix3DBit shift(int x, int y, int z)
    {
        return shift(x, y, z, false);
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix3DBit copy()
    {
        return new Matrix3DBit(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix3DBit other)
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
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @return Матрица выбранной области.
    public Matrix3DBit subMatrix(
            int x, int y, int z,
            int width, int height, int depth)
    {
        checkRegion(x, y, z, width, height, depth);

        var result = new Matrix3DBit(width, height, depth);

        result.copyRegionUnchecked(
                this,
                x, y, z,
                0, 0, 0,
                width, height, depth
        );

        return result;
    }

    /// Создаёт копию прямоугольной области.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return Матрица выбранной области.
    public Matrix3DBit subMatrix(
            Vector3Int position,
            Vector3Int size)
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
    public void paste(Matrix3DBit source, int x, int y, int z)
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

    /// Копирует матрицу в указанную позицию.
    /// @param source Исходная матрица.
    /// @param position Целевая позиция.
    public void paste(Matrix3DBit source, Vector3Int position)
    {
        paste(source, position.x(), position.y(), position.z());
    }

    /// Копирует последовательный диапазон битов.
    /// Поддерживает перекрывающиеся диапазоны одной матрицы.
    /// @param source Исходная матрица.
    /// @param sourceIndex Начальный индекс источника.
    /// @param targetIndex Начальный индекс назначения.
    /// @param count Количество копируемых битов.
    public void copyRange(
            Matrix3DBit source,
            int sourceIndex,
            int targetIndex,
            int count)
    {
        checkArrayRange(source._length, sourceIndex, count);
        checkArrayRange(_length, targetIndex, count);

        copyRangeUnchecked(
                source,
                sourceIndex,
                targetIndex,
                count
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
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    public void copyRegion(
            Matrix3DBit source,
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
    /// @param size Размеры области.
    public void copyRegion(
            Matrix3DBit source,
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

    /// Создаёт матрицу нового размера с сохранением общей области.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Матрица нового размера.
    public Matrix3DBit resize(int width, int height, int depth)
    {
        return resize(width, height, depth, false);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix3DBit resize(
            int width,
            int height,
            int depth,
            boolean defaultValue)
    {
        var result = new Matrix3DBit(
                width,
                height,
                depth,
                defaultValue
        );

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

    /// Создаёт матрицу другой формы.
    /// Сохраняет количество ячеек и линейный порядок битов.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Независимая матрица новой формы.
    public Matrix3DBit reshape(int width, int height, int depth)
    {
        if (calculateLength(width, height, depth) != _length)
        {
            throw new IllegalArgumentException("Matrix length mismatch");
        }

        return new Matrix3DBit(width, height, depth, _cells);
    }

    /// Масштабирует матрицу методом ближайшего соседа.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param depth Новая глубина.
    /// @return Масштабированная матрица.
    public Matrix3DBit resample(int width, int height, int depth)
    {
        var result = new Matrix3DBit(width, height, depth);

        if (sameSize(result))
        {
            result.copyFrom(this);

            return result;
        }

        if (isZero())
        {
            return result;
        }

        if (isFull())
        {
            result.setAll();

            return result;
        }

        var sourceHeight = height();
        var sourceLayer = layerSize();
        var targetLayer = result.layerSize();
        var xIndices = new int[width];
        var zOffsets = new int[depth];

        for (var x = 0; x < width; x++)
        {
            xIndices[x] = nearestIndex(x, width, _width);
        }

        for (var z = 0; z < depth; z++)
        {
            zOffsets[z] = nearestIndex(z, depth, _depth) * _width;
        }

        for (var y = 0; y < height; y++)
        {
            var sourceY = nearestIndex(y, height, sourceHeight);
            var sourceOffset = sourceY * sourceLayer;
            var targetOffset = y * targetLayer;

            for (var z = 0; z < depth; z++)
            {
                var sourceRow = sourceOffset + zOffsets[z];
                var targetRow = targetOffset + z * width;

                for (var x = 0; x < width;)
                {
                    var count = Math.min(64, width - x);
                    var word = 0L;

                    for (var bit = 0; bit < count; bit++)
                    {
                        var index = sourceRow + xIndices[x + bit];

                        word |= (
                                (_cells[index >>> 6] >>> index) & 1L
                        ) << bit;
                    }

                    result.writeBitsUnchecked(
                            targetRow + x,
                            count,
                            word
                    );

                    x += count;
                }
            }
        }

        return result;
    }

    /// Возвращает значение ближайшей ячейки.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Значение ближайшей ячейки.
    public boolean sampleNearest(double x, double y, double z)
    {
        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height() - 1.0
                && z >= 0.0 && z <= _depth - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        return getUnchecked(
                (int)Math.round(x),
                (int)Math.round(y),
                (int)Math.round(z)
        );
    }

    /// Возвращает ближайшую ячейку с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @param z Вещественная координата Z.
    /// @return Значение ближайшей допустимой ячейки.
    public boolean sampleNearestClamped(
            double x,
            double y,
            double z)
    {
        if (Double.isNaN(x)
                || Double.isNaN(y)
                || Double.isNaN(z))
        {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        return getUnchecked(
                (int)Math.round(Math.clamp(x, 0.0, _width - 1.0)),
                (int)Math.round(Math.clamp(y, 0.0, height() - 1.0)),
                (int)Math.round(Math.clamp(z, 0.0, _depth - 1.0))
        );
    }

    /// Преобразует матрицу в Matrix3DByte.
    /// @return Новая матрица со значениями 0 и 1.
    public Matrix3DByte toMatrix3DByte()
    {
        var result = new Matrix3DByte(_width, height(), _depth);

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

    /// Преобразует матрицу в Matrix3DShort.
    /// @return Новая матрица со значениями 0 и 1.
    public Matrix3DShort toMatrix3DShort()
    {
        var result = new Matrix3DShort(_width, height(), _depth);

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

    /// Преобразует матрицу в Matrix3DInt.
    /// @return Новая матрица со значениями 0 и 1.
    public Matrix3DInt toMatrix3DInt()
    {
        var result = new Matrix3DInt(_width, height(), _depth);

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

    /// Преобразует матрицу в Matrix3DFloat.
    /// Использует координаты для независимости от порядка хранения.
    /// @return Новая матрица со значениями 0.0 и 1.0.
    public Matrix3DFloat toMatrix3DFloat()
    {
        var result = new Matrix3DFloat(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var row = index / _width;
                var y = row / _depth;

                result.set(
                        index - row * _width,
                        y,
                        row - y * _depth,
                        1.0f
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Преобразует матрицу в Matrix3DDouble.
    /// Использует координаты для независимости от порядка хранения.
    /// @return Новая матрица со значениями 0.0 и 1.0.
    public Matrix3DDouble toMatrix3DDouble()
    {
        var result = new Matrix3DDouble(_width, height(), _depth);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var row = index / _width;
                var y = row / _depth;

                result.set(
                        index - row * _width,
                        y,
                        row - y * _depth,
                        1.0
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix3DByte.
    /// Ненулевые значения преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DByte(Matrix3DByte source)
    {
        var result = new Matrix3DBit(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix3DShort.
    /// Ненулевые значения преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DShort(Matrix3DShort source)
    {
        var result = new Matrix3DBit(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix3DInt.
    /// Ненулевые значения преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DInt(Matrix3DInt source)
    {
        var result = new Matrix3DBit(
                source.width(),
                source.height(),
                source.depth()
        );

        for (var i = 0; i < result._length; i++)
        {
            if (source.get(i) != 0)
            {
                result.setUnchecked(i, true);
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix3DFloat.
    /// Ненулевые значения, кроме NaN, преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DFloat(Matrix3DFloat source)
    {
        var width = source.width();
        var height = source.height();
        var depth = source.depth();
        var result = new Matrix3DBit(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    var value = source.get(x, y, z);

                    if (value != 0.0f && !Float.isNaN(value))
                    {
                        result.setUnchecked(index, true);
                    }

                    index++;
                }
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из Matrix3DDouble.
    /// Ненулевые значения, кроме NaN, преобразуются в true.
    /// @param source Исходная матрица.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DDouble(Matrix3DDouble source)
    {
        var width = source.width();
        var height = source.height();
        var depth = source.depth();
        var result = new Matrix3DBit(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    var value = source.get(x, y, z);

                    if (value != 0.0 && !Double.isNaN(value))
                    {
                        result.setUnchecked(index, true);
                    }

                    index++;
                }
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу по пороговому значению.
    /// @param source Исходная матрица.
    /// @param threshold Минимальное значение для установки бита.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DInt(
            Matrix3DInt source,
            int threshold)
    {
        var result = new Matrix3DBit(
                source.width(),
                source.height(),
                source.depth()
        );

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
    /// @param threshold Минимальное значение для установки бита.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DFloat(
            Matrix3DFloat source,
            float threshold)
    {
        if (Float.isNaN(threshold))
        {
            throw new IllegalArgumentException("Invalid threshold");
        }

        var width = source.width();
        var height = source.height();
        var depth = source.depth();
        var result = new Matrix3DBit(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    if (source.get(x, y, z) >= threshold)
                    {
                        result.setUnchecked(index, true);
                    }

                    index++;
                }
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу по пороговому значению.
    /// Значения NaN не устанавливают биты.
    /// @param source Исходная матрица.
    /// @param threshold Минимальное значение для установки бита.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromMatrix3DDouble(
            Matrix3DDouble source,
            double threshold)
    {
        if (Double.isNaN(threshold))
        {
            throw new IllegalArgumentException("Invalid threshold");
        }

        var width = source.width();
        var height = source.height();
        var depth = source.depth();
        var result = new Matrix3DBit(width, height, depth);
        var index = 0;

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < depth; z++)
            {
                for (var x = 0; x < width; x++)
                {
                    if (source.get(x, y, z) >= threshold)
                    {
                        result.setUnchecked(index, true);
                    }

                    index++;
                }
            }
        }

        return result;
    }

    /// Возвращает копию массива упакованных битов.
    /// @return Независимый массив long.
    public long[] toArray()
    {
        return _cells.clone();
    }

    /// Возвращает массив логических значений.
    /// @return Независимый массив boolean.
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

    /// Возвращает массив числовых значений.
    /// @return Массив byte со значениями 0 и 1.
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
        var result = new byte[(int)((_length + 7L) >>> 3)];

        for (var i = 0; i < result.length; i++)
        {
            result[i] = (byte)(
                    _cells[i >>> 3] >>> ((i & 7) << 3)
            );
        }

        return result;
    }

    /// Создаёт матрицу из упакованного массива байтов.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param depth Глубина матрицы.
    /// @param values Исходный массив упакованных байтов.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromPackedByteArray(
            int width,
            int height,
            int depth,
            byte[] values)
    {
        var result = new Matrix3DBit(width, height, depth);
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

        Arrays.fill(destination, offset, offset + _length, false);

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var target = offset + (i << 6);

            while (word != 0)
            {
                destination[target + Long.numberOfTrailingZeros(word)] = true;

                word &= word - 1;
            }
        }
    }

    /// Заменяет содержимое матрицы логическими значениями.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    public void copyFrom(boolean[] source, int offset)
    {
        checkArrayRange(source.length, offset, _length);

        for (var i = 0; i < _cells.length; i++)
        {
            var start = i << 6;
            var count = Math.min(64, _length - start);

            _cells[i] = packBooleans(source, offset + start, count);
        }
    }

    /// Создаёт трёхмерный массив в формате [y][z][x].
    /// @return Независимый трёхмерный массив boolean.
    public boolean[][][] toArray3D()
    {
        var height = height();
        var result = new boolean[height][_depth][_width];

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                copyLineTo(
                        indexUnchecked(0, y, z),
                        1,
                        _width,
                        result[y][z],
                        0
                );
            }
        }

        return result;
    }

    /// Создаёт битовую матрицу из одномерного массива.
    /// @param width Ширина матрицы.
    /// @param height Высота матрицы.
    /// @param depth Глубина матрицы.
    /// @param values Исходный массив значений.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromArray(
            int width,
            int height,
            int depth,
            boolean[] values)
    {
        var result = new Matrix3DBit(width, height, depth);

        if (values.length != result._length)
        {
            throw new IllegalArgumentException("Invalid array length");
        }

        result.copyFrom(values, 0);

        return result;
    }

    /// Создаёт битовую матрицу из массива формата [y][z][x].
    /// @param values Исходный прямоугольный массив.
    /// @return Новая битовая матрица.
    public static Matrix3DBit fromArray(boolean[][][] values)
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
        var result = new Matrix3DBit(width, height, depth);

        for (var y = 0; y < height; y++)
        {
            if (values[y].length != depth)
            {
                throw new IllegalArgumentException("Invalid layer dimensions");
            }

            for (var z = 0; z < depth; z++)
            {
                if (values[y][z].length != width)
                {
                    throw new IllegalArgumentException("Invalid row dimensions");
                }

                result.writeLine(
                        result.indexUnchecked(0, y, z),
                        1,
                        values[y][z],
                        0,
                        width
                );
            }
        }

        return result;
    }

    /// Проверяет принадлежность координат матрице.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если координаты допустимы.
    public boolean contains(int x, int y, int z)
    {
        return (x | y | z) >= 0
                && x < _width
                && z < _depth
                && (long)y * layerSize() < _length;
    }

    /// Проверяет принадлежность позиции матрице.
    /// @param position Координаты ячейки.
    /// @return true, если позиция допустима.
    public boolean contains(Vector3Int position)
    {
        return contains(position.x(), position.y(), position.z());
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс.
    /// @return true, если индекс допустим.
    public boolean contains(int index)
    {
        return index >= 0 && index < _length;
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
                && y <= height() - height
                && z <= _depth - depth;
    }

    /// Проверяет принадлежность прямоугольной области матрице.
    /// @param position Начальная позиция области.
    /// @param size Размеры области.
    /// @return true, если область полностью находится внутри матрицы.
    public boolean containsRegion(
            Vector3Int position,
            Vector3Int size)
    {
        return containsRegion(
                position.x(), position.y(), position.z(),
                size.x(), size.y(), size.z()
        );
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если ячейка находится на поверхности.
    public boolean isBorder(int x, int y, int z)
    {
        var height = height();

        return (x | y | z) >= 0
                && x < _width
                && y < height
                && z < _depth
                && (x == 0 || x == _width - 1
                || y == 0 || y == height - 1
                || z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность ячейки внешней поверхности.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится на поверхности.
    public boolean isBorder(Vector3Int position)
    {
        return isBorder(position.x(), position.y(), position.z());
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если ячейка находится на ребре или в углу.
    public boolean isEdge(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            return false;
        }

        var borderX = x == 0 || x == _width - 1;
        var borderY = y == 0 || y == height() - 1;
        var borderZ = z == 0 || z == _depth - 1;

        return borderX && (borderY || borderZ)
                || borderY && borderZ;
    }

    /// Проверяет принадлежность ячейки ребру матрицы.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится на ребре или в углу.
    public boolean isEdge(Vector3Int position)
    {
        return isEdge(position.x(), position.y(), position.z());
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(int x, int y, int z)
    {
        return (x == 0 || x == _width - 1)
                && (y == 0 || y == height() - 1)
                && (z == 0 || z == _depth - 1);
    }

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param position Координаты ячейки.
    /// @return true, если ячейка находится в углу.
    public boolean isCorner(Vector3Int position)
    {
        return isCorner(position.x(), position.y(), position.z());
    }

    /// Проверяет принадлежность ячейки пространственной диагонали.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если ячейка находится на главной диагонали.
    public boolean isDiagonal(int x, int y, int z)
    {
        return x == y && y == z && contains(x, y, z);
    }

    /// Проверяет равенство размеров всех осей.
    /// @return true, если матрица кубическая.
    public boolean isCube()
    {
        return _width == _depth && _width == height();
    }

    /// Проверяет совпадение размеров матриц.
    /// @param other Сравниваемая матрица.
    /// @return true, если размеры совпадают.
    public boolean sameSize(Matrix3DBit other)
    {
        return _width == other._width
                && _depth == other._depth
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

    /// Проверяет заполненность линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если все биты линии установлены.
    public boolean isLineXFull(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        return nextBitUnchecked(start, start + _width, false) < 0;
    }

    /// Проверяет отсутствие установленных битов в линии X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    /// @return true, если линия пустая.
    public boolean isLineXEmpty(int y, int z)
    {
        checkY(y);
        checkZ(z);

        var start = indexUnchecked(0, y, z);

        return nextBitUnchecked(start, start + _width, true) < 0;
    }

    /// Проверяет заполненность линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return true, если все биты линии установлены.
    public boolean isLineYFull(int x, int z)
    {
        checkX(x);
        checkZ(z);

        return isStridedFilled(
                indexUnchecked(x, 0, z),
                layerSize(),
                height(),
                true
        );
    }

    /// Проверяет отсутствие установленных битов в линии Y.
    /// @param x Координата X.
    /// @param z Координата Z.
    /// @return true, если линия пустая.
    public boolean isLineYEmpty(int x, int z)
    {
        checkX(x);
        checkZ(z);

        return isStridedFilled(
                indexUnchecked(x, 0, z),
                layerSize(),
                height(),
                false
        );
    }

    /// Проверяет заполненность линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если все биты линии установлены.
    public boolean isLineZFull(int x, int y)
    {
        checkX(x);
        checkY(y);

        return isStridedFilled(
                indexUnchecked(x, y, 0),
                _width,
                _depth,
                true
        );
    }

    /// Проверяет отсутствие установленных битов в линии Z.
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @return true, если линия пустая.
    public boolean isLineZEmpty(int x, int y)
    {
        checkX(x);
        checkY(y);

        return isStridedFilled(
                indexUnchecked(x, y, 0),
                _width,
                _depth,
                false
        );
    }

    /// Проверяет заполненность плоскости XZ.
    /// @param y Координата плоскости.
    /// @return true, если все биты плоскости установлены.
    public boolean isPlaneXZFull(int y)
    {
        checkY(y);

        var layer = layerSize();
        var start = y * layer;

        return nextBitUnchecked(start, start + layer, false) < 0;
    }

    /// Проверяет отсутствие установленных битов в плоскости XZ.
    /// @param y Координата плоскости.
    /// @return true, если плоскость пустая.
    public boolean isPlaneXZEmpty(int y)
    {
        checkY(y);

        var layer = layerSize();
        var start = y * layer;

        return nextBitUnchecked(start, start + layer, true) < 0;
    }

    /// Проверяет зеркальную симметрию вдоль оси X.
    /// @return true, если противоположные ячейки совпадают.
    public boolean isSymmetricX()
    {
        for (var offset = 0; offset < _length; offset += _width)
        {
            if (!isRangeSymmetric(offset, _width))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси Y.
    /// @return true, если противоположные слои совпадают.
    public boolean isSymmetricY()
    {
        var height = height();
        var layer = layerSize();
        var half = height >>> 1;

        for (var y = 0; y < half; y++)
        {
            if (!rangesEqualUnchecked(
                    y * layer,
                    (height - 1 - y) * layer,
                    layer))
            {
                return false;
            }
        }

        return true;
    }

    /// Проверяет зеркальную симметрию вдоль оси Z.
    /// @return true, если противоположные ячейки совпадают.
    public boolean isSymmetricZ()
    {
        var height = height();
        var layer = layerSize();
        var half = _depth >>> 1;

        for (var y = 0; y < height; y++)
        {
            var offset = y * layer;

            for (var z = 0; z < half; z++)
            {
                if (!rangesEqualUnchecked(
                        offset + z * _width,
                        offset + (_depth - 1 - z) * _width,
                        _width))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет центральную симметрию матрицы.
    /// @return true, если противоположные ячейки совпадают.
    public boolean isCentralSymmetric()
    {
        return isRangeSymmetric(0, _length);
    }

    /// Проверяет симметрию при перестановке осей X и Y.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricXY()
    {
        if (_width != height())
        {
            return false;
        }

        for (var z = 0; z < _depth; z++)
        {
            for (var y = 0; y < _width; y++)
            {
                for (var x = y + 1; x < _width; x++)
                {
                    if (getUnchecked(x, y, z)
                            != getUnchecked(y, x, z))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметрию при перестановке осей X и Z.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricXZ()
    {
        if (_width != _depth)
        {
            return false;
        }

        var height = height();

        for (var y = 0; y < height; y++)
        {
            for (var z = 0; z < _depth; z++)
            {
                for (var x = z + 1; x < _width; x++)
                {
                    if (getUnchecked(x, y, z)
                            != getUnchecked(z, y, x))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /// Проверяет симметрию при перестановке осей Y и Z.
    /// @return true, если матрица симметрична.
    public boolean isSymmetricYZ()
    {
        if (height() != _depth)
        {
            return false;
        }

        for (var y = 0; y < _depth; y++)
        {
            for (var z = y + 1; z < _depth; z++)
            {
                if (!rangesEqualUnchecked(
                        indexUnchecked(0, y, z),
                        indexUnchecked(0, z, y),
                        _width))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет отсутствие установленных битов вне диагонали.
    /// @return true, если матрица кубическая и диагональная.
    public boolean isDiagonal()
    {
        if (!isCube())
        {
            return false;
        }

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var row = index / _width;
                var y = row / _depth;
                var x = index - row * _width;
                var z = row - y * _depth;

                if (x != y || y != z)
                {
                    return false;
                }

                word &= word - 1;
            }
        }

        return true;
    }

    /// Выполняет перестановку и отражение координатных осей.
    /// @param axisX Исходная ось новой координаты X.
    /// @param axisY Исходная ось новой координаты Y.
    /// @param axisZ Исходная ось новой координаты Z.
    /// @param flips Маска отражаемых осей.
    /// @return Новая преобразованная матрица.
    private Matrix3DBit transform(
            int axisX,
            int axisY,
            int axisZ,
            int flips)
    {
        var height = height();

        var newWidth = selectAxis(
                axisX, _width, height, _depth
        );

        var newHeight = selectAxis(
                axisY, _width, height, _depth
        );

        var newDepth = selectAxis(
                axisZ, _width, height, _depth
        );

        var result = new Matrix3DBit(
                newWidth,
                newHeight,
                newDepth
        );

        var flipX = (flips & 1) != 0;
        var flipY = (flips & 2) != 0;
        var flipZ = (flips & 4) != 0;

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i];
            var offset = i << 6;

            while (word != 0)
            {
                var index = offset + Long.numberOfTrailingZeros(word);
                var row = index / _width;
                var y = row / _depth;
                var x = index - row * _width;
                var z = row - y * _depth;

                var targetX = selectAxis(axisX, x, y, z);
                var targetY = selectAxis(axisY, x, y, z);
                var targetZ = selectAxis(axisZ, x, y, z);

                result.setUnchecked(
                        flipX ? newWidth - 1 - targetX : targetX,
                        flipY ? newHeight - 1 - targetY : targetY,
                        flipZ ? newDepth - 1 - targetZ : targetZ,
                        true
                );

                word &= word - 1;
            }
        }

        return result;
    }

    /// Выбирает значение координатной оси.
    /// @param axis Индекс оси.
    /// @param x Значение X.
    /// @param y Значение Y.
    /// @param z Значение Z.
    /// @return Значение выбранной оси.
    private static int selectAxis(int axis, int x, int y, int z)
    {
        return switch (axis)
        {
            case 0 -> x;
            case 1 -> y;
            case 2 -> z;
            default -> throw new IllegalArgumentException("Invalid axis");
        };
    }

    /// Заполняет последовательный диапазон без проверки границ.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Значение заполнения.
    private void fillRangeUnchecked(
            int start,
            int end,
            boolean value)
    {
        if (start == end)
        {
            return;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var firstMask = -1L << start;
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

    /// Инвертирует последовательный диапазон без проверки границ.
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
        var firstMask = -1L << start;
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

    /// Заполняет ячейки с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @param value Значение заполнения.
    private void fillStrided(
            int start,
            int stride,
            int count,
            boolean value)
    {
        if (stride == 1)
        {
            fillRangeUnchecked(start, start + count, value);

            return;
        }

        if (value)
        {
            for (var i = 0; i < count; i++)
            {
                var index = start + i * stride;

                _cells[index >>> 6] |= 1L << index;
            }
        }
        else
        {
            for (var i = 0; i < count; i++)
            {
                var index = start + i * stride;

                _cells[index >>> 6] &= ~(1L << index);
            }
        }
    }

    /// Инвертирует ячейки с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    private void toggleStrided(int start, int stride, int count)
    {
        if (stride == 1)
        {
            toggleRangeUnchecked(start, start + count);

            return;
        }

        for (var i = 0; i < count; i++)
        {
            toggleUnchecked(start + i * stride);
        }
    }

    /// Считывает линию с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @return Массив значений линии.
    private boolean[] readLine(int start, int stride, int count)
    {
        var result = new boolean[count];

        copyLineTo(start, stride, count, result, 0);

        return result;
    }

    /// Копирует линию в существующий массив.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @param destination Целевой массив.
    /// @param offset Начальный индекс целевого массива.
    private void copyLineTo(
            int start,
            int stride,
            int count,
            boolean[] destination,
            int offset)
    {
        checkArrayRange(destination.length, offset, count);

        for (var i = 0; i < count; i++)
        {
            destination[offset + i] =
                    getUnchecked(start + i * stride);
        }
    }

    /// Записывает линию с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс исходного массива.
    /// @param count Количество ячеек.
    private void writeLine(
            int start,
            int stride,
            boolean[] source,
            int offset,
            int count)
    {
        if (stride == 1)
        {
            for (var i = 0; i < count;)
            {
                var bits = Math.min(64, count - i);

                writeBitsUnchecked(
                        start + i,
                        bits,
                        packBooleans(source, offset + i, bits)
                );

                i += bits;
            }

            return;
        }

        for (var i = 0; i < count; i++)
        {
            setUnchecked(
                    start + i * stride,
                    source[offset + i]
            );
        }
    }

    /// Считывает линию в упакованном виде.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @return Массив упакованных битов.
    private long[] readPackedLine(
            int start,
            int stride,
            int count)
    {
        var result = new long[calculateWordCount(count)];

        if (stride == 1 && (start & 63) == 0)
        {
            System.arraycopy(
                    _cells,
                    start >>> 6,
                    result,
                    0,
                    result.length
            );

            var remainder = count & 63;

            if (remainder != 0)
            {
                result[result.length - 1] &= lowMask(remainder);
            }

            return result;
        }

        for (var i = 0; i < result.length; i++)
        {
            var offset = i << 6;
            var bits = Math.min(64, count - offset);

            result[i] = readStridedMask(
                    start + offset * stride,
                    stride,
                    bits
            );
        }

        return result;
    }

    /// Записывает линию из упакованного массива.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @param values Исходный массив упакованных битов.
    private void writePackedLine(
            int start,
            int stride,
            int count,
            long[] values)
    {
        checkLineLength(values.length, calculateWordCount(count));

        for (var i = 0; i < values.length; i++)
        {
            var offset = i << 6;
            var bits = Math.min(64, count - offset);

            writeStridedMask(
                    start + offset * stride,
                    stride,
                    bits,
                    values[i]
            );
        }
    }

    /// Считывает до 64 бит с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество битов.
    /// @return Упакованные значения.
    private long readStridedMask(
            int start,
            int stride,
            int count)
    {
        if (stride == 1)
        {
            return readBitsUnchecked(start, count);
        }

        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            var index = start + i * stride;

            result |= (
                    (_cells[index >>> 6] >>> index) & 1L
            ) << i;
        }

        return result;
    }

    /// Записывает до 64 бит с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество битов.
    /// @param value Упакованные значения.
    private void writeStridedMask(
            int start,
            int stride,
            int count,
            long value)
    {
        if (stride == 1)
        {
            writeBitsUnchecked(start, count, value);

            return;
        }

        for (var i = 0; i < count; i++)
        {
            setUnchecked(
                    start + i * stride,
                    ((value >>> i) & 1L) != 0
            );
        }
    }

    /// Подсчитывает установленные биты с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @return Количество установленных битов.
    private int countStrided(int start, int stride, int count)
    {
        if (stride == 1)
        {
            return countRangeUnchecked(start, start + count);
        }

        var result = 0;

        for (var i = 0; i < count; i++)
        {
            var index = start + i * stride;

            result += (int)(
                    (_cells[index >>> 6] >>> index) & 1L
            );
        }

        return result;
    }

    /// Проверяет равенство ячеек с постоянным шагом.
    /// @param start Начальный индекс.
    /// @param stride Шаг между ячейками.
    /// @param count Количество ячеек.
    /// @param value Проверяемое значение.
    /// @return true, если все ячейки равны value.
    private boolean isStridedFilled(
            int start,
            int stride,
            int count,
            boolean value)
    {
        if (stride == 1)
        {
            return nextBitUnchecked(
                    start,
                    start + count,
                    !value
            ) < 0;
        }

        for (var i = 0; i < count; i++)
        {
            if (getUnchecked(start + i * stride) != value)
            {
                return false;
            }
        }

        return true;
    }

    /// Считывает до 64 последовательных битов.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @return Упакованные значения.
    private long readBitsUnchecked(int start, int count)
    {
        var word = start >>> 6;
        var shift = start & 63;
        var result = _cells[word] >>> shift;

        if (count > 64 - shift)
        {
            result |= _cells[word + 1] << (64 - shift);
        }

        return result & lowMask(count);
    }

    /// Записывает до 64 последовательных битов.
    /// Сохраняет значения за пределами диапазона.
    /// @param start Начальный линейный индекс.
    /// @param count Количество битов от 1 до 64.
    /// @param value Упакованные значения.
    private void writeBitsUnchecked(
            int start,
            int count,
            long value)
    {
        var word = start >>> 6;
        var shift = start & 63;

        if (shift == 0 && count == 64)
        {
            _cells[word] = value;

            return;
        }

        var firstCount = Math.min(count, 64 - shift);
        var firstMask = lowMask(firstCount) << shift;

        _cells[word] =
                (_cells[word] & ~firstMask)
                        | ((value << shift) & firstMask);

        var remaining = count - firstCount;

        if (remaining > 0)
        {
            var secondMask = lowMask(remaining);

            _cells[word + 1] =
                    (_cells[word + 1] & ~secondMask)
                            | ((value >>> firstCount) & secondMask);
        }
    }

    /// Подсчитывает установленные биты диапазона.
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
        var firstMask = -1L << start;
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

    /// Находит следующее вхождение значения внутри диапазона.
    /// Не выполняет поиск за пределами диапазона.
    /// @param start Начальный включительный индекс.
    /// @param end Конечный исключительный индекс.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    private int nextBitUnchecked(
            int start,
            int end,
            boolean value)
    {
        if (start == end)
        {
            return -1;
        }

        var firstWord = start >>> 6;
        var lastWord = (end - 1) >>> 6;
        var inversion = value ? 0L : -1L;
        var word = (_cells[firstWord] ^ inversion)
                & (-1L << start);

        if (firstWord == lastWord)
        {
            word &= lowMask(((end - 1) & 63) + 1);

            return word == 0
                    ? -1
                    : (firstWord << 6)
                    + Long.numberOfTrailingZeros(word);
        }

        if (word != 0)
        {
            return (firstWord << 6)
                    + Long.numberOfTrailingZeros(word);
        }

        for (var i = firstWord + 1; i < lastWord; i++)
        {
            word = _cells[i] ^ inversion;

            if (word != 0)
            {
                return (i << 6)
                        + Long.numberOfTrailingZeros(word);
            }
        }

        word = (_cells[lastWord] ^ inversion)
                & lowMask(((end - 1) & 63) + 1);

        return word == 0
                ? -1
                : (lastWord << 6)
                + Long.numberOfTrailingZeros(word);
    }

    /// Находит предыдущее вхождение значения.
    /// @param start Начальный включительный индекс.
    /// @param value Искомое значение.
    /// @return Линейный индекс или -1.
    private int previousBitUnchecked(int start, boolean value)
    {
        if (start < 0)
        {
            return -1;
        }

        var wordIndex = start >>> 6;
        var inversion = value ? 0L : -1L;

        var word = (_cells[wordIndex] ^ inversion)
                & lowMask((start & 63) + 1);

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

            word = _cells[wordIndex] ^ inversion;
        }
    }

    /// Собирает индексы ячеек с заданным значением.
    /// @param value Искомое значение.
    /// @return Массив индексов.
    private int[] collectIndices(boolean value)
    {
        var result = new int[count(value)];
        var target = 0;
        var inversion = value ? 0L : -1L;
        var last = _cells.length - 1;

        for (var i = 0; i < _cells.length; i++)
        {
            var word = _cells[i] ^ inversion;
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

    /// Проверяет наличие значения внутри области.
    /// @param x Начальная координата X.
    /// @param y Начальная координата Y.
    /// @param z Начальная координата Z.
    /// @param width Ширина области.
    /// @param height Высота области.
    /// @param depth Глубина области.
    /// @param value Искомое значение.
    /// @return true, если значение найдено.
    private boolean containsRegionValue(
            int x, int y, int z,
            int width, int height, int depth,
            boolean value)
    {
        var layer = layerSize();
        var offset = indexUnchecked(x, y, z);

        if (width == _width && depth == _depth)
        {
            return nextBitUnchecked(
                    offset,
                    offset + layer * height,
                    value
            ) >= 0;
        }

        if (width == _width)
        {
            var count = width * depth;

            for (var dy = 0; dy < height; dy++)
            {
                var start = offset + dy * layer;

                if (nextBitUnchecked(start, start + count, value) >= 0)
                {
                    return true;
                }
            }

            return false;
        }

        for (var dy = 0; dy < height; dy++)
        {
            var layerOffset = offset + dy * layer;

            for (var dz = 0; dz < depth; dz++)
            {
                var start = layerOffset + dz * _width;

                if (nextBitUnchecked(start, start + width, value) >= 0)
                {
                    return true;
                }
            }
        }

        return false;
    }

    /// Копирует область без проверки границ.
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
    private void copyRegionUnchecked(
            Matrix3DBit source,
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

        var sourceLayer = source.layerSize();
        var targetLayer = layerSize();

        var fullWidth = width == _width
                && width == source._width;

        if (fullWidth
                && depth == _depth
                && depth == source._depth)
        {
            copyRangeUnchecked(
                    source,
                    sourceOffset,
                    targetOffset,
                    targetLayer * height
            );

            return;
        }

        var reverse = source == this && targetOffset > sourceOffset;
        var firstY = reverse ? height - 1 : 0;
        var endY = reverse ? -1 : height;
        var step = reverse ? -1 : 1;

        if (fullWidth)
        {
            var count = width * depth;

            for (var y = firstY; y != endY; y += step)
            {
                copyRangeUnchecked(
                        source,
                        sourceOffset + y * sourceLayer,
                        targetOffset + y * targetLayer,
                        count
                );
            }

            return;
        }

        var firstZ = reverse ? depth - 1 : 0;
        var endZ = reverse ? -1 : depth;

        for (var y = firstY; y != endY; y += step)
        {
            var sourceBase = sourceOffset + y * sourceLayer;
            var targetBase = targetOffset + y * targetLayer;

            for (var z = firstZ; z != endZ; z += step)
            {
                copyRangeUnchecked(
                        source,
                        sourceBase + z * source._width,
                        targetBase + z * _width,
                        width
                );
            }
        }
    }

    /// Копирует последовательный диапазон без проверки границ.
    /// Выровненные блоки копируются через System.arraycopy.
    /// @param source Исходная матрица.
    /// @param sourceIndex Начальный индекс источника.
    /// @param targetIndex Начальный индекс назначения.
    /// @param count Количество копируемых битов.
    private void copyRangeUnchecked(
            Matrix3DBit source,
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

                writeBitsUnchecked(
                        targetIndex + remaining,
                        bits,
                        source.readBitsUnchecked(
                                sourceIndex + remaining,
                                bits
                        )
                );
            }

            return;
        }

        for (var offset = 0; offset < count;)
        {
            var bits = Math.min(64, count - offset);

            writeBitsUnchecked(
                    targetIndex + offset,
                    bits,
                    source.readBitsUnchecked(
                            sourceIndex + offset,
                            bits
                    )
            );

            offset += bits;
        }
    }

    /// Обменивает два неперекрывающихся диапазона.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество обмениваемых битов.
    private void swapRangesUnchecked(
            int first,
            int second,
            int count)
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

        for (var offset = 0; offset < count;)
        {
            var bits = Math.min(64, count - offset);
            var firstIndex = first + offset;
            var secondIndex = second + offset;
            var firstValue = readBitsUnchecked(firstIndex, bits);
            var secondValue = readBitsUnchecked(secondIndex, bits);

            writeBitsUnchecked(firstIndex, bits, secondValue);
            writeBitsUnchecked(secondIndex, bits, firstValue);

            offset += bits;
        }
    }

    /// Обменивает диапазоны с инверсией порядка битов.
    /// Диапазоны не должны перекрываться.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество обмениваемых битов.
    private void swapReversedRangesUnchecked(
            int first,
            int second,
            int count)
    {
        for (var offset = 0; offset < count;)
        {
            var bits = Math.min(64, count - offset);
            var firstIndex = first + offset;
            var secondIndex = second + count - offset - bits;
            var firstValue = readBitsUnchecked(firstIndex, bits);
            var secondValue = readBitsUnchecked(secondIndex, bits);

            writeBitsUnchecked(
                    firstIndex,
                    bits,
                    reverseBits(secondValue, bits)
            );

            writeBitsUnchecked(
                    secondIndex,
                    bits,
                    reverseBits(firstValue, bits)
            );

            offset += bits;
        }
    }

    /// Инвертирует порядок битов диапазона.
    /// @param start Начальный индекс.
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
            writeBitsUnchecked(
                    left,
                    remaining,
                    reverseBits(
                            readBitsUnchecked(left, remaining),
                            remaining
                    )
            );
        }
    }

    /// Сравнивает два последовательных диапазона битов.
    /// @param first Начальный индекс первого диапазона.
    /// @param second Начальный индекс второго диапазона.
    /// @param count Количество сравниваемых битов.
    /// @return true, если диапазоны совпадают.
    private boolean rangesEqualUnchecked(
            int first,
            int second,
            int count)
    {
        if (first == second)
        {
            return true;
        }

        for (var offset = 0; offset < count;)
        {
            var bits = Math.min(64, count - offset);

            if (readBitsUnchecked(first + offset, bits)
                    != readBitsUnchecked(second + offset, bits))
            {
                return false;
            }

            offset += bits;
        }

        return true;
    }

    /// Проверяет симметрию последовательного диапазона.
    /// @param start Начальный индекс.
    /// @param count Количество битов.
    /// @return true, если противоположные биты совпадают.
    private boolean isRangeSymmetric(int start, int count)
    {
        var half = count >>> 1;

        for (var offset = 0; offset < half;)
        {
            var bits = Math.min(64, half - offset);

            var first = readBitsUnchecked(
                    start + offset,
                    bits
            );

            var second = readBitsUnchecked(
                    start + count - offset - bits,
                    bits
            );

            if (first != reverseBits(second, bits))
            {
                return false;
            }

            offset += bits;
        }

        return true;
    }

    /// Упаковывает до 64 логических значений.
    /// @param source Исходный массив.
    /// @param offset Начальный индекс.
    /// @param count Количество значений.
    /// @return Упакованные биты.
    private static long packBooleans(
            boolean[] source,
            int offset,
            int count)
    {
        var result = 0L;

        for (var i = 0; i < count; i++)
        {
            if (source[offset + i])
            {
                result |= 1L << i;
            }
        }

        return result;
    }

    /// Устанавливает или обнуляет выбранные биты.
    /// @param word Индекс элемента long.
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

    /// Создаёт маску из младших единичных битов.
    /// @param count Количество битов от 0 до 64.
    /// @return Битовая маска.
    private static long lowMask(int count)
    {
        return count == 0 ? 0L : -1L >>> (64 - count);
    }

    /// Инвертирует порядок младших битов значения.
    /// @param value Исходное упакованное значение.
    /// @param count Количество битов от 1 до 64.
    /// @return Значение с обратным порядком битов.
    private static long reverseBits(long value, int count)
    {
        return Long.reverse(value) >>> (64 - count);
    }

    /// Возвращает маску используемых битов последнего элемента.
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
            return sourceSize >>> 1;
        }

        var denominator = targetSize - 1L;
        var numerator = (long)index * (sourceSize - 1L);

        return (int)(
                (numerator + denominator / 2) / denominator
        );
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
    /// @param depth Глубина матрицы.
    /// @return Количество ячеек.
    /// @throws IllegalArgumentException Если размеры неположительные.
    /// @throws ArithmeticException Если произведение превышает диапазон int.
    private static int calculateLength(
            int width,
            int height,
            int depth)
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
    /// @param x Координата X.
    /// @param y Координата Y.
    /// @param z Координата Z.
    private void checkBounds(int x, int y, int z)
    {
        if (!contains(x, y, z))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }
    }

    /// Проверяет допустимость линейного индекса.
    /// @param index Линейный индекс.
    private void checkIndex(int index)
    {
        if (!contains(index))
        {
            throw new IndexOutOfBoundsException("Invalid index");
        }
    }

    /// Проверяет допустимость координаты X.
    /// @param x Координата X.
    private void checkX(int x)
    {
        if (x < 0 || x >= _width)
        {
            throw new IndexOutOfBoundsException("Invalid X coordinate");
        }
    }

    /// Проверяет допустимость координаты Y.
    /// @param y Координата Y.
    private void checkY(int y)
    {
        if (y < 0 || (long)y * layerSize() >= _length)
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
        }
    }

    /// Проверяет допустимость координаты Z.
    /// @param z Координата Z.
    private void checkZ(int z)
    {
        if (z < 0 || z >= _depth)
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
    private void checkSize(Matrix3DBit other)
    {
        if (!sameSize(other))
        {
            throw new IllegalArgumentException("Matrix size mismatch");
        }
    }

    /// Проверяет размеры двумерной плоскости.
    /// @param source Проверяемая матрица.
    /// @param width Ожидаемая ширина.
    /// @param height Ожидаемая высота.
    private static void checkPlaneSize(
            Matrix2DBit source,
            int width,
            int height)
    {
        if (source.width() != width || source.height() != height)
        {
            throw new IllegalArgumentException("Plane size mismatch");
        }
    }

    /// Проверяет совпадение размеров двух осей.
    /// @param first Размер первой оси.
    /// @param second Размер второй оси.
    private static void checkEqualAxes(int first, int second)
    {
        if (first != second)
        {
            throw new IllegalStateException("Axis size mismatch");
        }
    }

    /// Проверяет длину линии.
    /// @param actual Фактическая длина.
    /// @param expected Ожидаемая длина.
    private static void checkLineLength(int actual, int expected)
    {
        if (actual != expected)
        {
            throw new IllegalArgumentException("Invalid line length");
        }
    }

    /// Проверяет возможность упаковки линии в один long.
    /// @param count Количество битов.
    private static void checkMaskLength(int count)
    {
        if (count > 64)
        {
            throw new IllegalStateException("Line exceeds 64 bits");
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
    /// @param start Начальный индекс.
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

    /// Проверяет начальный индекс прямого поиска.
    /// @param start Начальный индекс поиска.
    private void checkSearchStart(int start)
    {
        if (start < 0 || start > _length)
        {
            throw new IndexOutOfBoundsException("Invalid search index");
        }
    }

    /// Проверяет начальный индекс обратного поиска.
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
                || other instanceof Matrix3DBit matrix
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

        result = 31 * result + _length;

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

        builder.append("Matrix3DBit[")
                .append(_width)
                .append('x')
                .append(height)
                .append('x')
                .append(_depth)
                .append(']');

        for (var y = 0; y < height; y++)
        {
            builder.append('\n')
                    .append("Y = ")
                    .append(y);

            for (var z = 0; z < _depth; z++)
            {
                builder.append('\n').append('[');

                var offset = indexUnchecked(0, y, z);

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
        }

        return builder.toString();
    }
}
