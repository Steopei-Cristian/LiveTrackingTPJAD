package com.livetracking.simulator;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.simulator.fleet.FleetBootstrap;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
class GpsSimulatorApplicationTests {

    @MockitoBean
    FleetBootstrap fleetBootstrap;

    @Test
    void contextLoads() {
        assertThat(fleetBootstrap).isNotNull();
    }
}
