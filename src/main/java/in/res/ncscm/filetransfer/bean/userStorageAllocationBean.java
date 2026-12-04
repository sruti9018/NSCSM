package in.res.ncscm.filetransfer.bean;

import java.text.DecimalFormat;

public class userStorageAllocationBean {

    // Fixed 10 GB storage allocation per user (10 * 1024 * 1024 * 1024 = 10,737,418,240 bytes)
    public static final long QUOTA_10GB_BYTES = 10L * 1024L * 1024L * 1024L;

    private String username;
    private String fullname;
    private String email;
    private long quotaBytes;
    private long usedBytes;
    private int fileCount;

    private static final DecimalFormat DF = new DecimalFormat("#,##0.00");

    public userStorageAllocationBean() {
        this.quotaBytes = QUOTA_10GB_BYTES;
        this.usedBytes = 0;
        this.fileCount = 0;
    }

    public userStorageAllocationBean(String username, String fullname, String email, long usedBytes, int fileCount) {
        this.username = username;
        this.fullname = fullname;
        this.email = email;
        this.quotaBytes = QUOTA_10GB_BYTES;
        this.usedBytes = Math.max(0, usedBytes);
        this.fileCount = Math.max(0, fileCount);
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullname() {
        return fullname;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getQuotaBytes() {
        return quotaBytes;
    }

    public void setQuotaBytes(long quotaBytes) {
        this.quotaBytes = quotaBytes;
    }

    public long getUsedBytes() {
        return usedBytes;
    }

    public void setUsedBytes(long usedBytes) {
        this.usedBytes = usedBytes;
    }

    public int getFileCount() {
        return fileCount;
    }

    public void setFileCount(int fileCount) {
        this.fileCount = fileCount;
    }

    public long getFreeBytes() {
        return Math.max(0, quotaBytes - usedBytes);
    }

    public double getUsedPercentage() {
        if (quotaBytes <= 0) return 0.0;
        double pct = ((double) usedBytes / (double) quotaBytes) * 100.0;
        return Math.min(100.0, Math.round(pct * 100.0) / 100.0);
    }

    public String getFormattedQuota() {
        return "10.00 GB";
    }

    public String getFormattedUsed() {
        return formatBytes(usedBytes);
    }

    public String getFormattedFree() {
        return formatBytes(getFreeBytes());
    }

    public String getHealthStatus() {
        double pct = getUsedPercentage();
        if (pct >= 95.0) return "CRITICAL";
        if (pct >= 80.0) return "WARNING";
        return "HEALTHY";
    }

    public static String formatBytes(long bytes) {
        if (bytes <= 0) return "0.00 B";
        final String[] units = new String[] { "B", "KB", "MB", "GB", "TB" };
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        if (digitGroups >= units.length) digitGroups = units.length - 1;
        return DF.format(bytes / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }
}
