package airline.dto;

public record ManifestEntry(
        Integer bookingId,
        Integer passengerId,
        String firstName,
        String lastName,
        String passportMasked,
        long luggagePieces,
        long luggageWeightKg
) {}