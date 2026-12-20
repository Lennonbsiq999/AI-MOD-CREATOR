package dev.toastomat.toasttpa;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class ToastTpaTheme {
    public enum Preset {
        SUNSET(0xFFFF9142, 0xFF101820, 0xFFF1F4F8, "toasttpa.design.theme.sunset"),
        OCEAN(0xFF55B8FF, 0xFF0B1620, 0xFFF1F7FC, "toasttpa.design.theme.ocean"),
        AMETHYST(0xFFB69CFF, 0xFF171322, 0xFFF6F1FF, "toasttpa.design.theme.amethyst"),
        MINT(0xFF63D6AE, 0xFF0E1B18, 0xFFEFFFF8, "toasttpa.design.theme.mint"),
        ROSE(0xFFFF7F9D, 0xFF21141B, 0xFFFFF1F5, "toasttpa.design.theme.rose"),
        AMOLED(0xFFF5F5F5, 0xFF050505, 0xFFF5F5F5, "toasttpa.design.theme.amoled"),
        GLASS(0xFF8ED9FF, 0xFF12202B, 0xFFF1FAFF, "toasttpa.design.theme.glass"),
        NEON(0xFFDD5CFF, 0xFF12091D, 0xFFFFF3FF, "toasttpa.design.theme.neon"),
        CHRISTMAS(0xFF63D99A, 0xFF101B18, 0xFFF1FFF5, "toasttpa.design.theme.christmas"),
        TOAST(0xFFFFB35C, 0xFF21170F, 0xFFFFF7EB, "toasttpa.design.theme.toast");

        private final int accent;
        private final int background;
        private final int text;
        private final String translationKey;

        Preset(int accent, int background, int text, String translationKey) {
            this.accent = accent;
            this.background = background;
            this.text = text;
            this.translationKey = translationKey;
        }

        public int color() { return accent; }
        public String translationKey() { return translationKey; }
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("toasttpa-design.txt");
    private static Preset preset = Preset.SUNSET;
    private static Integer customAccent;
    private static Integer customBackground;
    private static Integer customText;
    private static int opacity = 1;
    private static boolean compact;
    private static boolean gradient;
    private static boolean rgb;
    private static int scale = 100;
    private static String savedThemeCode = "";
    private static volatile boolean remoteHeads;
    private static boolean motion = true;
    private static final Map<String, String> profiles = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    private ToastTpaTheme() {}

    public static void load() {
        preset = Preset.SUNSET;
        customAccent = null;
        customBackground = null;
        customText = null;
        opacity = 1;
        compact = false;
        gradient = true;
        rgb = false;
        scale = 100;
        savedThemeCode = "";
        remoteHeads = false;
        motion = true;
        profiles.clear();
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
                        case "custom" -> customAccent = parseColorOrNone(value);
                        case "background" -> customBackground = parseColorOrNone(value);
                        case "text" -> customText = parseColorOrNone(value);
                        case "opacity" -> opacity = clamp(Integer.parseInt(value), 0, 2);
                        case "compact" -> compact = Boolean.parseBoolean(value);
                        case "gradient" -> gradient = Boolean.parseBoolean(value);
                        case "rgb" -> rgb = Boolean.parseBoolean(value);
                        case "scale" -> scale = clamp(Integer.parseInt(value), 80, 120);
                        case "saved" -> savedThemeCode = value;
                        case "remoteHeads" -> remoteHeads = Boolean.parseBoolean(value);
                        case "motion" -> motion = Boolean.parseBoolean(value);
                        case "profile" -> {
                            int split = value.indexOf(':');
                            if (split > 0 && profiles.size() < 20) {
                                String name = new String(Base64.getUrlDecoder().decode(value.substring(0, split)), StandardCharsets.UTF_8);
                                String code = value.substring(split + 1);
                                if (validProfileName(name) && decodeCode(code, false)) profiles.put(name, code);
                            }
                        }
                    }
                } catch (IllegalArgumentException ignored) {
                    // A damaged line should not prevent the rest of the settings from loading.
                }
            }
        } catch (IOException exception) {
            System.err.println("[ToastTPA] Could not load design settings: " + exception.getMessage());
        }
        if (profiles.isEmpty() && decodeCode(savedThemeCode, false)) {
            profiles.put("Saved theme", savedThemeCode);
            save();
        }
    }

    public static void save() {
        List<String> lines = new ArrayList<>(List.of(
                "preset=" + preset.name(),
                "custom=" + colorOrNone(customAccent),
                "background=" + colorOrNone(customBackground),
                "text=" + colorOrNone(customText),
                "opacity=" + opacity,
                "compact=" + compact,
                "gradient=" + gradient,
                "rgb=" + rgb,
                "scale=" + scale,
                "saved=" + savedThemeCode,
                "remoteHeads=" + remoteHeads,
                "motion=" + motion
        ));
        profiles.forEach((name, code) -> lines.add("profile=" +
                Base64.getUrlEncoder().withoutPadding().encodeToString(name.getBytes(StandardCharsets.UTF_8)) + ":" + code));
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[ToastTPA] Could not save design settings: " + exception.getMessage());
        }
    }

    private static String colorOrNone(Integer color) {
        return color == null ? "none" : String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }

    private static Integer parseColorOrNone(String value) {
        if (value.equalsIgnoreCase("none")) return null;
        String hex = value.replace("#", "");
        if (!hex.matches("[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("Invalid color");
        return (int) (0xFF000000L | Long.parseLong(hex, 16));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static Preset getPreset() { return preset; }
    public static String getPresetTranslationKey() { return preset.translationKey; }
    public static int getAccent() { return customAccent == null ? preset.accent : customAccent; }
    public static int getBackgroundRgb() { return customBackground == null ? preset.background : customBackground; }
    public static int getTextColor() { return customText == null ? preset.text : customText; }
    public static int getMutedColor() { return blend(getTextColor(), getBackgroundRgb(), 0.35f); }
    public static String getAccentHex() { return hex(getAccent()); }
    public static String getBackgroundHex() { return hex(getBackgroundRgb()); }
    public static String getTextHex() { return hex(getTextColor()); }
    public static boolean hasSavedTheme() { return !savedThemeCode.isBlank(); }
    public static boolean remoteHeadsEnabled() { return remoteHeads; }
    public static boolean motionEnabled() { return motion; }
    public static void toggleMotion() { motion = !motion; save(); }
    public static void toggleRemoteHeads() {
        remoteHeads = !remoteHeads;
        if (!remoteHeads) ToastTpaHeads.clear();
        save();
    }

    public static List<String> profileNames() { return List.copyOf(profiles.keySet()); }
    public static boolean hasProfile(String name) { return profiles.containsKey(name); }
    private static boolean validProfileName(String name) {
        return name != null && name.matches("[\\p{L}\\p{N} _-]{1,24}") && !name.isBlank();
    }
    public static boolean saveProfile(String name) {
        if (!validProfileName(name) || (!profiles.containsKey(name) && profiles.size() >= 20)) return false;
        profiles.put(name, exportCode());
        save();
        return true;
    }
    public static boolean loadProfile(String name) {
        return importCode(profiles.get(name));
    }
    public static void deleteProfile(String name) {
        profiles.remove(name);
        save();
    }

    private static String hex(int color) { return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF); }

    public static void setPreset(Preset value) {
        preset = value;
        customAccent = null;
        customBackground = null;
        customText = null;
        save();
    }

    public static void setCustomColors(int accent, int background, int text) {
        customAccent = 0xFF000000 | accent & 0x00FFFFFF;
        customBackground = 0xFF000000 | background & 0x00FFFFFF;
        customText = 0xFF000000 | text & 0x00FFFFFF;
        rgb = false;
        save();
    }

    public static int getOpacity() { return opacity; }
    public static void cycleOpacity() { opacity = (opacity + 1) % 3; save(); }
    public static boolean isCompact() { return compact; }
    public static void toggleCompact() { compact = !compact; save(); }
    public static boolean isGradient() { return gradient; }
    public static void toggleGradient() { gradient = !gradient; save(); }
    public static boolean isRgb() { return rgb; }
    public static void toggleRgb() { rgb = !rgb; save(); }
    public static int getScale() { return scale; }

    public static void resetColorsToPreset() {
        customAccent = null;
        customBackground = null;
        customText = null;
        rgb = false;
        save();
    }

    public static void cycleScale() {
        scale = scale >= 120 ? 80 : scale + 10;
        save();
    }

    public static int getAnimatedAccent(long timeMillis) {
        if (rgb) {
            if (!motion) timeMillis = 0;
            float hue = (timeMillis % 8000L) / 8000.0f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.68f, 1.0f) & 0x00FFFFFF);
        }
        return getAccent();
    }

    public static int getGradientEnd(long timeMillis) {
        if (!motion) timeMillis = 0;
        int accent = getAnimatedAccent(timeMillis);
        if (!gradient && !rgb) return accent;
        float phase = (float) ((Math.sin(timeMillis / 850.0) + 1.0) / 2.0);
        int hueShift = java.awt.Color.HSBtoRGB(((timeMillis % 7000L) / 7000.0f + 0.18f) % 1.0f, 0.7f, 1.0f);
        return blend(accent, gradient ? hueShift : accent, phase * (rgb ? 0.28f : 0.16f));
    }

    public static int getPanelColor() {
        int alpha = switch (opacity) {
            case 0 -> preset == Preset.AMOLED ? 0xD8 : 0xB8;
            case 2 -> 0xF4;
            default -> preset == Preset.GLASS ? 0xCC : 0xE6;
        };
        return (alpha << 24) | (getBackgroundRgb() & 0x00FFFFFF);
    }

    public static int getSurfaceColor() {
        return (preset == Preset.GLASS ? 0xB8 : 0xE8) << 24 | (blend(getBackgroundRgb(), getTextColor(), 0.08f) & 0x00FFFFFF);
    }

    public static int getRowColor() { return 0x55000000 | (blend(getBackgroundRgb(), getTextColor(), 0.12f) & 0xFFFFFF); }
    public static int getActiveRowColor() { return 0x88000000 | (blend(getBackgroundRgb(), getAccent(), 0.32f) & 0xFFFFFF); }
    public static int getHeaderColor() { return 0xB8000000 | (blend(getBackgroundRgb(), getAccent(), 0.09f) & 0xFFFFFF); }

    public static int blend(int first, int second, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));
        int r = Math.round(((first >> 16) & 0xFF) * (1 - t) + ((second >> 16) & 0xFF) * t);
        int g = Math.round(((first >> 8) & 0xFF) * (1 - t) + ((second >> 8) & 0xFF) * t);
        int b = Math.round((first & 0xFF) * (1 - t) + (second & 0xFF) * t);
        return (first & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public static void drawRounded(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        context.fill(x + r, y, x + width - r, y + height, color);
        for (int row = 0; row < r; row++) {
            int inset = r - (int) Math.floor(Math.sqrt(r * r - Math.pow(r - row - 0.5, 2)));
            context.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            context.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, color);
        }
    }

    public static String exportCode() {
        String plain = String.join(";",
                "v2", "preset=" + preset.name(), "accent=" + colorOrNone(customAccent),
                "background=" + colorOrNone(customBackground), "text=" + colorOrNone(customText),
                "opacity=" + opacity, "compact=" + compact, "gradient=" + gradient,
                "rgb=" + rgb, "scale=" + scale, "motion=" + motion);
        return "ToastTPA:" + Base64.getUrlEncoder().withoutPadding().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean importCode(String code) {
        return decodeCode(code, true);
    }

    private static boolean decodeCode(String code, boolean apply) {
        if (code == null || !code.startsWith("ToastTPA:") || code.length() > 1024) return false;
        try {
            String plain = new String(Base64.getUrlDecoder().decode(code.substring("ToastTPA:".length())), StandardCharsets.UTF_8);
            String[] parts = plain.split(";");
            boolean version1 = parts.length == 10 && parts[0].equals("v1");
            boolean version2 = parts.length == 11 && parts[0].equals("v2");
            if (!version1 && !version2) return false;
            Preset newPreset = preset;
            Integer accent = null, background = null, text = null;
            int newOpacity = 1, newScale = 100;
            boolean newCompact = false, newGradient = true, newRgb = false, newMotion = true;
            HashSet<String> seen = new HashSet<>();
            for (int i = 1; i < parts.length; i++) {
                int separator = parts[i].indexOf('=');
                if (separator < 0) return false;
                String key = parts[i].substring(0, separator);
                String value = parts[i].substring(separator + 1);
                if (!seen.add(key)) return false;
                if ((key.equals("compact") || key.equals("gradient") || key.equals("rgb") || key.equals("motion"))
                        && !value.equals("true") && !value.equals("false")) return false;
                switch (key) {
                    case "preset" -> newPreset = Preset.valueOf(value);
                    case "accent" -> accent = parseColorOrNone(value);
                    case "background" -> background = parseColorOrNone(value);
                    case "text" -> text = parseColorOrNone(value);
                    case "opacity" -> newOpacity = clamp(Integer.parseInt(value), 0, 2);
                    case "compact" -> newCompact = Boolean.parseBoolean(value);
                    case "gradient" -> newGradient = Boolean.parseBoolean(value);
                    case "rgb" -> newRgb = Boolean.parseBoolean(value);
                    case "scale" -> newScale = clamp(Integer.parseInt(value), 80, 120);
                    case "motion" -> newMotion = Boolean.parseBoolean(value);
                    default -> { return false; }
                }
            }
            if (!apply) return true;
            preset = newPreset;
            customAccent = accent;
            customBackground = background;
            customText = text;
            opacity = newOpacity;
            compact = newCompact;
            gradient = newGradient;
            rgb = newRgb;
            motion = newMotion;
            scale = newScale;
            save();
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public static void saveCurrentTheme() {
        savedThemeCode = exportCode();
        save();
    }

    public static boolean loadSavedTheme() {
        return hasSavedTheme() && importCode(savedThemeCode);
    }

    public static void reset() {
        preset = Preset.SUNSET;
        customAccent = null;
        customBackground = null;
        customText = null;
        opacity = 1;
        compact = false;
        gradient = true;
        rgb = false;
        scale = 100;
        remoteHeads = false;
        motion = true;
        ToastTpaHeads.clear();
        save();
    }
}
