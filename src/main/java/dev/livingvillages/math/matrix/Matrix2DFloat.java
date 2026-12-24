package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;
import java.util.Arrays;

/// Изменяемая двумерная матрица на основе одномерного массива float.
/// Ячейки располагаются последовательно вдоль осей X и Y.
/// Высота вычисляется по длине массива и ширине матрицы.
/// Поддерживает арифметические, статистические и геометрические
/// операции, нормализацию, интерполяцию и работу с областями.
/// Вычисления выполняются с точностью чисел с плавающей точкой
/// одинарной точности с использованием double при необходимости.
public final class Matrix2DFloat
{
    private final int _width;
    private final float[] _cells;

    /// Создаёт двумерную матрицу с нулевыми значениями.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    public Matrix2DFloat(int width, int height)
    {
        _width = width;
        _cells = new float[calculateLength(width, height)];
    }

    /// Создаёт матрицу с заданным начальным значением.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param value Начальное значение ячеек.
    public Matrix2DFloat(int width, int height, float value)
    {
        this(width, height);

        if (Float.floatToRawIntBits(value) != 0)
        {
            Arrays.fill(_cells, value);
        }
    }

    /// Создаёт матрицу из одномерного массива.
    /// @param width Количество ячеек по оси X.
    /// @param height Количество ячеек по оси Y.
    /// @param cells Исходный массив значений.
    public Matrix2DFloat(int width, int height, float[] cells)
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
    public Matrix2DFloat(Matrix2DFloat other)
    {
        _width = other._width;
        _cells = other._cells.clone();
    }

    /// Создаёт матрицу заданного размера.
    /// @param size Размеры матрицы.
    public Matrix2DFloat(Vector2Int size)
    {
        this(size.x(), size.y());
    }

    /// Создаёт матрицу заданного размера и начального значения.
    /// @param size Размеры матрицы.
    /// @param value Начальное значение ячеек.
    public Matrix2DFloat(Vector2Int size, float value)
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
    public float get(int x, int y)
    {
        return _cells[index(x, y)];
    }

    /// Возвращает значение ячейки.
    /// @param position Координаты ячейки.
    /// @return Значение ячейки.
    public float get(Vector2Int position)
    {
        return get(position.x(), position.y());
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
    /// @return Значение ячейки.
    public float getUnchecked(int x, int y)
    {
        return _cells[indexUnchecked(x, y)];
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public float getOrDefault(int x, int y, float defaultValue)
    {
        return contains(x, y)
                ? getUnchecked(x, y)
                : defaultValue;
    }

    /// Возвращает значение ячейки или значение по умолчанию.
    /// @param position Координаты ячейки.
    /// @param defaultValue Значение за пределами матрицы.
    /// @return Значение ячейки или defaultValue.
    public float getOrDefault(Vector2Int position, float defaultValue)
    {
        return getOrDefault(position.x(), position.y(), defaultValue);
    }

    /// Устанавливает значение ячейки.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    public void set(int x, int y, float value)
    {
        _cells[index(x, y)] = value;
    }

    /// Устанавливает значение ячейки.
    /// @param position Координаты ячейки.
    /// @param value Новое значение ячейки.
    public void set(Vector2Int position, float value)
    {
        set(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    public void setUnchecked(int x, int y, float value)
    {
        _cells[indexUnchecked(x, y)] = value;
    }

    /// Устанавливает значение при допустимых координатах.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @param value Новое значение ячейки.
    /// @return true, если значение установлено.
    public boolean trySet(int x, int y, float value)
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
    public boolean trySet(Vector2Int position, float value)
    {
        return trySet(position.x(), position.y(), value);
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
    /// @param value Новое значение ячейки.
    /// @return Предыдущее значение ячейки.
    public float getAndSet(int x, int y, float value)
    {
        return getAndSet(index(x, y), value);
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
    /// @param value Прибавляемое значение.
    public void addAt(int x, int y, float value)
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
    public void fill(float value)
    {
        Arrays.fill(_cells, value);
    }

    /// Обнуляет все ячейки матрицы.
    public void clear()
    {
        Arrays.fill(_cells, 0.0f);
    }

    /// Обнуляет одну ячейку.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    public void clear(int x, int y)
    {
        _cells[index(x, y)] = 0.0f;
    }

    /// Заполняет строку заданным значением.
    /// @param y Индекс строки.
    /// @param value Значение заполнения.
    public void fillRow(int y, float value)
    {
        checkY(y);

        var offset = y * _width;

        Arrays.fill(_cells, offset, offset + _width, value);
    }

    /// Заполняет столбец заданным значением.
    /// @param x Индекс столбца.
    /// @param value Значение заполнения.
    public void fillColumn(int x, float value)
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
            float value)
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
        fillRegion(x, y, width, height, 0.0f);
    }

    /// Заполняет внешнюю границу матрицы.
    /// @param value Значение заполнения.
    public void fillBorder(float value)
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
    public void fillDiagonal(float value)
    {
        var count = Math.min(_width, height());

        for (var i = 0; i < count; i++)
        {
            _cells[i * _width + i] = value;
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

    /// Возвращает копию строки.
    /// @param y Индекс строки.
    /// @return Массив значений строки.
    public float[] getRow(int y)
    {
        checkY(y);

        var offset = y * _width;

        return Arrays.copyOfRange(_cells, offset, offset + _width);
    }

    /// Возвращает копию столбца.
    /// @param x Индекс столбца.
    /// @return Массив значений столбца.
    public float[] getColumn(int x)
    {
        checkX(x);

        var height = height();
        var result = new float[height];

        for (var y = 0; y < height; y++)
        {
            result[y] = _cells[y * _width + x];
        }

        return result;
    }

    /// Заменяет значения строки.
    /// @param y Индекс строки.
    /// @param values Новые значения строки.
    public void setRow(int y, float[] values)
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
    public void setColumn(int x, float[] values)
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
    public void copyRow(int y, float[] destination, int offset)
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
    public void copyColumn(int x, float[] destination, int offset)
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
    public void add(Matrix2DFloat other)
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
    public void subtract(float value)
    {
        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= value;
        }
    }

    /// Покомпонентно вычитает матрицу.
    /// @param other Вычитаемая матрица.
    public void subtract(Matrix2DFloat other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] -= cells[i];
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
    public void multiplyElements(Matrix2DFloat other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] *= cells[i];
        }
    }

    /// Выполняет математическое умножение матриц.
    /// Промежуточные суммы вычисляются в double.
    /// Использует последовательный доступ к строкам правой матрицы.
    /// @param other Правая матрица.
    /// @return Новая матрица произведения.
    public Matrix2DFloat multiply(Matrix2DFloat other)
    {
        if (_width != other.height())
        {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }

        var height = height();
        var targetWidth = other._width;
        var result = new Matrix2DFloat(targetWidth, height);

        var right = other._cells;
        var target = result._cells;
        var accumulator = new double[targetWidth];

        for (var y = 0; y < height; y++)
        {
            Arrays.fill(accumulator, 0.0);

            var sourceOffset = y * _width;
            var targetOffset = y * targetWidth;

            for (var k = 0; k < _width; k++)
            {
                var value = (double)_cells[sourceOffset + k];
                var rightOffset = k * targetWidth;

                for (var x = 0; x < targetWidth; x++)
                {
                    accumulator[x] += value * right[rightOffset + x];
                }
            }

            for (var x = 0; x < targetWidth; x++)
            {
                target[targetOffset + x] = (float)accumulator[x];
            }
        }

        return result;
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
    public void divideElements(Matrix2DFloat other)
    {
        checkSize(other);

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] /= cells[i];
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

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = Math.max(min, Math.min(max, _cells[i]));
        }
    }

    /// Ограничивает значения диапазоном от 0 до 1.
    public void saturate()
    {
        clamp(0.0f, 1.0f);
    }

    /// Покомпонентно выбирает минимальные значения.
    /// @param other Сравниваемая матрица.
    public void min(Matrix2DFloat other)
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
    public void max(Matrix2DFloat other)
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

    /// Выполняет линейную интерполяцию между матрицами.
    /// Поддерживает экстраполяцию.
    /// @param other Целевая матрица.
    /// @param t Коэффициент интерполяции.
    public void lerp(Matrix2DFloat other, float t)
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

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            _cells[i] = lerpValue(_cells[i], cells[i], t);
        }
    }

    /// Создаёт результат линейной интерполяции двух матриц.
    /// @param first Начальная матрица.
    /// @param second Конечная матрица.
    /// @param t Коэффициент интерполяции.
    /// @return Новая матрица.
    public static Matrix2DFloat lerp(
            Matrix2DFloat first,
            Matrix2DFloat second,
            float t)
    {
        var result = first.copy();

        result.lerp(second, t);

        return result;
    }

    /// Выполняет билинейную интерполяцию соседних ячеек.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Интерполированное значение.
    /// @throws IndexOutOfBoundsException Если координаты вне матрицы.
    public float sampleBilinear(float x, float y)
    {
        var height = height();

        if (!(x >= 0.0 && x <= _width - 1.0
                && y >= 0.0 && y <= height - 1.0))
        {
            throw new IndexOutOfBoundsException("Invalid coordinates");
        }

        var x0 = (int)x;
        var y0 = (int)y;
        var x1 = Math.min(x0 + 1, _width - 1);
        var y1 = Math.min(y0 + 1, height - 1);

        var tx = x - x0;
        var ty = y - y0;

        var offset0 = y0 * _width;
        var offset1 = y1 * _width;

        var top = lerpValue(
                _cells[offset0 + x0],
                _cells[offset0 + x1],
                tx
        );

        var bottom = lerpValue(
                _cells[offset1 + x0],
                _cells[offset1 + x1],
                tx
        );

        return lerpValue(top, bottom, ty);
    }

    /// Выполняет билинейную интерполяцию с ограничением координат.
    /// @param x Вещественная координата X.
    /// @param y Вещественная координата Y.
    /// @return Интерполированное значение.
    public float sampleBilinearClamped(float x, float y)
    {
        return sampleBilinear(
                (float)Math.max(0.0, Math.min(_width - 1.0, x)),
                (float)Math.max(0.0, Math.min(height() - 1.0, y))
        );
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

    /// Нормализует матрицу по норме Фробениуса.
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

    /// Вычисляет квадрат нормы Фробениуса.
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

    /// Вычисляет норму Фробениуса.
    /// @return Квадратный корень из суммы квадратов ячеек.
    public double norm()
    {
        return Math.sqrt(normSquared());
    }

    /// Вычисляет скалярное произведение матриц.
    /// @param other Матрица множителей.
    /// @return Сумма произведений соответствующих ячеек.
    public double dot(Matrix2DFloat other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            result += (double)_cells[i] * cells[i];
        }

        return result;
    }

    /// Вычисляет квадрат евклидова расстояния между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Сумма квадратов разностей ячеек.
    public double distanceSquared(Matrix2DFloat other)
    {
        checkSize(other);

        var cells = other._cells;
        var result = 0.0;

        for (var i = 0; i < _cells.length; i++)
        {
            var difference = (double)_cells[i] - cells[i];

            result += difference * difference;
        }

        return result;
    }

    /// Вычисляет евклидово расстояние между матрицами.
    /// @param other Сравниваемая матрица.
    /// @return Расстояние между матрицами.
    public double distance(Matrix2DFloat other)
    {
        return Math.sqrt(distanceSquared(other));
    }

    /// Вычисляет сумму значений главной диагонали.
    /// @return Сумма диагональных элементов.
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

    /// Вычисляет определитель квадратной матрицы.
    /// Использует исключение Гаусса с частичным выбором главного элемента.
    /// Исходная матрица не изменяется.
    /// @return Определитель матрицы или NaN при неконечных значениях.
    public double determinant()
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        if (!isFinite())
        {
            return Double.NaN;
        }

        var size = _width;

        if (size == 1)
        {
            return _cells[0];
        }

        if (size == 2)
        {
            return (double)_cells[0] * _cells[3]
                    - (double)_cells[1] * _cells[2];
        }

        var cells = toDoubleArray();
        var sign = 1.0;
        var result = 1.0;

        for (var k = 0; k < size; k++)
        {
            var pivot = findPivot(cells, size, k);
            var pivotIndex = pivot * size + k;

            if (cells[pivotIndex] == 0.0)
            {
                return 0.0;
            }

            if (pivot != k)
            {
                swapDoubleRows(cells, size, pivot, k);

                sign = -sign;
            }

            var offset = k * size;
            var diagonal = cells[offset + k];

            result *= diagonal;

            for (var y = k + 1; y < size; y++)
            {
                var rowOffset = y * size;
                var factor = cells[rowOffset + k] / diagonal;

                cells[rowOffset + k] = 0.0;

                for (var x = k + 1; x < size; x++)
                {
                    cells[rowOffset + x] = Math.fma(
                            -factor,
                            cells[offset + x],
                            cells[rowOffset + x]
                    );
                }
            }
        }

        return result * sign;
    }

    /// Вычисляет обратную матрицу.
    /// Использует метод Гаусса — Жордана с частичным выбором главного элемента.
    /// Исходная матрица не изменяется.
    /// @return Новая обратная матрица.
    /// @throws ArithmeticException Если матрица вырожденная.
    public Matrix2DFloat inverse()
    {
        return inverse(0.0);
    }

    /// Вычисляет обратную матрицу с заданным порогом вырожденности.
    /// @param epsilon Абсолютный порог главного элемента.
    /// @return Новая обратная матрица.
    public Matrix2DFloat inverse(double epsilon)
    {
        if (!isSquare())
        {
            throw new IllegalStateException("Matrix must be square");
        }

        if (!isFinite())
        {
            throw new IllegalStateException("Matrix contains non-finite values");
        }

        if (!Double.isFinite(epsilon) || epsilon < 0.0)
        {
            throw new IllegalArgumentException("Invalid epsilon");
        }

        var size = _width;
        var cells = toDoubleArray();
        var inverse = new double[_cells.length];

        for (var i = 0; i < size; i++)
        {
            inverse[i * size + i] = 1.0;
        }

        for (var k = 0; k < size; k++)
        {
            var pivot = findPivot(cells, size, k);
            var pivotIndex = pivot * size + k;

            if (Math.abs(cells[pivotIndex]) <= epsilon)
            {
                throw new ArithmeticException("Singular matrix");
            }

            if (pivot != k)
            {
                swapDoubleRows(cells, size, pivot, k);
                swapDoubleRows(inverse, size, pivot, k);
            }

            var offset = k * size;
            var diagonal = cells[offset + k];

            for (var x = k + 1; x < size; x++)
            {
                cells[offset + x] /= diagonal;
            }

            for (var x = 0; x < size; x++)
            {
                inverse[offset + x] /= diagonal;
            }

            cells[offset + k] = 1.0;

            for (var y = 0; y < size; y++)
            {
                if (y == k)
                {
                    continue;
                }

                var rowOffset = y * size;
                var factor = cells[rowOffset + k];

                if (factor == 0.0)
                {
                    continue;
                }

                cells[rowOffset + k] = 0.0;

                for (var x = k + 1; x < size; x++)
                {
                    cells[rowOffset + x] = Math.fma(
                            -factor,
                            cells[offset + x],
                            cells[rowOffset + x]
                    );
                }

                for (var x = 0; x < size; x++)
                {
                    inverse[rowOffset + x] = Math.fma(
                            -factor,
                            inverse[offset + x],
                            inverse[rowOffset + x]
                    );
                }
            }
        }

        var result = new Matrix2DFloat(size, size);

        for (var i = 0; i < inverse.length; i++)
        {
            result._cells[i] = (float)inverse[i];
        }

        return result;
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
    /// Максимальное значение включается в последний интервал.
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
    public Vector2Int find(float value)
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
    public Matrix2DFloat transpose()
    {
        var height = height();
        var result = new Matrix2DFloat(height, _width);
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
    public Matrix2DFloat rotate90()
    {
        var height = height();
        var result = new Matrix2DFloat(height, _width);
        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;
            var targetX = height - 1 - y;

            for (var x = 0; x < _width; x++)
            {
                target[x * height + targetX] =
                        _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Поворачивает матрицу на 180 градусов без выделения массива.
    public void rotate180()
    {
        reverseRange(0, _cells.length);
    }

    /// Создаёт матрицу, повёрнутую на -90 градусов.
    /// Использует декартову систему координат.
    /// @return Повёрнутая матрица.
    public Matrix2DFloat rotate270()
    {
        var height = height();
        var result = new Matrix2DFloat(height, _width);
        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var sourceOffset = y * _width;

            for (var x = 0; x < _width; x++)
            {
                target[(_width - 1 - x) * height + y] =
                        _cells[sourceOffset + x];
            }
        }

        return result;
    }

    /// Поворачивает квадратную матрицу на +90 градусов.
    /// Не выделяет дополнительный массив.
    public void rotate90InPlace()
    {
        transposeInPlace();
        flipX();
    }

    /// Поворачивает квадратную матрицу на -90 градусов.
    /// Не выделяет дополнительный массив.
    public void rotate270InPlace()
    {
        transposeInPlace();
        flipY();
    }

    /// Создаёт независимую копию матрицы.
    /// @return Копия матрицы.
    public Matrix2DFloat copy()
    {
        return new Matrix2DFloat(this);
    }

    /// Копирует содержимое другой матрицы.
    /// @param other Исходная матрица того же размера.
    public void copyFrom(Matrix2DFloat other)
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
    public Matrix2DFloat subMatrix(
            int x, int y,
            int width, int height)
    {
        checkRegion(x, y, width, height);

        var result = new Matrix2DFloat(width, height);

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
    public void paste(Matrix2DFloat source, int x, int y)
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
            Matrix2DFloat source,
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
            Matrix2DFloat source,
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
    public Matrix2DFloat resize(int width, int height)
    {
        return resize(width, height, 0.0f);
    }

    /// Создаёт матрицу нового размера с заданным заполнением.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @param defaultValue Значение новых ячеек.
    /// @return Матрица нового размера.
    public Matrix2DFloat resize(
            int width,
            int height,
            float defaultValue)
    {
        var result = new Matrix2DFloat(width, height, defaultValue);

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
    public Matrix2DFloat resample(int width, int height)
    {
        var result = new Matrix2DFloat(width, height);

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

        var target = result._cells;

        for (var y = 0; y < height; y++)
        {
            var sourceY = Math.min(
                    sourceHeight - 1.0,
                    y * scaleY + offsetY
            );

            var y0 = (int)sourceY;
            var y1 = Math.min(y0 + 1, sourceHeight - 1);
            var ty = sourceY - y0;

            var row0 = y0 * _width;
            var row1 = y1 * _width;
            var targetOffset = y * width;

            for (var x = 0; x < width; x++)
            {
                var sourceX = Math.min(
                        _width - 1.0,
                        x * scaleX + offsetX
                );

                var x0 = (int)sourceX;
                var x1 = Math.min(x0 + 1, _width - 1);
                var tx = sourceX - x0;

                var top = lerpValue(
                        _cells[row0 + x0],
                        _cells[row0 + x1],
                        tx
                );

                var bottom = lerpValue(
                        _cells[row1 + x0],
                        _cells[row1 + x1],
                        tx
                );

                target[targetOffset + x] = lerpValue(top, bottom, ty);
            }
        }

        return result;
    }

    /// Создаёт матрицу другой формы с тем же количеством ячеек.
    /// Сохраняет линейный порядок значений.
    /// @param width Новая ширина.
    /// @param height Новая высота.
    /// @return Независимая матрица новой формы.
    public Matrix2DFloat reshape(int width, int height)
    {
        return new Matrix2DFloat(width, height, _cells);
    }

    /// Создаёт единичную квадратную матрицу.
    /// @param size Количество строк и столбцов.
    /// @return Матрица с единицами на главной диагонали.
    public static Matrix2DFloat identity(int size)
    {
        var result = new Matrix2DFloat(size, size);

        result.fillDiagonal(1.0f);

        return result;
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

    /// Создаёт матрицу из Matrix2DByte.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами float.
    public static Matrix2DFloat fromMatrix2DByte(Matrix2DByte source)
    {
        var result = new Matrix2DFloat(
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
    public static Matrix2DFloat fromMatrix2DByteUnsigned(
            Matrix2DByte source)
    {
        var result = new Matrix2DFloat(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.getUnsigned(i);
        }

        return result;
    }

    /// Создаёт матрицу из Matrix2DShort.
    /// Сохраняет знаковые значения исходных ячеек.
    /// @param source Исходная матрица.
    /// @return Новая матрица с компонентами float.
    public static Matrix2DFloat fromMatrix2DShort(Matrix2DShort source)
    {
        var result = new Matrix2DFloat(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.get(i);
        }

        return result;
    }

    /// Создаёт матрицу из беззнаковых значений Matrix2DShort.
    /// @param source Исходная матрица.
    /// @return Новая матрица со значениями от 0 до 65535.
    public static Matrix2DFloat fromMatrix2DShortUnsigned(
            Matrix2DShort source)
    {
        var result = new Matrix2DFloat(
                source.width(),
                source.height()
        );

        for (var i = 0; i < result._cells.length; i++)
        {
            result._cells[i] = source.getUnsigned(i);
        }

        return result;
    }

    /// Возвращает независимую копию массива ячеек.
    /// @return Одномерный массив в порядке X, Y.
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

    /// Создаёт двумерный массив в формате [y][x].
    /// @return Независимый двумерный массив.
    public float[][] toArray2D()
    {
        var height = height();
        var result = new float[height][_width];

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
    public static Matrix2DFloat fromArray(float[][] values)
    {
        if (values.length == 0 || values[0].length == 0)
        {
            throw new IllegalArgumentException("Empty array");
        }

        var height = values.length;
        var width = values[0].length;
        var result = new Matrix2DFloat(width, height);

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
    public boolean sameSize(Matrix2DFloat other)
    {
        return _width == other._width
                && _cells.length == other._cells.length;
    }

    /// Проверяет равенство всех ячеек нулю.
    /// Положительный и отрицательный нули считаются равными.
    /// @return true, если матрица нулевая.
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

    /// Проверяет, является ли матрица диагональной.
    /// @return true, если матрица квадратная и вне диагонали только нули.
    public boolean isDiagonal()
    {
        return isDiagonal(0.0f);
    }

    /// Проверяет диагональность с заданной погрешностью.
    /// @param epsilon Допустимое отклонение от нуля.
    /// @return true, если внедиагональные значения близки к нулю.
    public boolean isDiagonal(float epsilon)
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

    /// Проверяет, является ли матрица единичной.
    /// @return true, если на диагонали единицы, а остальные ячейки нулевые.
    public boolean isIdentity()
    {
        return isIdentity(0.0f);
    }

    /// Проверяет принадлежность к единичной матрице с погрешностью.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если матрица близка к единичной.
    public boolean isIdentity(float epsilon)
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

                if (!(Math.abs(_cells[offset + x] - expected) <= epsilon))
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
        return isSymmetric(0.0f);
    }

    /// Проверяет симметричность с заданной погрешностью.
    /// @param epsilon Допустимая абсолютная погрешность.
    /// @return true, если симметричные значения совпадают.
    public boolean isSymmetric(float epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            if (Float.isNaN(_cells[offset + y]))
            {
                return false;
            }

            for (var x = y + 1; x < _width; x++)
            {
                if (!approximatelyEqual(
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

    /// Проверяет, является ли матрица верхнетреугольной.
    /// @param epsilon Допустимое отклонение от нуля.
    /// @return true, если значения ниже диагонали близки к нулю.
    public boolean isUpperTriangular(float epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 1; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = 0; x < y; x++)
            {
                if (!(Math.abs(_cells[offset + x]) <= epsilon))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /// Проверяет, является ли матрица нижнетреугольной.
    /// @param epsilon Допустимое отклонение от нуля.
    /// @return true, если значения выше диагонали близки к нулю.
    public boolean isLowerTriangular(float epsilon)
    {
        checkEpsilon(epsilon);

        if (!isSquare())
        {
            return false;
        }

        for (var y = 0; y < _width; y++)
        {
            var offset = y * _width;

            for (var x = y + 1; x < _width; x++)
            {
                if (!(Math.abs(_cells[offset + x]) <= epsilon))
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
            Matrix2DFloat other,
            float epsilon)
    {
        checkEpsilon(epsilon);

        if (!sameSize(other))
        {
            return false;
        }

        var cells = other._cells;

        for (var i = 0; i < _cells.length; i++)
        {
            if (!approximatelyEqual(_cells[i], cells[i], epsilon))
            {
                return false;
            }
        }

        return true;
    }

    /// Выполняет линейную интерполяцию двух значений.
    /// Использует double для предотвращения переполнения разности float.
    /// @param first Начальное значение.
    /// @param second Конечное значение.
    /// @param t Коэффициент интерполяции.
    /// @return Интерполированное значение.
    private static float lerpValue(float first, float second, double t)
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

        if (!Float.isFinite(first) || !Float.isFinite(second))
        {
            return (float)((1.0 - t) * first + t * second);
        }

        return (float)Math.fma(
                (double)second - first,
                t,
                first
        );
    }

    /// Сравнивает два значения с абсолютной погрешностью.
    /// @param first Первое значение.
    /// @param second Второе значение.
    /// @param epsilon Допустимая погрешность.
    /// @return true, если значения совпадают.
    private static boolean approximatelyEqual(
            float first,
            float second,
            float epsilon)
    {
        return first == second
                || Math.abs((double)first - second) <= epsilon;
    }

    /// Находит строку с максимальным модулем главного элемента.
    /// @param cells Массив квадратной матрицы.
    /// @param size Размер матрицы.
    /// @param column Индекс обрабатываемого столбца.
    /// @return Индекс строки главного элемента.
    private static int findPivot(
            double[] cells,
            int size,
            int column)
    {
        var pivot = column;
        var max = Math.abs(cells[column * size + column]);

        for (var y = column + 1; y < size; y++)
        {
            var value = Math.abs(cells[y * size + column]);

            if (value > max)
            {
                max = value;
                pivot = y;
            }
        }

        return pivot;
    }

    /// Обменивает две строки квадратной матрицы double.
    /// @param cells Массив значений.
    /// @param size Размер матрицы.
    /// @param first Индекс первой строки.
    /// @param second Индекс второй строки.
    private static void swapDoubleRows(
            double[] cells,
            int size,
            int first,
            int second)
    {
        var firstOffset = first * size;
        var secondOffset = second * size;

        for (var x = 0; x < size; x++)
        {
            var value = cells[firstOffset + x];

            cells[firstOffset + x] = cells[secondOffset + x];
            cells[secondOffset + x] = value;
        }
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
        if (y < 0 || (long)y * _width >= _cells.length)
        {
            throw new IndexOutOfBoundsException("Invalid Y coordinate");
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
    private void checkSize(Matrix2DFloat other)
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
                || other instanceof Matrix2DFloat matrix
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

        builder.append("Matrix2DFloat[")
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
