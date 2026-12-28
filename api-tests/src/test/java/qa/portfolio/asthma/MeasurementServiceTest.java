package qa.portfolio.asthma;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Epic("QA Automation Portfolio")
@Feature("Unit tests")
@Story("MeasurementService: валидация, риск и уведомление врача")
@ExtendWith(MockitoExtension.class)
class MeasurementServiceTest {

    private static final PatientProfile PATIENT = new PatientProfile(
            "patient-1", "Иван Петров", "qa.patient@example.com",
            "doctor-1", 480, "ИГКС"
    );

    @Mock
    private AsthmaRepository repository;

    @Mock
    private DoctorAlertGateway alerts;

    private MeasurementService service;

    @BeforeEach
    void setUp() {
        service = new MeasurementService(
                repository, alerts, new AsthmaRiskEvaluator()
        );
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Нормальное измерение сохраняется без уведомления врача")
    void normalMeasurement_savesWithoutAlert() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AsthmaMeasurement result = service.record(
                1L, PATIENT,
                new MeasurementRequest(
                        "2026-12-29T09:00", 97, 78, 16, 430, 2, "Норма"
                )
        );

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.NORMAL);
        assertThat(result.peakFlowPercentOfBest()).isEqualTo(89.6);
        verify(repository).save(result);
        verifyNoInteractions(alerts);
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Критичное измерение сохраняется и уведомляет врача")
    void criticalMeasurement_notifiesDoctor() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AsthmaMeasurement result = service.record(
                2L, PATIENT,
                new MeasurementRequest(
                        "2026-12-29T10:15", 89, 128, 28, 180, 8,
                        "Ухудшение"
                )
        );

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(result.riskReasons()).isNotEmpty();
        ArgumentCaptor<AsthmaMeasurement> saved =
                ArgumentCaptor.forClass(AsthmaMeasurement.class);
        verify(repository).save(saved.capture());
        verify(alerts).notifyCritical(PATIENT, saved.getValue());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Предупреждение сохраняется без критичного уведомления")
    void warningMeasurement_doesNotNotifyDoctor() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AsthmaMeasurement result = service.record(
                3L, PATIENT,
                new MeasurementRequest(
                        "2026-12-29T09:30", 93, 108, 22, 350, 4, ""
                )
        );

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.WARNING);
        verify(repository).save(result);
        verify(alerts, never()).notifyCritical(any(), any());
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Некорректный SpO2 отклоняется до сохранения")
    void invalidSpo2_throwsValidationError() {
        MeasurementRequest request = new MeasurementRequest(
                "2026-12-29T09:00", 150, 78, 16, 430, 2, ""
        );

        assertThatThrownBy(() -> service.record(1L, PATIENT, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("SpO2 должен быть от 70 до 100");
        verifyNoInteractions(repository, alerts);
    }
}
