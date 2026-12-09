package airline.dto;

import java.util.List;

public record RouteResponse(String from, String to, int flights, List<String> airports) {
}