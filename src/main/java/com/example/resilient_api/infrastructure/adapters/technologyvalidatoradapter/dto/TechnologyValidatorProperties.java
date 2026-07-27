package com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties("technology-validator")
public class TechnologyValidatorProperties {
    private String baseUrl;
    private String timeout;
}