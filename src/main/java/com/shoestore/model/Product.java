package com.shoestore.model;

public class Product {
    private int id;
    private String productCode;
    private String name;
    private int categoryId;
    private String categoryName;
    private String brand;
    private int size;
    private String color;
    private long importPrice;
    private long sellingPrice;
    private int stockQuantity;
    private String status;
    private String imagePath;
    private String barcode;
    private int reorderLevel = DEFAULT_REORDER_LEVEL;

    /** Default restock threshold (đôi) used when a product does not define one. */
    public static final int DEFAULT_REORDER_LEVEL = 5;

    public Product() {
    }

    public Product(int id, String productCode, String name, int categoryId, String categoryName, String brand,
                   int size, String color, long importPrice, long sellingPrice, int stockQuantity, String status) {
        this(id, productCode, name, categoryId, categoryName, brand, size, color, importPrice, sellingPrice, stockQuantity, status, null);
    }

    public Product(int id, String productCode, String name, int categoryId, String categoryName, String brand,
                   int size, String color, long importPrice, long sellingPrice, int stockQuantity, String status, String imagePath) {
        this.id = id;
        this.productCode = productCode;
        this.name = name;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.brand = brand;
        this.size = size;
        this.color = color;
        this.importPrice = importPrice;
        this.sellingPrice = sellingPrice;
        this.stockQuantity = stockQuantity;
        this.status = status;
        this.imagePath = imagePath;
    }

    public Product(String productCode, String name, int categoryId, String brand,
                   int size, String color, long importPrice, long sellingPrice, int stockQuantity, String status) {
        this(0, productCode, name, categoryId, null, brand, size, color, importPrice, sellingPrice, stockQuantity, status, null);
    }

    public Product(String productCode, String name, int categoryId, String brand,
                   int size, String color, long importPrice, long sellingPrice, int stockQuantity, String status, String imagePath) {
        this(0, productCode, name, categoryId, null, brand, size, color, importPrice, sellingPrice, stockQuantity, status, imagePath);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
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

    public long getImportPrice() {
        return importPrice;
    }

    public void setImportPrice(long importPrice) {
        this.importPrice = importPrice;
    }

    public long getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(long sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    /** True when the stock is at or below the restock threshold. */
    public boolean isBelowReorderLevel() {
        return stockQuantity <= reorderLevel;
    }

    @Override
    public String toString() {
        return productCode + " - " + name;
    }
}
