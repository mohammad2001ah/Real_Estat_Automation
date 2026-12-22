package pages;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.Select;

public class PropertiesPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Heading = By.cssSelector(".properties-header h1");
    private final By Cards = By.cssSelector(".properties-grid a.property-card");
    private final By CardTitle = By.cssSelector(".property-title");
    private final By CardLocation = By.cssSelector(".property-location");
    private final By Location = By.cssSelector(".filters-card input[name='location']");
    private final By Search = By.cssSelector(".filters-card button[type='submit']");
    private final By Reset = By.cssSelector(".filters-card button[type='button']");
    private final By Loading = By.cssSelector(".properties-main .loading-container");
    private final By Results = By.cssSelector(".properties-main .properties-grid, .properties-main .no-properties");
    private final By Empty = By.cssSelector(".properties-main .no-properties");
    private final By FavoriteButton = By.cssSelector("button.favorite-btn");

    public PropertiesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void WaitForReady() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(Heading));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(Loading));
        wait.until(ExpectedConditions.visibilityOfElementLocated(Results));
    }

    public String HeadingText() { return driver.findElement(Heading).getText(); }

    public Set<String> PropertyLinks() {
        return driver.findElements(Cards).stream()
                .map(card -> card.getDomAttribute("href")).collect(Collectors.toSet());
    }

    public List<String> PropertyLocations() {
        return driver.findElements(Cards).stream()
                .map(card -> card.findElement(CardLocation).getText()).toList();
    }

    public List<String> MatchingLinks(String title) {
        return driver.findElements(Cards).stream()
                .filter(card -> title.equals(card.findElement(CardTitle).getText()))
                .map(card -> card.getDomAttribute("href")).toList();
    }

    private WebElement cardByLink(String link) {
        return wait.until(d -> d.findElements(Cards).stream()
                .filter(card -> link.equals(card.getDomAttribute("href")))
                .findFirst().orElse(null));
    }

    public void OpenProperty(String link) { cardByLink(link).click(); }

    public void SearchLocation(String value) {
        WaitForReady();
        WebElement previous = driver.findElement(Results);
        WebElement location = driver.findElement(Location);
        location.clear();
        location.sendKeys(value);
        driver.findElement(Search).click();
        // The current React view removes the old grid while fetching.
        wait.until(ExpectedConditions.stalenessOf(previous));
        WaitForReady();
    }

    public void ResetFilters() {
        WaitForReady();
        WebElement previous = driver.findElement(Results);
        driver.findElement(Reset).click();
        wait.until(ExpectedConditions.stalenessOf(previous));
        WaitForReady();
    }

    public String LocationValue() { return driver.findElement(Location).getDomProperty("value"); }
    public boolean IsEmpty() { return driver.findElements(Empty).stream().anyMatch(WebElement::isDisplayed); }

    public void AddFavorite(String link) {
        WebElement button = cardByLink(link).findElement(FavoriteButton);
        if (button.getDomAttribute("class").contains("active"))
            throw new IllegalStateException("Expected an empty disposable user's favorite");
        wait.until(ExpectedConditions.elementToBeClickable(button)).click();
        wait.until(d -> {
            WebElement current = cardByLink(link).findElement(FavoriteButton);
            return current.isEnabled() && current.getDomAttribute("class").contains("active");
        });
    }
    public void Filter(String location, String minPrice, String maxPrice, String bedrooms) {
        WaitForReady();
        WebElement previous = driver.findElement(Results);
        for (String[] field : new String[][] {{"location", location}, {"minPrice", minPrice}, {"maxPrice", maxPrice}}) {
            WebElement input = driver.findElement(By.cssSelector(".filters-card input[name='" + field[0] + "']"));
            input.clear();
            input.sendKeys(field[1]);
        }
        new Select(driver.findElement(By.cssSelector(".filters-card select[name='bedrooms']"))).selectByValue(bedrooms);
        driver.findElement(Search).click();
        wait.until(ExpectedConditions.stalenessOf(previous));
        WaitForReady();
    }
}
