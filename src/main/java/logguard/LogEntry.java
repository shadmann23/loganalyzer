package logguard;

import java.time.LocalDateTime;

public class LogEntry {
    private LocalDateTime timestamp;
    private String ip;
    private String user;
    private String action;   // SUCCESS, FAILED or OTHER
    private String source;   // service name or "METHOD /path"

    public LogEntry(LocalDateTime timestamp, String ip, String user, String action, String source) {
        this.timestamp = timestamp;
        this.ip = ip;
        this.user = user;
        this.action = action;
        this.source = source;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getIp() { return ip; }
    public String getUser() { return user; }
    public String getAction() { return action; }
    public String getSource() { return source; }

    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public void setIp(String ip) { this.ip = ip; }
    public void setUser(String user) { this.user = user; }
    public void setAction(String action) { this.action = action; }
    public void setSource(String source) { this.source = source; }

    @Override
    public String toString() {
        return timestamp + " " + source + " " + action + " user=" + user + " ip=" + ip;
    }
}
