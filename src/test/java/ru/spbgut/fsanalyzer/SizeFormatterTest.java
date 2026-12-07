package ru.spbgut.fsanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.spbgut.fsanalyzer.util.SizeFormatter;

class SizeFormatterTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "0|0 Б",
            "1023|1023 Б",
            "1024|1,00 КБ",
            "1536|1,50 КБ",
            "1048576|1,00 МБ",
            "1073741824|1,00 ГБ"
    })
    void formatsSizes(long bytes, String expected) {
        assertEquals(expected, SizeFormatter.format(bytes));
    }

    @Test
    void rejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class, () -> SizeFormatter.format(-1));
    }
}
