package com.shoestore.model;

/** The three supported promotion kinds. Stored in promotions.type by {@link #name()}. */
public enum PromotionType {
    /** Percent off every unit of one product. Uses product_id + percent. */
    PRODUCT_PERCENT("Giảm % sản phẩm"),
    /** Buy X get Y free on one product: free units = floor(qty / (X + Y)) * Y. Uses product_id, buy_qty, free_qty. */
    BUY_X_GET_Y("Mua X tặng Y"),
    /** Percent off the invoice after line promotions when the gross subtotal reaches min_invoice_total. */
    INVOICE_PERCENT("Giảm % hóa đơn");

    private final String label;

    PromotionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PromotionType fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("Loại khuyến mãi không hợp lệ.");
        }
        try {
            return PromotionType.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Loại khuyến mãi không hợp lệ: " + code, exception);
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
