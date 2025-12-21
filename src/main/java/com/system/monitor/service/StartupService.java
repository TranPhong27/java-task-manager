package com.system.monitor.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;

public class StartupService {

    public static class StartupEntry {
        public final String name;
        public final String command;
        public final String source;
        public final boolean enabled;

        public StartupEntry(String name, String command, String source, boolean enabled) {
            this.name = name;
            this.command = command;
            this.source = source;
            this.enabled = enabled;
        }
    }

    public List<StartupEntry> getStartupEntries() {
        if (!isWindows()) {
            return List.of();
        }

        List<StartupEntry> list = new ArrayList<>();

        list.addAll(readRegistryRun(
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run",
                "HKCU Run"));
        list.addAll(readRegistryRun(
                "HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Run",
                "HKLM Run"));
        list.addAll(readStartupFolders());

        return list;
    }

    public boolean disable(StartupEntry e) {
        try {
            if (isRegistrySource(e.source)) {
                String key = isHKLM(e.source)
                        ? "HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
                        : "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";

                Process p = new ProcessBuilder(
                        "reg", "delete", key,
                        "/v", e.name,
                        "/f").start();

                return p.waitFor() == 0;
            }

            if (isStartupFolder(e.source)) {
                Path file = Paths.get(e.command);
                if (!Files.exists(file))
                    return false;

                Path disabledDir = file.getParent().resolve("Disabled");
                Files.createDirectories(disabledDir);

                Files.move(
                        file,
                        disabledDir.resolve(file.getFileName()),
                        StandardCopyOption.REPLACE_EXISTING);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public boolean enable(StartupEntry e) {
        try {
            if (isRegistrySource(e.source)) {
                String key = isHKLM(e.source)
                        ? "HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
                        : "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";

                Process p = new ProcessBuilder(
                        "reg", "add", key,
                        "/v", e.name,
                        "/t", "REG_SZ",
                        "/d", e.command,
                        "/f").start();

                return p.waitFor() == 0;
            }

            if (isStartupFolder(e.source)) {
                Path original = Paths.get(e.command);
                Path disabled = original.getParent()
                        .resolve("Disabled")
                        .resolve(original.getFileName());

                if (!Files.exists(disabled))
                    return false;

                Files.move(
                        disabled,
                        original,
                        StandardCopyOption.REPLACE_EXISTING);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private List<StartupEntry> readRegistryRun(String key, String sourceName) {
        List<StartupEntry> out = new ArrayList<>();
        try {
            Process p = new ProcessBuilder("reg", "query", key).start();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));

            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;
                if (line.startsWith("HKEY") || line.startsWith("ERROR"))
                    continue;

                String[] parts = line.split("\\s{2,}");
                if (parts.length >= 3) {
                    String name = parts[0].trim();
                    String cmd = parts[2].trim();
                    out.add(new StartupEntry(name, cmd, sourceName, true));
                }
            }
            br.close();
        } catch (Exception ignored) {
        }
        return out;
    }

    private List<StartupEntry> readStartupFolders() {
        List<StartupEntry> out = new ArrayList<>();
        try {
            String appData = System.getenv("APPDATA");
            String programData = System.getenv("PROGRAMDATA");

            if (appData != null) {
                Path userStartup = Paths.get(
                        appData, "Microsoft", "Windows",
                        "Start Menu", "Programs", "Startup");
                if (Files.exists(userStartup))
                    out.addAll(listFiles(userStartup, "User Startup Folder"));
            }

            if (programData != null) {
                Path allStartup = Paths.get(
                        programData, "Microsoft", "Windows",
                        "Start Menu", "Programs", "Startup");
                if (Files.exists(allStartup))
                    out.addAll(listFiles(allStartup, "All Users Startup Folder"));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private List<StartupEntry> listFiles(Path folder, String source) {
        List<StartupEntry> out = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(folder)) {
            for (Path p : ds) {
                if (Files.isRegularFile(p)) {
                    out.add(new StartupEntry(
                            p.getFileName().toString(),
                            p.toAbsolutePath().toString(),
                            source,
                            true));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private boolean isWindows() {
        return System.getProperty("os.name")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }

    private boolean isRegistrySource(String source) {
        return source.startsWith("HKCU") || source.startsWith("HKLM");
    }

    private boolean isHKLM(String source) {
        return source.startsWith("HKLM");
    }

    private boolean isStartupFolder(String source) {
        return source.contains("Startup Folder");
    }
}