package ru.spbgut.fsanalyzer.model;

import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/**
 * Сведения об одном элементе файловой системы, отображаемом в таблице-дереве.
 * Для каталогов итоги подсчёта размера появляются позже, когда завершается
 * фоновая задача, поэтому они хранятся в наблюдаемом свойстве {@link #statsProperty()}.
 */
public final class FileNode {

    /** Условное значение размера: итоги ещё вычисляются. */
    public static final long SIZE_COMPUTING = -1;
    /** Условное значение размера: итоги получить нельзя. */
    public static final long SIZE_UNAVAILABLE = -2;
    /** Значение столбца «Владелец», если владельца определить не удалось. */
    public static final String UNKNOWN = "н/д";

    private final Path path;
    private final String name;
    private final NodeType type;
    private final long size;
    private final long allocatedSize;
    private final FileTime created;
    private final String owner;
    private final boolean accessible;
    private final boolean message;
    private final ObjectProperty<DirectoryStats> stats = new SimpleObjectProperty<>();

    /**
     * Создаёт узел с полным набором атрибутов.
     *
     * @param path          путь к элементу
     * @param name          отображаемое имя
     * @param type          тип элемента
     * @param size          логический размер, байт
     * @param allocatedSize оценка размера на диске, байт
     * @param created       дата создания
     * @param owner         владелец
     * @param accessible    удалось ли прочитать атрибуты
     */
    public FileNode(Path path, String name, NodeType type, long size, long allocatedSize,
                    FileTime created, String owner, boolean accessible) {
        this(path, name, type, size, allocatedSize, created, owner, accessible, false);
    }

    private FileNode(Path path, String name, NodeType type, long size, long allocatedSize,
                     FileTime created, String owner, boolean accessible, boolean message) {
        this.path = path;
        this.name = name;
        this.type = type;
        this.size = size;
        this.allocatedSize = allocatedSize;
        this.created = created;
        this.owner = owner;
        this.accessible = accessible;
        this.message = message;
    }

    /**
     * Создаёт узел для элемента, атрибуты которого прочитать не удалось.
     *
     * @param path путь к элементу
     * @param name отображаемое имя
     * @return недоступный узел
     */
    public static FileNode inaccessible(Path path, String name) {
        return new FileNode(path, name, NodeType.OTHER, SIZE_UNAVAILABLE, SIZE_UNAVAILABLE,
                FileTime.fromMillis(0), UNKNOWN, false);
    }

    /**
     * Создаёт служебный узел-сообщение («Загрузка…», «Нет доступа»).
     *
     * @param text текст сообщения
     * @return узел-сообщение
     */
    public static FileNode message(String text) {
        return new FileNode(null, text, NodeType.OTHER, SIZE_UNAVAILABLE, SIZE_UNAVAILABLE,
                FileTime.fromMillis(0), "", true, true);
    }

    public Path getPath() {
        return path;
    }

    public String getName() {
        return name;
    }

    public NodeType getType() {
        return type;
    }

    public FileTime getCreated() {
        return created;
    }

    public String getOwner() {
        return owner;
    }

    public boolean isAccessible() {
        return accessible;
    }

    /**
     * Служебный ли это узел-сообщение.
     *
     * @return {@code true} для «Загрузка…» и сообщений об ошибках
     */
    public boolean isMessage() {
        return message;
    }

    /**
     * Является ли элемент каталогом.
     *
     * @return {@code true} для каталога
     */
    public boolean isDirectory() {
        return type == NodeType.DIRECTORY;
    }

    /**
     * Наблюдаемое свойство с итогами подсчёта (только для каталогов).
     *
     * @return свойство; значение {@code null} означает «ещё вычисляется»
     */
    public ObjectProperty<DirectoryStats> statsProperty() {
        return stats;
    }

    public DirectoryStats getStats() {
        return stats.get();
    }

    public void setStats(DirectoryStats value) {
        stats.set(value);
    }

    /**
     * Логический размер для отображения и сортировки.
     *
     * @return размер в байтах, либо {@link #SIZE_COMPUTING} / {@link #SIZE_UNAVAILABLE}
     */
    public long logicalSizeValue() {
        if (!accessible || message) {
            return SIZE_UNAVAILABLE;
        }
        if (isDirectory()) {
            DirectoryStats s = stats.get();
            if (s == null) {
                return SIZE_COMPUTING;
            }
            return s.isAvailable() ? s.logicalSize() : SIZE_UNAVAILABLE;
        }
        return size;
    }

    /**
     * Размер на диске для отображения и сортировки.
     *
     * @return размер в байтах, либо {@link #SIZE_COMPUTING} / {@link #SIZE_UNAVAILABLE}
     */
    public long allocatedSizeValue() {
        if (!accessible || message) {
            return SIZE_UNAVAILABLE;
        }
        if (isDirectory()) {
            DirectoryStats s = stats.get();
            if (s == null) {
                return SIZE_COMPUTING;
            }
            return s.isAvailable() ? s.allocatedSize() : SIZE_UNAVAILABLE;
        }
        return allocatedSize;
    }

    @Override
    public String toString() {
        return name;
    }
}
