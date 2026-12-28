package qa.portfolio.service;

public record Appointment(
        long id,
        String doctorId,
        String slot,
        String patientName,
        String patientEmail,
        String status
) {
}
