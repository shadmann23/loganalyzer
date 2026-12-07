package logguard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flags IPs that request paths commonly used for scanning or attacks. */
public class SuspiciousPathRule implements DetectionRule {
    private static final String[] SIGNATURES = {
            "/.env", "/.git", "wp-login", "xmlrpc.php", "phpmyadmin", "/etc/passwd",
            "../", "%2e%2e", "union select", "union%20select", "<script", "/cgi-bin/"
    };

    @Override
    public String getName() {
        return "Suspicious Path";
    }

    @Override
    public List<SecurityAlert> analyze(List<LogEntry> entries) {
        Map<String, List<LogEntry>> hitsByIp = new HashMap<>();
        for (LogEntry e : entries) {
            String source = e.getSource().toLowerCase();
            if (!source.contains("/")) {
                continue;   // auth logs have no request path
            }
            for (String signature : SIGNATURES) {
                if (source.contains(signature)) {
                    hitsByIp.computeIfAbsent(e.getIp(), k -> new ArrayList<>()).add(e);
                    break;
                }
            }
        }

        List<SecurityAlert> alerts = new ArrayList<>();
        for (Map.Entry<String, List<LogEntry>> item : hitsByIp.entrySet()) {
            List<LogEntry> hits = item.getValue();
            LogEntry first = hits.stream()
                    .min(Comparator.comparing(LogEntry::getTimestamp))
                    .orElseThrow();
            Severity severity = hits.size() >= 5 ? Severity.HIGH : Severity.MEDIUM;
            String message = hits.size() + " probing request(s), for example: " + first.getSource();
            alerts.add(new SecurityAlert(getName(), severity, item.getKey(), message, first.getTimestamp()));
        }
        return alerts;
    }
}