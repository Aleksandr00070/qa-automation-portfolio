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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@Epic("QA Automation Portfolio")
@Feature("REST API")
@Story("Мобильный доктор — астма: показатели, аналитика, чат, алерты и ИИ-план")
class AsthmaApiTest {

    private static DemoApiServer server;
    private static String baseUrl;
    private String patientToken;
    private String doctorToken;
    private String patient2Token;
    private String doctor2Token;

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
    void resetAndLogin() {
        server.reset();
        patientToken = login(DemoApiServer.DEMO_EMAIL);
        doctorToken = login(DemoApiServer.DEMO_DOCTOR_EMAIL);
        patient2Token = login(DemoApiServer.DEMO_PATIENT_2_EMAIL);
        doctor2Token = login(DemoApiServer.DEMO_DOCTOR_2_EMAIL);
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Логин пациента и врача возвращает роль, userId и прикреплённого врача")
    void login_returnsRoleMetadata() {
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
                .body("user.role", equalTo("PATIENT"))
                .body("user.userId", equalTo("patient-1"))
                .body("user.doctorId", equalTo("doctor-1"));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", DemoApiServer.DEMO_DOCTOR_EMAIL,
                        "password", DemoApiServer.DEMO_PASSWORD
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(200)
                .body("user.role", equalTo("DOCTOR"))
                .body("user.userId", equalTo("doctor-1"))
                .body("user.doctorId", equalTo("doctor-1"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Показатели защищены токеном и доступом только к своему пациенту")
    void measurements_enforceAuthAndAccess() {
        given()
                .when()
                .get("/api/patients/patient-1/measurements")
                .then()
                .statusCode(401)
                .body("error", equalTo("INVALID_TOKEN"));

        given()
                .auth().oauth2(patientToken)
                .when()
                .get("/api/patients/patient-2/measurements")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));

        given()
                .auth().oauth2(doctorToken)
                .contentType(ContentType.JSON)
                .body(measurementBody("2026-12-29T09:00", 97, 78, 16, 430, 2))
                .when()
                .post("/api/patients/patient-1/measurements")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));

        given()
                .auth().oauth2(patientToken)
                .contentType(ContentType.JSON)
                .body(measurementBody("2026-12-29T09:00", 97, 78, 16, 430, 2))
                .when()
                .post("/api/patients/patient-2/measurements")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Пациент добавляет измерения, получает риск и фильтрует историю")
    void measurements_createListAndValidate() {
        createMeasurement(patientToken, "2026-12-23T08:30", 97, 78, 16, 430, 2)
                .statusCode(201)
                .body("riskLevel", equalTo("NORMAL"))
                .body("peakFlowPercentOfBest", equalTo(89.6f))
                .body("alertCreated", equalTo(false))
                .body("riskReasons", empty());

        String criticalId = createMeasurement(
                patientToken, "2026-12-29T10:15", 89, 128, 28, 180, 8
        )
                .statusCode(201)
                .body("riskLevel", equalTo("CRITICAL"))
                .body("peakFlowPercentOfBest", equalTo(37.5f))
                .body("alertCreated", equalTo(true))
                .body("riskReasons", hasSize(5))
                .extract().path("id").toString();

        given()
                .auth().oauth2(patientToken)
                .when()
                .get("/api/patients/patient-1/measurements")
                .then()
                .statusCode(200)
                .body("total", equalTo(2))
                .body("items", hasSize(2))
                .body("items[0].id", equalTo(Integer.parseInt(criticalId)))
                .body("items[0].riskLevel", equalTo("CRITICAL"));

        given()
                .auth().oauth2(patientToken)
                .queryParam("from", "2026-12-29")
                .queryParam("to", "2026-12-29")
                .queryParam("limit", 1)
                .when()
                .get("/api/patients/patient-1/measurements")
                .then()
                .statusCode(200)
                .body("total", equalTo(1))
                .body("items", hasSize(1))
                .body("items[0].measuredAt", equalTo("2026-12-29T10:15"));

        createMeasurement(patientToken, "2026-12-29T10:30", 150, 78, 16, 430, 2)
                .statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"));
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичное измерение уведомляет врача, врач подтверждает алерт")
    void criticalMeasurement_createsAlertForAttachedDoctor() {
        String measurementId = createMeasurement(
                patientToken, "2026-12-29T10:15", 89, 128, 28, 180, 8
        )
                .statusCode(201)
                .body("riskLevel", equalTo("CRITICAL"))
                .extract().path("id").toString();

        String alertId = given()
                .auth().oauth2(doctorToken)
                .queryParam("acknowledged", false)
                .when()
                .get("/api/doctors/doctor-1/alerts")
                .then()
                .statusCode(200)
                .body("total", equalTo(1))
                .body("unacknowledged", equalTo(1))
                .body("items", hasSize(1))
                .body("items[0].patientId", equalTo("patient-1"))
                .body("items[0].measurementId",
                        equalTo(Integer.parseInt(measurementId)))
                .body("items[0].riskLevel", equalTo("CRITICAL"))
                .body("items[0].message", containsString("Иван Петров"))
                .body("items[0].acknowledged", equalTo(false))
                .extract().path("items[0].id").toString();

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .get("/api/doctors/doctor-2/alerts")
                .then()
                .statusCode(200)
                .body("total", equalTo(0))
                .body("items", empty());

        given()
                .auth().oauth2(doctorToken)
                .when()
                .post("/api/doctors/doctor-1/alerts/" + alertId + "/acknowledge")
                .then()
                .statusCode(200)
                .body("acknowledged", equalTo(true))
                .body("acknowledgedAt", notNullValue());

        given()
                .auth().oauth2(doctorToken)
                .queryParam("acknowledged", false)
                .when()
                .get("/api/doctors/doctor-1/alerts")
                .then()
                .statusCode(200)
                .body("total", equalTo(0))
                .body("unacknowledged", equalTo(0));

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .post("/api/doctors/doctor-2/alerts/" + alertId + "/acknowledge")
                .then()
                .statusCode(404)
                .body("error", equalTo("NOT_FOUND"));

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .get("/api/doctors/doctor-1/alerts")
                .then()
                .statusCode(403);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Предупреждение не создаёт критичный алерт врачу")
    void warningMeasurement_doesNotCreateAlert() {
        createMeasurement(patientToken, "2026-12-29T09:30", 93, 108, 22, 350, 4)
                .statusCode(201)
                .body("riskLevel", equalTo("WARNING"))
                .body("alertCreated", equalTo(false));

        given()
                .auth().oauth2(doctorToken)
                .when()
                .get("/api/doctors/doctor-1/alerts")
                .then()
                .statusCode(200)
                .body("total", equalTo(0));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Встроенный чат: пациент и врач обмениваются сообщениями")
    void chat_patientAndDoctorExchangeMessages() {
        given()
                .auth().oauth2(patientToken)
                .contentType(ContentType.JSON)
                .body(Map.of("text", "Добрый день, беспокоит кашель вечером."))
                .when()
                .post("/api/chat/messages")
                .then()
                .statusCode(201)
                .body("senderRole", equalTo("PATIENT"))
                .body("senderId", equalTo("patient-1"))
                .body("patientId", equalTo("patient-1"))
                .body("doctorId", equalTo("doctor-1"));

        given()
                .auth().oauth2(doctorToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "patientId", "patient-1",
                        "text", "Здравствуйте! Заполните дневник показателей."
                ))
                .when()
                .post("/api/chat/messages")
                .then()
                .statusCode(201)
                .body("senderRole", equalTo("DOCTOR"))
                .body("senderId", equalTo("doctor-1"));

        given()
                .auth().oauth2(patientToken)
                .when()
                .get("/api/chat/messages")
                .then()
                .statusCode(200)
                .body("total", equalTo(2))
                .body("items", hasSize(2))
                .body("items[0].senderRole", equalTo("PATIENT"))
                .body("items[1].senderRole", equalTo("DOCTOR"));

        given()
                .auth().oauth2(doctorToken)
                .queryParam("patientId", "patient-1")
                .when()
                .get("/api/chat/messages")
                .then()
                .statusCode(200)
                .body("total", equalTo(2));

        given()
                .auth().oauth2(doctorToken)
                .when()
                .get("/api/chat/messages")
                .then()
                .statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"));

        given()
                .auth().oauth2(patientToken)
                .contentType(ContentType.JSON)
                .body(Map.of("text", "   "))
                .when()
                .post("/api/chat/messages")
                .then()
                .statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"));

        given()
                .auth().oauth2(doctor2Token)
                .queryParam("patientId", "patient-1")
                .when()
                .get("/api/chat/messages")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));

        given()
                .auth().oauth2(patientToken)
                .contentType(ContentType.JSON)
                .body(Map.of("patientId", "patient-2", "text", "Чужому врачу"))
                .when()
                .post("/api/chat/messages")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Аналитика пациента: средние, динамика, зоны ПСВ и риски")
    void patientAnalytics_calculatesDynamicsAndZones() {
        createMeasurement(patientToken, "2026-12-23T08:30", 97, 78, 16, 430, 2)
                .statusCode(201);
        createMeasurement(patientToken, "2026-12-29T08:20", 95, 86, 18, 370, 4)
                .statusCode(201);

        given()
                .auth().oauth2(patientToken)
                .when()
                .get("/api/patients/patient-1/analytics")
                .then()
                .statusCode(200)
                .body("measurementsCount", equalTo(2))
                .body("averages.spo2", equalTo(96.0f))
                .body("averages.heartRate", equalTo(82.0f))
                .body("averages.respiratoryRate", equalTo(17.0f))
                .body("averages.peakFlow", equalTo(400.0f))
                .body("averages.symptomScore", equalTo(3.0f))
                .body("dynamics.trend", equalTo("WORSENING"))
                .body("dynamics.spo2Change", equalTo(-2.0f))
                .body("dynamics.peakFlowPercentChange", equalTo(-14.0f))
                .body("riskSummary.normal", equalTo(1))
                .body("riskSummary.warning", equalTo(1))
                .body("riskSummary.critical", equalTo(0))
                .body("riskSummary.latestRiskLevel", equalTo("WARNING"))
                .body("peakFlowZone.percentOfBest", equalTo(77.1f))
                .body("peakFlowZone.zone", equalTo("YELLOW"))
                .body("series", hasSize(2))
                .body("series[0].measuredAt", equalTo("2026-12-23T08:30"))
                .body("series[1].measuredAt", equalTo("2026-12-29T08:20"));

        given()
                .auth().oauth2(doctorToken)
                .when()
                .get("/api/patients/patient-1/analytics")
                .then()
                .statusCode(200);

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .get("/api/patients/patient-1/analytics")
                .then()
                .statusCode(403);

        given()
                .auth().oauth2(patient2Token)
                .when()
                .get("/api/patients/patient-1/analytics")
                .then()
                .statusCode(403);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Аналитика врача показывает только прикреплённых пациентов")
    void doctorAnalytics_showsOnlyAttachedPatients() {
        createMeasurement(patientToken, "2026-12-29T08:20", 97, 78, 16, 430, 2)
                .statusCode(201);
        createMeasurementForPatient(
                "patient-2", patient2Token,
                "2026-12-29T09:00", 89, 128, 28, 180, 8
        ).statusCode(201);

        given()
                .auth().oauth2(doctorToken)
                .when()
                .get("/api/doctors/doctor-1/analytics")
                .then()
                .statusCode(200)
                .body("patientsCount", equalTo(2))
                .body("totalMeasurements", equalTo(1))
                .body("patients", hasSize(2))
                .body("patients[0].patientId", equalTo("patient-1"))
                .body("patients[0].latestRiskLevel", equalTo("NORMAL"))
                .body("patients[0].unacknowledgedAlerts", equalTo(0))
                .body("patients[1].patientId", equalTo("patient-3"))
                .body("patients[1].fullName", equalTo("Ольга Кузнецова"))
                .body("patients[1].latestRiskLevel", equalTo("NO_DATA"))
                .body("alerts.unacknowledged", equalTo(0));

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .get("/api/doctors/doctor-2/analytics")
                .then()
                .statusCode(200)
                .body("patientsCount", equalTo(1))
                .body("patients[0].patientId", equalTo("patient-2"))
                .body("patients[0].latestRiskLevel", equalTo("CRITICAL"))
                .body("patients[0].unacknowledgedAlerts", equalTo(1))
                .body("riskSummary.critical", equalTo(1))
                .body("alerts.unacknowledged", equalTo(1))
                .body("totalMeasurements", greaterThanOrEqualTo(1));

        given()
                .auth().oauth2(doctorToken)
                .when()
                .get("/api/doctors/doctor-2/analytics")
                .then()
                .statusCode(403)
                .body("error", equalTo("FORBIDDEN"));

        given()
                .auth().oauth2(patientToken)
                .when()
                .get("/api/doctors/doctor-1/analytics")
                .then()
                .statusCode(403);
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("ИИ предлагает предварительный план по критичной динамике")
    void treatmentPlanPreview_buildsPreliminaryPlan() {
        createMeasurement(patientToken, "2026-12-23T08:30", 97, 78, 16, 430, 2)
                .statusCode(201);
        createMeasurement(patientToken, "2026-12-29T10:20", 89, 128, 28, 180, 8)
                .statusCode(201);

        given()
                .auth().oauth2(patientToken)
                .when()
                .post("/api/patients/patient-1/treatment-plan/preview")
                .then()
                .statusCode(200)
                .body("patientId", equalTo("patient-1"))
                .body("generatedAt", notNullValue())
                .body("dynamics.trend", equalTo("WORSENING"))
                .body("preliminaryPlan.status", equalTo("PRELIMINARY"))
                .body("preliminaryPlan.riskLevel", equalTo("CRITICAL"))
                .body("preliminaryPlan.controlLevel", equalTo("UNCONTROLLED"))
                .body("preliminaryPlan.controlStatus",
                        equalTo("Неконтролируемая"))
                .body("preliminaryPlan.requiresDoctorApproval", equalTo(true))
                .body("preliminaryPlan.disclaimer",
                        containsString("не является"))
                .body("preliminaryPlan.recommendedActions",
                        not(empty()))
                .body("preliminaryPlan.medicationConsiderations",
                        not(empty()));

        given()
                .auth().oauth2(doctorToken)
                .when()
                .post("/api/patients/patient-1/treatment-plan/preview")
                .then()
                .statusCode(200)
                .body("preliminaryPlan.riskLevel", equalTo("CRITICAL"));

        given()
                .auth().oauth2(doctor2Token)
                .when()
                .post("/api/patients/patient-1/treatment-plan/preview")
                .then()
                .statusCode(403);

        server.reset();
        String freshPatientToken = login(DemoApiServer.DEMO_EMAIL);
        given()
                .auth().oauth2(freshPatientToken)
                .when()
                .post("/api/patients/patient-1/treatment-plan/preview")
                .then()
                .statusCode(409)
                .body("error", equalTo("INSUFFICIENT_DATA"));
    }

    private static ValidatableResponse createMeasurement(
            String token,
            String measuredAt,
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        return createMeasurementForPatient(
                "patient-1", token, measuredAt, spo2, heartRate,
                respiratoryRate, peakFlow, symptomScore
        );
    }

    private static ValidatableResponse createMeasurementForPatient(
            String patientId,
            String token,
            String measuredAt,
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(measurementBody(
                        measuredAt, spo2, heartRate, respiratoryRate,
                        peakFlow, symptomScore
                ))
                .when()
                .post("/api/patients/" + patientId + "/measurements")
                .then();
    }

    private static Map<String, Object> measurementBody(
            String measuredAt,
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("measuredAt", measuredAt);
        body.put("spo2", spo2);
        body.put("heartRate", heartRate);
        body.put("respiratoryRate", respiratoryRate);
        body.put("peakFlow", peakFlow);
        body.put("symptomScore", symptomScore);
        body.put("note", "Тестовое измерение");
        return body;
    }

    private static String login(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", email,
                        "password", DemoApiServer.DEMO_PASSWORD
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(200)
                .extract()
                .path("token");
    }
}
