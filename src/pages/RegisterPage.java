package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class RegisterPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final By FullNameField = By.cssSelector(".auth-form input[type='text']");
    private final By EmailField = By.cssSelector(".auth-form input[type='email']");
    private final By PasswordField = By.xpath("(//form[contains(@class,'auth-form')]//input[@type='password'])[1]");
    private final By ConfirmPasswordField = By.xpath("(//form[contains(@class,'auth-form')]//input[@type='password'])[2]");
    private final By AccountTypeDropdown = By.cssSelector(".auth-form select");
    private final By CreateAccountButton = By.cssSelector(".auth-form button[type='submit']");
    private final By ErrorMessage = By.cssSelector(".auth-container .error-message");

    public RegisterPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    private void enter(By field, String value) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(field)).clear();
        driver.findElement(field).sendKeys(value);
    }

    public void EnterFullName(String fullName) { enter(FullNameField, fullName); }
    public void EnterEmail(String email) { enter(EmailField, email); }
    public void EnterPassword(String password) { enter(PasswordField, password); }
    public void EnterConfirmPassword(String password) { enter(ConfirmPasswordField, password); }

    public void SelectAccountType(String accountType) {
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(AccountTypeDropdown)))
                .selectByValue(accountType);
    }

    public void ClickCreateAccount() {
        wait.until(ExpectedConditions.elementToBeClickable(CreateAccountButton)).click();
    }

    public void Register(String name, String email, String password, String confirmation, String role) {
        EnterFullName(name);
        EnterEmail(email);
        EnterPassword(password);
        EnterConfirmPassword(confirmation);
        SelectAccountType(role);
        ClickCreateAccount();
    }

    public boolean IsLogoutButtonDisplayed() {
        return new NavbarPage(driver).IsLogoutButtonDisplayed();
    }

    public String ErrorMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ErrorMessage)).getText();
    }

    private boolean validity(By field, String property) {
        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validity[arguments[1]];", driver.findElement(field), property));
    }

    public boolean IsFullNameMissing() { return validity(FullNameField, "valueMissing"); }
    public boolean IsEmailMissing() { return validity(EmailField, "valueMissing"); }
    public boolean IsEmailTypeMismatch() { return validity(EmailField, "typeMismatch"); }
    public boolean IsPasswordMissing() { return validity(PasswordField, "valueMissing"); }
    public boolean IsConfirmPasswordMissing() { return validity(ConfirmPasswordField, "valueMissing"); }

    public String GetFullNameValidationMessage() { return driver.findElement(FullNameField).getDomProperty("validationMessage"); }
    public String GetEmailValidationMessage() { return driver.findElement(EmailField).getDomProperty("validationMessage"); }
    public String GetPasswordValidationMessage() { return driver.findElement(PasswordField).getDomProperty("validationMessage"); }
    public String GetConfirmPasswordValidationMessage() { return driver.findElement(ConfirmPasswordField).getDomProperty("validationMessage"); }
}
