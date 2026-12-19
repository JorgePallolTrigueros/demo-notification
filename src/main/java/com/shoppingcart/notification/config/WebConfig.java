package com.shoppingcart.notification.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@Profile("!externo")
public class WebConfig implements WebMvcConfigurer {

    @Value("${CORS_ORIGIN:http://localhost:4200}")
    private String origin;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (!origin.isBlank() && !origin.contains("*")) {
            registry.addMapping("/v1/notification/**").allowedOrigins(origin)
                    .allowedMethods("GET", "POST").allowedHeaders("Content-Type");
        }
    }
}
