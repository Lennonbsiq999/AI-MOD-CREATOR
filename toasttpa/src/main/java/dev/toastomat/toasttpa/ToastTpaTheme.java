package dev.toastomat.toasttpa;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class ToastTpaTheme {
    public enum Preset {
        SUNSET(0xFFFF9142, "toasttpa.design.theme.sunset"),
        OCEAN(0xFF55B8FF, "toasttpa.design.theme.ocean"),
        AMETHYST(0xFFB69CFF, "toasttpa.design.theme.amethyst"),
        MINT(0xFF63D6AE, "toasttpa.design.theme.mint"),
        ROSE(0xFFFF7F9D, "toasttpa.design.theme.rose");

        private final int color;
        private final String translationKey;

        Preset(int color, String translationKey) {
            this.color = color;
            this.translationKey = translationKey;
        }

        public int color() {
            return color;
        }

        public String translationKey() {
            return translationKey;
        }
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("toasttpa-design.txt");

    private static Preset preset = Preset.SUNSET;
    private static Integer customAccent;
    private static int opacity = 1;
    private static boolean compact;

    private ToastTpaTheme() {}

    public static void load() {
        preset = Preset.SUNSET;
        customAccent = null;
        opacity = 1;
        compact = false;

        if (!Files.exists(FILE)) return;

        try {
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                int separator = line.indexOf('=');
                if (separator < 0) continue;

                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();

                try {
                    switch (key) {
                        case "preset" -> preset = Preset.valueOf(value.toUpperCase(Locale.ROOT));
                        case "custom" -> customAccent = value.equalsIgnoreCase("none")
                                ? null : (int) (0xFF000000L | Long.parseLong(value.replace("#", ""), 16));
                        case "opacity" -> opacity = Math.max(0, Math.min(2, Integer.parseInt(value)));
                        case "compact" -> compact = Boolean.parseBoolean(value);
                    }
                } catch (IllegalArgumentException ignored) {
                    // Ignore one malformed setting and keep the remaining defaults.
                }
            }
        } catch (IOException exception) {
            System.err.println("[ToastTPA] Could not load design settings: " + exception.getMessage());
        }
    }

    public static void save() {
        List<String> lines = List.of(
                "preset=" + preset.name(),
                "custom=" + (customAccent == null ? "none" : String.format(Locale.ROOT, "%06X", customAccent & 0xFFFFFF)),
                "opacity=" + opacity,
                "compact=" + compact
        );

        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[ToastTPA] Could not save design settings: " + exception.getMessage());
        }
    }

    public static int getAccent() {
        return customAccent == null ? preset.color() : customAccent;
    }

    public static String getAccentHex() {
        return String.format(Locale.ROOT, "%06X", getAccent() & 0xFFFFFF);
    }

    public static String getPresetTranslationKey() {
        return preset.translationKey();
    }

    public static Preset getPreset() {
        return preset;
    }

    public static void setPreset(Preset value) {
        preset = value;
        customAccent = null;
        save();
    }

    public static boolean setCustomAccent(int rgb) {
        if ((rgb & 0xFF000000) != 0) return false;
        customAccent = 0xFF000000 | (rgb & 0xFFFFFF);
        save();
        return true;
    }

    public static void resetCustomAccent() {
        customAccent = null;
        save();
    }

    public static int getPanelColor() {
        int[] alpha = {0xD8, 0xE9, 0xF5};
        return (alpha[opacity] << 24) | 0x000D121B;
    }

    public static int getHeaderColor() {
        return 0xF4192331;
    }

    public static int getSurfaceColor() {
        return 0xE8151E2B;
    }

    public static int getRowColor() {
        return 0xFF202B39;
    }

    public static int getActiveRowColor() {
        return (0x35 << 24) | (getAccent() & 0x00FFFFFF);
    }

    public static int getAccentBorder() {
        return 0xB0000000 | (getAccent() & 0x00FFFFFF);
    }

    public static int getOpacity() {
        return opacity;
    }

    public static void cycleOpacity() {
        opacity = (opacity + 1) % 3;
        save();
    }

    public static boolean isCompact() {
        return compact;
    }

    public static void toggleCompact() {
        compact = !compact;
        save();
    }

    public static void reset() {
        preset = Preset.SUNSET;
        customAccent = null;
        opacity = 1;
        compact = false;
        save();
    }
}
