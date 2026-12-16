package com.shoestore.model;

public class RevenuePoint {
    private String label;
    private int invoiceCount;
    private long revenue;

    public RevenuePoint() {
    }

    public RevenuePoint(String label, int invoiceCount, long revenue) {
        this.label = label;
        this.invoiceCount = invoiceCount;
        this.revenue = revenue;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public int getInvoiceCount() {
        return invoiceCount;
    }

    public void setInvoiceCount(int invoiceCount) {
        this.invoiceCount = invoiceCount;
    }

    public long getRevenue() {
        return revenue;
    }

    public void setRevenue(long revenue) {
        this.revenue = revenue;
    }
}
