package com.shoppingcart.notification.invoice.listener;

import com.shoppingcart.notification.config.DeliveryEnabled;
import com.shoppingcart.notification.config.EmailConfig;
import com.shoppingcart.notification.config.MessageReader;
import com.shoppingcart.notification.invoice.dto.InvoiceShoppingCartDto;
import com.shoppingcart.notification.invoice.generator.InvoiceGenerator;
import com.shoppingcart.notification.mail.MailSenderService;
import com.shoppingcart.notification.util.EmailUtil;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import java.math.BigDecimal;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
@DeliveryEnabled
@RequiredArgsConstructor
public class InvoiceShoppingCartListener {
    private final MessageReader reader;
    private final MailSenderService mail;
    private final InvoiceGenerator pdf;

    @JmsListener(destination = "${active-mq.queue}")
    public void read(Message message) throws JMSException {
        reader.read(message, InvoiceShoppingCartDto.class).filter(InvoiceShoppingCartListener::valid)
                .ifPresent(invoice -> mail.send(invoice.getEmail(), "Factura de tu compra",
                        EmailUtil.buildHtmlInvoice(invoice), Optional.of(pdf.generate(invoice))));
    }

    private static boolean valid(InvoiceShoppingCartDto invoice) {
        return EmailConfig.validAddress(invoice.getEmail()) && invoice.getDatetime() != null
                && invoice.getId() != null && !invoice.getId().isBlank() && invoice.getId().length() <= 100
                && amount(invoice.getTotal()) && amount(invoice.getTotalTax()) && amount(invoice.getSubtotal())
                && invoice.getProducts() != null && !invoice.getProducts().isEmpty()
                && invoice.getProducts().size() <= 500
                && invoice.getProducts().stream().allMatch(item -> item != null
                    && item.getName() != null && item.getName().length() <= 255
                    && amount(item.getPrice()) && amount(item.getSubtotal()) && amount(item.getQuantity()));
    }

    private static boolean amount(BigDecimal value) {
        return value != null && value.precision() <= 32 && value.scale() >= -12 && value.scale() <= 16;
    }
}
