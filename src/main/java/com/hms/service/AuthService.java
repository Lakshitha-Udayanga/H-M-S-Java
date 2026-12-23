package com.hms.service;

import com.hms.dao.AuditLogDao;
import com.hms.dao.UserDao;
import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.model.User;
import com.hms.util.PasswordUtil;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.util.List;

public class AuthService {
    private final UserDao userDao;
    private final AuditLogDao auditLogDao;

    public AuthService() {
        this(new UserDao(), new AuditLogDao());
    }

    public AuthService(UserDao userDao, AuditLogDao auditLogDao) {
        this.userDao = userDao;
        this.auditLogDao = auditLogDao;
    }

    public User login(String username, String plainPassword) {
        String cleanUser = ValidationUtil.requireNonBlank(username, "Username");
        if (plainPassword == null || plainPassword.trim().isEmpty()) {
            throw new HmsException("Password is required.");
        }
        User user = userDao.findByUsername(cleanUser)
                .orElseThrow(() -> new HmsException("Invalid username or password."));
        if (!user.isActive()) {
            throw new HmsException("This account is deactivated. Please contact Administrator.");
        }
        if (!PasswordUtil.verify(plainPassword, user.getPasswordHash())) {
            auditLogDao.log(user.getUserId(), user.getUsername(), "LOGIN_FAILED", "USER",
                    String.valueOf(user.getUserId()), "Incorrect password attempt");
            throw new HmsException("Invalid username or password.");
        }
        userDao.updateLastLogin(user.getUserId());
        SessionContext.setCurrentUser(user);
        auditLogDao.log(user.getUserId(), user.getUsername(), "LOGIN_SUCCESS", "USER",
                String.valueOf(user.getUserId()), "Signed in as " + user.getRole().getDisplayName());
        return user;
    }

    public void logout() {
        if (SessionContext.isAuthenticated()) {
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "LOGOUT", "USER", String.valueOf(SessionContext.currentUserId()), "Signed out cleanly");
        }
        SessionContext.clear();
    }

    public void saveThemePreference(boolean dark) {
        User current = SessionContext.getCurrentUser();
        if (current != null && current.getUserId() != null) {
            String pref = dark ? "DARK" : "LIGHT";
            current.setThemePreference(pref);
            userDao.updateThemePreference(current.getUserId(), pref);
        }
    }

    public List<User> listUsers() {
        SessionContext.requireAnyRole(Role.ADMIN);
        return userDao.findAll();
    }

    public User createUser(String username, String plainPassword, String fullName, Role role) {
        SessionContext.requireAnyRole(Role.ADMIN);
        String u = ValidationUtil.requireNonBlank(username, "Username").toLowerCase();
        String name = ValidationUtil.requireNonBlank(fullName, "Full Name");
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new HmsException("Password must be at least 6 characters long.");
        }
        if (role == null) {
            throw new HmsException("Role is required.");
        }
        User user = new User();
        user.setUsername(u);
        user.setPasswordHash(PasswordUtil.hash(plainPassword));
        user.setFullName(name);
        user.setRole(role);
        user.setActive(true);
        User created = userDao.create(user);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "CREATE_USER", "USER", String.valueOf(created.getUserId()),
                "Created account " + created.getUsername() + " (" + role.name() + ")");
        return created;
    }

    public void updateUser(User user) {
        SessionContext.requireAnyRole(Role.ADMIN);
        ValidationUtil.requireNonBlank(user.getFullName(), "Full Name");
        userDao.updateUser(user);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "UPDATE_USER", "USER", String.valueOf(user.getUserId()),
                "Updated user " + user.getUsername() + " active=" + user.isActive());
    }

    public void resetPassword(long userId, String newPassword) {
        SessionContext.requireAnyRole(Role.ADMIN);
        if (newPassword == null || newPassword.length() < 6) {
            throw new HmsException("New password must be at least 6 characters.");
        }
        userDao.updatePassword(userId, PasswordUtil.hash(newPassword));
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "RESET_PASSWORD", "USER", String.valueOf(userId), "Administrator reset password");
    }
}
