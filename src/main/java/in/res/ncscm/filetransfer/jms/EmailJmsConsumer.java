package in.res.ncscm.filetransfer.jms;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.email.EmailService;
import in.res.ncscm.filetransfer.service.AuditService;

@Component
public class EmailJmsConsumer {

    @Autowired
    private EmailService emailService;

    @Autowired
    private AuditService auditService;

    @JmsListener(destination = JmsConfig.EMAIL_QUEUE)
    public void receiveEmailTransferMessage(EmailTransferMessage message) {
        System.out.println("[JMS CONSUMER] Dequeued email message for recipient: " + message.getEmailto());

        uploadFormBean formBean = message.toUploadFormBean();

        try {
            emailService.sendTransferNotification(formBean, message.getFileNameList(), message.getFilePathList());
            System.out.println("[JMS CONSUMER] HTML email notification delivered successfully to: " + message.getEmailto());

            auditService.log(
                message.getFromEmail(),
                "EMAIL_DISPATCH_JMS",
                "FILE_TRANSFER",
                "SUCCESS",
                "127.0.0.1",
                "Asynchronous JMS email delivered to " + message.getEmailto() + " (" + message.getFileNameList().size() + " file(s))"
            );
        } catch (Exception ex) {
            System.err.println("[JMS CONSUMER ERROR] Failed to deliver asynchronous email: " + ex.getMessage());
            ex.printStackTrace();

            auditService.log(
                message.getFromEmail(),
                "EMAIL_DISPATCH_JMS",
                "FILE_TRANSFER",
                "FAILED",
                "127.0.0.1",
                "Asynchronous JMS email delivery failed for " + message.getEmailto() + ": " + ex.getMessage()
            );
        }
    }
}

