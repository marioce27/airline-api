package airline.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import airline.config.AirlineProperties;
import airline.model.Flight;
import airline.model.FlightStatus;
import airline.service.FlightService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import airline.exception.ConflictException;
import java.util.List;

import airline.dto.NewFlight;
import airline.exception.DuplicateFlightNumberException;
import org.springframework.http.MediaType;

@WebMvcTest(ApiController.class)
@EnableConfigurationProperties(AirlineProperties.class)
class FlightControllerTest {

    private static final String VALID_FLIGHT = """
        {
          "flightNumber": "AL999",
          "origin": "TIA",
          "destination": "VIE",
          "departureTime": "2027-05-01T10:00:00",
          "totalSeats": 180
        }
        """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FlightService flightService;

    //helper
    private Flight flightWithId(int id) {
        Flight flight = new Flight("AL101", "TIA", "VIE",
                LocalDateTime.of(2027, 3, 1, 8, 30), 180, FlightStatus.SCHEDULED);
        ReflectionTestUtils.setField(flight, "id", id);
        return flight;
    }

    //get one
    @Test
    void anExistingFlightIsReturnedWithAllItsFields() throws Exception {
        when(flightService.findById(1)).thenReturn(Optional.of(flightWithId(1)));

        mockMvc.perform(get("/api/flights/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.flightNumber").value("AL101"))
                .andExpect(jsonPath("$.origin").value("TIA"))
                .andExpect(jsonPath("$.destination").value("VIE"))
                .andExpect(jsonPath("$.departureTime").value("2027-03-01T08:30:00"))
                .andExpect(jsonPath("$.totalSeats").value(180))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    void anUnknownFlightIsA404Problem() throws Exception {
        when(flightService.findById(99)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/flights/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(404));
    }


    //valid post -> 201 + location + body
    @Test
    void aValidFlightIsCreatedWith201AndItsAddress() throws Exception {

        when(flightService.create(any(NewFlight.class))).thenReturn(flightWithId(7));

        mockMvc.perform(post("/api/flights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_FLIGHT))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/flights/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.flightNumber").value("AL101"));
    }


    // a body breaks a rule -> 400, service is not called
    @Test
    void aFlightThatBreaksARuleIsA400AndNeverReachesTheService() throws Exception {
        mockMvc.perform(post("/api/flights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "flightNumber": "",
                              "origin": "TIA",
                              "destination": "VIE",
                              "departureTime": "2027-05-01T10:00:00",
                              "totalSeats": 0
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        verify(flightService, never()).create(any());
    }

    //taken flight number -> 409
    @Test
    void aTakenFlightNumberIsA409Problem() throws Exception {
        when(flightService.create(any(NewFlight.class)))
                .thenThrow(new DuplicateFlightNumberException("AL999"));

        mockMvc.perform(post("/api/flights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_FLIGHT))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    //delete -> 204
    @Test
    void deletingAFlightAnswers204WithoutABody() throws Exception {

        when(flightService.delete(1)).thenReturn(Optional.of(flightWithId(1)));

        mockMvc.perform(delete("/api/flights/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }


    //delete an unknown flight -> 404
    @Test
    void deletingAnUnknownFlightIsA404Problem() throws Exception {

        when(flightService.delete(99)).thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/flights/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    //delete a flight with bookings - > 409
    @Test
    void deletingAFlightWithBookingsIsA409Problem() throws Exception {

        when(flightService.delete(1))
                .thenThrow(new ConflictException("Flight 1 has bookings and cannot be deleted."));

        mockMvc.perform(delete("/api/flights/1"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.detail").value("Flight 1 has bookings and cannot be deleted."));
    }

    //get the list -> 200 + array
    @Test
    void theFlightListIsAJsonArray() throws Exception {
        when(flightService.search(null, null, null, "id", "asc", null))
                .thenReturn(List.of(flightWithId(1), flightWithId(2)));

        mockMvc.perform(get("/api/flights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[0].flightNumber").value("AL101"));
    }


}