package airline.controller;

import airline.dto.RouteResponse;
import airline.service.RouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Routes", description = "Find a way between two airports")
@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @Operation(summary = "Route with the fewest flights between two airports, changing planes if needed")
    @GetMapping
    public RouteResponse route(@RequestParam(required = false) String from,
                               @RequestParam(required = false) String to) {
        return routeService.findRoute(from, to);
    }
}