package tests;

import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.BaseTest;
import pages.ProtectedPage;

public class AuthorizationTest extends BaseTest {
    @DataProvider(name = "roleRoutes")
    public Object[][] RoleRoutes() {
        return new Object[][] {
            {"RBAC-01", "user", "/admin", false},
            {"RBAC-02", "user", "/add-property", false},
            {"RBAC-03", "user", "/my-properties", false},
            {"RBAC-04", "agent", "/admin", false},
            {"RBAC-05", "agent", "/add-property", true},
            {"RBAC-06", "agent", "/my-properties", true}
        };
    }

    private boolean safeRedirect(String role) {
        Set<String> safe = "agent".equals(role)
                ? Set.of("/", "/login", "/properties", "/my-properties", "/403", "/forbidden", "/unauthorized", "/access-denied")
                : Set.of("/", "/login", "/properties", "/403", "/forbidden", "/unauthorized", "/access-denied");
        boolean safeUrl = safe.stream().anyMatch(path -> driver.getCurrentUrl().equals(BASE_URL + path));
        boolean rendered = driver.findElements(By.cssSelector("main h1, main h2"))
                .stream().anyMatch(WebElement::isDisplayed);
        return safeUrl && rendered;
    }

    @Test(dataProvider = "roleRoutes", description = "RBAC-01–06: Role-based route authorization")
    public void VerifyRoleBasedAccess(String id, String role, String route, boolean allowed) {
        loginAs(role);
        ProtectedPage protectedPage = new ProtectedPage(driver);
        if (allowed) {
            Assert.assertTrue(navbarPage.HasRouteLink(route), id + ": authorized menu link missing");
            navbarPage.OpenRoute(route);
            assertPath(route);
            Assert.assertFalse(protectedPage.WaitForHeading(route).isBlank(), id + ": expected protected screen");
            assertSignedIn(role);
            return;
        }

        Assert.assertFalse(navbarPage.HasRouteLink(route), id + ": unauthorized menu link is exposed");
        open(route);
        // Accept an explicit access-denied screen or an appropriate rendered safe redirect.
        // The currently exposed protected heading is a real failure, not an expected pass.
        wait.withMessage(id + ": No definite access decision at " + route)
                .until(d -> protectedPage.IsHeadingDisplayed(route)
                        || protectedPage.IsAccessDeniedDisplayed() || safeRedirect(role));
        Assert.assertFalse(protectedPage.IsHeadingDisplayed(route),
                id + " / BUG-009-02: " + role + " can render " + route);
        Assert.assertTrue(protectedPage.IsAccessDeniedDisplayed() || safeRedirect(role),
                id + ": expected access denied or appropriate redirect");
    }

    @Test(description = "Optional admin baseline: authorized admin can view dashboard; no admin actions")
    public void AdminCanAccessDashboard() {
        loginAs("admin");
        Assert.assertTrue(navbarPage.HasRouteLink("/admin"));
        navbarPage.OpenRoute("/admin");
        assertPath("/admin");
        Assert.assertEquals(new ProtectedPage(driver).WaitForHeading("/admin"), "Admin Dashboard");
        assertSignedIn("admin");
    }
}
