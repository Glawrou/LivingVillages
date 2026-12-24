# Math — векторная библиотека

Пакет: `dev.livingvillages.math.vector`

## Интерфейсы

| Интерфейс | Наследование | Собственные методы |
|---|---|---|
| `Vector<T extends Vector<T>>` | — | `add`, `subtract`, `multiply`, `divide`, `negate`, `abs`, `sign`, `min`, `max`, `clamp`, `isZero` |
| `Vector2<T extends Vector2<T>>` | `Vector<T>` | `perpendicularLeft()`, `perpendicularRight()` — поворот на ±90° |
| `Vector3<T extends Vector3<T, P>, P extends Vector2<P>>` | `Vector<T>` | `toXY()`, `toXZ()`, `toYZ()` — проекции, возвращающие `P` |

В `Vector<T>` операции с аргументами принимают `T` (для `clamp` — два `T`); все возвращают `T`, кроме `isZero()` (`boolean`). Скалярные и статические перегрузки не входят в интерфейс.

## Классы

| Тип | 2D | 3D |
|---|---|---|
| `byte` | `Vector2Byte` | `Vector3Byte` |
| `short` | `Vector2Short` | `Vector3Short` |
| `int` | `Vector2Int` | `Vector3Int` |
| `float` | `Vector2Float` | `Vector3Float` |
| `double` | `Vector2Double` | `Vector3Double` |

Все 2D-классы реализуют `Vector2<свой тип>`, все 3D-классы — `Vector3<свой тип, соответствующий 2D-тип>`.

Конструкторы: `V()`, `V(x, y[, z])`; для Byte и Short также с параметрами `int`. Константы: `ZERO`, `ONE`, `UNIT_X`, `UNIT_Y`, `UNIT_Z` (3D).

## Методы

`V` — текущий класс; `S` — тип скалярного параметра (`int` для Byte/Short/Int, иначе `float` или `double`). В столбце «Классы» название типа без цифры означает обе размерности.

| Метод | Классы | Результат | Назначение |
|---|---|---|---|
| `x()` | Все | `byte` (Byte); `short` (Short); `int` (Int); `float` (Float); `double` (Double) | Возвращает компонент X. |
| `y()` | Все | `byte` (Byte); `short` (Short); `int` (Int); `float` (Float); `double` (Double) | Возвращает компонент Y. |
| `add(V other)` / `static add(V v1, V v2)` | Все | `V` | Сложение с текущим вектором. |
| `subtract(V other)` / `static subtract(V v1, V v2)` | Все | `V` | Вычитание с текущим вектором. |
| `static sum(V... vectors)` | Все | `V` | Сумма последовательности; пустая последовательность — ZERO. |
| `static difference(V... vectors)` | Все | `V` | Вычитает последующие векторы из первого; пустая последовательность — ZERO. |
| `multiply(S value)` / `multiply(V other)` | Все | `V` | Умножает компоненты на скаляр или покомпонентно. |
| `divide(S value)` / `divide(V other)` | Все | `V` | Делит компоненты на скаляр или покомпонентно. |
| `floorDivide(S divisor)` | Byte, Short, Int | `V` | Деление с округлением вниз. |
| `remainder(S divisor)` | Byte, Short, Int | `V` | Остаток от деления. |
| `modulo(S divisor)` | Byte, Short, Int | `V` | Неотрицательный остаток при положительном делителе. |
| `negate()` | Все | `V` | Меняет знаки компонентов. |
| `abs()` | Все | `V` | Абсолютные значения компонентов. |
| `sign()` | Все | `V` | Знаки компонентов: −1, 0, 1. |
| `min(V other)` | Все | `V` | Минимумы соответствующих компонентов. |
| `minComponent()` | Byte, Short, Int, Float, 3Double | `byte` (Byte); `short` (Short); `int` (Int); `float` (Float); `double` (3Double) | Минимумы среди компонентов. |
| `max(V other)` | Все | `V` | Максимумы соответствующих компонентов. |
| `maxComponent()` | Byte, Short, Int, Float, 3Double | `byte` (Byte); `short` (Short); `int` (Int); `float` (Float); `double` (3Double) | Максимумы среди компонентов. |
| `clamp(S min, S max)` / `clamp(V min, V max)` | Все | `V` | Ограничивает все компоненты диапазоном. |
| `lengthSquared()` | Все | `int` (Byte); `long` (Short); `double` (Int, Double); `float` (Float) | Квадрат евклидовой длины. |
| `length()` | Все | `double` (Byte, Short, Int, Double); `float` (Float) | Евклидова длина. |
| `normalize()` | Все | `VectorNDouble` (Byte, Short, Int); `V` (Float, Double) | Единичный вектор; для нулевого — ZERO. |
| `distanceSquared(V other)` / `static distanceSquared(V v1, V v2)` | Все | `int` (Byte); `long` (Short); `double` (Int, Double); `float` (Float) | Квадрат евклидова расстояния. |
| `distance(V other)` / `static distance(V v1, V v2)` | Все | `double` (Byte, Short, Int, Double); `float` (Float) | Евклидово расстояние. |
| `manhattanDistance(V other)` / `static manhattanDistance(V v1, V v2)` | Все | `int` (Byte, Short); `long` (Int); `float` (Float); `double` (Double) | Сумма абсолютных разностей. |
| `chebyshevDistance(V other)` / `static chebyshevDistance(V v1, V v2)` | Все | `int` (Byte, Short); `long` (Int); `float` (Float); `double` (Double) | Максимальная абсолютная разность. |
| `octileDistance(V other)` / `static octileDistance(V v1, V v2)` | 2Byte, 2Short, 2Int, 2Float, 2Double | `double` (2Byte, 2Short, 2Int, 2Double); `float` (2Float) | Расстояние по сетке с учётом стоимости диагональных шагов. |
| `dot(V other)` / `static dot(V v1, V v2)` | Все | `int` (Byte); `long` (Short); `double` (Int, Double); `float` (Float) | Скалярное произведение. |
| `cross(V other)` / `static cross(V v1, V v2)` | Все | `int` (2Byte, 2Short); `Vector3Short` (3Byte); `Vector3Int` (3Short); `long` (2Int); `Vector3Double` (3Int); `float` (2Float); `V` (3Float, 3Double); `double` (2Double) | 2D: знаковая площадь; 3D: вектор, перпендикулярный обоим исходным. |
| `project(V other)` | Все | `VectorNDouble` (Byte, Short, Int); `V` (Float, Double) | Ортогональная проекция на другой вектор. |
| `reject(V other)` | Все | `VectorNDouble` (Byte, Short, Int); `V` (Float, Double) | Перпендикулярная составляющая. |
| `reflect(V other)` | Все | `VectorNDouble` (Byte, Short, Int); `V` (Float, Double) | Отражение относительно нормали. |
| `perpendicularLeft()` | 2Byte, 2Short, 2Int, 2Float, 2Double | `V` | Поворот на +90°. |
| `perpendicularRight()` | 2Byte, 2Short, 2Int, 2Float, 2Double | `V` | Поворот на −90°. |
| `rotate(S radians)` | 2Byte, 2Short, 2Int, 2Float, 2Double | `VectorNDouble` (2Byte, 2Short, 2Int); `V` (2Float, 2Double) | Поворот вокруг начала координат. |
| `rotate(V axis, S radians)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `VectorNDouble` (3Byte, 3Short, 3Int); `V` (3Float, 3Double) | Поворот вокруг произвольной оси по формуле Родрига. |
| `angle()` | 2Byte, 2Short, 2Int, 2Float, 2Double | `double` (2Byte, 2Short, 2Int, 2Double); `float` (2Float) | Угол относительно положительной оси X. |
| `angle(V other)` | Все | `double` (Byte, Short, Int, Double); `float` (Float) | Незнаковый угол между векторами; NaN для нулевого вектора. |
| `signedAngle(V other)` | 2Byte, 2Short, 2Int, 2Float, 2Double | `double` (2Byte, 2Short, 2Int, 2Double); `float` (2Float) | Знаковый угол между векторами. |
| `lerp(V other, S t)` / `static lerp(V v1, V v2, S t)` | Все | `VectorNDouble` (Byte, Short, Int); `V` (Float, Double) | Линейная интерполяция или экстраполяция. |
| `toVector2Short()` | 2Byte, 3Short | `Vector2Short` | Преобразование компонентов в short. |
| `toVector2Int()` | 2Byte, 2Short, 3Int, 2Float | `Vector2Int` | Преобразование компонентов в int. |
| `toVector2Float()` | 2Byte, 2Short, 2Int, 3Float | `Vector2Float` | Преобразование компонентов в float. |
| `toVector2Double()` | 2Byte, 2Short, 2Int, 2Float, 3Double | `Vector2Double` | Преобразование компонентов в double. |
| `toVector3Short(short height)` | 2Byte | `Vector3Short` | Добавляет высоту Y; исходные компоненты становятся X и Z. |
| `toVector3Short()` | 3Byte | `Vector3Short` | Преобразование компонентов в short. |
| `toVector3Int(int height)` | 2Byte, 2Short, 2Int | `Vector3Int` | Добавляет высоту Y; исходные компоненты становятся X и Z. |
| `toVector3Int()` | 3Byte, 3Short, 3Float | `Vector3Int` | Преобразование компонентов в int. |
| `pack()` | Byte, Short, 2Int | `short` (2Byte); `int` (3Byte, 2Short); `long` (3Short, 2Int) | Битовая упаковка компонентов без потерь. |
| `static unpack(short packed)` | 2Byte | `V` | Восстановление компонентов из упакованного числа. |
| `static unpack(int packed)` | 3Byte, 2Short | `V` | Восстановление компонентов из упакованного числа. |
| `static unpack(long packed)` | 3Short, 2Int | `V` | Восстановление компонентов из упакованного числа. |
| `isZero()` | Все | `boolean` | Все компоненты равны нулю. |
| `isAxisAligned()` | Byte, Short, Int | `boolean` | Направление вдоль одной оси. |
| `isDiagonal()` | Byte, Short, Int | `boolean` | Направление по диагонали сетки. |
| `isUnitStep()` | Byte, Short, Int | `boolean` | Ненулевой шаг с компонентами от −1 до 1. |
| `static fits(int x, int y)` | 2Byte, 2Short | `boolean` | Проверяет диапазон компонентов. |
| `static fits(int x, int y, int z)` | 3Byte, 3Short | `boolean` | Проверяет диапазон компонентов. |
| `z()` | 3Byte, 3Short, 3Int, 3Float, 3Double | `byte` (3Byte); `short` (3Short); `int` (3Int); `float` (3Float); `double` (3Double) | Возвращает компонент Z. |
| `diagonalDistance(V other)` / `static diagonalDistance(V v1, V v2)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `double` (3Byte, 3Short, 3Int, 3Double); `float` (3Float) | Расстояние по сетке с учётом стоимости диагональных шагов. |
| `static tripleProduct(V v1, V v2, V v3)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `int` (3Byte); `long` (3Short); `double` (3Int, 3Double); `float` (3Float) | Смешанное произведение; знаковый объём параллелепипеда. |
| `projectOnPlane(V other)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `VectorNDouble` (3Byte, 3Short, 3Int); `V` (3Float, 3Double) | Проекция на плоскость через начало координат. |
| `rotateX90()` | 3Byte, 3Short, 3Int | `V` | Поворот на +90° вокруг оси X. |
| `rotateX(S radians)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `VectorNDouble` (3Byte, 3Short, 3Int); `V` (3Float, 3Double) | Поворот вокруг оси X. |
| `rotateY90()` | 3Byte, 3Short, 3Int | `V` | Поворот на +90° вокруг оси Y. |
| `rotateY(S radians)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `VectorNDouble` (3Byte, 3Short, 3Int); `V` (3Float, 3Double) | Поворот вокруг оси Y. |
| `rotateZ90()` | 3Byte, 3Short, 3Int | `V` | Поворот на +90° вокруг оси Z. |
| `rotateZ(S radians)` | 3Byte, 3Short, 3Int, 3Float, 3Double | `VectorNDouble` (3Byte, 3Short, 3Int); `V` (3Float, 3Double) | Поворот вокруг оси Z. |
| `toVector3Float()` | 3Byte, 3Short, 3Int | `Vector3Float` | Преобразование компонентов в float. |
| `toVector3Double()` | 3Byte, 3Short, 3Int, 3Float | `Vector3Double` | Преобразование компонентов в double. |
| `toVector2Byte()` | 3Byte | `Vector2Byte` | Проекция XZ (удаляет Y). |
| `toXY()` | 3Byte, 3Short, 3Int, 3Float, 3Double | `Vector2Byte` (3Byte); `Vector2Short` (3Short); `Vector2Int` (3Int); `Vector2Float` (3Float); `Vector2Double` (3Double) | Проекция на плоскость XY. |
| `toXZ()` | 3Byte, 3Short, 3Int, 3Float, 3Double | `Vector2Byte` (3Byte); `Vector2Short` (3Short); `Vector2Int` (3Int); `Vector2Float` (3Float); `Vector2Double` (3Double) | Проекция на плоскость XZ. |
| `toYZ()` | 3Byte, 3Short, 3Int, 3Float, 3Double | `Vector2Byte` (3Byte); `Vector2Short` (3Short); `Vector2Int` (3Int); `Vector2Float` (3Float); `Vector2Double` (3Double) | Проекция на плоскость YZ. |
| `nonZeroComponents()` | 3Byte, 3Short, 3Int | `int` | Количество ненулевых компонентов. |
| `isFaceDiagonal()` | 3Byte, 3Short, 3Int | `boolean` | Два равных по модулю ненулевых компонента. |
| `isSpaceDiagonal()` | 3Byte, 3Short, 3Int | `boolean` | Три равных по модулю ненулевых компонента. |
| `static closestPointOnAxisAlignedSegment(V start, V end, V point)` | 2Int | `V` | Ближайшая точка на осевом отрезке; наличие в новой версии требует сверки. |
| `floor()` | Float, Double | `V` | Округляет вниз. |
| `ceil()` | Float, Double | `V` | Округляет вверх. |
| `round()` | Float, Double | `V` | Округляет до ближайшего целого, при равенстве — к чётному. |
| `isFinite()` | Float, Double | `boolean` | Все компоненты конечны. |
| `approximatelyEquals(V other, S epsilon)` | Float, Double | `boolean` | Покомпонентное сравнение с допуском. |

`VectorNDouble` означает Vector2Double или Vector3Double соответственно размерности.

Сигнатуры основаны на предыдущем справочнике и согласованных интерфейсах; полный актуальный исходный код всех классов не сверялся.
