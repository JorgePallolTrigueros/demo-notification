package com.shoppingcart.notification.campaign.service;

import com.shoppingcart.notification.dao.entity.CampaignEntity;
import com.shoppingcart.notification.dao.entity.ProductEntity;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DiscountTests {
    @Test
    void acumulaSoloDescuentosDelProductoSinCambiarLaEntidad() {
        ProductEntity item = new ProductEntity();
        item.setId(1L);
        item.setPrice(10.0);
        var campaign = new CampaignEntity("Día", "Lectura", new BigDecimal("0.60"), 3, true);
        campaign.setProducts(List.of(item));
        var other = new CampaignEntity("Otra", "Arte", new BigDecimal("0.50"), 2, true);
        assertThat(CampaignService.offer(item, List.of(campaign, other)).price()).isEqualByComparingTo("4.00");
        other.setProducts(List.of(item));
        assertThat(CampaignService.offer(item, List.of(campaign, other)).price()).isEqualByComparingTo("0.00");
        assertThat(item.getPrice()).isEqualTo(10.0);
    }
}
