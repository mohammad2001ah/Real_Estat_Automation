package tests;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiClient;
import base.ApiFixtures;

public class ApiPropertyTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    private static boolean hasId(List<Map<String,Object>> records, String id) {
        return records.stream().anyMatch(p -> id.equals(p.get("_id")));
    }

    @Test(description = "API-PROP-01: Public collection shape, count and approved-only records")
    public void PublicListingContract() {
        ApiClient.Response response = fixtures.api.get("/properties",null).require(200);
        Assert.assertEquals(response.body().get("success"), true);
        Assert.assertEquals(((Number)response.body().get("count")).intValue(),response.items().size());
        for (Map<String,Object> record : response.items()) {
            Assert.assertTrue(record.containsKey("_id") && record.containsKey("title") && record.containsKey("price"));
            Assert.assertTrue(record.get("status") == null || "approved".equals(record.get("status")),
                    "Public collection must not return pending/rejected properties");
        }
    }

    @Test(description = "API-PROP-02: Get approved public property and verify details")
    public void PublicPropertyDetails() {
        Map<String,Object> expected = fixtures.publicFixture();
        Map<String,Object> actual = fixtures.api.get("/properties/" + expected.get("_id"),null)
                .require(200).dataObject();
        Assert.assertEquals(actual.get("_id"),expected.get("_id"));
        for (String field : List.of("title","location","price","area","bedrooms"))
            Assert.assertEquals(actual.get(field),expected.get(field),field);
    }

    @Test(description = "API-PROP-03: Valid but unknown ID returns 404")
    public void UnknownProperty() { fixtures.api.get("/properties/000000000000000000000000",null).require(404); }

    @Test(description = "API-PROP-04: Malformed property ID rejected, not server error")
    public void MalformedPropertyId() {
        int status = fixtures.api.get("/properties/not-an-object-id",null).status();
        Assert.assertTrue(status == 400 || status == 404, "Expected 4xx for malformed ID; got " + status);
    }

    @Test(description = "API-PROP-05: Price filter response IDs match independent range calculation")
    public void PriceFilterContract() {
        List<Map<String,Object>> all = fixtures.publicListings();
        Map<String,Object> fixture = fixtures.publicFixture();
        double price = ((Number) fixture.get("price")).doubleValue();
        Set<Object> expected = all.stream().filter(p -> ((Number)p.get("price")).doubleValue() == price)
                .map(p -> p.get("_id")).collect(Collectors.toSet());
        Set<Object> actual = fixtures.api.get("/properties?minPrice=" + price + "&maxPrice=" + price,null)
                .require(200).items().stream().map(p->p.get("_id")).collect(Collectors.toSet());
        Assert.assertEquals(actual,expected);
    }

    @Test(description = "API-PROP-06: Create own property with pending status")
    public void CreatePendingProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            Map<String,Object> result = fixtures.findOwnProperty(property.owner(),property.title());
            Assert.assertNotNull(result);
            Assert.assertEquals(result.get("status"),"pending");
            Assert.assertEquals(result.get("agent"),property.owner().id());
            Assert.assertFalse(hasId(fixtures.publicListings(),property.id()));
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "API-PROP-07: Agent updates own property; changes persist")
    public void UpdateOwnProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            String title = property.title();
            Map<String,Object> updated = fixtures.api.put("/properties/" + property.id(),property.owner().token(),
                    Map.of("price",91000,"description","QA010 updated description")).require(200).dataObject();
            Assert.assertEquals(((Number)updated.get("price")).longValue(),91000L);
            Map<String,Object> own = fixtures.findOwnProperty(property.owner(), title);
            Assert.assertEquals(((Number)own.get("price")).longValue(),91000L);
            Assert.assertEquals(own.get("description"),"QA010 updated description");
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "API-PROP-08: Agent deletes own fixture")
    public void DeleteOwnProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            fixtures.api.delete("/properties/" + property.id(),property.owner().token()).require(200);
            Assert.assertNull(fixtures.findOwnProperty(property.owner(),property.title()));
            fixtures.api.get("/properties/" + property.id(),null).require(404);
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "API-PROP-09: Second agent cannot read own-list of another agent, update or delete another agent's fixture")
    public void AgentOwnershipEnforced() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            ApiFixtures.Session other = fixtures.register("agent");
            Assert.assertFalse(hasId(fixtures.api.get("/properties/my-properties",other.token()).require(200).items(),property.id()));
            fixtures.api.put("/properties/" + property.id(),other.token(),Map.of("price",1)).require(403);
            fixtures.api.delete("/properties/" + property.id(),other.token()).require(403);
            Map<String,Object> own = fixtures.findOwnProperty(property.owner(),property.title());
            Assert.assertNotNull(own);
            Assert.assertEquals(((Number)own.get("price")).longValue(),85000L);
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "API-PROP-10: Pending property is not accessible directly by a guest")
    public void GuestCannotViewPendingProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            int status = fixtures.api.get("/properties/" + property.id(),null).status();
            Assert.assertTrue(status == 403 || status == 404,
                    "Pending listing should require approval before public detail access; got " + status);
        } finally { fixtures.cleanupProperty(property); }
    }

    @DataProvider(name = "missingFields")
    public Object[][] MissingFields() {
        return new Object[][] {{"title"},{"price"},{"location"},{"area"},{"bedrooms"},{"contactPhone"}};
    }

    @Test(dataProvider = "missingFields", description = "API-PROP-11: Missing required property field returns 400")
    public void RequiredPropertyField(String field) {
        ApiFixtures.Session owner = fixtures.register("agent");
        String title = ApiFixtures.uniqueTitle();
        Map<String,Object> data = ApiFixtures.propertyData(title);
        data.remove(field);
        try {
            fixtures.api.post("/properties",owner.token(),data).require(400);
        } finally {
            // In the title-missing case no unique title can exist; inspect the new, isolated owner's records.
            if ("title".equals(field)) {
                for (Map<String,Object> record : fixtures.api.get("/properties/my-properties",owner.token()).require(200).items())
                    fixtures.api.delete("/properties/" + record.get("_id"),owner.token()).require(200);
            } else fixtures.cleanupByTitle(owner,title);
        }
    }

    @DataProvider(name = "negativeNumbers")
    public Object[][] NegativeNumbers() { return new Object[][] {{"price"},{"area"},{"bedrooms"}}; }

    @Test(dataProvider = "negativeNumbers", description = "API-PROP-12: Negative numeric fields must be rejected")
    public void NegativeNumericPropertyField(String field) {
        ApiFixtures.Session owner = fixtures.register("agent");
        String title = ApiFixtures.uniqueTitle();
        Map<String,Object> data = ApiFixtures.propertyData(title);
        data.put(field,-1);
        try {
            int status = fixtures.api.post("/properties",owner.token(),data).status();
            Assert.assertTrue(status == 400 || status == 422,"Negative " + field + " must be rejected; got " + status);
        } finally { fixtures.cleanupByTitle(owner,title); }
    }

    @Test(description = "API-PROP-13: Authenticated upload without files is rejected")
    public void UploadWithoutFiles() {
        ApiFixtures.Session owner = fixtures.register("agent");
        fixtures.api.post("/properties/upload",owner.token(),Map.of()).require(400);
    }
}
