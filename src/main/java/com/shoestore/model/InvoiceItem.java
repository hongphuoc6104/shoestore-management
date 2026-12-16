package com.shoestore.model;

public class InvoiceItem {
    private int id;
    private int invoiceId;
    private int productId;
    private String productCode;
    private String productName;
    private int size;
    private String color;
    private int quantity;
    private long unitPrice;
    private long subtotal;

    public InvoiceItem() {
    }

    public InvoiceItem(int id, int invoiceId, int productId, String productCode, String productName,
                       int size, String color, int quantity, long unitPrice, long subtotal) {
        this.id = id;
        this.invoiceId = invoiceId;
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.size = size;
        this.color = color;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public InvoiceItem(int productId, String productCode, String productName,
                       int size, String color, int quantity, long unitPrice, long subtotal) {
        this(0, 0, productId, productCode, productName, size, color, quantity, unitPrice, subtotal);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(int invoiceId) {
        this.invoiceId = invoiceId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }
}
