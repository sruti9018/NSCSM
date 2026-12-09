package in.res.ncscm.filetransfer.jms;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.bean.uploadFormBean;

@Service
public class EmailJmsProducer {

    @Autowired
    private JmsTemplate jmsTemplate;

    public void sendEmailToQueue(uploadFormBean uploadForm, List<String> fileNameList, List<String> filePathList) {
        sendEmailToQueue(uploadForm, fileNameList, filePathList, 0);
    }

    public void sendEmailToQueue(uploadFormBean uploadForm, List<String> fileNameList, List<String> filePathList, long delayMinutes) {
        EmailTransferMessage message = new EmailTransferMessage(uploadForm, fileNameList, filePathList);
        System.out.println("[JMS PRODUCER] Enqueueing email transfer notification for recipient: " + uploadForm.getEmailto());
        if (delayMinutes > 0) {
            long deliveryAt = System.currentTimeMillis() + (delayMinutes * 60_000L);
            jmsTemplate.convertAndSend(JmsConfig.EMAIL_QUEUE, message, outbound -> {
                outbound.setLongProperty("_AMQ_SCHED_DELIVERY", deliveryAt);
                return outbound;
            });
            System.out.println("[JMS PRODUCER] Email scheduled in " + delayMinutes + " minute(s)");
        } else {
            jmsTemplate.convertAndSend(JmsConfig.EMAIL_QUEUE, message);
        }
        System.out.println("[JMS PRODUCER] Message successfully sent to queue: " + JmsConfig.EMAIL_QUEUE);
    }
}

