package com.shoestore.security;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.config.DatabaseInitializer;
import com.shoestore.dao.CustomerDao;
import com.shoestore.dao.EmployeeDao;
import com.shoestore.dao.UserDao;
import com.shoestore.model.Customer;
import com.shoestore.model.Employee;
import com.shoestore.model.User;
import com.shoestore.util.PasswordUtils;
import com.shoestore.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordAndSessionSecurityTest {
    private Path previousDbPath;

    @BeforeEach
    void setup(@TempDir Path tempDir) {
        previousDbPath = DatabaseConnection.getDatabasePath();
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(tempDir.resolve("security_test.db"));
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void teardown() {
        SessionManager.setCurrentUser(null);
        DatabaseConnection.setDatabasePath(previousDbPath);
    }

    @Test
    void passwordUtilsUsesPerUserRandomSaltAndStrictFormatCheck() {
        String h1 = PasswordUtils.hashPassword("secret123");
        String h2 = PasswordUtils.hashPassword("secret123");
        assertNotEquals(h1, h2);
        assertTrue(PasswordUtils.isHashed(h1));
        assertTrue(PasswordUtils.verifyPassword("secret123", h1));
        assertTrue(PasswordUtils.verifyPassword("secret123", h2));

        String legacySeedHash = "sha256$shoestore_v2$fd5348fb6c1a76a2a213eea58a92dde876ecb52ec8ae9c4889ae7d13497a912a";
        assertTrue(PasswordUtils.isHashed(legacySeedHash));
        assertTrue(PasswordUtils.verifyPassword("123456", legacySeedHash));

        assertFalse(PasswordUtils.isHashed("sha256$fake"));
        assertFalse(PasswordUtils.isHashed("sha256$salt$nothex"));
        assertFalse(PasswordUtils.verifyPassword("plaintext", "plaintext"));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtils.hashPassword("secret123", "bad$salt"));
    }

    @Test
    void literalPrefixPasswordIsStillHashedAndAuthenticates() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        assertTrue(UserDao.create("prefixuser", "sha256$fake_pw", "STAFF", 4, null));
        User created = UserDao.findAll().stream()
                .filter(u -> "prefixuser".equals(u.getUsername()))
                .findFirst()
                .orElseThrow();
        assertTrue(PasswordUtils.isHashed(created.getPasswordHash()));
        assertNotNull(UserDao.authenticate("prefixuser", "sha256$fake_pw"));
    }

    @Test
    void midSessionUserDeactivationInvalidatesSessionAndBlocksActions() throws Exception {
        User staff = UserDao.authenticate("staff", "123456");
        assertNotNull(staff);
        SessionManager.setCurrentUser(staff);
        assertTrue(SessionManager.isSessionValid());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE users SET active = 0 WHERE id = ?")) {
            ps.setInt(1, staff.getId());
            ps.executeUpdate();
        }

        assertThrows(IllegalStateException.class, () ->
                CustomerDao.insert(new Customer(null, "Khách Mới", "0911223344", "HCM")));
        assertNull(SessionManager.getCurrentUser());
        assertFalse(SessionManager.isLoggedIn());
    }

    @Test
    void midSessionEmployeeResignationInvalidatesSessionAndBlocksLogin() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        Employee emp = new Employee(EmployeeDao.generateNextCode(), "Nhân Viên Bị Khóa", "0988776655", "HCM", "Thu ngân", "Đang làm việc");
        assertTrue(EmployeeDao.insert(emp));
        assertTrue(UserDao.create("tempstaff", "123456", "STAFF", emp.getId(), null));

        User tempStaff = UserDao.authenticate("tempstaff", "123456");
        assertNotNull(tempStaff);

        emp.setStatus("Đã nghỉ việc");
        assertTrue(EmployeeDao.update(emp));

        SessionManager.setCurrentUser(admin);
        User tempUserRow = UserDao.findAll().stream().filter(u -> "tempstaff".equals(u.getUsername())).findFirst().orElseThrow();
        assertThrows(IllegalStateException.class, () -> UserDao.setActive(tempUserRow.getId(), true));

        SessionManager.setCurrentUser(tempStaff);
        assertThrows(IllegalStateException.class, () ->
                CustomerDao.insert(new Customer(null, "Khách Test", "0909888777", "HCM")));
        assertNull(SessionManager.getCurrentUser());
        assertNull(UserDao.authenticate("tempstaff", "123456"));
    }

    @Test
    void lastActiveAdminCannotBeDeactivatedOrResignedOrDeleted() {
        User admin = UserDao.authenticate("admin", "123456");
        assertNotNull(admin);
        SessionManager.setCurrentUser(admin);

        assertThrows(IllegalStateException.class, () -> UserDao.setActive(admin.getId(), false));
        assertThrows(IllegalStateException.class, () -> EmployeeDao.delete(1));

        Employee adminEmp = EmployeeDao.findById(1);
        assertNotNull(adminEmp);
        adminEmp.setStatus("Đã nghỉ việc");
        assertThrows(IllegalStateException.class, () -> EmployeeDao.update(adminEmp));

        Employee extraEmp = new Employee(EmployeeDao.generateNextCode(), "Quản Lý Phụ", "0977112233", "HCM", "Quản lý cửa hàng", "Đang làm việc");
        assertTrue(EmployeeDao.insert(extraEmp));
        assertTrue(UserDao.create("admin2", "123456", "ADMIN", extraEmp.getId(), null));
        User admin2 = UserDao.authenticate("admin2", "123456");
        assertNotNull(admin2);

        SessionManager.setCurrentUser(admin2);
        assertTrue(UserDao.setActive(admin.getId(), false));
        assertThrows(IllegalStateException.class, () -> UserDao.setActive(admin2.getId(), false));
        assertEquals(1L, UserDao.findAll().stream().filter(u -> "ADMIN".equals(u.getRole()) && u.isActive()).count());

        // Even if another ADMIN row has active=1 in DB while its employee is 'Đã nghỉ việc', Unicode LOWER() blocks resigning last real ADMIN
        assertTrue(UserDao.setActive(admin.getId(), true));
        adminEmp.setStatus("Đã nghỉ việc");
        assertTrue(EmployeeDao.update(adminEmp));
        Employee extraReloaded = EmployeeDao.findById(extraEmp.getId());
        extraReloaded.setStatus("Đã nghỉ việc");
        assertThrows(IllegalStateException.class, () -> EmployeeDao.update(extraReloaded));
    }
}
