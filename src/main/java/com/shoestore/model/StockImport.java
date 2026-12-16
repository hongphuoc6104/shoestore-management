package com.shoestore.model;

public class StockImport {
    private int id;
    private String importCode;
    private int employeeId;
    private String employeeName;
    private String supplierName;
    private String createdAt;
    private long totalCost;

    public StockImport() {
    }

    public StockImport(int id, String importCode, int employeeId, String employeeName,
                       String supplierName, String createdAt, long totalCost) {
        this.id = id;
        this.importCode = importCode;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.supplierName = supplierName;
        this.createdAt = createdAt;
        this.totalCost = totalCost;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getImportCode() {
        return importCode;
    }

    public void setImportCode(String importCode) {
        this.importCode = importCode;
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

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public long getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(long totalCost) {
        this.totalCost = totalCost;
    }
}
