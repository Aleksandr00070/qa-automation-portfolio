package qa.portfolio.asthma;

import java.util.List;

/**
 * Измерение дневника астмы с рассчитанным риском.
 */
public record AsthmaMeasurement(
        long id,
        String patientId,
        String measuredAt,
        int spo2,
        int heartRate,
        int respiratoryRate,
        int peakFlow,
        int symptomScore,
        String note,
        double peakFlowPercentOfBest,
        RiskLevel riskLevel,
        List<String> riskReasons
) {
}
