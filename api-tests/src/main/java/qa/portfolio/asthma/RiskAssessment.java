package qa.portfolio.asthma;

import java.util.List;

/**
 * Результат оценки измерения по пороговым значениям.
 */
public record RiskAssessment(
        RiskLevel level,
        List<String> reasons,
        double peakFlowPercentOfBest
) {
}
