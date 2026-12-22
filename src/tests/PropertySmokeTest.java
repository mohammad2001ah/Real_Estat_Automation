package tests;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import base.BaseTest;
import base.TestData;
import pages.FavoritesPage;
import pages.PropertiesPage;

/** QA-009's eight additional smoke cases, with read-only listing access and isolated favorites. */
public class PropertySmokeTest extends BaseTest {
    private PropertiesPage listing() {
        open("/properties");
        assertPath("/properties");
        PropertiesPage page = new PropertiesPage(driver);
        page.WaitForReady();
        return page;
    }

    private String fixture(PropertiesPage page) {
        List<String> matches = page.MatchingLinks(TestData.PROPERTY_TITLE);
        if (matches.size() != 1) {
            throw new SkipException("Seed exactly one public listing titled '" + TestData.PROPERTY_TITLE
                    + "' in the test database, or set QA_PROPERTY_TITLE");
        }
        return matches.get(0);
    }

    private FavoritesPage favorites() {
        open("/favorites");
        assertPath("/favorites");
        FavoritesPage page = new FavoritesPage(driver);
        page.WaitForReady();
        return page;
    }

    @Test(description = "SMOKE-01: Guest can open public properties")
    public void GuestCanBrowseProperties() {
        PropertiesPage page = listing();
        Assert.assertEquals(page.HeadingText(), "All Properties");
        Assert.assertFalse(navbarPage.HasSignedInUI());
    }

    @Test(description = "SMOKE-02: Guest can view public property details")
    public void GuestCanOpenPropertyDetails() {
        PropertiesPage page = listing();
        String link = fixture(page);
        page.OpenProperty(link);
        assertPath(link);
        Assert.assertEquals(wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".property-details-page .property-header h1"))).getText(), TestData.PROPERTY_TITLE);
        Assert.assertTrue(navbarPage.IsLoginLinkDisplayed());
    }

    @Test(description = "SMOKE-03: Location search returns matching properties")
    public void SearchByLocation() {
        loginAs("user");
        PropertiesPage page = listing();
        String link = fixture(page);
        page.SearchLocation(TestData.PROPERTY_LOCATION);
        Assert.assertTrue(page.PropertyLinks().contains(link), "Fixture must match configured location");
        Assert.assertFalse(page.PropertyLocations().isEmpty());
        for (String location : page.PropertyLocations()) {
            Assert.assertTrue(location.toLowerCase(Locale.ROOT).contains(TestData.PROPERTY_LOCATION.toLowerCase(Locale.ROOT)),
                    "Search returned a nonmatching location");
        }
    }

    @Test(description = "SMOKE-04: Nonexistent location yields empty results")
    public void SearchNonexistentLocation() {
        loginAs("user");
        PropertiesPage page = listing();
        fixture(page);
        page.SearchLocation("QA010-No-Location-" + UUID.randomUUID());
        Assert.assertTrue(page.IsEmpty());
        Assert.assertTrue(page.PropertyLinks().isEmpty());
    }

    @Test(description = "SMOKE-05: Reset restores the pre-search listing")
    public void ResetSearchFilters() {
        loginAs("user");
        PropertiesPage page = listing();
        fixture(page);
        Set<String> before = page.PropertyLinks();
        page.SearchLocation("QA010-No-Location-" + UUID.randomUUID());
        Assert.assertTrue(page.IsEmpty());
        page.ResetFilters();
        Assert.assertEquals(page.LocationValue(), "");
        Assert.assertEquals(page.PropertyLinks(), before, "Reset must restore original results");
    }

    private void favoriteFlow(boolean refresh, boolean remove) {
        String link = fixture(listing());
        createDisposableAccount("user"); // never change configured or pre-existing users' favorites
        Throwable failure = null;
        try {
            PropertiesPage page = listing();
            page.AddFavorite(link);
            FavoritesPage saved = favorites();
            saved.WaitForSaved(link);
            Assert.assertEquals(saved.SavedCount(), 1);
            if (refresh) {
                driver.navigate().refresh();
                assertPath("/favorites");
                saved.WaitForReady();
                saved.WaitForSaved(link);
                Assert.assertEquals(saved.SavedCount(), 1);
            }
            if (remove) {
                saved.RemoveFavorite(link);
                Assert.assertTrue(saved.IsEmpty());
            }
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                FavoritesPage saved = favorites();
                if (saved.HasProperty(link)) saved.RemoveFavorite(link);
                Assert.assertTrue(saved.IsEmpty(), "Disposable user's favorite should be cleaned up");
            } catch (RuntimeException | AssertionError cleanup) {
                if (failure != null) failure.addSuppressed(cleanup);
                else throw cleanup;
            }
        }
    }

    @Test(description = "SMOKE-06: Add a favorite to an isolated account")
    public void AddFavorite() { favoriteFlow(false, false); }

    @Test(description = "SMOKE-07: Favorite persists after refresh")
    public void RefreshFavorites() { favoriteFlow(true, false); }

    @Test(description = "SMOKE-08: Remove favorite and verify empty state")
    public void RemoveFavorite() { favoriteFlow(false, true); }
}
