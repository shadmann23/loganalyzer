package logguard;

import java.util.ArrayList;
import java.util.List;

/** Factory: creates the right parser from a format name, or detects it from the file content. */
public class ParserFactory {
    public static final String AUTO = "Auto-detect";

    private static List<LogParser> createAll() {
        List<LogParser> parsers = new ArrayList<>();
        parsers.add(new AuthLogParser());
        parsers.add(new WebLogParser());
        parsers.add(new SyslogAuthParser());
        parsers.add(new ApacheLogParser());
        return parsers;
    }

    public static List<String> formatNames() {
        List<String> names = new ArrayList<>();
        names.add(AUTO);
        for (LogParser parser : createAll()) {
            names.add(parser.getFormatName());
        }
        return names;
    }

    public static LogParser create(String formatName, List<String> lines) throws LogFileException {
        List<LogParser> all = createAll();

        if (!AUTO.equals(formatName)) {
            for (LogParser parser : all) {
                if (parser.getFormatName().equals(formatName)) {
                    return parser;
                }
            }
            throw new LogFileException("Unknown log format: " + formatName);
        }

        LogParser best = null;
        int bestScore = 0;
        for (LogParser parser : all) {
            int score = score(parser, lines);
            if (score > bestScore) {
                best = parser;
                bestScore = score;
            }
        }
        if (best == null) {
            throw new LogFileException("Could not detect the log format. Please choose a format manually.");
        }
        return best;
    }

    /** Counts how many of the first 200 lines this parser understands. */
    private static int score(LogParser parser, List<String> lines) {
        int score = 0;
        int checked = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            if (checked++ >= 200) {
                break;
            }
            try {
                if (parser.parseLine(line.trim()) != null) {
                    score++;
                }
            } catch (InvalidLogFormatException e) {
                // this line does not match this parser
            }
        }
        return score;
    }
}
