package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import ru.spbgut.fsanalyzer.util.TimeFormatter;

class TimeFormatterTest {

    @Test
    void formatsDateInLocalZone() {
        FileTime time = FileTime.from(LocalDateTime.of(2026, 11, 5, 21, 30).atZone(ZoneId.systemDefault()).toInstant());
        assertEquals("05.11.2026 21:30", TimeFormatter.format(time));
    }

    @Test
    void epochAndNullMeanUnknown() {
        assertEquals("н/д", TimeFormatter.format(FileTime.fromMillis(0)));
        assertEquals("н/д", TimeFormatter.format(null));
    }
}
