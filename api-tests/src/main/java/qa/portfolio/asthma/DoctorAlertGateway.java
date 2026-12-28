package qa.portfolio.asthma;

/**
 * Канал уведомления лечащего врача о критичных показателях пациента.
 */
public interface DoctorAlertGateway {

    AlertNotification notifyCritical(
            PatientProfile patient,
            AsthmaMeasurement measurement
    );
}
