package qa.portfolio.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object мобильной веб-версии «Мобильный доктор — астма»
 * с нижней панелью навигации.
 */
public class MobileAppPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public MobileAppPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public MobileAppPage open(String baseUrl) {
        driver.get(baseUrl + "mobile");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("add-measurement")
        ));
        return this;
    }

    public MobileAppPage openTab(String navId, String viewId) {
        WebElement nav = wait.until(
                ExpectedConditions.elementToBeClickable(By.id(navId))
        );
        nav.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id(viewId)
        ));
        return this;
    }

    public MobileAppPage openDiaryTab() {
        return openTab("nav-diary", "view-patient-diary");
    }

    public MobileAppPage openAnalyticsTab() {
        return openTab("nav-analytics", "view-patient-analytics");
    }

    public MobileAppPage openChatTab() {
        return openTab("nav-chat", "view-patient-chat");
    }

    public MobileAppPage openPlanTab() {
        return openTab("nav-plan", "view-patient-plan");
    }

    public MobileAppPage openAppointmentTab() {
        return openTab("nav-appointment", "view-patient-appointment");
    }

    public MobileAppPage openDoctorTab() {
        driver.findElement(By.id("tab-doctor")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("doctor-view")
        ));
        return this;
    }

    public MobileAppPage openPatientRole() {
        driver.findElement(By.id("tab-patient")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("patient-view")
        ));
        return this;
    }

    public MobileAppPage openDoctorAlertsTab() {
        return openTab("nav-doctor-alerts", "view-doctor-alerts");
    }

    public MobileAppPage addMeasurement(
            String measuredAt,
            String spo2,
            String heartRate,
            String respiratoryRate,
            String peakFlow,
            String symptomScore
    ) {
        openDiaryTab();
        type(By.id("measured-at"), measuredAt);
        type(By.id("spo2"), spo2);
        type(By.id("heart-rate"), heartRate);
        type(By.id("respiratory-rate"), respiratoryRate);
        type(By.id("peak-flow"), peakFlow);
        type(By.id("symptom-score"), symptomScore);
        driver.findElement(By.id("add-measurement")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("measurement-message")
        ));
        return this;
    }

    public String latestStatusText() {
        WebElement el = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("latest-status")
                )
        );
        return el.getText();
    }

    public String navAlertBadgeText() {
        WebElement el = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("nav-alert-badge")
                )
        );
        return el.getText();
    }

    public String doctorAlertsCountText() {
        WebElement el = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("doctor-alerts-count")
                )
        );
        return el.getText();
    }

    public String doctorAlertsText() {
        WebElement el = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("doctor-alerts")
                )
        );
        return el.getText();
    }

    public MobileAppPage acknowledgeFirstAlert() {
        driver.findElement(By.cssSelector("#doctor-alerts .alert-ack")).click();
        return this;
    }

    public MobileAppPage waitAlertsCount(String expected) {
        wait.until(ExpectedConditions.textToBe(
                By.id("doctor-alerts-count"), expected
        ));
        return this;
    }

    public boolean bottomNavVisible() {
        return driver.findElement(By.id("bottom-nav")).isDisplayed();
    }

    public String activeNavId() {
        return driver.findElement(By.cssSelector(".nav-item.active"))
                .getAttribute("id");
    }

    public boolean isVisible(String elementId) {
        return driver.findElement(By.id(elementId)).isDisplayed();
    }

    private void type(By by, String value) {
        WebElement element = driver.findElement(by);
        element.clear();
        element.sendKeys(value);
    }
}
