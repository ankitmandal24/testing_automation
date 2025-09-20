import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentHtmlReporter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

public class LoginTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private ExtentReports extent;
    private ExtentTest test;

    // URL base for the login page
    private final String baseUrl = "http://127.0.0.1:8000/login";

    // Page Factory elements for login page
    @FindBy(name = "username")
    private WebElement usernameInput;

    @FindBy(name = "password")
    private WebElement passwordInput;

    // The login button can be input type submit or button inside form
    @FindBy(css = "input[type='submit'], button[type='submit']")
    private WebElement loginButton;

    // Optional message area where error messages appear
    @FindBy(css = ".messages, .errorlist, .text-danger, .alert") 
    private WebElement messageArea;

    @BeforeClass
    public void setup() throws Exception {
        System.setProperty("webdriver.chrome.driver", "C:\\WebDriver\\bin\\chromedriver.exe");
        driver = new ChromeDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        // Initialize Page Factory elements
        PageFactory.initElements(driver, this);

        // Setup ExtentReports
        ExtentHtmlReporter htmlReporter = new ExtentHtmlReporter("LoginTestReport.html");
        extent = new ExtentReports();
        extent.attachReporter(htmlReporter);
    }

    private void navigateToLogin() {
        driver.get(baseUrl);
        // Wait for username input to be visible
        wait.until(ExpectedConditions.visibilityOf(usernameInput));
    }

    private void captureScreenshotOnFailure(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            try {
                TakesScreenshot ts = (TakesScreenshot) driver;
                File srcFile = ts.getScreenshotAs(OutputType.FILE);
                String destPath = "screenshots/" + result.getName() + ".png";
                File destFile = new File(destPath);
                destFile.getParentFile().mkdirs();
                Files.copy(srcFile.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                test.fail("Screenshot on Failure", MediaEntityBuilder.createScreenCaptureFromPath(destPath).build());
            } catch (IOException e) {
                test.error("Failed to capture screenshot: " + e.getMessage());
            }
        }
    }

    @Test(priority = 1, groups = {"negative"})
    public void testMandatoryFieldsEmpty() {
        test = extent.createTest("Test Login with empty mandatory fields", "Leave username and password empty and submit");
        try {
            navigateToLogin();
            test.info("Navigated to login page");

            usernameInput.clear();
            passwordInput.clear();

            test.info("Cleared both username and password input fields");

            loginButton.click();
            test.info("Clicked login button without entering username and password");

            // Wait for error message
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".messages, .errorlist, .text-danger, .alert")),
                    ExpectedConditions.urlContains("login"))); 

            // Assert that error message for mandatory fields is displayed or page remains on login
            boolean errorShown = false;
            try {
                errorShown = messageArea.isDisplayed() && !messageArea.getText().trim().isEmpty();
            } catch (Exception ignored) {
            }
            Assert.assertTrue(errorShown, "Error message should be shown for empty mandatory fields");
            test.pass("Proper error message displayed for empty mandatory username and password fields.");
        } catch (Exception e) {
            test.fail("Exception in testMandatoryFieldsEmpty: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 2, groups = {"negative"})
    public void testInvalidCredentials() {
        test = extent.createTest("Test Login with invalid credentials", "Enter invalid username or password");
        try {
            navigateToLogin();
            test.info("Navigated to login page");

            usernameInput.clear();
            usernameInput.sendKeys("invalidUser");
            passwordInput.clear();
            passwordInput.sendKeys("wrongPass123!");
            test.info("Entered invalid username and password");

            loginButton.click();
            test.info("Clicked login button");

            // Wait for error message or login page reload
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".messages, .errorlist, .text-danger, .alert")),
                    ExpectedConditions.urlContains("login")));

            // Assert error message presence for invalid credentials
            boolean errorShown = false;
            try {
                errorShown = messageArea.isDisplayed() && !messageArea.getText().trim().isEmpty();
            } catch (Exception ignored) {
            }
            Assert.assertTrue(errorShown, "Error message should be shown for invalid credentials");
            test.pass("Proper error message displayed for invalid username or password");
        } catch (Exception e) {
            test.fail("Exception in testInvalidCredentials: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 3, groups = {"positive"})
    public void testValidCredentials() {
        test = extent.createTest("Test Login with valid credentials", "Login with valid username and password");
        try {
            navigateToLogin();
            test.info("Navigated to login page");

            usernameInput.clear();
            usernameInput.sendKeys("pikka");
            passwordInput.clear();
            passwordInput.sendKeys("Ankit@244");
            test.info("Entered valid username and password");

            loginButton.click();
            test.info("Clicked login button");

            // Wait for URL to change from login (assumed login success redirect)
            wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));

            // Check current url does not contain /login to verify login success
            String currentUrl = driver.getCurrentUrl();
            Assert.assertFalse(currentUrl.contains("/login"), "URL should not contain '/login' after successful login");

            test.pass("Successfully logged in with valid credentials, redirected to: " + currentUrl);

            // Logout to reset state for tests if required
            driver.get("http://127.0.0.1:8000/logout");
            wait.until(ExpectedConditions.urlContains("/login"));
            test.info("Logged out to reset session for next tests");

        } catch (Exception e) {
            test.fail("Exception in testValidCredentials: " + e.getMessage());
            throw e;
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        extent.flush();
    }

    @org.testng.annotations.AfterMethod(alwaysRun = true)
    public void afterEachTest(ITestResult result) {
        captureScreenshotOnFailure(result);
    }
}