package qa.portfolio.asthma;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Epic("QA Automation Portfolio")
@Feature("Unit tests")
@Story("TreatmentPlanAdvisor: предварительный план ИИ по динамике")
class TreatmentPlanAdvisorTest {

    private static final PatientProfile PATIENT = new PatientProfile(
            "patient-1", "Иван Петров", "qa.patient@example.com",
            "doctor-1", 480, "ИГКС"
    );

    private final AsthmaRiskEvaluator riskEvaluator =
            new AsthmaRiskEvaluator();
    private final TreatmentPlanAdvisor advisor = new TreatmentPlanAdvisor(
            riskEvaluator, new AsthmaDynamicsCalculator()
    );

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичные показатели дают срочный предварительный план")
    void criticalLatest_proposesUrgentPlan() {
        PreliminaryTreatmentPlan plan = advisor.advise(PATIENT, List.of(
                measurement(1, "2026-12-23T08:30", 97, 78, 16, 430, 2),
                measurement(2, "2026-12-29T10:20", 89, 128, 28, 180, 8)
        ));

        assertThat(plan.status()).isEqualTo("PRELIMINARY");
        assertThat(plan.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(plan.controlLevel()).isEqualTo("UNCONTROLLED");
        assertThat(plan.controlStatus()).isEqualTo("Неконтролируемая");
        assertThat(plan.requiresDoctorApproval()).isTrue();
        assertThat(plan.disclaimer()).contains("не является");
        assertThat(plan.summary()).contains("критичные показатели");
        assertThat(plan.recommendedActions())
                .anyMatch(action -> action.contains("Немедленно"));
        assertThat(plan.medicationConsiderations())
                .anyMatch(item -> item.contains("Экстренная"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Предупреждение и отрицательная динамика дают частичный контроль")
    void warningWithWorsening_proposesStepUpDiscussion() {
        PreliminaryTreatmentPlan plan = advisor.advise(PATIENT, List.of(
                measurement(1, "2026-12-23T08:30", 97, 78, 16, 430, 2),
                measurement(2, "2026-12-29T08:20", 95, 86, 18, 370, 4)
        ));

        assertThat(plan.riskLevel()).isEqualTo(RiskLevel.WARNING);
        assertThat(plan.controlLevel()).isEqualTo("PARTIAL");
        assertThat(plan.controlStatus()).isEqualTo("Частично контролируемая");
        assertThat(plan.recommendedActions())
                .anyMatch(action -> action.contains("Обсудить с врачом"))
                .anyMatch(action -> action.contains("Связаться с лечащим врачом"));
        assertThat(plan.medicationConsiderations())
                .anyMatch(item -> item.contains("step-up"));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Контролируемое течение и улучшение — продолжить терапию")
    void controlledImproving_continuesTherapy() {
        PreliminaryTreatmentPlan plan = advisor.advise(PATIENT, List.of(
                measurement(1, "2026-12-20T09:00", 94, 102, 20, 330, 5),
                measurement(2, "2026-12-29T09:00", 98, 76, 16, 450, 1)
        ));

        assertThat(plan.riskLevel()).isEqualTo(RiskLevel.NORMAL);
        assertThat(plan.controlLevel()).isEqualTo("CONTROLLED");
        assertThat(plan.controlStatus()).isEqualTo("Контролируемая");
        assertThat(plan.summary()).contains("Контролируемое течение");
        assertThat(plan.recommendedActions())
                .anyMatch(action -> action.contains("динамика положительная"));
        assertThat(plan.medicationConsiderations())
                .anyMatch(item -> item.contains("Продолжить текущую базисную"));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Без измерений план не строится")
    void noMeasurements_throwsInsufficientData() {
        assertThatThrownBy(() -> advisor.advise(PATIENT, new ArrayList<>()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Недостаточно измерений");
    }

    private static AsthmaMeasurement measurement(
            long id,
            String measuredAt,
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        return new AsthmaMeasurement(
                id, PATIENT.id(), measuredAt,
                spo2, heartRate, respiratoryRate, peakFlow, symptomScore,
                "", 0, RiskLevel.NORMAL, List.of()
        );
    }
}
