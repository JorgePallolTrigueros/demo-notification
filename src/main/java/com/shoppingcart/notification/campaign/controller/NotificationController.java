package com.shoppingcart.notification.campaign.controller;

import com.shoppingcart.notification.campaign.dto.CampaignRequestDto;
import com.shoppingcart.notification.campaign.dto.CampaignResponseDto;
import com.shoppingcart.notification.campaign.service.CampaignService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/notification")
@RequiredArgsConstructor
public class NotificationController {
    private final CampaignService campaignService;

    @PostMapping("/campaign")
    public CampaignResponseDto createCampaign(@Valid @RequestBody CampaignRequestDto request) {
        return campaignService.createCampaign(request);
    }

    @GetMapping("/campaign")
    public List<CampaignResponseDto> getAllCampaign(@RequestParam(defaultValue = "true") boolean oldCampaigns) {
        return campaignService.getAllCampaigns(oldCampaigns);
    }

    @GetMapping("/campaign/{userId}")
    public List<CampaignResponseDto> getCampaignByUserId(@PathVariable @Email @Size(max = 254) String userId) {
        return campaignService.getCampaignByUserId(userId);
    }
}
