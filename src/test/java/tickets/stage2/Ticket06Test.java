package tickets.stage2;

import java.util.List;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 2.6: the passport number never leaves the backend; responses carry a masked version. */
class Ticket06Test extends Stage2Support {

    @Test
    void theResponseToRegisteringHasAMaskedPassportOnly() {
        post("/api/passengers").json(passengerJson("Arta", "Hoxha", "arta@example.com", "AB1234567")).send()
                .expectStatus(201, "because a new passenger was registered")
                .expectJsonMissing("$.passportNumber")
                .expectJson("$.passportMasked", "*****4567")
                .expectJson("$.firstName", "Arta")
                .expectJson("$.lastName", "Hoxha")
                .expectJson("$.email", "arta@example.com");
    }

    @Test
    void fetchingOnePassengerHasAMaskedPassportOnly() {
        long id = createPassenger("Mikko", "Virtanen", "mikko@example.com", "FI7654321");
        get("/api/passengers/" + id).send()
                .expectStatus(200)
                .expectJsonMissing("$.passportNumber")
                .expectJson("$.passportMasked", "*****4321")
                .expectJson("$.id", id)
                .expectJson("$.firstName", "Mikko");
    }

    @Test
    void theListHasMaskedPassportsOnly() {
        createPassenger("Anna", "Gruber", "anna@example.com", "AT1111222");
        Response list = get("/api/passengers").send().expectStatus(200);
        List<Object> raw = list.json("$[*].passportNumber");
        if (!raw.isEmpty()) {
            list.fail(list.request() + " should not contain passportNumber for any passenger, but found " + raw + ".");
        }
        List<Object> masked = list.json("$[*].passportMasked");
        List<Object> ids = list.json("$[*].id");
        if (masked.size() != ids.size()) {
            list.fail(list.request() + " should contain passportMasked for every passenger, but only "
                    + masked.size() + " of " + ids.size() + " passengers had it.");
        }
        if (!masked.contains("*****1222")) {
            list.fail(list.request() + " should contain the masked passport *****1222 of the passenger who was"
                    + " just registered, but the masked passports were " + masked + ".");
        }
    }

    @Test
    void theMaskKeepsTheLastFourCharactersWhateverTheLength() {
        post("/api/passengers").json(passengerJson("Luca", "Rossi", "luca@example.com", "X98765432109")).send()
                .expectStatus(201, "because a new passenger was registered")
                .expectJson("$.passportMasked", "********2109");
        post("/api/passengers").json(passengerJson("Elif", "Kaya", "elif@example.com", "TR9001")).send()
                .expectStatus(201, "because a new passenger was registered")
                .expectJson("$.passportMasked", "**9001");
    }

    @Test
    void theResponseToPutHasAMaskedPassportOnlyAndTheNewNumberIsStored() {
        long id = createPassenger("Sara", "Berisha", "sara@example.com", "AL4444444");
        put("/api/passengers/" + id).json(passengerJson("Sara", "Berisha", "sara@example.com", "AL5555123")).send()
                .expectStatus(200, "because passenger " + id + " exists and was replaced")
                .expectJsonMissing("$.passportNumber")
                .expectJson("$.passportMasked", "*****5123");
        get("/api/passengers/" + id).send()
                .expectStatus(200)
                .expectJson("$.passportMasked", "*****5123");
    }
}
