package logguard;

import java.time.LocalDateTime;

/** Format: 2026-12-01 03:14:22 sshd FAILED user=admin ip=192.168.1.45 */
public class AuthLogParser extends LogParser {

    @Override
    public LogEntry parseLine(String line) throws InvalidLogFormatException {
        String[] p = line.split("\\s+");
        if (p.length < 6) {
            throw new InvalidLogFormatException("Expected 6 fields: " + line);
        }
        LocalDateTime time = parseTime(p[0] + " " + p[1]);
        String status = p[3].toUpperCase();
        if (!status.equals("FAILED") && !status.equals("SUCCESS")) {
            throw new InvalidLogFormatException("Unknown status: " + p[3]);
        }
        if (!p[4].startsWith("user=") || !p[5].startsWith("ip=")) {
            throw new InvalidLogFormatException("Missing user= or ip= field: " + line);
        }
        String user = p[4].substring(5);
        String ip = p[5].substring(3);
        validateIp(ip);
        return new LogEntry(time, ip, user, status, p[2]);
    }

    @Override
    public String getFormatName() {
        return "Auth log (SSH)";
    }
}