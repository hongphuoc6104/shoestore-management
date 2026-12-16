package com.shoestore.model;

public class Customer {
    private int id;
    private String customerCode;
    private String fullName;
    private String phone;
    private String address;
    private int loyaltyPoints;
    private long totalSpent;

    public Customer() {
    }

    public Customer(int id, String customerCode, String fullName, String phone, String address) {
        this.id = id;
        this.customerCode = customerCode;
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
    }

    public Customer(String customerCode, String fullName, String phone, String address) {
        this(0, customerCode, fullName, phone, address);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCustomerCode() {
        return customerCode;
    }

    public void setCustomerCode(String customerCode) {
        this.customerCode = customerCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public void setLoyaltyPoints(int loyaltyPoints) {
        this.loyaltyPoints = loyaltyPoints;
    }

    public long getTotalSpent() {
        return totalSpent;
    }

    public void setTotalSpent(long totalSpent) {
        this.totalSpent = totalSpent;
    }

    /** Membership tier derived from the accumulated spending. */
    public com.shoestore.service.LoyaltyTier getTier() {
        return com.shoestore.service.LoyaltyTier.fromTotalSpent(totalSpent);
    }

    @Override
    public String toString() {
        String safeName = fullName != null ? fullName : "";
        if (phone == null || phone.isBlank()) {
            return safeName;
        }
        return safeName + " - " + phone;
    }
}
