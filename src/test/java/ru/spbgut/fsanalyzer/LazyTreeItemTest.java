package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.model.NodeType;
import ru.spbgut.fsanalyzer.ui.ChildrenLoader;
import ru.spbgut.fsanalyzer.ui.LazyTreeItem;

class LazyTreeItemTest {

    private static FileNode node(String name, NodeType type) {
        Path p = Paths.get(name);
        return new FileNode(p, name, type, 0, 0, FileTime.fromMillis(1000), "owner", true);
    }

    @Test
    void fileIsLeafAndDirectoryIsNot() {
        ChildrenLoader never = (dir, ok, err) -> { };
        assertTrue(new LazyTreeItem(node("a.txt", NodeType.FILE), never).isLeaf());
        assertFalse(new LazyTreeItem(node("dir", NodeType.DIRECTORY), never).isLeaf());
    }

    @Test
    void childrenAreLoadedOnlyOnceOnFirstAccess() {
        AtomicInteger calls = new AtomicInteger();
        ChildrenLoader loader = (dir, ok, err) -> {
            calls.incrementAndGet();
            ok.accept(List.of(node("x", NodeType.FILE), node("y", NodeType.DIRECTORY)));
        };
        LazyTreeItem item = new LazyTreeItem(node("dir", NodeType.DIRECTORY), loader);
        assertFalse(item.isLoaded());
        assertEquals(0, calls.get());

        assertEquals(2, item.getChildren().size());
        item.getChildren();
        item.getChildren();

        assertEquals(1, calls.get());
        assertTrue(item.isLoaded());
        assertInstanceOf(LazyTreeItem.class, item.getChildren().get(1));
    }

    @Test
    void placeholderIsShownUntilLoadCompletes() {
        ChildrenLoader pending = (dir, ok, err) -> { }; // загрузка ещё не завершена
        LazyTreeItem item = new LazyTreeItem(node("dir", NodeType.DIRECTORY), pending);
        assertEquals(1, item.getChildren().size());
        assertTrue(item.getChildren().get(0).getValue().isMessage());
    }

    @Test
    void loadErrorBecomesMessageNode() {
        ChildrenLoader failing = (dir, ok, err) -> err.accept("Нет доступа");
        LazyTreeItem item = new LazyTreeItem(node("dir", NodeType.DIRECTORY), failing);
        assertEquals(1, item.getChildren().size());
        assertEquals("Нет доступа", item.getChildren().get(0).getValue().getName());
    }
}
