package com.shoppingcart.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shoppingcart.notification.config.EmailConfig;
import com.shoppingcart.notification.config.MessageReader;
import com.shoppingcart.notification.invoice.dto.GeneratedFileDto;
import com.shoppingcart.notification.invoice.generator.InvoicePdfGenerator;
import com.shoppingcart.notification.invoice.listener.InvoiceShoppingCartListener;
import com.shoppingcart.notification.mail.MailSenderService;
import com.shoppingcart.notification.mail.MailSenderServiceImpl;
import com.shoppingcart.notification.product.listener.ProductListener;
import com.shoppingcart.notification.user.listener.UserListener;
import jakarta.jms.JMSException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import org.apache.activemq.command.ActiveMQTextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationTests {
    private final MailSenderService mail = mock(MailSenderService.class);
    private final MessageReader reader = new MessageReader(new ObjectMapper().findAndRegisterModules());
    private final UserListener users = new UserListener(reader, mail, URI.create("https://example.invalid/reset/"));

    private static ActiveMQTextMessage message(String type, String body) throws JMSException {
        var message = new ActiveMQTextMessage();
        if (type != null) {
            message.setStringProperty("_type", type);
        }
        message.setText(body);
        return message;
    }

    @Test
    void enviaEnlacesSoloAlDestinatarioDelEventoYEscapaElHtml() throws Exception {
        String token = UUID.randomUUID().toString();
        var event = message("com.shoppingcart.user.UserDto", """
                {"email":"ana@example.invalid","name":"<Ana>","token":"%s","extra":"ignorado"}
                """.formatted(token));
        users.read(event);
        verify(mail).send(eq("ana@example.invalid"), eq("Recuperación de contraseña"),
                argThat(body -> body.contains("&lt;Ana&gt;") && body.contains("https://example.invalid/reset/" + token)),
                eq(Optional.empty()));
        users.readPasswordChanged(event);
        verify(mail).send(eq("ana@example.invalid"), eq("Contraseña cambiada"),
                argThat(body -> !body.contains(token)), eq(Optional.empty()));
    }

    @Test
    void descartaCabecerasTiposYContenidoIncorrectos() throws Exception {
        var body = "{\"email\":\"ana@example.invalid\",\"name\":\"Luz\"}";
        users.readPasswordChanged(message(null, body));
        users.readPasswordChanged(message("OtherUserDto", body));
        users.readPasswordChanged(message("UserDto", "no es JSON"));
        users.readPasswordChanged(message("UserDto", "{\"email\":\"ana@example.invalid,leo@example.invalid\"}"));
        users.read(message("UserDto", body));
        users.read(message("UserDto", "{\"email\":\"ana@example.invalid\",\"token\":\"../otra-ruta?test=1\"}"));
        verifyNoInteractions(mail);
    }

    @Test
    void elStockUsaElBuzonConfiguradoSinNecesitarImagen() throws Exception {
        var listener = new ProductListener(reader, mail, "inventario@example.invalid");
        listener.read(message("com.shoppingcart.ProductDto",
                "{\"name\":\"Libro <azul>\",\"quantity\":2,\"galleries\":null}"));
        verify(mail).send(eq("inventario@example.invalid"), anyString(),
                contains("Libro &lt;azul&gt;"), eq(Optional.empty()));
    }

    @Test
    void generaUnaFacturaPdfConElContratoDeLaTienda() throws Exception {
        var listener = new InvoiceShoppingCartListener(reader, mail, new InvoicePdfGenerator());
        listener.read(message("com.shoppingcart.model.InvoiceShoppingCart", """
                {"id":"ABC/123", "email":"ana@example.invalid", "datetime":"2026-03-16T13:40:00+01:00",
                 "businessName":"Tienda <verde>", "businessId":"e1", "subtotal":10,
                 "tax":0.21, "totalTax":2.1, "taxDescription":"IVA", "total":12.1,
                 "products":[{"id":1, "name":"Cuaderno", "quantity":1, "price":10, "subtotal":10}]}
                """));
        verify(mail).send(eq("ana@example.invalid"), anyString(), contains("Tienda &lt;verde&gt;"),
                argThat(file -> file.isPresent() && pdf(file.get())));
    }

    private boolean pdf(GeneratedFileDto file) {
        byte[] header = new byte[5];
        int length = file.getFile().read(header, 0, header.length);
        file.getFile().reset();
        return file.getName().equals("FACTURA_ABC_123.pdf") && length == 5
                && new String(header, StandardCharsets.US_ASCII).equals("%PDF-");
    }

    @Test
    void laConfiguracionExigeTlsYLimitaLosTiemposDeEspera() {
        var configured = (JavaMailSenderImpl) new EmailConfig().mailSender("smtp.example.invalid",
                587, "prueba@example.invalid", UUID.randomUUID().toString());
        assertThat(configured.getJavaMailProperties())
                .containsEntry("mail.smtp.starttls.required", "true")
                .containsEntry("mail.smtp.ssl.checkserveridentity", "true")
                .containsKey("mail.smtp.timeout")
                .doesNotContainKey("mail.debug");
    }

    @Test
    void elRemitenteEsConfigurableYNoSePermitenCabecerasMultiples() throws Exception {
        JavaMailSender client = mock(JavaMailSender.class);
        var message = new MimeMessage(Session.getInstance(new Properties()));
        when(client.createMimeMessage()).thenReturn(message);
        var sender = new MailSenderServiceImpl(client, "salida@example.invalid");
        assertThatIllegalArgumentException().isThrownBy(() ->
                sender.send("ana@example.invalid", "Hola\r\nBcc: otro", "Contenido", Optional.empty()));
        assertThatIllegalArgumentException().isThrownBy(() ->
                sender.send("ana@example.invalid,otro@example.invalid", "Hola", "Contenido", Optional.empty()));
        verifyNoInteractions(client);
        sender.send("ana@example.invalid", "Hola", "Contenido", Optional.empty());
        verify(client).send(message);
        assertThat(message.getFrom()[0].toString()).isEqualTo("salida@example.invalid");
        assertThat(message.getAllRecipients()).hasSize(1);
    }
}
