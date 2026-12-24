
# Math

**Package:** `dev.livingvillages.math`

## 1. Vector

**Package:** `dev.livingvillages.math.vector`

### 1.1. Архитектура

| Интерфейс | Наследование |
|---|---|
| `Vector<T>` | — |
| `Vector2<T>` | `Vector<T>` |
| `Vector3<T, P>` | `Vector<T>` |

| Тип | Vector2 | Vector3 |
|---|---|---|
| byte | Vector2Byte | Vector3Byte |
| short | Vector2Short | Vector3Short |
| int | Vector2Int | Vector3Int |
| float | Vector2Float | Vector3Float |
| double | Vector2Double | Vector3Double |

**Обозначения:**
- `V` — текущий тип вектора.
- `P` — соответствующий двумерный вектор.
- `S` — int для целочисленных векторов, иначе тип компонента.
- `F` — float для Float, double для остальных.
- `R` — вещественный вектор: Double для целочисленных, иначе текущий тип.
- `N` — числовой результат, определяемый таблицей типов.
- `★` — метод интерфейса.

### 1.2. Конструкторы и константы

| Конструктор | Описание |
|---|---|
| `V()` | Нулевой вектор |
| `V(x, y)` | Двумерный вектор |
| `V(x, y, z)` | Трёхмерный вектор |

Byte и Short имеют дополнительные конструкторы с компонентами int.

| Константа | Описание |
|---|---|
| `ZERO` | Все компоненты равны 0 |
| `ONE` | Все компоненты равны 1 |
| `UNIT_X` | Единичный вектор по X |
| `UNIT_Y` | Единичный вектор по Y |
| `UNIT_Z` | Единичный вектор по Z (Vector3) |

Компоненты доступны через `x()`, `y()`, `z()`.

### 1.3. Общие методы

#### Arithmetic

| Метод | Результат | Описание |
|---|---|---|
| ★ `add(V)` | V | Складывает векторы |
| ★ `subtract(V)` | V | Вычитает вектор |
| `static sum(V...)` | V | Складывает последовательность векторов |
| `static difference(V...)` | V | Последовательно вычитает векторы |
| ★ `multiply(V)` | V | Покомпонентное умножение |
| `multiply(S)` | V | Умножение на скаляр |
| ★ `divide(V)` | V | Покомпонентное деление |
| `divide(S)` | V | Деление на скаляр |
| ★ `negate()` | V | Инвертирует знаки компонентов |

`add` и `subtract` имеют статические перегрузки `(V, V)`.

#### Components

| Метод | Результат | Описание |
|---|---|---|
| ★ `abs()` | V | Абсолютные значения компонентов |
| ★ `sign()` | V | Знаки компонентов: −1, 0, 1 |
| ★ `min(V)` | V | Покомпонентный минимум |
| ★ `max(V)` | V | Покомпонентный максимум |
| `minComponent()` | Тип компонента | Наименьший компонент |
| `maxComponent()` | Тип компонента | Наибольший компонент |
| ★ `clamp(V min, V max)` | V | Ограничивает каждый компонент отдельно |
| `clamp(S min, S max)` | V | Ограничивает все компоненты общим диапазоном |

#### Length & Distance

| Метод | Результат | Описание |
|---|---|---|
| `lengthSquared()` | N | Квадрат длины |
| `length()` | F | Евклидова длина |
| `normalize()` | R | Приводит длину к единице |
| `distanceSquared(V)` | N | Квадрат расстояния |
| `distance(V)` | F | Евклидово расстояние |
| `manhattanDistance(V)` | N | Сумма абсолютных разностей компонентов |
| `chebyshevDistance(V)` | N | Максимальная абсолютная разность компонентов |

#### Vector Algebra

| Метод | Результат | Описание |
|---|---|---|
| `dot(V)` | N | Скалярное произведение |
| `cross(V)` | N / вектор | Векторное произведение |
| `project(V)` | R | Проекция на другой вектор |
| `reject(V)` | R | Перпендикулярная составляющая |
| `reflect(V normal)` | R | Отражение относительно нормали |
| `angle(V)` | F | Незнаковый угол между векторами |
| `lerp(V, F t)` | R | Линейная интерполяция |
| ★ `isZero()` | boolean | Проверяет, равны ли все компоненты нулю |

Методы расстояния, `dot`, `cross` и `lerp` имеют статические перегрузки с двумя векторами.

### 1.4. Методы по размерности

#### Vector2

| Метод | Результат | Описание |
|---|---|---|
| ★ `perpendicularLeft()` | V | Поворот на +90° |
| ★ `perpendicularRight()` | V | Поворот на −90° |
| `octileDistance(V)` | F | Расстояние по восьми направлениям сетки |
| `angle()` | F | Угол относительно оси X |
| `signedAngle(V)` | F | Знаковый угол между векторами |
| `rotate(F radians)` | R | Поворот на заданный угол |

#### Vector3

| Метод | Результат | Описание |
|---|---|---|
| ★ `toXY()` | P | Проекция на плоскость XY |
| ★ `toXZ()` | P | Проекция на плоскость XZ |
| ★ `toYZ()` | P | Проекция на плоскость YZ |
| `diagonalDistance(V)` | F | Расстояние по 26 направлениям сетки |
| `static tripleProduct(V, V, V)` | N | Знаковый объём параллелепипеда |
| `projectOnPlane(V normal)` | R | Проекция на плоскость |
| `rotate(V axis, F radians)` | R | Поворот вокруг произвольной оси |
| `rotateX(F radians)` | R | Поворот вокруг X |
| `rotateY(F radians)` | R | Поворот вокруг Y |
| `rotateZ(F radians)` | R | Поворот вокруг Z |

`octileDistance` и `diagonalDistance` имеют статические перегрузки `(V, V)`.

### 1.5. Методы по типу компонентов

#### Целочисленные — Byte, Short, Int

| Метод | Результат | Описание |
|---|---|---|
| `floorDivide(int)` | V | Деление с округлением вниз |
| `remainder(int)` | V | Остаток от деления |
| `modulo(int)` | V | Неотрицательный остаток |
| `isAxisAligned()` | boolean | Проверяет параллельность одной из осей |
| `isDiagonal()` | boolean | Проверяет направление по диагонали |
| `isUnitStep()` | boolean | Проверяет принадлежность к единичным направлениям сетки |

#### Целочисленные Vector3

| Метод | Результат | Описание |
|---|---|---|
| `nonZeroComponents()` | int | Количество ненулевых компонентов |
| `isFaceDiagonal()` | boolean | Проверяет направление по диагонали плоскости |
| `isSpaceDiagonal()` | boolean | Проверяет направление по диагонали куба |
| `rotateX90()` | V | Поворот на 90° вокруг X |
| `rotateY90()` | V | Поворот на 90° вокруг Y |
| `rotateZ90()` | V | Поворот на 90° вокруг Z |

#### Вещественные — Float, Double

| Метод | Результат | Описание |
|---|---|---|
| `floor()` | V | Округляет компоненты вниз |
| `ceil()` | V | Округляет компоненты вверх |
| `round()` | V | Округляет до ближайшего целого, при равенстве — чётного |
| `isFinite()` | boolean | Проверяет отсутствие NaN и бесконечности |
| `approximatelyEquals(V, S epsilon)` | boolean | Сравнивает векторы с заданной погрешностью |

#### Специализированные

| Метод | Доступность | Описание |
|---|---|---|
| `static fits(int x, int y)` | Vector2Byte, Vector2Short | Проверяет допустимость компонентов |
| `static fits(int x, int y, int z)` | Vector3Byte, Vector3Short | Проверяет допустимость компонентов |
| `static closestPointOnAxisAlignedSegment(V start, V end, V point)` | Vector2Int | Находит ближайшую точку на отрезке, параллельном оси |

### 1.6. Типы результатов

| Методы | Byte | Short | Int | Float | Double |
|---|---|---|---|---|---|
| `lengthSquared`, `distanceSquared`, `dot`, `tripleProduct` | int | long | double | float | double |
| `manhattanDistance`, `chebyshevDistance` | int | int | long | float | double |
| `length`, `distance`, `angle`, `signedAngle`, `octileDistance`, `diagonalDistance` | double | double | double | float | double |
| `cross` (Vector2) | int | int | long | float | double |
| `cross` (Vector3) | Vector3Short | Vector3Int | Vector3Double | Vector3Float | Vector3Double |

### 1.7. Преобразования

| Метод | Описание |
|---|---|
| `toVector2<Type>()` | Преобразует тип двумерного вектора или проецирует Vector3 на XZ |
| `toVector3<Type>()` | Преобразует тип трёхмерного вектора |
| `toVector3<Type>(height)` | Преобразует `(x, y)` в `(x, height, y)` |

**Преобразования типов без изменения размерности:**

| Исходный тип | Целевые типы |
|---|---|
| Byte | Short, Int, Float, Double |
| Short | Int, Float, Double |
| Int | Float, Double |
| Float | Int, Double |

**Преобразования Vector2 в Vector3:**

| Класс | Метод |
|---|---|
| Vector2Byte | `toVector3Short(short height)` |
| Vector2Byte, Vector2Short, Vector2Int | `toVector3Int(int height)` |

### 1.8. Упаковка

| Метод | Описание |
|---|---|
| `pack()` | Упаковывает компоненты в одно целое число |
| `static unpack(packed)` | Восстанавливает вектор из целого числа |

| Класс | Тип упаковки |
|---|---|
| Vector2Byte | short |
| Vector2Short, Vector3Byte | int |
| Vector2Int, Vector3Short | long |

### 1.9. Особенности поведения

- Все векторы неизменяемые (`record`).
- Пустые `sum()` и `difference()` возвращают `ZERO`.
- Нормализация нулевого вектора и проекция на нулевой вектор возвращают `ZERO` соответствующего типа.
- `reject(ZERO)` сохраняет исходный вектор в вещественном типе.
- `reflect()` поддерживает ненормализованные нормали.
- Нулевая нормаль отражения, плоскости или ось вращения вызывает `IllegalArgumentException`.
- Углы задаются в радианах. Угол между векторами возвращает `NaN`, если один из них нулевой.
- `lerp()` поддерживает экстраполяцию.
- Целочисленная арифметика допускает циклическое переполнение.
- `abs()` минимального значения целочисленного типа вызывает `ArithmeticException`.
- `modulo()` принимает положительный делитель, максимум 128 для Byte и 32768 для Short.
