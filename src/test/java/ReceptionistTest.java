import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.nio.file.*;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Module T3: Receptionist Patient Registration & OPD Dispatch (Tan Xuan Jie, 303956)
 * AUTO-07 / TC-30  Add Patient with complete valid data             (FEAT-06)
 * AUTO-08 / TC-31  Add Patient with blank First Name and Mobile No  (FEAT-06)
 * AUTO-09 / TC-40  Search Patient by valid Patient ID P106          (FEAT-08)
 */
public class ReceptionistTest {

    private static final String BASE_URL = "http://localhost:8080/HospitalManagement/";
    private static final String SEARCH_PATIENT_ID = "P106";   // must exist in the database
    private static final String SEARCH_ERROR = "Unable to fetch unique patient data";

    private WebDriver driver;
    private WebDriverWait wait;

    // Runs BEFORE every test: open Chrome and log in as Receptionist (EMP105)
    @BeforeEach
    public void setUp() {
        driver = new ChromeDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get(BASE_URL + "login.html");

        new Select(driver.findElement(By.name("role"))).selectByVisibleText("Receptionist");
        driver.findElement(By.name("username")).sendKeys("EMP105");
        driver.findElement(By.name("password")).sendKeys("EMP105");
        driver.findElement(By.xpath("//button[@type='submit']")).click();
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("a[href='addPatientView.html']")));
    }

    // AUTO-07 / TC-30: Receptionist registers a new patient with complete valid data
    @Test
    public void testTC30_AddPatientValid() throws Exception {
        String email = "tan@gmail.com";
        String mobile = "0127587936";
        String adhar = "123456789012";

        // The system allows each email and Adhar No only once. If this patient was
        // already added by an earlier run, use new unique values so the test can run again.
        searchPatient("aadharNo", adhar);
        if (!bodyText().contains(SEARCH_ERROR)) {
            String unique = String.valueOf(System.currentTimeMillis());   // 13 digits
            email = "tan" + unique + "@gmail.com";
            mobile = "01" + unique.substring(5);
            adhar = unique.substring(1);
        }

        openAddPatient();
        fillPatientForm("Tan", email, mobile, adhar);
        submitPatientForm();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.name("adharNo")));

        String result = bodyText();
        screenshot("AUTO-LOG-07.png");
        Assertions.assertTrue(result.contains("Operation Successfully Completed"),
                "Patient should be added and a confirmation message displayed");

        // The confirmation page does not show the new ID, so look the patient up to check it
        searchPatient("aadharNo", adhar);
        String details = mainText();
        System.out.println("TC-30 Saved Patient: " + details);
        Matcher patientId = Pattern.compile("\\bP\\d+\\b").matcher(details);
        Assertions.assertTrue(patientId.find(), "A unique Patient ID should be auto-generated");
        Assertions.assertTrue(details.contains("Kit"), "The saved patient should be Tan Kit Fah");
        System.out.println("TC-30 Generated Patient ID: " + patientId.group());
    }

    // AUTO-08 / TC-31: Blank First Name and Mobile No must be blocked
    @Test
    public void testTC31_BlankFirstNameAndMobile() throws Exception {
        openAddPatient();
        String addPageUrl = driver.getCurrentUrl();
        fillPatientForm("", "tan.blank@gmail.com", "", "123456789013");
        submitPatientForm();

        String firstNameMsg = driver.findElement(By.name("firstName")).getDomProperty("validationMessage");
        String mobileMsg = driver.findElement(By.name("mobileNo")).getDomProperty("validationMessage");
        System.out.println("TC-31 First Name Validation Message: " + firstNameMsg);
        System.out.println("TC-31 Mobile No Validation Message: " + mobileMsg);
        screenshot("AUTO-LOG-08.png");

        Assertions.assertEquals("Please fill out this field.", firstNameMsg,
                "Blank First Name should be blocked");
        Assertions.assertEquals("Please fill out this field.", mobileMsg,
                "Blank Mobile No should be blocked");
        Assertions.assertEquals(addPageUrl, driver.getCurrentUrl(),
                "Submission should be halted (still on the Add Patient page)");
    }

    // AUTO-09 / TC-40: Search patient by valid Patient ID
    @Test
    public void testTC40_SearchPatientById() throws Exception {
        searchPatient("id", SEARCH_PATIENT_ID);

        String details = mainText();
        System.out.println("TC-40 Search Result: " + details);
        screenshot("AUTO-LOG-09.png");

        Assertions.assertFalse(details.contains(SEARCH_ERROR),
                "Patient " + SEARCH_PATIENT_ID + " was not found. Check that it exists in the database");
        Assertions.assertTrue(details.contains(SEARCH_PATIENT_ID),
                "Patient information of " + SEARCH_PATIENT_ID + " should be displayed");
    }

    private void openAddPatient() {
        driver.get(BASE_URL + "addPatientView.html");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("firstName")));
    }

    // Fills in every Add Patient field; pass "" to leave a field blank
    private void fillPatientForm(String firstName, String email, String mobile, String adhar) {
        type("firstName", firstName);
        type("middleName", "Kit");
        type("lastName", "Fah");
        // Set by script because the typing order (dd/mm or mm/dd) depends on the computer's language
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = '1996-08-15';", driver.findElement(By.name("birthdate")));
        select("gender", "Male");
        type("email", email);
        type("mobileNo", mobile);
        type("adharNo", adhar);
        type("country", "Malaysia");
        type("state", "Kedah");
        type("city", "Changlun");
        type("residentialAddress", "55, Jalan City, Taman Changlun");
        type("permanentAddress", "55, Jalan City, Taman Changlun");
        select("bloodGroup", "A+");
        type("chronicDiseases", "diabetes");
        type("medicineAllergy", "None");
        new Select(driver.findElement(By.name("doctorId"))).selectByIndex(0);   // first doctor in the list
    }

    private void type(String fieldName, String text) {
        WebElement field = driver.findElement(By.name(fieldName));
        field.clear();
        field.sendKeys(text);
    }

    private void select(String fieldName, String visibleText) {
        new Select(driver.findElement(By.name(fieldName))).selectByVisibleText(visibleText);
    }

    private void submitPatientForm() {
        driver.findElement(By.cssSelector("form[action='addPatient.html'] button[type='submit']")).click();
    }

    // The Search Patient page has a separate form and button for each search type
    private void searchPatient(String fieldName, String value) {
        driver.get(BASE_URL + "searchPatientView.html");
        WebElement field = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name(fieldName)));
        field.sendKeys(value);
        field.findElement(By.xpath("./ancestor::form//button[@type='submit']")).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("searchPatientView.html")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".main")));
    }

    private String bodyText() {
        return driver.findElement(By.tagName("body")).getText();
    }

    // Text of the page content only, without the side menu
    private String mainText() {
        return driver.findElement(By.cssSelector(".main")).getText();
    }

    // Saves a picture of the screen into the screenshots folder
    private void screenshot(String fileName) throws Exception {
        Path src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
        Files.createDirectories(Paths.get("screenshots"));
        Files.copy(src, Paths.get("screenshots", fileName), StandardCopyOption.REPLACE_EXISTING);
    }

    // Runs AFTER every test: close Chrome
    @AfterEach
    public void tearDown() {
        if (driver != null) driver.quit();
    }
}
