package qa.portfolio.asthma;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("QA Automation Portfolio")
@Feature("Unit tests")
@Story("AsthmaRiskEvaluator: пороговые значения показателей")
class AsthmaRiskEvaluatorTest {

    private static final PatientProfile PATIENT = new PatientProfile(
            "patient-1", "Иван Петров", "qa.patient@example.com",
            "doctor-1", 480, "ИГКС"
    );

    private final AsthmaRiskEvaluator evaluator = new AsthmaRiskEvaluator();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Нормальные показатели дают NORMAL и процент ПСВ")
    void normalMeasurement_returnsNormal() {
        RiskAssessment result = evaluator.assess(
                PATIENT, measurement(97, 78, 16, 430, 2)
        );

        assertThat(result.level()).isEqualTo(RiskLevel.NORMAL);
        assertThat(result.reasons()).isEmpty();
        assertThat(result.peakFlowPercentOfBest()).isEqualTo(89.6);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Отклонения без критичных значений дают WARNING")
    void warningMeasurement_returnsWarning() {
        RiskAssessment result = evaluator.assess(
                PATIENT, measurement(93, 108, 22, 350, 4)
        );

        assertThat(result.level()).isEqualTo(RiskLevel.WARNING);
        assertThat(result.reasons())
                .anyMatch(reason -> reason.contains("SpO2 93%"))
                .anyMatch(reason -> reason.contains("ЧСС 108"))
                .anyMatch(reason -> reason.contains("ПСВ 350"))
                .anyMatch(reason -> reason.contains("Симптомы 4/10"));
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичные показатели дают CRITICAL и список причин")
    void criticalMeasurement_returnsCritical() {
        RiskAssessment result = evaluator.assess(
                PATIENT, measurement(89, 128, 28, 180, 8)
        );

        assertThat(result.level()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(result.peakFlowPercentOfBest()).isEqualTo(37.5);
        assertThat(result.reasons())
                .hasSize(5)
                .anyMatch(reason -> reason.contains("SpO2 89%"))
                .anyMatch(reason -> reason.contains("ЧСС 128"))
                .anyMatch(reason -> reason.contains("ЧДД 28"))
                .anyMatch(reason -> reason.contains("37.5%"))
                .anyMatch(reason -> reason.contains("Симптомы 8/10"));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Граница SpO2 92% относится к предупреждению, 91% — к критичному")
    void spo2Boundary_isClassifiedCorrectly() {
        assertThat(evaluator.assess(PATIENT, 92, 80, 16, 430, 1).level())
                .isEqualTo(RiskLevel.WARNING);
        assertThat(evaluator.assess(PATIENT, 91, 80, 16, 430, 1).level())
                .isEqualTo(RiskLevel.CRITICAL);
    }

    private static AsthmaMeasurement measurement(
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        return new AsthmaMeasurement(
                1, PATIENT.id(), "2026-12-29T09:00",
                spo2, heartRate, respiratoryRate, peakFlow, symptomScore,
                "", 0, RiskLevel.NORMAL, List.of()
        );
    }
}
