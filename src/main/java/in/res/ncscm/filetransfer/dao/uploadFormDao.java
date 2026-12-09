package in.res.ncscm.filetransfer.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import in.res.ncscm.filetransfer.mapping.uploadFormMapping;
import in.res.ncscm.filetransfer.bean.uploadFormBean;
import jakarta.annotation.PostConstruct;

@Repository 
public class uploadFormDao {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JdbcTemplate jdbcTemplate;
    
    public uploadFormDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void ensureFileSharesColumns() {
        try {
            ensureColumnExists("file_type", "VARCHAR(100) DEFAULT 'DOCUMENT'");
            ensureColumnExists("shareType", "VARCHAR(50) DEFAULT 'email'");
            ensureColumnExists("fromEmail", "VARCHAR(320) NULL");
            ensureColumnExists("emailTo", "VARCHAR(2000) NULL");
            ensureColumnExists("emailCc", "VARCHAR(2000) NULL");
            ensureColumnExists("file_size_mb", "DECIMAL(10,2) DEFAULT 0.00");
            ensureColumnExists("upload_date", "DATETIME DEFAULT CURRENT_TIMESTAMP");
            ensureColumnExists("is_viewed", "TINYINT(1) DEFAULT 0");
            ensureColumnExists("viewed_count", "INT DEFAULT 0");
            ensureColumnExists("first_viewed_at", "DATETIME NULL");
            ensureColumnExists("last_viewed_at", "DATETIME NULL");
            ensureColumnExists("emailBcc", "VARCHAR(1000) NULL");
            ensureColumnExists("password_value", "VARCHAR(255) NULL");
            ensureColumnExists("share_token", "VARCHAR(64) NULL");
            ensureShareTokens();
            try {
                jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS file_share_views (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "file_share_id INT NOT NULL, " +
                    "viewer_ip VARCHAR(100), " +
                    "viewer_user_agent VARCHAR(500), " +
                    "viewed_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    "INDEX idx_file_share_id (file_share_id))");
            } catch (Exception ex) {
                System.err.println("[FILE_SHARES SCHEMA] Create file_share_views error: " + ex.getMessage());
            }
        } catch (Exception e) {
            System.err.println("[FILE_SHARES SCHEMA] Column ensure error: " + e.getMessage());
        }
    }

    private void ensureShareTokens() {
        try {
            jdbcTemplate.execute("ALTER TABLE file_shares ADD UNIQUE KEY uq_file_shares_share_token (share_token)");
        } catch (Exception ignored) {
            // The unique index already exists on subsequent application starts.
        }
        try {
            List<Integer> ids = jdbcTemplate.query("SELECT id FROM file_shares WHERE share_token IS NULL OR share_token = ''",
                    (rs, rowNum) -> rs.getInt(1));
            for (Integer id : ids) {
                jdbcTemplate.update("UPDATE file_shares SET share_token = ? WHERE id = ?", createShareToken(), id);
            }
        } catch (Exception ex) {
            System.err.println("[FILE_SHARES SCHEMA] Share token migration error: " + ex.getMessage());
        }
    }

    private String createShareToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void ensureColumnExists(String columnName, String columnDefinition) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'file_shares' AND COLUMN_NAME = ?",
                Integer.class, columnName);
            if (count == null || count == 0) {
                jdbcTemplate.execute("ALTER TABLE file_shares ADD COLUMN " + columnName + " " + columnDefinition);
                System.out.println("[FILE_SHARES SCHEMA] Added column " + columnName + " to file_shares");
            }
        } catch (Exception ex) {
            System.err.println("[FILE_SHARES SCHEMA] Check column " + columnName + " error: " + ex.getMessage());
        }
    }

    public int saveUploadForm(uploadFormBean uploadForm) {
        String sql = "INSERT INTO file_shares (shareType, fromEmail, emailTo, emailCc, emailBcc, subjectTo, description, expireTime, passwordProtection, password_value, uploadFilePath, file_type, file_size_mb, upload_date, share_token) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String shareToken = createShareToken();
        java.time.LocalDateTime upDate = uploadForm.getUploadDate() != null ? uploadForm.getUploadDate() : LocalDateTime.now();
        org.springframework.jdbc.support.KeyHolder keyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, uploadForm.getShareType());
            ps.setString(2, uploadForm.getFromEmail());
            ps.setString(3, uploadForm.getEmailto());
            ps.setString(4, uploadForm.getEmailcc());
            ps.setString(5, uploadForm.getEmailbcc());
            ps.setString(6, uploadForm.getSubjectto());
            ps.setString(7, uploadForm.getDescription());
            if (uploadForm.getExpiretime() != null) {
                ps.setTimestamp(8, java.sql.Timestamp.valueOf(uploadForm.getExpiretime()));
            } else {
                ps.setNull(8, java.sql.Types.TIMESTAMP);
            }
            ps.setBoolean(9, uploadForm.isPasswordprotection());
            ps.setString(10, uploadForm.getPasswordvalue());
            ps.setString(11, uploadForm.getUploadFilePath());
            ps.setString(12, uploadForm.getFileType());
            ps.setDouble(13, uploadForm.getFileSizeMb());
            ps.setTimestamp(14, java.sql.Timestamp.valueOf(upDate));
            ps.setString(15, shareToken);
            return ps;
        }, keyHolder);
        Number generatedId = null;
        try {
            generatedId = keyHolder.getKey();
        } catch (org.springframework.dao.InvalidDataAccessApiUsageException ignored) {
            // H2 returns the generated ID together with generated timestamp
            // columns. Select the primary-key entry instead of failing the
            // entire upload after the row has already been inserted.
            java.util.Map<String, Object> keys = keyHolder.getKeys();
            if (keys != null) {
                Object id = keys.get("id");
                if (id == null) id = keys.get("ID");
                if (id instanceof Number number) generatedId = number;
            }
        }
        if (generatedId != null) {
            int newId = generatedId.intValue();
            uploadForm.setId(newId);
            uploadForm.setShareToken(shareToken);
            return newId;
        }
        return 1;
    }

    public List<uploadFormBean> getAllUploadForms() {
        String sql = "SELECT * FROM file_shares";
        return jdbcTemplate.query(sql,new uploadFormMapping());
    }

    public uploadFormBean getUploadFormById(int id) {
        
        String sql = "SELECT * FROM file_shares WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, new uploadFormMapping(), id);
    }

    public uploadFormBean getUploadFormByShareToken(String shareToken) {
        if (shareToken == null || shareToken.isBlank()) return null;
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM file_shares WHERE share_token = ?", new uploadFormMapping(), shareToken);
        } catch (org.springframework.dao.EmptyResultDataAccessException ex) {
            return null;
        }
    }

    public List<uploadFormBean> getExpiredUploadForms(LocalDateTime cutoff) {
        String sql = "SELECT * FROM file_shares WHERE expireTime IS NOT NULL AND expireTime <= ? ORDER BY expireTime ASC";
        return jdbcTemplate.query(sql, new uploadFormMapping(), cutoff);
    }

    public int deleteUploadFormById(int id) {
        String sql = "DELETE FROM file_shares WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public List<uploadFormBean> getUploadFormsByFileName(String fileName) {
        String pattern = "%" + fileName + "%";
        String sql = "SELECT * FROM file_shares WHERE uploadFilePath LIKE ? ORDER BY id DESC";
        return jdbcTemplate.query(sql, new uploadFormMapping(), pattern);
    }

    public List<uploadFormBean> getExpiringSoonUploadForms(LocalDateTime now, LocalDateTime warningWindow) {
        String sql = "SELECT * FROM file_shares WHERE expireTime IS NOT NULL AND expireTime > ? AND expireTime <= ? AND (expiry_warning_sent IS NULL OR expiry_warning_sent = 0) ORDER BY expireTime ASC";
        return jdbcTemplate.query(sql, new uploadFormMapping(), now, warningWindow);
    }

    public int markExpiryWarningSent(int id) {
        String sql = "UPDATE file_shares SET expiry_warning_sent = 1 WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public void recordFileShareView(int shareId, String viewerIp, String viewerUserAgent) {
        try {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            String insertSql = "INSERT INTO file_share_views (file_share_id, viewer_ip, viewer_user_agent, viewed_at) VALUES (?, ?, ?, ?)";
            jdbcTemplate.update(insertSql, shareId, viewerIp, viewerUserAgent, java.sql.Timestamp.valueOf(now));

            String updateSql = "UPDATE file_shares SET is_viewed = 1, viewed_count = COALESCE(viewed_count, 0) + 1, " +
                               "last_viewed_at = ?, first_viewed_at = COALESCE(first_viewed_at, ?) WHERE id = ?";
            jdbcTemplate.update(updateSql, java.sql.Timestamp.valueOf(now), java.sql.Timestamp.valueOf(now), shareId);
        } catch (Exception e) {
            System.err.println("[RECORD VIEW ERROR] Failed to record view for transfer #" + shareId + ": " + e.getMessage());
        }
    }

    public List<in.res.ncscm.filetransfer.bean.fileShareViewBean> getFileShareViews(int shareId) {
        String sql = "SELECT id, file_share_id, viewer_ip, viewer_user_agent, viewed_at FROM file_share_views WHERE file_share_id = ? ORDER BY viewed_at DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            in.res.ncscm.filetransfer.bean.fileShareViewBean b = new in.res.ncscm.filetransfer.bean.fileShareViewBean();
            b.setId(rs.getInt("id"));
            b.setFileShareId(rs.getInt("file_share_id"));
            b.setViewerIp(rs.getString("viewer_ip"));
            b.setViewerUserAgent(rs.getString("viewer_user_agent"));
            java.time.LocalDateTime vt = rs.getObject("viewed_at", java.time.LocalDateTime.class);
            b.setViewedAt(vt);
            return b;
        }, shareId);
    }

    public int updateExpiryTime(int shareId, java.time.LocalDateTime newExpiryTime) {
        String sql = "UPDATE file_shares SET expireTime = ?, expiry_warning_sent = 0 WHERE id = ?";
        if (newExpiryTime != null) {
            return jdbcTemplate.update(sql, java.sql.Timestamp.valueOf(newExpiryTime), shareId);
        } else {
            return jdbcTemplate.update(sql, (Object) null, shareId);
        }
    }

    public int updateTransferMetadata(int shareId, String subject, String description, java.time.LocalDateTime newExpiryTime) {
        String sql = "UPDATE file_shares SET subjectTo = ?, description = ?, expireTime = ?, expiry_warning_sent = 0 WHERE id = ?";
        if (newExpiryTime != null) {
            return jdbcTemplate.update(sql, subject, description, java.sql.Timestamp.valueOf(newExpiryTime), shareId);
        }
        return jdbcTemplate.update(sql, subject, description, null, shareId);
    }

    public int updateTransferDetails(int shareId, String recipient, String cc, String bcc, String subject,
                                     String description, java.time.LocalDateTime expiry, boolean passwordProtected,
                                     String passwordValue) {
        String sql = "UPDATE file_shares SET emailTo = ?, emailCc = ?, emailBcc = ?, subjectTo = ?, description = ?, expireTime = ?, passwordProtection = ?, password_value = ?, expiry_warning_sent = 0 WHERE id = ?";
        return jdbcTemplate.update(sql, recipient, cc, bcc, subject, description,
                expiry == null ? null : java.sql.Timestamp.valueOf(expiry), passwordProtected, passwordValue, shareId);
    }
}
