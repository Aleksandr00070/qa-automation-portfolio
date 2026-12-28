package qa.portfolio.asthma;

import java.util.List;

public interface AsthmaRepository {

    AsthmaMeasurement save(AsthmaMeasurement measurement);

    List<AsthmaMeasurement> findByPatientId(String patientId);
}
