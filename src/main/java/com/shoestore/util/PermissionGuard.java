package com.shoestore.util;

import com.shoestore.model.User;

import java.util.Objects;

public final class PermissionGuard {
    private static final String STAFF_DENIED_MESSAGE = "Tài khoản Nhân viên không có quyền thực hiện thao tác này.";
    private static final String CUSTOMER_DENIED_MESSAGE = "Tài khoản Khách hàng không có quyền thực hiện thao tác này.";

    private PermissionGuard() {
    }

    public static User requireAuthenticated() {
        return SessionManager.requireAuthenticated();
    }

    public static void requireAdmin() {
        requireAdmin(null);
    }

    public static void requireAdmin(String actionDescription) {
        User currentUser = SessionManager.requireAuthenticated();
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            throw new IllegalStateException("CUSTOMER".equalsIgnoreCase(currentUser.getRole())
                    ? CUSTOMER_DENIED_MESSAGE
                    : STAFF_DENIED_MESSAGE);
        }
    }

    public static void requireStaffOrAdmin() {
        requireStaffOrAdmin(null);
    }

    public static void requireStaffOrAdmin(String actionDescription) {
        User currentUser = SessionManager.requireAuthenticated();
        if ("CUSTOMER".equalsIgnoreCase(currentUser.getRole())) {
            throw new IllegalStateException(CUSTOMER_DENIED_MESSAGE);
        }
        if (!"ADMIN".equalsIgnoreCase(currentUser.getRole()) && !"STAFF".equalsIgnoreCase(currentUser.getRole())) {
            throw new IllegalStateException("Tài khoản hiện tại không có quyền thực hiện thao tác này.");
        }
    }

    public static User requireCustomerOwnOrStaff(int customerId) {
        User currentUser = SessionManager.requireAuthenticated();
        if ("CUSTOMER".equalsIgnoreCase(currentUser.getRole())) {
            if (currentUser.getCustomerId() == null || !Objects.equals(currentUser.getCustomerId(), customerId)) {
                throw new IllegalStateException("Khách hàng chỉ được phép truy cập dữ liệu của chính mình.");
            }
        } else if (!"ADMIN".equalsIgnoreCase(currentUser.getRole()) && !"STAFF".equalsIgnoreCase(currentUser.getRole())) {
            throw new IllegalStateException("Tài khoản hiện tại không có quyền truy cập dữ liệu khách hàng.");
        }
        return currentUser;
    }
}
