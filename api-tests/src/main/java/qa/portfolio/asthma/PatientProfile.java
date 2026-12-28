package qa.portfolio.asthma;

/**
 * Профиль пациента с бронхиальной астмой (синтетические данные).
 */
public record PatientProfile(
        String id,
        String fullName,
        String email,
        String doctorId,
        int personalBestPeakFlow,
        String controllerTherapy
) {
}
