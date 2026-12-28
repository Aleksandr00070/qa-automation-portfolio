package qa.portfolio.service;

/**
 * Доменная логика записи на приём: валидация, проверка занятости слота
 * и отправка подтверждения. Пример для unit-тестов с Mockito.
 */
public class AppointmentService {

    private final AppointmentRepository repository;
    private final NotificationGateway notifications;

    public AppointmentService(
            AppointmentRepository repository,
            NotificationGateway notifications
    ) {
        this.repository = repository;
        this.notifications = notifications;
    }

    public Appointment book(AppointmentRequest request) {
        validate(request);
        repository.findByDoctorAndSlot(request.doctorId(), request.slot())
                .ifPresent(existing -> {
                    throw new SlotAlreadyBookedException(
                            request.doctorId(), request.slot()
                    );
                });
        Appointment saved = repository.save(request);
        notifications.sendBookingConfirmation(saved);
        return saved;
    }

    private void validate(AppointmentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Запрос на запись обязателен");
        }
        if (isBlank(request.doctorId())) {
            throw new IllegalArgumentException("Не указан врач");
        }
        if (isBlank(request.slot())) {
            throw new IllegalArgumentException("Не указаны дата и время");
        }
        if (isBlank(request.patientName())) {
            throw new IllegalArgumentException("Не указано имя пациента");
        }
        if (isBlank(request.patientEmail())) {
            throw new IllegalArgumentException("Не указан email пациента");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
