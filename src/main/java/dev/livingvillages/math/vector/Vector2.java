package dev.livingvillages.math.vector;

/// Определяет общий контракт двумерных векторов.
/// @param <T> Конкретный тип двумерного вектора.
public interface Vector2<T extends Vector2<T>> extends Vector<T>
{
    // ==================== Rotation ====================

    /// Поворачивает вектор на 90 градусов против часовой стрелки.
    /// @return Новый перпендикулярный вектор.
    T perpendicularLeft();

    /// Поворачивает вектор на 90 градусов по часовой стрелке.
    /// @return Новый перпендикулярный вектор.
    T perpendicularRight();
}
