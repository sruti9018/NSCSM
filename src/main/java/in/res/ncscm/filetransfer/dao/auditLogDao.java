package in.res.ncscm.filetransfer.dao;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import in.res.ncscm.filetransfer.bean.auditLogBean;
import in.res.ncscm.filetransfer.mapping.auditLogMapping;
import jakarta.annotation.PostConstruct;

@Repository
public class auditLogDao {

    private final JdbcTemplate jdbcTemplate;

    public auditLogDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTable() {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS audit_logs (" +
                         "id INT AUTO_INCREMENT PRIMARY KEY, " +
                         "timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                         "actor VARCHAR(100), " +
                         "action VARCHAR(50) NOT NULL, " +
                         "module VARCHAR(50) NOT NULL, " +
                         "status VARCHAR(20) NOT NULL, " +
                         "ip_address VARCHAR(50), " +
                         "details TEXT" +
                         ")";
            jdbcTemplate.execute(sql);
            System.out.println("[AUDIT LOG] Database table 'audit_logs' verified/initialized.");
        } catch (Exception e) {
            System.err.println("[AUDIT LOG] Warning: Failed to auto-initialize 'audit_logs' table: " + e.getMessage());
        }
    }

    public int saveAuditLog(auditLogBean log) {
        try {
            String sql = "INSERT INTO audit_logs (timestamp, actor, action, module, status, ip_address, details) VALUES (?, ?, ?, ?, ?, ?, ?)";
            Timestamp ts = (log.getTimestamp() != null) ? Timestamp.valueOf(log.getTimestamp()) : Timestamp.valueOf(LocalDateTime.now());
            return jdbcTemplate.update(sql, ts, log.getActor(), log.getAction(), log.getModule(), log.getStatus(), log.getIpAddress(), log.getDetails());
        } catch (Exception e) {
            System.err.println("[AUDIT LOG] Error saving log event: " + e.getMessage());
            return 0;
        }
    }

    public List<auditLogBean> getAllLogs() {
        try {
            String sql = "SELECT * FROM audit_logs ORDER BY id DESC";
            return jdbcTemplate.query(sql, new auditLogMapping());
        } catch (Exception e) {
            System.err.println("[AUDIT LOG] Error fetching logs: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<auditLogBean> getRecentLogs(int limit) {
        try {
            String sql = "SELECT * FROM audit_logs ORDER BY id DESC LIMIT ?";
            return jdbcTemplate.query(sql, new auditLogMapping(), limit);
        } catch (Exception e) {
            System.err.println("[AUDIT LOG] Error fetching recent logs: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<auditLogBean> getFilteredLogs(String search, String module, String status) {
        try {
            StringBuilder sql = new StringBuilder("SELECT * FROM audit_logs WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (module != null && !module.trim().isEmpty() && !"ALL".equalsIgnoreCase(module)) {
                sql.append(" AND module = ?");
                params.add(module.trim());
            }

            if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
                sql.append(" AND status = ?");
                params.add(status.trim());
            }

            if (search != null && !search.trim().isEmpty()) {
                sql.append(" AND (actor LIKE ? OR action LIKE ? OR details LIKE ? OR ip_address LIKE ?)");
                String pattern = "%" + search.trim() + "%";
                params.add(pattern);
                params.add(pattern);
                params.add(pattern);
                params.add(pattern);
            }

            sql.append(" ORDER BY id DESC");
            return jdbcTemplate.query(sql.toString(), new auditLogMapping(), params.toArray());
        } catch (Exception e) {
            System.err.println("[AUDIT LOG] Error filtering logs: " + e.getMessage());
            return new ArrayList<>();
        }
    }
}

