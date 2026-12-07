package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.model.NodeType;
import ru.spbgut.fsanalyzer.service.FileAttributeReader;

class FileAttributeReaderTest {

    private final FileAttributeReader reader = new FileAttributeReader();

    @Test
    void readsRegularFile(@TempDir Path dir) throws IOException {
        Path file = Files.write(dir.resolve("small.txt"), new byte[10]);
        FileNode node = reader.read(file, 4096);
        assertEquals(NodeType.FILE, node.getType());
        assertEquals("small.txt", node.getName());
        assertEquals(10, node.logicalSizeValue());
        assertEquals(4096, node.allocatedSizeValue());
        assertNotNull(node.getCreated());
        assertFalse(node.getOwner().isBlank());
        assertTrue(node.isAccessible());
    }

    @Test
    void readsDirectory(@TempDir Path dir) throws IOException {
        Path sub = Files.createDirectory(dir.resolve("sub"));
        FileNode node = reader.read(sub, 4096);
        assertEquals(NodeType.DIRECTORY, node.getType());
        assertTrue(node.isDirectory());
        // итоги по каталогу ещё не вычислены
        assertEquals(FileNode.SIZE_COMPUTING, node.logicalSizeValue());
    }

    @Test
    void missingElementBecomesInaccessibleNode(@TempDir Path dir) {
        FileNode node = reader.read(dir.resolve("gone"), 4096);
        assertFalse(node.isAccessible());
        assertEquals(FileNode.SIZE_UNAVAILABLE, node.logicalSizeValue());
        assertEquals("gone", node.getName());
    }
}
