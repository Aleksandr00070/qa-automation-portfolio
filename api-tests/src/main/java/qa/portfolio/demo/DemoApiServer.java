package qa.portfolio.demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import qa.portfolio.asthma.AlertNotification;
import qa.portfolio.asthma.AsthmaDynamics;
import qa.portfolio.asthma.AsthmaDynamicsCalculator;
import qa.portfolio.asthma.AsthmaMeasurement;
import qa.portfolio.asthma.AsthmaRepository;
import qa.portfolio.asthma.AsthmaRiskEvaluator;
import qa.portfolio.asthma.ChatMessage;
import qa.portfolio.asthma.MeasurementRequest;
import qa.portfolio.asthma.MeasurementService;
import qa.portfolio.asthma.PatientProfile;
import qa.portfolio.asthma.PreliminaryTreatmentPlan;
import qa.portfolio.asthma.RiskAssessment;
import qa.portfolio.asthma.RiskLevel;
import qa.portfolio.asthma.TreatmentPlanAdvisor;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Самодостаточный учебный REST API «Мобильный доктор — астма».
 * Не использует данные работодателей: врачи, пациенты, показатели,
 * сообщения и планы синтетические (демонстрационная версия).
 */
public final class DemoApiServer implements AutoCloseable {

    public static final String DEMO_EMAIL = "qa.patient@example.com";
    public static final String DEMO_PASSWORD = "DemoPass123!";
    public static final String DEMO_DOCTOR_EMAIL = "qa.doctor@example.com";
    public static final String DEMO_PATIENT_2_EMAIL = "patient2@example.com";
    public static final String DEMO_DOCTOR_2_EMAIL = "doctor2@example.com";
    public static final String DEMO_PATIENT_3_EMAIL = "patient3@example.com";

    private static final String JSON = "application/json; charset=utf-8";

    private final HttpServer server;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<Long, AppointmentDto> appointments = new ConcurrentHashMap<>();
    private final Map<String, CachedResponse> idempotency = new ConcurrentHashMap<>();
    private final Map<Long, AsthmaMeasurement> measurements = new ConcurrentHashMap<>();
    private final Map<Long, AlertNotification> alerts = new ConcurrentHashMap<>();
    private final Map<Long, ChatMessage> chatMessages = new ConcurrentHashMap<>();
    private final Map<String, PatientProfile> patients = new LinkedHashMap<>();
    private final Map<String, DoctorProfile> doctors = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);
    private final AtomicLong measurementSequence = new AtomicLong(0);
    private final AtomicLong alertSequence = new AtomicLong(0);
    private final AtomicLong chatSequence = new AtomicLong(0);

    private final AsthmaRiskEvaluator riskEvaluator = new AsthmaRiskEvaluator();
    private final AsthmaDynamicsCalculator dynamicsCalculator =
            new AsthmaDynamicsCalculator();
    private final TreatmentPlanAdvisor planAdvisor =
            new TreatmentPlanAdvisor(riskEvaluator, dynamicsCalculator);
    private final MeasurementService measurementService;

    public DemoApiServer() throws IOException {
        this("127.0.0.1", 0);
    }

    public DemoApiServer(String host, int port) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(host, port), 0);
        this.server.createContext("/api", this::handle);
        patients.put("patient-1", new PatientProfile(
                "patient-1", "Иван Петров", DEMO_EMAIL, "doctor-1",
                480, "ИГКС"
        ));
        patients.put("patient-2", new PatientProfile(
                "patient-2", "Мария Иванова", DEMO_PATIENT_2_EMAIL, "doctor-2",
                420, "ИГКС + ДДБА"
        ));
        patients.put("patient-3", new PatientProfile(
                "patient-3", "Ольга Кузнецова", DEMO_PATIENT_3_EMAIL, "doctor-1",
                430, "ИГКС"
        ));
        doctors.put("doctor-1", new DoctorProfile(
                "doctor-1", "Иванов И.И.", DEMO_DOCTOR_EMAIL, "Пульмонолог"
        ));
        doctors.put("doctor-2", new DoctorProfile(
                "doctor-2", "Петрова А.С.", DEMO_DOCTOR_2_EMAIL, "Пульмонолог"
        ));
        AsthmaRepository repository = new AsthmaRepository() {
            @Override
            public AsthmaMeasurement save(AsthmaMeasurement measurement) {
                measurements.put(measurement.id(), measurement);
                return measurement;
            }

            @Override
            public List<AsthmaMeasurement> findByPatientId(String patientId) {
                List<AsthmaMeasurement> result = new ArrayList<>();
                for (AsthmaMeasurement measurement : measurements.values()) {
                    if (measurement.patientId().equals(patientId)) {
                        result.add(measurement);
                    }
                }
                return result;
            }
        };
        this.measurementService = new MeasurementService(
                repository, this::createAlert, riskEvaluator
        );
        seedDemoData();
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + port();
    }

    public synchronized void reset() {
        sessions.clear();
        appointments.clear();
        idempotency.clear();
        measurements.clear();
        alerts.clear();
        chatMessages.clear();
        sequence.set(0);
        measurementSequence.set(0);
        alertSequence.set(0);
        chatSequence.set(0);
    }

    @Override
    public void close() {
        stop();
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        DemoApiServer server = new DemoApiServer("127.0.0.1", port);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        System.out.println("Demo API started at " + server.baseUrl());
        System.out.println("Demo patient: " + DEMO_EMAIL + " / " + DEMO_PASSWORD);
        System.out.println("Demo doctor: " + DEMO_DOCTOR_EMAIL + " / " + DEMO_PASSWORD);
        new CountDownLatch(1).await();
    }

    public record AppointmentDto(
            long id,
            String doctorId,
            String slot,
            String patientName,
            String patientEmail,
            String status
    ) {
    }

    private record DoctorProfile(
            String id,
            String fullName,
            String email,
            String specialty
    ) {
    }

    private record Session(
            String userId,
            String role,
            String email,
            String fullName
    ) {
    }

    private record CachedResponse(int status, String body, String location) {
    }

    private void seedDemoData() {
        PatientProfile patient = patients.get("patient-1");
        measurementService.record(
                measurementSequence.incrementAndGet(), patient,
                new MeasurementRequest(
                        "2026-12-23T08:30", 97, 78, 16, 430, 2,
                        "Утро, самочувствие хорошее"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patient,
                new MeasurementRequest(
                        "2026-12-25T08:40", 95, 88, 18, 350, 4,
                        "Небольшая одышка при подъёме по лестнице"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patient,
                new MeasurementRequest(
                        "2026-12-27T09:00", 96, 82, 17, 390, 3,
                        "Состояние стабильное"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patient,
                new MeasurementRequest(
                        "2026-12-29T08:20", 95, 86, 18, 370, 4,
                        "Сухой кашель вечером"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patients.get("patient-2"),
                new MeasurementRequest(
                        "2026-12-28T09:00", 97, 76, 16, 400, 1,
                        "Показатели в норме"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patients.get("patient-3"),
                new MeasurementRequest(
                        "2026-12-24T08:10", 97, 76, 16, 400, 1,
                        "Показатели в норме"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patients.get("patient-3"),
                new MeasurementRequest(
                        "2026-12-27T08:15", 97, 74, 16, 410, 1,
                        "Показатели в норме"
                )
        );
        measurementService.record(
                measurementSequence.incrementAndGet(), patients.get("patient-3"),
                new MeasurementRequest(
                        "2026-12-29T08:05", 97, 75, 15, 415, 1,
                        "Показатели в норме"
                )
        );
        chatMessages.put(1L, new ChatMessage(
                1L, "doctor-1", "patient-1", "DOCTOR", "doctor-1",
                "Здравствуйте! Как самочувствие? Продолжайте заполнять "
                        + "дневник показателей.",
                "2026-12-28T10:15"
        ));
        chatMessages.put(2L, new ChatMessage(
                2L, "doctor-1", "patient-1", "PATIENT", "patient-1",
                "Здравствуйте! Сатурация 95–97%, небольшая одышка при "
                        + "нагрузке.",
                "2026-12-28T10:20"
        ));
        chatSequence.set(2);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            route(exchange);
        } catch (JsonProcessingException exc) {
            sendError(exchange, 400, "INVALID_JSON",
                    "Некорректный JSON в теле запроса");
        } catch (IllegalArgumentException exc) {
            sendError(exchange, 400, "VALIDATION_ERROR", exc.getMessage());
        } catch (Exception exc) {
            sendError(exchange, 500, "INTERNAL_ERROR",
                    "Внутренняя ошибка демо-сервера");
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if ("GET".equals(method) && "/api/health".equals(path)) {
            sendJson(exchange, 200, Map.of(
                    "status", "UP",
                    "service", "mobile-doctor-asthma-demo"
            ));
            return;
        }
        if ("POST".equals(method) && "/api/auth/login".equals(path)) {
            handleLogin(exchange);
            return;
        }
        if ("/api/appointments".equals(path)
                || path.startsWith("/api/appointments/")) {
            routeAppointments(exchange, method, path);
            return;
        }
        if ("/api/chat/messages".equals(path)) {
            Session session = authenticate(exchange);
            if (session == null) {
                unauthorized(exchange);
                return;
            }
            if ("GET".equals(method)) {
                handleChatList(exchange, session);
                return;
            }
            if ("POST".equals(method)) {
                handleChatSend(exchange, session);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        if (path.startsWith("/api/patients/")) {
            Session session = authenticate(exchange);
            if (session == null) {
                unauthorized(exchange);
                return;
            }
            routePatients(exchange, method, path, session);
            return;
        }
        if (path.startsWith("/api/doctors/")) {
            Session session = authenticate(exchange);
            if (session == null) {
                unauthorized(exchange);
                return;
            }
            routeDoctors(exchange, method, path, session);
            return;
        }
        sendError(exchange, 404, "NOT_FOUND", "Маршрут не найден");
    }

    private void routeAppointments(
            HttpExchange exchange,
            String method,
            String path
    ) throws IOException {
        if (authenticate(exchange) == null) {
            unauthorized(exchange);
            return;
        }
        if ("/api/appointments".equals(path)) {
            if ("GET".equals(method)) {
                handleList(exchange);
                return;
            }
            if ("POST".equals(method)) {
                handleCreate(exchange);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        String rawId = path.substring("/api/appointments/".length());
        long id;
        try {
            id = Long.parseLong(rawId);
        } catch (NumberFormatException exc) {
            sendError(exchange, 400, "INVALID_ID", "ID записи должен быть числом");
            return;
        }
        if ("GET".equals(method)) {
            handleGet(exchange, id);
            return;
        }
        if ("DELETE".equals(method)) {
            handleDelete(exchange, id);
            return;
        }
        sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                "Метод не поддерживается");
    }

    private void routePatients(
            HttpExchange exchange,
            String method,
            String path,
            Session session
    ) throws IOException {
        String[] parts = path.split("/");
        if (parts.length < 5) {
            sendError(exchange, 404, "NOT_FOUND", "Маршрут не найден");
            return;
        }
        String patientId = parts[3];
        String action = parts[4];
        PatientProfile patient = patients.get(patientId);
        if (patient == null) {
            sendError(exchange, 404, "NOT_FOUND", "Пациент не найден");
            return;
        }
        if (!canAccessPatient(session, patient)) {
            sendError(exchange, 403, "FORBIDDEN", "Нет доступа к пациенту");
            return;
        }
        if ("measurements".equals(action) && parts.length == 5) {
            if ("GET".equals(method)) {
                handleMeasurementList(exchange, patient);
                return;
            }
            if ("POST".equals(method)) {
                if (!"PATIENT".equals(session.role())
                        || !session.userId().equals(patient.id())) {
                    sendError(exchange, 403, "FORBIDDEN",
                            "Добавлять измерения может только сам пациент");
                    return;
                }
                handleMeasurementCreate(exchange, patient);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        if ("analytics".equals(action) && parts.length == 5) {
            if ("GET".equals(method)) {
                handlePatientAnalytics(exchange, patient);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        if ("treatment-plan".equals(action) && parts.length == 6
                && "preview".equals(parts[5])) {
            if ("POST".equals(method)) {
                handleTreatmentPlan(exchange, patient);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        sendError(exchange, 404, "NOT_FOUND", "Маршрут не найден");
    }

    private void routeDoctors(
            HttpExchange exchange,
            String method,
            String path,
            Session session
    ) throws IOException {
        String[] parts = path.split("/");
        if (parts.length < 5) {
            sendError(exchange, 404, "NOT_FOUND", "Маршрут не найден");
            return;
        }
        String doctorId = parts[3];
        if (!"DOCTOR".equals(session.role())
                || !session.userId().equals(doctorId)) {
            sendError(exchange, 403, "FORBIDDEN", "Нет доступа к данным врача");
            return;
        }
        DoctorProfile doctor = doctors.get(doctorId);
        if (doctor == null) {
            sendError(exchange, 404, "NOT_FOUND", "Врач не найден");
            return;
        }
        String action = parts[4];
        if ("analytics".equals(action) && parts.length == 5) {
            if ("GET".equals(method)) {
                handleDoctorAnalytics(exchange, doctor);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        if ("alerts".equals(action) && parts.length == 5) {
            if ("GET".equals(method)) {
                handleAlertsList(exchange, doctorId);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        if ("alerts".equals(action) && parts.length == 7
                && "acknowledge".equals(parts[6])) {
            if ("POST".equals(method)) {
                long alertId;
                try {
                    alertId = Long.parseLong(parts[5]);
                } catch (NumberFormatException exc) {
                    sendError(exchange, 400, "INVALID_ID",
                            "ID уведомления должен быть числом");
                    return;
                }
                handleAlertAcknowledge(exchange, doctorId, alertId);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                    "Метод не поддерживается");
            return;
        }
        sendError(exchange, 404, "NOT_FOUND", "Маршрут не найден");
    }

    private synchronized void handleLogin(HttpExchange exchange) throws IOException {
        JsonNode body = readJson(exchange);
        String email = text(body, "email");
        String password = text(body, "password");
        if (email.isBlank() || password.isBlank()) {
            throw new IllegalArgumentException("Укажите email и пароль");
        }
        if (!DEMO_PASSWORD.equals(password)) {
            sendError(exchange, 401, "INVALID_CREDENTIALS",
                    "Неверный email или пароль");
            return;
        }
        Session session = null;
        for (PatientProfile patient : patients.values()) {
            if (patient.email().equalsIgnoreCase(email)) {
                session = new Session(patient.id(), "PATIENT",
                        patient.email(), patient.fullName());
                break;
            }
        }
        if (session == null) {
            for (DoctorProfile doctor : doctors.values()) {
                if (doctor.email().equalsIgnoreCase(email)) {
                    session = new Session(doctor.id(), "DOCTOR",
                            doctor.email(), doctor.fullName());
                    break;
                }
            }
        }
        if (session == null) {
            sendError(exchange, 401, "INVALID_CREDENTIALS",
                    "Неверный email или пароль");
            return;
        }
        String token = "demo-token-" + UUID.randomUUID();
        sessions.put(token, session);
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("email", session.email());
        user.put("userId", session.userId());
        user.put("role", session.role());
        user.put("fullName", session.fullName());
        if ("PATIENT".equals(session.role())) {
            user.put("doctorId", patients.get(session.userId()).doctorId());
        } else {
            user.put("doctorId", session.userId());
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("tokenType", "Bearer");
        response.put("expiresIn", Duration.ofHours(1).toSeconds());
        response.put("user", user);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleChatList(
            HttpExchange exchange,
            Session session
    ) throws IOException {
        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery()
        );
        PatientProfile patient;
        if ("PATIENT".equals(session.role())) {
            String requested = query.get("patientId");
            if (requested != null && !requested.isBlank()
                    && !requested.equals(session.userId())) {
                sendError(exchange, 403, "FORBIDDEN", "Нет доступа к чату");
                return;
            }
            patient = patients.get(session.userId());
        } else {
            String requested = query.get("patientId");
            if (requested == null || requested.isBlank()) {
                sendError(exchange, 400, "VALIDATION_ERROR",
                        "Укажите patientId");
                return;
            }
            patient = patients.get(requested);
            if (patient == null) {
                sendError(exchange, 404, "NOT_FOUND", "Пациент не найден");
                return;
            }
            if (!patient.doctorId().equals(session.userId())) {
                sendError(exchange, 403, "FORBIDDEN", "Нет доступа к чату");
                return;
            }
        }
        List<ChatMessage> items = new ArrayList<>();
        for (ChatMessage message : chatMessages.values()) {
            if (message.patientId().equals(patient.id())
                    && message.doctorId().equals(patient.doctorId())) {
                items.add(message);
            }
        }
        items.sort(Comparator.comparing(ChatMessage::sentAt)
                .thenComparingLong(ChatMessage::id));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("patientId", patient.id());
        response.put("doctorId", patient.doctorId());
        response.put("total", items.size());
        response.put("items", items);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleChatSend(
            HttpExchange exchange,
            Session session
    ) throws IOException {
        JsonNode body = readJson(exchange);
        String messageText = text(body, "text");
        String requestedPatientId = text(body, "patientId");
        PatientProfile patient;
        if ("PATIENT".equals(session.role())) {
            if (!requestedPatientId.isBlank()
                    && !requestedPatientId.equals(session.userId())) {
                sendError(exchange, 403, "FORBIDDEN",
                        "Нельзя отправлять сообщения другому пациенту");
                return;
            }
            patient = patients.get(session.userId());
        } else {
            if (requestedPatientId.isBlank()) {
                sendError(exchange, 400, "VALIDATION_ERROR",
                        "Укажите patientId");
                return;
            }
            patient = patients.get(requestedPatientId);
            if (patient == null) {
                sendError(exchange, 404, "NOT_FOUND", "Пациент не найден");
                return;
            }
            if (!patient.doctorId().equals(session.userId())) {
                sendError(exchange, 403, "FORBIDDEN", "Нет доступа к чату");
                return;
            }
        }
        if (messageText.isBlank()) {
            throw new IllegalArgumentException("Текст сообщения обязателен");
        }
        if (messageText.length() > 1000) {
            throw new IllegalArgumentException(
                    "Текст сообщения не должен превышать 1000 символов"
            );
        }
        ChatMessage created = new ChatMessage(
                chatSequence.incrementAndGet(),
                patient.doctorId(),
                patient.id(),
                session.role(),
                session.userId(),
                messageText,
                nowIso()
        );
        chatMessages.put(created.id(), created);
        sendJson(exchange, 201, created);
    }

    private synchronized void handleMeasurementCreate(
            HttpExchange exchange,
            PatientProfile patient
    ) throws IOException {
        JsonNode body = readJson(exchange);
        MeasurementRequest request = mapper.treeToValue(
                body, MeasurementRequest.class
        );
        long id = measurementSequence.incrementAndGet();
        AsthmaMeasurement saved = measurementService.record(
                id, patient, request
        );
        Map<String, Object> response = measurementToMap(saved);
        response.put("alertCreated", saved.riskLevel() == RiskLevel.CRITICAL);
        sendJson(exchange, 201, response);
    }

    private synchronized void handleMeasurementList(
            HttpExchange exchange,
            PatientProfile patient
    ) throws IOException {
        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery()
        );
        String from = query.get("from");
        String to = query.get("to");
        validateDateBound(from, "from");
        validateDateBound(to, "to");
        int limit = query.containsKey("limit")
                ? parseInt(query.get("limit"), "limit")
                : 100;
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("limit должен быть от 1 до 100");
        }
        List<AsthmaMeasurement> filtered = new ArrayList<>();
        for (AsthmaMeasurement measurement : measurements.values()) {
            if (!measurement.patientId().equals(patient.id())) {
                continue;
            }
            String date = measurement.measuredAt().substring(0, 10);
            if (from != null && !from.isBlank() && date.compareTo(from) < 0) {
                continue;
            }
            if (to != null && !to.isBlank() && date.compareTo(to) > 0) {
                continue;
            }
            filtered.add(measurement);
        }
        filtered.sort(Comparator.comparing(AsthmaMeasurement::measuredAt)
                .thenComparingLong(AsthmaMeasurement::id)
                .reversed());
        List<Map<String, Object>> items = new ArrayList<>();
        for (AsthmaMeasurement measurement
                : filtered.subList(0, Math.min(limit, filtered.size()))) {
            items.add(measurementToMap(measurement));
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("patientId", patient.id());
        response.put("total", filtered.size());
        response.put("items", items);
        sendJson(exchange, 200, response);
    }

    private synchronized void handlePatientAnalytics(
            HttpExchange exchange,
            PatientProfile patient
    ) throws IOException {
        List<AsthmaMeasurement> sorted = AsthmaDynamicsCalculator.sortedByTime(
                measurementsFor(patient.id())
        );
        AsthmaDynamics dynamics = dynamicsCalculator.calculate(sorted);
        AsthmaMeasurement latest = sorted.isEmpty()
                ? null : sorted.get(sorted.size() - 1);
        Map<String, Object> response = patientAnalytics(
                patient, sorted, dynamics, latest
        );
        sendJson(exchange, 200, response);
    }

    private synchronized void handleTreatmentPlan(
            HttpExchange exchange,
            PatientProfile patient
    ) throws IOException {
        List<AsthmaMeasurement> sorted = AsthmaDynamicsCalculator.sortedByTime(
                measurementsFor(patient.id())
        );
        if (sorted.isEmpty()) {
            sendError(exchange, 409, "INSUFFICIENT_DATA",
                    "Добавьте хотя бы одно измерение для расчёта плана");
            return;
        }
        AsthmaDynamics dynamics = dynamicsCalculator.calculate(sorted);
        PreliminaryTreatmentPlan plan = planAdvisor.advise(patient, sorted);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("patientId", patient.id());
        response.put("patientName", patient.fullName());
        response.put("generatedAt", nowIso());
        response.put("dynamics", dynamics);
        response.put("preliminaryPlan", plan);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleDoctorAnalytics(
            HttpExchange exchange,
            DoctorProfile doctor
    ) throws IOException {
        List<PatientProfile> attached = new ArrayList<>();
        for (PatientProfile patient : patients.values()) {
            if (patient.doctorId().equals(doctor.id())) {
                attached.add(patient);
            }
        }
        attached.sort(Comparator.comparing(PatientProfile::id));

        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Integer> patientRiskCounts = new LinkedHashMap<>();
        patientRiskCounts.put("normal", 0);
        patientRiskCounts.put("warning", 0);
        patientRiskCounts.put("critical", 0);
        patientRiskCounts.put("noData", 0);
        int totalMeasurements = 0;
        int unacknowledgedTotal = 0;
        int alertsTotal = 0;

        for (PatientProfile patient : attached) {
            List<AsthmaMeasurement> sorted =
                    AsthmaDynamicsCalculator.sortedByTime(
                            measurementsFor(patient.id())
                    );
            AsthmaMeasurement latest = sorted.isEmpty()
                    ? null : sorted.get(sorted.size() - 1);
            AsthmaDynamics dynamics = dynamicsCalculator.calculate(sorted);
            totalMeasurements += sorted.size();
            int unacknowledged = 0;
            String lastAlertAt = null;
            for (AlertNotification alert : alerts.values()) {
                if (alert.doctorId().equals(doctor.id())
                        && alert.patientId().equals(patient.id())) {
                    alertsTotal++;
                    if (!alert.acknowledged()) {
                        unacknowledged++;
                    }
                    if (lastAlertAt == null
                            || alert.createdAt().compareTo(lastAlertAt) > 0) {
                        lastAlertAt = alert.createdAt();
                    }
                }
            }
            unacknowledgedTotal += unacknowledged;
            String riskLevel = latest == null
                    ? "NO_DATA" : latest.riskLevel().name();
            switch (riskLevel) {
                case "NORMAL" -> patientRiskCounts.merge("normal", 1, Integer::sum);
                case "WARNING" -> patientRiskCounts.merge("warning", 1, Integer::sum);
                case "CRITICAL" -> patientRiskCounts.merge("critical", 1, Integer::sum);
                default -> patientRiskCounts.merge("noData", 1, Integer::sum);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("patientId", patient.id());
            row.put("fullName", patient.fullName());
            row.put("measurementsCount", sorted.size());
            row.put("latestMeasurementAt", latest == null
                    ? null : latest.measuredAt());
            row.put("latestRiskLevel", riskLevel);
            row.put("latestSpo2", latest == null ? null : latest.spo2());
            row.put("latestPeakFlow", latest == null
                    ? null : latest.peakFlow());
            row.put("latestPeakFlowPercentOfBest", latest == null
                    ? null : latest.peakFlowPercentOfBest());
            row.put("peakFlowZone", latest == null
                    ? "NO_DATA" : peakFlowZone(latest.peakFlowPercentOfBest()));
            row.put("trend", dynamics.trend());
            row.put("unacknowledgedAlerts", unacknowledged);
            row.put("lastAlertAt", lastAlertAt);
            rows.add(row);
        }

        Map<String, Object> alertsSummary = new LinkedHashMap<>();
        alertsSummary.put("total", alertsTotal);
        alertsSummary.put("unacknowledged", unacknowledgedTotal);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("doctorId", doctor.id());
        response.put("doctorName", doctor.fullName());
        response.put("patientsCount", attached.size());
        response.put("totalMeasurements", totalMeasurements);
        response.put("alerts", alertsSummary);
        response.put("riskSummary", patientRiskCounts);
        response.put("patients", rows);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleAlertsList(
            HttpExchange exchange,
            String doctorId
    ) throws IOException {
        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery()
        );
        String acknowledgedParam = query.get("acknowledged");
        Boolean acknowledgedFilter = null;
        if (acknowledgedParam != null && !acknowledgedParam.isBlank()) {
            if ("true".equalsIgnoreCase(acknowledgedParam)) {
                acknowledgedFilter = true;
            } else if ("false".equalsIgnoreCase(acknowledgedParam)) {
                acknowledgedFilter = false;
            } else {
                throw new IllegalArgumentException(
                        "acknowledged должен быть true или false"
                );
            }
        }
        List<AlertNotification> items = new ArrayList<>();
        int unacknowledged = 0;
        for (AlertNotification alert : alerts.values()) {
            if (!alert.doctorId().equals(doctorId)) {
                continue;
            }
            if (!alert.acknowledged()) {
                unacknowledged++;
            }
            if (acknowledgedFilter == null
                    || acknowledgedFilter == alert.acknowledged()) {
                items.add(alert);
            }
        }
        items.sort(Comparator.comparing(AlertNotification::createdAt)
                .thenComparingLong(AlertNotification::id)
                .reversed());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("doctorId", doctorId);
        response.put("total", items.size());
        response.put("unacknowledged", unacknowledged);
        response.put("items", items);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleAlertAcknowledge(
            HttpExchange exchange,
            String doctorId,
            long alertId
    ) throws IOException {
        AlertNotification alert = alerts.get(alertId);
        if (alert == null || !alert.doctorId().equals(doctorId)) {
            sendError(exchange, 404, "NOT_FOUND", "Уведомление не найдено");
            return;
        }
        if (!alert.acknowledged()) {
            AlertNotification updated = new AlertNotification(
                    alert.id(),
                    alert.doctorId(),
                    alert.patientId(),
                    alert.patientName(),
                    alert.measurementId(),
                    alert.riskLevel(),
                    alert.message(),
                    alert.createdAt(),
                    true,
                    nowIso()
            );
            alerts.put(updated.id(), updated);
            alert = updated;
        }
        sendJson(exchange, 200, alert);
    }

    private AlertNotification createAlert(
            PatientProfile patient,
            AsthmaMeasurement measurement
    ) {
        long id = alertSequence.incrementAndGet();
        String message = "Критичные показатели пациента "
                + patient.fullName() + ": "
                + String.join("; ", measurement.riskReasons());
        AlertNotification alert = new AlertNotification(
                id,
                patient.doctorId(),
                patient.id(),
                patient.fullName(),
                measurement.id(),
                measurement.riskLevel(),
                message,
                nowIso(),
                false,
                null
        );
        alerts.put(id, alert);
        return alert;
    }

    private Map<String, Object> patientAnalytics(
            PatientProfile patient,
            List<AsthmaMeasurement> sorted,
            AsthmaDynamics dynamics,
            AsthmaMeasurement latest
    ) {
        int count = sorted.size();
        double spo2Sum = 0;
        double hrSum = 0;
        double rrSum = 0;
        double pefSum = 0;
        double symptomSum = 0;
        int normalCount = 0;
        int warningCount = 0;
        int criticalCount = 0;
        List<Map<String, Object>> series = new ArrayList<>();
        for (AsthmaMeasurement measurement : sorted) {
            spo2Sum += measurement.spo2();
            hrSum += measurement.heartRate();
            rrSum += measurement.respiratoryRate();
            pefSum += measurement.peakFlow();
            symptomSum += measurement.symptomScore();
            switch (measurement.riskLevel()) {
                case NORMAL -> normalCount++;
                case WARNING -> warningCount++;
                case CRITICAL -> criticalCount++;
            }
            series.add(measurementToMap(measurement));
        }
        Map<String, Object> averages = new LinkedHashMap<>();
        averages.put("spo2", average(spo2Sum, count));
        averages.put("heartRate", average(hrSum, count));
        averages.put("respiratoryRate", average(rrSum, count));
        averages.put("peakFlow", average(pefSum, count));
        averages.put("symptomScore", average(symptomSum, count));

        Map<String, Object> riskSummary = new LinkedHashMap<>();
        riskSummary.put("normal", normalCount);
        riskSummary.put("warning", warningCount);
        riskSummary.put("critical", criticalCount);
        riskSummary.put("latestRiskLevel",
                latest == null ? "NO_DATA" : latest.riskLevel().name());

        Map<String, Object> peakFlowZone = new LinkedHashMap<>();
        peakFlowZone.put("personalBest", patient.personalBestPeakFlow());
        peakFlowZone.put("percentOfBest", latest == null
                ? 0.0 : latest.peakFlowPercentOfBest());
        peakFlowZone.put("zone", latest == null
                ? "NO_DATA" : peakFlowZone(latest.peakFlowPercentOfBest()));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("patientId", patient.id());
        response.put("patientName", patient.fullName());
        response.put("doctorId", patient.doctorId());
        response.put("measurementsCount", count);
        response.put("latest", latest == null ? null
                : measurementToMap(latest));
        response.put("averages", averages);
        response.put("dynamics", dynamics);
        response.put("riskSummary", riskSummary);
        response.put("peakFlowZone", peakFlowZone);
        response.put("series", series);
        return response;
    }

    private static double average(double sum, int count) {
        if (count == 0) {
            return 0.0;
        }
        return AsthmaRiskEvaluator.round1(sum / count);
    }

    private static String peakFlowZone(double percentOfBest) {
        if (percentOfBest >= 80.0) {
            return "GREEN";
        }
        if (percentOfBest >= 50.0) {
            return "YELLOW";
        }
        return "RED";
    }

    private List<AsthmaMeasurement> measurementsFor(String patientId) {
        List<AsthmaMeasurement> result = new ArrayList<>();
        for (AsthmaMeasurement measurement : measurements.values()) {
            if (measurement.patientId().equals(patientId)) {
                result.add(measurement);
            }
        }
        return result;
    }

    private Map<String, Object> measurementToMap(AsthmaMeasurement measurement) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", measurement.id());
        map.put("patientId", measurement.patientId());
        map.put("measuredAt", measurement.measuredAt());
        map.put("spo2", measurement.spo2());
        map.put("heartRate", measurement.heartRate());
        map.put("respiratoryRate", measurement.respiratoryRate());
        map.put("peakFlow", measurement.peakFlow());
        map.put("symptomScore", measurement.symptomScore());
        map.put("note", measurement.note());
        map.put("peakFlowPercentOfBest",
                measurement.peakFlowPercentOfBest());
        map.put("riskLevel", measurement.riskLevel());
        map.put("riskReasons", measurement.riskReasons());
        return map;
    }

    private static void validateDateBound(String value, String parameter) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new IllegalArgumentException(
                    parameter + " должен быть в формате 2026-12-29"
            );
        }
    }

    private boolean canAccessPatient(Session session, PatientProfile patient) {
        if ("PATIENT".equals(session.role())) {
            return session.userId().equals(patient.id());
        }
        if ("DOCTOR".equals(session.role())) {
            return session.userId().equals(patient.doctorId());
        }
        return false;
    }

    private Session authenticate(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        return sessions.get(header.substring("Bearer ".length()).trim());
    }

    private static void unauthorized(HttpExchange exchange) {
        sendError(exchange, 401, "INVALID_TOKEN", "Требуется авторизация");
    }

    private static String nowIso() {
        return LocalDateTime.now().withNano(0).toString();
    }

    private synchronized void handleList(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
        int page = parseInt(query.getOrDefault("page", "1"), "page");
        int size = parseInt(query.getOrDefault("size", "10"), "size");
        if (page < 1) {
            throw new IllegalArgumentException("page должен быть >= 1");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size должен быть от 1 до 100");
        }
        String doctorId = query.get("doctorId");
        String date = query.get("date");

        List<AppointmentDto> filtered = new ArrayList<>();
        for (AppointmentDto appointment : appointments.values()) {
            if (doctorId != null && !doctorId.isBlank()
                    && !doctorId.equals(appointment.doctorId())) {
                continue;
            }
            if (date != null && !date.isBlank()
                    && !appointment.slot().startsWith(date)) {
                continue;
            }
            filtered.add(appointment);
        }
        filtered.sort(Comparator.comparing(AppointmentDto::slot)
                .thenComparingLong(AppointmentDto::id));
        int total = filtered.size();
        int from = Math.min((page - 1) * size, total);
        int to = Math.min(from + size, total);
        List<AppointmentDto> items = filtered.subList(from, to);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("page", page);
        response.put("size", size);
        response.put("total", total);
        response.put("items", items);
        sendJson(exchange, 200, response);
    }

    private synchronized void handleCreate(HttpExchange exchange) throws IOException {
        String idemKey = exchange.getRequestHeaders().getFirst("Idempotency-Key");
        if (idemKey != null && !idemKey.isBlank()) {
            CachedResponse cached = idempotency.get(idemKey);
            if (cached != null) {
                sendCached(exchange, cached);
                return;
            }
        }
        JsonNode body = readJson(exchange);
        String doctorId = text(body, "doctorId");
        String slot = text(body, "slot");
        String patientName = text(body, "patientName");
        String patientEmail = text(body, "patientEmail");
        if (doctorId.isBlank() || slot.isBlank()
                || patientName.isBlank() || patientEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Обязательны поля doctorId, slot, patientName, patientEmail"
            );
        }
        if (!slot.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}")) {
            throw new IllegalArgumentException(
                    "slot должен быть в формате 2026-12-30T10:00"
            );
        }
        if (!patientEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Некорректный email пациента");
        }
        boolean busy = appointments.values().stream().anyMatch(
                existing -> existing.doctorId().equals(doctorId)
                        && existing.slot().equals(slot)
        );
        if (busy) {
            sendError(exchange, 409, "SLOT_ALREADY_BOOKED", "Слот уже занят");
            return;
        }

        AppointmentDto created = new AppointmentDto(
                sequence.incrementAndGet(),
                doctorId,
                slot,
                patientName,
                patientEmail,
                "BOOKED"
        );
        appointments.put(created.id(), created);
        String location = "/api/appointments/" + created.id();
        String responseBody = mapper.writeValueAsString(created);
        if (idemKey != null && !idemKey.isBlank()) {
            idempotency.put(idemKey, new CachedResponse(201, responseBody, location));
        }
        exchange.getResponseHeaders().set("Location", location);
        sendJsonString(exchange, 201, responseBody);
    }

    private synchronized void handleGet(HttpExchange exchange, long id) throws IOException {
        AppointmentDto appointment = appointments.get(id);
        if (appointment == null) {
            sendError(exchange, 404, "NOT_FOUND", "Запись не найдена");
            return;
        }
        sendJson(exchange, 200, appointment);
    }

    private synchronized void handleDelete(HttpExchange exchange, long id) throws IOException {
        AppointmentDto removed = appointments.remove(id);
        if (removed == null) {
            sendError(exchange, 404, "NOT_FOUND", "Запись не найдена");
            return;
        }
        exchange.getResponseHeaders().set("Content-Type", JSON);
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private JsonNode readJson(HttpExchange exchange) throws IOException {
        byte[] raw = exchange.getRequestBody().readAllBytes();
        if (raw.length == 0) {
            throw new IllegalArgumentException("Тело запроса обязательно");
        }
        JsonNode node = mapper.readTree(raw);
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("Ожидается JSON-объект");
        }
        return node;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.asText().trim() : "";
    }

    private static int parseInt(String value, String parameter) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exc) {
            throw new IllegalArgumentException(
                    "Параметр " + parameter + " должен быть числом"
            );
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> result = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return result;
        }
        for (String part : rawQuery.split("&")) {
            int separator = part.indexOf('=');
            String key = separator >= 0 ? part.substring(0, separator) : part;
            String value = separator >= 0 ? part.substring(separator + 1) : "";
            result.put(
                    URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(value, StandardCharsets.UTF_8)
            );
        }
        return result;
    }

    private void sendCached(HttpExchange exchange, CachedResponse cached)
            throws IOException {
        if (cached.location() != null) {
            exchange.getResponseHeaders().set("Location", cached.location());
        }
        sendJsonString(exchange, cached.status(), cached.body());
    }

    private static void sendError(
            HttpExchange exchange,
            int status,
            String code,
            String message
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        try {
            sendJsonStatic(exchange, status, body);
        } catch (IOException ignored) {
            exchange.close();
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object body)
            throws IOException {
        sendJsonString(exchange, status, mapper.writeValueAsString(body));
    }

    private static void sendJsonStatic(
            HttpExchange exchange,
            int status,
            Object body
    ) throws IOException {
        String json = new ObjectMapper().writeValueAsString(body);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", JSON);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private void sendJsonString(
            HttpExchange exchange,
            int status,
            String json
    ) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", JSON);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
