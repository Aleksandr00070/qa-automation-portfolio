package qa.portfolio.api;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import qa.portfolio.demo.DemoApiServer;

import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@Epic("QA Automation Portfolio")
@Feature("REST API")
@Story("Запись на приём: CRUD, валидация и регрессия BUG-241")
class AppointmentsApiTest {

    private static DemoApiServer server;
    private static String baseUrl;
    private static String token;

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
    void resetServerAndLogin() {
        server.reset();
        token = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", DemoApiServer.DEMO_EMAIL,
                        "password", DemoApiServer.DEMO_PASSWORD
                ))
                .post("/api/auth/login")
                .then()
                .statusCode(200)
                .extract()
                .path("token");
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Создание записи: 201, Location и статус BOOKED")
    void createAppointment_returnsCreated() {
        Map<String, Object> body = appointmentBody(
                "doctor-1", "2026-12-30T10:00", "Иван Петров", "ivan@example.com"
        );
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post("/api/appointments")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .body("id", notNullValue())
                .body("status", equalTo("BOOKED"))
                .body("doctorId", equalTo("doctor-1"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BUG-241: повторная запись на занятый слот возвращает 409")
    void duplicateSlot_returnsConflict() {
        Map<String, Object> body = appointmentBody(
                "doctor-1", "2026-12-30T10:00", "Иван Петров", "ivan@example.com"
        );
        createAppointment(body, null).statusCode(201);

        createAppointment(body, null)
                .statusCode(409)
                .body("error", equalTo("SLOT_ALREADY_BOOKED"));

        given()
                .auth().oauth2(token)
                .when()
                .get("/api/appointments?doctorId=doctor-1&date=2026-12-30")
                .then()
                .statusCode(200)
                .body("total", equalTo(1))
                .body("items", hasSize(1));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Валидация обязательных полей и формата слота")
    void createAppointment_requiresValidFields() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("doctorId", "doctor-1");
        body.put("slot", "30.12.2026 10:00");
        body.put("patientName", "Иван Петров");
        body.put("patientEmail", "ivan@example.com");

        createAppointment(body, null)
                .statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Пагинация и фильтр по врачу/дате возвращают корректную выборку")
    void listAppointments_filtersAndPaginates() {
        createAppointment(appointmentBody(
                "doctor-1", "2026-12-30T09:00", "Пациент 1", "p1@example.com"
        ), null).statusCode(201);
        createAppointment(appointmentBody(
                "doctor-1", "2026-12-30T10:00", "Пациент 2", "p2@example.com"
        ), null).statusCode(201);
        createAppointment(appointmentBody(
                "doctor-2", "2026-12-30T11:00", "Пациент 3", "p3@example.com"
        ), null).statusCode(201);

        given()
                .auth().oauth2(token)
                .queryParam("doctorId", "doctor-1")
                .queryParam("date", "2026-12-30")
                .queryParam("page", 1)
                .queryParam("size", 1)
                .when()
                .get("/api/appointments")
                .then()
                .statusCode(200)
                .body("page", equalTo(1))
                .body("size", equalTo(1))
                .body("total", equalTo(2))
                .body("items", hasSize(1))
                .body("items[0].patientName", equalTo("Пациент 1"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Idempotency-Key защищает от дубля при повторе запроса")
    void createAppointment_isIdempotent() {
        Map<String, Object> body = appointmentBody(
                "doctor-1", "2026-12-30T12:00", "Иван Петров", "ivan@example.com"
        );
        String id1 = createAppointment(body, "idem-123")
                .statusCode(201)
                .extract().path("id").toString();
        String id2 = createAppointment(body, "idem-123")
                .statusCode(201)
                .extract().path("id").toString();

        org.assertj.core.api.Assertions.assertThat(id2).isEqualTo(id1);
        given()
                .auth().oauth2(token)
                .when()
                .get("/api/appointments")
                .then()
                .statusCode(200)
                .body("total", equalTo(1));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET по ID и DELETE записи")
    void getAndDeleteAppointment_byId() {
        String id = createAppointment(appointmentBody(
                "doctor-2", "2026-12-31T15:00", "Мария Иванова", "maria@example.com"
        ), null)
                .statusCode(201)
                .extract().path("id").toString();

        given()
                .auth().oauth2(token)
                .when()
                .get("/api/appointments/" + id)
                .then()
                .statusCode(200)
                .body("patientName", equalTo("Мария Иванова"));

        given()
                .auth().oauth2(token)
                .when()
                .delete("/api/appointments/" + id)
                .then()
                .statusCode(204);

        given()
                .auth().oauth2(token)
                .when()
                .get("/api/appointments/" + id)
                .then()
                .statusCode(404)
                .body("error", equalTo("NOT_FOUND"));
    }

    private ValidatableResponse createAppointment(
            Map<String, Object> body,
            String idempotencyKey
    ) {
        var request = given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(body);
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return request.when().post("/api/appointments").then();
    }

    private static Map<String, Object> appointmentBody(
            String doctorId,
            String slot,
            String patientName,
            String patientEmail
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("doctorId", doctorId);
        body.put("slot", slot);
        body.put("patientName", patientName);
        body.put("patientEmail", patientEmail);
        return body;
    }
}
