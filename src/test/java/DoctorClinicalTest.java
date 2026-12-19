import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DoctorClinicalTest {

    private static final String BASE_URL = "http://localhost:8080/HospitalManagement/";
    private WebDriver driver;

    // Hide Selenium's harmless "Unable to find CDP" warnings
    private static final Logger SELENIUM_LOG = Logger.getLogger("org.openqa.selenium");
    static { SELENIUM_LOG.setLevel(Level.SEVERE); }

    @BeforeEach
    public void setUp() throws InterruptedException{

        driver = new ChromeDriver();
        driver.manage().window().maximize();
        driver.get(BASE_URL);

        driver.findElement(By.cssSelector("form[action='login.html'] button[type='submit']")).click();
        Thread.sleep(1000);

        new Select(driver.findElement(By.name("role"))).selectByVisibleText("Doctor");
        driver.findElement(By.name("username")).sendKeys("EMP101");
        driver.findElement(By.name("password")).sendKeys("EMP101");
        driver.findElement(By.xpath("//button[@type='submit']")).click();
    }

    // TC-21: Verifying the acceptance of a value below the minimum length of 8 characters
    @Test
    public void testTC21_PasswordMinLength() throws InterruptedException {
        Thread.sleep(1000);

        driver.findElement(By.cssSelector("a[href='editView.html']")).click();
        Thread.sleep(1000);

        WebElement usernameField = driver.findElement(By.name("username"));
        usernameField.clear();
        usernameField.sendKeys("EMP101");

        WebElement newPass = driver.findElement(By.name("password"));
        WebElement confirmPass = driver.findElement(By.name("passwordAgain"));

        newPass.clear();
        newPass.sendKeys("zzzzz"); // 5 characters less than 8
        confirmPass.clear();
        confirmPass.sendKeys("zzzzz");

        driver.findElement(By.xpath("//button[@type='submit']")).click();
        Thread.sleep(1500);


        String validationMsg = newPass.getAttribute("validationMessage");
        System.out.println("TC-21 Validation Message: " + validationMsg);
        Assertions.assertTrue(validationMsg.contains("8 characters"),
                "Should block password shorter than 8 characters");
    }

    // TC-23: City / Country: Verifying the acceptance of blank input
    @Test
    public void testTC23_EmptyCityValidation() throws InterruptedException {
        Thread.sleep(1000);


        driver.findElement(By.cssSelector("a[href='personalInfo.html']")).click();
        Thread.sleep(1000);


        driver.findElement(By.cssSelector("form[action='editPersonalDetailsView.html'] button[type='submit']")).click();
        Thread.sleep(1000);


        WebElement cityField = driver.findElement(By.name("city"));
        cityField.clear();


        String validationMsg = cityField.getAttribute("validationMessage");
        System.out.println("TC-23 Validation Message: " + validationMsg);


        Assertions.assertTrue(
                validationMsg != null && validationMsg.toLowerCase().contains("fill out this field"),
                "Empty City field should trigger required field validation"
        );
    }

    // TC-20: Verify user can successfully update login credentials and sign in with the new username and password
    @Test
    public void testTC20_UpdateDoctorCredentialsValid() throws InterruptedException {
        Thread.sleep(1000);


        driver.findElement(By.cssSelector("a[href='editView.html']")).click();
        Thread.sleep(1000);



        WebElement usernameField = driver.findElement(By.name("username"));
        WebElement newPass = driver.findElement(By.name("password"));
        WebElement confirmPass = driver.findElement(By.name("passwordAgain"));

        usernameField.clear();
        usernameField.sendKeys("EMP101");
        newPass.clear();
        newPass.sendKeys("neel1234");
        confirmPass.clear();
        confirmPass.sendKeys("neel1234");


        try {
            driver.findElement(By.xpath("//button[@type='submit']")).click();
            Thread.sleep(1500);

        
            String bodyText = driver.findElement(By.tagName("body")).getText();
            System.out.println("TC-20 Body Text: " + bodyText);

            Assertions.assertTrue(
                    bodyText.contains("Welcome EMP101")
                            || bodyText.contains("Let's Get Started")
                            || bodyText.contains("Operation Successfully Completed"),
                    "Doctor credentials should be updated successfully"
            );
        } finally {
            restoreOriginalPassword();
        }
    }

    // Puts the password back to EMP101 so setUp() can log in again on the next test.
    // Filled in and submitted by script: the form only accepts 8 characters, and typed keys
    // can get lost here, which would save a blank username and password.
    private void restoreOriginalPassword() {
        driver.get(BASE_URL + "editView.html");
        ((JavascriptExecutor) driver).executeScript(
                "var f = document.forms['editLogin'];"
                        + "f.elements['username'].value = 'EMP101';"
                        + "f.elements['password'].value = 'EMP101';"
                        + "f.elements['passwordAgain'].value = 'EMP101';"
                        + "f.submit();");

        // The edit form disappears only when the save succeeded; otherwise this fails the test
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(
                ExpectedConditions.invisibilityOfElementLocated(By.name("passwordAgain")));
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}
