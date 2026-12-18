package tickets.stage8;

import java.io.StringReader;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Assertions;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import tickets.support.HttpTicketTest;
import tickets.support.Response;

/** Shared helpers of the stage 8 tickets. Every test makes its own flights and passengers. */
abstract class Stage8Support extends HttpTicketTest {

    private static final AtomicInteger NUMBERS = new AtomicInteger(8000);

    static String newFlightNumber() {
        return "AL" + NUMBERS.incrementAndGet();
    }

    long flight(String number, int seats) {
        return database().insert("the flight " + number, "INSERT INTO flights (flight_number, origin, destination,"
                        + " departure_time, total_seats, status) VALUES (?, ?, ?, ?, ?, ?)", number, "TIA", "VIE",
                Timestamp.valueOf("2027-11-05 09:00:00"), seats, "SCHEDULED");
    }

    long passenger(String firstName, String lastName) {
        return database().insert("the passenger " + firstName + " " + lastName, "INSERT INTO passengers (first_name,"
                        + " last_name, email, passport_number) VALUES (?, ?, ?, ?)", firstName, lastName,
                firstName.toLowerCase() + "@example.com", "PX" + (100000 + NUMBERS.incrementAndGet()));
    }

    /** Written without the column fare, as every row from before ticket 8.1 was. */
    long bookingRow(long flightId, long passengerId, String status, String price) {
        return database().insert("a " + status + " booking without a fare", "INSERT INTO bookings (flight_id,"
                        + " passenger_id, status, price_eur, booked_at) VALUES (?, ?, ?, ?, ?)", flightId, passengerId,
                status, new BigDecimal(price), Timestamp.valueOf("2027-01-10 12:00:00"));
    }

    static long idOf(Response response) {
        Object id = response.json("$.id");
        if (!(id instanceof Number number)) {
            return response.fail(response.request() + " should return JSON where $.id is a number, but it was " + id
                    + ".");
        }
        return number.longValue();
    }

    static Response expectProblem(Response response, int status, String because) {
        response.expectStatus(status, because);
        response.expectContentType("application/problem+json");
        Object detail = response.json("$.detail");
        if (!(detail instanceof String text) || text.isBlank()) {
            response.fail(response.request() + " should return the error format of ticket 4.4 with a \"detail\" text."
                    + " The body was: " + response.body());
        }
        return response;
    }

    // ------------------------------------------------------------ XML

    static Document parse(String xml, String whatItIs) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            return Assertions.fail(whatItIs + " should be well-formed XML, but it could not be read (" + e.getMessage()
                    + "). It was: " + (xml.length() > 400 ? xml.substring(0, 400) + "..." : xml));
        }
    }

    static List<Element> children(Element parent) {
        List<Element> found = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE) {
                found.add((Element) nodes.item(i));
            }
        }
        return found;
    }

    static List<String> names(List<Element> elements) {
        return elements.stream().map(Element::getLocalName).toList();
    }

    /** The text of the first element with this name anywhere below, or null. */
    static String textOf(Document document, String localName) {
        NodeList found = document.getElementsByTagNameNS("*", localName);
        return found.getLength() == 0 ? null : found.item(0).getTextContent().trim();
    }
}
