package logguard;

import java.time.LocalDateTime;

public class SecurityAlert {
    private String ruleName;
    private Severity severity;
    private String ip;
    private String message;
    private LocalDateTime timestamp;

    public SecurityAlert(String ruleName, Severity severity, String ip, String message, LocalDateTime timestamp) {
        this.ruleName = ruleName;
        this.severity = severity;
        this.ip = ip;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getRuleName() { return ruleName; }
    public Severity getSeverity() { return severity; }
    public String getIp() { return ip; }
    public String getMessage() { return message; }
    public LocalDateTime getTimestamp() { return timestamp; }

    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public void setIp(String ip) { this.ip = ip; }
    public void setMessage(String message) { this.message = message; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
