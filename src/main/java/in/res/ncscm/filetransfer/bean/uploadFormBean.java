package in.res.ncscm.filetransfer.bean;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class uploadFormBean {
    // Properties
    private String shareType;
    private String fromEmail;
    private String emailto;
    private String emailcc;
    private String emailbcc;
    private String subjectto;
    private String description;
    private LocalDateTime expiretime;
    private boolean passwordprotection;
    private String passwordvalue;
    private String uploadFilePath;
    private int id;
    private String shareToken;
    private boolean expiryWarningSent;
    private String fileType;
    private double fileSizeMb;
    private LocalDateTime uploadDate;
    private boolean isViewed;
    private int viewedCount;
    private LocalDateTime firstViewedAt;
    private LocalDateTime lastViewedAt;

    // Default Constructor
    public uploadFormBean() {
    }

    public String getFileType() {
        return fileType != null && !fileType.isBlank() ? fileType : "DOCUMENT";
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public double getFileSizeMb() {
        return fileSizeMb;
    }

    public void setFileSizeMb(double fileSizeMb) {
        this.fileSizeMb = fileSizeMb;
    }

    public LocalDateTime getUploadDate() {
        return uploadDate;
    }

    public void setUploadDate(LocalDateTime uploadDate) {
        this.uploadDate = uploadDate;
    }

    public String getFormattedFileSize() {
        if (fileSizeMb <= 0.0) {
            return "0.01 MB";
        }
        return String.format(java.util.Locale.US, "%.2f MB", fileSizeMb);
    }

    public String getFormattedUploadDate() {
        if (uploadDate == null) {
            return "-";
        }
        return uploadDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
    }

    public String getUsername() {
        if (fromEmail != null && !fromEmail.isBlank()) {
            String trimmed = fromEmail.trim();
            if (trimmed.contains("@")) {
                return trimmed.substring(0, trimmed.indexOf("@"));
            }
            return trimmed;
        }
        return "User";
    }

    public String getLoginUsername() {
        return getUsername();
    }

    public boolean isViewed() {
        return isViewed;
    }

    public void setIsViewed(boolean isViewed) {
        this.isViewed = isViewed;
    }

    public int getViewedCount() {
        return viewedCount;
    }

    public void setViewedCount(int viewedCount) {
        this.viewedCount = viewedCount;
    }

    public LocalDateTime getFirstViewedAt() {
        return firstViewedAt;
    }

    public void setFirstViewedAt(LocalDateTime firstViewedAt) {
        this.firstViewedAt = firstViewedAt;
    }

    public LocalDateTime getLastViewedAt() {
        return lastViewedAt;
    }

    public void setLastViewedAt(LocalDateTime lastViewedAt) {
        this.lastViewedAt = lastViewedAt;
    }

    public String getFormattedFirstViewedAt() {
        if (firstViewedAt == null) return "-";
        return firstViewedAt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss"));
    }

    public String getFormattedLastViewedAt() {
        if (lastViewedAt == null) return "-";
        return lastViewedAt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss"));
    }

    public String getFormattedExpireTime() {
        if (expiretime == null) return "Permanent";
        return expiretime.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
    }

    public String getIsoExpireTime() {
        if (expiretime == null) return "";
        return expiretime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
    }

    //
    // UploadFilePath Getters and Setters
    public String getUploadFilePath() {
        return uploadFilePath;
    }

    public String getShareType() {
        return shareType;
    }

    public void setShareType(String shareType) {
        this.shareType = shareType;
    }

    public String getFromEmail() {
        return fromEmail;
    }

    public void setFromEmail(String fromEmail) {
        this.fromEmail = fromEmail;
    }

    public String getEmailto() {
        return emailto;
    }

    public void setEmailto(String emailto) {
        this.emailto = emailto;
    }

    public String getEmailcc() {
        return emailcc;
    }

    public void setEmailcc(String emailcc) {
        this.emailcc = emailcc;
    }

    public String getEmailbcc() {
        return emailbcc;
    }

    public void setEmailbcc(String emailbcc) {
        this.emailbcc = emailbcc;
    }

    public String getSubjectto() {
        return subjectto;
    }

    public void setSubjectto(String subjectto) {
        this.subjectto = subjectto;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getExpiretime() {
        return expiretime;
    }

    public void setExpiretime(LocalDateTime expiretime) {
        this.expiretime = expiretime;
    }

    public boolean isPasswordprotection() {
        return passwordprotection;
    }

    public void setPasswordprotection(boolean passwordprotection) {
        this.passwordprotection = passwordprotection;
    }

    @JsonIgnore
    public String getPasswordvalue() {
        return passwordvalue;
    }

    public void setPasswordvalue(String passwordvalue) {
        this.passwordvalue = passwordvalue;
    }

    public void setUploadFilePath(String uploadFilePath) {
        this.uploadFilePath = uploadFilePath;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getShareToken() {
        return shareToken;
    }

    public void setShareToken(String shareToken) {
        this.shareToken = shareToken;
    }

    public boolean isExpiryWarningSent() {
        return expiryWarningSent;
    }

    public void setExpiryWarningSent(boolean expiryWarningSent) {
        this.expiryWarningSent = expiryWarningSent;
    }
}
