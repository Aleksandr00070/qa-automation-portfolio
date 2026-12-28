package qa.portfolio.asthma;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Оценка показателей пациента по пороговым значениям демо-правил.
 * Критерии вдохновлены общими принципами клинических рекомендаций по астме,
 * но не являются медицинским стандартом.
 */
public class AsthmaRiskEvaluator {

    public RiskAssessment assess(PatientProfile patient, AsthmaMeasurement measurement) {
        return assess(
                patient,
                measurement.spo2(),
                measurement.heartRate(),
                measurement.respiratoryRate(),
                measurement.peakFlow(),
                measurement.symptomScore()
        );
    }

    public RiskAssessment assess(
            PatientProfile patient,
            int spo2,
            int heartRate,
            int respiratoryRate,
            int peakFlow,
            int symptomScore
    ) {
        if (patient == null || patient.personalBestPeakFlow() <= 0) {
            throw new IllegalArgumentException("Не указан персональный лучший ПСВ пациента");
        }
        double peakFlowPercent = round1(
                peakFlow * 100.0 / patient.personalBestPeakFlow()
        );
        List<String> critical = new ArrayList<>();
        List<String> warning = new ArrayList<>();

        if (spo2 < 92) {
            critical.add("SpO2 " + spo2 + "% ниже 92%");
        } else if (spo2 < 95) {
            warning.add("SpO2 " + spo2 + "% (92–94%)");
        }

        if (heartRate > 120) {
            critical.add("ЧСС " + heartRate + " уд/мин выше 120");
        } else if (heartRate > 100) {
            warning.add("ЧСС " + heartRate + " уд/мин (101–120)");
        }

        if (respiratoryRate > 24) {
            critical.add("ЧДД " + respiratoryRate + "/мин выше 24");
        } else if (respiratoryRate > 20) {
            warning.add("ЧДД " + respiratoryRate + "/мин (21–24)");
        }

        if (peakFlowPercent < 50.0) {
            critical.add(String.format(
                    Locale.ROOT,
                    "ПСВ %d л/мин (%.1f%% от лучшего, ниже 50%%)",
                    peakFlow,
                    peakFlowPercent
            ));
        } else if (peakFlowPercent < 80.0) {
            warning.add(String.format(
                    Locale.ROOT,
                    "ПСВ %d л/мин (%.1f%% от лучшего, 50–79%%)",
                    peakFlow,
                    peakFlowPercent
            ));
        }

        if (symptomScore >= 7) {
            critical.add("Симптомы " + symptomScore + "/10 (7 и выше)");
        } else if (symptomScore >= 4) {
            warning.add("Симптомы " + symptomScore + "/10 (4–6)");
        }

        RiskLevel level;
        List<String> reasons = new ArrayList<>();
        if (!critical.isEmpty()) {
            level = RiskLevel.CRITICAL;
            reasons.addAll(critical);
            reasons.addAll(warning);
        } else if (!warning.isEmpty()) {
            level = RiskLevel.WARNING;
            reasons.addAll(warning);
        } else {
            level = RiskLevel.NORMAL;
        }
        return new RiskAssessment(level, List.copyOf(reasons), peakFlowPercent);
    }

    public static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
