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
@Story("Авторизация веб-дашборда: пациент и врач")
class AuthUiTest {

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
    void openLogin() {
        page = new AsthmaDashboardPage(driver).openLogin(baseUrl);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Пустые email и пароль показывают ошибку валидации")
    void login_withEmptyFields_showsValidationError() {
        page.loginWith("", "");

        assertThat(page.loginErrorMessage()).isEqualTo("Введите email и пароль");
        assertThat(page.isLoginVisible()).isTrue();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Неверный пароль не пускает в интерфейс")
    void login_withWrongPassword_showsError() {
        page.loginWith("qa.patient@example.com", "wrong-password");

        assertThat(page.loginErrorMessage()).isEqualTo("Неверный email или пароль");
        assertThat(page.isLoginVisible()).isTrue();
        assertThat(page.isVisible("patient-view")).isFalse();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Вход пациента открывает пациентский интерфейс с подписью «Пациент»")
    void login_asPatient_opensPatientInterface() {
        page.loginPatient();

        assertThat(page.roleLabelText()).isEqualTo("Пациент");
        assertThat(page.isVisible("patient-view")).isTrue();
        assertThat(page.isVisible("doctor-view")).isFalse();
        assertThat(page.isLoginVisible()).isFalse();

        page.logout();
        assertThat(page.isLoginVisible()).isTrue();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Вход врача открывает кабинет врача с подписью «Врач» и двумя пациентами")
    void login_asDoctor_opensDoctorInterface() {
        page.loginDoctor();

        assertThat(page.roleLabelText()).isEqualTo("Врач");
        assertThat(page.isVisible("doctor-view")).isTrue();
        assertThat(page.isVisible("patient-view")).isFalse();
        assertThat(page.doctorPatientsText())
                .contains("Иван Петров")
                .contains("Ольга Кузнецова");
    }
}
