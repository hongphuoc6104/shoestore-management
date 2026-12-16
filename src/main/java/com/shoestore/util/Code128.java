package com.shoestore.util;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * Code 128 barcode, code set B (ASCII 32..126), as specified by ISO/IEC 15417.
 * <p>Symbol = Start B (104) + one symbol per character (value = ASCII − 32) + checksum + Stop (106).
 * Checksum = (104 + Σ value<sub>i</sub> × i) mod 103, i starting at 1. Each symbol is 3 bars + 3 spaces
 * spanning 11 modules; the stop symbol has 4 bars + 3 spaces (13 modules). A quiet zone of
 * {@value #QUIET_ZONE_MODULES} modules is added on both sides.</p>
 */
public final class Code128 {
    public static final int START_B = 104;
    public static final int STOP = 106;
    public static final int QUIET_ZONE_MODULES = 10;

    /** Bar/space widths (in modules) for symbol values 0..106; even positions are bars. */
    static final String[] PATTERNS = {
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
        "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
        "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
        "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
        "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
        "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
        "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
        "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
        "114131", "311141", "411131", "211412", "211214", "211232", "2331112"
    };

    private Code128() {
    }

    /** True when every character is printable ASCII 32..126 and the text is not empty. */
    public static boolean isEncodable(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 32 || c > 126) {
                return false;
            }
        }
        return true;
    }

    /** Checksum symbol value: (104 + Σ (ASCII−32) × position) mod 103. Example: "A" → (104 + 33) mod 103 = 34. */
    public static int checksum(String text) {
        requireEncodable(text);
        long sum = START_B;
        for (int i = 0; i < text.length(); i++) {
            sum += (long) (text.charAt(i) - 32) * (i + 1);
        }
        return (int) (sum % 103);
    }

    /** Full symbol sequence: start B, data values, checksum, stop. */
    public static int[] symbols(String text) {
        requireEncodable(text);
        int[] result = new int[text.length() + 3];
        result[0] = START_B;
        for (int i = 0; i < text.length(); i++) {
            result[i + 1] = text.charAt(i) - 32;
        }
        result[result.length - 2] = checksum(text);
        result[result.length - 1] = STOP;
        return result;
    }

    /** Module sequence including quiet zones: true = dark bar module, false = light module. */
    public static boolean[] modules(String text) {
        int[] symbols = symbols(text);
        int total = QUIET_ZONE_MODULES * 2;
        for (int symbol : symbols) {
            total += moduleCount(PATTERNS[symbol]);
        }
        boolean[] modules = new boolean[total];
        int pos = QUIET_ZONE_MODULES;
        for (int symbol : symbols) {
            String pattern = PATTERNS[symbol];
            for (int i = 0; i < pattern.length(); i++) {
                int width = pattern.charAt(i) - '0';
                boolean bar = i % 2 == 0;
                for (int w = 0; w < width; w++) {
                    modules[pos++] = bar;
                }
            }
        }
        return modules;
    }

    /**
     * Renders the barcode on a white image.
     *
     * @param moduleWidth pixels per module (≥1)
     * @param barHeight   bar height in pixels
     * @param showText    print the human-readable text under the bars
     */
    public static BufferedImage render(String text, int moduleWidth, int barHeight, boolean showText) {
        if (moduleWidth < 1 || barHeight < 1) {
            throw new IllegalArgumentException("Kích thước mã vạch không hợp lệ.");
        }
        boolean[] modules = modules(text);
        int width = modules.length * moduleWidth;
        int textArea = showText ? Math.max(14, barHeight / 4) + 4 : 0;
        BufferedImage image = new BufferedImage(width, barHeight + textArea, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.setColor(Color.BLACK);
            for (int i = 0; i < modules.length; i++) {
                if (modules[i]) {
                    g.fillRect(i * moduleWidth, 0, moduleWidth, barHeight);
                }
            }
            if (showText) {
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, textArea - 4));
                FontMetrics fm = g.getFontMetrics();
                int tx = Math.max(0, (width - fm.stringWidth(text)) / 2);
                g.drawString(text, tx, barHeight + fm.getAscent());
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /**
     * Paints the bars (quiet zone included) scaled into the given rectangle — for printing labels at any DPI.
     */
    public static void paint(Graphics2D g, String text, double x, double y, double width, double height) {
        boolean[] modules = modules(text);
        double moduleWidth = width / modules.length;
        Color old = g.getColor();
        g.setColor(Color.BLACK);
        int i = 0;
        while (i < modules.length) {
            if (!modules[i]) {
                i++;
                continue;
            }
            int start = i;
            while (i < modules.length && modules[i]) {
                i++;
            }
            g.fill(new Rectangle2D.Double(x + start * moduleWidth, y, (i - start) * moduleWidth, height));
        }
        g.setColor(old);
    }

    private static int moduleCount(String pattern) {
        int sum = 0;
        for (int i = 0; i < pattern.length(); i++) {
            sum += pattern.charAt(i) - '0';
        }
        return sum;
    }

    private static void requireEncodable(String text) {
        if (!isEncodable(text)) {
            throw new IllegalArgumentException("Mã vạch Code128-B chỉ chấp nhận ký tự ASCII 32–126 (không dấu) và không được rỗng.");
        }
    }
}
