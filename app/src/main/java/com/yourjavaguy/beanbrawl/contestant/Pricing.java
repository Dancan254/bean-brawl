package com.yourjavaguy.beanbrawl.contestant;

import java.math.BigDecimal;

public record Pricing(BigDecimal inputPerMillion, BigDecimal outputPerMillion) {

    private static final double ONE_MILLION = 1_000_000.0;

    public double costUsd(int inputTokens, int outputTokens) {
        return (inputTokens * inputPerMillion.doubleValue() + outputTokens * outputPerMillion.doubleValue()) / ONE_MILLION;
    }
}
