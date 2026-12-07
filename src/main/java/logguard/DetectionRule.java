package logguard;

import java.util.List;

public interface DetectionRule {
    String getName();

    List<SecurityAlert> analyze(List<LogEntry> entries);
}