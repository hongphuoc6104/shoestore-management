package com.shoestore.model;

public class Employee {
    private int id;
    private String employeeCode;
    private String fullName;
    private String phone;
    private String address;
    private String position;
    private String status;

    public Employee() {
    }

    public Employee(int id, String employeeCode, String fullName, String phone, String address, String position, String status) {
        this.id = id;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
        this.position = position;
        this.status = status;
    }

    public Employee(String employeeCode, String fullName, String phone, String address, String position, String status) {
        this(0, employeeCode, fullName, phone, address, position, status);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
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

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return fullName;
    }
}
