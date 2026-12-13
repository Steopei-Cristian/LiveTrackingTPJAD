package com.livetracking.simulator.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("simulator")
public record SimulatorProperties(
        @NotNull Duration tick,
        @Positive double speedFactor,
        @NotNull Duration bootstrapRetryInitialDelay,
        @NotNull Duration bootstrapRetryMaxDelay) {

    @AssertTrue(message = "simulator.tick must be positive")
    public boolean hasPositiveTick() {
        return tick != null && !tick.isZero() && !tick.isNegative();
    }

    @AssertTrue(message = "simulator.speed-factor must be finite")
    public boolean hasFiniteSpeedFactor() {
        return Double.isFinite(speedFactor);
    }

    @AssertTrue(message = "simulator bootstrap retry delays must be positive")
    public boolean hasPositiveRetryDelays() {
        return bootstrapRetryInitialDelay != null
                && bootstrapRetryMaxDelay != null
                && !bootstrapRetryInitialDelay.isZero()
                && !bootstrapRetryInitialDelay.isNegative()
                && !bootstrapRetryMaxDelay.isZero()
                && !bootstrapRetryMaxDelay.isNegative();
    }
}
