package qa.portfolio.asthma;

/**
 * Динамика показателей между первым и последним измерением.
 */
public record AsthmaDynamics(
        int dataPoints,
        String trend,
        double spo2Change,
        double heartRateChange,
        double respiratoryRateChange,
        double peakFlowChange,
        double peakFlowPercentChange,
        double symptomScoreChange,
        String summary
) {
}
