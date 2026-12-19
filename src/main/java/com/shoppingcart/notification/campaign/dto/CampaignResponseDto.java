package com.shoppingcart.notification.campaign.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CampaignResponseDto extends CampaignRequestDto {
    private boolean enabled;
}
