package com.shoestore.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

public final class PasswordUtils {
    private static final String DEFAULT_SALT = "shoestore_v2";
    private static final String PREFIX = "sha256$";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Pattern HASHED_PATTERN = Pattern.compile("^sha256\\$[^$\\s]+\\$[0-9a-fA-F]{64}$");

    private PasswordUtils() {
    }

    public static String hashPassword(String rawPassword) {
        byte[] saltBytes = new byte[16];
        SECURE_RANDOM.nextBytes(saltBytes);
        String randomSalt = HexFormat.of().formatHex(saltBytes);
        return hashPassword(rawPassword, randomSalt);
    }

    public static String hashPassword(String rawPassword, String salt) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống.");
        }
        String effectiveSalt = (salt == null || salt.isBlank()) ? DEFAULT_SALT : salt.trim();
        if (effectiveSalt.contains("$")) {
            throw new IllegalArgumentException("Salt mã hóa không hợp lệ.");
        }
        String digest = computeSha256Hex(effectiveSalt + ":" + rawPassword);
        return PREFIX + effectiveSalt + "$" + digest;
    }

    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        String trimmedStored = storedHash.trim();
        if (HASHED_PATTERN.matcher(trimmedStored).matches()) {
            String[] parts = trimmedStored.split("\\$", 3);
            if (parts.length != 3 || parts[1].isEmpty() || parts[2].isEmpty()) {
                return false;
            }
            String computed = computeSha256Hex(parts[1] + ":" + rawPassword);
            return constantTimeEquals(computed.toLowerCase(Locale.ROOT), parts[2].toLowerCase(Locale.ROOT));
        }
        if (trimmedStored.matches("^[0-9a-fA-F]{64}$")) {
            String saltedHex = computeSha256Hex(DEFAULT_SALT + ":" + rawPassword);
            String unsaltedHex = computeSha256Hex(rawPassword);
            String normalizedStored = trimmedStored.toLowerCase(Locale.ROOT);
            return constantTimeEquals(saltedHex, normalizedStored) || constantTimeEquals(unsaltedHex, normalizedStored);
        }
        return false;
    }

    public static boolean isHashed(String value) {
        return value != null && HASHED_PATTERN.matcher(value.trim()).matches();
    }

    private static String computeSha256Hex(String input) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = messageDigest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }

    private static boolean constantTimeEquals(String left, String right) {
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(leftBytes, rightBytes);
    }
}
