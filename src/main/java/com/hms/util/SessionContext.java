package com.hms.util;

import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.model.User;

import java.util.Arrays;

public final class SessionContext {
    private static volatile User currentUser;

    private SessionContext() {}

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isAuthenticated() {
        return currentUser != null;
    }

    public static void clear() {
        currentUser = null;
    }

    public static boolean hasAnyRole(Role... allowedRoles) {
        if (currentUser == null || allowedRoles == null) return false;
        if (currentUser.getRole() == Role.ADMIN) return true;
        return Arrays.asList(allowedRoles).contains(currentUser.getRole());
    }

    public static void requireAnyRole(Role... allowedRoles) {
        if (!isAuthenticated()) {
            throw new HmsException("Authentication required. Please log in.");
        }
        if (!hasAnyRole(allowedRoles)) {
            throw new HmsException("Access denied: your role (" + currentUser.getRole().getDisplayName()
                    + ") does not have permission for this action.");
        }
    }

    public static String currentUsername() {
        return currentUser != null ? currentUser.getUsername() : "SYSTEM";
    }

    public static Long currentUserId() {
        return currentUser != null ? currentUser.getUserId() : null;
    }
}
