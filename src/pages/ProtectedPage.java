package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Route-specific UI markers, independent of the navigation links. */
public class ProtectedPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public ProtectedPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    private By heading(String path) {
        return switch (path) {
            case "/favorites" -> By.cssSelector(".favorites-page .favorites-header h1");
            case "/add-property" -> By.cssSelector(".add-property-page .add-property-header h1");
            case "/my-properties" -> By.cssSelector(".my-properties-page .my-properties-header h1");
            case "/admin" -> By.cssSelector(".admin-dashboard .admin-header h1");
            default -> throw new IllegalArgumentException("Unknown protected route: " + path);
        };
    }

    public String WaitForHeading(String path) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(heading(path))).getText();
    }

    public boolean IsHeadingDisplayed(String path) {
        return driver.findElements(heading(path)).stream().anyMatch(WebElement::isDisplayed);
    }

    public boolean IsAccessDeniedDisplayed() {
        return driver.findElements(By.cssSelector("main h1, main h2, main [role='alert']"))
                .stream().filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .map(s -> s.toLowerCase(java.util.Locale.ROOT))
                .anyMatch(s -> s.contains("access denied") || s.contains("forbidden")
                        || s.contains("unauthorized") || s.contains("not authorized")
                        || s.contains("403"));
    }
}
