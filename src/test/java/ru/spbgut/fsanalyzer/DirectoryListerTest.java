package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.spbgut.fsanalyzer.model.DirectoryStats;
import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.service.DirectoryLister;
import ru.spbgut.fsanalyzer.service.FileAttributeReader;
import ru.spbgut.fsanalyzer.service.SizeCache;

class DirectoryListerTest {

    @Test
    void directoriesFirstThenByNameIgnoringCase(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("b.txt"), "b");
        Files.createDirectory(dir.resolve("Zdir"));
        Files.writeString(dir.resolve("A.txt"), "a");
        Files.createDirectory(dir.resolve("adir"));

        DirectoryLister lister = new DirectoryLister(new FileAttributeReader(), new SizeCache());
        List<String> names = lister.list(dir).stream().map(FileNode::getName).collect(Collectors.toList());

        assertEquals(List.of("adir", "Zdir", "A.txt", "b.txt"), names);
    }

    @Test
    void emptyDirectoryGivesEmptyList(@TempDir Path dir) throws IOException {
        DirectoryLister lister = new DirectoryLister(new FileAttributeReader(), new SizeCache());
        assertTrue(lister.list(dir).isEmpty());
    }

    @Test
    void cachedStatsAreAttachedToSubdirectories(@TempDir Path dir) throws IOException {
        Path sub = Files.createDirectory(dir.resolve("sub"));
        SizeCache cache = new SizeCache();
        DirectoryStats stats = new DirectoryStats(5, 4096, 1, 0, 0);
        cache.put(sub, stats);

        FileNode node = new DirectoryLister(new FileAttributeReader(), cache).list(dir).get(0);

        assertEquals(stats, node.getStats());
        assertEquals(5, node.logicalSizeValue());
    }

    @Test
    void missingDirectoryThrows(@TempDir Path dir) {
        DirectoryLister lister = new DirectoryLister(new FileAttributeReader(), new SizeCache());
        assertThrows(NoSuchFileException.class, () -> lister.list(dir.resolve("gone")));
    }
}
