package com.cyberday1.starforge.common;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/** Client preference: draw the floating stars. A small file, read at startup. */
public final class StarSetting {
    public static final String FILE = "starforge_enchanting-client.properties";
    private static final String KEY = "table_stars";
    static final String DEFAULT = "# Starforge Enchanting: client settings. Read when the game starts.\n"
        + "\n"
        + "# Nether stars floating above the table: true or false.\n"
        + KEY + "=true\n";

    // The mod loading thread publishes the preference to the renderer.
    private static volatile boolean on = true;

    private StarSetting() {}

    public static boolean on() {
        return on;
    }

    /** A missing file is created so it can be edited; an unreadable one is left alone. */
    public static void load(Path configDir) {
        Path file = configDir.resolve(FILE);
        boolean enabled = true;
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(configDir);
                Files.writeString(file, DEFAULT, StandardOpenOption.CREATE_NEW);
            } else {
                enabled = parse(Files.readString(file));
            }
        } catch (IOException | SecurityException e) {
            LogUtils.getLogger().warn("Could not load {}. Leaving table stars enabled.", file, e);
        }
        on = enabled;
    }

    /** Last matching line wins; only false, off or no turns it off. */
    public static boolean parse(String text) {
        boolean value = true;
        for (String line : text.split("\\R")) {
            String[] kv = line.strip().split("\\s*[=:]\\s*", 2);
            if (kv.length == 2 && KEY.equalsIgnoreCase(kv[0])) {
                value = switch (kv[1].strip().toLowerCase(Locale.ROOT)) {
                    case "false", "off", "no" -> false;
                    default -> true;
                };
            }
        }
        return value;
    }
}
