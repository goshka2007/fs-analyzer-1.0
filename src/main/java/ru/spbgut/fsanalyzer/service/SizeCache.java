package ru.spbgut.fsanalyzer.service;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import ru.spbgut.fsanalyzer.model.DirectoryStats;

/**
 * Потокобезопасный кэш итогов по каталогам. Запись выполняет фоновый поток
 * подсчёта, чтение – поток интерфейса и потоки загрузки потомков.
 */
public class SizeCache {

    private final ConcurrentMap<Path, DirectoryStats> map = new ConcurrentHashMap<>();

    /**
     * Сохраняет итоги по каталогу.
     *
     * @param path  путь к каталогу
     * @param stats итоги подсчёта
     */
    public void put(Path path, DirectoryStats stats) {
        map.put(path, stats);
    }

    /**
     * Возвращает итоги по каталогу, если они уже вычислены.
     *
     * @param path путь к каталогу
     * @return итоги или пустой {@link Optional}
     */
    public Optional<DirectoryStats> get(Path path) {
        return Optional.ofNullable(map.get(path));
    }

    /** Очищает кэш. */
    public void clear() {
        map.clear();
    }

    /**
     * Число каталогов в кэше.
     *
     * @return количество записей
     */
    public int size() {
        return map.size();
    }
}
