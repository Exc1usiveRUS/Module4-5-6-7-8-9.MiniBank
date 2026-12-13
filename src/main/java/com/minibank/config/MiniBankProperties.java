package com.minibank.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "minibank")
public record MiniBankProperties(BigDecimal largeTransferThreshold) {
    public MiniBankProperties {
        if (largeTransferThreshold == null || largeTransferThreshold.signum() <= 0) {
            throw new IllegalArgumentException("minibank.large-transfer-threshold должен быть больше нуля");
        }
    }
}
