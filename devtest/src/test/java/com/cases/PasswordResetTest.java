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

import com.aventstack.extentreports.AnalysisStrategy;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentHtmlReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;

public class PasswordResetTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private ExtentHtmlReporter htmlReporter;
    private ExtentReports extent;
    private ExtentTest test;

    private final String baseUrl = "http://127.0.0.1:8000/reset_password";

    // POM for Password Reset Page
    public static class PasswordResetPage {
        private WebDriver driver;
        private WebDriverWait wait;

        @FindBy(css = "input[type='email']")
        private WebElement emailInput;

        @FindBy(css = "input.btn[type='submit']")
        private WebElement submitButton;

        @FindBy(css = "h3")
        private WebElement header;

        public PasswordResetPage(WebDriver driver, WebDriverWait wait) {
            this.driver = driver;
            this.wait = wait;
            PageFactory.initElements(driver, this);
        }

        public void enterEmail(String email) throws Exception {
            wait.until(ExpectedConditions.visibilityOf(emailInput));
            emailInput.clear();
            if(email != null) {
                emailInput.sendKeys(email);
            }
        }

        public void clickSubmit() throws Exception {
            wait.until(ExpectedConditions.elementToBeClickable(submitButton));
            submitButton.click();
        }

        public String getHeaderText() throws Exception {
            wait.until(ExpectedConditions.visibilityOf(header));
            return header.getText().trim();
        }

        public boolean isEmailInputDisplayed() {
            return emailInput.isDisplayed();
        }
    }

    @BeforeClass
    public void setUp() throws Exception {
        System.setProperty("webdriver.chrome.driver", "C:\\WebDriver\\bin\\chromedriver.exe");
        driver = new ChromeDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.manage().window().maximize();

        htmlReporter = new ExtentHtmlReporter("PasswordResetTestReport.html");
        htmlReporter.config().setTheme(Theme.STANDARD);
        htmlReporter.config().setDocumentTitle("Password Reset Test Report");
        extent = new ExtentReports();
        extent.attachReporter(htmlReporter);
        extent.setAnalysisStrategy(AnalysisStrategy.TEST);
    }

    @Test(priority = 1, groups = {"positive"})
    public void validEmailTest() throws Exception {
        test = extent.createTest("Valid Email Password Reset", "Verify password reset form submission with valid email");
        driver.get(baseUrl);
        test.log(Status.INFO, "Navigated to Password Reset page");

        PasswordResetPage prp = new PasswordResetPage(driver, wait);
        Assert.assertTrue(prp.isEmailInputDisplayed(), "Email input field is not displayed");
        test.log(Status.PASS, "Email input field is displayed");

        String validEmail = "user@example.com";
        prp.enterEmail(validEmail);
        test.log(Status.INFO, "Entered valid email: " + validEmail);

        prp.clickSubmit();
        test.log(Status.INFO, "Clicked Submit button");

        String expectedHeader = "Password reset sent";
        String actualHeader = prp.getHeaderText();

        Assert.assertEquals(actualHeader, expectedHeader, "Header after submitting valid email does not match");
        test.log(Status.PASS, "Password reset sent message is displayed as expected");
    }

    @Test(priority = 2, groups = {"negative"})
    public void invalidEmailTest() throws Exception {
        test = extent.createTest("Invalid Email Password Reset", "Verify form submission with invalid email format");
        driver.get(baseUrl);
        test.log(Status.INFO, "Navigated to Password Reset page");

        PasswordResetPage prp = new PasswordResetPage(driver, wait);
        Assert.assertTrue(prp.isEmailInputDisplayed(), "Email input field is not displayed");
        test.log(Status.PASS, "Email input field is displayed");

        String invalidEmail = "invalidemail@@@.com";
        prp.enterEmail(invalidEmail);
        test.log(Status.INFO, "Entered invalid email: " + invalidEmail);

        prp.clickSubmit();
        test.log(Status.INFO, "Clicked Submit button");

        // Wait for some response text or remain on page with error
        // This depends on app - if no client side validation, it might accept and show same message
        // We'll assume form is still on reset page with header "Password Reset"
        String expectedHeader = "Password Reset";
        String actualHeader = prp.getHeaderText();

        Assert.assertEquals(actualHeader, expectedHeader, "Header should remain on Password Reset page for invalid email");
        test.log(Status.PASS, "Page did not proceed with invalid email input as expected");
    }

    @Test(priority = 3, groups = {"negative"})
    public void emptyEmailTest() throws Exception {
        test = extent.createTest("Empty Email Password Reset", "Verify form submission with empty email input");
        driver.get(baseUrl);
        test.log(Status.INFO, "Navigated to Password Reset page");

        PasswordResetPage prp = new PasswordResetPage(driver, wait);
        Assert.assertTrue(prp.isEmailInputDisplayed(), "Email input field is not displayed");
        test.log(Status.PASS, "Email input field is displayed");

        prp.enterEmail(null);
        test.log(Status.INFO, "Left email input empty");

        prp.clickSubmit();
        test.log(Status.INFO, "Clicked Submit button");

        // Same assumption as invalid email test regarding behavior
        String expectedHeader = "Password Reset";
        String actualHeader = prp.getHeaderText();

        Assert.assertEquals(actualHeader, expectedHeader, "Header should remain on Password Reset page if email empty");
        test.log(Status.PASS, "Form submission prevented or no success message shown for empty email");
    }

    // Attach screenshot on failure
    @AfterClass
    public void tearDown() throws IOException {
        extent.flush();
        if (driver != null) {
            driver.quit();
        }
    }

    @org.testng.annotations.AfterMethod
    public void afterMethod(ITestResult result) throws IOException {
        if (result.getStatus() == ITestResult.FAILURE) {
            String base64Screenshot = getBase64Screenshot();
            test.fail(result.getThrowable());
            test.addScreenCaptureFromBase64String(base64Screenshot, "Failed Screenshot");
        }
    }

    private String getBase64Screenshot() throws IOException {
        try {
            TakesScreenshot ts = (TakesScreenshot) driver;
            byte[] src = ts.getScreenshotAs(OutputType.BYTES);
            return Base64.getEncoder().encodeToString(src);
        } catch (Exception e) {
            test.warning("Failed to capture screenshot: " + e.getMessage());
            return "";
        }
    }
}