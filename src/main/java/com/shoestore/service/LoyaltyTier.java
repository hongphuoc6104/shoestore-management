package com.shoestore.service;

/**
 * Membership tiers by accumulated spending (customers.total_spent, VND).
 * The tier of an invoice is evaluated from the spending BEFORE that invoice.
 */
public enum LoyaltyTier {
    DONG("Đồng", 0L, 0),
    BAC("Bạc", 5_000_000L, 3),
    VANG("Vàng", 15_000_000L, 5);

    private final String label;
    private final long minSpent;
    private final int discountPercent;

    LoyaltyTier(String label, long minSpent, int discountPercent) {
        this.label = label;
        this.minSpent = minSpent;
        this.discountPercent = discountPercent;
    }

    public String getLabel() {
        return label;
    }

    /** Minimum accumulated spending (inclusive) to reach this tier. */
    public long getMinSpent() {
        return minSpent;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    /** Highest tier whose threshold is &lt;= totalSpent (negative values count as 0). */
    public static LoyaltyTier fromTotalSpent(long totalSpent) {
        LoyaltyTier result = DONG;
        for (LoyaltyTier tier : values()) {
            if (totalSpent >= tier.minSpent) {
                result = tier;
            }
        }
        return result;
    }

    /** Next tier, or null for the top tier. */
    public LoyaltyTier next() {
        int nextIndex = ordinal() + 1;
        return nextIndex < values().length ? values()[nextIndex] : null;
    }

    /** VND still needed to reach the next tier (0 at the top tier). */
    public long amountToNext(long totalSpent) {
        LoyaltyTier next = next();
        return next == null ? 0L : Math.max(0L, next.minSpent - totalSpent);
    }

    @Override
    public String toString() {
        return label;
    }
}
