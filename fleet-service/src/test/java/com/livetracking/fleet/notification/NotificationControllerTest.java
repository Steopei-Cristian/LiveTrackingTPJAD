package com.livetracking.fleet.notification;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.NotificationListResponse;
import com.livetracking.contracts.api.fleet.NotificationResponse;
import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class NotificationControllerTest {

    private static final SimpleGrantedAuthority DISPATCHER = new SimpleGrantedAuthority("ROLE_DISPATCHER");
    private static final SimpleGrantedAuthority DRIVER = new SimpleGrantedAuthority("ROLE_DRIVER");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static NotificationResponse sample(UUID id, boolean read) {
        return new NotificationResponse(
                id,
                NotificationType.RIDE_COMPLETED,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Ride completed",
                "Andrei Pop · CJ-02-TRK · A → B",
                Instant.parse("2026-12-16T14:05:01Z"),
                read);
    }

    @Test
    void dispatcherListsNotifications() throws Exception {
        when(notificationService.list())
                .thenReturn(new NotificationListResponse(2, List.of(sample(UUID.randomUUID(), false))));

        mockMvc.perform(get("/api/notifications").with(jwt().authorities(DISPATCHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2))
                .andExpect(jsonPath("$.notifications[0].title").value("Ride completed"))
                .andExpect(jsonPath("$.notifications[0].read").value(false));
    }

    @Test
    void driverIsForbidden() throws Exception {
        mockMvc.perform(get("/api/notifications").with(jwt().authorities(DRIVER)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(notificationService);
    }

    @Test
    void noTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void markReadReturnsTheNotification() throws Exception {
        UUID id = UUID.randomUUID();
        when(notificationService.markRead(id)).thenReturn(sample(id, true));

        mockMvc.perform(post("/api/notifications/{id}/read", id).with(jwt().authorities(DISPATCHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.read").value(true));
    }

    @Test
    void markReadUnknownIs404() throws Exception {
        UUID id = UUID.randomUUID();
        when(notificationService.markRead(id)).thenThrow(new NotFoundException("Notification not found."));

        mockMvc.perform(post("/api/notifications/{id}/read", id).with(jwt().authorities(DISPATCHER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Notification not found."));
    }

    @Test
    void markAllReadReturns204() throws Exception {
        mockMvc.perform(post("/api/notifications/read-all").with(jwt().authorities(DISPATCHER)))
                .andExpect(status().isNoContent());

        verify(notificationService).markAllRead();
    }
}
