package in.res.ncscm.filetransfer.jms;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Base64;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.support.converter.MessageConversionException;
import org.springframework.jms.support.converter.MessageConverter;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;

@Configuration
@EnableJms
public class JmsConfig {

    public static final String EMAIL_QUEUE = "ncscm.filetransfer.email.queue";

    @Bean
    public MessageConverter emailJmsMessageConverter() {
        return new MessageConverter() {
            @Override
            public Message toMessage(Object object, Session session) throws JMSException, MessageConversionException {
                try {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
                        oos.writeObject(object);
                    }
                    String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());
                    return session.createTextMessage(base64);
                } catch (Exception e) {
                    throw new MessageConversionException("Could not serialize EmailTransferMessage to JMS TextMessage", e);
                }
            }

            @Override
            public Object fromMessage(Message message) throws JMSException, MessageConversionException {
                if (!(message instanceof TextMessage textMessage)) {
                    throw new MessageConversionException("Expected JMS TextMessage but received: " + message.getClass());
                }
                try {
                    byte[] bytes = Base64.getDecoder().decode(textMessage.getText());
                    try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                        return ois.readObject();
                    }
                } catch (Exception e) {
                    throw new MessageConversionException("Could not deserialize EmailTransferMessage from JMS TextMessage", e);
                }
            }
        };
    }
}
