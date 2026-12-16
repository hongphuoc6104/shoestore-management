package com.shoestore.ui.theme;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class UiFonts {

    private static final Font REGULAR_BASE;
    private static final Font MEDIUM_BASE;
    private static final Font SEMIBOLD_BASE;
    private static final Font BOLD_BASE;
    private static final Font MONO_BASE;
    private static final String VIETNAMESE_GLYPH_SAMPLE = "Đặng Ngọc Ánh — Tổng cộng: 1.690.000 VNĐ (Ước tính)";
    private static final Map<TextAttribute, Object> STRIKETHROUGH_ATTRS = Map.of(
            TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON
    );
    private static final Map<String, Font> FONT_CACHE = new ConcurrentHashMap<>();

    static {
        Font regular = loadAndRegister("/fonts/NotoSans-Regular.ttf");
        Font medium = loadAndRegister("/fonts/NotoSans-Medium.ttf");
        Font semiBold = loadAndRegister("/fonts/NotoSans-SemiBold.ttf");
        Font bold = loadAndRegister("/fonts/NotoSans-Bold.ttf");

        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        ));
        String fallbackFamily = resolveFallbackFamily(available);
        MONO_BASE = resolveMonoBase(available);
        REGULAR_BASE = regular != null ? regular : new Font(fallbackFamily, Font.PLAIN, 13);
        MEDIUM_BASE = medium != null ? medium : REGULAR_BASE;
        BOLD_BASE = bold != null ? bold : new Font(fallbackFamily, Font.BOLD, 13);
        SEMIBOLD_BASE = semiBold != null ? semiBold : BOLD_BASE;
    }

    private UiFonts() {
    }

    public static void registerAll() {
        REGULAR_BASE.getSize();
    }

    public static Font regular(float size) {
        return cached("R", size, () -> REGULAR_BASE.deriveFont(size));
    }

    public static Font medium(float size) {
        return cached("M", size, () -> MEDIUM_BASE.deriveFont(size));
    }

    public static Font semiBold(float size) {
        return cached("S", size, () -> SEMIBOLD_BASE.deriveFont(size));
    }

    public static Font bold(float size) {
        return cached("B", size, () -> BOLD_BASE.deriveFont(size));
    }

    public static Font italic(float size) {
        return cached("I", size, () -> REGULAR_BASE.deriveFont(Font.ITALIC, size));
    }

    public static Font strikethrough(float size) {
        return cached("X", size, () -> REGULAR_BASE.deriveFont(size).deriveFont(STRIKETHROUGH_ATTRS));
    }

    public static Font mono(float size) {
        return cached("N", size, () -> MONO_BASE.deriveFont(size));
    }

    private static Font cached(String prefix, float size, java.util.function.Supplier<Font> supplier) {
        String key = prefix + ":" + Math.round(size * 10f);
        return FONT_CACHE.computeIfAbsent(key, ignored -> supplier.get());
    }

    private static Font loadAndRegister(String resourcePath) {
        try (InputStream stream = UiFonts.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return null;
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, stream);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (FontFormatException | IOException ignored) {
            return null;
        }
    }

    private static String resolveFallbackFamily(Set<String> available) {
        String[] candidates = {"Noto Sans", "Segoe UI", "Liberation Sans", "DejaVu Sans", Font.SANS_SERIF};
        for (String candidate : candidates) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }

    private static Font resolveMonoBase(Set<String> available) {
        String[] candidates = {"JetBrains Mono", "Consolas", "Liberation Mono", "DejaVu Sans Mono", Font.MONOSPACED};
        for (String candidate : candidates) {
            if (Font.MONOSPACED.equals(candidate) || available.contains(candidate)) {
                Font f = new Font(candidate, Font.PLAIN, 13);
                if (f.canDisplayUpTo(VIETNAMESE_GLYPH_SAMPLE) == -1) {
                    return f;
                }
            }
        }
        return new Font(Font.MONOSPACED, Font.PLAIN, 13);
    }
}
