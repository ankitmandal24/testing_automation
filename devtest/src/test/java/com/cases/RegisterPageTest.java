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
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentHtmlReporter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;

public class RegisterPageTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private ExtentReports extentReports;
    private ExtentTest test;
    private RegisterPage registerPage;
    private static final String BASE_URL = "http://127.0.0.1:8000/register";

    // Page Object Model with PageFactory
    public static class RegisterPage {
        private WebDriver driver;
        private WebDriverWait wait;

        // We assume typical form fields for registration - adapt names/locators if needed:
        @FindBy(name = "username")
        WebElement usernameInput;

        @FindBy(name = "password1")
        WebElement password1Input;

        @FindBy(name = "password2")
        WebElement password2Input;

        @FindBy(name = "email")
        WebElement emailInput;

        @FindBy(css = "input[type='submit']")
        WebElement submitBtn;

        // Error messages container examples: Assuming there are p with color red under input groups
        @FindBy(css = ".form__field p[style*='color: red']")
        java.util.List<WebElement> errorMessages;

        public RegisterPage(WebDriver driver, WebDriverWait wait) {
            this.driver = driver;
            this.wait = wait;
            PageFactory.initElements(driver, this);
        }

        public void open() {
            driver.get(BASE_URL);
        }

        public void fillUsername(String username) throws Exception {
            wait.until(ExpectedConditions.visibilityOf(usernameInput));
            usernameInput.clear();
            if(username!=null) {
                usernameInput.sendKeys(username);
            }
        }

        public void fillPassword1(String password) throws Exception {
            wait.until(ExpectedConditions.visibilityOf(password1Input));
            password1Input.clear();
            if(password!=null) {
                password1Input.sendKeys(password);
            }
        }

        public void fillPassword2(String password) throws Exception {
            wait.until(ExpectedConditions.visibilityOf(password2Input));
            password2Input.clear();
            if(password!=null) {
                password2Input.sendKeys(password);
            }
        }

        public void fillEmail(String email) throws Exception {
            wait.until(ExpectedConditions.visibilityOf(emailInput));
            emailInput.clear();
            if(email!=null) {
                emailInput.sendKeys(email);
            }
        }

        public void submit() throws Exception {
            wait.until(ExpectedConditions.elementToBeClickable(submitBtn));
            submitBtn.click();
        }

        public boolean hasErrors() {
            wait.until(ExpectedConditions.visibilityOf(submitBtn)); // Wait page stability
            return errorMessages.size() > 0;
        }
    }

    @BeforeClass
    public void setUp() throws Exception {
        System.setProperty("webdriver.chrome.driver", "C:\\WebDriver\\bin\\chromedriver.exe");
        driver = new ChromeDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        registerPage = new RegisterPage(driver, wait);

        ExtentHtmlReporter htmlReporter = new ExtentHtmlReporter("RegisterTestReport.html");
        extentReports = new ExtentReports();
        extentReports.attachReporter(htmlReporter);

        driver.manage().window().maximize();
    }

    @Test(priority = 1)
    public void testInvalidValues() throws Throwable {
        test = extentReports.createTest("Test Invalid Values", "Input invalid values to all fields")
                .assignCategory("negative");
        try {
            registerPage.open();
            test.log(Status.INFO, "Navigated to Register page");

            // Fill invalid data: invalid email, short username, mismatched passwords
            registerPage.fillUsername("ab"); // too short, example invalid
            test.log(Status.INFO, "Entered invalid username: 'ab'");

            registerPage.fillPassword1("123");
            test.log(Status.INFO, "Entered invalid password1: '123'");

            registerPage.fillPassword2("321");
            test.log(Status.INFO, "Entered mismatched password2: '321'");

            registerPage.fillEmail("invalid-email");
            test.log(Status.INFO, "Entered invalid email: 'invalid-email'");

            registerPage.submit();
            test.log(Status.INFO, "Clicked submit button");

            Assert.assertTrue(registerPage.hasErrors(), "Expected error messages for invalid inputs");
            test.log(Status.PASS, "Errors displayed as expected on invalid inputs");

        } catch (Throwable e) {
            attachScreenshot();
            test.log(Status.FAIL, "Test failed: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 2)
    public void testEmptyMandatoryFields() throws Throwable {
        test = extentReports.createTest("Test Empty Mandatory Fields", "Submit with empty mandatory fields")
                .assignCategory("negative");
        try {
            registerPage.open();
            test.log(Status.INFO, "Navigated to Register page");

            // Clear all inputs or do not fill any
            registerPage.fillUsername(null);
            test.log(Status.INFO, "Left username empty");

            registerPage.fillPassword1(null);
            test.log(Status.INFO, "Left password1 empty");

            registerPage.fillPassword2(null);
            test.log(Status.INFO, "Left password2 empty");

            registerPage.fillEmail(null);
            test.log(Status.INFO, "Left email empty");

            registerPage.submit();
            test.log(Status.INFO, "Clicked submit button");

            Assert.assertTrue(registerPage.hasErrors(), "Expected error messages for empty mandatory fields");
            test.log(Status.PASS, "Errors displayed as expected on empty mandatory fields");

        } catch (Throwable e) {
            attachScreenshot();
            test.log(Status.FAIL, "Test failed: " + e.getMessage());
            throw e;
        }
    }

    @Test(priority = 3)
    public void testValidValues() throws Throwable {
        test = extentReports.createTest("Test Valid Values", "Submit valid values to all mandatory fields")
                .assignCategory("positive");
        try {
            registerPage.open();
            test.log(Status.INFO, "Navigated to Register page");

            registerPage.fillUsername("validuser123");
            test.log(Status.INFO, "Entered valid username: 'validuser123'");

            registerPage.fillPassword1("StrongPass!123");
            test.log(Status.INFO, "Entered valid password1");

            registerPage.fillPassword2("StrongPass!123");
            test.log(Status.INFO, "Entered valid matching password2");

            registerPage.fillEmail("validuser123@example.com");
            test.log(Status.INFO, "Entered valid email: 'validuser123@example.com'");

            registerPage.submit();
            test.log(Status.INFO, "Clicked submit button");

            // Wait briefly to check page does not show errors
            Thread.sleep(2000); // a small wait; can be improved with expected url or element presence check
            boolean errorsPresent = registerPage.hasErrors();

            Assert.assertFalse(errorsPresent, "No error messages expected with valid inputs");
            test.log(Status.PASS, "No errors displayed for valid inputs");

        } catch (Throwable e) {
            attachScreenshot();
            test.log(Status.FAIL, "Test failed: " + e.getMessage());
            throw e;
        }
    }

    private void attachScreenshot() throws IOException {
        try {
            TakesScreenshot ts = (TakesScreenshot) driver;
            byte[] src = ts.getScreenshotAs(OutputType.BYTES);
            String base64Screenshot = "data:image/png;base64," + Base64.getEncoder().encodeToString(src);
            test.fail("Screenshot of failure",
                    MediaEntityBuilder.createScreenCaptureFromBase64String(base64Screenshot).build());
        } catch (Exception e) {
            test.warning("Failed to capture screenshot: " + e.getMessage());
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() throws Exception {
        if (driver != null) {
            driver.quit();
        }
        if (extentReports != null) {
            extentReports.flush();
        }
    }
}