package tickets.stage7;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Ticket 7.3: a filter in front of your controllers that spoils their answers in one chosen way
 * while a check has a broken version switched on. Otherwise it passes everything through untouched.
 */
public final class BrokenApi extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String broken = Broken.active();
        if (!broken.startsWith("api-")) {
            chain.doFilter(request, response);
            return;
        }
        if (broken.equals("api-field")) {
            ContentCachingResponseWrapper cached = new ContentCachingResponseWrapper(response);
            chain.doFilter(request, cached);
            String body = new String(cached.getContentAsByteArray(), StandardCharsets.UTF_8);
            String changed = body.replace("\"flightNumber\"", "\"number\"");
            if (!changed.equals(body)) {
                Broken.FIRED.incrementAndGet();
            }
            byte[] bytes = changed.getBytes(StandardCharsets.UTF_8);
            response.setContentLength(bytes.length);
            response.getOutputStream().write(bytes);
            return;
        }
        chain.doFilter(request, new Spoiled(response, broken));
    }

    /** Changes a status code, drops a header or changes the content type on its way out. */
    private static final class Spoiled extends HttpServletResponseWrapper {

        private final String broken;

        Spoiled(HttpServletResponse response, String broken) {
            super(response);
            this.broken = broken;
        }

        private int status(int status) {
            int changed = switch (broken) {
                case "api-404" -> status == 404 ? 200 : status;
                case "api-201" -> status == 201 ? 200 : status;
                case "api-400" -> status == 400 ? 200 : status;
                case "api-409" -> status == 409 ? 400 : status;
                case "api-204" -> status == 204 ? 200 : status;
                default -> status;
            };
            if (changed != status) {
                Broken.FIRED.incrementAndGet();
            }
            return changed;
        }

        private String contentType(String type) {
            if (broken.equals("api-problem") && type != null && type.startsWith("application/problem+json")) {
                Broken.FIRED.incrementAndGet();
                return "application/json";
            }
            return type;
        }

        private boolean dropped(String header) {
            if (broken.equals("api-location") && "Location".equalsIgnoreCase(header)) {
                Broken.FIRED.incrementAndGet();
                return true;
            }
            return false;
        }

        @Override
        public void setStatus(int status) {
            super.setStatus(status(status));
        }

        @Override
        public void sendError(int status) throws IOException {
            super.sendError(status(status));
        }

        @Override
        public void sendError(int status, String message) throws IOException {
            super.sendError(status(status), message);
        }

        @Override
        public void setContentType(String type) {
            super.setContentType(contentType(type));
        }

        @Override
        public void setHeader(String name, String value) {
            if (dropped(name)) {
                return;
            }
            super.setHeader(name, "Content-Type".equalsIgnoreCase(name) ? contentType(value) : value);
        }

        @Override
        public void addHeader(String name, String value) {
            if (dropped(name)) {
                return;
            }
            super.addHeader(name, "Content-Type".equalsIgnoreCase(name) ? contentType(value) : value);
        }
    }
}
