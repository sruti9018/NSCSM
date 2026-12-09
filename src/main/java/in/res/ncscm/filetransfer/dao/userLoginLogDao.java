package in.res.ncscm.filetransfer.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import in.res.ncscm.filetransfer.bean.userLoginLogBean;
import in.res.ncscm.filetransfer.mapping.userLoginLogMapping;
import jakarta.annotation.PostConstruct;

@Repository
public class userLoginLogDao {

    private final JdbcTemplate jdbcTemplate;

    public userLoginLogDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTable() {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS user_login_logs (" +
                         "id INT AUTO_INCREMENT PRIMARY KEY, " +
                         "username VARCHAR(100) NOT NULL, " +
                         "fullname VARCHAR(100), " +
                         "email VARCHAR(255), " +
                         "ip_address VARCHAR(50), " +
                         "session_id VARCHAR(100), " +
                         "login_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                         "logout_time DATETIME NULL, " +
                         "status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', " +
                         "login_method VARCHAR(50) DEFAULT 'PASSWORD', " +
                         "user_agent VARCHAR(255)" +
                         ")";
            jdbcTemplate.execute(sql);
            System.out.println("[LOGIN LOGS] Database table 'user_login_logs' verified/initialized.");

        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Warning: Failed to auto-initialize 'user_login_logs' table: " + e.getMessage());
        }
    }

    /**
     * Records a new user login and returns the generated primary key ID.
     */
    public int recordLogin(String username, String fullname, String email, String ipAddress,
                           String sessionId, String loginMethod, String userAgent) {
        try {
            // Mark any previous 'ACTIVE' sessions for this specific user/session as LOGGED_OUT/EXPIRED
            try {
                String closeOldSql = "UPDATE user_login_logs SET status = 'LOGGED_OUT', logout_time = CURRENT_TIMESTAMP WHERE username = ? AND status = 'ACTIVE'";
                jdbcTemplate.update(closeOldSql, username);
            } catch (Exception ex) {
                // Ignore cleanup error
            }

            String sql = "INSERT INTO user_login_logs (username, fullname, email, ip_address, session_id, login_time, logout_time, status, login_method, user_agent) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, NULL, 'ACTIVE', ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, username);
                ps.setString(2, fullname != null ? fullname : username);
                ps.setString(3, email != null ? email : "");
                ps.setString(4, ipAddress != null ? ipAddress : "127.0.0.1");
                ps.setString(5, sessionId);
                ps.setString(6, loginMethod != null ? loginMethod : "PASSWORD");
                ps.setString(7, userAgent != null && userAgent.length() > 250 ? userAgent.substring(0, 250) : userAgent);
                return ps;
            }, keyHolder);

            // H2 can return more than one generated-key column (for example
            // ID plus the generated timestamp). getKey() then throws even
            // though the insert succeeded. Prefer the primary-key entry and
            // fall back safely when a driver does not expose generated keys.
            Number key = null;
            try {
                key = keyHolder.getKey();
            } catch (org.springframework.dao.InvalidDataAccessApiUsageException ignored) {
                java.util.Map<String, Object> keys = keyHolder.getKeys();
                if (keys != null) {
                    Object id = keys.get("id");
                    if (id == null) id = keys.get("ID");
                    if (id instanceof Number number) key = number;
                }
            }
            return (key != null) ? key.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error recording login event: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Records a user logout by updating the most recent active login record for that user.
     */
    public int recordLogout(String username, String sessionId) {
        try {
            String sql;
            int updated;
            if (sessionId != null && !sessionId.isBlank()) {
                sql = "UPDATE user_login_logs SET logout_time = CURRENT_TIMESTAMP, status = 'LOGGED_OUT' WHERE username = ? AND session_id = ? AND status = 'ACTIVE'";
                updated = jdbcTemplate.update(sql, username, sessionId);
                if (updated > 0) return updated;
            }

            // Fallback: update any active session for this username
            sql = "UPDATE user_login_logs SET logout_time = CURRENT_TIMESTAMP, status = 'LOGGED_OUT' WHERE username = ? AND status = 'ACTIVE' ORDER BY id DESC LIMIT 1";
            return jdbcTemplate.update(sql, username);
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error recording logout event: " + e.getMessage());
            return 0;
        }
    }

    public List<userLoginLogBean> getAllLoginLogs() {
        try {
            String sql = "SELECT * FROM user_login_logs ORDER BY id DESC";
            return jdbcTemplate.query(sql, new userLoginLogMapping());
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error fetching login logs: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<userLoginLogBean> getLoginLogsByUsername(String username) {
        try {
            String sql = "SELECT * FROM user_login_logs WHERE LOWER(username) = LOWER(?) ORDER BY id DESC";
            return jdbcTemplate.query(sql, new userLoginLogMapping(), username);
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error fetching logs for user " + username + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public java.util.Map<String, List<userLoginLogBean>> getAllLoginLogsGroupedByUsername() {
        java.util.Map<String, List<userLoginLogBean>> map = new java.util.HashMap<>();
        List<userLoginLogBean> all = getAllLoginLogs();
        if (all != null) {
            for (userLoginLogBean log : all) {
                if (log.getUsername() != null) {
                    map.computeIfAbsent(log.getUsername().toLowerCase().trim(), k -> new java.util.ArrayList<>()).add(log);
                }
            }
        }
        return map;
    }

    public List<userLoginLogBean> getRecentLoginLogs(int limit) {
        try {
            String sql = "SELECT * FROM user_login_logs ORDER BY id DESC LIMIT ?";
            return jdbcTemplate.query(sql, new userLoginLogMapping(), limit);
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error fetching recent login logs: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<userLoginLogBean> getFilteredLoginLogs(String search, String status, String method) {
        try {
            StringBuilder sql = new StringBuilder("SELECT * FROM user_login_logs WHERE 1=1 ");
            List<Object> params = new ArrayList<>();

            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                sql.append("AND (LOWER(username) LIKE ? OR LOWER(fullname) LIKE ? OR LOWER(email) LIKE ? OR LOWER(ip_address) LIKE ?) ");
                params.add(pattern);
                params.add(pattern);
                params.add(pattern);
                params.add(pattern);
            }

            if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
                sql.append("AND UPPER(status) = ? ");
                params.add(status.trim().toUpperCase());
            }

            if (method != null && !method.trim().isEmpty() && !"ALL".equalsIgnoreCase(method)) {
                sql.append("AND UPPER(login_method) = ? ");
                params.add(method.trim().toUpperCase());
            }

            sql.append("ORDER BY id DESC");
            return jdbcTemplate.query(sql.toString(), new userLoginLogMapping(), params.toArray());
        } catch (Exception e) {
            System.err.println("[LOGIN LOGS] Error fetching filtered login logs: " + e.getMessage());
            return getAllLoginLogs();
        }
    }

    public long getActiveSessionsCount() {
        try {
            String sql = "SELECT COUNT(*) FROM user_login_logs WHERE status = 'ACTIVE'";
            Long count = jdbcTemplate.queryForObject(sql, Long.class);
            return (count != null) ? count : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public long getTotalLoginsCount() {
        try {
            String sql = "SELECT COUNT(*) FROM user_login_logs";
            Long count = jdbcTemplate.queryForObject(sql, Long.class);
            return (count != null) ? count : 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
