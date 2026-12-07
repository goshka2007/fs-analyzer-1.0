package ru.spbgut.fsanalyzer.model;

/**
 * Тип элемента файловой системы.
 */
public enum NodeType {
    /** Каталог. */
    DIRECTORY("Каталог"),
    /** Обычный файл. */
    FILE("Файл"),
    /** Символьная ссылка. */
    SYMLINK("Ссылка"),
    /** Прочий элемент (устройство, канал, точка повторной обработки и т. п.). */
    OTHER("Другое");

    private final String label;

    NodeType(String label) {
        this.label = label;
    }

    /**
     * Возвращает название типа для отображения пользователю.
     *
     * @return название типа на русском языке
     */
    public String getLabel() {
        return label;
    }
}
