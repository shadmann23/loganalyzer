package logguard;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flags an IP with many failed logins inside a short time window. */
public class BruteForceRule implements DetectionRule {
    private final int threshold;
    private final int windowMinutes;

    public BruteForceRule(int threshold, int windowMinutes) {
        if (threshold < 2) {
            throw new IllegalArgumentException("Threshold must be at least 2.");
        }
        if (windowMinutes < 1) {
            throw new IllegalArgumentException("Window must be at least 1 minute.");
        }
        this.threshold = threshold;
        this.windowMinutes = windowMinutes;
    }

    @Override
    public String getName() {
        return "Brute Force";
    }

    @Override
    public List<SecurityAlert> analyze(List<LogEntry> entries) {
        Map<String, List<LogEntry>> failsByIp = new HashMap<>();
        for (LogEntry e : entries) {
            if (e.getAction().equals("FAILED")) {
                failsByIp.computeIfAbsent(e.getIp(), k -> new ArrayList<>()).add(e);
            }
        }

        List<SecurityAlert> alerts = new ArrayList<>();
        for (Map.Entry<String, List<LogEntry>> item : failsByIp.entrySet()) {
            List<LogEntry> fails = item.getValue();
            fails.sort(Comparator.comparing(LogEntry::getTimestamp));

            // sliding window over the sorted failures
            int left = 0;
            int maxInWindow = 0;
            LocalDateTime firstFlag = null;
            for (int right = 0; right < fails.size(); right++) {
                while (fails.get(right).getTimestamp()
                        .isAfter(fails.get(left).getTimestamp().plusMinutes(windowMinutes))) {
                    left++;
                }
                int count = right - left + 1;
                maxInWindow = Math.max(maxInWindow, count);
                if (count >= threshold && firstFlag == null) {
                    firstFlag = fails.get(right).getTimestamp();
                }
            }

            if (firstFlag != null) {
                Severity severity = maxInWindow >= threshold * 2 ? Severity.CRITICAL : Severity.HIGH;
                String message = maxInWindow + " failed logins within " + windowMinutes
                        + " minute(s), " + fails.size() + " failures in total";
                alerts.add(new SecurityAlert(getName(), severity, item.getKey(), message, firstFlag));
            }
        }
        return alerts;
    }
}