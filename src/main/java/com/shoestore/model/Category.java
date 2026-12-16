package com.shoestore.model;

public class Category {
    private int id;
    private String categoryCode;
    private String name;
    private String brand;
    private String description;

    public Category() {
    }

    public Category(int id, String categoryCode, String name, String brand, String description) {
        this.id = id;
        this.categoryCode = categoryCode;
        this.name = name;
        this.brand = brand;
        this.description = description;
    }

    public Category(String categoryCode, String name, String brand, String description) {
        this(0, categoryCode, name, brand, description);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return name;
    }
}
