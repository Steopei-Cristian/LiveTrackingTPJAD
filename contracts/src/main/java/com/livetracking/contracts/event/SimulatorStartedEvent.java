package com.livetracking.contracts.event;

import java.time.Instant;

/**
 * Published by the GPS simulator under {@link Events#SIMULATOR_STARTED} when it boots. The simulator keeps its state in
 * memory, so fleet-service resets in-progress rides to planned and tracking-service resets its unfinished rides.
 *
 * @param startedAt the moment the simulator started
 */
public record SimulatorStartedEvent(Instant startedAt) {}
