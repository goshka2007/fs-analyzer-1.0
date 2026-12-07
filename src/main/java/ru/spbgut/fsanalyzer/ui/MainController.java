package ru.spbgut.fsanalyzer.ui;

import java.io.File;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.fsanalyzer.model.DirectoryStats;
import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.model.ScanResult;
import ru.spbgut.fsanalyzer.service.DirectoryLister;
import ru.spbgut.fsanalyzer.service.FileAttributeReader;
import ru.spbgut.fsanalyzer.service.PathValidator;
import ru.spbgut.fsanalyzer.service.SizeCache;
import ru.spbgut.fsanalyzer.task.LoadChildrenTask;
import ru.spbgut.fsanalyzer.task.ScanTask;

/**
 * Связывает окно с фоновыми задачами: обрабатывает нажатия кнопок, запускает и отменяет
 * анализ, загружает содержимое раскрываемых каталогов. Все методы вызываются в потоке JavaFX.
 */
public class MainController implements ChildrenLoader {

    private static final Logger log = LogManager.getLogger(MainController.class);
    private static final Locale RU = Locale.forLanguageTag("ru-RU");

    private final Stage stage;
    private final MainView view;
    private final PathValidator validator = new PathValidator();
    private final FileAttributeReader reader = new FileAttributeReader();
    private final SizeCache cache = new SizeCache();
    private final DirectoryLister lister = new DirectoryLister(reader, cache);
    private final ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
        Thread t = new Thread(runnable, "fs-worker");
        t.setDaemon(true); // пул не должен удерживать приложение после закрытия окна
        return t;
    });

    private ScanTask scanTask;
    private boolean scanFinished;
    private int generation;
    private final List<FileNode> pending = new ArrayList<>();

    /**
     * @param stage главное окно
     * @param view  представление
     */
    public MainController(Stage stage, MainView view) {
        this.stage = stage;
        this.view = view;
        view.onBrowse(this::onBrowse);
        view.onAnalyze(this::onAnalyze);
        view.onCancel(this::onCancel);
    }

    /** Выбор каталога в системном диалоге. */
    public void onBrowse() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Выберите каталог для анализа");
        File initial = new File(view.getPath() == null ? "" : view.getPath().trim());
        if (initial.isDirectory()) {
            chooser.setInitialDirectory(initial);
        }
        File chosen = chooser.showDialog(stage);
        if (chosen != null) {
            view.setPath(chosen.getAbsolutePath());
            log.debug("Выбран каталог в диалоге: {}", chosen);
        }
    }

    /** Проверка пути и запуск анализа. */
    public void onAnalyze() {
        PathValidator.ValidationResult result = validator.validate(view.getPath());
        if (!result.valid()) {
            log.warn("Некорректный путь «{}»: {}", view.getPath(), result.message());
            view.showError(result.message());
            return;
        }
        startScan(result.path());
    }

    /** Отмена текущего анализа. */
    public void onCancel() {
        if (scanTask != null && scanTask.isRunning()) {
            log.debug("Пользователь отменил анализ");
            scanTask.cancel(true);
        }
    }

    /** Останавливает фоновые потоки при закрытии окна. */
    public void shutdown() {
        if (scanTask != null) {
            scanTask.cancel(true);
        }
        executor.shutdownNow();
        log.info("Приложение закрыто");
    }

    private void startScan(Path root) {
        if (scanTask != null && scanTask.isRunning()) {
            scanTask.cancel(true);
        }
        generation++;
        cache.clear();
        pending.clear();
        scanFinished = false;

        FileNode rootNode = reader.read(root);
        List<FileNode> single = new ArrayList<>();
        single.add(rootNode);
        attach(single);
        LazyTreeItem rootItem = new LazyTreeItem(rootNode, this);
        view.setRoot(rootItem);
        rootItem.setExpanded(true);

        ScanTask task = new ScanTask(root, cache);
        scanTask = task;
        task.messageProperty().addListener((obs, old, text) -> {
            if (task == scanTask) {
                view.setStatus(text);
            }
        });
        task.setOnSucceeded(e -> onScanSucceeded(task, root));
        task.setOnCancelled(e -> {
            if (task == scanTask) {
                view.setBusy(false);
                view.setStatus("Анализ отменён");
            }
        });
        task.setOnFailed(e -> {
            if (task == scanTask) {
                view.setBusy(false);
                log.error("Ошибка анализа {}", root, task.getException());
                view.setStatus("Ошибка анализа");
                view.showError("Не удалось выполнить анализ: " + task.getException().getMessage());
            }
        });
        view.setBusy(true);
        view.setStatus("Анализ…");
        executor.execute(task);
    }

    private void onScanSucceeded(ScanTask task, Path root) {
        if (task != scanTask) {
            return;
        }
        ScanResult result = task.getValue();
        scanFinished = true;
        for (FileNode node : pending) {
            node.setStats(cache.get(node.getPath()).orElse(DirectoryStats.UNAVAILABLE));
        }
        pending.clear();
        view.refresh();
        view.setBusy(false);
        DirectoryStats s = result.root();
        if (result.cancelled() || !s.isAvailable()) {
            view.setStatus("Анализ не завершён");
            return;
        }
        view.setStatus(String.format(RU, "Файлов: %d   Каталогов: %d   Ошибок доступа: %d   Время: %.1f с",
                s.files(), s.dirs(), s.errors(), result.duration().toMillis() / 1000.0));
    }

    /** Присваивает итоги каталогам, для которых они уже известны, остальные ждут конца анализа. */
    private void attach(List<FileNode> nodes) {
        for (FileNode node : nodes) {
            if (!node.isDirectory() || node.getStats() != null) {
                continue;
            }
            if (scanFinished) {
                node.setStats(cache.get(node.getPath()).orElse(DirectoryStats.UNAVAILABLE));
            } else {
                pending.add(node);
            }
        }
    }

    @Override
    public void load(Path dir, Consumer<List<FileNode>> onSuccess, Consumer<String> onError) {
        int gen = generation;
        LoadChildrenTask task = new LoadChildrenTask(dir, lister);
        task.setOnSucceeded(e -> {
            if (gen != generation) {
                return; // дерево уже заменено новым анализом
            }
            List<FileNode> nodes = task.getValue();
            log.debug("Раскрыт каталог {}: {} элементов", dir, nodes.size());
            attach(nodes);
            onSuccess.accept(nodes);
            view.refresh();
        });
        task.setOnFailed(e -> {
            if (gen != generation) {
                return;
            }
            Throwable ex = task.getException();
            log.warn("Не удалось прочитать каталог {}: {}", dir, ex.toString());
            onError.accept(describe(ex));
        });
        executor.execute(task);
    }

    private static String describe(Throwable ex) {
        if (ex instanceof AccessDeniedException) {
            return "Нет доступа";
        }
        if (ex instanceof NoSuchFileException) {
            return "Каталог не найден (возможно, удалён)";
        }
        return "Ошибка чтения: " + ex.getMessage();
    }
}
