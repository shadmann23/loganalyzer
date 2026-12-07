package logguard;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.image.ImageView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public class DashboardController {

    /** Everything the background analysis hands back to the UI. */
    private static class AnalysisResult {
        final List<LogEntry> entries;
        final List<SecurityAlert> alerts;
        final AnalysisSummary summary;
        final int ignored;
        final String format;

        AnalysisResult(List<LogEntry> entries, List<SecurityAlert> alerts,
                       AnalysisSummary summary, int ignored, String format) {
            this.entries = entries;
            this.alerts = alerts;
            this.summary = summary;
            this.ignored = ignored;
            this.format = format;
        }
    }

    private final Stage stage;
    private final LogFileHandler fileHandler = new LogFileHandler();
    private final ReportExporter exporter = new ReportExporter();
    private final AlertManager alertManager = new AlertManager();
    private final AnalysisEngine engine = new AnalysisEngine();
    private final SampleLogGenerator sampleGenerator = new SampleLogGenerator();

    private File currentLogFile;
    private AnalysisSummary lastSummary;
    private List<LogEntry> lastEntries = new ArrayList<>();

    private final TableView<SecurityAlert> table = new TableView<>();
    private final PieChart pieChart = new PieChart();
    private final BarChart<String, Number> barChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final LineChart<String, Number> timelineChart = new LineChart<>(new CategoryAxis(), new NumberAxis());
    private final ComboBox<String> formatBox = new ComboBox<>();
    private final ComboBox<String> filterBox = new ComboBox<>();
    private final TextField searchField = new TextField();
    private final TextArea detailArea = new TextArea();
    private final Spinner<Integer> thresholdSpinner = new Spinner<>(2, 50, 5);
    private final Spinner<Integer> windowSpinner = new Spinner<>(1, 60, 2);
    private final Button analyzeButton = new Button("Analyze");
    private final ProgressIndicator progress = new ProgressIndicator();

    private final Label fileLabel = new Label(
            "No log file loaded. Use Load Log, drag a file into this window, or generate a sample.");
    private final Label statusLabel = new Label("Ready");
    private final Label countLabel = new Label("");
    private final Label parsedValue = new Label();
    private final Label skippedValue = new Label();
    private final Label alertsValue = new Label();
    private final Label criticalValue = new Label();
    private final Label highValue = new Label();
    private final Label mediumValue = new Label();

    public DashboardController(Stage stage) {
        this.stage = stage;
    }

    public BorderPane buildView() {
        loadSavedSettings();

        BorderPane root = new BorderPane();

        VBox controls = new VBox(12, buildToolbar(), buildCards());
        controls.setPadding(new Insets(14, 16, 8, 16));
        root.setTop(new VBox(buildHeader(), controls));

        SplitPane center = buildCenter();
        BorderPane.setMargin(center, new Insets(0, 16, 12, 16));
        root.setCenter(center);
        root.setBottom(buildStatusBar());

        // drag and drop a log file onto the window
        root.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) {
                e.acceptTransferModes(TransferMode.COPY);
            }
            e.consume();
        });
        root.setOnDragDropped(e -> {
            List<File> files = e.getDragboard().getFiles();
            if (files != null && !files.isEmpty()) {
                setLogFile(files.get(0));
            }
            e.setDropCompleted(true);
            e.consume();
        });
        return root;
    }

    // ---------------------------------------------------------------- UI building

    private HBox buildHeader() {
        ImageView logo = new ImageView(AppIcon.create(96));
        logo.setFitWidth(44);
        logo.setFitHeight(44);

        Label title = new Label("LogGuard");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Log Analyzer & Intrusion Detector");
        subtitle.getStyleClass().add("app-subtitle");

        HBox header = new HBox(14, logo, new VBox(2, title, subtitle));
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private VBox buildToolbar() {
        Button loadButton = new Button("Load Log...");
        loadButton.getStyleClass().add("ghost-button");
        loadButton.setOnAction(e -> chooseLogFile());

        Button sampleButton = new Button("Generate Sample Log");
        sampleButton.getStyleClass().add("ghost-button");
        sampleButton.setOnAction(e -> generateSample());

        formatBox.getItems().setAll(ParserFactory.formatNames());
        formatBox.setValue(ParserFactory.AUTO);
        formatBox.setPrefWidth(230);

        thresholdSpinner.setEditable(true);
        thresholdSpinner.setPrefWidth(80);
        commitOnFocusLost(thresholdSpinner);
        windowSpinner.setEditable(true);
        windowSpinner.setPrefWidth(80);
        commitOnFocusLost(windowSpinner);

        analyzeButton.getStyleClass().add("primary-button");
        analyzeButton.setOnAction(e -> runAnalysis());

        Button exportButton = new Button("Export Report...");
        exportButton.getStyleClass().add("ghost-button");
        exportButton.setOnAction(e -> exportReport());

        FlowPane row = new FlowPane(12, 8, loadButton, sampleButton,
                labeled("Format", formatBox),
                labeled("Failed logins", thresholdSpinner),
                labeled("Window (min)", windowSpinner),
                analyzeButton, exportButton);
        row.setAlignment(Pos.CENTER_LEFT);

        fileLabel.getStyleClass().add("hint");
        VBox box = new VBox(8, row, fileLabel);
        box.getStyleClass().add("card");
        return box;
    }

    private HBox buildCards() {
        return new HBox(12,
                makeCard("ENTRIES PARSED", parsedValue, null),
                makeCard("MALFORMED SKIPPED", skippedValue, null),
                makeCard("TOTAL ALERTS", alertsValue, null),
                makeCard("CRITICAL", criticalValue, "value-critical"),
                makeCard("HIGH", highValue, "value-high"),
                makeCard("MEDIUM", mediumValue, "value-medium"));
    }

    private VBox makeCard(String title, Label value, String colorClass) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");
        value.setText("0");
        value.getStyleClass().add("card-value");
        if (colorClass != null) {
            value.getStyleClass().add(colorClass);
        }
        VBox card = new VBox(2, titleLabel, value);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private SplitPane buildCenter() {
        SplitPane split = new SplitPane(buildTablePane(), buildChartPane());
        split.setDividerPositions(0.58);
        return split;
    }

    private VBox buildTablePane() {
        searchField.setPromptText("Search IP, rule or text...");
        searchField.setPrefWidth(240);
        searchField.textProperty().addListener((obs, oldText, newText) -> refreshTable());

        filterBox.getItems().setAll("All", "CRITICAL", "HIGH", "MEDIUM", "LOW");
        filterBox.setValue("All");
        filterBox.setOnAction(e -> refreshTable());

        countLabel.getStyleClass().add("hint");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox filterBar = new HBox(10, searchField, labeled("Severity", filterBox), spacer, countLabel);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        TableColumn<SecurityAlert, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTimestamp().format(LogParser.TIME_FORMAT)));
        timeCol.setPrefWidth(140);

        TableColumn<SecurityAlert, String> severityCol = new TableColumn<>("Severity");
        severityCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSeverity().name()));
        severityCol.setPrefWidth(90);
        severityCol.setCellFactory(col -> new TableCell<SecurityAlert, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", "badge-" + item.toLowerCase());
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        TableColumn<SecurityAlert, String> ruleCol = new TableColumn<>("Rule");
        ruleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRuleName()));
        ruleCol.setPrefWidth(120);

        TableColumn<SecurityAlert, String> ipCol = new TableColumn<>("IP Address");
        ipCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getIp()));
        ipCol.setPrefWidth(120);

        TableColumn<SecurityAlert, String> messageCol = new TableColumn<>("Details");
        messageCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMessage()));
        messageCol.setPrefWidth(320);

        table.getColumns().addAll(timeCol, severityCol, ruleCol, ipCol, messageCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No alerts yet. Load a log and click Analyze."));
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldItem, item) -> showDetails(item));

        detailArea.setEditable(false);
        detailArea.setWrapText(true);
        detailArea.setPrefRowCount(6);
        detailArea.getStyleClass().add("detail-box");
        detailArea.setPromptText("Select an alert to see its details and a recommended action.");

        VBox box = new VBox(10, filterBar, table, detailArea);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getStyleClass().add("card");
        return box;
    }

    private TabPane buildChartPane() {
        pieChart.setTitle("Alerts by Severity");
        pieChart.setLegendVisible(false);
        pieChart.setMinHeight(250);

        barChart.setTitle("Top Failed-Login IPs");
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);

        VBox overview = new VBox(10, pieChart, barChart);
        VBox.setVgrow(pieChart, Priority.ALWAYS);
        VBox.setVgrow(barChart, Priority.ALWAYS);
        Tab overviewTab = new Tab("Overview", overview);
        overviewTab.setClosable(false);

        timelineChart.setTitle("Activity by Hour of Day");
        timelineChart.setCreateSymbols(false);
        timelineChart.setAnimated(false);
        timelineChart.getXAxis().setLabel("Hour of day");
        timelineChart.getYAxis().setLabel("Events");
        Tab timelineTab = new Tab("Timeline", timelineChart);
        timelineTab.setClosable(false);

        return new TabPane(overviewTab, timelineTab);
    }

    private HBox buildStatusBar() {
        progress.setPrefSize(16, 16);
        progress.setVisible(false);
        statusLabel.getStyleClass().add("status-label");
        HBox bar = new HBox(10, progress, statusLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private HBox labeled(String text, Node control) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        HBox box = new HBox(6, label, control);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** An editable spinner only applies typed text on Enter; this also applies it when focus leaves. */
    private void commitOnFocusLost(Spinner<Integer> spinner) {
        spinner.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    spinner.increment(0);
                } catch (NumberFormatException ex) {
                    spinner.getEditor().setText(String.valueOf(spinner.getValue()));
                }
            }
        });
    }

    // ---------------------------------------------------------------- actions

    private void chooseLogFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select log file");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("All files", "*.*"),
                new FileChooser.ExtensionFilter("Log files", "*.log", "*.txt"));
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            setLogFile(file);
        }
    }

    private void setLogFile(File file) {
        currentLogFile = file;
        fileLabel.setText("Log file: " + file.getAbsolutePath());
        setStatus("Loaded " + file.getName() + ". Click Analyze.");
    }

    private void generateSample() {
        boolean web = new WebLogParser().getFormatName().equals(formatBox.getValue());
        File file = new File(web ? "sample_web.log" : "sample_auth.log");
        try {
            fileHandler.writeLines(file, web
                    ? sampleGenerator.generateWebLog()
                    : sampleGenerator.generateAuthLog());
            formatBox.setValue(web ? new WebLogParser().getFormatName() : new AuthLogParser().getFormatName());
            setLogFile(file);
            setStatus("Sample " + (web ? "web" : "auth") + " log created. Click Analyze.");
        } catch (LogFileException ex) {
            showError("Sample log error", ex.getMessage());
        }
    }

    private void runAnalysis() {
        if (currentLogFile == null) {
            showError("No file", "Please load or generate a log file first.");
            return;
        }
        final File logFile = currentLogFile;
        final String format = formatBox.getValue();
        final int threshold = thresholdSpinner.getValue();
        final int window = windowSpinner.getValue();

        Task<AnalysisResult> task = new Task<AnalysisResult>() {
            @Override
            protected AnalysisResult call() throws Exception {
                fileHandler.saveSettings(threshold, window);

                List<String> lines = fileHandler.readLines(logFile);
                LogParser parser = ParserFactory.create(format, lines);   // polymorphism
                List<LogEntry> entries = parser.parseAll(lines);
                if (entries.isEmpty()) {
                    throw new LogFileException("No valid log lines found. Check the selected format.");
                }

                Set<String> blacklist = fileHandler.loadBlacklist(new File("blacklist.txt"));
                engine.clearRules();
                engine.addRule(new BruteForceRule(threshold, window));
                engine.addRule(new OddHourLoginRule(8, 20));
                engine.addRule(new BlacklistedIPRule(blacklist));
                engine.addRule(new SuspiciousPathRule());

                List<SecurityAlert> alerts = engine.run(entries);
                AnalysisSummary summary = new AnalysisSummary(entries.size(), parser.getSkippedLines(), alerts);
                return new AnalysisResult(entries, alerts, summary, parser.getIgnoredLines(), parser.getFormatName());
            }
        };

        task.setOnRunning(e -> {
            setBusy(true);
            setStatus("Analyzing " + logFile.getName() + "...");
        });
        task.setOnSucceeded(e -> {
            setBusy(false);
            showResult(task.getValue());
        });
        task.setOnFailed(e -> {
            setBusy(false);
            Throwable ex = task.getException();
            String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            showError(ex instanceof LogFileException ? "File error" : "Analysis error", message);
        });

        Thread thread = new Thread(task, "analysis-thread");
        thread.setDaemon(true);
        thread.start();
    }

    private void showResult(AnalysisResult result) {
        alertManager.setAlerts(result.alerts);
        lastEntries = result.entries;
        lastSummary = result.summary;

        updateCards(result.summary);
        refreshTable();
        refreshCharts();
        detailArea.clear();

        setStatus("Format: " + result.format
                + "   |   Parsed " + result.summary.getTotalEntries() + " entries"
                + "   |   Ignored " + result.ignored + " unrelated lines"
                + "   |   Skipped " + result.summary.getSkippedLines() + " malformed lines"
                + "   |   " + result.summary.getTotalAlerts() + " alerts");
    }

    private void exportReport() {
        if (alertManager.isEmpty() || lastSummary == null) {
            showError("Nothing to export", "Run an analysis that produces alerts first.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report");
        chooser.setInitialFileName("alert_report.csv");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("CSV file", "*.csv"),
                new FileChooser.ExtensionFilter("Text report", "*.txt"));
        File file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        try {
            exporter.export(file, alertManager.getAll(), lastSummary);
            setStatus("Report saved: " + file.getName());
        } catch (LogFileException ex) {
            showError("Export error", ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- refreshing the view

    private void updateCards(AnalysisSummary s) {
        parsedValue.setText(String.valueOf(s.getTotalEntries()));
        skippedValue.setText(String.valueOf(s.getSkippedLines()));
        alertsValue.setText(String.valueOf(s.getTotalAlerts()));
        criticalValue.setText(String.valueOf(s.getSeverityCounts().get(Severity.CRITICAL)));
        highValue.setText(String.valueOf(s.getSeverityCounts().get(Severity.HIGH)));
        mediumValue.setText(String.valueOf(s.getSeverityCounts().get(Severity.MEDIUM)));
    }

    private void refreshTable() {
        String selected = filterBox.getValue();
        Severity severity = (selected == null || selected.equals("All")) ? null : Severity.valueOf(selected);
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        List<SecurityAlert> shown = new ArrayList<>();
        for (SecurityAlert a : alertManager.filterBySeverity(severity)) {
            if (query.isEmpty()
                    || a.getIp().toLowerCase().contains(query)
                    || a.getRuleName().toLowerCase().contains(query)
                    || a.getMessage().toLowerCase().contains(query)) {
                shown.add(a);
            }
        }
        table.setItems(FXCollections.observableArrayList(shown));
        countLabel.setText(shown.size() + " alert(s) shown");
    }

    private void showDetails(SecurityAlert a) {
        if (a == null) {
            detailArea.clear();
            return;
        }
        detailArea.setText(
                "Rule:       " + a.getRuleName() + "\n"
                        + "Severity:   " + a.getSeverity() + "\n"
                        + "Source IP:  " + a.getIp() + "\n"
                        + "First seen: " + a.getTimestamp().format(LogParser.TIME_FORMAT) + "\n"
                        + "Details:    " + a.getMessage() + "\n\n"
                        + "Recommended action: " + recommendation(a.getRuleName()));
    }

    private String recommendation(String ruleName) {
        switch (ruleName) {
            case "Brute Force":
                return "Block the IP at the firewall, enforce strong passwords or key-based login, and enable account lockout.";
            case "Odd-Hour Login":
                return "Confirm with the account owner that this login was legitimate and review what the session did.";
            case "Blacklisted IP":
                return "Keep the IP blocked and review any account that logged in from it.";
            case "Suspicious Path":
                return "Review the requests, block the source if it keeps probing, and make sure sensitive paths are not exposed.";
            default:
                return "Review the related log lines.";
        }
    }

    private void refreshCharts() {
        if (lastSummary == null) {
            return;
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (Map.Entry<Severity, Long> e : lastSummary.getSeverityCounts().entrySet()) {
            if (e.getValue() > 0) {
                pieData.add(new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue()));
            }
        }
        pieChart.setData(pieData);
        Platform.runLater(() -> {
            for (PieChart.Data d : pieData) {
                if (d.getNode() != null) {
                    d.getNode().setStyle("-fx-pie-color: " + severityColor(d.getName()) + ";");
                }
            }
        });

        XYChart.Series<String, Number> topIps = new XYChart.Series<>();
        for (Map.Entry<String, Long> e : engine.topFailedIps(lastEntries, 5).entrySet()) {
            topIps.getData().add(new XYChart.Data<String, Number>(e.getKey(), e.getValue()));
        }
        barChart.getData().clear();
        barChart.getData().add(topIps);

        long[] failedPerHour = engine.hourlyCounts(lastEntries, "FAILED");
        long[] successPerHour = engine.hourlyCounts(lastEntries, "SUCCESS");
        XYChart.Series<String, Number> failed = new XYChart.Series<>();
        failed.setName("Failed");
        XYChart.Series<String, Number> success = new XYChart.Series<>();
        success.setName("Success");
        for (int hour = 0; hour < 24; hour++) {
            String label = String.format("%02d", hour);
            failed.getData().add(new XYChart.Data<String, Number>(label, failedPerHour[hour]));
            success.getData().add(new XYChart.Data<String, Number>(label, successPerHour[hour]));
        }
        timelineChart.getData().clear();
        timelineChart.getData().add(failed);
        timelineChart.getData().add(success);
    }

    private String severityColor(String label) {
        if (label.startsWith("CRITICAL")) {
            return "#ef4444";
        }
        if (label.startsWith("HIGH")) {
            return "#f97316";
        }
        if (label.startsWith("MEDIUM")) {
            return "#eab308";
        }
        return "#22c55e";
    }

    // ---------------------------------------------------------------- helpers

    private void loadSavedSettings() {
        try {
            Properties p = fileHandler.loadSettings();
            thresholdSpinner.getValueFactory().setValue(readInt(p, "threshold", 5, 2, 50));
            windowSpinner.getValueFactory().setValue(readInt(p, "window", 2, 1, 60));
        } catch (LogFileException ex) {
            setStatus("Using default settings: " + ex.getMessage());
        }
    }

    private int readInt(Properties p, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(p.getProperty(key));
            return Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        analyzeButton.setDisable(busy);
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (stage.getScene() != null) {
            alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
        }
        alert.showAndWait();
        setStatus("Error: " + message);
    }
}