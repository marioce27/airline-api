package tickets.support;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.util.UriComponentsBuilder;

/** One HTTP request being prepared. Build it, then call {@link #send()}. */
public final class Request {

    private final MockMvc mockMvc;
    private final String method;
    private final String path;
    private final List<String[]> params = new ArrayList<>();
    private final List<String[]> headers = new ArrayList<>();
    private String body;

    Request(MockMvc mockMvc, String method, String path) {
        this.mockMvc = mockMvc;
        this.method = method;
        this.path = path;
    }

    /** Adds a query parameter, for example {@code ?name=value}. */
    public Request param(String name, Object value) {
        params.add(new String[] {name, String.valueOf(value)});
        return this;
    }

    /** Adds a request header. */
    public Request header(String name, String value) {
        headers.add(new String[] {name, value});
        return this;
    }

    /** Sends this text as a JSON request body (Content-Type: application/json). */
    public Request json(String jsonBody) {
        this.body = jsonBody;
        return header("Content-Type", "application/json");
    }

    /** Sends this text as an XML request body (Content-Type: application/xml). */
    public Request xml(String xmlBody) {
        this.body = xmlBody;
        return header("Content-Type", "application/xml");
    }

    public Response send() {
        String description = describe();
        try {
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromPath(path);
            for (String[] p : params) {
                uriBuilder.queryParam(p[0], "{value}");
            }
            Object[] values = params.stream().map(p -> p[1]).toArray();
            URI uri = uriBuilder.encode().buildAndExpand(values).toUri();

            MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.request(HttpMethod.valueOf(method), uri);
            for (String[] h : headers) {
                builder.header(h[0], h[1]);
            }
            if (body != null) {
                builder.content(body.getBytes(StandardCharsets.UTF_8));
            }
            MockHttpServletResponse response = mockMvc.perform(builder).andReturn().getResponse();
            response.setCharacterEncoding("UTF-8");
            return new Response(description, response.getStatus(), response.getContentAsString(), response);
        } catch (AssertionError e) {
            throw e;
        } catch (Exception e) {
            Throwable cause = e;
            while (cause.getCause() != null && cause.getCause() != cause
                    && (cause instanceof jakarta.servlet.ServletException)) {
                cause = cause.getCause();
            }
            return Assertions.fail(description + " made your code throw an exception instead of returning a response ("
                    + "a real client would see 500 Internal Server Error). The exception was "
                    + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }
    }

    private String describe() {
        StringBuilder sb = new StringBuilder(method).append(' ').append(path);
        char separator = '?';
        for (String[] p : params) {
            sb.append(separator).append(p[0]).append('=').append(p[1]);
            separator = '&';
        }
        List<String> shown = headers.stream()
                .filter(h -> !(h[0].equalsIgnoreCase("Content-Type") && body != null))
                .map(h -> h[0] + ": " + h[1])
                .toList();
        if (!shown.isEmpty()) {
            sb.append(" (with header ").append(String.join(", ", shown)).append(')');
        }
        if (body != null) {
            sb.append(" with body ").append(body);
        }
        return sb.toString();
    }
}
