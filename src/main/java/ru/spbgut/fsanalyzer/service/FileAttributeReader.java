package ru.spbgut.fsanalyzer.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.model.NodeType;

/**
 * Читает атрибуты одного элемента файловой системы и превращает их в {@link FileNode}.
 * Ошибки доступа не выбрасываются наружу: вместо этого возвращается узел с пометкой «недоступен».
 */
public class FileAttributeReader {

    private static final Logger log = LogManager.getLogger(FileAttributeReader.class);

    /**
     * Читает атрибуты, определяя размер блока по тому, на котором лежит элемент.
     *
     * @param path путь к элементу
     * @return узел с атрибутами
     */
    public FileNode read(Path path) {
        return read(path, DirectorySizeCalculator.blockSizeOf(path));
    }

    /**
     * Читает атрибуты элемента.
     *
     * @param path      путь к элементу
     * @param blockSize размер блока тома, байт (для оценки размера на диске)
     * @return узел с атрибутами; при ошибке – {@link FileNode#inaccessible(Path, String)}
     */
    public FileNode read(Path path, long blockSize) {
        String name = displayName(path);
        try {
            BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            NodeType type = attrs.isSymbolicLink() ? NodeType.SYMLINK
                    : attrs.isDirectory() ? NodeType.DIRECTORY
                    : attrs.isRegularFile() ? NodeType.FILE
                    : NodeType.OTHER;
            long size = attrs.size();
            long allocated = type == NodeType.DIRECTORY ? 0 : DirectorySizeCalculator.allocated(size, blockSize);
            FileTime created = attrs.creationTime();
            return new FileNode(path, name, type, size, allocated, created, readOwner(path), true);
        } catch (IOException | SecurityException e) {
            log.warn("Не удалось прочитать атрибуты {}: {}", path, e.toString());
            return FileNode.inaccessible(path, name);
        }
    }

    private String readOwner(Path path) {
        try {
            return Files.getOwner(path, LinkOption.NOFOLLOW_LINKS).getName();
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            log.warn("Не удалось определить владельца {}: {}", path, e.toString());
            return FileNode.UNKNOWN;
        }
    }

    private static String displayName(Path path) {
        Path fileName = path.getFileName();
        return fileName == null ? path.toString() : fileName.toString();
    }
}
