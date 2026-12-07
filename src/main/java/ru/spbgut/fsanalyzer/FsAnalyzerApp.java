package ru.spbgut.fsanalyzer;

import java.util.List;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.fsanalyzer.ui.MainController;
import ru.spbgut.fsanalyzer.ui.MainView;

/**
 * Приложение JavaFX «Анализатор файловой системы».
 * Если в командной строке передан путь, анализ запускается сразу после открытия окна.
 */
public class FsAnalyzerApp extends Application {

    private static final Logger log = LogManager.getLogger(FsAnalyzerApp.class);

    private MainController controller;

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                log.error("Необработанное исключение в потоке {}", thread.getName(), error));

        MainView view = new MainView();
        controller = new MainController(stage, view);
        stage.setTitle("Анализатор файловой системы");
        stage.setScene(new Scene(view.build(), 1000, 650));
        stage.show();
        log.info("Приложение запущено");

        List<String> args = getParameters().getRaw();
        if (!args.isEmpty()) {
            view.setPath(args.get(0));
            controller.onAnalyze();
        }
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
    }
}
