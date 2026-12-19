package com.shoppingcart.notification.user.listener;

import com.shoppingcart.notification.config.DeliveryEnabled;
import com.shoppingcart.notification.config.EmailConfig;
import com.shoppingcart.notification.config.MessageReader;
import com.shoppingcart.notification.mail.MailSenderService;
import com.shoppingcart.notification.user.dto.UserDto;
import com.shoppingcart.notification.util.EmailUtil;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import java.net.URI;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
@DeliveryEnabled
public class UserListener {
    private final MessageReader reader;
    private final MailSenderService mail;
    private final String base;

    public UserListener(MessageReader reader, MailSenderService mail,
                        @Value("${notification.mail.reset-url}") URI resetUrl) {
        this.reader = reader;
        this.mail = mail;
        boolean local = "http".equals(resetUrl.getScheme()) &&
                ("127.0.0.1".equals(resetUrl.getHost()) || "localhost".equals(resetUrl.getHost()));
        if (resetUrl.getHost() == null || resetUrl.getQuery() != null || resetUrl.getFragment() != null
                || resetUrl.getUserInfo() != null || (!local && !"https".equals(resetUrl.getScheme()))) {
            throw new IllegalStateException("RESET_URL debe ser HTTPS o una URL local.");
        }
        this.base = resetUrl.toASCIIString().replaceFirst("/+$", "");
    }

    @JmsListener(destination = "${active-mq.recovery-queue}")
    public void read(Message message) throws JMSException {
        reader.read(message, UserDto.class)
                .filter(user -> EmailConfig.validAddress(user.getEmail()))
                .filter(user -> user.getToken() != null && user.getToken().matches("[A-Za-z0-9_-]{16,256}"))
                .ifPresent(user -> mail.send(user.getEmail(), "Recuperación de contraseña",
                        EmailUtil.buildPasswordResetEmail(user, base + "/" + user.getToken()), Optional.empty()));
    }

    @JmsListener(destination = "${active-mq.changed-queue}")
    public void readPasswordChanged(Message message) throws JMSException {
        reader.read(message, UserDto.class).filter(user -> EmailConfig.validAddress(user.getEmail()))
                .ifPresent(user -> mail.send(user.getEmail(), "Contraseña cambiada",
                        EmailUtil.buildPasswordChangeEmail(user), Optional.empty()));
    }
}
