package in.res.ncscm.filetransfer.security;

import java.util.Locale;

/**
 * Normalizes the legacy role values stored in the users table (for example
 * "admin" or "users") into Spring Security's ROLE_* convention.
 */
public final class RoleUtils {

    private RoleUtils() {
    }

    public static String normalize(String role) {
        if (role == null || role.trim().isEmpty()) {
            return "USER";
        }

        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }
        if ("USERS".equals(normalized)) {
            normalized = "USER";
        }

        normalized = normalized.replaceAll("[^A-Z0-9_]", "");
        return normalized.isEmpty() ? "USER" : normalized;
    }
}
