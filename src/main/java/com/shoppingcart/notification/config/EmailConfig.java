package com.shoppingcart.notification.config;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
@DeliveryEnabled
public class EmailConfig {

    @Bean
    public JavaMailSender mailSender(@Value("${notification.mail.host}") String host,
                                      @Value("${notification.mail.port}") int port,
                                      @Value("${notification.mail.sender}") String sender,
                                      @Value("${notification.mail.password}") String password) {
        Assert.hasText(host, "Falta SMTP_HOST");
        Assert.hasText(password, "Falta SMTP_PASSWORD");
        Assert.isTrue(validAddress(sender), "Revisa SMTP_USER");
        JavaMailSenderImpl mail = new JavaMailSenderImpl();
        mail.setHost(host);
        mail.setPort(port);
        mail.setUsername(sender);
        mail.setPassword(password);
        Properties props = mail.getJavaMailProperties();
        props.setProperty("mail.smtp.auth", "true");
        props.setProperty("mail.smtp.starttls.enable", "true");
        props.setProperty("mail.smtp.starttls.required", "true");
        props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        props.setProperty("mail.smtp.connectiontimeout", "5000");
        props.setProperty("mail.smtp.timeout", "10000");
        props.setProperty("mail.smtp.writetimeout", "10000");
        return mail;
    }

    public static boolean validAddress(String value) {
        if (value == null || value.length() > 254 || value.chars().anyMatch(Character::isISOControl)) {
            return false;
        }
        try {
            InternetAddress address = new InternetAddress(value, true);
            return !address.isGroup() && value.equals(address.getAddress());
        } catch (AddressException ex) {
            return false;
        }
    }
}
