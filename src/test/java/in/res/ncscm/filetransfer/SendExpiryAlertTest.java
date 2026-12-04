package in.res.ncscm.filetransfer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.email.EmailService;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class SendExpiryAlertTest {

    @Autowired
    private EmailService emailService;

    @Test
    public void testSendExpiryAlert() {
        System.out.println("=== PREPARING TEST EXPIRY REMAINDER ALERT EMAIL ===");

        uploadFormBean form = new uploadFormBean();
        form.setFromEmail("sruti9018@gmail.com");
        form.setSubjectto("NCSCM Coastal Zone Management Survey Report 2026");
        form.setEmailto("stakeholders@ncscm.res.in, compliance@ncscm.res.in");
        form.setEmailcc("coastal-division@ncscm.res.in");
        form.setUploadFilePath("NCSCM-CRZ-Spatial-Mapping-2026.pdf, Coastal_Ecological_Assessment.xlsx");
        form.setDescription("Official coastal regulatory zone survey and environmental spatial mapping document payload.");
        form.setPasswordprotection(true);
        form.setExpiretime(LocalDateTime.now().plusHours(18).plusMinutes(30)); // Expiring in ~18 hours

        System.out.println("Dispatching Expiry Reminder Alert synchronously to: " + form.getFromEmail());
        boolean sent = emailService.sendExpiryNoticeAlertSync(form, false); // false = 24h advance reminder alert
        System.out.println("Email dispatch result: " + (sent ? "SUCCESS" : "FAILED"));

        assertTrue(sent, "Email should be successfully dispatched via SMTP");
        System.out.println("=== TEST EMAIL EXECUTION COMPLETED ===");
    }
}
