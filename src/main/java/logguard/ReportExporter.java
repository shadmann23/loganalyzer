package logguard;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

public class ReportExporter {

    /** Chooses CSV or plain text from the file extension. */
    public void export(File file, List<SecurityAlert> alerts, AnalysisSummary summary) throws LogFileException {
        if (file.getName().toLowerCase().endsWith(".csv")) {
            exportCsv(file, alerts);
        } else {
            exportText(file, alerts, summary);
        }
    }

    public void exportCsv(File file, List<SecurityAlert> alerts) throws LogFileException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write("Time,Severity,Rule,IP,Message");
            writer.newLine();
            for (SecurityAlert a : alerts) {
                writer.write(a.getTimestamp().format(LogParser.TIME_FORMAT) + ","
                        + a.getSeverity() + ","
                        + quote(a.getRuleName()) + ","
                        + a.getIp() + ","
                        + quote(a.getMessage()));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new LogFileException("Could not export CSV: " + e.getMessage(), e);
        }
    }

    public void exportText(File file, List<SecurityAlert> alerts, AnalysisSummary summary) throws LogFileException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write("LOGGUARD SECURITY REPORT");
            writer.newLine();
            writer.write("Generated: " + LocalDateTime.now().format(LogParser.TIME_FORMAT));
            writer.newLine();
            writer.write("Log entries parsed: " + summary.getTotalEntries()
                    + " | Skipped lines: " + summary.getSkippedLines()
                    + " | Alerts: " + summary.getTotalAlerts());
            writer.newLine();
            for (Severity s : Severity.values()) {
                writer.write("  " + s + ": " + summary.getSeverityCounts().get(s));
                writer.newLine();
            }
            writer.write("------------------------------------------------------------");
            writer.newLine();
            for (SecurityAlert a : alerts) {
                writer.write("[" + a.getSeverity() + "] " + a.getTimestamp().format(LogParser.TIME_FORMAT)
                        + " | " + a.getRuleName() + " | " + a.getIp() + " | " + a.getMessage());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new LogFileException("Could not export report: " + e.getMessage(), e);
        }
    }

    private String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}