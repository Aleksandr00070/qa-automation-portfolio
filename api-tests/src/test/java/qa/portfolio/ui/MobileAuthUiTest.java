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
@Story("Авторизация мобильной версии: пациент и врач")
class MobileAuthUiTest {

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
    void openLogin() {
        page = new MobileAppPage(driver).openLogin(baseUrl);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Неверный пароль в мобильной версии показывает ошибку")
    void mobileLogin_withWrongPassword_showsError() {
        page.loginWith("qa.doctor@example.com", "wrong-password");

        assertThat(page.loginErrorMessage()).isEqualTo("Неверный email или пароль");
        assertThat(page.isLoginVisible()).isTrue();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Вход пациента открывает мобильный интерфейс с подписью «Пациент»")
    void mobileLogin_asPatient_opensPatientTab() {
        page.loginPatient();

        assertThat(page.roleLabelText()).isEqualTo("Пациент");
        assertThat(page.bottomNavVisible()).isTrue();
        assertThat(page.activeNavId()).isEqualTo("nav-diary");
        assertThat(page.isVisible("patient-nav")).isTrue();
        assertThat(page.isVisible("doctor-nav")).isFalse();

        page.logout();
        assertThat(page.isLoginVisible()).isTrue();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Вход врача открывает мобильный кабинет врача с подписью «Врач»")
    void mobileLogin_asDoctor_opensDoctorTab() {
        page.loginDoctor();

        assertThat(page.roleLabelText()).isEqualTo("Врач");
        assertThat(page.isVisible("doctor-nav")).isTrue();
        assertThat(page.isVisible("patient-nav")).isFalse();
        assertThat(page.activeNavId()).isEqualTo("nav-doctor-patients");
        assertThat(page.doctorPatientsText())
                .contains("Иван Петров")
                .contains("Ольга Кузнецова");
    }
}
