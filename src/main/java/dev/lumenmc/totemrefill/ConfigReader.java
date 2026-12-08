package dev.lumenmc.totemrefill;

import com.google.gson.Gson;

import java.nio.file.Files;
import java.nio.file.Path;

/** Parsing apart from {@link Config} so it can be tested without a Fabric loader. */
public final class ConfigReader {
    private static final Gson GSON = new Gson();

    private ConfigReader() {}

    /** Reads the file; a missing file gives the defaults. When it cannot be parsed, {@code broken[0]} is set and the defaults are used. */
    public static Config read(Path path, boolean[] broken) {
        Config c = null;
        try {
            if (Files.exists(path)) c = GSON.fromJson(Files.readString(path), Config.class);
        } catch (Exception e) {
            broken[0] = true;
            System.err.println("[LumenTotemRefill] bad config " + path + ", using defaults and NOT overwriting it (fix or delete it): " + e);
        }
        return c == null ? new Config() : c;
    }
}
