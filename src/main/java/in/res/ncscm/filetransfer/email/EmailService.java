package in.res.ncscm.filetransfer.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.dao.uploadFormDao;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class EmailService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");
    private static final DateTimeFormatter DATE_SHORT_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private uploadFormDao uploadformdao;

    @org.springframework.beans.factory.annotation.Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.username:}")
    private String fromEmail;

    private final Map<String, String> templateCache = new ConcurrentHashMap<>();
    private final ExecutorService asyncEmailExecutor = Executors.newCachedThreadPool();

    /**
     * Sends a rich Coss UI styled minimalist HTML email notification for a file transfer
     * supporting multiple To, CC, and BCC recipients.
     *
     * @param uploadForm form bean carrying transfer metadata
     * @param fileNames  list of file names
     * @param filePaths  list of file paths to attach
     */
    public void sendTransferNotification(uploadFormBean uploadForm,
                                         List<String> fileNames,
                                         List<String> filePaths) throws MessagingException {

        String htmlBody = renderTemplate(uploadForm, fileNames);

        String[] toRecipients = parseEmailAddresses(uploadForm.getEmailto());
        if (toRecipients.length == 0) {
            throw new MessagingException("At least one recipient email address is required");
        }

        MimeMessage message = mailSender.createMimeMessage();
        // Link-only notification: uploaded files must never be MIME attachments.
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");

        if (fromEmail == null || fromEmail.isBlank()) {
            throw new MessagingException("MAIL_USERNAME is not configured");
        }
        helper.setFrom(fromEmail);

        // Parse and support multiple Primary Recipients (To)
        helper.setTo(toRecipients);

        // Parse and support multiple Carbon Copy (CC) recipients
        String[] ccRecipients = parseEmailAddresses(uploadForm.getEmailcc());
        if (ccRecipients.length > 0) {
            helper.setCc(ccRecipients);
        }

        // Parse and support multiple Blind Carbon Copy (BCC) recipients
        String[] bccRecipients = parseEmailAddresses(uploadForm.getEmailbcc());
        if (bccRecipients.length > 0) {
            helper.setBcc(bccRecipients);
        }

        helper.setSubject("[NCSCM] " + uploadForm.getSubjectto());
        helper.setText(htmlBody, true); // true = HTML mode

        // Note: Physical attachments are omitted to avoid mail storage bloat.
        // Recipients access and download payloads directly from the secure share link.

        mailSender.send(message);
    }

    /** Convenience overload for single file transfers */
    public void sendTransferNotification(uploadFormBean uploadForm,
                                         String fileName,
                                         String filePath) throws MessagingException {
        List<String> names = (fileName != null) ? List.of(fileName) : List.of();
        List<String> paths = (filePath != null) ? List.of(filePath) : List.of();
        sendTransferNotification(uploadForm, names, paths);
    }

    /**
     * Alert 1: Sends an upload completion confirmation email to the uploader.
     */
    public boolean sendUploadConfirmationAlertSync(uploadFormBean form, List<String> fileNames) {
        if (form == null || form.getFromEmail() == null || form.getFromEmail().trim().isEmpty() || !form.getFromEmail().contains("@")) {
            return false;
        }
        try {
            String html = renderUploadConfirmationTemplate(form, fileNames);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(form.getFromEmail().trim());
            String subj = form.getSubjectto() != null && !form.getSubjectto().isBlank() ? form.getSubjectto() : "File Dispatch";
            helper.setSubject("[NCSCM Alert] Upload Confirmed: " + subj);
            helper.setText(html, true);
            mailSender.send(message);
            System.out.println("[EMAIL ALERT SUCCESS] Upload confirmation alert dispatched to: " + form.getFromEmail());
            return true;
        } catch (Exception e) {
            System.err.println("[EMAIL ALERT ERROR] Failed to send upload confirmation alert: " + e.getMessage());
            return false;
        }
    }

    public void sendUploadConfirmationAlert(uploadFormBean form, List<String> fileNames) {
        asyncEmailExecutor.submit(() -> sendUploadConfirmationAlertSync(form, fileNames));
    }

    /**
     * Alert 2: Sends a download alert to the uploader when a single file is downloaded.
     */
    public boolean sendDownloadAlertSync(String uploaderEmail,
                                         String subject,
                                         String fileName,
                                         String downloaderUser,
                                         String downloaderIp,
                                         String userAgent,
                                         LocalDateTime expireTime) {
        if (uploaderEmail == null || uploaderEmail.trim().isEmpty() || !uploaderEmail.contains("@")) {
            return false;
        }
        try {
            List<String> files = (fileName != null && !fileName.isBlank()) ? List.of(fileName) : List.of("Payload File");
            String html = renderDownloadAlertTemplate(subject, files, downloaderUser, downloaderIp, userAgent, expireTime);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(uploaderEmail.trim());
            helper.setSubject("[NCSCM Alert] File Downloaded: " + (fileName != null ? fileName : "Secure Document"));
            helper.setText(html, true);
            mailSender.send(message);
            System.out.println("[EMAIL ALERT SUCCESS] Download alert dispatched to file owner: " + uploaderEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[EMAIL ALERT ERROR] Failed to send download alert: " + e.getMessage());
            return false;
        }
    }

    public void sendDownloadAlert(String uploaderEmail,
                                  String subject,
                                  String fileName,
                                  String downloaderUser,
                                  String downloaderIp,
                                  String userAgent,
                                  LocalDateTime expireTime) {
        asyncEmailExecutor.submit(() -> sendDownloadAlertSync(uploaderEmail, subject, fileName, downloaderUser, downloaderIp, userAgent, expireTime));
    }

    /**
     * Alert 2 (Batch): Sends a download alert to the uploader when multiple files are downloaded in a ZIP.
     */
    public boolean sendBatchDownloadAlertSync(String uploaderEmail,
                                              String subject,
                                              List<String> fileNames,
                                              String downloaderUser,
                                              String downloaderIp,
                                              String userAgent,
                                              LocalDateTime expireTime) {
        if (uploaderEmail == null || uploaderEmail.trim().isEmpty() || !uploaderEmail.contains("@")) {
            return false;
        }
        try {
            String html = renderDownloadAlertTemplate(subject, fileNames, downloaderUser, downloaderIp, userAgent, expireTime);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(uploaderEmail.trim());
            String countInfo = (fileNames != null ? fileNames.size() : 0) + " Document(s)";
            helper.setSubject("[NCSCM Alert] Files Downloaded in ZIP Archive: " + countInfo);
            helper.setText(html, true);
            mailSender.send(message);
            System.out.println("[EMAIL ALERT SUCCESS] Batch ZIP download alert dispatched to: " + uploaderEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[EMAIL ALERT ERROR] Failed to send batch download alert: " + e.getMessage());
            return false;
        }
    }

    public void sendBatchDownloadAlert(String uploaderEmail,
                                       String subject,
                                       List<String> fileNames,
                                       String downloaderUser,
                                       String downloaderIp,
                                       String userAgent,
                                       LocalDateTime expireTime) {
        asyncEmailExecutor.submit(() -> sendBatchDownloadAlertSync(uploaderEmail, subject, fileNames, downloaderUser, downloaderIp, userAgent, expireTime));
    }

    /**
     * Alert 3: Sends an expiry alert (either 24-hour warning or final purge).
     */
    public boolean sendExpiryNoticeAlertSync(uploadFormBean form, boolean isPurged) {
        if (form == null || form.getFromEmail() == null || form.getFromEmail().trim().isEmpty() || !form.getFromEmail().contains("@")) {
            return false;
        }
        try {
            String html = renderExpiryAlertTemplate(form, isPurged);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(form.getFromEmail().trim());
            String prefix = isPurged ? "[NCSCM Notice] Transfer Expired & Purged: " : "[NCSCM Warning] Transfer Expiring Soon: ";
            String subj = form.getSubjectto() != null && !form.getSubjectto().isBlank() ? form.getSubjectto() : "File Transfer";
            helper.setSubject(prefix + subj);
            helper.setText(html, true);
            mailSender.send(message);
            System.out.println("[EMAIL ALERT SUCCESS] Expiry alert (purged=" + isPurged + ") dispatched to: " + form.getFromEmail());
            return true;
        } catch (Exception e) {
            System.err.println("[EMAIL ALERT ERROR] Failed to send expiry alert: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public void sendExpiryNoticeAlert(uploadFormBean form, boolean isPurged) {
        asyncEmailExecutor.submit(() -> sendExpiryNoticeAlertSync(form, isPurged));
    }

    /** Legacy plain text fallback */
    public void sendSimpleEmail(String to, String cc, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        String[] toArr = parseEmailAddresses(to);
        if (toArr.length > 0) {
            message.setTo(toArr);
        } else {
            message.setTo(to);
        }
        String[] ccArr = parseEmailAddresses(cc);
        if (ccArr.length > 0) {
            message.setCc(ccArr);
        }
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    /**
     * Parses comma or semicolon separated email addresses into an array of trimmed email strings.
     */
    private String[] parseEmailAddresses(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new String[0];
        }
        return Arrays.stream(raw.split("[,;]+"))
                     .map(String::trim)
                     .filter(s -> !s.isEmpty() && s.contains("@"))
                     .toArray(String[]::new);
    }

    /** Loads and caches the HTML template */
    private String loadTemplate(String templateFileName) {
        return templateCache.computeIfAbsent(templateFileName, name -> {
            try {
                String resPath = "/templates/email/" + name;
                InputStream is = getClass().getResourceAsStream(resPath);
                if (is == null) {
                    is = getClass().getClassLoader().getResourceAsStream("templates/email/" + name);
                }
                if (is != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                        return reader.lines().collect(Collectors.joining("\n"));
                    }
                }
                File localFile = new File("src/main/resources/templates/email/" + name);
                if (localFile.exists()) {
                    return java.nio.file.Files.readString(localFile.toPath(), StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                System.err.println("[EMAIL TEMPLATE ERROR] Could not load template " + name + ": " + e.getMessage());
            }
            return null;
        });
    }

    /** Renders the Coss UI minimalist HTML template for Recipient notification */
    private String renderTemplate(uploadFormBean form, List<String> fileNames) {
        String tmpl = loadTemplate("file-transfer-notification.html");
        if (tmpl == null) {
            return "<html><body style=\"font-family:sans-serif;\"><h2>" + esc(form.getSubjectto()) + "</h2><p>" + esc(form.getDescription()) + "</p></body></html>";
        }

        // Render To (Multiple Emails) as Coss UI Badge Tags
        String[] toAddresses = parseEmailAddresses(form.getEmailto());
        StringBuilder toBadges = new StringBuilder();
        if (toAddresses.length > 0) {
            for (String addr : toAddresses) {
                toBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
        } else {
            toBadges.append("<span class=\"coss-badge-tag\">").append(esc(form.getEmailto())).append("</span>");
        }

        // Render CC (Multiple Emails)
        String ccRow = "";
        String[] ccAddresses = parseEmailAddresses(form.getEmailcc());
        if (ccAddresses.length > 0) {
            StringBuilder ccBadges = new StringBuilder();
            for (String addr : ccAddresses) {
                ccBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
            ccRow = "<tr><th>Carbon Copy (CC)</th><td>" + ccBadges + "</td></tr>";
        }

        // Render BCC (Multiple Emails)
        String bccRow = "";
        String[] bccAddresses = parseEmailAddresses(form.getEmailbcc());
        if (bccAddresses.length > 0) {
            StringBuilder bccBadges = new StringBuilder();
            for (String addr : bccAddresses) {
                bccBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
            bccRow = "<tr><th>Blind Carbon Copy (BCC)</th><td>" + bccBadges + "</td></tr>";
        }

        // Render Expiration Row
        String expiryRow = "";
        String expiryAlert = "";
        if (form.getExpiretime() != null) {
            String expShort = form.getExpiretime().format(DATE_SHORT_FORMATTER);
            String expLong = form.getExpiretime().format(DateTimeFormatter.ofPattern("dd MMMM yyyy 'at' HH:mm"));
            expiryRow = "<tr><th>Expires On</th><td><span class=\"coss-badge\">" + esc(expShort) + "</span></td></tr>";
            expiryAlert = "<div class=\"coss-alert\"><strong>Auto-Expiration Active</strong><div class=\"coss-alert-sub\">This transfer is scheduled to automatically expire on <strong>"
                    + esc(expLong) + "</strong>. Please download payload files before expiration.</div></div>";
        }

        // Render Protection Badge
        String protectionBadge = form.isPasswordprotection()
                ? "<span class=\"coss-badge\">Password Required</span>"
                : "<span class=\"coss-badge\">Standard Access</span>";

        String passwordAlert = "";
        if (form.isPasswordprotection()) {
            passwordAlert = "<div class=\"coss-alert\"><strong>Password Protection Active</strong><div class=\"coss-alert-sub\">This payload is encrypted and password-protected. Please contact the sender directly to obtain access credentials.</div></div>";
        }

        // Render Files Table
        StringBuilder filesSection = new StringBuilder();
        List<String> uniqueFileNames = fileNames == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(fileNames));
        if (!uniqueFileNames.isEmpty()) {
            filesSection.append("<div class=\"coss-section-title\">Files available in the secure portal (").append(uniqueFileNames.size()).append(")</div>");
            filesSection.append("<table class=\"coss-file-table\" cellpadding=\"0\" cellspacing=\"0\">");
            filesSection.append("<thead><tr><th style=\"width:70%;\">Document Name</th><th style=\"width:30%; text-align:right;\">Security</th></tr></thead>");
            filesSection.append("<tbody>");
            for (String fName : uniqueFileNames) {
                filesSection.append("<tr>");
                filesSection.append("<td><strong>").append(esc(fName)).append("</strong></td>");
                filesSection.append("<td style=\"text-align:right;\"><span class=\"coss-badge\">AES-256 GCM</span></td>");
                filesSection.append("</tr>");
            }
            filesSection.append("</tbody></table>");
        }

        String alertsSection = passwordAlert + expiryAlert;
        String shareToken = form.getShareToken();
        if (shareToken == null || shareToken.isBlank()) {
            try {
                uploadFormBean stored = uploadformdao.getUploadFormById(form.getId());
                if (stored != null) shareToken = stored.getShareToken();
            } catch (Exception ignored) {
            }
        }
        String shareLink = baseUrl + "/share/" + (shareToken == null ? "" : shareToken);

        return tmpl.replace("{{SUBJECT}}", esc(form.getSubjectto()))
                   .replace("{{FROM_EMAIL}}", esc(fromEmail))
                   .replace("{{TO_BADGES}}", toBadges.toString())
                   .replace("{{CC_ROW}}", ccRow)
                   .replace("{{BCC_ROW}}", bccRow)
                   .replace("{{EXPIRY_ROW}}", expiryRow)
                   .replace("{{PROTECTION_BADGE}}", protectionBadge)
                   .replace("{{DESCRIPTION}}", esc(form.getDescription()))
                   .replace("{{FILES_SECTION}}", filesSection.toString())
                   .replace("{{ALERTS_SECTION}}", alertsSection)
                   .replace("{{SHARE_LINK}}", shareLink);
    }

    /** Renders the Coss UI minimalist HTML template for Upload Confirmation */
    private String renderUploadConfirmationTemplate(uploadFormBean form, List<String> fileNames) {
        String tmpl = loadTemplate("upload-confirmation-alert.html");
        if (tmpl == null) {
            return "<html><body><h2>Upload Confirmed: " + esc(form.getSubjectto()) + "</h2></body></html>";
        }

        // To Badges
        String[] toAddresses = parseEmailAddresses(form.getEmailto());
        StringBuilder toBadges = new StringBuilder();
        if (toAddresses.length > 0) {
            for (String addr : toAddresses) {
                toBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
        } else {
            toBadges.append("<span class=\"coss-badge-tag\">").append(esc(form.getEmailto())).append("</span>");
        }

        // CC Row
        String ccRow = "";
        String[] ccAddresses = parseEmailAddresses(form.getEmailcc());
        if (ccAddresses.length > 0) {
            StringBuilder ccBadges = new StringBuilder();
            for (String addr : ccAddresses) {
                ccBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
            ccRow = "<tr><th>Carbon Copy (CC)</th><td>" + ccBadges + "</td></tr>";
        }

        // BCC Row
        String bccRow = "";
        String[] bccAddresses = parseEmailAddresses(form.getEmailbcc());
        if (bccAddresses.length > 0) {
            StringBuilder bccBadges = new StringBuilder();
            for (String addr : bccAddresses) {
                bccBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
            bccRow = "<tr><th>Blind Carbon Copy (BCC)</th><td>" + bccBadges + "</td></tr>";
        }

        // Expiry Row
        String expiryRow = "";
        if (form.getExpiretime() != null) {
            String expShort = form.getExpiretime().format(DATE_SHORT_FORMATTER);
            expiryRow = "<tr><th>Auto-Expiration</th><td><span class=\"coss-badge\">" + esc(expShort) + "</span></td></tr>";
        }

        // Protection Badge
        String protectionBadge = form.isPasswordprotection()
                ? "<span class=\"coss-badge\">Password Protection Active</span>"
                : "<span class=\"coss-badge\">Standard Access</span>";

        // Description Section
        String descSection = "";
        if (form.getDescription() != null && !form.getDescription().trim().isEmpty()) {
            descSection = "<div class=\"coss-section-title\">Transfer Description / Notes</div><div class=\"coss-box\">"
                    + esc(form.getDescription()) + "</div>";
        }

        // Files Table
        StringBuilder filesSection = new StringBuilder();
        if (fileNames != null && !fileNames.isEmpty()) {
            filesSection.append("<div class=\"coss-section-title\">Dispatched Document(s) (").append(fileNames.size()).append(")</div>");
            filesSection.append("<table class=\"coss-file-table\" cellpadding=\"0\" cellspacing=\"0\">");
            filesSection.append("<thead><tr><th style=\"width:70%;\">Document Name</th><th style=\"width:30%; text-align:right;\">Security</th></tr></thead>");
            filesSection.append("<tbody>");
            for (String fName : fileNames) {
                filesSection.append("<tr>");
                filesSection.append("<td><strong>").append(esc(fName)).append("</strong></td>");
                filesSection.append("<td style=\"text-align:right;\"><span class=\"coss-badge\">Stored / AES-256</span></td>");
                filesSection.append("</tr>");
            }
            filesSection.append("</tbody></table>");
        }

        String timestamp = LocalDateTime.now().format(DATE_TIME_FORMATTER);

        return tmpl.replace("{{SUBJECT}}", esc(form.getSubjectto()))
                   .replace("{{TO_BADGES}}", toBadges.toString())
                   .replace("{{CC_ROW}}", ccRow)
                   .replace("{{BCC_ROW}}", bccRow)
                   .replace("{{EXPIRY_ROW}}", expiryRow)
                   .replace("{{PROTECTION_BADGE}}", protectionBadge)
                   .replace("{{TIMESTAMP}}", timestamp)
                   .replace("{{DESCRIPTION_SECTION}}", descSection)
                   .replace("{{FILES_SECTION}}", filesSection.toString());
    }

    /** Renders the Coss UI minimalist HTML template for Download Alert */
    private String renderDownloadAlertTemplate(String subject,
                                               List<String> fileNames,
                                               String downloaderUser,
                                               String downloaderIp,
                                               String userAgent,
                                               LocalDateTime expireTime) {
        String tmpl = loadTemplate("download-alert.html");
        if (tmpl == null) {
            return "<html><body><h2>File Downloaded: " + esc(subject) + "</h2></body></html>";
        }

        StringBuilder filesBadges = new StringBuilder();
        if (fileNames != null && !fileNames.isEmpty()) {
            for (String f : fileNames) {
                filesBadges.append("<span class=\"coss-badge-tag\"><strong>").append(esc(f)).append("</strong></span>");
            }
        } else {
            filesBadges.append("<span class=\"coss-badge-tag\">Secure Payload</span>");
        }

        String userDisplay = (downloaderUser != null && !downloaderUser.isBlank()) ? downloaderUser : "Authorized Recipient";
        String ipDisplay = (downloaderIp != null && !downloaderIp.isBlank()) ? downloaderIp : "127.0.0.1";
        String agentDisplay = simplifyUserAgent(userAgent);

        String expiryRow = "";
        if (expireTime != null) {
            String expShort = expireTime.format(DATE_SHORT_FORMATTER);
            expiryRow = "<tr><th>Remaining Validity</th><td><span class=\"coss-badge\">Expires: " + esc(expShort) + "</span></td></tr>";
        }

        String timestamp = LocalDateTime.now().format(DATE_TIME_FORMATTER);

        return tmpl.replace("{{SUBJECT}}", esc(subject != null ? subject : "File Transfer"))
                   .replace("{{FILES_DOWNLOADED}}", filesBadges.toString())
                   .replace("{{DOWNLOADER_USER}}", esc(userDisplay))
                   .replace("{{DOWNLOADER_IP}}", esc(ipDisplay))
                   .replace("{{DOWNLOADER_AGENT}}", esc(agentDisplay))
                   .replace("{{TIMESTAMP}}", timestamp)
                   .replace("{{EXPIRY_ROW}}", expiryRow);
    }

    /** Renders the Coss UI minimalist HTML template for Expiry Alert */
    private String renderExpiryAlertTemplate(uploadFormBean form, boolean isPurged) {
        String tmpl = loadTemplate("expiry-alert.html");
        if (tmpl == null) {
            return "<html><body><h2>Transfer Expiry Notice: " + esc(form.getSubjectto()) + "</h2></body></html>";
        }

        String statusBadges;
        String alertTitle;
        String alertSubtitle;
        String currentStatus;
        String noticeSection;

        if (isPurged) {
            statusBadges = "<span class=\"coss-badge\" style=\"background-color:#fee2e2; color:#991b1b; border-color:#fecaca;\">EXPIRED &amp; PURGED</span> "
                    + "<span class=\"coss-badge\">CLEANUP COMPLETED</span>";
            alertTitle = "Payload Expired &amp; Files Purged";
            alertSubtitle = "Your file transfer payload has reached its expiration cutoff and all physical files have been safely removed from storage.";
            currentStatus = "<span class=\"coss-badge\" style=\"background-color:#fee2e2; color:#991b1b; border-color:#fecaca;\">Permanently Deleted</span>";
            noticeSection = "<div class=\"coss-alert\" style=\"border-left-color:#dc2626;\">"
                    + "<strong>Retention Policy Execution</strong>"
                    + "<div class=\"coss-alert-sub\">In accordance with NCSCM data retention and privacy policies, the physical file(s) and recipient access privileges for this transfer have been permanently purged.</div></div>";
        } else {
            statusBadges = "<span class=\"coss-badge\" style=\"background-color:#fef3c7; color:#92400e; border-color:#fde68a;\">EXPIRING SOON</span> "
                    + "<span class=\"coss-badge\">&lt; 24H REMAINING</span>";
            alertTitle = "Payload Approaching Expiration";
            alertSubtitle = "Your file transfer payload is scheduled to automatically expire within the next 24 hours.";
            currentStatus = "<span class=\"coss-badge\" style=\"background-color:#fef3c7; color:#92400e; border-color:#fde68a;\">Expiring Within 24 Hours</span>";
            noticeSection = "<div class=\"coss-alert\" style=\"border-left-color:#d97706;\">"
                    + "<strong>Automatic Deletion Approaching</strong>"
                    + "<div class=\"coss-alert-sub\">All associated payload documents will be permanently purged upon expiration. If recipients still require these documents, please remind them to download immediately.</div></div>";
        }

        // Files badges
        StringBuilder filesSection = new StringBuilder();
        if (form.getUploadFilePath() != null && !form.getUploadFilePath().isBlank()) {
            String[] fList = form.getUploadFilePath().split(",");
            for (String f : fList) {
                String clean = f.trim();
                if (!clean.isEmpty()) {
                    filesSection.append("<span class=\"coss-badge-tag\">").append(esc(clean)).append("</span>");
                }
            }
        }
        if (filesSection.length() == 0) {
            filesSection.append("<span class=\"coss-badge-tag\">Payload Documents</span>");
        }

        // To Badges
        String[] toAddresses = parseEmailAddresses(form.getEmailto());
        StringBuilder toBadges = new StringBuilder();
        if (toAddresses.length > 0) {
            for (String addr : toAddresses) {
                toBadges.append("<span class=\"coss-badge-tag\">").append(esc(addr)).append("</span>");
            }
        } else {
            toBadges.append("<span class=\"coss-badge-tag\">").append(esc(form.getEmailto())).append("</span>");
        }

        String expiryTimeStr = form.getExpiretime() != null
                ? form.getExpiretime().format(DATE_TIME_FORMATTER)
                : "Scheduled";

        return tmpl.replace("{{STATUS_BADGES}}", statusBadges)
                   .replace("{{ALERT_TITLE}}", alertTitle)
                   .replace("{{ALERT_SUBTITLE}}", alertSubtitle)
                   .replace("{{SUBJECT}}", esc(form.getSubjectto() != null ? form.getSubjectto() : "File Transfer"))
                   .replace("{{FILES_SECTION}}", filesSection.toString())
                   .replace("{{TO_BADGES}}", toBadges.toString())
                   .replace("{{EXPIRY_TIME}}", expiryTimeStr)
                   .replace("{{CURRENT_STATUS}}", currentStatus)
                   .replace("{{NOTICE_SECTION}}", noticeSection);
    }

    private static String simplifyUserAgent(String ua) {
        if (ua == null || ua.isBlank()) {
            return "Web Browser (Direct Client)";
        }
        if (ua.contains("Edg/")) return "Microsoft Edge / Windows";
        if (ua.contains("Chrome/") && !ua.contains("Edg/")) return "Google Chrome / Desktop";
        if (ua.contains("Firefox/")) return "Mozilla Firefox";
        if (ua.contains("Safari/") && !ua.contains("Chrome/")) return "Apple Safari";
        if (ua.length() > 50) return ua.substring(0, 47) + "...";
        return ua;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
