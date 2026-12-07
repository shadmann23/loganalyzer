package logguard;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads real Apache/Nginx access logs (common and combined format). */
public class ApacheLogParser extends LogParser {
    // 1.2.3.4 - - [01/Dec/2026:03:14:22 +0600] "POST /login HTTP/1.1" 401 512 "-" "agent"
    private static final Pattern LINE = Pattern.compile(
            "^(\\S+)\\s+\\S+\\s+(\\S+)\\s+\\[([^\\]]+)\\]\\s+\"(\\S+)\\s+(\\S+)[^\"]*\"\\s+(\\d{3})(?:\\s.*)?$");

    private static final DateTimeFormatter APACHE_TIME =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    @Override
    public LogEntry parseLine(String line) throws InvalidLogFormatException {
        Matcher m = LINE.matcher(line);
        if (!m.matches()) {
            throw new InvalidLogFormatException("Not an access log line: " + line);
        }

        String ip = m.group(1);
        validateIp(ip);

        LocalDateTime time;
        try {
            time = OffsetDateTime.parse(m.group(3), APACHE_TIME).toLocalDateTime();
        } catch (DateTimeParseException e) {
            throw new InvalidLogFormatException("Invalid timestamp: " + m.group(3));
        }

        int status = Integer.parseInt(m.group(6));
        String action;
        if (status == 401 || status == 403) {
            action = "FAILED";
        } else if (status >= 200 && status < 400) {
            action = "SUCCESS";
        } else {
            action = "OTHER";
        }
        return new LogEntry(time, ip, m.group(2), action, m.group(4) + " " + m.group(5));
    }

    @Override
    public String getFormatName() {
        return "Apache/Nginx access log";
    }
}