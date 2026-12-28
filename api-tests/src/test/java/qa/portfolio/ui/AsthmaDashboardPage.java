package qa.portfolio.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object мобильного демо-интерфейса «Мобильный доктор — астма»:
 * дневник показателей, аналитика, чат, ИИ-план, запись и кабинет врача.
 */
public class AsthmaDashboardPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public AsthmaDashboardPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public AsthmaDashboardPage open(String baseUrl) {
        driver.get(baseUrl);
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("add-measurement")
        ));
        return this;
    }

    public AsthmaDashboardPage openDiaryTab() {
        return openView("nav-diary", "view-patient-diary");
    }

    public AsthmaDashboardPage openAnalyticsTab() {
        return openView("nav-analytics", "view-patient-analytics");
    }

    public AsthmaDashboardPage openChatTab() {
        return openView("nav-chat", "view-patient-chat");
    }

    public AsthmaDashboardPage openPlanTab() {
        return openView("nav-plan", "view-patient-plan");
    }

    public AsthmaDashboardPage openAppointmentTab() {
        return openView("nav-appointment", "view-patient-appointment");
    }

    public AsthmaDashboardPage openDoctorTab() {
        driver.findElement(By.id("tab-doctor")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("doctor-view")
        ));
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("view-doctor-patients")
        ));
        return this;
    }

    public AsthmaDashboardPage openPatientRole() {
        driver.findElement(By.id("tab-patient")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("patient-view")
        ));
        return this;
    }

    public AsthmaDashboardPage openDoctorPatientsTab() {
        return openView("nav-doctor-patients", "view-doctor-patients");
    }

    public AsthmaDashboardPage openDoctorAlertsTab() {
        return openView("nav-doctor-alerts", "view-doctor-alerts");
    }

    public AsthmaDashboardPage addMeasurement(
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

    public String measurementMessageText() {
        return text(By.id("measurement-message"));
    }

    public String latestStatusText() {
        return text(By.id("latest-status"));
    }

    public int measurementRowsCount() {
        return driver.findElements(
                By.cssSelector("#measurements-body tr")
        ).size();
    }

    public String analyticsCountText() {
        return text(By.id("analytics-count"));
    }

    public String analyticsAvgSpo2Text() {
        return text(By.id("analytics-avg-spo2"));
    }

    public String analyticsTrendText() {
        return text(By.id("analytics-trend"));
    }

    public String analyticsPefZoneText() {
        return text(By.id("analytics-pef-zone"));
    }

    public AsthmaDashboardPage sendChatMessage(String message) {
        openChatTab();
        type(By.id("chat-input"), message);
        driver.findElement(By.id("chat-send")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("chat-status")
        ));
        return this;
    }

    public String chatStatusText() {
        return text(By.id("chat-status"));
    }

    public String chatMessagesText() {
        return text(By.id("chat-messages"));
    }

    public AsthmaDashboardPage buildPlan() {
        openPlanTab();
        driver.findElement(By.id("build-plan")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("plan-result")
        ));
        return this;
    }

    public String planStatusText() {
        return text(By.id("plan-status"));
    }

    public String planControlText() {
        return text(By.id("plan-control"));
    }

    public String planSummaryText() {
        return text(By.id("plan-summary"));
    }

    public String planDisclaimerText() {
        return text(By.id("plan-disclaimer"));
    }

    public int planActionsCount() {
        return driver.findElements(By.cssSelector("#plan-actions li")).size();
    }

    public String doctorPatientRiskText() {
        return text(By.id("doctor-patient-risk"));
    }

    public String doctorPatientTrendText() {
        return text(By.id("doctor-patient-trend"));
    }

    public String doctorPatientCountText() {
        return text(By.id("doctor-patient-count"));
    }

    public String doctorAvgSpo2Text() {
        return text(By.id("doctor-avg-spo2"));
    }

    public String doctorPatientSpo2Text() {
        return text(By.id("doctor-patient-spo2"));
    }

    public String doctorPatientPefText() {
        return text(By.id("doctor-patient-pef"));
    }

    public String doctorAlertsCountText() {
        return text(By.id("doctor-alerts-count"));
    }

    public String doctorAlertsText() {
        return text(By.id("doctor-alerts"));
    }

    public String navAlertBadgeText() {
        return text(By.id("nav-alert-badge"));
    }

    public AsthmaDashboardPage acknowledgeFirstAlert() {
        driver.findElement(By.cssSelector("#doctor-alerts .alert-ack")).click();
        return this;
    }

    public AsthmaDashboardPage waitAlertsCount(String expected) {
        wait.until(ExpectedConditions.textToBe(
                By.id("doctor-alerts-count"), expected
        ));
        return this;
    }

    public boolean bottomNavVisible() {
        return driver.findElement(By.id("bottom-nav")).isDisplayed();
    }

    public String activeNavId() {
        WebElement active = driver.findElement(
                By.cssSelector(".nav-item.active")
        );
        return active.getAttribute("id");
    }

    public boolean isVisible(String elementId) {
        return driver.findElement(By.id(elementId)).isDisplayed();
    }

    private AsthmaDashboardPage openView(String navId, String viewId) {
        WebElement nav = wait.until(
                ExpectedConditions.elementToBeClickable(By.id(navId))
        );
        nav.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id(viewId)
        ));
        return this;
    }

    private String text(By by) {
        WebElement element = wait.until(
                ExpectedConditions.visibilityOfElementLocated(by)
        );
        return element.getText();
    }

    private void type(By by, String value) {
        WebElement element = driver.findElement(by);
        element.clear();
        element.sendKeys(value);
    }
}
