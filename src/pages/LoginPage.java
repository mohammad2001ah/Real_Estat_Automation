package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class LoginPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By EmailField = By.cssSelector(".auth-form input[type='email']");
    private final By PasswordField = By.cssSelector(".auth-form input[type='password']");
    private final By LoginButton = By.cssSelector(".auth-form button[type='submit']");
    private final By ErrorMessage = By.cssSelector(".auth-container .error-message");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void WaitUntilReady() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(EmailField));
        wait.until(ExpectedConditions.visibilityOfElementLocated(PasswordField));
        wait.until(ExpectedConditions.elementToBeClickable(LoginButton));
    }

    public void EnterEmail(String email) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(EmailField)).clear();
        driver.findElement(EmailField).sendKeys(email);
    }

    public void EnterPassword(String password) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(PasswordField)).clear();
        driver.findElement(PasswordField).sendKeys(password);
    }

    public void clickLogin() {
        wait.until(ExpectedConditions.elementToBeClickable(LoginButton)).click();
    }

    public void Login(String email, String password) {
        WaitUntilReady();
        EnterEmail(email);
        EnterPassword(password);
        clickLogin();
    }

    public String ErrorMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ErrorMessage)).getText();
    }

    private boolean validity(By field, String property) {
        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validity[arguments[1]];", driver.findElement(field), property));
    }

    public boolean IsEmailMissing() { return validity(EmailField, "valueMissing"); }
    public boolean IsPasswordMissing() { return validity(PasswordField, "valueMissing"); }
    public boolean IsEmailTypeMismatch() { return validity(EmailField, "typeMismatch"); }
    public boolean IsEmailValid() { return validity(EmailField, "valid"); }
    public boolean IsPasswordValid() { return validity(PasswordField, "valid"); }

    public boolean IsLogoutButtonDisplayed() {
        return new NavbarPage(driver).IsLogoutButtonDisplayed();
    }
}
