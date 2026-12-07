package logguard;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Flags any activity from IPs listed in the blacklist file. */
public class BlacklistedIPRule implements DetectionRule {
    private final Set<String> blacklist;

    public BlacklistedIPRule(Set<String> blacklist) {
        this.blacklist = blacklist;
    }

    @Override
    public String getName() {
        return "Blacklisted IP";
    }

    @Override
    public List<SecurityAlert> analyze(List<LogEntry> entries) {
        Map<String, List<LogEntry>> hitsByIp = new HashMap<>();
        for (LogEntry e : entries) {
            if (blacklist.contains(e.getIp())) {
                hitsByIp.computeIfAbsent(e.getIp(), k -> new ArrayList<>()).add(e);
            }
        }

        List<SecurityAlert> alerts = new ArrayList<>();
        for (Map.Entry<String, List<LogEntry>> item : hitsByIp.entrySet()) {
            List<LogEntry> hits = item.getValue();
            boolean anySuccess = hits.stream().anyMatch(h -> h.getAction().equals("SUCCESS"));
            LocalDateTime first = hits.stream()
                    .map(LogEntry::getTimestamp)
                    .min(Comparator.naturalOrder())
                    .orElseThrow();

            Severity severity = anySuccess ? Severity.CRITICAL : Severity.HIGH;
            String message = "Blacklisted IP made " + hits.size() + " request(s)"
                    + (anySuccess ? " including a SUCCESSFUL login" : "");
            alerts.add(new SecurityAlert(getName(), severity, item.getKey(), message, first));
        }
        return alerts;
    }
}