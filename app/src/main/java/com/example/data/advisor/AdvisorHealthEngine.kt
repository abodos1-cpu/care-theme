package com.example.data.advisor

import androidx.compose.runtime.Immutable
import com.example.data.telemetry.ObdLiveSnapshot
import java.util.Locale

enum class AdvisorHealthLevel {
    OPTIMAL,
    NEEDS_VIN,
    CAUTION,
    CRITICAL
}

@Immutable
data class AdvisorHealthEvaluation(
    val level: AdvisorHealthLevel,
    val headlineAr: String,
    val alertsAr: List<String>,
    val suggestedPromptsAr: List<String>
)

object AdvisorHealthEngine {

    private const val ENGINE_TEMP_CAUTION_C = 99
    private const val ENGINE_TEMP_CRITICAL_C = 105
    private const val GEARBOX_TEMP_CAUTION_C = 102
    private const val GEARBOX_TEMP_CRITICAL_C = 115
    private const val TIRE_PSI_CAUTION = 30
    private const val TIRE_PSI_CRITICAL = 26
    private const val BATTERY_LOW_CAUTION_V = 12.2f
    private const val BATTERY_LOW_CRITICAL_V = 11.8f
    private const val BATTERY_HIGH_CRITICAL_V = 15.2f

    private val DEFAULT_PROMPTS_AR = listOf(
        "قيّم حالة سيارتي الحالية",
        "ما أفضل زيت لمكينتي؟",
        "هل حرارة المكينة والقير طبيعية؟",
        "ما ضغط الكفرات الأنسب للطرق والبر؟",
        "أهم نصائح القيادة في حرارة الصيف"
    )

    fun evaluate(
        obd: ObdLiveSnapshot,
        hasVehicleVin: Boolean,
        overdueMaintenanceCount: Int = 0
    ): AdvisorHealthEvaluation {
        val alerts = mutableListOf<String>()
        val dynamicPrompts = mutableListOf<String>()
        var severity = AdvisorHealthLevel.OPTIMAL

        fun escalate(target: AdvisorHealthLevel) {
            if (target.ordinal > severity.ordinal) {
                severity = target
            }
        }

        if (obd.isConnected) {
            val engineTemp = obd.engineTempC
            if (engineTemp != null) {
                when {
                    engineTemp >= ENGINE_TEMP_CRITICAL_C -> {
                        escalate(AdvisorHealthLevel.CRITICAL)
                        alerts += "حرارة المكينة حرجة ($engineTemp°C) — خفف السرعة وتوقف للفحص"
                        dynamicPrompts += "حرارة المكينة وصلت $engineTemp°C، ما الإجراء الآمن فوراً؟"
                    }
                    engineTemp >= ENGINE_TEMP_CAUTION_C -> {
                        escalate(AdvisorHealthLevel.CAUTION)
                        alerts += "حرارة المكينة مرتفعة نسبياً ($engineTemp°C)"
                        dynamicPrompts += "حرارة المكينة $engineTemp°C، هل هذا طبيعي في هذا الجو؟"
                    }
                }
            }

            val gearboxTemp = obd.gearboxTempC
            if (gearboxTemp != null) {
                when {
                    gearboxTemp >= GEARBOX_TEMP_CRITICAL_C -> {
                        escalate(AdvisorHealthLevel.CRITICAL)
                        alerts += "حرارة القير حرجة ($gearboxTemp°C) — أوقف الجهد وبرّد القير"
                        dynamicPrompts += "حرارة القير وصلت $gearboxTemp°C، كيف أبرّد القير بأمان؟"
                    }
                    gearboxTemp >= GEARBOX_TEMP_CAUTION_C -> {
                        escalate(AdvisorHealthLevel.CAUTION)
                        alerts += "حرارة القير مرتفعة ($gearboxTemp°C)"
                        dynamicPrompts += "حرارة القير $gearboxTemp°C، هل أحتاج تخفيف القيادة؟"
                    }
                }
            }

            val battery = obd.batteryVolts
            if (battery != null && battery > 0f) {
                val formatted = String.format(Locale.US, "%.1f", battery)
                when {
                    battery < BATTERY_LOW_CRITICAL_V || battery > BATTERY_HIGH_CRITICAL_V -> {
                        escalate(AdvisorHealthLevel.CRITICAL)
                        alerts += "جهد البطارية غير طبيعي ($formatted V)"
                        dynamicPrompts += "جهد البطارية $formatted فولت، هل يوجد خلل في البطارية أو الدينمو؟"
                    }
                    battery < BATTERY_LOW_CAUTION_V -> {
                        escalate(AdvisorHealthLevel.CAUTION)
                        alerts += "جهد البطارية منخفض نسبياً ($formatted V)"
                        dynamicPrompts += "جهد البطارية $formatted فولت، متى أحتاج فحص البطارية؟"
                    }
                }
            }

            val tpms = obd.tpmsReading
            if (tpms != null) {
                val pressures = listOf(tpms.flPsi, tpms.frPsi, tpms.rlPsi, tpms.rrPsi).filter { it > 0 }
                val minPsi = pressures.minOrNull()
                if (minPsi != null) {
                    when {
                        minPsi < TIRE_PSI_CRITICAL -> {
                            escalate(AdvisorHealthLevel.CRITICAL)
                            alerts += "ضغط أحد الكفرات منخفض جداً ($minPsi PSI)"
                            dynamicPrompts += "أحد الكفرات وصل $minPsi PSI، هل آمن إكمال القيادة؟"
                        }
                        minPsi < TIRE_PSI_CAUTION -> {
                            escalate(AdvisorHealthLevel.CAUTION)
                            alerts += "ضغط أحد الكفرات أقل من الموصى به ($minPsi PSI)"
                            dynamicPrompts += "ضغط الكفر $minPsi PSI، ما الضغط المثالي لسيارتي الآن؟"
                        }
                    }
                }
            }
        }

        if (overdueMaintenanceCount > 0) {
            escalate(AdvisorHealthLevel.CAUTION)
            alerts += if (overdueMaintenanceCount == 1) {
                "يوجد بند صيانة واحد مستحق أو قريب الموعد"
            } else {
                "يوجد $overdueMaintenanceCount بنود صيانة مستحقة أو قريبة"
            }
            dynamicPrompts += "لدي صيانة مستحقة، ما الأولويات الأهم الآن؟"
        }

        if (!hasVehicleVin && severity == AdvisorHealthLevel.OPTIMAL) {
            severity = AdvisorHealthLevel.NEEDS_VIN
        }

        val prompts = (dynamicPrompts + DEFAULT_PROMPTS_AR).distinct().take(5)
        val headline = when (severity) {
            AdvisorHealthLevel.CRITICAL -> alerts.firstOrNull() ?: "تنبيه فني عاجل للسيارة"
            AdvisorHealthLevel.CAUTION -> alerts.firstOrNull() ?: "ملاحظة فنية تحتاج انتباهك"
            AdvisorHealthLevel.NEEDS_VIN -> "أدخل رقم الشاصي لتخصيص النصائح لسيارتك"
            AdvisorHealthLevel.OPTIMAL -> if (obd.isConnected) {
                "القراءات الحية طبيعية ومستقرة ✓"
            } else {
                "جاهز لتقديم النصائح — اربط OBD2 للقراءات الحية"
            }
        }

        return AdvisorHealthEvaluation(
            level = severity,
            headlineAr = headline,
            alertsAr = alerts,
            suggestedPromptsAr = prompts
        )
    }

    fun formatReportForClipboard(report: SmartVehicleSpecsReport): String = buildString {
        appendLine("تقرير المستشار الذكي للسيارة")
        if (report.vehicleTitleAr.isNotBlank()) appendLine("السيارة: ${report.vehicleTitleAr}")
        if (report.vin.isNotBlank()) appendLine("رقم الشاصي (VIN): ${report.vin}")
        appendLine("--------------------------------")
        if (report.engineTempNormalAr.isNotBlank()) {
            appendLine("حرارة المكينة الطبيعية: ${report.engineTempNormalAr}")
        }
        if (report.engineTempDangerAr.isNotBlank()) {
            appendLine("حد خطورة المكينة: ${report.engineTempDangerAr}")
        }
        if (report.gearboxTempNormalAr.isNotBlank()) {
            appendLine("حرارة القير الطبيعية: ${report.gearboxTempNormalAr}")
        }
        if (report.gearboxTempDangerAr.isNotBlank()) {
            appendLine("حد خطورة القير: ${report.gearboxTempDangerAr}")
        }
        if (report.tirePressureRecommendedAr.isNotBlank()) {
            appendLine("ضغط الكفرات الموصى به: ${report.tirePressureRecommendedAr}")
        }
        if (report.engineOilSpecAr.isNotBlank()) {
            appendLine("زيت المكينة: ${report.engineOilSpecAr}")
        }
        if (report.gearboxOilSpecAr.isNotBlank()) {
            appendLine("زيت القير: ${report.gearboxOilSpecAr}")
        }
        if (report.smartAdvice.isNotEmpty()) {
            appendLine()
            appendLine("نصائح المستشار:")
            report.smartAdvice.forEachIndexed { index, tip ->
                appendLine("${index + 1}. $tip")
            }
        }
        if (report.sourcesSummaryAr.isNotBlank()) {
            appendLine()
            appendLine("المصادر: ${report.sourcesSummaryAr}")
        }
        appendLine("ملاحظة: المعلومات شبه دقيقة وللتأكد أكثر اربط قطعة OBD2.")
    }.trim()
}
