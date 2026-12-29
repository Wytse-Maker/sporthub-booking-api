package com.sporthub.booking.infrastructure.web.controller;

import com.sporthub.booking.domain.model.EventAvailability;
import com.sporthub.booking.domain.port.in.CancelBookingUseCase;
import com.sporthub.booking.domain.port.in.CreateBookingUseCase;
import com.sporthub.booking.domain.port.in.GetBookingUseCase;
import com.sporthub.booking.domain.port.in.GetEventAvailabilityUseCase;
import com.sporthub.booking.domain.port.in.GetSportEventsUseCase;
import com.sporthub.booking.infrastructure.config.SecurityConfig;
import com.sporthub.booking.infrastructure.config.WebConfig;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
        SportEventController.class,
        BookingController.class
})
@Import({
        SecurityConfig.class,
        WebConfig.class
})
@ActiveProfiles("cloud")
@TestPropertySource(
        properties = "sporthub.demo.access-token=" + CloudSecurityTest.TEST_TOKEN
)
class CloudSecurityTest {

    static final String TEST_TOKEN =
            "0123456789abcdef0123456789abcdef"
                    + "0123456789abcdef0123456789abcdef";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private MockMvc mockMvc;

    @MockitoBean
    private GetSportEventsUseCase getSportEventsUseCase;

    @MockitoBean
    private GetEventAvailabilityUseCase getEventAvailabilityUseCase;

    @MockitoBean
    private CreateBookingUseCase createBookingUseCase;

    @MockitoBean
    private CancelBookingUseCase cancelBookingUseCase;

    @MockitoBean
    private GetBookingUseCase getBookingUseCase;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(securityFilterChain)
                .build();
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(
                        get("/api/sport-events/10/availability")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(getEventAvailabilityUseCase);
    }

    @Test
    void shouldRejectRequestWithInvalidToken() throws Exception {

        mockMvc.perform(
                        get("/api/sport-events/10/availability")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer invalid-token"
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(getEventAvailabilityUseCase);
    }

    @Test
    void shouldAllowRequestWithValidToken() throws Exception {

        EventAvailability availability = new EventAvailability(
                10L,
                20,
                7,
                13,
                false,
                35
        );

        when(getEventAvailabilityUseCase.getEventAvailability(10L))
                .thenReturn(availability);

        mockMvc.perform(
                        get("/api/sport-events/10/availability")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + TEST_TOKEN
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sportEventId").value(10))
                .andExpect(jsonPath("$.availableTickets").value(13));
    }

    @Test
    void shouldRejectBookingCreationWithoutToken() throws Exception {

        mockMvc.perform(
                        post("/api/bookings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "userId": 1,
                                            "sportEventId": 10,
                                            "numberOfTickets": 2
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(createBookingUseCase);
    }

    @Test
    void shouldRejectBookingCancellationWithoutToken() throws Exception {

        mockMvc.perform(
                        patch("/api/bookings/1/cancel")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cancelBookingUseCase);
    }

    @Test
    void shouldAllowCorsPreflightFromAllowedOrigin() throws Exception {

        mockMvc.perform(
                        options("/api/sport-events/10/availability")
                                .header(
                                        HttpHeaders.ORIGIN,
                                        "http://localhost:8085"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                        "GET"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                        "authorization"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:8085"
                ));
    }

    @Test
    void shouldRejectCorsPreflightFromUnknownOrigin() throws Exception {

        mockMvc.perform(
                        options("/api/sport-events/10/availability")
                                .header(
                                        HttpHeaders.ORIGIN,
                                        "https://example.com"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                        "GET"
                                )
                )
                .andExpect(status().isForbidden());
    }
}