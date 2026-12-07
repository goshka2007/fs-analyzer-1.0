package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.spbgut.fsanalyzer.service.PathValidator;

class PathValidatorTest {

    private final PathValidator validator = new PathValidator();

    @Test
    void emptyAndBlankAndNullAreRejected() {
        assertFalse(validator.validate("").valid());
        assertFalse(validator.validate("   ").valid());
        assertFalse(validator.validate(null).valid());
        assertTrue(validator.validate("").message().startsWith("Укажите путь"));
    }

    @Test
    void invalidCharactersAreRejected() {
        // символ NUL недопустим в пути на всех платформах
        PathValidator.ValidationResult r = validator.validate("a\0b");
        assertFalse(r.valid());
        assertTrue(r.message().contains("недопустимые"));
    }

    @Test
    void missingPathIsRejected(@TempDir Path dir) {
        PathValidator.ValidationResult r = validator.validate(dir.resolve("no-such").toString());
        assertFalse(r.valid());
        assertTrue(r.message().startsWith("Путь не найден"));
    }

    @Test
    void filePathIsRejected(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("a.txt"), "x");
        PathValidator.ValidationResult r = validator.validate(file.toString());
        assertFalse(r.valid());
        assertTrue(r.message().startsWith("Укажите каталог"));
    }

    @Test
    void existingDirectoryIsAccepted(@TempDir Path dir) {
        PathValidator.ValidationResult r = validator.validate("  " + dir + "  ");
        assertTrue(r.valid());
        assertEquals("", r.message());
        assertEquals(dir.toAbsolutePath().normalize(), r.path());
    }
}
