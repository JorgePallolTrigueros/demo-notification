package com.shoppingcart.notification;

import com.shoppingcart.notification.campaign.cron.CheckActiveCampaignCron;
import com.shoppingcart.notification.dao.repository.CampaignRepository;
import com.shoppingcart.notification.dao.repository.ProductRepository;
import com.shoppingcart.notification.mail.MailSenderService;
import jakarta.jms.ConnectionFactory;
import java.util.Date;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:invalid:ignorada",
        "spring.jms.listener.auto-startup=false"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class DemoNotificationApplicationTests {
    private static final String API = "/v1/notification/campaign";
    private static final String CAMPAIGN = """
            {"name":"Semana de lectura", "description":"Oferta de prueba", "discount":0.25,
             "daysDuration":7, "products":[1], "users":["ana@example.invalid"]}
            """;
    @Autowired MockMvc web;
    @Autowired CampaignRepository campaigns;
    @Autowired ProductRepository products;
    @Autowired CheckActiveCampaignCron cron;
    @Autowired ApplicationContext context;

    @Test
    void laDemoNoConectaConElExteriorNiEncolaAlVisitarLaRaiz() throws Exception {
        try (var connection = context.getBean(DataSource.class).getConnection()) {
            assertThat(connection.getMetaData().getURL()).startsWith("jdbc:h2:mem:notification-");
        }
        web.perform(get("/")).andExpect(status().isOk()).andExpect(jsonPath("$.demo").value(true));
        assertThat(context.getBeansOfType(JavaMailSender.class)).isEmpty();
        assertThat(context.getBeansOfType(MailSenderService.class)).isEmpty();
        assertThat(context.getBeansOfType(ConnectionFactory.class)).isEmpty();
        assertThat(campaigns.count()).isZero();
    }

    @Test
    void creaConsultaYExpiraUnaCampanaSinModificarLosPrecios() throws Exception {
        web.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(CAMPAIGN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.products[0]").value(1));
        assertThat(products.findById(1L).orElseThrow().getPrice()).isEqualTo(20.0);
        web.perform(get(API + "/ana@example.invalid")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].discount").value(0.25)).andExpect(jsonPath("$[0].enabled").value(true));
        web.perform(get(API + "/leo@example.invalid")).andExpect(jsonPath("$").isEmpty());
        web.perform(get(API).param("oldCampaigns", "false")).andExpect(jsonPath("$.length()").value(1));
        var campaign = campaigns.findAll().get(0);
        campaign.setEndedAt(new Date(0));
        campaigns.flush();
        web.perform(get(API).param("oldCampaigns", "false")).andExpect(jsonPath("$").isEmpty());
        web.perform(get(API + "/ana@example.invalid")).andExpect(jsonPath("$").isEmpty());
        web.perform(get(API)).andExpect(jsonPath("$[0].enabled").value(false));
        cron.checkCampaigns();
        assertThat(campaign.isEnabled()).isFalse();
    }

    @Test
    void campanaInformativaSinDescuentoNiProductos() throws Exception {
        web.perform(post(API).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Noticias\",\"description\":\"Solo en la demo\",\"daysDuration\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.discount").value(0.0))
                .andExpect(jsonPath("$.products").isEmpty()).andExpect(jsonPath("$.users.length()").value(2));
    }

    @Test
    void rechazaLimitesYReferenciasInvalidasAntesDeGuardar() throws Exception {
        for (String invalid : new String[]{CAMPAIGN.replace("0.25", "1.5"), CAMPAIGN.replace("7", "0"),
                CAMPAIGN.replace("[1]", "[1,1]"), CAMPAIGN.replace("[1]", "[999]"),
                CAMPAIGN.replace("ana@", "nadie@"), CAMPAIGN.replace("Semana", "Asunto\\r\\nCc: otro")}) {
            web.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertThat(campaigns.count()).isZero();
    }
}
