package ru.spbgut.fsanalyzer.util;

import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Форматирование даты создания файла.
 */
public final class TimeFormatter {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private TimeFormatter() {
    }

    /**
     * Преобразует отметку времени в строку по локальному часовому поясу.
     * Начало эпохи (1970-01-01) означает, что файловая система не сообщила дату,
     * поэтому для него возвращается «н/д».
     *
     * @param time отметка времени, может быть {@code null}
     * @return строка вида «05.11.2026 21:30» или «н/д»
     */
    public static String format(FileTime time) {
        if (time == null || time.toMillis() <= 0) {
            return "н/д";
        }
        LocalDateTime local = LocalDateTime.ofInstant(time.toInstant(), ZoneId.systemDefault());
        return FORMAT.format(local);
    }
}
