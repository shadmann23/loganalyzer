package logguard;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/** All reading/writing of logs, blacklist and settings lives here. */
public class LogFileHandler {
    private static final String CONFIG_FILE = "config.properties";

    public List<String> readLines(File file) throws LogFileException {
        if (file == null) {
            throw new LogFileException("No file selected.");
        }
        if (!file.exists()) {
            throw new LogFileException("File not found: " + file.getName());
        }
        if (!file.isFile() || !file.canRead()) {
            throw new LogFileException("Cannot read file: " + file.getName());
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new LogFileException("Error while reading " + file.getName() + ": " + e.getMessage(), e);
        }

        if (lines.isEmpty()) {
            throw new LogFileException("The log file is empty: " + file.getName());
        }
        return lines;
    }

    public void writeLines(File file, List<String> lines) throws LogFileException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new LogFileException("Could not write " + file.getName() + ": " + e.getMessage(), e);
        }
    }

    /** Creates a default blacklist file on first run, then loads it. Lines starting with # are ignored. */
    public Set<String> loadBlacklist(File file) throws LogFileException {
        if (!file.exists()) {
            List<String> defaults = new ArrayList<>();
            defaults.add("# One blacklisted IP per line");
            defaults.add("203.0.113.9");
            defaults.add("185.220.101.5");
            defaults.add("45.155.205.233");
            writeLines(file, defaults);
        }

        Set<String> blacklist = new HashSet<>();
        for (String line : readLines(file)) {
            String ip = line.trim();
            if (!ip.isEmpty() && !ip.startsWith("#")) {
                blacklist.add(ip);
            }
        }
        return blacklist;
    }

    public Properties loadSettings() throws LogFileException {
        Properties props = new Properties();
        File file = new File(CONFIG_FILE);
        if (!file.exists()) {
            return props;   // first run: caller uses defaults
        }
        try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            throw new LogFileException("Could not load settings: " + e.getMessage(), e);
        }
        return props;
    }

    public void saveSettings(int threshold, int windowMinutes) throws LogFileException {
        Properties props = new Properties();
        props.setProperty("threshold", String.valueOf(threshold));
        props.setProperty("window", String.valueOf(windowMinutes));
        try (FileWriter writer = new FileWriter(CONFIG_FILE, StandardCharsets.UTF_8)) {
            props.store(writer, "LogGuard settings");
        } catch (IOException e) {
            throw new LogFileException("Could not save settings: " + e.getMessage(), e);
        }
    }
}