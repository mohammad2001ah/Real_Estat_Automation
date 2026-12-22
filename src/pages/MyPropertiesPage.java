package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class MyPropertiesPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Rows = By.cssSelector(".my-properties-page .property-item");
    public MyPropertiesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }
    public void WaitForReady() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".my-properties-header h1")));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".my-properties-content .loading-container")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".my-properties-content .properties-grid, .my-properties-content .no-properties")));
    }
    public boolean Contains(String title) {
        return driver.findElements(Rows).stream().anyMatch(row -> title.equals(row.findElement(By.cssSelector(".property-title")).getText()));
    }
    public void WaitForProperty(String title) { wait.until(d -> Contains(title)); }
    private WebElement row(String title) {
        return wait.until(d -> d.findElements(Rows).stream()
                .filter(r -> title.equals(r.findElement(By.cssSelector(".property-title")).getText())).findFirst().orElse(null));
    }
    public void Delete(String title, boolean confirm) {
        row(title).findElement(By.cssSelector(".property-actions button.btn-danger")).click();
        if (confirm) {
            wait.until(ExpectedConditions.alertIsPresent()).accept();
            wait.until(d -> !Contains(title));
        } else {
            wait.until(ExpectedConditions.alertIsPresent()).dismiss();
        }
    }
    public void Edit(String title) { row(title).findElement(By.cssSelector(".property-actions button.btn-secondary")).click(); }
    public void ClickAdd() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".my-properties-content .btn-primary"))).click();
    }
    public boolean IsEmpty() {
        return driver.findElements(By.cssSelector(".my-properties-content .no-properties")).stream().anyMatch(WebElement::isDisplayed);
    }
}
