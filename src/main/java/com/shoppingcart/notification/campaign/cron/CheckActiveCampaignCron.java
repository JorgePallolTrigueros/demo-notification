package com.shoppingcart.notification.campaign.cron;

import com.shoppingcart.notification.dao.repository.CampaignRepository;
import java.util.Date;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CheckActiveCampaignCron {
    private final CampaignRepository campaigns;

    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void checkCampaigns() {
        Date now = new Date();
        campaigns.findAllByEnabled(true).stream()
                .filter(c -> c.getEndedAt() != null && !c.getEndedAt().after(now))
                .forEach(c -> c.setEnabled(false));
    }
}
