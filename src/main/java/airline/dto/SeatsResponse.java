package airline.dto;

public record SeatsResponse(Integer flightId, int totalSeats, long bookedSeats, long freeSeats, long standby) {}
