package logguard;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Creates a demo auth log with attacks and some corrupted lines. */
public class SampleLogGenerator {
    private final Random random = new Random(42);

    public List<String> generateAuthLog() {
        List<String> lines = new ArrayList<>();
        LocalDateTime day = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
        String[] users = {"shadman", "rahim", "nadia", "karim"};

        // normal daytime logins
        for (int i = 0; i < 40; i++) {
            LocalDateTime t = day.withHour(9 + random.nextInt(10))
                    .withMinute(random.nextInt(60)).withSecond(random.nextInt(60));
            lines.add(format(t, "SUCCESS", users[random.nextInt(users.length)], "10.0.0." + (2 + random.nextInt(20))));
        }

        // a few harmless typos (single failures)
        for (int i = 0; i < 5; i++) {
            LocalDateTime t = day.withHour(10 + random.nextInt(6)).withMinute(random.nextInt(60));
            lines.add(format(t, "FAILED", users[random.nextInt(users.length)], "10.0.0." + (2 + random.nextInt(20))));
        }

        // brute force burst: 12 failures, 3 seconds apart
        addBurst(lines, day.withHour(3).withMinute(14), "admin", "192.168.1.45", 12, 3);

        // second attacker (also blacklisted): 7 failures then a successful login
        addBurst(lines, day.withHour(14).withMinute(30), "root", "203.0.113.9", 7, 10);
        lines.add(format(day.withHour(14).withMinute(31).withSecond(10), "SUCCESS", "root", "203.0.113.9"));

        // odd-hour logins
        lines.add(format(day.withHour(2).withMinute(41).withSecond(7), "SUCCESS", "shadman", "10.0.0.7"));
        lines.add(format(day.withHour(23).withMinute(5).withSecond(30), "SUCCESS", "root", "185.220.101.5"));

        // corrupted lines (the parser should skip these)
        lines.add("this line is corrupted");
        lines.add("2026-12-01 25:99:99 sshd FAILED user=bob ip=10.0.0.5");
        lines.add("2026-12-01 10:00:00 sshd FAILED user=bob ip=999.1.1.1");

        return lines;
    }
    public List<String> generateWebLog() {
        List<String> lines = new ArrayList<>();
        LocalDateTime day = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
        String[] pages = {"/home", "/products", "/about", "/contact", "/dashboard"};

        // normal visitors
        for (int i = 0; i < 50; i++) {
            LocalDateTime t = day.withHour(8 + random.nextInt(12))
                    .withMinute(random.nextInt(60)).withSecond(random.nextInt(60));
            lines.add(webLine("10.0.0." + (2 + random.nextInt(20)), t, "GET",
                    pages[random.nextInt(pages.length)], 200));
        }

        // brute force on the login page: 15 failures, 2 seconds apart
        LocalDateTime start = day.withHour(3).withMinute(14);
        for (int i = 0; i < 15; i++) {
            lines.add(webLine("192.168.1.45", start.plusSeconds(i * 2L), "POST", "/login", 401));
        }

        // blacklisted attacker: 6 failures, then a successful login
        LocalDateTime start2 = day.withHour(14).withMinute(30);
        for (int i = 0; i < 6; i++) {
            lines.add(webLine("203.0.113.9", start2.plusSeconds(i * 10L), "POST", "/login", 401));
        }
        lines.add(webLine("203.0.113.9", start2.plusSeconds(60), "POST", "/login", 200));

        // corrupted lines (the parser should skip these)
        lines.add("this is not a valid web log line");
        lines.add("10.0.0.5 2026-12-01 10:00:00 GET /home abc");
        lines.add("999.1.1.1 2026-12-01 10:00:00 GET /home 200");

        return lines;
    }

    private String webLine(String ip, LocalDateTime time, String method, String path, int status) {
        return ip + " " + time.format(LogParser.TIME_FORMAT) + " " + method + " " + path + " " + status;
    }

    private void addBurst(List<String> lines, LocalDateTime start, String user, String ip, int count, int stepSeconds) {
        for (int i = 0; i < count; i++) {
            lines.add(format(start.plusSeconds((long) i * stepSeconds), "FAILED", user, ip));
        }
    }

    private String format(LocalDateTime time, String status, String user, String ip) {
        return time.format(LogParser.TIME_FORMAT) + " sshd " + status + " user=" + user + " ip=" + ip;
    }
}