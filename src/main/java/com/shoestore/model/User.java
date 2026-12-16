package com.shoestore.model;

public class User {
    private int id;
    private String username;
    private String passwordHash;
    private String role;
    private Integer employeeId;
    private Integer customerId;
    private String employeeName;
    private boolean active;

    public User() {
    }

    public User(int id, String username, String passwordHash, String role, Integer employeeId, String employeeName, boolean active) {
        this(id, username, passwordHash, role, employeeId, null, employeeName, active);
    }

    public User(int id, String username, String passwordHash, String role, Integer employeeId, Integer customerId, String employeeName, boolean active) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.employeeId = employeeId;
        this.customerId = customerId;
        this.employeeName = employeeName;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public boolean isActive() {
        return active;
    }

    public boolean getActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
