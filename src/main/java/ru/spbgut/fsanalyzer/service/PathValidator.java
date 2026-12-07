package ru.spbgut.fsanalyzer.service;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Проверка пути, введённого пользователем.
 */
public class PathValidator {

    /**
     * Результат проверки пути.
     *
     * @param valid   путь пригоден для анализа
     * @param message сообщение для пользователя (пустое, если путь корректен)
     * @param path    нормализованный путь (только если {@code valid})
     */
    public record ValidationResult(boolean valid, String message, Path path) {
    }

    /**
     * Проверяет, что строка является существующим доступным каталогом.
     *
     * @param text введённая строка
     * @return результат проверки
     */
    public ValidationResult validate(String text) {
        if (text == null || text.isBlank()) {
            return fail("Укажите путь к каталогу");
        }
        Path path;
        try {
            path = Paths.get(text.trim());
        } catch (InvalidPathException e) {
            return fail("Путь содержит недопустимые символы");
        }
        if (!Files.exists(path)) {
            return fail("Путь не найден: " + path);
        }
        if (!Files.isDirectory(path)) {
            return fail("Укажите каталог, а не файл");
        }
        if (!Files.isReadable(path)) {
            return fail("Нет доступа к каталогу: " + path);
        }
        return new ValidationResult(true, "", path.toAbsolutePath().normalize());
    }

    private static ValidationResult fail(String message) {
        return new ValidationResult(false, message, null);
    }
}
