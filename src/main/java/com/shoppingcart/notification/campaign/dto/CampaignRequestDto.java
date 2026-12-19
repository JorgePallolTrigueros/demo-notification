package com.shoppingcart.notification.campaign.dto;

import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CampaignRequestDto {
    @NotBlank @Size(max = 160) @Pattern(regexp = "[^\\p{Cntrl}]+")
    private String name;
    @NotBlank @Size(max = 255)
    private String description;
    @Size(max = 100)
    private List<@NotBlank @Email @Size(max = 254) String> users = new ArrayList<>();
    @DecimalMin("0") @DecimalMax("1")
    private Double discount;
    @Size(max = 200)
    private List<@NotNull @Positive Long> products = new ArrayList<>();
    @Min(1) @Max(365)
    private int daysDuration;
}
