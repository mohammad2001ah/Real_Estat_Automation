package tests;

import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;
import base.ApiClient;
import base.ApiFixtures;

public class ApiFavoritesTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    @Test(description = "API-FAV-01: New user's favorites are empty")
    public void EmptyFavorites() {
        ApiFixtures.Session user = fixtures.register("user");
        ApiClient.Response response = fixtures.api.get("/users/favorites",user.token()).require(200);
        Assert.assertEquals(((Number)response.body().get("count")).intValue(),0);
        Assert.assertTrue(response.items().isEmpty());
    }

    @Test(description = "API-FAV-02: Toggle favorite on/off; exact property and user isolation")
    public void FavoriteLifecycleAndIsolation() {
        String id = (String)fixtures.publicFixture().get("_id");
        ApiFixtures.Session first = fixtures.register("user");
        ApiFixtures.Session second = fixtures.register("user");
        boolean saved = false;
        try {
            ApiClient.Response added = fixtures.api.post("/users/favorites/" + id,first.token(),Map.of()).require(200);
            saved = Boolean.TRUE.equals(added.body().get("isFavorite"));
            Assert.assertTrue(saved);
            Assert.assertTrue(fixtures.api.get("/users/favorites",first.token()).require(200).items()
                    .stream().anyMatch(p -> id.equals(p.get("_id"))));
            Assert.assertTrue(fixtures.api.get("/users/favorites",second.token()).require(200).items().isEmpty());
            ApiClient.Response removed = fixtures.api.post("/users/favorites/" + id,first.token(),Map.of()).require(200);
            saved = Boolean.TRUE.equals(removed.body().get("isFavorite"));
            Assert.assertFalse(saved);
            Assert.assertTrue(fixtures.api.get("/users/favorites",first.token()).require(200).items().isEmpty());
        } finally {
            if (saved) fixtures.api.post("/users/favorites/" + id,first.token(),Map.of()).require(200);
        }
    }

    @Test(description = "API-FAV-03: Nonexistent property cannot be favorited")
    public void InvalidFavoriteProperty() {
        ApiFixtures.Session user = fixtures.register("user");
        String id = "000000000000000000000000";
        ApiClient.Response response = fixtures.api.post("/users/favorites/" + id,user.token(),Map.of());
        try {
            Assert.assertTrue(response.status() == 400 || response.status() == 404,
                    "Unknown property should be rejected; got " + response.status());
        } finally {
            if (response.status() == 200 && Boolean.TRUE.equals(response.body().get("isFavorite")))
                fixtures.api.post("/users/favorites/" + id,user.token(),Map.of()).require(200);
        }
    }
}
