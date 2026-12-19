package com.shoppingcart.notification;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.assertj.core.api.Assertions.assertThat;

class CampaignSchemaTests {
    @Test
    void elScriptCreaLasTresTablasEnUnaBaseDePruebaConUsuariosYProductos() {
        var db = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2)
                .setName("schema-" + UUID.randomUUID() + ";MODE=MySQL;NON_KEYWORDS=USER").build();
        try {
            var jdbc = new JdbcTemplate(db);
            jdbc.execute("CREATE TABLE `user` (email VARCHAR(255) PRIMARY KEY)");
            jdbc.execute("CREATE TABLE product (id BIGINT PRIMARY KEY)");
            new ResourceDatabasePopulator(new FileSystemResource("sql/campaign.sql")).execute(db);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM campaign c JOIN user_campaign u "
                    + "ON c.id_campaign=u.campaign_id JOIN product_campaign p ON p.campaign_id=c.id_campaign",
                    Integer.class)).isZero();
        } finally {
            db.shutdown();
        }
    }
}
