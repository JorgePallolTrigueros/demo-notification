package com.shoppingcart.notification.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shoppingcart.notification.constant.AppConstant;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageReader {
    private final ObjectMapper mapper;

    public <T> Optional<T> read(Message message, Class<T> target) throws JMSException {
        if (!(message instanceof TextMessage text)) {
            return Optional.empty();
        }
        String id = text.getStringProperty(AppConstant.TYPE);
        if (id == null) {
            return Optional.empty();
        }
        // El tipo lo decide el receptor. La cabecera solo identifica el contrato del productor.
        String type = id.substring(id.lastIndexOf('.') + 1);
        String expected = target.getSimpleName();
        if (!type.equals(expected) && !type.equals(expected.replaceFirst("Dto$", ""))) {
            return Optional.empty();
        }
        String body = text.getText();
        if (body == null || body.length() > 512_000) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(mapper.readerFor(target)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(body));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }
}
