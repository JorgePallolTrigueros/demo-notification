package com.shoppingcart.notification.config;

import jakarta.jms.ConnectionFactory;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
@DeliveryEnabled
public class ActiveMQConfig {
    @Bean
    ConnectionFactory connectionFactory(@Value("${active-mq.broker-url}") String broker,
                                         @Value("${active-mq.username}") String username,
                                         @Value("${active-mq.password}") String password) {
        Assert.hasText(broker, "Falta ACTIVEMQ_URL");
        Assert.hasText(username, "Falta ACTIVEMQ_USER");
        Assert.hasText(password, "Falta ACTIVEMQ_PASSWORD");
        ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(username, password, broker);
        factory.setTrustAllPackages(false);
        return factory;
    }
}
