package tickets.support;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.junit.jupiter.api.Assertions;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * An HTTP response, with checks that fail with a plain-English message such as
 * "GET /api/x should return 404 when the item does not exist, but returned 200 (OK)."
 *
 * JSON values are addressed with JsonPath: "$" is the whole body, "$.name" a field,
 * "$[0].name" a field of the first array element, "$[*].name" that field of every element.
 */
public final class Response {

    private final String request;
    private final int status;
    private final String body;
    private final MockHttpServletResponse raw;

    Response(String request, int status, String body, MockHttpServletResponse raw) {
        this.request = request;
        this.status = status;
        this.body = body == null ? "" : body;
        this.raw = raw;
    }

    public int status() {
        return status;
    }

    public String body() {
        return body;
    }

    /** The value of a response header, or null if the header is absent. */
    public String header(String name) {
        return raw.getHeader(name);
    }

    /** A short description of the request, for example "GET /api/trails?max=3". Use it in custom messages. */
    public String request() {
        return request;
    }

    // ---------------------------------------------------------------- status

    public Response expectStatus(int expected) {
        return expectStatus(expected, null);
    }

    /** @param when finishes the sentence "should return 404 ...", for example "when the trail does not exist". */
    public Response expectStatus(int expected, String when) {
        if (status != expected) {
            fail(request + " should return " + describeStatus(expected) + (when == null ? "" : " " + when)
                    + ", but returned " + describeStatus(status) + "." + bodyHint());
        }
        return this;
    }

    // ---------------------------------------------------------------- headers

    public Response expectContentType(String expected) {
        String actual = raw.getContentType();
        if (actual == null) {
            fail(request + " should return a Content-Type header compatible with " + expected
                    + ", but the response had no Content-Type header.");
        }
        boolean compatible;
        try {
            compatible = MediaType.parseMediaType(expected).isCompatibleWith(MediaType.parseMediaType(actual));
        } catch (RuntimeException e) {
            compatible = false;
        }
        if (!compatible) {
            fail(request + " should return Content-Type " + expected + ", but returned Content-Type " + actual + ".");
        }
        return this;
    }

    public Response expectHeader(String name, String expected) {
        String actual = raw.getHeader(name);
        if (actual == null) {
            fail(request + " should return the header " + name + ": " + expected
                    + ", but the response had no " + name + " header.");
        }
        if (!expected.equals(actual)) {
            fail(request + " should return the header " + name + ": " + expected
                    + ", but returned " + name + ": " + actual + ".");
        }
        return this;
    }

    // ---------------------------------------------------------------- plain text body

    public Response expectBody(String expected) {
        if (!expected.equals(body)) {
            fail(request + " should return the text " + quote(expected) + ", but returned " + quote(shorten(body)) + ".");
        }
        return this;
    }

    public Response expectBodyContains(String expectedPart) {
        if (!body.contains(expectedPart)) {
            fail(request + " should return a body containing " + quote(expectedPart)
                    + ", but returned " + quote(shorten(body)) + ".");
        }
        return this;
    }

    // ---------------------------------------------------------------- JSON body

    /** Reads a JSON value. Fails with a clear message if the body is not JSON or the path is missing. */
    @SuppressWarnings("unchecked")
    public <T> T json(String path) {
        Object document = parse();
        try {
            return (T) JsonPath.read(document, path);
        } catch (PathNotFoundException e) {
            return fail(request + " should return JSON with a value at " + path
                    + ", but nothing was found there. The body was: " + shorten(body));
        }
    }

    /** Checks one JSON value. Numbers are compared by value, so 5 equals 5.0. */
    public Response expectJson(String path, Object expected) {
        Object actual = json(path);
        if (!sameValue(expected, actual)) {
            fail(request + " should return JSON where " + path + " is " + show(expected)
                    + ", but it was " + show(actual) + ".");
        }
        return this;
    }

    /** Checks that the JSON value at the path is null or absent. */
    public Response expectJsonMissing(String path) {
        Object document = parse();
        Object actual;
        try {
            actual = JsonPath.read(document, path);
        } catch (PathNotFoundException e) {
            return this;
        }
        if (actual != null && !(actual instanceof Collection<?> c && c.isEmpty())) {
            fail(request + " should return JSON without a value at " + path + ", but found " + show(actual) + ".");
        }
        return this;
    }

    /** Checks that the JSON value at the path is an array with exactly this many elements. */
    public Response expectJsonArraySize(String path, int expectedSize) {
        Object actual = json(path);
        if (!(actual instanceof List<?> list)) {
            return fail(request + " should return a JSON array at " + path + ", but found " + show(actual) + ".");
        }
        if (list.size() != expectedSize) {
            fail(request + " should return a JSON array with " + expectedSize + " element(s) at " + path
                    + ", but it had " + list.size() + ". The body was: " + shorten(body));
        }
        return this;
    }

    /** Checks a list of values in order, for example expectJsonList("$[*].name", List.of("A", "B")). */
    public Response expectJsonList(String path, List<?> expected) {
        List<Object> actual = readList(path);
        if (!sameValue(expected, actual)) {
            fail(request + " should return the values " + show(expected) + " at " + path
                    + " in exactly this order, but returned " + show(actual) + ".");
        }
        return this;
    }

    /** Like expectJsonList, but the order does not matter. */
    public Response expectJsonListInAnyOrder(String path, List<?> expected) {
        List<Object> actual = readList(path);
        List<Object> remaining = new ArrayList<>(actual);
        boolean same = expected.size() == actual.size();
        for (Object e : expected) {
            boolean found = false;
            for (int i = 0; i < remaining.size(); i++) {
                if (sameValue(e, remaining.get(i))) {
                    remaining.remove(i);
                    found = true;
                    break;
                }
            }
            same &= found;
        }
        if (!same) {
            fail(request + " should return the values " + show(expected) + " at " + path
                    + " (in any order), but returned " + show(actual) + ".");
        }
        return this;
    }

    /** Fails the test with a custom message. */
    public <T> T fail(String message) {
        return Assertions.fail(message);
    }

    // ---------------------------------------------------------------- helpers

    private List<Object> readList(String path) {
        Object actual = json(path);
        if (!(actual instanceof List<?> list)) {
            return fail(request + " should return a JSON array at " + path + ", but found " + show(actual) + ".");
        }
        return new ArrayList<>(list);
    }

    private Object parse() {
        if (body.isBlank()) {
            return fail(request + " should return a JSON body, but the body was empty (status "
                    + describeStatus(status) + ").");
        }
        try {
            Object document = JsonPath.parse(body).json();
            if (document instanceof Map || document instanceof List) {
                return document;
            }
        } catch (RuntimeException e) {
            // fall through to the failure below
        }
        return fail(request + " should return a JSON object or array, but returned: " + shorten(body));
    }

    private static boolean sameValue(Object expected, Object actual) {
        if (expected == null || actual == null) {
            return expected == actual;
        }
        if (expected instanceof Number e && actual instanceof Number a) {
            return new BigDecimal(e.toString()).subtract(new BigDecimal(a.toString())).abs()
                    .compareTo(new BigDecimal("0.000001")) < 0;
        }
        if (expected instanceof List<?> e && actual instanceof List<?> a) {
            if (e.size() != a.size()) {
                return false;
            }
            for (int i = 0; i < e.size(); i++) {
                if (!sameValue(e.get(i), a.get(i))) {
                    return false;
                }
            }
            return true;
        }
        return expected.equals(actual);
    }

    private static String show(Object value) {
        if (value instanceof String s) {
            return quote(s);
        }
        if (value instanceof List<?> list) {
            return "[" + String.join(", ", list.stream().map(Response::show).toList()) + "]";
        }
        return shorten(String.valueOf(value));
    }

    private static String quote(String s) {
        return "\"" + s + "\"";
    }

    private static String shorten(String s) {
        return s.length() <= 300 ? s : s.substring(0, 300) + "... (shortened)";
    }

    private String bodyHint() {
        return "";
    }

    private static String describeStatus(int code) {
        HttpStatus known = HttpStatus.resolve(code);
        return known == null ? String.valueOf(code) : code + " (" + known.getReasonPhrase() + ")";
    }
}
