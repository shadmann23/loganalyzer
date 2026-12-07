package logguard;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads real Linux auth logs, e.g. "Dec  1 03:14:22 host sshd[1201]: Failed password for root from 1.2.3.4 port 22 ssh2" */
public class SyslogAuthParser extends LogParser {
    private static final List<String> MONTHS =
            Arrays.asList("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec");

    // classic syslog: "Dec  1 03:14:22 host service[pid]: message"
    private static final Pattern CLASSIC = Pattern.compile(
            "^([A-Z][a-z]{2})\\s+(\\d{1,2})\\s+(\\d{2}):(\\d{2}):(\\d{2})\\s+\\S+\\s+([^\\s:\\[]+)(?:\\[\\d+\\])?:\\s+(.*)$");

    // ISO style: "2026-12-01T03:14:22.123456+06:00 host service[pid]: message"
    private static final Pattern ISO = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2})T(\\d{2}:\\d{2}:\\d{2})\\S*\\s+\\S+\\s+([^\\s:\\[]+)(?:\\[\\d+\\])?:\\s+(.*)$");

    private static final Pattern FAILED = Pattern.compile(
            "Failed \\S+ for (?:invalid user )?(\\S+) from (\\d{1,3}(?:\\.\\d{1,3}){3})");
    private static final Pattern ACCEPTED = Pattern.compile(
            "Accepted \\S+ for (\\S+) from (\\d{1,3}(?:\\.\\d{1,3}){3})");

    @Override
    public LogEntry parseLine(String line) throws InvalidLogFormatException {
        LocalDateTime time;
        String service;
        String message;

        Matcher classic = CLASSIC.matcher(line);
        if (classic.matches()) {
            int month = MONTHS.indexOf(classic.group(1)) + 1;
            if (month == 0) {
                throw new InvalidLogFormatException("Unknown month: " + classic.group(1));
            }
            time = buildTime(month,
                    Integer.parseInt(classic.group(2)),
                    Integer.parseInt(classic.group(3)),
                    Integer.parseInt(classic.group(4)),
                    Integer.parseInt(classic.group(5)));
            service = classic.group(6);
            message = classic.group(7);
        } else {
            Matcher iso = ISO.matcher(line);
            if (!iso.matches()) {
                throw new InvalidLogFormatException("Not a syslog line: " + line);
            }
            time = parseTime(iso.group(1) + " " + iso.group(2));
            service = iso.group(3);
            message = iso.group(4);
        }

        Matcher failed = FAILED.matcher(message);
        if (failed.find()) {
            validateIp(failed.group(2));
            return new LogEntry(time, failed.group(2), failed.group(1), "FAILED", service);
        }
        Matcher accepted = ACCEPTED.matcher(message);
        if (accepted.find()) {
            validateIp(accepted.group(2));
            return new LogEntry(time, accepted.group(2), accepted.group(1), "SUCCESS", service);
        }
        return null;   // valid syslog line, but not a login event (cron, sudo, ...) -> ignored
    }

    /** Syslog has no year, so assume the current year (or last year if that would be in the future). */
    private LocalDateTime buildTime(int month, int day, int hour, int minute, int second)
            throws InvalidLogFormatException {
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime t = LocalDateTime.of(now.getYear(), month, day, hour, minute, second);
            if (t.isAfter(now.plusDays(1))) {
                t = t.minusYears(1);
            }
            return t;
        } catch (DateTimeException e) {
            throw new InvalidLogFormatException("Invalid date/time: " + e.getMessage());
        }
    }

    @Override
    public String getFormatName() {
        return "Linux auth.log (syslog)";
    }
}