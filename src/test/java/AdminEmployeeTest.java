
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.Select;
import java.nio.file.*;

/**
 * Module T4: Admin Employee Management & Search (Desmond Yak Teik Jun, 304294)
 * AUTO-10 / TC-43  Add Employee with complete valid data        (FEAT-09)
 * AUTO-11 / TC-46  Search Employee by valid Employee ID EMP101   (FEAT-10)
 * AUTO-12 / TC-53  Search Employee by 7-digit Mobile No          (FEAT-10)
 *
 * Fields are found by their placeholder text and labels as shown on the pages.
 */
public class AdminEmployeeTest {

    // Eclipse runs the app at /HospitalManagement/ (check the address bar in Chrome)
    private static final String BASE_URL = "http://localhost:8080/HospitalManagement/";
    private WebDriver driver;

    // Runs BEFORE every test: open Chrome and log in as Admin (EMP104)
    @BeforeEach
    public void setUp() throws InterruptedException {
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        driver.get(BASE_URL + "login.html");
        Thread.sleep(1000);

        new Select(driver.findElement(By.xpath("(//select)[1]"))).selectByVisibleText("Administrator");
        WebElement password = driver.findElement(By.xpath("//input[@type='password']"));
        password.findElement(By.xpath("preceding::input[1]")).sendKeys("EMP104");   // Username
        password.sendKeys("EMP104");                                                 // Password
        submitFormOf(password);
        Thread.sleep(1500);
    }

    // AUTO-10 / TC-43: Admin registers a new Doctor with complete valid data
    @Test
    public void testTC43_AddEmployeeValid() throws Exception {
        openMenu("Add");
        driver.findElement(byPlaceholder("First Name")).sendKeys("Tan");
        driver.findElement(byPlaceholder("Middle Name")).sendKeys("Xiao");
        driver.findElement(byPlaceholder("Last Name")).sendKeys("Ming");
        driver.findElement(By.xpath("//input[@type='date']")).sendKeys("03021998");   // dd/mm/yyyy
        new Select(fieldAfterLabel("Gender", "select")).selectByVisibleText("Male");
        driver.findElement(byPlaceholder("Enter Email")).sendKeys("xiaoming@gmail.com");
        driver.findElement(byPlaceholder("Enter Mobile No")).sendKeys("0111234567");
        driver.findElement(byPlaceholder("Enter Adhar No")).sendKeys("985023329833");
        driver.findElement(byPlaceholder("Enter Country")).sendKeys("Malaysia");
        driver.findElement(byPlaceholder("Enter State")).sendKeys("Kedah");
        driver.findElement(byPlaceholder("Enter City")).sendKeys("Kulim");
        fieldAfterLabel("Residential Address", "textarea").sendKeys("123, Jalan Sini Sana");
        fieldAfterLabel("Permanent Address", "textarea").sendKeys("23, Kampung Baru");
        new Select(fieldAfterLabel("Role", "select")).selectByVisibleText("Doctor");
        driver.findElement(byPlaceholder("Enter Qualification")).sendKeys("MBBS");
        WebElement specialization = driver.findElement(byPlaceholder("Enter Specialization"));
        specialization.sendKeys("Cardiologist");
        submitFormOf(specialization);
        Thread.sleep(1500);

        String bodyText = driver.findElement(By.tagName("body")).getText();
        System.out.println("TC-43 Body Text: " + bodyText);
        screenshot("AUTO-LOG-10.png");

        Assertions.assertTrue(bodyText.contains("Successfully"),
                "Employee should be added and a confirmation message displayed");
    }

    // AUTO-11 / TC-46: Search employee by valid Employee ID EMP101
    @Test
    public void testTC46_SearchEmployee() throws Exception {
        openMenu("Search");
        WebElement employeeId = driver.findElement(byPlaceholder("EMPxxx"));
        employeeId.sendKeys("EMP101");
        submitFormOf(employeeId);
        Thread.sleep(1500);

        String bodyText = driver.findElement(By.tagName("body")).getText();
        System.out.println("TC-46 Body Text: " + bodyText);
        screenshot("AUTO-LOG-11.png");

        Assertions.assertTrue(bodyText.contains("EMP101"),
                "Full profile details of EMP101 should be displayed");
    }

    // AUTO-12 / TC-53: Search Employee by a 7-digit Mobile No must be blocked
    @Test
    public void testTC53_MobileTooShort() throws Exception {
        openMenu("Search");
        String searchPageUrl = driver.getCurrentUrl();
        WebElement mobile = driver.findElement(byPlaceholder("10 digit"));
        mobile.sendKeys("0118734");   // 7 digits
        submitFormOf(mobile);
        Thread.sleep(1000);

        String validationMsg = mobile.getDomProperty("validationMessage");
        System.out.println("TC-53 Validation Message: " + validationMsg);
        screenshot("AUTO-LOG-12.png");

        Assertions.assertTrue(validationMsg.startsWith("Please lengthen this text to 10 characters or more"),
                "7-digit mobile number should be blocked with the length message");
        Assertions.assertEquals(searchPageUrl, driver.getCurrentUrl(),
                "Search should be halted (still on the Search Employee page)");
    }

    // Opens the Admin menu link whose text contains the word (e.g. "Add Employee", "Search Employee")
    private void openMenu(String word) throws InterruptedException {
        driver.findElement(By.xpath("//a[contains(normalize-space(.),'" + word + "') and contains(.,'Employee')]")).click();
        Thread.sleep(1000);
    }

    // Finds an input by its grey placeholder text (e.g. "Enter Email")
    private By byPlaceholder(String text) {
        return By.cssSelector("[placeholder='" + text + "']");
    }

    // Finds the first <select>/<textarea> that comes after a label such as "Gender"
    private WebElement fieldAfterLabel(String label, String tag) {
        return driver.findElement(By.xpath("//*[normalize-space(text())='" + label + "']/following::" + tag + "[1]"));
    }

    // Clicks the Submit/Search button of the SAME form as this field
    // (the Search Employee page has a separate form and button for each search type)
    private void submitFormOf(WebElement field) {
        field.findElement(By.xpath("./ancestor::form//*[@type='submit']")).click();
    }

    // Saves a picture of the screen into the screenshots folder
    private void screenshot(String fileName) throws Exception {
        Path src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
        Files.createDirectories(Path.of("screenshots"));
        Files.copy(src, Path.of("screenshots", fileName), StandardCopyOption.REPLACE_EXISTING);
    }

    // Runs AFTER every test: close Chrome
    @AfterEach
    public void tearDown() {
        if (driver != null) driver.quit();
    }
}
    public void tearDown() {
        if (driver != null) driver.quit();
    }
}
