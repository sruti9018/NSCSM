package in.res.ncscm.filetransfer.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.dao.uploadFormDao;
import in.res.ncscm.filetransfer.email.EmailService;

/**
 * Periodically removes files whose transfer expiry time has passed.
 *
 * <p>For every expired transfer the physical file is deleted from storage and
 * the matching {@code file_shares} row is removed. Each cleanup is written to
 * the audit log so expirations remain traceable.</p>
 */
@Service
public class ExpiredFileCleanupService {

    private static final Logger logger = LoggerFactory.getLogger(ExpiredFileCleanupService.class);

    private final uploadFormDao uploadformdao;
    private final StorageService storageService;
    private final AuditService auditService;
    private final EmailService emailService;
    private final boolean cleanupEnabled;

    public ExpiredFileCleanupService(uploadFormDao uploadformdao,
                                     StorageService storageService,
                                     AuditService auditService,
                                     EmailService emailService,
                                     @Value("${filetransfer.cleanup.enabled:true}") boolean cleanupEnabled) {
        this.uploadformdao = uploadformdao;
        this.storageService = storageService;
        this.auditService = auditService;
        this.emailService = emailService;
        this.cleanupEnabled = cleanupEnabled;
        logger.info("Expired file cleanup initialized (enabled={}, storage={})",
                cleanupEnabled, storageService.getUploadDirectory());
    }

    @Scheduled(
            initialDelayString = "${filetransfer.cleanup.initial-delay-ms:60000}",
            fixedDelayString = "${filetransfer.cleanup.interval-ms:900000}")
    public void removeExpiredFiles() {
        if (!cleanupEnabled) {
            logger.debug("Expired file cleanup is disabled");
            return;
        }

        List<uploadFormBean> expiredTransfers;
        try {
            expiredTransfers = uploadformdao.getExpiredUploadForms(LocalDateTime.now());
        } catch (Exception e) {
            logger.error("Expired file cleanup could not load expired transfers: {}", e.getMessage(), e);
            return;
        }

        if (expiredTransfers.isEmpty()) {
            logger.debug("Expired file cleanup: no expired transfers found");
            return;
        }

        int deletedFiles = 0;
        int removedRecords = 0;
        int failures = 0;

        for (uploadFormBean transfer : expiredTransfers) {
            String storedName = transfer.getUploadFilePath();

            try {
                boolean fileDeleted = false;
                if (storedName != null && !storedName.trim().isEmpty()) {
                    fileDeleted = storageService.deleteStoredFile(storedName);
                    if (fileDeleted) {
                        deletedFiles++;
                    }
                }

                int rows = uploadformdao.deleteUploadFormById(transfer.getId());
                removedRecords += rows;

                // Send final expiration and purge alert to file owner
                try {
                    emailService.sendExpiryNoticeAlert(transfer, true);
                } catch (Exception alertEx) {
                    logger.warn("Could not dispatch expiry purge alert for transfer #{}: {}", transfer.getId(), alertEx.getMessage());
                }

                String detail = "Removed expired transfer #" + transfer.getId()
                        + " (file: " + (storedName != null && !storedName.trim().isEmpty() ? storedName : "none")
                        + ", expired: " + transfer.getExpiretime() + ")"
                        + (fileDeleted ? "" : " - file was already absent from storage");
                auditService.log("System", "EXPIRED_FILE_CLEANUP", "FILE_TRANSFER", "SUCCESS", "127.0.0.1", detail);
            } catch (Exception e) {
                failures++;
                logger.error("Failed to remove expired transfer #{} (file '{}'): {}",
                        transfer.getId(), storedName, e.getMessage(), e);
                auditService.log("System", "EXPIRED_FILE_CLEANUP", "FILE_TRANSFER", "FAILED", "127.0.0.1",
                        "Could not remove expired transfer #" + transfer.getId()
                                + " (file: " + storedName + "): " + e.getMessage());
            }
        }

        logger.info("Expired file cleanup complete: {} file(s) deleted, {} record(s) removed, {} failure(s)",
                deletedFiles, removedRecords, failures);
    }

    /**
     * Checks for transfers that will expire within the next 24 hours and sends an advance
     * warning alert to the uploader once per transfer.
     */
    @Scheduled(
            initialDelayString = "${filetransfer.cleanup.warning-initial-delay-ms:30000}",
            fixedDelayString = "${filetransfer.cleanup.warning-interval-ms:900000}")
    public void sendExpiringSoonWarnings() {
        if (!cleanupEnabled) {
            return;
        }
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime window = now.plusHours(24);
            List<uploadFormBean> expiringSoon = uploadformdao.getExpiringSoonUploadForms(now, window);
            if (expiringSoon != null && !expiringSoon.isEmpty()) {
                logger.info("Found {} transfer(s) expiring within 24 hours. Dispatching advance warnings...", expiringSoon.size());
                for (uploadFormBean transfer : expiringSoon) {
                    try {
                        emailService.sendExpiryNoticeAlert(transfer, false);
                        uploadformdao.markExpiryWarningSent(transfer.getId());
                    } catch (Exception ex) {
                        logger.error("Failed to send 24h expiry warning for transfer #{}: {}", transfer.getId(), ex.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error checking expiring transfers for 24h warning: {}", e.getMessage(), e);
        }
    }
}
