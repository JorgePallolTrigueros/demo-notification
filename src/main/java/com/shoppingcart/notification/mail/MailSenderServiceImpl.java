package com.shoppingcart.notification.mail;

import com.shoppingcart.notification.campaign.service.CampaignService.CampaignMail;
import com.shoppingcart.notification.config.DeliveryEnabled;
import com.shoppingcart.notification.config.EmailConfig;
import com.shoppingcart.notification.invoice.dto.GeneratedFileDto;
import jakarta.mail.MessagingException;
import jakarta.mail.util.ByteArrayDataSource;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@DeliveryEnabled
@Slf4j
public class MailSenderServiceImpl implements MailSenderService {
    private final JavaMailSender mail;
    private final String sender;

    public MailSenderServiceImpl(JavaMailSender mail, @Value("${notification.mail.sender}") String sender) {
        this.mail = mail;
        this.sender = sender;
    }

    @TransactionalEventListener
    public void deliverCampaign(CampaignMail campaign) {
        try {
            send(campaign.destination(), campaign.title(), campaign.body(), Optional.empty());
        } catch (IllegalStateException ex) {
            log.warn("La campaña se guardó, pero no se pudo entregar un mensaje.");
        }
    }

    @Override
    public void send(String destination, String title, String html, Optional<GeneratedFileDto> attachment) {
        if (!EmailConfig.validAddress(destination) || title == null || title.isBlank()
                || title.length() > 200 || title.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Destinatario o asunto no válido.");
        }
        try {
            var message = mail.createMimeMessage();
            var helper = new MimeMessageHelper(message, attachment.isPresent(), "UTF-8");
            helper.setFrom(sender);
            helper.setTo(destination);
            helper.setSubject(title);
            helper.setText(html, true);
            if (attachment.isPresent()) {
                GeneratedFileDto pdf = attachment.get();
                helper.addAttachment(pdf.getName(), new ByteArrayDataSource(pdf.getFile().readAllBytes(), "application/pdf"));
            }
            mail.send(message);
        } catch (MessagingException | MailException ex) {
            // JMS recibirá un error recuperable sin los datos de conexión ni del destinatario.
            throw new IllegalStateException("No se pudo entregar la notificación.");
        }
    }
}
