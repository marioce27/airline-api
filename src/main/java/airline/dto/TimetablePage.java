package airline.dto;

import airline.model.Flight;

import java.util.List;

public record TimetablePage(

        List<Flight> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
