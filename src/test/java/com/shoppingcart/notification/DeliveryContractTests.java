package com.shoppingcart.notification;

import com.shoppingcart.notification.campaign.dto.CampaignRequestDto;
import com.shoppingcart.notification.campaign.service.CampaignService;
import jakarta.jms.ConnectionFactory;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.config.JmsListenerEndpointRegistry;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ActiveProfiles("externo")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:delivery-tests;MODE=MySQL;NON_KEYWORDS=USER;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=test",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "notification.mail.enabled=true",
        "notification.mail.stock-email=stock@example.invalid",
        "notification.mail.sender=salida@example.invalid",
        "notification.mail.reset-url=https://example.invalid/reset",
        "spring.jms.listener.auto-startup=false"
})
class DeliveryContractTests {
    @MockitoBean ConnectionFactory broker;
    @MockitoBean JavaMailSender client;
    @Autowired CampaignService campaigns;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate db;
    @Autowired JmsListenerEndpointRegistry listeners;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String key = UUID.randomUUID().toString();
        registry.add("notification.service-key", () -> key);
    }

    @Test
    void seRegistranCuatroColasSinArrancarLosConsumidores() {
        assertThat(listeners.getListenerContainers()).hasSize(4)
                .allSatisfy(container -> assertThat(container.isRunning()).isFalse());
        verifyNoInteractions(client);
    }

    @Test
    void soloSeEntregaCorreoTrasUnaConfirmacionDeLaBase() throws Exception {
        db.update("INSERT INTO `user` (email) VALUES (?)", "ana@example.invalid");
        db.update("INSERT INTO category (id, description) VALUES ('libro', 'Novelas')");
        db.update("INSERT INTO product (name, description, price, quantity, category_id) VALUES (?, ?, ?, ?, ?)",
                "Libro <azul>", "Ficción", 12.50, 20, "libro");
        CampaignRequestDto request = new CampaignRequestDto();
        request.setUsers(List.of("ana@example.invalid"));
        request.setName("Oferta de libros");
        request.setDescription("Ahorra en <novelas>");
        request.setDaysDuration(2);
        request.setDiscount(0.20);
        transactions.executeWithoutResult(status -> {
            campaigns.createCampaign(request);
            status.setRollbackOnly();
        });
        verifyNoInteractions(client);
        var message = new MimeMessage(Session.getInstance(new Properties()));
        when(client.createMimeMessage()).thenReturn(message);
        var result = campaigns.createCampaign(request);
        assertThat(result.getProducts()).hasSize(1);
        verify(client).send(message);
        assertThat(message.getContent().toString()).contains("Libro &lt;azul&gt;", "10.00", "&lt;novelas&gt;");
    }
}
