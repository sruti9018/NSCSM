package in.res.ncscm.filetransfer.mapping;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.jdbc.core.RowMapper;

import in.res.ncscm.filetransfer.bean.uploadFormBean;

public class uploadFormMapping implements RowMapper<uploadFormBean> {

    @Override
    public uploadFormBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        uploadFormBean uploadForm = new uploadFormBean();
        uploadForm.setId(rs.getInt("id"));
        try {
            uploadForm.setShareToken(rs.getString("share_token"));
        } catch (SQLException ignored) {
        }
        uploadForm.setShareType(rs.getString("shareType"));
        uploadForm.setFromEmail(rs.getString("fromEmail"));
        uploadForm.setEmailto(rs.getString("emailTo"));
        uploadForm.setEmailcc(rs.getString("emailCc"));
        try {
            uploadForm.setEmailbcc(rs.getString("emailBcc"));
        } catch (SQLException ignored) {
        }
        uploadForm.setSubjectto(rs.getString("subjectTo"));
        uploadForm.setDescription(rs.getString("description"));
        java.time.LocalDateTime expireTime = rs.getObject("expireTime", java.time.LocalDateTime.class);
        if (expireTime != null) {
            uploadForm.setExpiretime(expireTime);
        }
        uploadForm.setPasswordprotection(rs.getBoolean("passwordProtection"));
        try {
            uploadForm.setPasswordvalue(rs.getString("password_value"));
        } catch (SQLException ignored) {
        }
        uploadForm.setUploadFilePath(rs.getString("uploadFilePath"));
        try {
            uploadForm.setExpiryWarningSent(rs.getBoolean("expiry_warning_sent"));
        } catch (SQLException ignored) {
        }
        try {
            String ft = rs.getString("file_type");
            if (ft != null && !ft.isBlank()) {
                uploadForm.setFileType(ft);
            } else {
                String path = rs.getString("uploadFilePath");
                if (path != null && path.contains(".")) {
                    uploadForm.setFileType(path.substring(path.lastIndexOf(".") + 1).toUpperCase());
                } else {
                    uploadForm.setFileType("FILE");
                }
            }
        } catch (SQLException ignored) {
        }
        try {
            uploadForm.setFileSizeMb(rs.getDouble("file_size_mb"));
        } catch (SQLException ignored) {
        }
        try {
            java.time.LocalDateTime upDate = rs.getObject("upload_date", java.time.LocalDateTime.class);
            if (upDate != null) {
                uploadForm.setUploadDate(upDate);
            } else {
                java.time.LocalDateTime crDate = rs.getObject("created_at", java.time.LocalDateTime.class);
                if (crDate != null) {
                    uploadForm.setUploadDate(crDate);
                }
            }
        } catch (SQLException ignored) {
        }
        try {
            uploadForm.setIsViewed(rs.getBoolean("is_viewed"));
        } catch (SQLException ignored) {
        }
        try {
            uploadForm.setViewedCount(rs.getInt("viewed_count"));
        } catch (SQLException ignored) {
        }
        try {
            java.time.LocalDateTime fv = rs.getObject("first_viewed_at", java.time.LocalDateTime.class);
            if (fv != null) {
                uploadForm.setFirstViewedAt(fv);
            }
        } catch (SQLException ignored) {
        }
        try {
            java.time.LocalDateTime lv = rs.getObject("last_viewed_at", java.time.LocalDateTime.class);
            if (lv != null) {
                uploadForm.setLastViewedAt(lv);
            }
        } catch (SQLException ignored) {
        }
        return uploadForm;
    }

    
    
}
