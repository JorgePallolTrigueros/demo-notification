package com.shoppingcart.notification.config;

import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

@Configuration(proxyBeanMethods = false)
@Profile("!externo")
class DemoDatabase {

    // La inicialización de la muestra nunca debe usar una URL JDBC heredada del entorno.
    @Bean(destroyMethod = "shutdown")
    EmbeddedDatabase demoDataSource() {
        return new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.H2)
                .setName("notification-" + UUID.randomUUID() + ";MODE=MySQL;NON_KEYWORDS=USER;DATABASE_TO_LOWER=TRUE")
                .build();
    }
}
