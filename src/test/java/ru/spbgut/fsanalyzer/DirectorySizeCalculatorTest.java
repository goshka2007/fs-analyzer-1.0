package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.spbgut.fsanalyzer.model.DirectoryStats;
import ru.spbgut.fsanalyzer.model.ScanResult;
import ru.spbgut.fsanalyzer.service.DirectorySizeCalculator;
import ru.spbgut.fsanalyzer.service.SizeCache;

class DirectorySizeCalculatorTest {

    private static Path file(Path path, int size) throws IOException {
        Files.createDirectories(path.getParent());
        return Files.write(path, new byte[size]);
    }

    @Test
    void sumsNestedDirectories(@TempDir Path root) throws IOException {
        file(root.resolve("f1"), 100);
        file(root.resolve("sub/f2"), 200);
        file(root.resolve("sub/deep/f3"), 300);
        Files.createDirectory(root.resolve("empty"));
        SizeCache cache = new SizeCache();

        ScanResult result = new DirectorySizeCalculator(cache).calculate(root, () -> false);

        DirectoryStats rootStats = result.root();
        assertFalse(result.cancelled());
        assertEquals(600, rootStats.logicalSize());
        assertEquals(3, rootStats.files());
        assertEquals(3, rootStats.dirs()); // sub, deep, empty
        assertEquals(500, cache.get(root.resolve("sub")).orElseThrow().logicalSize());
        assertEquals(300, cache.get(root.resolve("sub/deep")).orElseThrow().logicalSize());
        assertEquals(0, cache.get(root.resolve("empty")).orElseThrow().logicalSize());
    }

    @Test
    void allocatedSizeIsMultipleOfBlockAndNotLessThanLogical(@TempDir Path root) throws IOException {
        file(root.resolve("a"), 1);
        file(root.resolve("b"), 5000);
        long block = DirectorySizeCalculator.blockSizeOf(root);

        DirectoryStats stats = new DirectorySizeCalculator(new SizeCache()).calculate(root, () -> false).root();

        assertEquals(0, stats.allocatedSize() % block);
        assertTrue(stats.allocatedSize() >= stats.logicalSize());
    }

    @Test
    void allocatedRoundsUpToWholeBlocks() {
        assertEquals(0, DirectorySizeCalculator.allocated(0, 4096));
        assertEquals(4096, DirectorySizeCalculator.allocated(1, 4096));
        assertEquals(4096, DirectorySizeCalculator.allocated(4096, 4096));
        assertEquals(8192, DirectorySizeCalculator.allocated(4097, 4096));
        assertEquals(4096, DirectorySizeCalculator.allocated(1, 0)); // некорректный блок -> значение по умолчанию
    }

    @Test
    void cancelledScanReportsCancellation(@TempDir Path root) throws IOException {
        file(root.resolve("a"), 10);
        ScanResult result = new DirectorySizeCalculator(new SizeCache()).calculate(root, () -> true);
        assertTrue(result.cancelled());
        assertFalse(result.root().isAvailable());
    }

    @Test
    void reportsProgressEveryFiveHundredFiles(@TempDir Path root) throws IOException {
        for (int i = 0; i < 1001; i++) {
            Files.createFile(root.resolve("f" + i));
        }
        List<Long> reports = new ArrayList<>();
        DirectorySizeCalculator calculator = new DirectorySizeCalculator(new SizeCache());
        calculator.setProgressListener(reports::add);

        calculator.calculate(root, () -> false);

        assertEquals(List.of(500L, 1000L), reports);
    }

    @Test
    void symlinkToParentDoesNotCauseInfiniteWalk(@TempDir Path root) throws IOException {
        file(root.resolve("sub/f"), 10);
        try {
            Files.createSymbolicLink(root.resolve("sub/loop"), root);
        } catch (UnsupportedOperationException | IOException | SecurityException e) {
            assumeTrue(false, "Символьные ссылки недоступны на этой платформе");
        }
        ScanResult result = new DirectorySizeCalculator(new SizeCache()).calculate(root, () -> false);
        assertFalse(result.cancelled());
        assertTrue(result.root().isAvailable());
    }

    @Test
    void unreadableDirectoryIsCountedAsErrorAndScanContinues(@TempDir Path root) throws IOException {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        assumeTrue(!"root".equals(System.getProperty("user.name")), "root читает любые каталоги");
        file(root.resolve("ok/f"), 10);
        Path locked = Files.createDirectory(root.resolve("locked"));
        Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("---------"));
        try {
            ScanResult result = new DirectorySizeCalculator(new SizeCache()).calculate(root, () -> false);
            assertEquals(10, result.root().logicalSize());
            assertTrue(result.root().errors() >= 1);
        } finally {
            Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("rwx------"));
        }
    }
}
