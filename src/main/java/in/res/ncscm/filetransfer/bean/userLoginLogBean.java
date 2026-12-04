package in.res.ncscm.filetransfer.bean;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class userLoginLogBean {

    private int id;
    private String username;
    private String fullname;
    private String email;
    private String ipAddress;
    private String sessionId;
    private LocalDateTime loginTime;
    private LocalDateTime logoutTime;
    private String status;        // ACTIVE, LOGGED_OUT, SESSION_EXPIRED
    private String loginMethod;   // PASSWORD, GOOGLE_OAUTH2
    private String userAgent;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss");

    public userLoginLogBean() {
        this.loginTime = LocalDateTime.now();
        this.status = "ACTIVE";
        this.loginMethod = "PASSWORD";
    }

    public userLoginLogBean(String username, String fullname, String email, String ipAddress,
                            String sessionId, String loginMethod, String userAgent) {
        this.username = username;
        this.fullname = fullname;
        this.email = email;
        this.ipAddress = ipAddress;
        this.sessionId = sessionId;
        this.loginTime = LocalDateTime.now();
        this.status = "ACTIVE";
        this.loginMethod = (loginMethod != null && !loginMethod.isBlank()) ? loginMethod : "PASSWORD";
        this.userAgent = userAgent;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public LocalDateTime getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(LocalDateTime loginTime) {
        this.loginTime = loginTime;
    }

    public LocalDateTime getLogoutTime() {
        return logoutTime;
    }

    public void setLogoutTime(LocalDateTime logoutTime) {
        this.logoutTime = logoutTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLoginMethod() {
        return loginMethod;
    }

    public void setLoginMethod(String loginMethod) {
        this.loginMethod = loginMethod;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public String getFormattedLoginTime() {
        return loginTime != null ? loginTime.format(FORMATTER) : "-";
    }

    public String getFormattedLogoutTime() {
        return logoutTime != null ? logoutTime.format(FORMATTER) : "Active Session";
    }

    /**
     * Computes human-readable duration between login and logout,
     * or active duration if still logged in.
     */
    public String getDuration() {
        if (loginTime == null) {
            return "-";
        }
        LocalDateTime end = (logoutTime != null) ? logoutTime : LocalDateTime.now();
        Duration diff = Duration.between(loginTime, end);
        long seconds = Math.max(0, diff.getSeconds());
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (logoutTime == null && "ACTIVE".equalsIgnoreCase(status)) {
            if (hours > 0) {
                return hours + "h " + minutes + "m (Active)";
            } else if (minutes > 0) {
                return minutes + "m " + secs + "s (Active)";
            } else {
                return secs + "s (Active)";
            }
        }

        if (hours > 0) {
            return hours + "h " + minutes + "m " + secs + "s";
        } else if (minutes > 0) {
            return minutes + "m " + secs + "s";
        } else {
            return secs + "s";
        }
    }
}
