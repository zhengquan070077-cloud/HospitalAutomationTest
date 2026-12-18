import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.Select;

public class DoctorClinicalTest {

    private static final String BASE_URL = "http://localhost:8080/HospitalManagement_war/";
    private WebDriver driver;

    @BeforeEach
    public void setUp() throws InterruptedException{

        driver = new ChromeDriver();
        driver.manage().window().maximize();
        driver.get(BASE_URL);

        driver.findElement(By.cssSelector("form[action='login.html'] button[type='submit']")).click();
        Thread.sleep(1000);

        new Select(driver.findElement(By.name("role"))).selectByVisibleText("Doctor");
        driver.findElement(By.name("username")).sendKeys("EMP110");
        driver.findElement(By.name("password")).sendKeys("zheng031");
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
        usernameField.sendKeys("EMP110");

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

    // TC-20: 医生修改登录密码/账号成功（Valid Credentials Update）
    @Test
    public void testTC20_UpdateDoctorCredentialsValid() throws InterruptedException {
        Thread.sleep(1000);

        // 1. 点击红底侧边栏里的 edit... 链接 (已从你的截图验证: <a href="editView.html">)
        driver.findElement(By.cssSelector("a[href='editView.html']")).click();
        Thread.sleep(1000);

        // 2. 填写合法的 Username 和至少 8 位的新密码
        // (若运行时提示找不到，右键对应输入框 Inspect 看真实 name 属性并替换)
        WebElement usernameField = driver.findElement(By.name("username"));
        WebElement newPass = driver.findElement(By.name("password"));
        WebElement confirmPass = driver.findElement(By.name("passwordAgain"));

        usernameField.clear();
        usernameField.sendKeys("EMP110");
        newPass.clear();
        newPass.sendKeys("zheng031"); // 8 位合法密码（保持不变以防影响其他测试脚本）
        confirmPass.clear();
        confirmPass.sendKeys("zheng031");

        // 3. 点击提交按钮
        driver.findElement(By.xpath("//button[@type='submit']")).click();
        Thread.sleep(1500);

        // 4. 验证更新成功（检查页面是否包含成功提示或当前账号）
        String bodyText = driver.findElement(By.tagName("body")).getText();
        System.out.println("TC-20 Body Text: " + bodyText);

        Assertions.assertTrue(
                bodyText.contains("Welcome EMP110")
                        || bodyText.contains("Let's Get Started")
                        || bodyText.contains("Operation Successfully Completed"),
                "Doctor credentials should be updated successfully"
        );
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}