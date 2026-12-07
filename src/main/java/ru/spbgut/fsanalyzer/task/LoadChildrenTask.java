package ru.spbgut.fsanalyzer.task;

import java.nio.file.Path;
import java.util.List;

import javafx.concurrent.Task;

import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.service.DirectoryLister;

/**
 * Фоновая задача чтения содержимого одного каталога при его раскрытии в дереве.
 */
public class LoadChildrenTask extends Task<List<FileNode>> {

    private final Path dir;
    private final DirectoryLister lister;

    /**
     * @param dir    каталог, который нужно прочитать
     * @param lister сервис чтения каталога
     */
    public LoadChildrenTask(Path dir, DirectoryLister lister) {
        this.dir = dir;
        this.lister = lister;
    }

    @Override
    protected List<FileNode> call() throws Exception {
        return lister.list(dir);
    }
}
