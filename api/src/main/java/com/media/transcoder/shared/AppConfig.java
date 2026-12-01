package com.media.transcoder.shared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record AppConfig(int port, Path dataDir, String ffmpeg, String ffprobe,
                        long maxUploadBytes, int maxVideoSeconds, int maxQueueSize, int maxInputHeight) {
    public static AppConfig fromEnvironment() {
        return new AppConfig(integer("PORT", 8080), Path.of(value("TRANSCODER_DATA_DIR", "data")),
                value("FFMPEG_BIN", tool("ffmpeg")), value("FFPROBE_BIN", tool("ffprobe")),
                longValue("MAX_UPLOAD_BYTES", 500L * 1024 * 1024), integer("MAX_VIDEO_SECONDS", 10 * 60),
                integer("MAX_QUEUE_SIZE", 10), integer("MAX_INPUT_HEIGHT", 4320));
    }
    // Usa o binário em tools/<pasta>/bin quando existir (Run do VS Code não depende do PATH).
    private static String tool(String name) {
        String exe = name + (System.getProperty("os.name", "").toLowerCase().contains("win") ? ".exe" : "");
        Path toolsDir = Path.of("tools");
        if (Files.isDirectory(toolsDir)) {
            try (var dirs = Files.list(toolsDir)) {
                var found = dirs.map(dir -> dir.resolve("bin").resolve(exe)).filter(Files::isRegularFile).findFirst();
                if (found.isPresent()) return found.get().toAbsolutePath().toString();
            } catch (IOException ignored) { }
        }
        return name;
    }
    private static String value(String key, String fallback) { return System.getenv().getOrDefault(key, fallback); }
    private static int integer(String key, int fallback) { return Integer.parseInt(value(key, Integer.toString(fallback))); }
    private static long longValue(String key, long fallback) { return Long.parseLong(value(key, Long.toString(fallback))); }
}
