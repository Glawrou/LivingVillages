package dev.livingvillages;

/** Один шаг хозяйства с проверкой доступности ресурсов в момент операции. */
interface Economy {
    boolean advance(long workTicks);
}
