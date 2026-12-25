package dev.livingvillages.math.matrix;

import dev.livingvillages.math.vector.Vector2Int;

/// Базовый интерфейс двумерных матриц.
public interface Matrix2D extends Matrix
{
    // Размеры

    /// Возвращает ширину матрицы.
    /// @return Количество ячеек по оси X.
    int width();

    /// Возвращает высоту матрицы.
    /// @return Количество ячеек по оси Y.
    int height();

    /// Возвращает размеры матрицы.
    /// @return Вектор размеров матрицы.
    Vector2Int size();


    // Индексация

    /// Преобразует координаты в линейный индекс.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Линейный индекс ячейки.
    int index(int x, int y);

    /// Преобразует позицию в линейный индекс.
    /// @param position Позиция ячейки.
    /// @return Линейный индекс ячейки.
    int index(Vector2Int position);

    /// Вычисляет линейный индекс без проверки границ.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return Линейный индекс ячейки.
    int indexUnchecked(int x, int y);

    /// Извлекает координату X из линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси X.
    int x(int index);

    /// Извлекает координату Y из линейного индекса.
    /// @param index Линейный индекс ячейки.
    /// @return Координата по оси Y.
    int y(int index);

    /// Преобразует линейный индекс в позицию.
    /// @param index Линейный индекс ячейки.
    /// @return Вектор координат ячейки.
    Vector2Int position(int index);


    // Проверки

    /// Проверяет принадлежность координат матрице.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если координаты находятся в границах матрицы.
    boolean contains(int x, int y);

    /// Проверяет принадлежность позиции матрице.
    /// @param position Позиция ячейки.
    /// @return true, если позиция находится в границах матрицы.
    boolean contains(Vector2Int position);

    /// Проверяет принадлежность ячейки границе матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится на внешней границе.
    boolean isBorder(int x, int y);

    /// Проверяет принадлежность ячейки углу матрицы.
    /// @param x Координата по оси X.
    /// @param y Координата по оси Y.
    /// @return true, если ячейка находится в углу матрицы.
    boolean isCorner(int x, int y);

    /// Проверяет, является ли матрица квадратной.
    /// @return true, если ширина и высота равны.
    boolean isSquare();
}