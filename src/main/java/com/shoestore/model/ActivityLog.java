package com.shoestore.model;

public class ActivityLog {
    private int id;
    private Integer userId;
    private String username;
    private String employeeName;
    private String role;
    private String actionType;
    private String moduleName;
    private String targetCode;
    private String description;
    private String createdAt;

    public ActivityLog() {
    }

    public ActivityLog(int id, Integer userId, String username, String employeeName, String role,
                       String actionType, String moduleName, String targetCode, String description, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.username = username;
        this.employeeName = employeeName;
        this.role = role;
        this.actionType = actionType;
        this.moduleName = moduleName;
        this.targetCode = targetCode;
        this.description = description;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getTargetCode() {
        return targetCode;
    }

    public void setTargetCode(String targetCode) {
        this.targetCode = targetCode;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
