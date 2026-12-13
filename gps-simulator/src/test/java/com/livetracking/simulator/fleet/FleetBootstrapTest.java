package com.livetracking.simulator.fleet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.event.SimulatorStartedEvent;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import com.livetracking.simulator.config.SimulatorProperties;
import com.livetracking.simulator.state.SimulatorEventPublisher;
import com.livetracking.simulator.state.SimulatorState;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
class FleetBootstrapTest {

    @Mock
    FleetClient fleetClient;

    @Mock
    SimulatorEventPublisher publisher;

    @Test
    void retriesFleetUntilAvailableThenLoadsFleetBeforeAnnouncingStartup() {
        UUID vehicleId = UUID.randomUUID();
        SimulatorState state = new SimulatorState();
        when(fleetClient.getVehicles())
                .thenThrow(new ResourceAccessException("not ready"))
                .thenReturn(List.of(new InternalVehicleResponse(vehicleId, 46.77, 23.62)));
        doAnswer(invocation -> {
                    assertThat(state.vehicleCount()).isEqualTo(1);
                    return null;
                })
                .when(publisher).simulatorStarted(any(SimulatorStartedEvent.class));
        var properties = new SimulatorProperties(
                Duration.ofSeconds(1), 10,
                Duration.ofMillis(1), Duration.ofMillis(2));
        Instant instant = Instant.parse("2026-12-13T10:00:00Z");
        FleetBootstrap bootstrap = new FleetBootstrap(
                fleetClient, state, publisher, properties, Clock.fixed(instant, ZoneOffset.UTC));

        bootstrap.run(new DefaultApplicationArguments());

        assertThat(state.vehicleCount()).isEqualTo(1);
        verify(fleetClient, times(2)).getVehicles();
        verify(publisher).simulatorStarted(new SimulatorStartedEvent(instant));
    }
}
