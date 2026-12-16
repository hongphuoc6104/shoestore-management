package com.shoestore.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class FormatUtils {
    private static final DecimalFormatSymbols SYMBOLS = new DecimalFormatSymbols(Locale.US);

    private FormatUtils() {
    }

    public static String formatCurrency(long amount) {
        DecimalFormat formatter = new DecimalFormat("#,###", SYMBOLS);
        return formatter.format(amount) + " VNĐ";
    }

    public static String formatCurrency(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return formatCurrency(0L);
        }
        return formatCurrency(Math.round(amount));
    }

    public static String formatNumber(long amount) {
        DecimalFormat formatter = new DecimalFormat("#,###", SYMBOLS);
        return formatter.format(amount);
    }

    public static long parseCurrency(String text) {
        if (text == null || text.isBlank()) {
            return 0L;
        }
        String trimmed = text.trim();
        boolean negative = trimmed.startsWith("-");
        String rest = negative ? trimmed.substring(1) : trimmed;
        if (rest.indexOf('-') >= 0) {
            return 0L;
        }
        String digits = rest.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0L;
        }
        try {
            long value = Long.parseLong(digits);
            return negative ? -value : value;
        } catch (NumberFormatException exception) {
            return negative ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
    }

    public static long parseCurrencyStrict(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Giá trị tiền tệ không được để trống.");
        }
        String trimmed = text.trim();
        if (trimmed.indexOf('-') >= 0) {
            throw new IllegalArgumentException("Giá trị tiền tệ không được âm hoặc chứa dấu gạch nối.");
        }
        String cleaned = trimmed.toLowerCase(Locale.ROOT)
                .replace("vnđ", "")
                .replace("vnd", "")
                .replace("đ", "")
                .replace("₫", "")
                .replace(",", "")
                .replace(".", "")
                .replaceAll("\\s+", "");
        if (cleaned.isEmpty() || !cleaned.matches("^[0-9]+$")) {
            throw new IllegalArgumentException("Giá trị tiền tệ không hợp lệ.");
        }
        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Giá trị tiền tệ vượt quá giới hạn cho phép.", exception);
        }
    }
}
