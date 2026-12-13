package com.livetracking.fleet.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.livetracking.contracts.api.fleet.VehicleRequest;
import com.livetracking.contracts.api.fleet.VehicleResponse;
import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.NotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@Testcontainers
@Import(TestJwtConfig.class)
class VehicleServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private VehicleService service;

    @Autowired
    private VehicleRepository repository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        reset(rabbitTemplate);
    }

    @Test
    void createsAVehicleAndAnnouncesIt() {
        VehicleResponse response = service.create(new VehicleRequest("CJ-01-TRK", "Volvo FH16", 46.77, 23.62));

        assertThat(response.id()).isNotNull();
        assertThat(response.plate()).isEqualTo("CJ-01-TRK");
        assertThat(response.model()).isEqualTo("Volvo FH16");
        assertThat(response.depotLat()).isEqualTo(46.77);
        assertThat(response.depotLon()).isEqualTo(23.62);
        assertThat(response.free()).isTrue();
        assertThat(repository.findById(response.id())).isPresent();
        verify(rabbitTemplate)
                .convertAndSend(Events.EXCHANGE, Events.VEHICLE_CREATED, new VehicleCreatedEvent(response.id(), 46.77, 23.62));
    }

    @Test
    void normalisesThePlate() {
        VehicleResponse response = service.create(new VehicleRequest(" cj-09-trk ", "MAN TGX", 46.75, 23.57));

        assertThat(response.plate()).isEqualTo("CJ-09-TRK");
        assertThat(repository.findById(response.id())).get().extracting(Vehicle::getPlate).isEqualTo("CJ-09-TRK");
    }

    @Test
    void rejectsADuplicatePlateIgnoringCase() {
        service.create(new VehicleRequest("CJ-09-TRK", "MAN TGX", 46.75, 23.57));
        reset(rabbitTemplate);

        assertThatThrownBy(() -> service.create(new VehicleRequest(" cj-09-trk ", "DAF XF", 46.76, 23.58)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A vehicle with plate CJ-09-TRK already exists.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void updatesAVehicle() {
        VehicleResponse created = service.create(new VehicleRequest("CJ-01-TRK", "Volvo FH16", 46.77, 23.62));
        reset(rabbitTemplate);

        VehicleResponse updated = service.update(created.id(), new VehicleRequest("cj-01-trk", "Scania R450", 46.80, 23.70));

        assertThat(updated.plate()).isEqualTo("CJ-01-TRK");
        assertThat(updated.model()).isEqualTo("Scania R450");
        assertThat(updated.depotLat()).isEqualTo(46.80);
        assertThat(updated.depotLon()).isEqualTo(23.70);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void deletesAVehicleAndAnnouncesIt() {
        VehicleResponse created = service.create(new VehicleRequest("CJ-01-TRK", "Volvo FH16", 46.77, 23.62));
        reset(rabbitTemplate);

        service.delete(created.id());

        assertThat(repository.findById(created.id())).isEmpty();
        verify(rabbitTemplate)
                .convertAndSend(Events.EXCHANGE, Events.VEHICLE_DELETED, new VehicleDeletedEvent(created.id()));
    }

    @Test
    void deletingAnUnknownVehicleFailsWithoutAnEvent() {
        assertThatThrownBy(() -> service.delete(UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Vehicle not found.");
        verifyNoInteractions(rabbitTemplate);
    }
}
