package qa.portfolio.service;

import java.util.Optional;

public interface AppointmentRepository {

    Optional<Appointment> findByDoctorAndSlot(String doctorId, String slot);

    Appointment save(AppointmentRequest request);
}
