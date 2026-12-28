package qa.portfolio.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object демо-экрана «Мобильный доктор — астма»:
 * дневник показателей, аналитика, чат, ИИ-план и кабинет врача.
 */
public class AsthmaDashboardPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private String baseUrl;

    public AsthmaDashboardPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public AsthmaDashboardPage openLogin(String baseUrl) {
        this.baseUrl = baseUrl;
        driver.get(baseUrl + "?reset=1");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("login-form")
        ));
        return this;
    }

    public AsthmaDashboardPage loginWith(String email, String password) {
        type(By.id("login-email"), email);
        type(By.id("login-password"), password);
        driver.findElement(By.id("login-submit")).click();
        return this;
    }

    public AsthmaDashboardPage loginPatient() {
        loginWith("qa.patient@example.com", "DemoPass123!");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("patient-view")
        ));
        return this;
    }

    public AsthmaDashboardPage loginDoctor() {
        loginWith("qa.doctor@example.com", "DemoPass123!");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("doctor-view")
        ));
        return this;
    }

    public AsthmaDashboardPage logout() {
        driver.findElement(By.id("logout-button")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("login-form")
        ));
        return this;
    }

    public AsthmaDashboardPage open(String baseUrl) {
        openLogin(baseUrl);
        loginPatient();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("add-measurement")
        ));
        return this;
    }

    public String loginErrorMessage() {
        return text(By.id("login-error"));
    }

    public String roleLabelText() {
        return text(By.id("role-label"));
    }

    public boolean isLoginVisible() {
        return driver.findElement(By.id("login-form")).isDisplayed();
    }

    public boolean isVisible(String elementId) {
        return driver.findElement(By.id(elementId)).isDisplayed();
    }

    public AsthmaDashboardPage addMeasurement(
            String measuredAt,
            String spo2,
            String heartRate,
            String respiratoryRate,
            String peakFlow,
            String symptomScore
    ) {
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

    public AsthmaDashboardPage openDoctorTab() {
        logout();
        loginDoctor();
        return this;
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

    public String doctorPatientNameText() {
        return text(By.id("doctor-patient-name"));
    }

    public String doctorPatientsText() {
        return text(By.id("doctor-patients"));
    }

    public AsthmaDashboardPage selectDoctorPatient(String cardId) {
        driver.findElement(By.id(cardId)).click();
        return this;
    }

    public String doctorAlertsCountText() {
        return text(By.id("doctor-alerts-count"));
    }

    public String doctorAlertsText() {
        return text(By.id("doctor-alerts"));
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
