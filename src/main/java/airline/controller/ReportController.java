package airline.controller;

import airline.dto.SalesReportEntry;
import airline.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Reports")
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary ="Sales per flight: bookings, revenue, luggage fees, load factor")
    @GetMapping("/sales")
    public List<SalesReportEntry> sales() {
        return reportService.salesReport();
    }
}