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
@Story("Мобильная веб-версия: нижняя панель навигации и алерты врачу")
class MobileAppUiTest {

    private static UiDemoServer server;
    private static WebDriver driver;
    private static String baseUrl;
    private MobileAppPage page;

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
                "--window-size=390,844"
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
        page = new MobileAppPage(driver).open(baseUrl);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Нижняя навигация переключает разделы пациента и вкладки врача")
    void bottomNavigation_switchesPatientAndDoctorSections() {
        assertThat(page.roleLabelText()).isEqualTo("Пациент");
        assertThat(page.bottomNavVisible()).isTrue();
        assertThat(page.activeNavId()).isEqualTo("nav-diary");
        assertThat(page.isVisible("view-patient-diary")).isTrue();

        page.openAnalyticsTab();
        assertThat(page.activeNavId()).isEqualTo("nav-analytics");
        assertThat(page.isVisible("view-patient-analytics")).isTrue();
        assertThat(page.isVisible("view-patient-diary")).isFalse();

        page.openChatTab();
        assertThat(page.activeNavId()).isEqualTo("nav-chat");
        assertThat(page.isVisible("view-patient-chat")).isTrue();

        page.openPlanTab();
        assertThat(page.activeNavId()).isEqualTo("nav-plan");
        assertThat(page.isVisible("view-patient-plan")).isTrue();

        page.openAppointmentTab();
        assertThat(page.activeNavId()).isEqualTo("nav-appointment");
        assertThat(page.isVisible("view-patient-appointment")).isTrue();

        page.openDoctorTab();
        assertThat(page.roleLabelText()).isEqualTo("Врач");
        assertThat(page.isVisible("doctor-view")).isTrue();
        assertThat(page.isVisible("patient-nav")).isFalse();
        assertThat(page.activeNavId()).isEqualTo("nav-doctor-patients");
        assertThat(page.isVisible("view-doctor-patients")).isTrue();

        page.openDoctorAlertsTab();
        assertThat(page.activeNavId()).isEqualTo("nav-doctor-alerts");
        assertThat(page.isVisible("view-doctor-alerts")).isTrue();

        page.openPatientRole();
        assertThat(page.roleLabelText()).isEqualTo("Пациент");
        assertThat(page.isVisible("patient-view")).isTrue();
        assertThat(page.isVisible("doctor-nav")).isFalse();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичное измерение в мобильной версии создаёт уведомление врачу")
    void criticalMeasurement_showsBadgeAndAlert() {
        page.addMeasurement(
                "2026-12-29T10:15", "89", "128", "28", "180", "8"
        );
        assertThat(page.latestStatusText()).contains("Критично");

        page.openDoctorTab();
        assertThat(page.navAlertBadgeText()).isEqualTo("1");
        page.openDoctorAlertsTab();
        assertThat(page.doctorAlertsCountText()).isEqualTo("1");
        assertThat(page.doctorAlertsText())
                .contains("Критично")
                .contains("Иван Петров");

        page.acknowledgeFirstAlert().waitAlertsCount("0");
        assertThat(page.doctorAlertsText()).contains("Обработано");

        page.openDoctorPatientsTab();
        assertThat(page.doctorPatientsText())
                .contains("Иван Петров")
                .contains("Ольга Кузнецова");
        page.selectDoctorPatient("doctor-patient-3");
        assertThat(page.doctorPatientNameText()).isEqualTo("Ольга Кузнецова");
        assertThat(page.doctorPatientCountText()).isEqualTo("3");
        assertThat(page.doctorPatientRiskText()).isEqualTo("Норма");
    }
}
