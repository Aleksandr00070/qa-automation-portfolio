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
@Story("Форма записи на приём: Selenium WebDriver + Page Object")
class AppointmentUiTest {

    private static UiDemoServer server;
    private static WebDriver driver;
    private static String baseUrl;
    private AppointmentPage page;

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
                "--window-size=1280,900"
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
        page = new AppointmentPage(driver).open(baseUrl);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Успешная запись показывает сообщение и добавляет строку в таблицу")
    void bookAppointment_addsRowAndShowsSuccess() {
        page.selectDoctor("doctor-1")
                .fillSlot("2026-12-30T10:00")
                .fillPatient("Иван Петров")
                .fillEmail("ivan@example.com")
                .submit();

        assertThat(page.messageText()).isEqualTo("Запись создана");
        assertThat(page.messageClass()).contains("success");
        assertThat(page.appointmentCount()).isEqualTo(1);
        assertThat(page.appointmentsText())
                .contains("Иванов И.И.")
                .contains("2026-12-30T10:00")
                .contains("Иван Петров");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Повторная запись на тот же слот показывает ошибку")
    void duplicateSlot_showsError() {
        page.selectDoctor("doctor-1")
                .fillSlot("2026-12-30T10:00")
                .fillPatient("Иван Петров")
                .fillEmail("ivan@example.com")
                .submit();
        assertThat(page.appointmentCount()).isEqualTo(1);

        page.selectDoctor("doctor-1")
                .fillSlot("2026-12-30T10:00")
                .fillPatient("Мария Иванова")
                .fillEmail("maria@example.com")
                .submit();

        assertThat(page.messageText()).isEqualTo("Слот уже занят");
        assertThat(page.messageClass()).contains("error");
        assertThat(page.appointmentCount()).isEqualTo(1);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Пустая форма не отправляется и показывает подсказку")
    void emptyForm_showsValidationMessage() {
        page.submit();

        assertThat(page.messageText()).isEqualTo("Заполните все поля");
        assertThat(page.messageClass()).contains("error");
        assertThat(page.appointmentCount()).isZero();
    }
}
