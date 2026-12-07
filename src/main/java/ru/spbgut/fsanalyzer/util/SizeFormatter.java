package ru.spbgut.fsanalyzer.util;

import java.util.Locale;

/**
 * Форматирование размера в байтах в удобный вид (Б, КБ, МБ, ГБ, ТБ; основание 1024).
 */
public final class SizeFormatter {

    private static final String[] UNITS = {"Б", "КБ", "МБ", "ГБ", "ТБ", "ПБ"};
    private static final Locale RU = Locale.forLanguageTag("ru-RU");

    private SizeFormatter() {
    }

    /**
     * Преобразует число байтов в строку.
     *
     * @param bytes размер в байтах; отрицательное значение считается ошибкой
     * @return строка вида «1023 Б» или «1,50 МБ»
     * @throws IllegalArgumentException если размер отрицательный
     */
    public static String format(long bytes) {
        if (bytes < 0) {
            throw new IllegalArgumentException("Размер не может быть отрицательным: " + bytes);
        }
        if (bytes < 1024) {
            return bytes + " " + UNITS[0];
        }
        double value = bytes;
        int unit = 0;
        while (value >= 1024 && unit < UNITS.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(RU, "%.2f %s", value, UNITS[unit]);
    }
}
