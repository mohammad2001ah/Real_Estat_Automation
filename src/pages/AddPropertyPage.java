package pages;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class AddPropertyPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Form = By.cssSelector(".property-form");
    private final By Previews = By.cssSelector(".image-preview-item");
    private final By Error = By.cssSelector(".add-property-container .error-message");
    public AddPropertyPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    public void Fill(String title, String missing) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(Form));
        String[][] values = {{"title",title},{"price","85000"},{"location","Amman QA Test"},
                {"area","120"},{"bedrooms","3"},{"contactPhone","0000000000"},
                {"description","Disposable QA automation listing"},{"contactEmail","qa010@example.com"}};
        for (String[] field : values) {
            WebElement element = driver.findElement(By.cssSelector(".property-form [name='" + field[0] + "']"));
            element.clear();
            if (!field[0].equals(missing)) element.sendKeys(field[1]);
        }
    }

    public void SetField(String name, String value) {
        WebElement field = driver.findElement(By.cssSelector(".property-form [name='" + name + "']"));
        field.clear();
        field.sendKeys(value);
    }

    public boolean Validity(String field, String type) {
        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validity[arguments[1]];",
                driver.findElement(By.cssSelector(".property-form [name='" + field + "']")), type));
    }

    public void SelectImages(List<Path> paths) {
        if (!paths.isEmpty()) driver.findElement(By.id("images")).sendKeys(
                String.join("\n", paths.stream().map(p -> p.toAbsolutePath().toString()).toList()));
    }

    public int PreviewCount() { return driver.findElements(Previews).size(); }
    public void WaitForPreviews(int count) { wait.until(d -> PreviewCount() == count); }

    public void RemoveFirstImage() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".image-preview-item .remove-image-btn"))).click();
    }
    public void Submit() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".property-form button[type='submit']"))).click();
    }
    public String ErrorMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(Error)).getText();
    }
    public boolean IsErrorDisplayed() {
        return driver.findElements(Error).stream().anyMatch(WebElement::isDisplayed);
    }
    public String ImageHint() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".validation-hint"))).getText();
    }
    public String SuccessMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".add-property-container .success-message"))).getText();
    }
    public void Cancel() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".form-actions button[type='button']"))).click();
    }
}
