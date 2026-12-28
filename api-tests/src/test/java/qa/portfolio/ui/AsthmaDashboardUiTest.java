package qa.portfolio.ui;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("QA Automation Portfolio")
@Feature("UI")
@Story("Мобильный доктор — астма: дневник, аналитика, чат, алерты и ИИ-план")
class AsthmaDashboardUiTest {

    private static UiDemoServer server;
    private static WebDriver driver;
    private static String baseUrl;
    private AsthmaDashboardPage page;

    @BeforeAll
    static void startBrowser() throws Exception {
        server = new UiDemoServer();
        server.start();
        baseUrl = server.baseUrl();

        ChromeOptions options = new ChromeOptions();
        options.addArguments(
                "--headless=new",
                "--disable-gpu",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--window-size=1280,1000"
        );
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(20));
    }

    @AfterAll
    static void stopBrowser() {
        if (driver != null) {
            driver.quit();
        }
        if (server != null) {
            server.stop();
        }
    }

    @BeforeEach
    void openPage() {
        page = new AsthmaDashboardPage(driver).open(baseUrl);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Новое измерение добавляется в дневник и обновляет аналитику")
    void addNormalMeasurement_updatesTableAndAnalytics() {
        page.addMeasurement(
                "2026-12-29T10:00", "98", "74", "16", "460", "1"
        );

        assertThat(page.measurementMessageText())
                .isEqualTo("Измерение добавлено");
        assertThat(page.latestStatusText()).contains("Норма");
        assertThat(page.measurementRowsCount()).isEqualTo(5);
        assertThat(page.analyticsCountText()).isEqualTo("5");
        assertThat(page.analyticsTrendText()).isEqualTo("Стабильно");
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичное измерение создаёт уведомление врачу, врач его обрабатывает")
    void criticalMeasurement_createsDoctorAlertAndAcknowledges() {
        page.addMeasurement(
                "2026-12-29T10:15", "89", "128", "28", "180", "8"
        );
        assertThat(page.latestStatusText()).contains("Критично");

        page.openDoctorTab();
        assertThat(page.doctorAlertsCountText()).isEqualTo("1");
        assertThat(page.doctorAlertsText())
                .contains("Критично")
                .contains("Иван Петров")
                .contains("SpO2 89%");
        assertThat(page.doctorPatientRiskText()).isEqualTo("Критично");
        assertThat(page.doctorPatientTrendText()).isEqualTo("Ухудшение");

        page.acknowledgeFirstAlert().waitAlertsCount("0");
        assertThat(page.doctorAlertsText()).contains("Обработано");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Чат с врачом отправляет и показывает сообщение пациента")
    void sendChatMessage_appendsMessageAndShowsStatus() {
        String message = "Беспокоит сухой кашель вечером";
        page.sendChatMessage(message);

        assertThat(page.chatStatusText()).isEqualTo("Отправлено");
        assertThat(page.chatMessagesText())
                .contains(message)
                .contains("Здравствуйте");
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("ИИ предлагает предварительный план с обязательным дисклеймером")
    void buildAiPlan_forCriticalMeasurement_showsPreliminaryPlan() {
        page.addMeasurement(
                "2026-12-29T10:20", "89", "128", "28", "180", "8"
        );
        page.buildPlan();

        assertThat(page.planStatusText()).contains("Предварительный");
        assertThat(page.planControlText()).contains("Неконтролируемая");
        assertThat(page.planSummaryText()).contains("критичные");
        assertThat(page.planActionsCount()).isGreaterThanOrEqualTo(3);
        assertThat(page.planDisclaimerText())
                .contains("не является медицинским назначением");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Кабинет врача показывает аналитику пациента и отсутствие алертов")
    void doctorAnalytics_showsAttachedPatientSummary() {
        assertThat(page.roleLabelText()).isEqualTo("Пациент");
        page.openDoctorTab();
        assertThat(page.roleLabelText()).isEqualTo("Врач");

        assertThat(page.doctorPatientCountText()).isEqualTo("4");
        assertThat(page.doctorAvgSpo2Text()).isEqualTo("95.8%");
        assertThat(page.doctorPatientTrendText()).isEqualTo("Ухудшение");
        assertThat(page.doctorPatientRiskText()).isEqualTo("Внимание");
        assertThat(page.doctorPatientSpo2Text()).isEqualTo("95%");
        assertThat(page.doctorPatientPefText()).contains("370");
        assertThat(page.doctorPatientsText())
                .contains("Иван Петров")
                .contains("Ольга Кузнецова");

        page.selectDoctorPatient("doctor-patient-3");
        assertThat(page.doctorPatientNameText()).isEqualTo("Ольга Кузнецова");
        assertThat(page.doctorPatientCountText()).isEqualTo("3");
        assertThat(page.doctorPatientRiskText()).isEqualTo("Норма");
        assertThat(page.doctorPatientTrendText()).isEqualTo("Стабильно");

        page.selectDoctorPatient("doctor-patient-1");
        assertThat(page.doctorPatientNameText()).isEqualTo("Иван Петров");

        assertThat(page.doctorAlertsCountText()).isEqualTo("0");
        assertThat(page.doctorAlertsText()).contains("Критичных уведомлений нет");
    }
}
