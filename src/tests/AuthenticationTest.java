package tests;

import org.openqa.selenium.WindowType;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.BaseTest;
import pages.ProtectedPage;

public class AuthenticationTest extends BaseTest {
    @DataProvider(name = "protectedRoutes")
    public Object[][] ProtectedRoutes() {
        return new Object[][] {
            {"/favorites"}, {"/add-property"}, {"/my-properties"}, {"/admin"}
        };
    }

    private void openFavorites() {
        open("/favorites");
        assertPath("/favorites");
        Assert.assertEquals(new ProtectedPage(driver).WaitForHeading("/favorites"), "My Favorites");
        assertSignedIn("user");
    }

    private void signInAndOpenFavorites() {
        loginAs("user");
        openFavorites();
    }

    private void assertProtectedRouteDeniedToGuest(String route) {
        open(route);
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed(route),
                "Protected content must not render for a guest: " + route);
    }

    @Test(description = "AUTH-001: Successful logout")
    public void VerifySuccessfulLogout() {
        signInAndOpenFavorites();
        logout();
    }

    @Test(description = "AUTH-002: Back after logout from protected page")
    public void BackAfterLogout() {
        signInAndOpenFavorites();
        logout();
        driver.navigate().back();
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed("/favorites"));
    }

    @Test(dataProvider = "protectedRoutes", description = "AUTH-003: Guest direct protected route")
    public void GuestAccessToProtectedRoutes(String route) {
        assertProtectedRouteDeniedToGuest(route);
    }

    @Test(dataProvider = "protectedRoutes", description = "AUTH-004: Direct protected route after logout")
    public void ProtectedRoutesAfterLogout(String route) {
        signInAndOpenFavorites();
        logout();
        assertProtectedRouteDeniedToGuest(route);
    }

    @Test(description = "AUTH-005: Refresh while signed in")
    public void RefreshWhileLoggedIn() {
        signInAndOpenFavorites();
        driver.navigate().refresh();
        assertPath("/favorites");
        Assert.assertEquals(new ProtectedPage(driver).WaitForHeading("/favorites"), "My Favorites");
        assertSignedIn("user");
    }

    @Test(description = "AUTH-006: Refresh after logout")
    public void RefreshAfterLogout() {
        signInAndOpenFavorites();
        logout();
        driver.navigate().refresh();
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed("/favorites"));
    }

    @Test(description = "AUTH-007: Back and forward after logout")
    public void BackAndForwardAfterLogout() {
        signInAndOpenFavorites();
        logout();
        driver.navigate().back();
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed("/favorites"));
        driver.navigate().forward();
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed("/favorites"));
    }

    @Test(description = "AUTH-008: Session storage keys removed on logout")
    public void LocalStorageClearedAfterLogout() {
        signInAndOpenFavorites();
        Assert.assertTrue(storageHas("token"), "Token key should exist when signed in");
        Assert.assertTrue(storageHas("user"), "User key should exist when signed in");
        logout();
        Assert.assertFalse(storageHas("token"), "Logout must remove token key");
        Assert.assertFalse(storageHas("user"), "Logout must remove user key");
        assertProtectedRouteDeniedToGuest("/favorites");
    }

    @Test(description = "AUTH-009 / BUG-009-01: Same-origin cross-tab logout")
    public void LogoutSynchronizesAcrossTabs() {
        signInAndOpenFavorites();
        String first = driver.getWindowHandle();
        driver.switchTo().newWindow(WindowType.TAB);
        String second = driver.getWindowHandle();
        openFavorites();

        driver.switchTo().window(first);
        logout();
        driver.switchTo().window(second);
        // Never refresh first: that masks the confirmed stale-session defect.
        Assert.assertFalse(storageHas("token"), "Both tabs must share cleared localStorage");
        Assert.assertFalse(storageHas("user"), "Both tabs must share cleared user storage");
        wait.withMessage("BUG-009-01: Second tab retained authenticated UI after logout in first tab")
                .until(d -> !navbarPage.HasSignedInUI()
                        && !new ProtectedPage(d).IsHeadingDisplayed("/favorites"));
        assertGuestAtLogin();
    }
    @Test(description = "Supplemental agent authentication: login redirect, refresh and logout/back")
    public void AgentSessionLifecycle() {
        loginAs("agent");
        assertPath("/my-properties");
        new ProtectedPage(driver).WaitForHeading("/my-properties");
        driver.navigate().refresh();
        assertPath("/my-properties");
        new ProtectedPage(driver).WaitForHeading("/my-properties");
        assertSignedIn("agent");
        logout();
        driver.navigate().back();
        assertGuestAtLogin();
        Assert.assertFalse(new ProtectedPage(driver).IsHeadingDisplayed("/my-properties"));
    }
}
