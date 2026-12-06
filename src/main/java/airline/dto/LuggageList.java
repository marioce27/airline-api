package airline.dto;

import java.math.BigDecimal;
import java.util.List;

public record LuggageList(

        Integer bookingId,

        List<LuggageResponse> pieces,     // ← reuse

        int totalWeightKg,

        BigDecimal totalFeeEur,

        int freeAllowanceKg
) {}
