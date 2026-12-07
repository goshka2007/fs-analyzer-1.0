package ru.spbgut.fsanalyzer.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import ru.spbgut.fsanalyzer.model.FileNode;

/**
 * Возвращает содержимое одного каталога в виде списка {@link FileNode}.
 */
public class DirectoryLister {

    /** Каталоги выше файлов, внутри групп – по имени без учёта регистра. */
    public static final Comparator<FileNode> DEFAULT_ORDER =
            Comparator.comparing((FileNode n) -> !n.isDirectory())
                    .thenComparing(FileNode::getName, String.CASE_INSENSITIVE_ORDER);

    private final FileAttributeReader reader;
    private final SizeCache cache;

    /**
     * @param reader читатель атрибутов
     * @param cache  кэш итогов; если для подкаталога итог уже есть, он сразу присваивается узлу
     */
    public DirectoryLister(FileAttributeReader reader, SizeCache cache) {
        this.reader = reader;
        this.cache = cache;
    }

    /**
     * Читает содержимое каталога.
     *
     * @param dir каталог
     * @return отсортированный список потомков
     * @throws IOException если каталог нельзя прочитать (в том числе {@code AccessDeniedException})
     */
    public List<FileNode> list(Path dir) throws IOException {
        long blockSize = DirectorySizeCalculator.blockSizeOf(dir);
        // Поток Files.list держит открытый дескриптор каталога, поэтому его нужно закрывать.
        try (Stream<Path> stream = Files.list(dir)) {
            return stream
                    .map(p -> reader.read(p, blockSize))
                    .map(this::withCachedStats)
                    .sorted(DEFAULT_ORDER)
                    .collect(Collectors.toList());
        }
    }

    private FileNode withCachedStats(FileNode node) {
        if (node.isDirectory()) {
            cache.get(node.getPath()).ifPresent(node::setStats);
        }
        return node;
    }
}
