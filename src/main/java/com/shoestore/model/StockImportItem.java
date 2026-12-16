package com.shoestore.model;

public class StockImportItem {
    private int id;
    private int importId;
    private int productId;
    private String productCode;
    private String productName;
    private int size;
    private String color;
    private int quantity;
    private long importPrice;
    private long subtotal;

    public StockImportItem() {
    }

    public StockImportItem(int id, int importId, int productId, String productCode, String productName,
                           int size, String color, int quantity, long importPrice, long subtotal) {
        this.id = id;
        this.importId = importId;
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.size = size;
        this.color = color;
        this.quantity = quantity;
        this.importPrice = importPrice;
        this.subtotal = subtotal;
    }

    public StockImportItem(int productId, String productCode, String productName,
                           int size, String color, int quantity, long importPrice, long subtotal) {
        this(0, 0, productId, productCode, productName, size, color, quantity, importPrice, subtotal);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getImportId() {
        return importId;
    }

    public void setImportId(int importId) {
        this.importId = importId;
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

    public long getImportPrice() {
        return importPrice;
    }

    public void setImportPrice(long importPrice) {
        this.importPrice = importPrice;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }
}
