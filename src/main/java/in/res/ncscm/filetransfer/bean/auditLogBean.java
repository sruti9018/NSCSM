package in.res.ncscm.filetransfer.bean;

import java.time.LocalDateTime;

public class auditLogBean {
    private int id;
    private LocalDateTime timestamp;
    private String actor;
    private String action;
    private String module;
    private String status;
    private String ipAddress;
    private String details;

    public auditLogBean() {
        this.timestamp = LocalDateTime.now();
    }

    public auditLogBean(String actor, String action, String module, String status, String ipAddress, String details) {
        this.timestamp = LocalDateTime.now();
        this.actor = actor;
        this.action = action;
        this.module = module;
        this.status = status;
        this.ipAddress = ipAddress;
        this.details = details;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}

