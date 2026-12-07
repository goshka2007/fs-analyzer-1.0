package ru.spbgut.fsanalyzer.ui;

import java.util.Comparator;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import ru.spbgut.fsanalyzer.model.FileNode;
import ru.spbgut.fsanalyzer.util.SizeFormatter;
import ru.spbgut.fsanalyzer.util.TimeFormatter;

/**
 * Главное окно: панель инструментов, таблица-дерево и строка состояния.
 * Класс только строит элементы и показывает данные; обработка событий – в {@link MainController}.
 */
public class MainView {

    private final TextField pathField = new TextField();
    private final Button browseButton = new Button("Обзор…");
    private final Button analyzeButton = new Button("Анализировать");
    private final Button cancelButton = new Button("Отмена");
    private final ProgressBar progressBar = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final TreeTableView<FileNode> treeTable = new TreeTableView<>();
    private final Label statusLabel = new Label("Готово");

    /**
     * Строит окно.
     *
     * @return корневой элемент сцены
     */
    public Parent build() {
        pathField.setPromptText("Путь к каталогу, например C:\\Users или /home");
        HBox.setHgrow(pathField, Priority.ALWAYS);
        cancelButton.setDisable(true);
        progressBar.setVisible(false);
        progressBar.setPrefWidth(110);

        HBox toolbar = new HBox(8, new Label("Путь:"), pathField, browseButton, analyzeButton, cancelButton, progressBar);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(8));

        treeTable.setShowRoot(true);
        treeTable.setPlaceholder(new Label("Укажите путь и нажмите «Анализировать»"));
        treeTable.getColumns().add(column("Имя", 300, FileNode::getName, Comparator.comparing(FileNode::getName, String.CASE_INSENSITIVE_ORDER)));
        treeTable.getColumns().add(column("Тип", 90, n -> n.isMessage() ? "" : n.getType().getLabel(), Comparator.comparing(n -> n.getType().ordinal())));
        treeTable.getColumns().add(column("Размер", 110, n -> sizeText(n.logicalSizeValue()), Comparator.comparingLong(FileNode::logicalSizeValue)));
        treeTable.getColumns().add(column("На диске", 110, n -> sizeText(n.allocatedSizeValue()), Comparator.comparingLong(FileNode::allocatedSizeValue)));
        treeTable.getColumns().add(column("Дата создания", 140, n -> n.isMessage() ? "" : TimeFormatter.format(n.getCreated()), Comparator.comparing(FileNode::getCreated)));
        treeTable.getColumns().add(column("Владелец", 190, FileNode::getOwner, Comparator.comparing(FileNode::getOwner, String.CASE_INSENSITIVE_ORDER)));

        HBox statusBar = new HBox(statusLabel);
        statusBar.setPadding(new Insets(6, 8, 6, 8));

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setCenter(treeTable);
        root.setBottom(statusBar);
        return root;
    }

    /**
     * Создаёт столбец. Каталоги всегда остаются выше файлов независимо от направления сортировки.
     */
    private TreeTableColumn<FileNode, FileNode> column(String title, double width,
                                                         Function<FileNode, String> text,
                                                         Comparator<FileNode> key) {
        TreeTableColumn<FileNode, FileNode> col = new TreeTableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().getValue()));
        col.setCellFactory(c -> new TreeTableCell<>() {
            @Override
            protected void updateItem(FileNode item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text.apply(item));
            }
        });
        col.setComparator((a, b) -> {
            int dirs = Boolean.compare(!a.isDirectory(), !b.isDirectory());
            if (dirs != 0) {
                // При убывающей сортировке JavaFX инвертирует результат, поэтому компенсируем это здесь.
                return col.getSortType() == TreeTableColumn.SortType.ASCENDING ? dirs : -dirs;
            }
            return key.compare(a, b);
        });
        return col;
    }

    private static String sizeText(long value) {
        if (value == FileNode.SIZE_COMPUTING) {
            return "вычисляется…";
        }
        if (value == FileNode.SIZE_UNAVAILABLE) {
            return "н/д";
        }
        return SizeFormatter.format(value);
    }

    /** Показывает новое дерево. */
    public void setRoot(TreeItem<FileNode> root) {
        treeTable.setRoot(root);
    }

    /** Перерисовывает таблицу после обновления итогов в узлах. */
    public void refresh() {
        treeTable.refresh();
    }

    /** Показывает окно с сообщением об ошибке. */
    public void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setHeaderText(null);
        alert.setTitle("Анализатор файловой системы");
        alert.showAndWait();
    }

    /** Выводит текст в строке состояния. */
    public void setStatus(String text) {
        statusLabel.setText(text);
    }

    /** Включает или выключает индикатор выполнения и кнопку «Отмена». */
    public void setBusy(boolean busy) {
        progressBar.setVisible(busy);
        cancelButton.setDisable(!busy);
    }

    public String getPath() {
        return pathField.getText();
    }

    public void setPath(String path) {
        pathField.setText(path);
    }

    /** Назначает действие кнопке «Обзор…». */
    public void onBrowse(Runnable action) {
        browseButton.setOnAction(e -> action.run());
    }

    /** Назначает действие кнопке «Анализировать» и клавише Enter в поле пути. */
    public void onAnalyze(Runnable action) {
        analyzeButton.setOnAction(e -> action.run());
        pathField.setOnAction(e -> action.run());
    }

    /** Назначает действие кнопке «Отмена». */
    public void onCancel(Runnable action) {
        cancelButton.setOnAction(e -> action.run());
    }
}
