package ru.spbgut.fsanalyzer.ui;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

import ru.spbgut.fsanalyzer.model.FileNode;

/**
 * Поставщик содержимого каталога для {@link LazyTreeItem}. Обе функции обратного вызова
 * вызываются в потоке интерфейса JavaFX.
 */
@FunctionalInterface
public interface ChildrenLoader {

    /**
     * Асинхронно загружает содержимое каталога.
     *
     * @param dir       каталог
     * @param onSuccess получает список потомков
     * @param onError   получает текст сообщения об ошибке для пользователя
     */
    void load(Path dir, Consumer<List<FileNode>> onSuccess, Consumer<String> onError);
}
