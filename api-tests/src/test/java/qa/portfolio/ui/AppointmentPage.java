package qa.portfolio.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object демо-формы записи на приём.
 */
public class AppointmentPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public AppointmentPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public AppointmentPage open(String baseUrl) {
        driver.get(baseUrl + "?reset=1");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("login-form")
        ));
        type(By.id("login-email"), "qa.patient@example.com");
        type(By.id("login-password"), "DemoPass123!");
        driver.findElement(By.id("login-submit")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("book")));
        return this;
    }

    public AppointmentPage selectDoctor(String doctorValue) {
        new Select(driver.findElement(By.id("doctor")))
                .selectByValue(doctorValue);
        return this;
    }

    public AppointmentPage fillSlot(String slot) {
        type(By.id("slot"), slot);
        return this;
    }

    public AppointmentPage fillPatient(String patient) {
        type(By.id("patient"), patient);
        return this;
    }

    public AppointmentPage fillEmail(String email) {
        type(By.id("email"), email);
        return this;
    }

    public AppointmentPage submit() {
        driver.findElement(By.id("book")).click();
        return this;
    }

    public String messageText() {
        WebElement message = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("message"))
        );
        return message.getText();
    }

    public String messageClass() {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("message"))
        ).getAttribute("class");
    }

    public int appointmentCount() {
        return driver.findElements(By.cssSelector("#appointments tr")).size();
    }

    public String appointmentsText() {
        return driver.findElement(By.id("appointments")).getText();
    }

    private void type(By by, String value) {
        WebElement element = driver.findElement(by);
        element.clear();
        element.sendKeys(value);
    }
}
