package com.shoestore.util;

import java.util.Locale;
import java.util.regex.Pattern;

public final class ValidationUtils {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9,10}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");

    private ValidationUtils() {
    }

    public static String requireNonBlank(String value, String fieldLabel) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldLabel + " không được để trống.");
        }
        return value.trim();
    }

    public static String requireValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Số điện thoại không được để trống.");
        }
        String normalized = phone.trim();
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ, phải bắt đầu bằng số 0 và gồm 10 đến 11 chữ số.");
        }
        return normalized;
    }

    public static String requireValidUsername(String username) {
        String normalized = requireNonBlank(username, "Tên đăng nhập");
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Tên đăng nhập phải từ 3 đến 50 ký tự, viết liền không dấu, chỉ gồm chữ, số, dấu chấm, gạch dưới hoặc gạch ngang."
            );
        }
        return normalized;
    }

    public static String requireStrongPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        return password;
    }

    public static int requireShoeSize(int size) {
        if (size < 15 || size > 55) {
            throw new IllegalArgumentException("Kích cỡ giày phải nằm trong khoảng từ 15 đến 55.");
        }
        return size;
    }

    public static int requirePositiveQuantity(int quantity, String fieldLabel) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(fieldLabel + " phải lớn hơn 0.");
        }
        return quantity;
    }

    public static int requireNonNegativeInt(int value, String fieldLabel) {
        if (value < 0) {
            throw new IllegalArgumentException(fieldLabel + " không được âm.");
        }
        return value;
    }

    public static long requirePositiveAmount(long amount, String fieldLabel) {
        if (amount <= 0L) {
            throw new IllegalArgumentException(fieldLabel + " phải lớn hơn 0.");
        }
        return amount;
    }

    public static long requireNonNegativeAmount(long amount, String fieldLabel) {
        if (amount < 0L) {
            throw new IllegalArgumentException(fieldLabel + " không được âm.");
        }
        return amount;
    }

    public static String escapeLikePattern(String keyword) {
        if (keyword == null) {
            return "%%";
        }
        String escaped = keyword.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    public static long safeMultiply(long left, long right) {
        try {
            return Math.multiplyExact(left, right);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Giá trị thành tiền vượt quá giới hạn cho phép do tràn số nguyên.", exception);
        }
    }

    public static long safeAdd(long left, long right) {
        try {
            return Math.addExact(left, right);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Tổng giá trị giao dịch vượt quá giới hạn cho phép do tràn số nguyên.", exception);
        }
    }

    public static long safeSubtract(long left, long right) {
        try {
            return Math.subtractExact(left, right);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Phép tính tiền tệ vượt quá giới hạn cho phép do tràn số nguyên.", exception);
        }
    }

    public static int safeAddInt(int left, int right) {
        try {
            return Math.addExact(left, right);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Số lượng cộng dồn vượt quá giới hạn cho phép do tràn số nguyên.", exception);
        }
    }
}
