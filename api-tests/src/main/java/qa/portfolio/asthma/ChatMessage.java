package qa.portfolio.asthma;

/**
 * Сообщение встроенного чата между пациентом и его врачом.
 */
public record ChatMessage(
        long id,
        String doctorId,
        String patientId,
        String senderRole,
        String senderId,
        String text,
        String sentAt
) {
}
