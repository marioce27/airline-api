package airline.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record NewLuggage(

        @NotNull(message = "is required")

        @Min(value = 1, message = "must be at least 1")

        @Max(value = 32, message = "must be at most 32")

        Integer weightKg
) {}