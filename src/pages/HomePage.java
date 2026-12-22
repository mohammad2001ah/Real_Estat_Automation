package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class HomePage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By Contact = By.cssSelector(".contact-form form");
    public HomePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }
    public String HeroTitle() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".hero-title"))).getText();
    }
    public void ClickHero(String path) {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".hero-actions a[href='" + path + "']"))).click();
    }
    public void ClickFooter(String path) {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("footer a[href='" + path + "']"))).click();
    }
    public void ClickCta() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".cta-section a[href='/add-property']"))).click();
    }
    public void ScrollToSection(String label, String selector) {
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//nav//button[normalize-space()='" + label + "']"))).click();
        WebElement section = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(selector)));
        wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                "const r=arguments[0].getBoundingClientRect(); return r.top < innerHeight && r.bottom > 0;", section)));
    }
    public void FillContact(String email) {
        WebElement form = wait.until(ExpectedConditions.visibilityOfElementLocated(Contact));
        var inputs = form.findElements(By.cssSelector("input"));
        String[] values = {"QA", "Test", email, "0000000000", "QA automated contact"};
        for (int i = 0; i < values.length; i++) { inputs.get(i).clear(); inputs.get(i).sendKeys(values[i]); }
        form.findElement(By.tagName("textarea")).sendKeys("Disposable QA message; no external contact.");
    }
    public void SubmitContact() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".contact-form button[type='submit']"))).click();
    }
    public boolean ContactValidity(String css, String property) {
        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validity[arguments[1]];", driver.findElement(By.cssSelector(".contact-form " + css)), property));
    }
    public long RequiredFieldCount() {
        return driver.findElements(By.cssSelector(".contact-form [required]")).size();
    }
    public boolean AllContactFieldsMissing() {
        return driver.findElements(By.cssSelector(".contact-form [required]")).stream().allMatch(field ->
                Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript("return arguments[0].validity.valueMissing;", field)));
    }
    public void ChooseLanguage(String language) {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("nav .language-btn"))).click();
        int index = "ar".equals(language) ? 2 : 1;
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("nav .language-option:nth-child(" + index + ")"))).click();
    }
    public boolean LanguageIs(String language, String direction) {
        return wait.until(d -> language.equals(d.findElement(By.tagName("html")).getDomAttribute("lang"))
                && direction.equals(d.findElement(By.tagName("html")).getDomAttribute("dir")));
    }
}
