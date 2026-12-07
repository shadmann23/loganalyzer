package logguard;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public abstract class LogParser {
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int skippedLines = 0;   // malformed lines
    private int ignoredLines = 0;   // valid lines that are not relevant (e.g. cron)

    /** Returns an entry, or null when the line is valid but not relevant. */
    public abstract LogEntry parseLine(String line) throws InvalidLogFormatException;

    public abstract String getFormatName();

    /** Shared logic: malformed lines are skipped and counted, not fatal. */
    public List<LogEntry> parseAll(List<String> lines) {
        List<LogEntry> entries = new ArrayList<>();
        skippedLines = 0;
        ignoredLines = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            try {
                LogEntry entry = parseLine(line.trim());
                if (entry == null) {
                    ignoredLines++;
                } else {
                    entries.add(entry);
                }
            } catch (InvalidLogFormatException e) {
                skippedLines++;
            }
        }
        return entries;
    }

    public int getSkippedLines() {
        return skippedLines;
    }

    public int getIgnoredLines() {
        return ignoredLines;
    }

    protected LocalDateTime parseTime(String text) throws InvalidLogFormatException {
        try {
            return LocalDateTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new InvalidLogFormatException("Invalid timestamp: " + text);
        }
    }

    protected void validateIp(String ip) throws InvalidLogFormatException {
        if (!ip.matches("(\\d{1,3}\\.){3}\\d{1,3}")) {
            throw new InvalidLogFormatException("Invalid IP address: " + ip);
        }
        for (String part : ip.split("\\.")) {
            if (Integer.parseInt(part) > 255) {
                throw new InvalidLogFormatException("Invalid IP address: " + ip);
            }
        }
    }
}