package qa.portfolio.asthma;

import java.util.ArrayList;
import java.util.List;

/**
 * ИИ-ассистент (демо): предлагает предварительный план по клиническим
 * правилам на основе последнего измерения и динамики показателей.
 * План не является назначением и требует подтверждения врачом.
 */
public class TreatmentPlanAdvisor {

    private static final String DISCLAIMER =
            "Предварительный план сформирован ИИ-ассистентом по демо-правилам "
                    + "и не является медицинским назначением. "
                    + "Обязателен к проверке и утверждению лечащим врачом.";

    private final AsthmaRiskEvaluator riskEvaluator;
    private final AsthmaDynamicsCalculator dynamicsCalculator;

    public TreatmentPlanAdvisor(
            AsthmaRiskEvaluator riskEvaluator,
            AsthmaDynamicsCalculator dynamicsCalculator
    ) {
        this.riskEvaluator = riskEvaluator;
        this.dynamicsCalculator = dynamicsCalculator;
    }

    public PreliminaryTreatmentPlan advise(
            PatientProfile patient,
            List<AsthmaMeasurement> measurements
    ) {
        List<AsthmaMeasurement> sorted =
                AsthmaDynamicsCalculator.sortedByTime(measurements);
        if (sorted.isEmpty()) {
            throw new IllegalStateException(
                    "Недостаточно измерений для расчёта предварительного плана"
            );
        }
        AsthmaMeasurement latest = sorted.get(sorted.size() - 1);
        RiskAssessment assessment = riskEvaluator.assess(patient, latest);
        AsthmaDynamics dynamics = dynamicsCalculator.calculate(sorted);
        RiskLevel level = assessment.level();

        String controlLevel;
        String controlStatus;
        if (level == RiskLevel.CRITICAL) {
            controlLevel = "UNCONTROLLED";
            controlStatus = "Неконтролируемая";
        } else if (level == RiskLevel.WARNING
                || "WORSENING".equals(dynamics.trend())
                || latest.symptomScore() > 2) {
            controlLevel = "PARTIAL";
            controlStatus = "Частично контролируемая";
        } else {
            controlLevel = "CONTROLLED";
            controlStatus = "Контролируемая";
        }

        String reasonsText = assessment.reasons().isEmpty()
                ? "отклонений нет"
                : String.join("; ", assessment.reasons());
        String summary;
        if (level == RiskLevel.CRITICAL) {
            summary = "Неконтролируемая бронхиальная астма: выявлены "
                    + "критичные показатели (" + reasonsText
                    + "). Требуется срочная оценка врачом.";
        } else if (!"CONTROLLED".equals(controlLevel)) {
            summary = "Частично контролируемая бронхиальная астма: "
                    + reasonsText + ". "
                    + ("WORSENING".equals(dynamics.trend())
                    ? "Динамика отрицательная по сравнению с предыдущими "
                    + "измерениями."
                    : "Рекомендовано наблюдение в динамике.");
        } else {
            summary = "Контролируемое течение: показатели в пределах целевых "
                    + "значений, значимой отрицательной динамики нет.";
        }

        List<String> actions = new ArrayList<>();
        actions.add("Продолжать ведение дневника показателей "
                + "(SpO2, ЧСС, ЧДД, ПСВ, симптомы).");
        if (level == RiskLevel.CRITICAL) {
            actions.add("Немедленно связаться с лечащим врачом или вызвать "
                    + "скорую помощь при нарастающей одышке, цианозе или "
                    + "спутанности сознания.");
            actions.add("Повторить измерение SpO2, ЧСС и ПСВ после "
                    + "стабилизации состояния.");
        } else if (level == RiskLevel.WARNING) {
            actions.add("Связаться с лечащим врачом для оценки показателей "
                    + "в ближайшее время.");
        }
        if ("WORSENING".equals(dynamics.trend())) {
            actions.add("Обсудить с врачом коррекцию терапии из-за "
                    + "отрицательной динамики (ПСВ/SpO2/симптомы).");
        } else if ("IMPROVING".equals(dynamics.trend())) {
            actions.add("Продолжать текущий план: динамика положительная, "
                    + "контроль через 2–4 недели.");
        } else if ("STABLE".equals(dynamics.trend())) {
            actions.add("Плановый контроль показателей и визит к врачу "
                    + "по расписанию.");
        }
        actions.add("Не менять дозы и схему базисной терапии самостоятельно.");

        List<String> medications = new ArrayList<>();
        if (level == RiskLevel.CRITICAL) {
            medications.add("Экстренная помощь (кислород, бронхолитики, "
                    + "системные ГКС) — только по решению врача или скорой "
                    + "помощи; не откладывать медицинскую оценку.");
        } else if (level == RiskLevel.WARNING
                || "WORSENING".equals(dynamics.trend())) {
            medications.add("Рассмотреть step-up базисной терапии по "
                    + "клиническим рекомендациям (например, усиление ИГКС "
                    + "или комбинация ИГКС/ДДБА); препарат и дозу определяет "
                    + "врач.");
        } else {
            medications.add("Продолжить текущую базисную терапию ("
                    + patient.controllerTherapy() + "); проверить "
                    + "приверженность и технику ингаляции.");
        }

        List<String> monitoring = new ArrayList<>();
        if (level == RiskLevel.CRITICAL) {
            monitoring.add("SpO2 и ЧСС — каждые 15–30 минут до осмотра "
                    + "врачом; ПСВ — после стабилизации.");
        } else if (level == RiskLevel.WARNING) {
            monitoring.add("SpO2, ЧСС, ЧДД, ПСВ — 2 раза в день "
                    + "(утро/вечер) в течение 3–5 дней.");
        } else {
            monitoring.add("SpO2, ЧСС, ЧДД, ПСВ — ежедневно 1–2 раза в день; "
                    + "симптомы — по шкале 0–10.");
        }

        List<String> redFlags = List.of(
                "SpO2 < 92%",
                "ЧСС > 120 уд/мин",
                "ЧДД > 24/мин",
                "ПСВ < 50% от лучшего",
                "Симптомы ≥ 7/10",
                "Нарастающая одышка, невозможность говорить, цианоз"
        );

        return new PreliminaryTreatmentPlan(
                "PRELIMINARY",
                level,
                controlLevel,
                controlStatus,
                summary,
                List.copyOf(actions),
                List.copyOf(medications),
                List.copyOf(monitoring),
                redFlags,
                "Демо-правила на основе общих принципов клинических "
                        + "рекомендаций по бронхиальной астме (GINA/РКР): "
                        + "оценка контроля, зоны ПСВ, ступенчатая терапия.",
                DISCLAIMER,
                true,
                "AI-ассистент (демо, клинические правила)"
        );
    }
}
