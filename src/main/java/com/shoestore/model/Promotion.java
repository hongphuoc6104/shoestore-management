package com.shoestore.model;

import java.time.LocalDate;

/** A promotion row. Dates are inclusive; a promotion applies on day d when active and start &lt;= d &lt;= end. */
public class Promotion {
    private int id;
    private String name;
    private PromotionType type;
    private Integer productId;
    private String productName;
    private int percent;
    private int buyQty;
    private int freeQty;
    private long minInvoiceTotal;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean active = true;

    public Promotion() {
    }

    public Promotion(int id, String name, PromotionType type, Integer productId, String productName, int percent,
                     int buyQty, int freeQty, long minInvoiceTotal, LocalDate startDate, LocalDate endDate,
                     boolean active) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.productId = productId;
        this.productName = productName;
        this.percent = percent;
        this.buyQty = buyQty;
        this.freeQty = freeQty;
        this.minInvoiceTotal = minInvoiceTotal;
        this.startDate = startDate;
        this.endDate = endDate;
        this.active = active;
    }

    public static Promotion productPercent(String name, int productId, int percent, LocalDate start, LocalDate end) {
        return new Promotion(0, name, PromotionType.PRODUCT_PERCENT, productId, null, percent, 0, 0, 0L, start, end, true);
    }

    public static Promotion buyXGetY(String name, int productId, int buyQty, int freeQty, LocalDate start, LocalDate end) {
        return new Promotion(0, name, PromotionType.BUY_X_GET_Y, productId, null, 0, buyQty, freeQty, 0L, start, end, true);
    }

    public static Promotion invoicePercent(String name, int percent, long minInvoiceTotal, LocalDate start, LocalDate end) {
        return new Promotion(0, name, PromotionType.INVOICE_PERCENT, null, null, percent, 0, 0, minInvoiceTotal, start, end, true);
    }

    /** True when the promotion is enabled and {@code date} lies within [startDate, endDate]. */
    public boolean isActiveOn(LocalDate date) {
        if (!active || date == null || startDate == null || endDate == null) {
            return false;
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    /** Vietnamese status label: Đã tắt / Chưa bắt đầu / Hết hạn / Đang áp dụng. */
    public String statusLabel(LocalDate today) {
        if (!active) {
            return "Đã tắt";
        }
        if (startDate != null && today.isBefore(startDate)) {
            return "Chưa bắt đầu";
        }
        if (endDate != null && today.isAfter(endDate)) {
            return "Hết hạn";
        }
        return "Đang áp dụng";
    }

    /** Short Vietnamese description of the rule, e.g. "Mua 2 tặng 1". */
    public String describeRule() {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case PRODUCT_PERCENT -> "Giảm " + percent + "%" + (productName != null ? " " + productName : "");
            case BUY_X_GET_Y -> "Mua " + buyQty + " tặng " + freeQty + (productName != null ? " " + productName : "");
            case INVOICE_PERCENT -> "Giảm " + percent + "% hóa đơn từ " + String.format("%,d", minInvoiceTotal) + " đ";
        };
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public PromotionType getType() {
        return type;
    }

    public void setType(PromotionType type) {
        this.type = type;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = percent;
    }

    public int getBuyQty() {
        return buyQty;
    }

    public void setBuyQty(int buyQty) {
        this.buyQty = buyQty;
    }

    public int getFreeQty() {
        return freeQty;
    }

    public void setFreeQty(int freeQty) {
        this.freeQty = freeQty;
    }

    public long getMinInvoiceTotal() {
        return minInvoiceTotal;
    }

    public void setMinInvoiceTotal(long minInvoiceTotal) {
        this.minInvoiceTotal = minInvoiceTotal;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name;
    }
}
