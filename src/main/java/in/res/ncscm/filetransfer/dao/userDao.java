package in.res.ncscm.filetransfer.dao;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.mapping.userMapping;
import jakarta.annotation.PostConstruct;

@Repository 
public class userDao {
    private final JdbcTemplate jdbcTemplate;

    public userDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * OAuth2 accounts can have long e-mail addresses and display names. Existing
     * installations used short columns, so widen them once when needed.
     */
    @PostConstruct
    public void ensureIdentityColumns() {
        try {
            ensureColumnWidth("username", 100);
            ensureColumnWidth("password", 100);
            ensureColumnWidth("fullname", 100);
            ensureColumnWidth("email", 255);
        } catch (Exception e) {
            System.err.println("[USER SCHEMA] Could not verify users table columns: " + e.getMessage());
        }
    }

    private void ensureColumnWidth(String column, int minimumWidth) {
        Integer currentWidth = jdbcTemplate.queryForObject(
                "SELECT CHARACTER_MAXIMUM_LENGTH FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = ?",
                Integer.class, column);
        if (currentWidth != null && currentWidth < minimumWidth) {
            jdbcTemplate.execute("ALTER TABLE users MODIFY " + column + " VARCHAR(" + minimumWidth + ")");
            System.out.println("[USER SCHEMA] Widened users." + column + " to VARCHAR(" + minimumWidth + ")");
        }
    }

    public int saveUser(userBean user) {
        String sql = "INSERT INTO users (username, password, fullname, mobile, gender, email, roll_) VALUES (?, ?, ?, ?, ?, ?, ?)";
        return jdbcTemplate.update(sql, user.getUsername(), user.getPassword(), user.getFullname(), user.getMobile(), user.getGender(), user.getEmail(), user.getRoll_());
    }

    public int updateUser(int id, String username, String password, String fullname, int mobile, String gender, String email) {
        String sql = "UPDATE users SET username = ?, password = ?, fullname = ?, mobile = ?, gender = ?, email = ? WHERE id = ?";
        return jdbcTemplate.update(sql, username, password, fullname, mobile, gender, email, id);
    }

    /**
     * Stores a new password value for the given username. The value passed here
     * is already hashed by the application's PasswordEncoder.
     */
    public int updatePasswordByUsername(String username, String password) {
        String sql = "UPDATE users SET password = ? WHERE username = ?";
        return jdbcTemplate.update(sql, password, username);
    }

    public int deleteUser(int id) {
        String sql = "DELETE FROM users WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public int deleteUserByUsername(String username) {
        return jdbcTemplate.update("DELETE FROM users WHERE username = ?", username);
    }

    public userBean getUserById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, new userMapping(), id);
    }

    public userBean getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        List<userBean> users = jdbcTemplate.query(sql, new userMapping(), username);
        return users.isEmpty() ? null : users.get(0);
    }

    public userBean getUserByEmail(String email) {
        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?)";
        List<userBean> users = jdbcTemplate.query(sql, new userMapping(), email);
        return users.isEmpty() ? null : users.get(0);
    }

    public List<userBean> getAllUsers() {
        String sql = "SELECT * FROM users";
        return jdbcTemplate.query(sql, new userMapping());
    }

    /**
     * @deprecated compares a raw password in SQL and therefore does not work
     *             with hashed passwords. Authenticate through Spring Security
     *             ({@code AuthenticationManager}) instead.
     */
    @Deprecated
    public boolean isUsernameExists(String username, String password) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ? AND password = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, username, password);
        return count != null && count > 0;
    }

    
}
