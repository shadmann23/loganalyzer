package logguard;

import java.util.ArrayList;
import java.util.List;

/** Encapsulates the alert list; outside code only gets copies. */
public class AlertManager {
    private final List<SecurityAlert> alerts = new ArrayList<>();

    public void setAlerts(List<SecurityAlert> newAlerts) {
        alerts.clear();
        alerts.addAll(newAlerts);
    }

    public List<SecurityAlert> getAll() {
        return new ArrayList<>(alerts);
    }

    /** Pass null to get every alert. */
    public List<SecurityAlert> filterBySeverity(Severity severity) {
        if (severity == null) {
            return getAll();
        }
        List<SecurityAlert> result = new ArrayList<>();
        for (SecurityAlert a : alerts) {
            if (a.getSeverity() == severity) {
                result.add(a);
            }
        }
        return result;
    }

    public boolean isEmpty() {
        return alerts.isEmpty();
    }

    public void clear() {
        alerts.clear();
    }
}