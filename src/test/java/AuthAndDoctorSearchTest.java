import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.URI;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Hospital Management System: Selenium 4 and JUnit Jupiter automation.
 *
 * Requirements: Java 17+, Google Chrome, and these test dependencies:
 *   org.seleniumhq.selenium:selenium-java:4.55.0
 *   org.junit.jupiter:junit-jupiter:5.10.2
 * Put this single file in the test project's src/test/java directory and run
 * it as a JUnit test in the IDE (or with a JUnit Jupiter-enabled test runner).
 * Selenium Manager resolves ChromeDriver unless webdriver.chrome.driver is set.
 *
 * Defaults are the repository's documented demo credentials:
 *   Receptionist: EMP105 / neha1234
 *   Doctor:       EMP101 / neel1234
 * These deliberately use the working demo password for the valid-login test;
 * the earlier manual-case password 920385967123 is rejected by this demo.
 * The defaults assume the original demo account has been restored. If a manual
 * credential test renamed it to EMP105_new, set hms.receptionist.username and
 * hms.receptionist.password to its CURRENT credentials before running TC-01/02.
 *
 * Optional Java system properties:
 *   -Dhms.baseUrl=http://localhost:8081/HospitalManagement/
 *   -Dhms.receptionist.username=EMP105
 *   -Dhms.receptionist.password=neha1234
 *   -Dhms.doctor.username=EMP101
 *   -Dhms.doctor.password=neel1234
 *   -Dhms.headless=true
 *   -Dhms.debug=true
 *   -Dhms.chromeBinary=C:/Program Files/Google/Chrome/Application/chrome.exe
 *
 * TC-14 uses existing original demo patient P101. The user corrected the earlier
 * P106 input as a test-data typo. This script never inserts patient fixtures.
 * Every test gets a fresh browser and can run independently. No credentials,
 * patient records, application code, screenshots or reports are modified.
 * Step logs and actual JUnit PASS/FAIL results print to the console by default.
 * Run the whole class and screenshot the final AUTOMATION SUMMARY block.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
public class AuthAndDoctorSearchTest {

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Map<String, String> RESULTS = new ConcurrentSkipListMap<>();

    @RegisterExtension
    static final TestWatcher RESULT_LOGGER = new TestWatcher() {
        @Override
        public void testSuccessful(ExtensionContext context) {
            result(context, "PASS", "All assertions passed.");
        }

        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            result(context, "FAIL", cause.getMessage() == null
                    ? cause.getClass().getSimpleName() : cause.getMessage().split("\\R", 2)[0]);
        }

        @Override
        public void testAborted(ExtensionContext context, Throwable cause) {
            result(context, "ABORTED", String.valueOf(cause.getMessage()));
        }

        private void result(ExtensionContext context, String status, String detail) {
            String id = caseId(context.getRequiredTestMethod().getName());
            RESULTS.put(id, status);
            console(id, status + " - " + detail);
        }
    };

    @BeforeAll
    public static void startSuiteLog() {
        RESULTS.clear();
        System.out.println("\n========== HOSPITAL MANAGEMENT AUTOMATION ==========");
        console("SUITE", "Website: " + BASE_URL);
        console("SUITE", "Doctor search patient ID: " + PATIENT_ID);
    }

    @AfterAll
    public static void printSuiteSummary() {
        long passed = RESULTS.values().stream().filter("PASS"::equals).count();
        long failed = RESULTS.values().stream().filter("FAIL"::equals).count();
        long aborted = RESULTS.values().stream().filter("ABORTED"::equals).count();
        System.out.println("\n================ AUTOMATION SUMMARY ================");
        RESULTS.forEach((id, status) -> System.out.println(id + " : " + status));
        System.out.printf(Locale.ROOT,
                "Total: %d | Passed: %d | Failed: %d | Aborted: %d%n",
                RESULTS.size(), passed, failed, aborted);
        System.out.printf(Locale.ROOT, "Pass rate: %.2f%%%n",
                RESULTS.isEmpty() ? 0.0 : 100.0 * passed / RESULTS.size());
        System.out.println("====================================================\n");
    }

    private static final String BASE_URL = System.getProperty(
            "hms.baseUrl", "http://localhost:8081/HospitalManagement/")
            .replaceAll("/+$", "") + "/";
    private static final String RECEPTIONIST = System.getProperty(
            "hms.receptionist.username", "EMP105");
    private static final String RECEPTIONIST_PASSWORD = System.getProperty(
            "hms.receptionist.password", "neha1234");
    private static final String DOCTOR = System.getProperty(
            "hms.doctor.username", "EMP101");
    private static final String DOCTOR_PASSWORD = System.getProperty(
            "hms.doctor.password", "neel1234");
    private static final String PATIENT_ID = "P101";
    private static final String LOGIN_ERROR =
            "No such account exists. Please insert valid credentials";

    private static final By LOGIN_FORM = By.cssSelector("form[action='dashboard.html']");
    private static final By SIDEBAR = By.cssSelector(".sidenav");
    private static final By ROLE_BADGE = By.cssSelector(".sidenav .badge-warning");
    private static final By LOGOUT = By.cssSelector("form[action='logout.html'] button[type='submit']");
    private static final By SEARCH_ERROR = By.cssSelector(".main .text-danger");
    private static final By PATIENT_DETAILS = By.xpath("//h1[normalize-space(.)='Patient Details']");

    private WebDriver driver;
    private WebDriverWait wait;
    private String currentCase;

    @BeforeEach
    public void setUp(TestInfo testInfo) {
        currentCase = caseId(testInfo.getTestMethod().orElseThrow().getName());
        step("START - " + testInfo.getTestMethod().orElseThrow().getName());
        ChromeOptions options = new ChromeOptions();
        // Wait for external styles/scripts before clicking: the sidebar can
        // move while Bootstrap loads, so DOM-ready alone is insufficient.
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        options.addArguments("--window-size=1440,1000");
        if (Boolean.getBoolean("hms.headless")) {
            options.addArguments("--headless=new");
        }
        String binary = System.getProperty("hms.chromeBinary", "");
        if (!binary.isEmpty()) {
            options.setBinary(binary);
        }
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        step("Fresh Chrome browser started.");
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            try {
                if (Boolean.getBoolean("hms.debug")) {
                    System.out.println("Final URL: " + driver.getCurrentUrl());
                    System.out.println("Final page: " + driver.findElement(By.tagName("body")).getText());
                }
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    public void testTC01_ValidLogin() {
        openSignIn();
        submitLogin("receptionist", RECEPTIONIST, RECEPTIONIST_PASSWORD);

        assertDashboard("RECEPTIONIST", RECEPTIONIST, "EMP105");
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("a[href='addPatientView.html']"))).isDisplayed(),
                "The Receptionist dashboard must expose Add Patient.");
        step("Verified Receptionist dashboard, employee ID and Add Patient navigation.");
    }

    @Test
    public void testTC02_RoleMismatchLogin() {
        // Positive control: prove these same credentials work with the correct
        // role, so an invalid password cannot masquerade as a role-check pass.
        openSignIn();
        submitLogin("receptionist", RECEPTIONIST, RECEPTIONIST_PASSWORD);
        assertDashboard("RECEPTIONIST", RECEPTIONIST, "EMP105");
        step("Positive control verified: these credentials work as Receptionist.");
        // The header's logout form uses GET. End the positive-control session
        // through that same route before attempting the mismatched role.
        driver.get(BASE_URL + "logout.html");
        wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_FORM));
        step("Positive-control session ended; Sign In page displayed.");

        submitLogin("doctor", RECEPTIONIST, RECEPTIONIST_PASSWORD);

        WebElement error = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//form[@action='dashboard.html']//div[normalize-space(.)='"
                        + LOGIN_ERROR + "']")));
        assertEquals(LOGIN_ERROR, normalize(error.getText()));
        assertEquals("Sign In", normalize(driver.findElement(By.cssSelector(".signup-form h2")).getText()));
        assertTrue(driver.findElements(SIDEBAR).isEmpty(),
                "A rejected role mismatch must not render an authenticated sidebar.");
        assertTrue(driver.findElements(LOGOUT).isEmpty(),
                "A rejected role mismatch must stay on the unauthenticated Sign In page.");
        step("Observed error: " + normalize(error.getText()));
        step("Verified mismatched role was rejected; no authenticated dashboard displayed.");
    }

    @Test
    public void testTC14_DoctorSearchPatientByID() {
        openSignIn();
        submitLogin("doctor", DOCTOR, DOCTOR_PASSWORD);
        assertDashboard("DOCTOR", DOCTOR, "EMP101");
        // Opening the search page establishes this case's precondition; the
        // navigation menu itself is not the behaviour under test here.
        driver.get(BASE_URL + "searchPatientView.html");
        wait.until(ExpectedConditions.urlContains("/searchPatientView.html"));

        WebElement form = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("form[action='searchPatientById.html']")));
        WebElement patientId = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("form[action='searchPatientById.html'] input[name='id']")));
        enterText(patientId, PATIENT_ID);
        assertEquals(PATIENT_ID, patientId.getDomProperty("value"));
        step("Submitting Doctor patient search by ID: " + PATIENT_ID);
        // Browser-native requestSubmit preserves HTML5 validation and sends
        // the actual POST, without depending on off-screen pointer targeting.
        ((JavascriptExecutor) driver).executeScript("arguments[0].requestSubmit();", form);
        wait.until(ExpectedConditions.urlContains("/searchPatientById.html"));

        // Wait for the actual details OR actual application error.
        // A missing patient must fail, rather than being accepted as a success.
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(PATIENT_DETAILS),
                ExpectedConditions.visibilityOfElementLocated(SEARCH_ERROR)));
        for (WebElement error : driver.findElements(SEARCH_ERROR)) {
            if (error.isDisplayed() && !normalize(error.getText()).isEmpty()) {
                fail("Expected Patient Details for " + PATIENT_ID + ", but the application returned: "
                        + normalize(error.getText())
                        + " Ensure the configured demo patient exists.");
            }
        }

        assertTrue(driver.findElement(PATIENT_DETAILS).isDisplayed());
        assertEquals(PATIENT_ID, normalize(driver.findElement(patientValue("ID")).getText()),
                "The displayed patient must match the requested patient ID.");
        assertFalse(normalize(driver.findElement(patientValue("Name")).getText()).isEmpty(),
                "The matching patient details must include a name.");
        assertEquals("DOCTOR", normalize(driver.findElement(ROLE_BADGE).getText()),
                "Patient search must execute in the Doctor session.");
        step("Observed Patient Details; verified returned ID " + PATIENT_ID + " and Doctor session.");
    }

    private void openSignIn() {
        driver.get(BASE_URL);
        // login.html accepts POST from the homepage. Direct driver.get() to
        // login.html would issue GET and this application returns HTTP 405.
        WebElement entryForm = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("form[action='login.html']")));
        ((JavascriptExecutor) driver).executeScript("arguments[0].requestSubmit();", entryForm);
        wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_FORM));
        step("Sign In page displayed.");
    }

    private void submitLogin(String role, String username, String password) {
        step("Submitting sign-in: role=" + role + ", username=" + username + ", password=[hidden]");
        WebElement form = wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_FORM));
        new Select(form.findElement(By.name("role"))).selectByValue(role);
        assertEquals(role, new Select(form.findElement(By.name("role")))
                .getFirstSelectedOption().getDomProperty("value"));
        WebElement usernameInput = form.findElement(By.name("username"));
        enterText(usernameInput, username);
        WebElement passwordInput = form.findElement(By.name("password"));
        enterText(passwordInput, password);
        assertEquals(username, usernameInput.getDomProperty("value"), "The intended username must be entered.");
        assertTrue(password.equals(passwordInput.getDomProperty("value")), "The intended password must be entered without truncation.");
        ((JavascriptExecutor) driver).executeScript("arguments[0].requestSubmit();", form);
    }

    private void enterText(WebElement input, String value) {
        input.clear();
        input.click();
        input.sendKeys(value);
        if (!value.equals(input.getDomProperty("value"))) {
            step("Keyboard retry for field '" + input.getDomProperty("name") + "'; exact input preserved.");
            // Some Chrome/driver combinations drop keyboard entry. Retry only
            // the exact requested field value through the browser input API.
            // Actual form validation, POST requests and server assertions remain
            // in effect; no application code, records or results are changed.
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].value = arguments[1];"
                            + "arguments[0].dispatchEvent(new Event('input', {bubbles:true}));"
                            + "arguments[0].dispatchEvent(new Event('change', {bubbles:true}));",
                    input, value);
        }
        wait.until(d -> value.equals(input.getDomProperty("value")));
    }

    private void assertDashboard(String role, String username, String employeeId) {
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(SIDEBAR),
                ExpectedConditions.visibilityOfElementLocated(By.xpath(
                        "//form[@action='dashboard.html']//div[normalize-space(.)='" + LOGIN_ERROR + "']"))));
        assertFalse(driver.findElements(SIDEBAR).isEmpty(),
                "Login was rejected for " + username + ". Check the configured demo username/password; "
                        + "the application returned: " + LOGIN_ERROR);
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector(".main h1"), "Welcome"));
        assertTrue(URI.create(driver.getCurrentUrl()).getPath().endsWith("/dashboard.html"),
                "Successful login must navigate to dashboard.html.");
        assertEquals(role, normalize(driver.findElement(ROLE_BADGE).getText()));
        String sidebar = normalize(driver.findElement(SIDEBAR).getText());
        assertTrue(sidebar.contains("Username: " + username), "Dashboard username must match the signed-in user.");
        assertTrue(sidebar.contains("Id: " + employeeId), "Dashboard employee ID must match the assigned demo account.");
        assertTrue(driver.findElement(LOGOUT).isDisplayed(), "Authenticated navigation must include Log Out.");
        step("Verified dashboard: role=" + role + ", username=" + username + ", employee ID=" + employeeId);
    }

    private void step(String message) {
        console(currentCase, message);
    }

    private static void console(String id, String message) {
        System.out.println("[" + LocalTime.now().format(LOG_TIME) + "] [" + id + "] " + message);
    }

    private static String caseId(String methodName) {
        return methodName.replaceFirst("^testTC(\\d+)_.*$", "TC-$1");
    }

    private static By patientValue(String label) {
        return By.xpath("//table//tr[td[1][normalize-space(.)='" + label + "']]/td[2]");
    }

    private static String normalize(String text) {
        return text.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }
}
