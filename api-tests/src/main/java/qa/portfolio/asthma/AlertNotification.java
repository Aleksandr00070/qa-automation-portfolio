package qa.portfolio.asthma;

/**
 * Уведомление врача о критичных показателях прикреплённого пациента.
 */
public record AlertNotification(
        long id,
        String doctorId,
        String patientId,
        String patientName,
        long measurementId,
        RiskLevel riskLevel,
        String message,
        String createdAt,
        boolean acknowledged,
        String acknowledgedAt
) {
}
