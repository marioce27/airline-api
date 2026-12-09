package airline.service;

import airline.dto.RouteResponse;
import airline.exception.NotFoundException;
import airline.model.Flight;
import airline.model.FlightStatus;
import airline.repository.AirportRepository;
import airline.repository.FlightRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

@Service
public class RouteService {

    private final FlightRepository flightRepository;
    private final AirportRepository airportRepository;

    public RouteService(FlightRepository flightRepository, AirportRepository airportRepository) {
        this.flightRepository = flightRepository;
        this.airportRepository = airportRepository;
    }

    public RouteResponse findRoute(String from, String to) {
        String start = normalize(from);
        String goal = normalize(to);

        // 400s
        if (start == null || goal == null) {
            throw new IllegalArgumentException("Both from and to are required.");
        }
        if (start.equals(goal)) {
            throw new IllegalArgumentException("from and to must be different airports.");
        }

        // 404s for unknown airports
        if (!airportRepository.existsById(start)) {
            throw new NotFoundException("There is no airport with the code " + start + ".");
        }
        if (!airportRepository.existsById(goal)) {
            throw new NotFoundException("There is no airport with the code " + goal + ".");
        }

        // breadth-first search
        Map<String, List<String>> graph = buildGraph();
        Map<String, String> cameFrom = new HashMap<>();
        Set<String> seen = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();

        queue.add(start);
        seen.add(start);

        while (!queue.isEmpty()) {
            String airport = queue.poll();

            if (airport.equals(goal)) {
                List<String> path = pathTo(goal, cameFrom);
                return new RouteResponse(start, goal, path.size() - 1, path);
            }

            List<String> neighbours = graph.getOrDefault(airport, new ArrayList<>());
            for (String next : neighbours) {
                if (!seen.contains(next)) {
                    seen.add(next);
                    cameFrom.put(next, airport);
                    queue.add(next);
                }
            }
        }

        throw new NotFoundException("There is no route from " + start + " to " + goal + ".");
    }

    private Map<String, List<String>> buildGraph() {
        Map<String, List<String>> graph = new HashMap<>();

        for (Flight flight : flightRepository.findByStatus(FlightStatus.SCHEDULED)) {
            String origin = flight.getOrigin().toUpperCase();
            String destination = flight.getDestination().toUpperCase();

            if (!graph.containsKey(origin)) {
                graph.put(origin, new ArrayList<>());
            }
            graph.get(origin).add(destination);
        }

        for (List<String> neighbours : graph.values()) {
            Collections.sort(neighbours);
        }
        return graph;
    }

    private List<String> pathTo(String goal, Map<String, String> cameFrom) {
        List<String> path = new ArrayList<>();
        String current = goal;
        while (current != null) {
            path.add(current);
            current = cameFrom.get(current);
        }
        Collections.reverse(path);
        return path;
    }

    private String normalize(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return code.trim().toUpperCase();
    }
}