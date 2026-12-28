package qa.portfolio.asthma;

/**
 * Сервис обработки нового измерения: валидация, оценка риска, сохранение
 * и уведомление врача при критичных показателях.
 */
public class MeasurementService {

    private static final String MEASURED_AT_PATTERN =
            "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2})?";

    private final AsthmaRepository repository;
    private final DoctorAlertGateway alerts;
    private final AsthmaRiskEvaluator riskEvaluator;

    public MeasurementService(
            AsthmaRepository repository,
            DoctorAlertGateway alerts,
            AsthmaRiskEvaluator riskEvaluator
    ) {
        this.repository = repository;
        this.alerts = alerts;
        this.riskEvaluator = riskEvaluator;
    }

    public AsthmaMeasurement record(
            long id,
            PatientProfile patient,
            MeasurementRequest request
    ) {
        validate(patient, request);
        RiskAssessment assessment = riskEvaluator.assess(
                patient,
                request.spo2(),
                request.heartRate(),
                request.respiratoryRate(),
                request.peakFlow(),
                request.symptomScore()
        );
        String note = request.note() == null ? "" : request.note().trim();
        AsthmaMeasurement measurement = new AsthmaMeasurement(
                id,
                patient.id(),
                request.measuredAt().trim(),
                request.spo2(),
                request.heartRate(),
                request.respiratoryRate(),
                request.peakFlow(),
                request.symptomScore(),
                note,
                assessment.peakFlowPercentOfBest(),
                assessment.level(),
                assessment.reasons()
        );
        AsthmaMeasurement saved = repository.save(measurement);
        if (saved.riskLevel() == RiskLevel.CRITICAL) {
            alerts.notifyCritical(patient, saved);
        }
        return saved;
    }

    private void validate(PatientProfile patient, MeasurementRequest request) {
        if (patient == null) {
            throw new IllegalArgumentException("Пациент не найден");
        }
        if (request == null) {
            throw new IllegalArgumentException("Данные измерения обязательны");
        }
        if (request.measuredAt() == null || request.measuredAt().isBlank()
                || !request.measuredAt().trim().matches(MEASURED_AT_PATTERN)) {
            throw new IllegalArgumentException(
                    "measuredAt должен быть в формате 2026-12-30T10:00"
            );
        }
        if (request.spo2() == null || request.heartRate() == null
                || request.respiratoryRate() == null
                || request.peakFlow() == null
                || request.symptomScore() == null) {
            throw new IllegalArgumentException(
                    "Обязательны поля spo2, heartRate, respiratoryRate, "
                            + "peakFlow, symptomScore"
            );
        }
        if (request.spo2() < 70 || request.spo2() > 100) {
            throw new IllegalArgumentException("SpO2 должен быть от 70 до 100");
        }
        if (request.heartRate() < 30 || request.heartRate() > 220) {
            throw new IllegalArgumentException(
                    "heartRate должен быть от 30 до 220"
            );
        }
        if (request.respiratoryRate() < 5 || request.respiratoryRate() > 60) {
            throw new IllegalArgumentException(
                    "respiratoryRate должен быть от 5 до 60"
            );
        }
        if (request.peakFlow() < 50 || request.peakFlow() > 800) {
            throw new IllegalArgumentException(
                    "peakFlow должен быть от 50 до 800"
            );
        }
        if (request.symptomScore() < 0 || request.symptomScore() > 10) {
            throw new IllegalArgumentException(
                    "symptomScore должен быть от 0 до 10"
            );
        }
        if (request.note() != null && request.note().trim().length() > 500) {
            throw new IllegalArgumentException(
                    "note не должен превышать 500 символов"
            );
        }
    }
}
