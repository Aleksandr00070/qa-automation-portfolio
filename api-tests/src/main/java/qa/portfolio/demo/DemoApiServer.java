package qa.portfolio.demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
 * Самодостаточный учебный REST API для портфолио.
 * Не использует данные работодателей: врачи, пациенты и записи синтетические.
 */
public final class DemoApiServer implements AutoCloseable {

    public static final String DEMO_EMAIL = "qa.patient@example.com";
    public static final String DEMO_PASSWORD = "DemoPass123!";

    private static final String JSON = "application/json; charset=utf-8";

    private final HttpServer server;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Set<String> tokens = ConcurrentHashMap.newKeySet();
    private final Map<Long, AppointmentDto> appointments = new ConcurrentHashMap<>();
    private final Map<String, CachedResponse> idempotency = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    public DemoApiServer() throws IOException {
        this("127.0.0.1", 0);
    }

    public DemoApiServer(String host, int port) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(host, port), 0);
        this.server.createContext("/api", this::handle);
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
        tokens.clear();
        appointments.clear();
        idempotency.clear();
        sequence.set(0);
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
        System.out.println("Demo user: " + DEMO_EMAIL + " / " + DEMO_PASSWORD);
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

    private record CachedResponse(int status, String body, String location) {
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            route(exchange);
        } catch (JsonProcessingException exc) {
            sendError(exchange, 400, "INVALID_JSON", "Некорректный JSON в теле запроса");
        } catch (IllegalArgumentException exc) {
            sendError(exchange, 400, "VALIDATION_ERROR", exc.getMessage());
        } catch (Exception exc) {
            sendError(exchange, 500, "INTERNAL_ERROR", "Внутренняя ошибка демо-сервера");
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if ("GET".equals(method) && "/api/health".equals(path)) {
            sendJson(exchange, 200, Map.of("status", "UP"));
            return;
        }
        if ("POST".equals(method) && "/api/auth/login".equals(path)) {
            handleLogin(exchange);
            return;
        }
        if ("/api/appointments".equals(path)) {
            if (!authorized(exchange)) {
                sendError(exchange, 401, "INVALID_TOKEN", "Требуется авторизация");
                return;
            }
            if ("GET".equals(method)) {
                handleList(exchange);
                return;
            }
            if ("POST".equals(method)) {
                handleCreate(exchange);
                return;
            }
            sendError(exchange, 405, "METHOD_NOT_ALLOWED", "Метод не поддерживается");
            return;
        }
        if (path.startsWith("/api/appointments/")) {
            if (!authorized(exchange)) {
                sendError(exchange, 401, "INVALID_TOKEN", "Требуется авторизация");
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
            sendError(exchange, 405, "METHOD_NOT_ALLOWED", "Метод не поддерживается");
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
        if (!DEMO_EMAIL.equalsIgnoreCase(email) || !DEMO_PASSWORD.equals(password)) {
            sendError(exchange, 401, "INVALID_CREDENTIALS", "Неверный email или пароль");
            return;
        }
        String token = "demo-token-" + UUID.randomUUID();
        tokens.add(token);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("tokenType", "Bearer");
        response.put("expiresIn", Duration.ofHours(1).toSeconds());
        response.put("user", Map.of("email", DEMO_EMAIL));
        sendJson(exchange, 200, response);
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
            sendError(
                    exchange,
                    409,
                    "SLOT_ALREADY_BOOKED",
                    "Слот уже занят"
            );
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

    private boolean authorized(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return false;
        }
        return tokens.contains(header.substring("Bearer ".length()).trim());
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

    private void sendError(
            HttpExchange exchange,
            int status,
            String code,
            String message
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        try {
            sendJson(exchange, status, body);
        } catch (IOException ignored) {
            exchange.close();
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object body)
            throws IOException {
        sendJsonString(exchange, status, mapper.writeValueAsString(body));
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
