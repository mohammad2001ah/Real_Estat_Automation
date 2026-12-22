package base;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.json.Json;
import org.testng.SkipException;

/** Generated records only; destructive cleanup targets known IDs of these records. */
public final class ApiFixtures {
    public final ApiClient api = new ApiClient();

    public record Session(TestData.Account account, String token, String id) {
        @Override public String toString() { return "Session(role=" + account.role + ", secrets=redacted)"; }
    }

    public record Property(Session owner, String id, String title) { }

    private Session session(TestData.Account account, String token) {
        String[] segments = token.split("\\.");
        if (segments.length != 3) throw new AssertionError("Expected JWT format");
        Map<String, Object> claims = new Json().toType(
                new String(Base64.getUrlDecoder().decode(segments[1]), StandardCharsets.UTF_8), Map.class);
        if (!account.role.equals(claims.get("role"))) throw new AssertionError("Unexpected fixture role");
        Object id = claims.get("id");
        if (!(id instanceof String text) || !text.matches("[0-9a-fA-F]{24}"))
            throw new AssertionError("Expected fixture user ID");
        return new Session(account, token, text);
    }

    public Session register(String role) {
        if (!"user".equals(role) && !"agent".equals(role))
            throw new IllegalArgumentException("Only disposable user/agent self-registration is allowed");
        TestData.Account account = new TestData.Account(
                TestData.uniqueEmail(), TestData.freshPassword(), role);
        ApiClient.Response response = api.post("/users/register", null, Map.of(
                "name", "QA010 Disposable " + role,
                "email", account.email, "password", account.password, "role", role)).require(201);
        return session(account, response.text("token"));
    }

    public Session login(TestData.Account account) {
        ApiClient.Response response = api.post("/users/login", null, Map.of(
                "email", account.email, "password", account.password)).require(200);
        return session(account, response.text("token"));
    }

    public Session admin() {
        String email = TestData.setting("QA_ADMIN_EMAIL", "");
        String password = TestData.setting("QA_ADMIN_PASSWORD", "");
        if (email.isBlank() && password.isBlank())
            throw new SkipException("Admin scenarios require QA_ADMIN_EMAIL and QA_ADMIN_PASSWORD");
        if (email.isBlank() || password.isBlank())
            throw new IllegalStateException("Set both admin credential environment variables");
        return login(new TestData.Account(email, password, "admin"));
    }

    public static String uniqueTitle() { return "QA010 Property " + UUID.randomUUID(); }

    public static Map<String, Object> propertyData(String title) {
        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("price", 85000);
        data.put("location", "Amman QA Test");
        data.put("area", 120);
        data.put("bedrooms", 3);
        data.put("description", "Disposable QA automation fixture");
        data.put("contactPhone", "0000000000");
        data.put("contactEmail", "qa010@example.com");
        data.put("images", List.of());
        return data;
    }

    public Property createProperty(Session owner) {
        String title = uniqueTitle();
        Map<String, Object> record = api.post("/properties", owner.token(), propertyData(title))
                .require(201).dataObject();
        Object identifier = record.get("_id");
        if (!(identifier instanceof String id) || !id.matches("[0-9a-fA-F]{24}"))
            throw new AssertionError("Missing created property ID");
        if (!title.equals(record.get("title"))) throw new AssertionError("Unexpected created property title");
        return new Property(owner, id, title);
    }

    public List<Map<String, Object>> publicListings() {
        return api.get("/properties", null).require(200).items();
    }

    public Map<String, Object> publicFixture() {
        List<Map<String, Object>> matches = publicListings().stream()
                .filter(p -> TestData.PROPERTY_TITLE.equals(p.get("title"))).toList();
        if (matches.size() != 1)
            throw new SkipException("Seed one approved public listing titled " + TestData.PROPERTY_TITLE
                    + " or set QA_PROPERTY_TITLE");
        return matches.get(0);
    }

    public Map<String, Object> findOwnProperty(Session owner, String title) {
        List<Map<String, Object>> result = api.get("/properties/my-properties", owner.token()).require(200).items()
                .stream().filter(p -> title.equals(p.get("title"))).toList();
        if (result.isEmpty()) return null;
        if (result.size() != 1) throw new AssertionError("Ambiguous disposable property title");
        return result.get(0);
    }

    public void cleanupProperty(Property property) {
        if (!property.title().startsWith("QA010 Property "))
            throw new IllegalArgumentException("Refusing to delete a non-test property");
        ApiClient.Response response = api.delete("/properties/" + property.id(), property.owner().token());
        if (response.status() != 200 && response.status() != 404)
            throw new AssertionError("Test property cleanup failed: HTTP " + response.status());
    }

    public void cleanupByTitle(Session owner, String title) {
        if (!title.startsWith("QA010 Property "))
            throw new IllegalArgumentException("Refusing to delete a non-test property");
        Map<String, Object> property = findOwnProperty(owner, title);
        if (property != null) cleanupProperty(new Property(owner, (String) property.get("_id"), title));
    }

    public void cleanupUser(Session admin, Session disposable) {
        if (!disposable.account().email.startsWith("qa010-") || !"admin".equals(admin.account().role)
                || disposable.id().equals(admin.id()))
            throw new IllegalArgumentException("Refusing to delete a non-disposable user or admin");
        ApiClient.Response result = api.delete("/users/" + disposable.id(), admin.token());
        if (result.status() != 200 && result.status() != 404)
            throw new AssertionError("Disposable account cleanup failed: HTTP " + result.status());
    }
}
