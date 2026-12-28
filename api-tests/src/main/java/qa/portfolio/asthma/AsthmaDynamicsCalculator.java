package qa.portfolio.asthma;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Расчёт динамики показателей по первому и последнему измерению периода.
 */
public class AsthmaDynamicsCalculator {

    public AsthmaDynamics calculate(List<AsthmaMeasurement> measurements) {
        List<AsthmaMeasurement> sorted = sortedByTime(measurements);
        if (sorted.size() < 2) {
            String summary = sorted.isEmpty()
                    ? "Нет измерений для оценки динамики"
                    : "Недостаточно данных для оценки динамики";
            return new AsthmaDynamics(
                    sorted.size(), "INSUFFICIENT_DATA",
                    0, 0, 0, 0, 0, 0, summary
            );
        }
        AsthmaMeasurement first = sorted.get(0);
        AsthmaMeasurement last = sorted.get(sorted.size() - 1);
        double spo2Change = last.spo2() - first.spo2();
        double heartRateChange = last.heartRate() - first.heartRate();
        double respiratoryRateChange =
                last.respiratoryRate() - first.respiratoryRate();
        double peakFlowChange = last.peakFlow() - first.peakFlow();
        double peakFlowPercentChange = first.peakFlow() == 0
                ? 0
                : (last.peakFlow() - first.peakFlow()) * 100.0 / first.peakFlow();
        double symptomScoreChange = last.symptomScore() - first.symptomScore();

        int score = 0;
        if (spo2Change <= -2) {
            score += 2;
        } else if (spo2Change >= 2) {
            score -= 2;
        }
        if (peakFlowPercentChange <= -10) {
            score += 2;
        } else if (peakFlowPercentChange >= 10) {
            score -= 2;
        }
        if (symptomScoreChange >= 2) {
            score += 2;
        } else if (symptomScoreChange <= -2) {
            score -= 2;
        }
        if (heartRateChange >= 10) {
            score += 1;
        } else if (heartRateChange <= -10) {
            score -= 1;
        }
        if (respiratoryRateChange >= 3) {
            score += 1;
        } else if (respiratoryRateChange <= -3) {
            score -= 1;
        }
        String trend = score >= 1
                ? "WORSENING"
                : score <= -1 ? "IMPROVING" : "STABLE";
        String summary;
        if ("WORSENING".equals(trend)) {
            summary = "Отрицательная динамика: SpO2 "
                    + signed(spo2Change) + ", ПСВ "
                    + signed(peakFlowChange) + " л/мин ("
                    + signed(peakFlowPercentChange) + "%), симптомы "
                    + signed(symptomScoreChange);
        } else if ("IMPROVING".equals(trend)) {
            summary = "Положительная динамика: SpO2 "
                    + signed(spo2Change) + ", ПСВ "
                    + signed(peakFlowChange) + " л/мин ("
                    + signed(peakFlowPercentChange) + "%), симптомы "
                    + signed(symptomScoreChange);
        } else {
            summary = "Показатели стабильны без значимой динамики";
        }
        return new AsthmaDynamics(
                sorted.size(),
                trend,
                AsthmaRiskEvaluator.round1(spo2Change),
                AsthmaRiskEvaluator.round1(heartRateChange),
                AsthmaRiskEvaluator.round1(respiratoryRateChange),
                AsthmaRiskEvaluator.round1(peakFlowChange),
                AsthmaRiskEvaluator.round1(peakFlowPercentChange),
                AsthmaRiskEvaluator.round1(symptomScoreChange),
                summary
        );
    }

    public static List<AsthmaMeasurement> sortedByTime(
            List<AsthmaMeasurement> measurements
    ) {
        List<AsthmaMeasurement> sorted = new ArrayList<>();
        if (measurements != null) {
            sorted.addAll(measurements);
        }
        sorted.sort(Comparator.comparing(AsthmaMeasurement::measuredAt)
                .thenComparingLong(AsthmaMeasurement::id));
        return sorted;
    }

    private static String signed(double value) {
        return String.format(Locale.ROOT, "%+.1f", value);
    }
}
