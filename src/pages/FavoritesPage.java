package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class FavoritesPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Heading = By.cssSelector(".favorites-header h1");
    private final By Cards = By.cssSelector(".favorites-grid a.property-card");
    private final By Empty = By.cssSelector(".favorites-page .empty-state h2");

    public FavoritesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void WaitForReady() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(Heading));
    }

    public boolean HasProperty(String link) {
        return driver.findElements(Cards).stream().anyMatch(card -> link.equals(card.getDomAttribute("href")));
    }

    public int SavedCount() { return driver.findElements(Cards).size(); }

    public void WaitForSaved(String link) {
        wait.until(d -> HasProperty(link));
    }

    public boolean IsEmpty() {
        return "No Favorites Yet".equals(wait.until(ExpectedConditions.visibilityOfElementLocated(Empty)).getText());
    }

    public void RemoveFavorite(String link) {
        WebElement card = wait.until(d -> d.findElements(Cards).stream()
                .filter(c -> link.equals(c.getDomAttribute("href"))).findFirst().orElse(null));
        wait.until(ExpectedConditions.elementToBeClickable(
                card.findElement(By.cssSelector("button.favorite-btn.active")))).click();
        wait.until(d -> !HasProperty(link));
    }
}
