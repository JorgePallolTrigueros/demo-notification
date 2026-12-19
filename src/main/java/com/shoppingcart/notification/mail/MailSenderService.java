package com.shoppingcart.notification.mail;

import com.shoppingcart.notification.invoice.dto.GeneratedFileDto;
import java.util.Optional;

public interface MailSenderService {
    void send(String destination, String title, String html, Optional<GeneratedFileDto> attachment);
}
