package com.shoppingcart.notification.campaign.service;

import com.shoppingcart.notification.campaign.dto.CampaignRequestDto;
import com.shoppingcart.notification.campaign.dto.CampaignResponseDto;
import com.shoppingcart.notification.dao.entity.CampaignEntity;
import com.shoppingcart.notification.dao.entity.ProductEntity;
import com.shoppingcart.notification.dao.entity.UserEntity;
import com.shoppingcart.notification.dao.repository.CampaignRepository;
import com.shoppingcart.notification.dao.repository.ProductRepository;
import com.shoppingcart.notification.dao.repository.UserRepository;
import com.shoppingcart.notification.util.EmailUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CampaignService {
    private final ProductRepository products;
    private final UserRepository users;
    private final CampaignRepository campaigns;
    private final ApplicationEventPublisher events;
    private final Environment environment;

    public record CampaignMail(String destination, String title, String body) {}

    @Transactional
    public CampaignResponseDto createCampaign(CampaignRequestDto request) {
        boolean external = environment.matchesProfiles("externo");
        boolean allUsers = CollectionUtils.isEmpty(request.getUsers());
        if (external && allUsers) {
            throw invalid("Indica los destinatarios de la campaña.");
        }
        List<UserEntity> recipients = allUsers ? users.findAll() : users.findAllById(request.getUsers());
        if (recipients.isEmpty() || !allUsers && recipients.size() != request.getUsers().size()) {
            throw invalid("Revisa los destinatarios y elimina duplicados.");
        }

        BigDecimal discount = BigDecimal.valueOf(Objects.requireNonNullElse(request.getDiscount(), 0.0));
        List<ProductEntity> selection = new ArrayList<>();
        if (!CollectionUtils.isEmpty(request.getProducts())) {
            selection = products.findAllById(request.getProducts());
            if (selection.size() != request.getProducts().size()) {
                throw invalid("Revisa los productos y elimina duplicados.");
            }
        } else if (discount.signum() > 0) {
            selection = products.findAll(PageRequest.of(0, 201)).getContent();
            if (selection.isEmpty() || selection.size() > 200) {
                throw invalid("Selecciona entre 1 y 200 productos para el descuento.");
            }
        }

        CampaignEntity campaign = new CampaignEntity(request.getName().strip(),
                request.getDescription().strip(), discount, request.getDaysDuration(), true);
        campaign.setUsers(new ArrayList<>(recipients));
        campaign.setProducts(new ArrayList<>(selection));
        campaigns.saveAndFlush(campaign);

        // Se prepara el mensaje dentro de la transacción y se entrega solo al confirmarla.
        if (external && environment.getProperty("notification.mail.enabled", Boolean.class, false)) {
            for (UserEntity recipient : recipients) {
                List<CampaignEntity> active = campaigns.findByUserId(recipient.getEmail());
                var offers = selection.stream().map(product -> offer(product, active)).toList();
                events.publishEvent(new CampaignMail(recipient.getEmail(), campaign.getName(),
                        EmailUtil.buildCampaignEmail(request, offers)));
            }
        }
        return response(campaign);
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    // Los precios del catálogo son comunes. La oferta cambia para cada usuario.
    static EmailUtil.Offer offer(ProductEntity product, List<CampaignEntity> active) {
        BigDecimal totalDiscount = active.stream()
                .filter(c -> c.getProducts().stream().anyMatch(p -> p.getId().equals(product.getId())))
                .map(CampaignEntity::getDiscount)
                .reduce(BigDecimal.ZERO, BigDecimal::add).min(BigDecimal.ONE);
        BigDecimal base = BigDecimal.valueOf(product.getPrice());
        BigDecimal price = base.multiply(BigDecimal.ONE.subtract(totalDiscount)).setScale(2, RoundingMode.HALF_UP);
        return new EmailUtil.Offer(product.getName(), base, price);
    }

    public List<CampaignResponseDto> getAllCampaigns(boolean oldCampaigns) {
        return (oldCampaigns ? campaigns.findAll() : campaigns.active())
                .stream().map(CampaignService::response).toList();
    }

    public List<CampaignResponseDto> getCampaignByUserId(String userId) {
        return campaigns.findByUserId(userId).stream().map(c -> {
            CampaignResponseDto dto = response(c);
            dto.setUsers(List.of(userId));
            return dto;
        }).toList();
    }

    private static CampaignResponseDto response(CampaignEntity campaign) {
        CampaignResponseDto dto = new CampaignResponseDto();
        dto.setName(campaign.getName());
        dto.setDescription(campaign.getDescription());
        dto.setDiscount(campaign.getDiscount().doubleValue());
        dto.setDaysDuration(campaign.getDaysDuration());
        dto.setEnabled(campaign.isEnabled() && (campaign.getEndedAt() == null || campaign.getEndedAt().after(new Date())));
        dto.setUsers(campaign.getUsers().stream().map(UserEntity::getEmail).toList());
        dto.setProducts(campaign.getProducts().stream().map(ProductEntity::getId).toList());
        return dto;
    }
}
