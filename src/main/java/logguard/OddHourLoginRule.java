package logguard;

import java.util.ArrayList;
import java.util.List;

/** Flags successful logins outside normal working hours. */
public class OddHourLoginRule implements DetectionRule {
    private final int workStartHour;
    private final int workEndHour;

    public OddHourLoginRule(int workStartHour, int workEndHour) {
        this.workStartHour = workStartHour;
        this.workEndHour = workEndHour;
    }

    @Override
    public String getName() {
        return "Odd-Hour Login";
    }

    @Override
    public List<SecurityAlert> analyze(List<LogEntry> entries) {
        List<SecurityAlert> alerts = new ArrayList<>();
        for (LogEntry e : entries) {
            if (!e.getAction().equals("SUCCESS") || e.getUser().equals("-")) {
                continue;
            }
            int hour = e.getTimestamp().getHour();
            if (hour < workStartHour || hour >= workEndHour) {
                String message = "Successful login by '" + e.getUser() + "' at "
                        + e.getTimestamp().toLocalTime() + " (outside " + workStartHour + ":00-" + workEndHour + ":00)";
                alerts.add(new SecurityAlert(getName(), Severity.MEDIUM, e.getIp(), message, e.getTimestamp()));
            }
        }
        return alerts;
    }
}