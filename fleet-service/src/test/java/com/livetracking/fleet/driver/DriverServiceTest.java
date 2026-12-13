package com.livetracking.fleet.driver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.api.fleet.DriverCreateRequest;
import com.livetracking.contracts.api.fleet.DriverResponse;
import com.livetracking.fleet.auth.AuthClient;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.common.UpstreamException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository repository;

    @Mock
    private AuthClient authClient;

    @Mock
    private Availability availability;

    private DriverService service;

    @BeforeEach
    void setUp() {
        service = new DriverService(repository, authClient, availability);
    }

    @Test
    void createsTheLoginFirstThenTheDriver() {
        UUID userId = UUID.randomUUID();
        when(authClient.createDriverLogin("ion@livetracking.test", "secret123")).thenReturn(userId);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DriverResponse response = service.create(new DriverCreateRequest(
                "ion@livetracking.test", "secret123", "Ion Pop", "+40 700 111 222", "CJ-C-123"));

        InOrder order = inOrder(authClient, repository);
        order.verify(authClient).createDriverLogin("ion@livetracking.test", "secret123");
        order.verify(repository).save(any(Driver.class));
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.name()).isEqualTo("Ion Pop");
        assertThat(response.free()).isTrue();
    }

    @Test
    void savesNothingWhenAuthIsDown() {
        when(authClient.createDriverLogin(any(), any()))
                .thenThrow(new UpstreamException("The auth service could not be reached."));

        assertThatThrownBy(() -> service.create(new DriverCreateRequest(
                        "ion@livetracking.test", "secret123", "Ion Pop", "+40 700 111 222", "CJ-C-123")))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The auth service could not be reached.");

        verify(repository, never()).save(any());
    }

    @Test
    void removesTheLoginWhenTheSaveFails() {
        UUID userId = UUID.randomUUID();
        when(authClient.createDriverLogin(any(), any())).thenReturn(userId);
        RuntimeException failure = new RuntimeException("db failure");
        when(repository.save(any())).thenThrow(failure);

        assertThatThrownBy(() -> service.create(new DriverCreateRequest(
                        "ion@livetracking.test", "secret123", "Ion Pop", "+40 700 111 222", "CJ-C-123")))
                .isSameAs(failure);

        verify(authClient).deleteLogin(userId);
    }

    @Test
    void deletingADriverRemovesItsLogin() {
        UUID driverId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Driver driver = new Driver(driverId, userId, "Ion Pop", "+40 700 111 222", "CJ-C-123");
        when(repository.findById(driverId)).thenReturn(Optional.of(driver));
        when(availability.busyDriverIds()).thenReturn(Set.of());

        service.delete(driverId);

        InOrder order = inOrder(repository, authClient);
        order.verify(repository).delete(driver);
        order.verify(authClient).deleteLogin(userId);
    }

    @Test
    void unknownDriverIsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.require(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Driver not found.");
    }

    @Test
    void refusesToDeleteABusyDriver() {
        UUID driverId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Driver driver = new Driver(driverId, userId, "Ion Pop", "+40 700 111 222", "CJ-C-123");
        when(repository.findById(driverId)).thenReturn(Optional.of(driver));
        when(availability.busyDriverIds()).thenReturn(Set.of(driverId));

        assertThatThrownBy(() -> service.delete(driverId))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The driver is on a ride and cannot be deleted.");
        verify(repository, never()).delete(any());
        verify(authClient, never()).deleteLogin(any());
    }
}
