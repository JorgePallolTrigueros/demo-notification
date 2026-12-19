package com.shoppingcart.notification;

import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestActiveMQController {

    private final Environment environment;

    public TestActiveMQController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/")
    public Map<String, Object> status() {
        return Map.of("service", "demo-notification", "demo", !environment.matchesProfiles("externo"));
    }
}
