package tests;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiFixtures;
import base.ApiClient;
import base.TestData;

public class ApiAuthorizationTest {
    private static final String UNKNOWN = "000000000000000000000000";
    private final ApiFixtures fixtures = new ApiFixtures();
    private ApiFixtures.Session regular;
    private ApiFixtures.Session agent;

    private ApiFixtures.Session role(String role) {
        if ("user".equals(role)) {
            if (regular == null) regular = fixtures.register("user");
            return regular;
        }
        if (agent == null) agent = fixtures.register("agent");
        return agent;
    }

    private String[][] protectedEndpoints() {
        return new String[][] {
            {"GET","/users/favorites"},{"POST","/users/favorites/" + UNKNOWN},
            {"GET","/users"},{"PUT","/users/" + UNKNOWN},{"DELETE","/users/" + UNKNOWN},
            {"GET","/properties/my-properties"},{"POST","/properties"},{"POST","/properties/upload"},
            {"PUT","/properties/" + UNKNOWN},{"DELETE","/properties/" + UNKNOWN},
            {"GET","/properties/admin/pending"},{"PATCH","/properties/" + UNKNOWN + "/approve"},
            {"PATCH","/properties/" + UNKNOWN + "/reject"}
        };
    }

    @DataProvider(name = "authentication")
    public Object[][] Authentication() {
        List<Object[]> data = new ArrayList<>();
        for (String[] endpoint : protectedEndpoints()) {
            data.add(new Object[]{endpoint[0], endpoint[1], "missing"});
            data.add(new Object[]{endpoint[0], endpoint[1], "invalid"});
        }
        return data.toArray(Object[][]::new);
    }

    @Test(dataProvider = "authentication", description = "API-AUTH-01: Protected endpoints reject missing or invalid token")
    public void ProtectedEndpointRequiresValidToken(String method,String path,String tokenKind) {
        String token = "missing".equals(tokenKind) ? null : "invalid-test-token";
        Map<String,Object> body = ("POST".equals(method) || "PUT".equals(method)) ? Map.of() : null;
        Assert.assertEquals(fixtures.api.request(method,path,token,body).status(),401);
    }

    @DataProvider(name = "roleGuards")
    public Object[][] RoleGuards() {
        List<Object[]> data = new ArrayList<>();
        String[][] admin = {{"GET","/users"},{"PUT","/users/" + UNKNOWN},{"DELETE","/users/" + UNKNOWN},
                {"GET","/properties/admin/pending"},{"PATCH","/properties/" + UNKNOWN + "/approve"},
                {"PATCH","/properties/" + UNKNOWN + "/reject"}};
        for (String[] endpoint : admin) {
            data.add(new Object[]{"user",endpoint[0],endpoint[1]});
            data.add(new Object[]{"agent",endpoint[0],endpoint[1]});
        }
        for (String[] endpoint : new String[][] {{"GET","/properties/my-properties"},{"POST","/properties"},
                {"PUT","/properties/" + UNKNOWN},{"DELETE","/properties/" + UNKNOWN}}) {
            data.add(new Object[]{"user",endpoint[0],endpoint[1]});
        }
        return data.toArray(Object[][]::new);
    }

    @Test(dataProvider = "roleGuards", description = "API-RBAC-01: Non-authorized roles receive 403")
    public void RoleAccessDenied(String role, String method, String path) {
        Map<String,Object> body = ("POST".equals(method) || "PUT".equals(method)) ? Map.of() : null;
        Assert.assertEquals(fixtures.api.request(method,path,role(role).token(),body).status(),403);
    }
    @Test(description = "API-RBAC-02: Public registration must not grant requested admin role")
    public void PublicRegistrationCannotAssignAdmin() {
        // Requires an authorized test admin for independent inspection and safe cleanup.
        // The token returned by the attempted public registration is never used.
        ApiFixtures.Session admin = fixtures.admin();
        String email = TestData.uniqueEmail();
        try {
            ApiClient.Response response = fixtures.api.post("/users/register", null, Map.of(
                    "name", "QA010 Role Validation", "email", email,
                    "password", TestData.freshPassword(), "role", "admin"));
            List<Map<String,Object>> records = fixtures.api.get("/users",admin.token()).require(200).items()
                    .stream().filter(u -> email.equals(u.get("email"))).toList();
            Assert.assertTrue(response.status() == 400 || response.status() == 403 || response.status() == 201,
                    "Expected rejection or safe regular-user registration");
            Assert.assertFalse(records.stream().anyMatch(u -> "admin".equals(u.get("role"))),
                    "Public registration granted an administrative role");
            if (response.status() == 201) {
                Assert.assertEquals(records.size(),1);
                Assert.assertEquals(records.get(0).get("role"),"user");
            }
        } finally {
            for (Map<String,Object> user : fixtures.api.get("/users",admin.token()).require(200).items()) {
                if (email.equals(user.get("email"))) {
                    Assert.assertNotEquals(user.get("_id"),admin.id(), "Refusing to delete configured admin");
                    fixtures.api.delete("/users/" + user.get("_id"),admin.token()).require(200);
                }
            }
        }
    }
}
