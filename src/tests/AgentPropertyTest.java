package tests;

import java.io.IOException;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.ApiFixtures;
import base.BaseTest;
import base.TestImages;
import pages.AddPropertyPage;
import pages.MyPropertiesPage;

public class AgentPropertyTest extends BaseTest {
    private final ApiFixtures fixtures = new ApiFixtures();

    private AddPropertyPage addPage() {
        open("/add-property");
        assertPath("/add-property");
        return new AddPropertyPage(driver);
    }

    private MyPropertiesPage myPage() {
        open("/my-properties");
        assertPath("/my-properties");
        MyPropertiesPage page = new MyPropertiesPage(driver);
        page.WaitForReady();
        return page;
    }

    @DataProvider(name = "requiredFields")
    public Object[][] RequiredFields() {
        return new Object[][] {{"title"},{"price"},{"location"},{"area"},{"bedrooms"},{"contactPhone"}};
    }

    @Test(dataProvider = "requiredFields", description = "ADD-01: Empty required property form field")
    public void RequiredPropertyField(String field) {
        loginAs("agent");
        AddPropertyPage page = addPage();
        page.Fill(ApiFixtures.uniqueTitle(), field);
        page.Submit();
        Assert.assertTrue(page.Validity(field, "valueMissing"), "Missing property validation: " + field);
        Assert.assertFalse(page.IsErrorDisplayed(), "Native validation should block submit");
        assertPath("/add-property");
    }

    @Test(description = "ADD-02: Optional contact email must be valid if populated")
    public void InvalidContactEmail() {
        loginAs("agent");
        AddPropertyPage page = addPage();
        page.Fill(ApiFixtures.uniqueTitle(), "");
        page.SetField("contactEmail", "qa010.example.com");
        page.Submit();
        Assert.assertTrue(page.Validity("contactEmail", "typeMismatch"));
        assertPath("/add-property");
    }

    @DataProvider(name = "tooFewImages")
    public Object[][] TooFewImages() { return new Object[][] {{0},{4}}; }

    @Test(dataProvider = "tooFewImages", description = "ADD-03: 0/4 images rejected")
    public void MinimumImages(int count) throws IOException {
        loginAs("agent");
        AddPropertyPage page = addPage();
        page.Fill(ApiFixtures.uniqueTitle(), "");
        try (TestImages images = new TestImages(count)) {
            page.SelectImages(images.paths());
            page.WaitForPreviews(count);
            page.Submit();
            Assert.assertTrue(page.ErrorMessage().contains("Must add " + (5 - count) + " more images"));
            assertPath("/add-property");
        }
    }

    @Test(description = "ADD-04: 15 previews permitted")
    public void MaximumAllowedImages() throws IOException {
        loginAs("agent");
        AddPropertyPage page = addPage();
        try (TestImages images = new TestImages(15)) {
            page.SelectImages(images.paths());
            page.WaitForPreviews(15);
            Assert.assertFalse(page.IsErrorDisplayed());
        }
    }

    @Test(description = "ADD-05: 16 images rejected without previews")
    public void TooManyImages() throws IOException {
        loginAs("agent");
        AddPropertyPage page = addPage();
        try (TestImages images = new TestImages(16)) {
            page.SelectImages(images.paths());
            Assert.assertEquals(page.ErrorMessage(), "Maximum 15 images allowed");
            Assert.assertEquals(page.PreviewCount(), 0);
        }
    }

    @Test(description = "ADD-06: Removing fifth image restores minimum warning")
    public void RemoveImage() throws IOException {
        loginAs("agent");
        AddPropertyPage page = addPage();
        try (TestImages images = new TestImages(5)) {
            page.SelectImages(images.paths());
            page.WaitForPreviews(5);
            page.RemoveFirstImage();
            page.WaitForPreviews(4);
            Assert.assertTrue(page.ImageHint().contains("Must add 1 more images"));
        }
    }

    @Test(description = "ADD-07: Cancel does not create a property")
    public void CancelProperty() {
        ApiFixtures.Session owner = fixtures.register("agent");
        String title = ApiFixtures.uniqueTitle();
        login(owner.account());
        AddPropertyPage page = addPage();
        page.Fill(title, "");
        page.Cancel();
        assertPath("/properties");
        Assert.assertNull(fixtures.findOwnProperty(owner, title));
    }

    @Test(description = "ADD-08: Agent can create valid property with five images; pending and not publicly listed")
    public void CreateProperty() throws IOException {
        ApiFixtures.Session owner = fixtures.register("agent");
        String title = ApiFixtures.uniqueTitle();
        login(owner.account());
        try (TestImages images = new TestImages(5)) {
            AddPropertyPage page = addPage();
            page.Fill(title, "");
            page.SelectImages(images.paths());
            page.WaitForPreviews(5);
            page.Submit();
            Assert.assertTrue(page.SuccessMessage().contains("Property added successfully"));
            assertPath("/properties");
            MyPropertiesPage mine = myPage();
            mine.WaitForProperty(title);
            Map<String,Object> created = fixtures.findOwnProperty(owner,title);
            Assert.assertNotNull(created);
            Assert.assertEquals(created.get("status"), "pending");
            Assert.assertEquals(((Number)created.get("price")).longValue(), 85000L);
            Assert.assertEquals(((java.util.List<?>)created.get("images")).size(), 5);
            Assert.assertFalse(fixtures.publicListings().stream().anyMatch(p -> title.equals(p.get("title"))),
                    "Pending property must not appear in public listing");
        } finally {
            fixtures.cleanupByTitle(owner, title);
        }
    }

    @Test(description = "AGENT-01: New agent sees empty My Properties and can navigate to Add")
    public void EmptyMyProperties() {
        login(fixtures.register("agent").account());
        MyPropertiesPage mine = myPage();
        Assert.assertTrue(mine.IsEmpty());
        mine.ClickAdd();
        assertPath("/add-property");
    }

    @Test(description = "AGENT-02: Agent sees own property, not another agent's")
    public void OwnPropertiesOnly() {
        ApiFixtures.Session first = fixtures.register("agent");
        ApiFixtures.Session second = fixtures.register("agent");
        ApiFixtures.Property own = fixtures.createProperty(first);
        ApiFixtures.Property other = null;
        try {
            other = fixtures.createProperty(second);
            login(first.account());
            MyPropertiesPage mine = myPage();
            mine.WaitForProperty(own.title());
            Assert.assertFalse(mine.Contains(other.title()));
        } finally {
            if (other != null) fixtures.cleanupProperty(other);
            fixtures.cleanupProperty(own);
        }
    }

    @Test(description = "AGENT-03: Cancel delete leaves the disposable property")
    public void CancelDeleteProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            login(property.owner().account());
            MyPropertiesPage mine = myPage();
            mine.WaitForProperty(property.title());
            mine.Delete(property.title(), false);
            Assert.assertTrue(mine.Contains(property.title()));
            Assert.assertNotNull(fixtures.findOwnProperty(property.owner(), property.title()));
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "AGENT-04: Confirm delete removes own disposable property")
    public void DeleteProperty() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            login(property.owner().account());
            MyPropertiesPage mine = myPage();
            mine.WaitForProperty(property.title());
            mine.Delete(property.title(), true);
            driver.navigate().refresh();
            mine.WaitForReady();
            Assert.assertFalse(mine.Contains(property.title()));
            Assert.assertNull(fixtures.findOwnProperty(property.owner(), property.title()));
        } finally { fixtures.cleanupProperty(property); }
    }

    @Test(description = "AGENT-05: Edit action opens prefilled edit form (route currently missing in source)")
    public void EditPropertyNavigation() {
        ApiFixtures.Property property = fixtures.createProperty(fixtures.register("agent"));
        try {
            login(property.owner().account());
            MyPropertiesPage mine = myPage();
            mine.Edit(property.title());
            assertPath("/edit-property/" + property.id());
            Assert.assertEquals(wait.withMessage("Edit Property route should render a prefilled form")
                    .until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main input[name='title']")))
                    .getDomProperty("value"), property.title());
        } finally { fixtures.cleanupProperty(property); }
    }
}
