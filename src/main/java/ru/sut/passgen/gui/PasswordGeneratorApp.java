package ru.sut.passgen.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.passgen.BenchmarkResult;
import ru.sut.passgen.BenchmarkService;
import ru.sut.passgen.Complexity;
import ru.sut.passgen.FileExporter;
import ru.sut.passgen.Language;
import ru.sut.passgen.PasswordAnalyzer;
import ru.sut.passgen.PasswordConfig;
import ru.sut.passgen.PasswordGenerator;
import ru.sut.passgen.PasswordStats;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Окно приложения на JavaFX. Две вкладки: генерация пароля и замер времени генерации.
 */
public class PasswordGeneratorApp extends Application {

    private static final Logger log = LogManager.getLogger(PasswordGeneratorApp.class);

    /** Столько символов показываем в текстовом поле, остальное можно сохранить в файл или скопировать. */
    private static final int MAX_SHOWN_CHARS = 5000;

    private final PasswordGenerator generator = new PasswordGenerator();
    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();
    private final BenchmarkService benchmarkService = new BenchmarkService(generator);

    private Stage stage;
    private String lastPassword = "";

    // вкладка генерации
    private Spinner<Integer> lengthSpinner;
    private final Map<Language, CheckBox> languageBoxes = new EnumMap<>(Language.class);
    private CheckBox lowerBox;
    private CheckBox upperBox;
    private TextField digitsField;
    private TextField specialField;
    private TextArea passwordArea;
    private Label infoLabel;

    // вкладка замеров
    private Spinner<Integer> repeatsSpinner;
    private Button benchButton;
    private Label benchStatus;
    private TableView<BenchmarkResult> resultTable;
    private final Map<Complexity, XYChart.Series<Number, Number>> seriesByComplexity = new EnumMap<>(Complexity.class);

    /**
     * Запускает JavaFX-приложение. Вынесено в отдельный метод, чтобы Main не зависел от JavaFX,
     * пока окно не нужно.
     *
     * @param args аргументы командной строки
     */
    public static void launchGui(String[] args) {
        launch(PasswordGeneratorApp.class, args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;

        TabPane tabs = new TabPane(
                new Tab("Генерация", buildGeneratorPane()),
                new Tab("Время генерации", buildBenchmarkPane()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        stage.setTitle("Генератор паролей");
        stage.setScene(new Scene(tabs, 800, 620));
        stage.show();
    }

    // ---------- вкладка "Генерация" ----------

    /**
     * Собирает вкладку генерации пароля.
     *
     * @return готовая панель вкладки
     */
    private VBox buildGeneratorPane() {
        lengthSpinner = new Spinner<>(PasswordConfig.MIN_LENGTH, PasswordConfig.MAX_LENGTH, 16);
        lengthSpinner.setEditable(true);

        HBox languageRow = new HBox(12);
        for (Language language : Language.values()) {
            CheckBox box = new CheckBox(language.getTitle());
            box.setSelected(language == Language.ENGLISH);
            languageBoxes.put(language, box);
            languageRow.getChildren().add(box);
        }

        lowerBox = new CheckBox("Строчные буквы");
        lowerBox.setSelected(true);
        upperBox = new CheckBox("Заглавные буквы");
        upperBox.setSelected(true);

        digitsField = new TextField(PasswordConfig.DEFAULT_DIGITS);
        specialField = new TextField(PasswordConfig.DEFAULT_SPECIAL);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Длина пароля:"), lengthSpinner);
        form.addRow(1, new Label("Языки:"), languageRow);
        form.addRow(2, new Label("Регистр:"), new HBox(12, lowerBox, upperBox));
        form.addRow(3, new Label("Цифры (пусто - без цифр):"), digitsField);
        form.addRow(4, new Label("Спецсимволы (пусто - без них):"), specialField);

        Button generateButton = new Button("Сгенерировать");
        generateButton.setOnAction(event -> onGenerate());
        Button copyButton = new Button("Копировать");
        copyButton.setOnAction(event -> onCopy());
        Button saveButton = new Button("Сохранить в файл...");
        saveButton.setOnAction(event -> onSavePassword());

        passwordArea = new TextArea();
        passwordArea.setEditable(false);
        passwordArea.setWrapText(true);
        passwordArea.setStyle("-fx-font-family: monospace;");
        VBox.setVgrow(passwordArea, Priority.ALWAYS);

        infoLabel = new Label("Задайте параметры и нажмите «Сгенерировать»");

        VBox root = new VBox(12, form, new HBox(10, generateButton, copyButton, saveButton), passwordArea, infoLabel);
        root.setPadding(new Insets(15));
        return root;
    }

    /**
     * Обработчик кнопки "Сгенерировать": читает параметры, создаёт пароль и показывает его.
     */
    private void onGenerate() {
        try {
            PasswordConfig config = readConfig();
            lastPassword = generator.generate(config);
            showPassword(config);
        } catch (IllegalArgumentException e) {
            log.warn("Неверные параметры в окне: {}", e.getMessage());
            showError(e.getMessage());
        }
    }

    /**
     * Собирает конфигурацию из элементов формы.
     *
     * @return конфигурация пароля
     * @throws IllegalArgumentException если параметры введены неверно
     */
    private PasswordConfig readConfig() {
        List<Language> chosen = languageBoxes.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        return PasswordConfig.builder()
                .length(readLength())
                .languages(chosen)
                .lowerCase(lowerBox.isSelected())
                .upperCase(upperBox.isSelected())
                .digits(digitsField.getText().trim())
                .specialChars(specialField.getText().trim())
                .build();
    }

    /**
     * Длину читаем прямо из текстового поля спиннера, иначе введённое вручную число
     * не попадёт в значение, пока пользователь не нажмёт Enter.
     */
    private int readLength() {
        String text = lengthSpinner.getEditor().getText().trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Длина пароля должна быть целым числом, а введено: " + text);
        }
    }

    /**
     * Показывает пароль и его характеристики в окне.
     *
     * @param config параметры, по которым создан пароль
     */
    private void showPassword(PasswordConfig config) {
        boolean tooLong = lastPassword.length() > MAX_SHOWN_CHARS;
        passwordArea.setText(tooLong ? lastPassword.substring(0, MAX_SHOWN_CHARS) : lastPassword);

        PasswordStats stats = analyzer.analyze(lastPassword, config.getAlphabetSize());
        String info = String.format("Длина: %d, алфавит: %d символов, энтропия: %.1f бит (%s)",
                stats.length(), config.getAlphabetSize(), stats.entropyBits(),
                PasswordAnalyzer.describeStrength(stats.entropyBits()));
        if (tooLong) {
            info += ". Показаны первые " + MAX_SHOWN_CHARS + " символов, весь пароль есть в буфере и файле.";
        }
        infoLabel.setText(info);
    }

    /**
     * Копирует последний созданный пароль в буфер обмена.
     */
    private void onCopy() {
        if (lastPassword.isEmpty()) {
            showError("Сначала сгенерируйте пароль");
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(lastPassword);
        Clipboard.getSystemClipboard().setContent(content);
        infoLabel.setText("Пароль скопирован в буфер обмена");
    }

    /**
     * Сохраняет последний пароль в файл, который выберет пользователь.
     */
    private void onSavePassword() {
        if (lastPassword.isEmpty()) {
            showError("Сначала сгенерируйте пароль");
            return;
        }
        File file = chooseFileToSave("password.txt");
        if (file == null) {
            return;
        }
        try {
            FileExporter.savePassword(lastPassword, file.toPath());
            infoLabel.setText("Пароль сохранён: " + file.getName());
        } catch (IOException e) {
            log.error("Не удалось сохранить пароль", e);
            showError("Не удалось сохранить файл: " + e.getMessage());
        }
    }

    // ---------- вкладка "Время генерации" ----------

    /**
     * Собирает вкладку с расчётом времени генерации.
     *
     * @return готовая панель вкладки
     */
    private VBox buildBenchmarkPane() {
        repeatsSpinner = new Spinner<>(1, 20, 3);
        benchButton = new Button("Запустить расчёт");
        benchButton.setOnAction(event -> startBenchmark());
        Button csvButton = new Button("Сохранить в CSV...");
        csvButton.setOnAction(event -> onSaveCsv());
        benchStatus = new Label("Длины паролей: от 10 000 до 1 000 000 символов");

        resultTable = buildResultTable();
        resultTable.setPrefHeight(220);

        HBox controls = new HBox(10, new Label("Повторов:"), repeatsSpinner, benchButton, csvButton);
        VBox root = new VBox(12, controls, benchStatus, resultTable, buildChart());
        root.setPadding(new Insets(15));
        return root;
    }

    /**
     * Создаёт таблицу результатов замера.
     *
     * @return пустая таблица с колонками
     */
    private TableView<BenchmarkResult> buildResultTable() {
        TableView<BenchmarkResult> table = new TableView<>();
        table.getColumns().add(column("Сложность", r -> r.complexity().getTitle()));
        table.getColumns().add(column("Длина", r -> String.valueOf(r.length())));
        table.getColumns().add(column("Алфавит", r -> String.valueOf(r.alphabetSize())));
        table.getColumns().add(column("Время, мс", r -> String.format("%.2f", r.avgMillis())));
        table.getColumns().add(column("Энтропия, бит", r -> String.format("%.0f", r.entropyBits())));
        return table;
    }

    /**
     * Создаёт текстовую колонку таблицы.
     *
     * @param title  заголовок колонки
     * @param getter функция, которая достаёт значение из результата
     * @return колонка таблицы
     */
    private TableColumn<BenchmarkResult, String> column(String title, Function<BenchmarkResult, String> getter) {
        TableColumn<BenchmarkResult, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
        column.setPrefWidth(130);
        return column;
    }

    /**
     * Создаёт график времени генерации: по одной линии на каждый уровень сложности.
     *
     * @return пустой график
     */
    private LineChart<Number, Number> buildChart() {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Длина пароля, символов");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Время, мс");

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setAnimated(false);
        chart.setTitle("Время генерации пароля");
        VBox.setVgrow(chart, Priority.ALWAYS);

        for (Complexity complexity : Complexity.values()) {
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            series.setName(complexity.getTitle());
            seriesByComplexity.put(complexity, series);
            chart.getData().add(series);
        }
        return chart;
    }

    /**
     * Запускает замеры в отдельном потоке и по мере готовности добавляет результаты в таблицу и график.
     */
    private void startBenchmark() {
        int repeats = repeatsSpinner.getValue();
        resultTable.getItems().clear();
        seriesByComplexity.values().forEach(series -> series.getData().clear());
        benchButton.setDisable(true);
        benchStatus.setText("Идёт расчёт, подождите...");

        // замеры идут в отдельном потоке, чтобы окно не зависало
        Task<List<BenchmarkResult>> task = new Task<>() {
            @Override
            protected List<BenchmarkResult> call() {
                return benchmarkService.run(BenchmarkService.DEFAULT_LENGTHS, repeats,
                        result -> Platform.runLater(() -> addResult(result)));
            }
        };
        task.setOnSucceeded(event -> {
            benchButton.setDisable(false);
            benchStatus.setText("Расчёт завершён");
        });
        task.setOnFailed(event -> {
            benchButton.setDisable(false);
            benchStatus.setText("Расчёт не удался, подробности в логе");
            log.error("Ошибка при замере времени", task.getException());
        });

        Thread thread = new Thread(task, "benchmark-thread");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Добавляет один результат в таблицу и на график.
     *
     * @param result готовый замер
     */
    private void addResult(BenchmarkResult result) {
        resultTable.getItems().add(result);
        XYChart.Data<Number, Number> point = new XYChart.Data<>(result.length(), result.avgMillis());
        seriesByComplexity.get(result.complexity()).getData().add(point);
    }

    /**
     * Сохраняет таблицу результатов в CSV-файл.
     */
    private void onSaveCsv() {
        if (resultTable.getItems().isEmpty()) {
            showError("Сначала запустите расчёт");
            return;
        }
        File file = chooseFileToSave("benchmark.csv");
        if (file == null) {
            return;
        }
        try {
            FileExporter.saveBenchmarkCsv(resultTable.getItems(), file.toPath());
            benchStatus.setText("Результаты сохранены: " + file.getName());
        } catch (IOException e) {
            log.error("Не удалось сохранить CSV", e);
            showError("Не удалось сохранить файл: " + e.getMessage());
        }
    }

    // ---------- общие вещи ----------

    /**
     * Открывает диалог сохранения файла.
     *
     * @param defaultName имя файла по умолчанию
     * @return выбранный файл или null, если пользователь отменил выбор
     */
    private File chooseFileToSave(String defaultName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить как");
        chooser.setInitialFileName(defaultName);
        return chooser.showSaveDialog(stage);
    }

    /**
     * Показывает окно с сообщением об ошибке.
     *
     * @param message текст сообщения
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
