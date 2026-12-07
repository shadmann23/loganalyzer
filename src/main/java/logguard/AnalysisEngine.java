package logguard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds the detection rules and runs them. It only knows the DetectionRule interface. */
public class AnalysisEngine {
    private final List<DetectionRule> rules = new ArrayList<>();

    public void addRule(DetectionRule rule) {
        rules.add(rule);
    }

    public void clearRules() {
        rules.clear();
    }

    public List<DetectionRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    public List<SecurityAlert> run(List<LogEntry> entries) {
        List<SecurityAlert> all = new ArrayList<>();
        for (DetectionRule rule : rules) {          // polymorphism: each rule behaves differently
            all.addAll(rule.analyze(entries));
        }
        all.sort(Comparator.comparing(SecurityAlert::getSeverity, Comparator.reverseOrder())
                .thenComparing(SecurityAlert::getTimestamp));
        return all;
    }

    public Map<String, Long> topFailedIps(List<LogEntry> entries, int limit) {
        Map<String, Long> counts = new HashMap<>();
        for (LogEntry e : entries) {
            if ("FAILED".equals(e.getAction())) {
                counts.merge(e.getIp(), 1L, Long::sum);
            }
        }
        Map<String, Long> top = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit)
                .forEach(e -> top.put(e.getKey(), e.getValue()));
        return top;
    }

    public long[] hourlyCounts(List<LogEntry> entries, String action) {
        long[] counts = new long[24];
        for (LogEntry e : entries) {
            if (action.equals(e.getAction())) {
                counts[e.getTimestamp().getHour()]++;
            }
        }
        return counts;
    }
}