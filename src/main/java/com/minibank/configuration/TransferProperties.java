package com.minibank.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "minibank")
public record TransferProperties(
        @DefaultValue("10000000.00")BigDecimal threshold
        ) {
}
