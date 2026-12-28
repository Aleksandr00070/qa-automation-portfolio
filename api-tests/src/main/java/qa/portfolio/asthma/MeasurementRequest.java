package qa.portfolio.asthma;

/**
 * Запрос пациента на добавление измерения показателей.
 */
public record MeasurementRequest(
        String measuredAt,
        Integer spo2,
        Integer heartRate,
        Integer respiratoryRate,
        Integer peakFlow,
        Integer symptomScore,
        String note
) {
}
