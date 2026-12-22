package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class NavbarPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By LogoutButton = By.cssSelector("nav .nav-actions button.btn-secondary");
    private final By LoginLink = By.cssSelector("nav .nav-actions a[href='/login']");
    private final By RegisterLink = By.cssSelector("nav .nav-actions a[href='/register']");
    private final By UserName = By.cssSelector("nav .user-info .user-name");
    private final By RoleBadge = By.cssSelector("nav .role-badge");

    public NavbarPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    private boolean shown(By locator) {
        return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
    }

    public void ClickLogout() {
        wait.until(ExpectedConditions.elementToBeClickable(LogoutButton)).click();
    }

    public boolean IsLogoutButtonDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(LogoutButton)).isDisplayed();
    }

    public boolean IsLogoutButtonHidden() {
        return wait.until(ExpectedConditions.invisibilityOfElementLocated(LogoutButton));
    }

    public boolean IsLoginLinkDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(LoginLink)).isDisplayed();
    }

    public boolean IsRegisterLinkDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(RegisterLink)).isDisplayed();
    }

    public void WaitForSignedIn() {
        IsLogoutButtonDisplayed();
        wait.until(ExpectedConditions.visibilityOfElementLocated(UserName));
    }

    public boolean IsRoleDisplayed(String role) {
        return "user".equals(role) ? !shown(RoleBadge)
                : shown(By.cssSelector("nav .role-badge.role-" + role));
    }

    public boolean HasRouteLink(String path) {
        return shown(By.cssSelector("nav a[href='" + path + "']"));
    }

    public void OpenRoute(String path) {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("nav a[href='" + path + "']"))).click();
    }

    public boolean HasSignedInUI() {
        return shown(LogoutButton) || shown(UserName) || HasRouteLink("/favorites");
    }
}
