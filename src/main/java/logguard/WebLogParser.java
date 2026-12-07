package logguard;

import java.time.LocalDateTime;

/** Format: 192.168.1.45 2026-12-01 03:14:22 POST /login 401 */
public class WebLogParser extends LogParser {

    @Override
    public LogEntry parseLine(String line) throws InvalidLogFormatException {
        String[] p = line.split("\\s+");
        if (p.length < 6) {
            throw new InvalidLogFormatException("Expected 6 fields: " + line);
        }
        validateIp(p[0]);
        LocalDateTime time = parseTime(p[1] + " " + p[2]);

        int status;
        try {
            status = Integer.parseInt(p[5]);
        } catch (NumberFormatException e) {
            throw new InvalidLogFormatException("Bad status code: " + p[5]);
        }

        String action;
        if (status == 401 || status == 403) {
            action = "FAILED";
        } else if (status >= 200 && status < 400) {
            action = "SUCCESS";
        } else {
            action = "OTHER";
        }
        return new LogEntry(time, p[0], "-", action, p[3] + " " + p[4]);
    }

    @Override
    public String getFormatName() {
        return "Web access log";
    }
}