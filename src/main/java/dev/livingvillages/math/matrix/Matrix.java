package dev.livingvillages.math.matrix;

/// Базовый интерфейс для всех типов матриц.
public interface Matrix
{
    /// Возвращает количество ячеек матрицы.
    /// @return Общее количество ячеек.
    int length();

    /// Проверяет принадлежность индекса матрице.
    /// @param index Линейный индекс ячейки.
    /// @return true, если индекс находится в границах матрицы.
    boolean contains(int index);

    /// Обнуляет все ячейки матрицы.
    void clear();

    /// Проверяет отсутствие ненулевых значений.
    /// @return true, если все ячейки равны нулю.
    boolean isZero();
}