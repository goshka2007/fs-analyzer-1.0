package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import ru.spbgut.fsanalyzer.model.DirectoryStats;
import ru.spbgut.fsanalyzer.service.SizeCache;

class SizeCacheTest {

    @Test
    void putGetAndClear() {
        SizeCache cache = new SizeCache();
        Path p = Paths.get("dir");
        assertTrue(cache.get(p).isEmpty());

        DirectoryStats stats = new DirectoryStats(1, 2, 3, 4, 5);
        cache.put(p, stats);
        assertEquals(stats, cache.get(p).orElseThrow());
        assertEquals(1, cache.size());

        cache.clear();
        assertTrue(cache.get(p).isEmpty());
    }

    @Test
    void concurrentWritesFromManyThreadsAreAllStored() throws InterruptedException {
        SizeCache cache = new SizeCache();
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            final int id = t;
            Thread thread = new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    cache.put(Paths.get("t" + id, "d" + i), new DirectoryStats(i, i, 0, 0, 0));
                }
            });
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        assertEquals(8000, cache.size());
    }
}
