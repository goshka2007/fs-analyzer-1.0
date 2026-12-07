package ru.spbgut.fsanalyzer.service;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.fsanalyzer.model.DirectoryStats;
import ru.spbgut.fsanalyzer.model.ScanResult;

/**
 * Однопроходный подсчёт размеров всех каталогов дерева.
 * <p>
 * При входе в каталог в стек помещается новый счётчик, файлы добавляют свой размер
 * в счётчик на вершине стека, а при выходе из каталога счётчик извлекается, его итог
 * сохраняется в {@link SizeCache} и прибавляется к счётчику родителя. Каждый элемент
 * дерева посещается ровно один раз. Символьные ссылки не разворачиваются.
 * <p>
 * Объект хранит состояние обхода, поэтому для каждого анализа создаётся новый экземпляр.
 */
public class DirectorySizeCalculator extends SimpleFileVisitor<Path> {

    /** Размер блока по умолчанию, если определить его не удалось. */
    public static final long DEFAULT_BLOCK_SIZE = 4096;
    private static final int PROGRESS_STEP = 500;
    private static final Logger log = LogManager.getLogger(DirectorySizeCalculator.class);

    private static final class Counter {
        long logical;
        long allocated;
        long files;
        long dirs;
        long errors;

        DirectoryStats toStats() {
            return new DirectoryStats(logical, allocated, files, dirs, errors);
        }
    }

    private final SizeCache cache;
    private final Deque<Counter> stack = new ArrayDeque<>();
    private BooleanSupplier cancelled = () -> false;
    private LongConsumer progressListener = n -> { };
    private long blockSize = DEFAULT_BLOCK_SIZE;
    private long visitedFiles;
    private boolean wasCancelled;

    /**
     * @param cache кэш, в который записываются итоги по каждому каталогу
     */
    public DirectorySizeCalculator(SizeCache cache) {
        this.cache = cache;
    }

    /**
     * Задаёт получателя уведомлений о ходе работы.
     *
     * @param listener получает число просмотренных файлов (каждые 500 файлов)
     */
    public void setProgressListener(LongConsumer listener) {
        this.progressListener = listener;
    }

    /**
     * Выполняет подсчёт.
     *
     * @param root      корневой каталог
     * @param cancelled функция, возвращающая {@code true}, когда анализ нужно прервать
     * @return результат; итог по корню равен {@link DirectoryStats#UNAVAILABLE}, если анализ прерван
     * @throws IOException при критической ошибке ввода-вывода
     */
    public ScanResult calculate(Path root, BooleanSupplier cancelled) throws IOException {
        this.cancelled = cancelled;
        this.stack.clear();
        this.visitedFiles = 0;
        this.wasCancelled = false;
        this.blockSize = blockSizeOf(root);
        Instant start = Instant.now();
        log.info("Начат анализ каталога {} (размер блока {} Б)", root, blockSize);
        Files.walkFileTree(root, this);
        DirectoryStats rootStats = cache.get(root).orElse(DirectoryStats.UNAVAILABLE);
        Duration duration = Duration.between(start, Instant.now());
        log.info("Анализ {} завершён за {} мс: файлов {}, каталогов {}, ошибок {}, отменён: {}",
                root, duration.toMillis(), rootStats.files(), rootStats.dirs(), rootStats.errors(), wasCancelled);
        return new ScanResult(wasCancelled ? DirectoryStats.UNAVAILABLE : rootStats, duration, wasCancelled);
    }

    @Override
    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
        if (isCancelled()) {
            return FileVisitResult.TERMINATE;
        }
        stack.push(new Counter());
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
        if (isCancelled()) {
            return FileVisitResult.TERMINATE;
        }
        Counter top = stack.peek();
        if (top != null) {
            long size = attrs.size();
            top.files++;
            top.logical += size;
            top.allocated += allocated(size, blockSize);
        }
        if (++visitedFiles % PROGRESS_STEP == 0) {
            progressListener.accept(visitedFiles);
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFileFailed(Path file, IOException exc) {
        log.warn("Нет доступа к {}: {}", file, exc.toString());
        Counter top = stack.peek();
        if (top != null) {
            top.errors++;
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
        Counter done = stack.pop();
        if (exc != null) {
            log.warn("Ошибка при обходе {}: {}", dir, exc.toString());
            done.errors++;
        }
        cache.put(dir, done.toStats());
        Counter parent = stack.peek();
        if (parent != null) {
            parent.logical += done.logical;
            parent.allocated += done.allocated;
            parent.files += done.files;
            parent.dirs += done.dirs + 1;
            parent.errors += done.errors;
        }
        return FileVisitResult.CONTINUE;
    }

    private boolean isCancelled() {
        if (cancelled.getAsBoolean()) {
            wasCancelled = true;
            return true;
        }
        return false;
    }

    /**
     * Оценка размера на диске: размер, округлённый вверх до целого числа блоков.
     *
     * @param size  логический размер, байт
     * @param block размер блока, байт
     * @return размер на диске, байт
     */
    public static long allocated(long size, long block) {
        if (size <= 0) {
            return 0;
        }
        long b = block > 0 ? block : DEFAULT_BLOCK_SIZE;
        return ((size + b - 1) / b) * b;
    }

    /**
     * Оценка размера на диске для текущего размера блока калькулятора.
     *
     * @param size логический размер, байт
     * @return размер на диске, байт
     */
    public long allocatedSize(long size) {
        return allocated(size, blockSize);
    }

    /**
     * Определяет размер блока файлового хранилища, на котором лежит путь.
     *
     * @param path путь
     * @return размер блока, байт; {@link #DEFAULT_BLOCK_SIZE}, если определить не удалось
     */
    public static long blockSizeOf(Path path) {
        try {
            long size = Files.getFileStore(path).getBlockSize();
            if (size > 0) {
                return size;
            }
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            log.warn("Не удалось определить размер блока для {}: {}. Используется {} Б",
                    path, e.toString(), DEFAULT_BLOCK_SIZE);
        }
        return DEFAULT_BLOCK_SIZE;
    }
}
