package tickets.stage4;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import tickets.support.Response;

/** Ticket 4.3: a passenger needs a name, a real email and a passport number. */
class Ticket03Test extends Stage4Support {

    private void expectRefused(String field, Object bad, String because) {
        int before = passengerCount();
        Response refused = post("/api/passengers").json(json(with(passenger("PA4300000"), field, bad))).send()
                .expectStatus(400, because);
        int after = passengerCount();
        if (after != before) {
            refused.fail(refused.request() + " was refused, so nothing should be stored. But GET /api/passengers"
                    + " returned " + before + " passengers before the request and " + after + " after it.");
        }
    }

    @Test
    void aPassengerThatFollowsEveryRuleIsStillAccepted() {
        post("/api/passengers").json(json(passenger("PA4301000"))).send()
                .expectStatus(201, "because this passenger follows every rule")
                .expectJson("$.firstName", "Arta")
                .expectJson("$.email", "arta.hoxha@example.com");
    }

    @Test
    void realNamesAreNotRefused() {
        post("/api/passengers").json(json(with(with(passenger("PA4302000"), "firstName", "Anne-Marie"),
                        "lastName", "van der Berg"))).send()
                .expectStatus(201, "because names may contain spaces and hyphens");
        post("/api/passengers").json(json(with(passenger("PA4302001"), "lastName", "O'Neil"))).send()
                .expectStatus(201, "because names may contain an apostrophe");
        post("/api/passengers").json(json(with(passenger("PA4302002"), "firstName", "A".repeat(50)))).send()
                .expectStatus(201, "because a name of exactly 50 characters is allowed");
    }

    @Test
    void theFirstNameIsRequiredAndAtMost50Characters() {
        for (Object bad : Arrays.asList("", "   ", null, MISSING)) {
            expectRefused("firstName", bad, "because the firstName is " + show(bad) + " and a passenger needs one");
        }
        expectRefused("firstName", "A".repeat(51), "because the firstName has 51 characters and the limit is 50");
    }

    @Test
    void theLastNameIsRequiredAndAtMost50Characters() {
        for (Object bad : Arrays.asList("", "   ", null, MISSING)) {
            expectRefused("lastName", bad, "because the lastName is " + show(bad) + " and a passenger needs one");
        }
        expectRefused("lastName", "B".repeat(51), "because the lastName has 51 characters and the limit is 50");
    }

    @Test
    void theEmailIsRequiredAndLooksLikeAnEmail() {
        for (Object bad : Arrays.asList(null, MISSING, "", "   ")) {
            expectRefused("email", bad, "because the email is " + show(bad) + " and a passenger needs one");
        }
        for (String bad : Arrays.asList("not-an-email", "arta@", "@example.com")) {
            expectRefused("email", bad, "because \"" + bad + "\" is not an email address");
        }
    }

    @Test
    void thePassportNumberIs6To12CapitalLettersOrDigits() {
        post("/api/passengers").json(json(passenger("TR9001"))).send()
                .expectStatus(201, "because TR9001 has 6 characters, all capital letters or digits");
        post("/api/passengers").json(json(passenger("X98765432109"))).send()
                .expectStatus(201, "because X98765432109 has 12 characters, all capital letters or digits");
        for (Object bad : Arrays.asList(null, MISSING, "", "AB123", "X987654321098", "ab1234567", "AB 123456",
                "AB-1234567")) {
            expectRefused("passportNumber", bad, "because the passportNumber (" + show(bad)
                    + ") is not 6 to 12 capital letters or digits");
        }
    }

    @Test
    void replacingAPassengerFollowsTheSameRules() {
        long id = createPassenger(with(passenger("PA4307000"), "firstName", "Mikko"));
        put("/api/passengers/" + id).json(json(with(passenger("PA4307000"), "email", "not-an-email"))).send()
                .expectStatus(400, "because \"not-an-email\" is not an email address");
        put("/api/passengers/" + id).json(json(with(passenger("PA4307000"), "firstName", ""))).send()
                .expectStatus(400, "because the firstName is empty");
        put("/api/passengers/" + id).json(json(with(passenger("PA4307000"), "passportNumber", "x"))).send()
                .expectStatus(400, "because the passportNumber (\"x\") is not 6 to 12 capital letters or digits");
        get("/api/passengers/" + id).send()
                .expectStatus(200)
                .expectJson("$.firstName", "Mikko")
                .expectJson("$.email", "arta.hoxha@example.com");
        put("/api/passengers/" + id).json(json(with(passenger("PA4307000"), "firstName", "Mika"))).send()
                .expectStatus(200, "because this body follows every rule")
                .expectJson("$.firstName", "Mika");
    }
}
