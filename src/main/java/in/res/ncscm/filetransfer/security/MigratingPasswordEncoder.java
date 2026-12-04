package in.res.ncscm.filetransfer.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Hashes new passwords with BCrypt, but still accepts the old plain-text
 * passwords that already exist in the users table.
 *
 * <p>When such a legacy password matches, {@link #upgradeEncoding(String)}
 * returns true and Spring Security re-saves it as a BCrypt hash. So every
 * existing user is migrated automatically the first time they log in.</p>
 */
@Component
public class MigratingPasswordEncoder implements PasswordEncoder {

    /** BCrypt hashes always start with $2a$, $2b$ or $2y$. */
    private static final String BCRYPT_PREFIX = "$2";

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @Override
    public String encode(CharSequence rawPassword) {
        return bcrypt.encode(rawPassword == null ? "" : rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        if (isBcrypt(encodedPassword)) {
            return bcrypt.matches(rawPassword, encodedPassword);
        }
        // Legacy plain-text value: compare in constant time so the check does
        // not leak how many characters matched.
        return MessageDigest.isEqual(
                rawPassword.toString().getBytes(StandardCharsets.UTF_8),
                encodedPassword.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Tells Spring Security to re-store the password after a successful login
     * when the stored value is not a BCrypt hash yet.
     */
    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return encodedPassword == null || !isBcrypt(encodedPassword);
    }

    public boolean isBcrypt(String value) {
        return value != null && value.startsWith(BCRYPT_PREFIX) && value.length() >= 60;
    }
}
