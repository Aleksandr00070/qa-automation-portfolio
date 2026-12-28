package qa.portfolio.api;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import qa.portfolio.demo.DemoApiServer;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@Epic("QA Automation Portfolio")
@Feature("REST API")
@Story("Аутентификация и авторизация")
class AuthApiTest {

    private static DemoApiServer server;
    private static String baseUrl;

    @BeforeAll
    static void startServer() throws Exception {
        server = new DemoApiServer();
        server.start();
        baseUrl = server.baseUrl();
        io.restassured.RestAssured.baseURI = baseUrl;
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @BeforeEach
    void resetServer() {
        server.reset();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Health-check отвечает UP")
    void healthCheck_returnsUp() {
        given()
                .when()
                .get("/api/health")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Успешный вход возвращает Bearer-токен")
    void login_withValidCredentials_returnsToken() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", DemoApiServer.DEMO_EMAIL,
                        "password", DemoApiServer.DEMO_PASSWORD
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(200)
                .body("token", notNullValue())
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(3600));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Неверный пароль возвращает 401 INVALID_CREDENTIALS")
    void login_withWrongPassword_returnsUnauthorized() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", DemoApiServer.DEMO_EMAIL,
                        "password", "wrong-password"
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(401)
                .body("error", equalTo("INVALID_CREDENTIALS"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Защищённый endpoint без токена возвращает 401")
    void appointments_withoutToken_returnsUnauthorized() {
        given()
                .when()
                .get("/api/appointments")
                .then()
                .statusCode(401)
                .body("error", equalTo("INVALID_TOKEN"));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Вход без email возвращает 400 VALIDATION_ERROR")
    void login_withoutEmail_returnsValidationError() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("password", DemoApiServer.DEMO_PASSWORD))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"));
    }
}
