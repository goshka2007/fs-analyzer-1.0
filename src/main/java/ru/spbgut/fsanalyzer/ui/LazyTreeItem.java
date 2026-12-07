package ru.spbgut.fsanalyzer.ui;

import java.util.List;
import java.util.stream.Collectors;

import javafx.collections.ObservableList;
import javafx.scene.control.TreeItem;

import ru.spbgut.fsanalyzer.model.FileNode;

/**
 * Узел дерева с ленивой загрузкой: потомки каталога читаются только при первом
 * обращении к {@link #getChildren()}, то есть когда пользователь раскрывает узел.
 * До завершения загрузки у узла показывается один временный элемент «Загрузка…».
 */
public class LazyTreeItem extends TreeItem<FileNode> {

    private final ChildrenLoader loader;
    private boolean loaded;

    /**
     * @param value  данные узла
     * @param loader поставщик содержимого каталога
     */
    public LazyTreeItem(FileNode value, ChildrenLoader loader) {
        super(value);
        this.loader = loader;
    }

    @Override
    public boolean isLeaf() {
        return !getValue().isDirectory();
    }

    @Override
    public ObservableList<TreeItem<FileNode>> getChildren() {
        ObservableList<TreeItem<FileNode>> children = super.getChildren();
        if (!loaded && getValue().isDirectory()) {
            loaded = true;
            children.setAll(new TreeItem<>(FileNode.message("Загрузка…")));
            loadAsync();
        }
        return children;
    }

    /**
     * Загружен ли уже список потомков.
     *
     * @return {@code true}, если загрузка была запущена
     */
    public boolean isLoaded() {
        return loaded;
    }

    private ObservableList<TreeItem<FileNode>> rawChildren() {
        return super.getChildren();
    }

    private void loadAsync() {
        loader.load(getValue().getPath(),
                nodes -> rawChildren().setAll(toItems(nodes)),
                message -> rawChildren().setAll(new TreeItem<>(FileNode.message(message))));
    }

    private List<TreeItem<FileNode>> toItems(List<FileNode> nodes) {
        return nodes.stream()
                .<TreeItem<FileNode>>map(n -> new LazyTreeItem(n, loader))
                .collect(Collectors.toList());
    }
}
