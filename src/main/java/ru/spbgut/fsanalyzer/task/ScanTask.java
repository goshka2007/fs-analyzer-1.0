package ru.spbgut.fsanalyzer.task;

import java.nio.file.Path;

import javafx.concurrent.Task;

import ru.spbgut.fsanalyzer.model.ScanResult;
import ru.spbgut.fsanalyzer.service.DirectorySizeCalculator;
import ru.spbgut.fsanalyzer.service.SizeCache;

/**
 * Фоновая задача подсчёта размеров всех каталогов под корневым каталогом.
 * Поддерживает отмену: {@link #cancel(boolean)} останавливает обход между элементами.
 */
public class ScanTask extends Task<ScanResult> {

    private final Path root;
    private final SizeCache cache;

    /**
     * @param root  корневой каталог анализа
     * @param cache кэш, в который записываются итоги по каталогам
     */
    public ScanTask(Path root, SizeCache cache) {
        this.root = root;
        this.cache = cache;
    }

    @Override
    protected ScanResult call() throws Exception {
        DirectorySizeCalculator calculator = new DirectorySizeCalculator(cache);
        calculator.setProgressListener(count -> updateMessage("Просмотрено файлов: " + count));
        updateMessage("Анализ…");
        return calculator.calculate(root, this::isCancelled);
    }
}
