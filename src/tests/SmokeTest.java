package tests;

import org.testng.Assert;
import org.testng.annotations.Test;
import base.BaseTest;

public class SmokeTest extends BaseTest {
    @Test(description = "Existing public application availability smoke")
    public void OpenBrowser() {
        open("/");
        Assert.assertFalse(driver.getTitle().isEmpty());
        wait.until(d -> navbarPage.HasRouteLink("/properties"));
        Assert.assertTrue(navbarPage.HasRouteLink("/properties"), "Application navbar should load");
    }
}
