package com.shoestore.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationAndFormatTest {

    @Test
    void formatCurrencyHandlesLongAndNonFiniteDouble() {
        assertEquals("1,690,000 VNĐ", FormatUtils.formatCurrency(1690000L));
        assertEquals("0 VNĐ", FormatUtils.formatCurrency(Double.NaN));
        assertEquals("0 VNĐ", FormatUtils.formatCurrency(Double.POSITIVE_INFINITY));
        assertEquals("0 VNĐ", FormatUtils.formatCurrency(Double.NEGATIVE_INFINITY));
        assertEquals("1,250,000", FormatUtils.formatNumber(1250000L));
    }

    @Test
    void parseCurrencyHandlesFormattedMalformedAndOverflowInputs() {
        assertEquals(1690000L, FormatUtils.parseCurrency("1,690,000 VNĐ"));
        assertEquals(1690000L, FormatUtils.parseCurrency("1.690.000"));
        assertEquals(0L, FormatUtils.parseCurrency(null));
        assertEquals(0L, FormatUtils.parseCurrency("   "));
        assertEquals(0L, FormatUtils.parseCurrency("VNĐ"));
        assertEquals(-500000L, FormatUtils.parseCurrency("-500,000"));
        assertEquals(0L, FormatUtils.parseCurrency("100-200"));
        assertEquals(Long.MAX_VALUE, FormatUtils.parseCurrency("99999999999999999999999"));

        assertEquals(2650000L, FormatUtils.parseCurrencyStrict("2,650,000 VNĐ"));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseCurrencyStrict(""));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseCurrencyStrict("-1000"));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseCurrencyStrict("100-200"));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseCurrencyStrict("12abc"));
        assertThrows(IllegalArgumentException.class, () -> FormatUtils.parseCurrencyStrict("99999999999999999999999"));
    }

    @Test
    void validationUtilsValidatesPhoneUsernamePasswordSizeAndArithmetic() {
        assertEquals("0912345678", ValidationUtils.requireValidPhone(" 0912345678 "));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidPhone("12345"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidPhone("1912345678"));

        assertEquals("nam.le_01", ValidationUtils.requireValidUsername(" nam.le_01 "));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidUsername("ab"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidUsername("user name"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidUsername("người_dùng"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireValidUsername("a".repeat(51)));

        assertEquals("secret123", ValidationUtils.requireStrongPassword("secret123"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireStrongPassword("      "));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireStrongPassword("12345"));

        assertEquals(42, ValidationUtils.requireShoeSize(42));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireShoeSize(10));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireShoeSize(60));

        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requirePositiveQuantity(0, "SL"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requirePositiveAmount(0L, "Giá"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireNonNegativeAmount(-1L, "Tiền"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.requireNonNegativeInt(-1, "Tồn"));

        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.safeMultiply(Long.MAX_VALUE, 2L));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.safeAdd(Long.MAX_VALUE, 1L));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.safeSubtract(Long.MIN_VALUE, 1L));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.safeAddInt(Integer.MAX_VALUE, 1));
    }

    @Test
    void escapeLikePatternEscapesWildcardsAndBackslash() {
        assertEquals("%100\\%\\_test\\\\ok%", ValidationUtils.escapeLikePattern(" 100%_TEST\\OK "));
        assertEquals("%%", ValidationUtils.escapeLikePattern(null));
    }
}
