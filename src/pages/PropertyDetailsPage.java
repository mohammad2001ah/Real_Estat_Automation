package pages;

import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class PropertyDetailsPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Heading = By.cssSelector(".property-details-page .property-header h1");
    private final By MainImage = By.cssSelector(".main-image img");
    private final By Thumbnails = By.cssSelector(".image-thumbnails .thumbnail");
    public PropertyDetailsPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }
    public String Title() { return wait.until(ExpectedConditions.visibilityOfElementLocated(Heading)).getText(); }
    public String Text(String selector) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".property-details-page " + selector))).getText();
    }
    public List<String> Specifications() {
        return driver.findElements(By.cssSelector(".property-specs-grid .spec-value")).stream().map(WebElement::getText).toList();
    }
    public int ThumbnailCount() { return driver.findElements(Thumbnails).size(); }
    public String MainImageSource() { return driver.findElement(MainImage).getDomProperty("src"); }
    public void SelectThumbnail(int index) {
        WebElement thumbnail = driver.findElements(Thumbnails).get(index);
        String source = thumbnail.findElement(By.tagName("img")).getDomProperty("src");
        thumbnail.click();
        wait.until(d -> source.equals(MainImageSource()));
    }
    public boolean HasContactButton(String css) {
        return driver.findElements(By.cssSelector(".contact-buttons " + css)).stream().anyMatch(WebElement::isDisplayed);
    }
    public String Error() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".error-page h2"))).getText();
    }
    public void ClickBack() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".property-details-page .back-button, .error-page button"))).click();
    }
}
