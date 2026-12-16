package com.shoestore.model;

public class Invoice {
    private int id;
    private String invoiceCode;
    private Integer customerId;
    private String customerName;
    private int employeeId;
    private String employeeName;
    private String createdAt;
    private long totalAmount;
    private long amountPaid;
    private long changeAmount;
    private long subtotalAmount;
    private long promoDiscount;
    private long tierDiscount;
    private long manualDiscount;
    private long pointsDiscount;
    private int pointsUsed;
    private int pointsEarned;
    private String promotionNote = "";

    public Invoice() {
    }

    public Invoice(int id, String invoiceCode, Integer customerId, String customerName,
                   int employeeId, String employeeName, String createdAt,
                   long totalAmount, long amountPaid, long changeAmount) {
        this.id = id;
        this.invoiceCode = invoiceCode;
        this.customerId = customerId;
        this.customerName = customerName;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.createdAt = createdAt;
        this.totalAmount = totalAmount;
        this.amountPaid = amountPaid;
        this.changeAmount = changeAmount;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getInvoiceCode() {
        return invoiceCode;
    }

    public void setInvoiceCode(String invoiceCode) {
        this.invoiceCode = invoiceCode;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(long totalAmount) {
        this.totalAmount = totalAmount;
    }

    public long getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(long amountPaid) {
        this.amountPaid = amountPaid;
    }

    public long getChangeAmount() {
        return changeAmount;
    }

    public void setChangeAmount(long changeAmount) {
        this.changeAmount = changeAmount;
    }

    /** Gross amount before any discount (sum of line subtotals). Legacy rows: equals total amount. */
    public long getSubtotalAmount() {
        return subtotalAmount;
    }

    public void setSubtotalAmount(long subtotalAmount) {
        this.subtotalAmount = subtotalAmount;
    }

    public long getPromoDiscount() {
        return promoDiscount;
    }

    public void setPromoDiscount(long promoDiscount) {
        this.promoDiscount = promoDiscount;
    }

    public long getTierDiscount() {
        return tierDiscount;
    }

    public void setTierDiscount(long tierDiscount) {
        this.tierDiscount = tierDiscount;
    }

    public long getManualDiscount() {
        return manualDiscount;
    }

    public void setManualDiscount(long manualDiscount) {
        this.manualDiscount = manualDiscount;
    }

    public long getPointsDiscount() {
        return pointsDiscount;
    }

    public void setPointsDiscount(long pointsDiscount) {
        this.pointsDiscount = pointsDiscount;
    }

    public int getPointsUsed() {
        return pointsUsed;
    }

    public void setPointsUsed(int pointsUsed) {
        this.pointsUsed = pointsUsed;
    }

    public int getPointsEarned() {
        return pointsEarned;
    }

    public void setPointsEarned(int pointsEarned) {
        this.pointsEarned = pointsEarned;
    }

    public String getPromotionNote() {
        return promotionNote;
    }

    public void setPromotionNote(String promotionNote) {
        this.promotionNote = promotionNote == null ? "" : promotionNote;
    }

    /** Sum of all discounts: promotion + tier + manual + points. */
    public long getTotalDiscount() {
        return promoDiscount + tierDiscount + manualDiscount + pointsDiscount;
    }
}
