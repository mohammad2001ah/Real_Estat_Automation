package tests;

import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiClient;
import base.ApiFixtures;

public class ApiAdminTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    @Test(description = "API-ADMIN-01: Admin lists users without password field")
    public void UsersContract() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiClient.Response response = fixtures.api.get("/users",admin.token()).require(200);
        Assert.assertEquals(((Number)response.body().get("count")).intValue(),response.items().size());
        for (Map<String,Object> user : response.items()) Assert.assertFalse(user.containsKey("password"),"API must not expose passwords");
    }

    @DataProvider(name = "moderation")
    public Object[][] Moderation() { return new Object[][] {{"approve","approved"},{"reject","rejected"}}; }

    @Test(dataProvider = "moderation", description = "API-ADMIN-02: Moderate pending disposable property and confirm listing state")
    public void ModerateProperty(String action, String status) {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            Assert.assertTrue(fixtures.api.get("/properties/admin/pending",admin.token()).require(200).items()
                    .stream().anyMatch(p -> property.id().equals(p.get("_id"))));
            Map<String,Object> updated = fixtures.api.patch("/properties/" + property.id() + "/" + action,admin.token())
                    .require(200).dataObject();
            Assert.assertEquals(updated.get("status"),status);
            Assert.assertFalse(fixtures.api.get("/properties/admin/pending",admin.token()).require(200).items()
                    .stream().anyMatch(p -> property.id().equals(p.get("_id"))));
            Assert.assertEquals(fixtures.publicListings().stream().anyMatch(p -> property.id().equals(p.get("_id"))),
                    "approved".equals(status));
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "API-ADMIN-03: Update and delete only a disposable user")
    public void UpdateAndDeleteDisposableUser() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Session user = fixtures.register("user");
        try {
            Map<String,Object> updated = fixtures.api.put("/users/" + user.id(),admin.token(),
                    Map.of("name","QA010 Updated API User","role","agent")).require(200).dataObject();
            Assert.assertEquals(updated.get("name"),"QA010 Updated API User");
            Assert.assertEquals(updated.get("role"),"agent");
            Assert.assertFalse(updated.containsKey("password"));
            fixtures.api.delete("/users/" + user.id(),admin.token()).require(200);
            Assert.assertFalse(fixtures.api.get("/users",admin.token()).require(200).items()
                    .stream().anyMatch(p -> user.id().equals(p.get("_id"))));
        } finally { fixtures.cleanupUser(admin,user); }
    }
}
