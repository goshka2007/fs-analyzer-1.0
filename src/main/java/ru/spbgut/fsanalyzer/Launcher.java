package ru.spbgut.fsanalyzer;

import javafx.application.Application;

/**
 * Точка входа. Класс намеренно не наследует {@link Application}: если главный класс JAR
 * наследует Application, запуск командой {@code java -jar} завершается ошибкой
 * «JavaFX runtime components are missing».
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Запускает приложение.
     *
     * @param args необязательный первый аргумент – каталог для немедленного анализа
     */
    public static void main(String[] args) {
        Application.launch(FsAnalyzerApp.class, args);
    }
}
