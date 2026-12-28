package qa.portfolio.asthma;

import java.util.List;

/**
 * Предварительный план, который ИИ-ассистент формирует по демо-правилам
 * клинических рекомендаций. Требует обязательного подтверждения врачом.
 */
public record PreliminaryTreatmentPlan(
        String status,
        RiskLevel riskLevel,
        String controlLevel,
        String controlStatus,
        String summary,
        List<String> recommendedActions,
        List<String> medicationConsiderations,
        List<String> monitoringPlan,
        List<String> redFlags,
        String guidelineBasis,
        String disclaimer,
        boolean requiresDoctorApproval,
        String source
) {
}
