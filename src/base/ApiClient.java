package base;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.json.Json;

/** Minimal HTTP client for contract checks and controlled test-data setup. */
public final class ApiClient {
    private final String baseUrl = TestData.setting("QA_API_URL", "http://localhost:5000/api")
            .replaceAll("/+$", "");
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final Json json = new Json();

    public record Response(int status, Map<String, Object> body) {
        public Response require(int expected) {
            if (status != expected) {
                throw new AssertionError("Expected HTTP " + expected + ", got " + status);
            }
            return this;
        }

        @SuppressWarnings("unchecked")
        public Map<String, Object> dataObject() {
            Object data = body.get("data");
            if (!(data instanceof Map<?, ?>)) throw new AssertionError("Expected JSON data object");
            return (Map<String, Object>) data;
        }

        @SuppressWarnings("unchecked")
        public List<Map<String, Object>> items() {
            Object data = body.get("data");
            if (!(data instanceof List<?>)) throw new AssertionError("Expected JSON data array");
            return (List<Map<String, Object>>) data;
        }

        public String text(String key) {
            Object value = body.get(key);
            if (!(value instanceof String text)) throw new AssertionError("Missing string field: " + key);
            return text;
        }

        @Override
        public String toString() { return "HTTP " + status + " (body redacted)"; }
    }

    @SuppressWarnings("unchecked")
    public Response request(String method, String path, String token, Map<String, ?> body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30)).header("Accept", "application/json");
            if (token != null) builder.header("Authorization", "Bearer " + token);
            HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
            if (body != null) {
                builder.header("Content-Type", "application/json");
                publisher = HttpRequest.BodyPublishers.ofString(json.toJson(body));
            }
            HttpResponse<String> response = client.send(builder.method(method, publisher).build(),
                    HttpResponse.BodyHandlers.ofString());
            Map<String, Object> parsed = Collections.emptyMap();
            if (response.body() != null && response.body().stripLeading().startsWith("{")) {
                parsed = (Map<String, Object>) json.toType(response.body(), Map.class);
            }
            return new Response(response.statusCode(), parsed);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("API request interrupted", e);
        } catch (Exception e) {
            // Do not include response bodies or authentication headers in failure messages.
            throw new IllegalStateException("API request failed: " + method + " " + path, e);
        }
    }

    public Response get(String path, String token) { return request("GET", path, token, null); }
    public Response post(String path, String token, Map<String, ?> body) {
        return request("POST", path, token, body);
    }
    public Response put(String path, String token, Map<String, ?> body) {
        return request("PUT", path, token, body);
    }
    public Response patch(String path, String token) { return request("PATCH", path, token, null); }
    public Response delete(String path, String token) { return request("DELETE", path, token, null); }
}
