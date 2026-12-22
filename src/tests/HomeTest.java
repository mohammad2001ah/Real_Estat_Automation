package tests;

import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import base.BaseTest;
import pages.HomePage;

public class HomeTest extends BaseTest {
    private HomePage home() {
        open("/");
        HomePage page = new HomePage(driver);
        Assert.assertEquals(page.HeroTitle(), "Find Your Dream Home in Jordan");
        return page;
    }

    @DataProvider(name = "heroLinks")
    public Object[][] HeroLinks() { return new Object[][] {{"/properties"}, {"/register"}}; }

    @Test(dataProvider = "heroLinks", description = "HOME-01: Hero navigation")
    public void HeroNavigation(String path) { home().ClickHero(path); assertPath(path); }

    @DataProvider(name = "footerLinks")
    public Object[][] FooterLinks() { return new Object[][] {{"/"}, {"/properties"}, {"/register"}}; }

    @Test(dataProvider = "footerLinks", description = "HOME-02: Footer public navigation")
    public void FooterNavigation(String path) { home().ClickFooter(path); assertPath(path); }

    @Test(description = "HOME-03: About section reachable from navbar")
    public void AboutNavigation() { home().ScrollToSection("About", "#about"); }

    @Test(description = "HOME-04: Contact section reachable from navbar")
    public void ContactNavigation() { home().ScrollToSection("Contact", "#contact"); }

    @Test(description = "HOME-05: Guest Add Your Property CTA requires login")
    public void AddPropertyCtaRequiresLogin() { home().ClickCta(); assertGuestAtLogin(); }

    @Test(description = "HOME-06: Empty contact form blocks submission")
    public void ContactRequiredFields() {
        HomePage page = home();
        page.SubmitContact();
        Assert.assertEquals(page.RequiredFieldCount(), 6L);
        Assert.assertTrue(page.AllContactFieldsMissing());
        assertPath("/");
    }

    @Test(description = "HOME-07: Contact email format validation")
    public void ContactInvalidEmail() {
        HomePage page = home();
        page.FillContact("qa010.example.com");
        page.SubmitContact();
        Assert.assertTrue(page.ContactValidity("input[type='email']", "typeMismatch"));
        assertPath("/");
    }

    @Test(description = "HOME-08: Contact valid submission feedback (functional gap if not implemented)")
    public void ContactSubmissionFeedback() {
        HomePage page = home();
        page.FillContact("qa010@example.com");
        page.SubmitContact();
        // The form should acknowledge the submission. Do not send email or verify an external inbox.
        wait.withMessage("Contact form has no visible submission confirmation")
                .until(ExpectedConditions.or(
                        ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".contact-form .success-message")),
                        ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".contact-form [role='status']"))));
    }

    @Test(description = "I18N-01: EN -> AR persists after refresh -> EN")
    public void LanguageSwitchAndPersistence() {
        HomePage page = home();
        String en = page.HeroTitle();
        page.ChooseLanguage("ar");
        Assert.assertTrue(page.LanguageIs("ar", "rtl"));
        wait.until(d -> !en.equals(page.HeroTitle()));
        Assert.assertNotEquals(page.HeroTitle(), en);
        driver.navigate().refresh();
        Assert.assertTrue(page.LanguageIs("ar", "rtl"));
        wait.until(d -> !en.equals(page.HeroTitle()));
        Assert.assertNotEquals(page.HeroTitle(), en);
        page.ChooseLanguage("en");
        Assert.assertTrue(page.LanguageIs("en", "ltr"));
        wait.until(d -> en.equals(page.HeroTitle()));
        Assert.assertEquals(page.HeroTitle(), en);
    }

    @DataProvider(name = "viewports")
    public Object[][] Viewports() {
        return new Object[][] {{390,844,"/"},{768,1024,"/"},{1440,900,"/"},
                {390,844,"/properties"},{768,1024,"/properties"},{1440,900,"/properties"}};
    }

    @Test(dataProvider = "viewports", description = "RESP-01: No horizontal overflow; navigation accessible")
    public void ResponsiveLayout(int width, int height, String path) {
        ((ChromeDriver) driver).executeCdpCommand("Emulation.setDeviceMetricsOverride",
                Map.of("width", width, "height", height, "deviceScaleFactor", 1, "mobile", width < 768));
        open(path);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("nav.navbar")));
        wait.until(d -> navbarPage.HasRouteLink("/properties"));
        if ("/properties".equals(path)) new pages.PropertiesPage(driver).WaitForReady();
        else new HomePage(driver).HeroTitle();
        JavascriptExecutor js = (JavascriptExecutor) driver;
        long viewport = ((Number) js.executeScript("return window.innerWidth")).longValue();
        long content = ((Number) js.executeScript("return document.documentElement.scrollWidth")).longValue();
        Assert.assertEquals(viewport, (long) width, "Requested viewport should be emulated");
        Assert.assertTrue(content <= viewport + 1, "Horizontal overflow at " + width + "px: " + content);
    }
}
