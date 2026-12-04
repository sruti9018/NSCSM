package in.res.ncscm.filetransfer.bean;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class fileShareViewBean {
    private int id;
    private int fileShareId;
    private String viewerIp;
    private String viewerUserAgent;
    private LocalDateTime viewedAt;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    public fileShareViewBean() {
    }

    public fileShareViewBean(int fileShareId, String viewerIp, String viewerUserAgent, LocalDateTime viewedAt) {
        this.fileShareId = fileShareId;
        this.viewerIp = viewerIp;
        this.viewerUserAgent = viewerUserAgent;
        this.viewedAt = viewedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getFileShareId() {
        return fileShareId;
    }

    public void setFileShareId(int fileShareId) {
        this.fileShareId = fileShareId;
    }

    public String getViewerIp() {
        return viewerIp != null ? viewerIp : "127.0.0.1";
    }

    public void setViewerIp(String viewerIp) {
        this.viewerIp = viewerIp;
    }

    public String getViewerUserAgent() {
        return viewerUserAgent != null ? viewerUserAgent : "Standard Web Browser";
    }

    public void setViewerUserAgent(String viewerUserAgent) {
        this.viewerUserAgent = viewerUserAgent;
    }

    public LocalDateTime getViewedAt() {
        return viewedAt;
    }

    public void setViewedAt(LocalDateTime viewedAt) {
        this.viewedAt = viewedAt;
    }

    public String getFormattedViewedAt() {
        if (viewedAt == null) return "-";
        return viewedAt.format(FORMATTER);
    }
}
