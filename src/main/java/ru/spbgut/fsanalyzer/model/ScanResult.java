package ru.spbgut.fsanalyzer.model;

import java.time.Duration;

/**
 * Результат фонового анализа каталога.
 *
 * @param root      итоги по корневому каталогу ({@link DirectoryStats#UNAVAILABLE}, если анализ прерван)
 * @param duration  длительность анализа
 * @param cancelled {@code true}, если анализ был отменён пользователем
 */
public record ScanResult(DirectoryStats root, Duration duration, boolean cancelled) {
}
