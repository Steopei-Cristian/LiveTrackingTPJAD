package com.livetracking.simulator.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed {@code simulator.*} settings of gps-simulator, validated at startup so that a bad value stops the service
 * instead of producing a silent misbehaviour.
 *
 * @param tick                      interval between two published positions ({@code SIMULATOR_TICK}, default 1 s);
 *                                  not {@code null}, strictly positive
 * @param speedFactor               multiplier applied to simulated time ({@code SIMULATOR_SPEED_FACTOR}, default
 *                                  10): a ride lasts its route duration divided by this factor; positive and finite
 * @param bootstrapRetryInitialDelay first wait before retrying the fleet-service call at startup; not {@code null},
 *                                  strictly positive
 * @param bootstrapRetryMaxDelay    ceiling of the exponentially growing retry wait; not {@code null}, strictly
 *                                  positive
 */
@Validated
@ConfigurationProperties("simulator")
public record SimulatorProperties(
        @NotNull Duration tick,
        @Positive double speedFactor,
        @NotNull Duration bootstrapRetryInitialDelay,
        @NotNull Duration bootstrapRetryMaxDelay) {

    /**
     * Validation rule: the tick must be a non-zero, non-negative duration.
     *
     * @return {@code true} if {@code tick} is set and strictly positive
     */
    @AssertTrue(message = "simulator.tick must be positive")
    public boolean hasPositiveTick() {
        return tick != null && !tick.isZero() && !tick.isNegative();
    }

    /**
     * Validation rule: the speed factor must not be infinite or NaN.
     *
     * @return {@code true} if {@code speedFactor} is a finite number
     */
    @AssertTrue(message = "simulator.speed-factor must be finite")
    public boolean hasFiniteSpeedFactor() {
        return Double.isFinite(speedFactor);
    }

    /**
     * Validation rule: both retry delays must be non-zero, non-negative durations.
     *
     * @return {@code true} if both delays are set and strictly positive
     */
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
