package tests;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiFixtures;
import base.BaseTest;
import pages.AdminPage;

public class AdminDashboardTest extends BaseTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    private AdminPage dashboard(ApiFixtures.Session admin, String tab) {
        login(admin.account());
        AdminPage page = new AdminPage(driver);
        page.Tab(tab);
        return page;
    }

    private AdminPage refreshTab(String tab) {
        driver.navigate().refresh();
        assertPath("/admin");
        AdminPage page = new AdminPage(driver);
        page.Tab(tab);
        return page;
    }

    @Test(description = "ADMIN-01: Dashboard tabs and data panels")
    public void DashboardTabs() {
        AdminPage page = dashboard(fixtures.admin(), "properties");
        page.Tab("moderation");
        page.Tab("users");
        page.Tab("properties");
    }

    @Test(description = "ADMIN-02: Pending count matches moderation rows")
    public void PendingCountMatchesRows() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            AdminPage page = dashboard(admin, "moderation");
            Assert.assertTrue(page.RowText(property.title()).contains("Pending"));
            Assert.assertEquals(page.PendingCount(), page.RowCount(), "Dashboard pending statistic should match pending rows");
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "ADMIN-03: Approve a disposable pending property and expose it in public listing")
    public void ApproveProperty() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            AdminPage page = dashboard(admin, "moderation");
            page.ClickRow(property.title(), ".btn-approve");
            Assert.assertEquals(page.AcceptAlert(), "Property approved successfully!");
            page.WaitRemoved(property.title());
            page.Tab("properties");
            Assert.assertTrue(page.RowText(property.title()).contains(property.title()));
            Assert.assertTrue(fixtures.publicListings().stream().anyMatch(p -> property.id().equals(p.get("_id"))));
            Assert.assertEquals(fixtures.findOwnProperty(property.owner(), property.title()).get("status"), "approved");
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "ADMIN-04: Cancel reject leaves pending property")
    public void CancelReject() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            AdminPage page = dashboard(admin, "moderation");
            page.ClickRow(property.title(), ".btn-reject");
            page.DismissAlert();
            Assert.assertTrue(page.Contains(property.title()));
            Assert.assertEquals(fixtures.findOwnProperty(property.owner(), property.title()).get("status"), "pending");
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "ADMIN-05: Reject disposable pending property; keep out of public listing")
    public void RejectProperty() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            AdminPage page = dashboard(admin, "moderation");
            page.ClickRow(property.title(), ".btn-reject");
            Assert.assertTrue(page.AcceptAlert().contains("reject"));
            Assert.assertEquals(page.AcceptAlert(), "Property rejected successfully!");
            page.WaitRemoved(property.title());
            Assert.assertEquals(fixtures.findOwnProperty(property.owner(), property.title()).get("status"), "rejected");
            Assert.assertFalse(fixtures.publicListings().stream().anyMatch(p -> property.id().equals(p.get("_id"))));
        } finally { fixtures.cleanupProperty(property); }
    }

    @DataProvider(name = "propertyActions")
    public Object[][] PropertyActions() { return new Object[][] {{"cancel-delete"},{"delete"},{"edit"}}; }

    @Test(dataProvider = "propertyActions", description = "ADMIN-06: Admin property management on disposable approved listing")
    public void PropertyManagement(String action) {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            fixtures.api.patch("/properties/" + property.id() + "/approve", admin.token()).require(200);
            AdminPage page = dashboard(admin, "properties");
            if ("edit".equals(action)) {
                page.ClickRow(property.title(), ".btn-edit");
                assertPath("/edit-property/" + property.id());
                Assert.assertEquals(wait.withMessage("Admin Edit Property should render a prefilled form")
                        .until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main input[name='title']")))
                        .getDomProperty("value"), property.title());
            } else {
                page.ClickRow(property.title(), ".btn-delete");
                if ("cancel-delete".equals(action)) {
                    page.DismissAlert();
                    Assert.assertTrue(page.Contains(property.title()));
                    Assert.assertNotNull(fixtures.findOwnProperty(property.owner(), property.title()));
                } else {
                    page.AcceptAlert();
                    page.WaitRemoved(property.title());
                    Assert.assertNull(fixtures.findOwnProperty(property.owner(), property.title()));
                }
            }
        } finally { fixtures.cleanupProperty(property); }
    }

    @DataProvider(name = "userActions")
    public Object[][] UserActions() { return new Object[][] {{"cancel-edit"},{"edit"},{"cancel-delete"},{"delete"}}; }

    @Test(dataProvider = "userActions", description = "ADMIN-07: Edit/delete and cancel actions on new disposable user")
    public void UserManagement(String action) {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Session user = fixtures.register("user");
        try {
            AdminPage page = dashboard(admin, "users");
            String email = user.account().email;
            Assert.assertTrue(page.RowText(email).contains("QA010 Disposable user"));
            if (action.contains("edit")) {
                String name = "QA010 Updated User";
                page.EditUser(email, name, email, "agent");
                if ("cancel-edit".equals(action)) {
                    page.CancelUserEdit();
                    Assert.assertTrue(refreshTab("users").RowText(email).contains("QA010 Disposable user"));
                } else {
                    page.SaveUser();
                    Assert.assertEquals(page.AcceptAlert(), "User updated successfully!");
                    String row = refreshTab("users").RowText(email);
                    Assert.assertTrue(row.contains(name));
                    Assert.assertTrue(row.contains("Agent"));
                }
            } else {
                page.ClickRow(email, ".btn-delete");
                if ("cancel-delete".equals(action)) {
                    page.DismissAlert();
                    Assert.assertTrue(refreshTab("users").Contains(email));
                } else {
                    page.AcceptAlert();
                    page.WaitRemoved(email);
                    Assert.assertFalse(refreshTab("users").Contains(email));
                }
            }
        } finally { fixtures.cleanupUser(admin, user); }
    }

    @Test(description = "ADMIN-08: Duplicate email update rejected for disposable records")
    public void DuplicateUserEmailRejected() {
        ApiFixtures.Session admin = fixtures.admin();
        ApiFixtures.Session first = fixtures.register("user");
        ApiFixtures.Session second = null;
        try {
            second = fixtures.register("user");
            AdminPage page = dashboard(admin, "users");
            page.EditUser(first.account().email, "QA010 Duplicate", second.account().email, "user");
            page.SaveUser();
            Assert.assertEquals(page.AcceptAlert(), "Failed to update user");
            Assert.assertTrue(refreshTab("users").Contains(first.account().email));
        } finally {
            if (second != null) fixtures.cleanupUser(admin, second);
            fixtures.cleanupUser(admin, first);
        }
    }
}
