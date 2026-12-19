package com.shoppingcart.notification.product.listener;

import com.shoppingcart.notification.config.DeliveryEnabled;
import com.shoppingcart.notification.config.EmailConfig;
import com.shoppingcart.notification.config.MessageReader;
import com.shoppingcart.notification.mail.MailSenderService;
import com.shoppingcart.notification.product.dto.ProductDto;
import com.shoppingcart.notification.util.EmailUtil;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
@DeliveryEnabled
public class ProductListener {
    private final MessageReader reader;
    private final MailSenderService mail;
    private final String destination;

    public ProductListener(MessageReader reader, MailSenderService mail,
                           @Value("${notification.mail.stock-email}") String destination) {
        Assert.isTrue(EmailConfig.validAddress(destination), "Revisa STOCK_EMAIL");
        this.reader = reader;
        this.mail = mail;
        this.destination = destination;
    }

    @JmsListener(destination = "${active-mq.product-low-stock-queue}")
    public void read(Message message) throws JMSException {
        reader.read(message, ProductDto.class)
                .filter(product -> product.getName() != null && !product.getName().isBlank()
                        && product.getQuantity() != null)
                .ifPresent(product -> mail.send(destination, "Aviso de inventario bajo",
                        EmailUtil.buildLowStockNotificationEmail(product), Optional.empty()));
    }
}
