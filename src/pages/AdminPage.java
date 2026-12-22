package pages;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class AdminPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private String currentTab = "properties";
    public AdminPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }
    private String panel() {
        return switch(currentTab) {
            case "properties" -> ".properties-table-container";
            case "moderation" -> ".moderation-table-container";
            case "users" -> ".users-table-container";
            default -> throw new IllegalStateException("Unknown tab");
        };
    }
    public void Tab(String tab) {
        int position = switch(tab) { case "properties" -> 1; case "moderation" -> 2; case "users" -> 3;
            default -> throw new IllegalArgumentException("Unknown admin tab"); };
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".admin-tabs button:nth-child(" + position + ")"))).click();
        currentTab = tab;
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(panel())));
    }
    private By rows() { return By.cssSelector(panel() + " tbody tr"); }
    private boolean matches(WebElement row, String value) {
        var cells = row.findElements(By.tagName("td"));
        int index = "users".equals(currentTab) ? 1 : 0;
        return cells.size() > index && value.equals(cells.get(index).getText());
    }
    private WebElement row(String value) {
        return wait.until(d -> d.findElements(rows()).stream().filter(r -> matches(r,value)).findFirst().orElse(null));
    }
    public String RowText(String value) { return row(value).getText(); }
    public boolean Contains(String value) {
        return driver.findElements(rows()).stream().anyMatch(r -> matches(r, value));
    }
    public int RowCount() { return driver.findElements(rows()).size(); }
    public int PendingCount() {
        return Integer.parseInt(wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".stats-grid .stat-card.pending h3"))).getText().strip());
    }
    public void ClickRow(String value, String css) { row(value).findElement(By.cssSelector(css)).click(); }
    public String AcceptAlert() {
        var alert = wait.until(ExpectedConditions.alertIsPresent());
        String text = alert.getText();
        alert.accept();
        return text;
    }
    public void DismissAlert() { wait.until(ExpectedConditions.alertIsPresent()).dismiss(); }
    public void WaitRemoved(String value) { wait.until(d -> !Contains(value)); }
    public void EditUser(String email, String name, String newEmail, String role) {
        ClickRow(email, ".btn-edit");
        WebElement modal = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".modal-content")));
        WebElement nameInput = modal.findElement(By.cssSelector("input[type='text']"));
        WebElement emailInput = modal.findElement(By.cssSelector("input[type='email']"));
        nameInput.clear();
        nameInput.sendKeys(name);
        emailInput.clear();
        emailInput.sendKeys(newEmail);
        new Select(modal.findElement(By.tagName("select"))).selectByValue(role);
    }
    public void SaveUser() { wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".modal-content .btn-save"))).click(); }
    public void CancelUserEdit() { wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".modal-content .btn-cancel"))).click(); }
}
