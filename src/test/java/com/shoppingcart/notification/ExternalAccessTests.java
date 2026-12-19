package com.shoppingcart.notification;

import com.shoppingcart.notification.mail.MailSenderService;
import jakarta.jms.ConnectionFactory;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("externo")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:external-tests;MODE=MySQL;NON_KEYWORDS=USER;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=test",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "notification.mail.enabled=false",
        "spring.jms.listener.auto-startup=false"
})
@AutoConfigureMockMvc
class ExternalAccessTests {
    private static final String API = "/v1/notification/campaign";
    private static final String KEY = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("notification.service-key", () -> KEY);
    }

    @Autowired MockMvc web;
    @Autowired ApplicationContext context;

    @Test
    void exigeClaveParaLeerYParaEscribir() throws Exception {
        web.perform(get(API)).andExpect(status().isUnauthorized());
        web.perform(get(API + "/ana@example.invalid")).andExpect(status().isUnauthorized());
        web.perform(post(API).header("X-Service-Key", "incorrecta")).andExpect(status().isUnauthorized());
        web.perform(get(API).header("X-Service-Key", KEY)).andExpect(status().isOk());
        assertThat(context.getBeansOfType(ConnectionFactory.class)).isEmpty();
        assertThat(context.getBeansOfType(MailSenderService.class)).isEmpty();
    }

    @Test
    void impideEnviosImplicitosATodos() throws Exception {
        web.perform(post(API).header("X-Service-Key", KEY).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Noticias\",\"description\":\"Sin lista\",\"daysDuration\":1}"))
                .andExpect(status().isBadRequest());
    }
}
