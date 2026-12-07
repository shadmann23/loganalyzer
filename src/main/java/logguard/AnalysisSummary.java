package logguard;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class AnalysisSummary {
    private final int totalEntries;
    private final int skippedLines;
    private final int totalAlerts;
    private final Map<Severity, Long> severityCounts = new EnumMap<>(Severity.class);

    public AnalysisSummary(int totalEntries, int skippedLines, List<SecurityAlert> alerts) {
        this.totalEntries = totalEntries;
        this.skippedLines = skippedLines;
        this.totalAlerts = alerts.size();
        for (Severity s : Severity.values()) {
            severityCounts.put(s, 0L);
        }
        for (SecurityAlert a : alerts) {
            severityCounts.merge(a.getSeverity(), 1L, Long::sum);
        }
    }

    public int getTotalEntries() { return totalEntries; }
    public int getSkippedLines() { return skippedLines; }
    public int getTotalAlerts() { return totalAlerts; }
    public Map<Severity, Long> getSeverityCounts() { return severityCounts; }
}