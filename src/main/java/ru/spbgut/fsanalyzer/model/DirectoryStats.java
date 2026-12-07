package ru.spbgut.fsanalyzer.model;

/**
 * Итоги подсчёта по каталогу. Запись неизменяема, поэтому её безопасно
 * передавать из фонового потока в поток интерфейса.
 *
 * @param logicalSize   суммарный логический размер вложенных файлов, байт
 * @param allocatedSize оценка суммарного размера на диске, байт
 * @param files         число вложенных файлов (на всех уровнях)
 * @param dirs          число вложенных каталогов (на всех уровнях)
 * @param errors        число элементов, которые не удалось прочитать
 */
public record DirectoryStats(long logicalSize, long allocatedSize, long files, long dirs, long errors) {

    /** Значение для каталога, итоги по которому получить не удалось. */
    public static final DirectoryStats UNAVAILABLE = new DirectoryStats(-1, -1, 0, 0, 0);

    /**
     * Проверяет, удалось ли получить итоги.
     *
     * @return {@code true}, если значения достоверны
     */
    public boolean isAvailable() {
        return logicalSize >= 0;
    }
}
