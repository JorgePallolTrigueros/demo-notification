package com.shoppingcart.notification.dao.repository;

import com.shoppingcart.notification.dao.entity.CampaignEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CampaignRepository extends JpaRepository<CampaignEntity, Long> {

    List<CampaignEntity> findAllByEnabled(boolean enabled);

    @Query("""
            select c from CampaignEntity c
            where c.enabled = true and (c.endedAt is null or c.endedAt > current_timestamp)
            """)
    List<CampaignEntity> active();

    @Query("""
            select distinct c from CampaignEntity c join c.users u
            where u.email = :userId and c.enabled = true
            and (c.endedAt is null or c.endedAt > current_timestamp)
            """)
    List<CampaignEntity> findByUserId(@Param("userId") String userId);
}
