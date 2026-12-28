package qa.portfolio.service;

public record AppointmentRequest(
        String doctorId,
        String slot,
        String patientName,
        String patientEmail
) {
}
