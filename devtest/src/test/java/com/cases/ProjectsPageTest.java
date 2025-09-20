import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.Assert;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentHtmlReporter;
import com.aventstack.extentreports.ExtentTest;
import java.time.Duration;
import java.util.List;

public class ProjectsPageTest {
    private WebDriver driver;
    private WebDriverWait wait;
    private ExtentReports extent;
    private ExtentTest test;

    // PageFactory element for project titles with common locator
    @FindBy(css = "div.card.project h3.project__title")
    private List<WebElement> projectTitles;

    // Constructor initializes web elements
    public ProjectsPageTest() {
        PageFactory.initElements(driver, this); // driver assigned later in BeforeClass, will reinit there
    }

    @BeforeClass
    public void setUp() throws Exception {
        try {
            // Set ChromeDriver path
            System.setProperty("webdriver.chrome.driver", "C:\\WebDriver\\bin\\chromedriver.exe");
            driver = new ChromeDriver();
            PageFactory.initElements(driver, this); // reinitialize elements with real driver
            wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            driver.manage().window().maximize();

            // Initialize ExtentReports
            ExtentHtmlReporter htmlReporter = new ExtentHtmlReporter("extentReport.html");
            extent = new ExtentReports();
            extent.attachReporter(htmlReporter);
        } catch (Exception e) {
            throw new Exception("Setup failed: " + e.getMessage());
        }
    }

    @Test(description = "Fetch first three project names and write them in extent report", groups = {"positive"})
    public void fetchFirstThreeProjectNames() throws Exception {
        test = extent.createTest("Fetch First Three Project Titles Test");
        try {
            // Navigate to projects page
            driver.get("http://127.0.0.1:8000/projects");
            test.info("Navigated to http://127.0.0.1:8000/projects");

            // Wait until project cards are visible
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div.card.project")));
            test.info("Project cards are visible");

            // Refresh projectTitles list as DOM loaded
            projectTitles = driver.findElements(By.cssSelector("div.card.project h3.project__title"));

            // Check that at least 3 projects exist
            Assert.assertTrue(projectTitles.size() >= 3, "Less than 3 projects found on page");
            test.pass("At least 3 project titles found");

            // Log first three project titles to extent report
            for (int i = 0; i < 3; i++) {
                String projectName = projectTitles.get(i).getText().trim();
                test.info("Project " + (i + 1) + " title: " + projectName);
            }

        } catch (AssertionError ae) {
            test.fail("Assertion failed: " + ae.getMessage());
            throw ae;
        } catch (Exception e) {
            test.fail("Exception occurred: " + e.getMessage());
            throw e;
        }
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        if (extent != null) {
            extent.flush();
        }
    }
}