package tests;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiFixtures;
import base.BaseTest;
import pages.PropertiesPage;
import pages.PropertyDetailsPage;

public class PropertySearchTest extends BaseTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    private static BigDecimal number(Map<String,Object> record, String key) {
        return new BigDecimal(record.get(key).toString());
    }

    private PropertiesPage listing() {
        open("/properties");
        assertPath("/properties");
        PropertiesPage page = new PropertiesPage(driver);
        page.WaitForReady();
        return page;
    }

    private void assertResults(PropertiesPage page, List<Map<String,Object>> before,
            Predicate<Map<String,Object>> filter, String location, String min, String max, String bedrooms) {
        Set<String> expected = before.stream().filter(filter).map(p -> "/properties/" + p.get("_id"))
                .collect(Collectors.toSet());
        page.Filter(location, min, max, bedrooms);
        Assert.assertEquals(page.PropertyLinks(), expected, "Search result IDs differ from independently filtered data");
    }

    @DataProvider(name = "filters")
    public Object[][] Filters() {
        return new Object[][] {{"min"}, {"max"}, {"exact"}, {"bedrooms"}, {"combined"}, {"case-insensitive"}, {"reversed-range"}};
    }

    @Test(dataProvider = "filters", description = "SEARCH-01: Price, bedrooms, combination, case-insensitivity and reversed bounds")
    public void SearchFilters(String filter) {
        List<Map<String,Object>> before = fixtures.publicListings();
        Map<String,Object> fixture = fixtures.publicFixture();
        BigDecimal price = number(fixture, "price");
        String priceText = price.stripTrailingZeros().toPlainString();
        int beds = number(fixture, "bedrooms").intValueExact();
        String location = fixture.get("location").toString();
        PropertiesPage page = listing();

        switch (filter) {
            case "min" -> assertResults(page, before, p -> number(p,"price").compareTo(price) >= 0, "", priceText, "", "");
            case "max" -> assertResults(page, before, p -> number(p,"price").compareTo(price) <= 0, "", "", priceText, "");
            case "exact" -> assertResults(page, before, p -> number(p,"price").compareTo(price) == 0, "", priceText, priceText, "");
            case "bedrooms" -> {
                if (beds < 1 || beds > 5) throw new SkipException("Fixture needs 1–5 bedrooms for this dropdown");
                assertResults(page, before, p -> beds == 5 ? number(p,"bedrooms").intValue() >= 5
                        : number(p,"bedrooms").intValue() == beds, "", "", "", Integer.toString(beds));
            }
            case "combined" -> {
                if (beds < 1 || beds > 5) throw new SkipException("Fixture needs 1–5 bedrooms");
                assertResults(page, before, p -> p.get("location").toString().toLowerCase(Locale.ROOT).contains(location.toLowerCase(Locale.ROOT))
                        && number(p,"price").compareTo(price) >= 0
                        && (beds == 5 ? number(p,"bedrooms").intValue() >= 5 : number(p,"bedrooms").intValue() == beds),
                        location, priceText, "", Integer.toString(beds));
            }
            case "case-insensitive" -> assertResults(page, before,
                    p -> p.get("location").toString().toLowerCase(Locale.ROOT).contains(location.toLowerCase(Locale.ROOT)),
                    location.toUpperCase(Locale.ROOT), "", "", "");
            case "reversed-range" -> assertResults(page, before, p -> false,
                    "", price.add(BigDecimal.ONE).toPlainString(), priceText, "");
            default -> throw new AssertionError("Unknown filter");
        }
    }

    @Test(description = "SEARCH-02: 5+ bedrooms includes properties with more than five bedrooms")
    public void FivePlusBedrooms() {
        List<Map<String,Object>> before = fixtures.publicListings();
        if (before.stream().noneMatch(p -> number(p,"bedrooms").intValue() > 5))
            throw new SkipException("Seed an approved public listing with six or more bedrooms");
        assertResults(listing(), before, p -> number(p,"bedrooms").intValue() >= 5, "", "", "", "5");
    }

    private PropertyDetailsPage openFixture(Map<String,Object> fixture) {
        PropertiesPage page = listing();
        String link = "/properties/" + fixture.get("_id");
        page.OpenProperty(link);
        assertPath(link);
        PropertyDetailsPage details = new PropertyDetailsPage(driver);
        Assert.assertEquals(details.Title(), fixture.get("title"));
        return details;
    }

    @Test(description = "DETAIL-01: Property details match listing data; contact controls present")
    public void PropertyDetailsMatchData() {
        Map<String,Object> fixture = fixtures.publicFixture();
        PropertyDetailsPage details = openFixture(fixture);
        Assert.assertTrue(details.Text(".property-location").contains(fixture.get("location").toString()));
        Assert.assertEquals(details.Specifications().get(0), number(fixture,"bedrooms").stripTrailingZeros().toPlainString());
        Assert.assertTrue(details.Specifications().get(1).startsWith(number(fixture,"area").stripTrailingZeros().toPlainString()));
        Assert.assertFalse(details.Text(".property-header .property-price").isBlank());
        Assert.assertTrue(details.HasContactButton(".btn-phone"));
        if (fixture.get("contactEmail") instanceof String email && !email.isBlank()) {
            Assert.assertTrue(details.HasContactButton(".btn-email"));
            Assert.assertTrue(details.Text(".contact-details").contains(email));
        }
        if (fixture.get("contactWhatsapp") instanceof String whatsapp && !whatsapp.isBlank()) {
            Assert.assertTrue(details.HasContactButton(".btn-whatsapp"));
        }
        details.ClickBack();
        assertPath("/properties");
    }

    @Test(description = "DETAIL-02: Image gallery switches selected image")
    public void PropertyImageGallery() {
        PropertyDetailsPage details = openFixture(fixtures.publicFixture());
        if (details.ThumbnailCount() < 2) throw new SkipException("Fixture requires at least two distinct images");
        String first = details.MainImageSource();
        details.SelectThumbnail(1);
        Assert.assertNotEquals(details.MainImageSource(), first);
        details.SelectThumbnail(0);
        Assert.assertEquals(details.MainImageSource(), first);
    }

    @Test(description = "DETAIL-03: Unknown property shows error and returns to listing")
    public void UnknownProperty() {
        open("/properties/000000000000000000000000");
        PropertyDetailsPage details = new PropertyDetailsPage(driver);
        Assert.assertFalse(details.Error().isBlank());
        details.ClickBack();
        assertPath("/properties");
    }
}
