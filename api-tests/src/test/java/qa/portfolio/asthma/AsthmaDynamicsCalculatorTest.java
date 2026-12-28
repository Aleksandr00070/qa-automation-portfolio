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
@Story("AsthmaDynamicsCalculator: расчёт динамики показателей")
class AsthmaDynamicsCalculatorTest {

    private final AsthmaDynamicsCalculator calculator =
            new AsthmaDynamicsCalculator();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Ухудшение SpO2, ПСВ и симптомов даёт WORSENING")
    void worseningMeasurements_returnWorsening() {
        AsthmaDynamics result = calculator.calculate(List.of(
                measurement(1, "2026-12-23T08:30", 97, 78, 16, 430, 2),
                measurement(2, "2026-12-29T08:20", 95, 86, 18, 370, 4)
        ));

        assertThat(result.trend()).isEqualTo("WORSENING");
        assertThat(result.dataPoints()).isEqualTo(2);
        assertThat(result.spo2Change()).isEqualTo(-2.0);
        assertThat(result.peakFlowChange()).isEqualTo(-60.0);
        assertThat(result.peakFlowPercentChange()).isEqualTo(-14.0);
        assertThat(result.symptomScoreChange()).isEqualTo(2.0);
        assertThat(result.summary()).contains("Отрицательная динамика");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Улучшение показателей даёт IMPROVING")
    void improvingMeasurements_returnImproving() {
        AsthmaDynamics result = calculator.calculate(List.of(
                measurement(1, "2026-12-20T09:00", 93, 108, 22, 300, 6),
                measurement(2, "2026-12-29T09:00", 97, 78, 16, 430, 2)
        ));

        assertThat(result.trend()).isEqualTo("IMPROVING");
        assertThat(result.spo2Change()).isEqualTo(4.0);
        assertThat(result.peakFlowPercentChange()).isEqualTo(43.3);
        assertThat(result.summary()).contains("Положительная динамика");
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Незначительные изменения дают STABLE")
    void minorChanges_returnStable() {
        AsthmaDynamics result = calculator.calculate(List.of(
                measurement(1, "2026-12-28T09:00", 97, 78, 16, 430, 2),
                measurement(2, "2026-12-29T09:00", 97, 79, 16, 425, 2)
        ));

        assertThat(result.trend()).isEqualTo("STABLE");
        assertThat(result.summary()).isEqualTo(
                "Показатели стабильны без значимой динамики"
        );
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Менее двух измерений — INSUFFICIENT_DATA")
    void fewerThanTwoMeasurements_returnInsufficientData() {
        assertThat(calculator.calculate(List.of()).trend())
                .isEqualTo("INSUFFICIENT_DATA");
        assertThat(calculator.calculate(List.of(
                measurement(1, "2026-12-29T09:00", 97, 78, 16, 430, 2)
        )).trend()).isEqualTo("INSUFFICIENT_DATA");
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
                id, "patient-1", measuredAt,
                spo2, heartRate, respiratoryRate, peakFlow, symptomScore,
                "", 0, RiskLevel.NORMAL, List.of()
        );
    }
}
