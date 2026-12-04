package in.res.ncscm.filetransfer.jms;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import in.res.ncscm.filetransfer.bean.uploadFormBean;

public class EmailTransferMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private LocalDateTime expiretime;
    private String fileType;
    private double fileSizeMb;
    private String shareType;
    private String fromEmail;
    private String emailto;
    private String emailcc;
    private String emailbcc;
    private String subjectto;
    private String description;
    private String uploadFilePath;
    private String shareToken;
    private boolean passwordprotection;
    private List<String> fileNameList = new ArrayList<>();
    private List<String> filePathList = new ArrayList<>();

    public EmailTransferMessage() {
    }

    public EmailTransferMessage(uploadFormBean form, List<String> fileNameList, List<String> filePathList) {
        if (form != null) {
            this.id = form.getId();
            this.expiretime = form.getExpiretime();
            this.fileType = form.getFileType();
            this.fileSizeMb = form.getFileSizeMb();
            this.shareType = form.getShareType();
            this.fromEmail = form.getFromEmail();
            this.emailto = form.getEmailto();
            this.emailcc = form.getEmailcc();
            this.emailbcc = form.getEmailbcc();
            this.subjectto = form.getSubjectto();
            this.description = form.getDescription();
            this.uploadFilePath = form.getUploadFilePath();
            this.shareToken = form.getShareToken();
            this.passwordprotection = form.isPasswordprotection();
        }
        if (fileNameList != null) {
            this.fileNameList = new ArrayList<>(fileNameList);
        }
        if (filePathList != null) {
            this.filePathList = new ArrayList<>(filePathList);
        }
    }

    public uploadFormBean toUploadFormBean() {
        uploadFormBean bean = new uploadFormBean();
        bean.setId(this.id);
        bean.setExpiretime(this.expiretime);
        bean.setFileType(this.fileType);
        bean.setFileSizeMb(this.fileSizeMb);
        bean.setShareType(this.shareType);
        bean.setFromEmail(this.fromEmail);
        bean.setEmailto(this.emailto);
        bean.setEmailcc(this.emailcc);
        bean.setEmailbcc(this.emailbcc);
        bean.setSubjectto(this.subjectto);
        bean.setDescription(this.description);
        bean.setUploadFilePath(this.uploadFilePath);
        bean.setShareToken(this.shareToken);
        bean.setPasswordprotection(this.passwordprotection);
        return bean;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getExpiretime() {
        return expiretime;
    }

    public void setExpiretime(LocalDateTime expiretime) {
        this.expiretime = expiretime;
    }

    public String getFileType() {
        return fileType;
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

    public String getUploadFilePath() {
        return uploadFilePath;
    }

    public void setUploadFilePath(String uploadFilePath) {
        this.uploadFilePath = uploadFilePath;
    }

    public String getShareToken() {
        return shareToken;
    }

    public void setShareToken(String shareToken) {
        this.shareToken = shareToken;
    }

    public boolean isPasswordprotection() {
        return passwordprotection;
    }

    public void setPasswordprotection(boolean passwordprotection) {
        this.passwordprotection = passwordprotection;
    }

    public List<String> getFileNameList() {
        return fileNameList;
    }

    public void setFileNameList(List<String> fileNameList) {
        this.fileNameList = fileNameList;
    }

    public List<String> getFilePathList() {
        return filePathList;
    }

    public void setFilePathList(List<String> filePathList) {
        this.filePathList = filePathList;
    }
}

