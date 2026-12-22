package base;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import pages.LoginPage;
import pages.NavbarPage;
import pages.RegisterPage;

public class BaseTest {
    protected static final String BASE_URL = TestData.BASE_URL;
    private static final Map<String, TestData.Account> ACCOUNTS = new HashMap<>();
    protected WebDriver driver;
    protected WebDriverWait wait;
    protected LoginPage loginPage;
    protected RegisterPage registerPage;
    protected NavbarPage navbarPage;

    @BeforeMethod
    public void Setup() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.parseBoolean(TestData.setting("QA_HEADLESS", "false"))) {
            options.addArguments("--headless=new");
        }
        String binary = TestData.setting("QA_CHROME_BINARY", "");
        if (!binary.isBlank()) options.setBinary(binary);
        options.addArguments("--window-size=1440,1000", "--lang=en-US");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        loginPage = new LoginPage(driver);
        registerPage = new RegisterPage(driver);
        navbarPage = new NavbarPage(driver);
    }

    protected void open(String path) { driver.get(BASE_URL + path); }

    protected void assertPath(String path) {
        wait.withMessage("Expected navigation to " + path)
                .until(ExpectedConditions.urlToBe(BASE_URL + path));
        Assert.assertEquals(driver.getCurrentUrl(), BASE_URL + path);
    }

    protected void assertGuestAtLogin() {
        assertPath("/login");
        loginPage.WaitUntilReady();
        Assert.assertTrue(navbarPage.IsLogoutButtonHidden(), "Logout should disappear");
        Assert.assertTrue(navbarPage.IsLoginLinkDisplayed(), "Login link should be visible");
        Assert.assertTrue(navbarPage.IsRegisterLinkDisplayed(), "Register link should be visible");
        Assert.assertFalse(navbarPage.HasSignedInUI(), "Guest must not retain authenticated navigation");
    }

    protected void logout() {
        navbarPage.ClickLogout();
        assertGuestAtLogin();
    }

    protected void assertSignedIn(String role) {
        navbarPage.WaitForSignedIn();
        Assert.assertTrue(navbarPage.IsRoleDisplayed(role), "Unexpected authenticated role: " + role);
        Assert.assertTrue(navbarPage.HasRouteLink("/favorites"), "Favorites navigation missing");
    }

    protected void login(TestData.Account account) {
        open("/login");
        loginPage.Login(account.email, account.password);
        assertPath(switch (account.role) {
            case "agent" -> "/my-properties";
            case "admin" -> "/admin";
            default -> "/properties";
        });
        assertSignedIn(account.role);
    }

    /** Create a new disposable account via the UI, leaving it signed in. */
    protected TestData.Account createDisposableAccount(String role) {
        if (!"user".equals(role) && !"agent".equals(role))
            throw new IllegalArgumentException("Only user/agent can be self-registered");
        TestData.Account account = new TestData.Account(
                TestData.uniqueEmail(), TestData.freshPassword(), role);
        open("/register");
        registerPage.Register("QA010 Test " + role, account.email, account.password, account.password, role);
        assertPath("/");
        assertSignedIn(role);
        return account;
    }

    /** Use configured sandbox accounts, otherwise provision once per role per JVM. */
    protected TestData.Account accountFor(String role) {
        synchronized (ACCOUNTS) {
            TestData.Account existing = ACCOUNTS.get(role);
            if (existing != null) return existing;
            String prefix = "QA_" + role.toUpperCase(java.util.Locale.ROOT);
            String email = TestData.setting(prefix + "_EMAIL", "");
            String password = TestData.setting(prefix + "_PASSWORD", "");
            if (email.isBlank() != password.isBlank())
                throw new IllegalStateException("Set both " + prefix + "_EMAIL and " + prefix + "_PASSWORD");
            if (!email.isBlank()) {
                existing = new TestData.Account(email, password, role);
            } else if ("admin".equals(role)) {
                throw new SkipException("Optional admin baseline requires QA_ADMIN_EMAIL and QA_ADMIN_PASSWORD");
            } else {
                existing = createDisposableAccount(role);
                logout();
            }
            ACCOUNTS.put(role, existing);
            return existing;
        }
    }

    protected void loginAs(String role) { login(accountFor(role)); }

    /** Only key presence is observed; token and private data are never printed. */
    protected boolean storageHas(String key) {
        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return localStorage.getItem(arguments[0]) !== null;", key));
    }

    @AfterMethod(alwaysRun = true)
    public void CloseTest(ITestResult result) {
        try {
            String status = switch (result.getStatus()) {
                case ITestResult.SUCCESS -> "PASSED";
                case ITestResult.FAILURE -> "FAILED";
                case ITestResult.SKIP -> "SKIPPED";
                default -> "OTHER";
            };
            System.out.println(status + ": " + result.getName());
        } finally {
            if (driver != null) {
                driver.quit();
                driver = null;
            }
        }
    }
}
