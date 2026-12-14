package com.example.i18n

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.StoreSettingsEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WeekDay(val index: Int, val labelEn: String, val labelAr: String, val shortEn: String, val shortAr: String) {
    SAT(0, "Saturday", "السبت", "Sat", "السبت"),
    SUN(1, "Sunday", "الأحد", "Sun", "الأحد"),
    MON(2, "Monday", "الاثنين", "Mon", "الاثنين"),
    TUE(3, "Tuesday", "الثلاثاء", "Tue", "الثلاثاء"),
    WED(4, "Wednesday", "الأربعاء", "Wed", "الأربعاء"),
    THU(5, "Thursday", "الخميس", "Thu", "الخميس"),
    FRI(6, "Friday", "الجمعة", "Fri", "الجمعة");

    companion object {
        fun today(): WeekDay {
            return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.SATURDAY -> SAT
                Calendar.SUNDAY -> SUN
                Calendar.MONDAY -> MON
                Calendar.TUESDAY -> TUE
                Calendar.WEDNESDAY -> WED
                Calendar.THURSDAY -> THU
                Calendar.FRIDAY -> FRI
                else -> SAT
            }
        }
    }
}

data class WeeklyScheduleStats(
    val totalEmployees: Int = 0,
    val totalWorkDays: Int = 0,
    val totalDaysOff: Int = 0,
    val attendanceByDay: Map<WeekDay, Int> = emptyMap(),
    val offByDay: Map<WeekDay, Int> = emptyMap(),
    val highestAttendanceDay: Pair<WeekDay, Int>? = null,
    val lowestAttendanceDay: Pair<WeekDay, Int>? = null,
    val highestOffDay: Pair<WeekDay, Int>? = null,
    val lowestOffDay: Pair<WeekDay, Int>? = null
)

object ShiftFormatter {
    val presetShifts = listOf(
        "OFF",
        "8:00 PM to 7:00 AM",
        "6:00 PM to 5:00 AM",
        "11:00 PM to 10:00 AM",
        "11:00 AM to 10:00 PM",
        "7:00 AM to 7:00 PM",
        "7:00 PM to 6:00 AM",
        "11:00 PM to 11:00 AM",
        "7:00 PM to 9:00 PM",
        "9:00 PM to 1:00 PM",
        "10:00 PM to 10:00 AM",
        "7:00 PM to 7:00 AM",
        "4:00 PM to 3:00 AM",
        "9:00 AM to 5:00 PM"
    )

    fun localizeShift(
        raw: String,
        isArabic: Boolean,
        presets: List<PresetShiftEntity> = emptyList()
    ): String {
        val trimmed = raw.trim()
        val matchedPreset = presets.firstOrNull {
            it.canonicalShift.equals(trimmed, ignoreCase = true) ||
                (it.labelAr.isNotBlank() && it.labelAr == trimmed)
        }
        if (matchedPreset != null) {
            if (matchedPreset.isDayOff) {
                return if (isArabic) matchedPreset.labelAr.ifBlank { "إجازة" } else "Day Off"
            }
            return if (isArabic) {
                matchedPreset.labelAr.ifBlank { translateCanonicalShiftAr(matchedPreset.canonicalShift) }
            } else {
                matchedPreset.canonicalShift
            }
        }

        if (isOff(trimmed)) {
            return if (isArabic) "إجازة" else "Day Off"
        }
        if (!isArabic) return trimmed
        return translateCanonicalShiftAr(trimmed)
    }

    private fun translateCanonicalShiftAr(trimmed: String): String {
        val regex = Regex("""^(\d{1,2}(?::\d{2})?)\s*(AM|PM)\s+to\s+(\d{1,2}(?::\d{2})?)\s*(AM|PM)$""", RegexOption.IGNORE_CASE)
        val match = regex.matchEntire(trimmed)
        if (match != null) {
            val startHour = match.groupValues[1].substringBefore(":").toIntOrNull()
            val startPeriod = match.groupValues[2].uppercase(Locale.US)
            val endHour = match.groupValues[3].substringBefore(":").toIntOrNull()
            val endPeriod = match.groupValues[4].uppercase(Locale.US)
            val isAfternoonToDawn = startHour == 4 && startPeriod == "PM" && endHour in 1..4 && endPeriod == "AM"
            val start = formatHourAr(match.groupValues[1], startPeriod, preferAsr = isAfternoonToDawn)
            val end = formatHourAr(match.groupValues[3], endPeriod, preferFajr = (endHour in 1..4 && endPeriod == "AM"))
            return "من $start إلى $end"
        }
        return trimmed
    }

    private fun formatHourAr(
        timeStr: String,
        period: String,
        preferAsr: Boolean = false,
        preferFajr: Boolean = false
    ): String {
        val cleanTime = if (timeStr.endsWith(":00")) timeStr.removeSuffix(":00") else timeStr
        val periodAr = when {
            period == "PM" && preferAsr -> "عصرًا"
            period == "AM" && preferFajr -> "فجرًا"
            period == "AM" -> "صباحًا"
            else -> "مساءً"
        }
        return "$cleanTime $periodAr"
    }

    fun getDayShift(emp: EmployeeEntity, day: WeekDay): String = when (day) {
        WeekDay.SAT -> emp.satShift
        WeekDay.SUN -> emp.sunShift
        WeekDay.MON -> emp.monShift
        WeekDay.TUE -> emp.tueShift
        WeekDay.WED -> emp.wedShift
        WeekDay.THU -> emp.thuShift
        WeekDay.FRI -> emp.friShift
    }

    fun isDayModified(emp: EmployeeEntity, day: WeekDay): Boolean = when (day) {
        WeekDay.SAT -> emp.satModified
        WeekDay.SUN -> emp.sunModified
        WeekDay.MON -> emp.monModified
        WeekDay.TUE -> emp.tueModified
        WeekDay.WED -> emp.wedModified
        WeekDay.THU -> emp.thuModified
        WeekDay.FRI -> emp.friModified
    }

    fun hasAnyModifiedDay(emp: EmployeeEntity): Boolean =
        WeekDay.entries.any { isDayModified(emp, it) }

    fun isOff(shift: String): Boolean {
        val t = shift.trim()
        return t.equals("OFF", ignoreCase = true) || t.equals("Day Off", ignoreCase = true) || t == "إجازة"
    }

    fun countWorkDays(emp: EmployeeEntity): Int =
        WeekDay.entries.count { !isOff(getDayShift(emp, it)) }

    fun countDaysOff(emp: EmployeeEntity): Int = 7 - countWorkDays(emp)

    fun withUpdatedDay(
        emp: EmployeeEntity,
        day: WeekDay,
        newShift: String,
        modified: Boolean
    ): EmployeeEntity = when (day) {
        WeekDay.SAT -> emp.copy(satShift = newShift, satModified = modified)
        WeekDay.SUN -> emp.copy(sunShift = newShift, sunModified = modified)
        WeekDay.MON -> emp.copy(monShift = newShift, monModified = modified)
        WeekDay.TUE -> emp.copy(tueShift = newShift, tueModified = modified)
        WeekDay.WED -> emp.copy(wedShift = newShift, wedModified = modified)
        WeekDay.THU -> emp.copy(thuShift = newShift, thuModified = modified)
        WeekDay.FRI -> emp.copy(friShift = newShift, friModified = modified)
    }

    fun computeWeeklyStats(employees: List<EmployeeEntity>): WeeklyScheduleStats {
        if (employees.isEmpty()) return WeeklyScheduleStats()
        val totalWork = employees.sumOf { countWorkDays(it) }
        val totalOff = employees.sumOf { countDaysOff(it) }
        val attendanceByDay = WeekDay.entries.associateWith { day ->
            employees.count { !isOff(getDayShift(it, day)) }
        }
        val offByDay = WeekDay.entries.associateWith { day ->
            employees.count { isOff(getDayShift(it, day)) }
        }
        val maxAtt = attendanceByDay.maxByOrNull { it.value }?.toPair()
        val minAtt = attendanceByDay.minByOrNull { it.value }?.toPair()
        val maxOff = offByDay.maxByOrNull { it.value }?.toPair()
        val minOff = offByDay.minByOrNull { it.value }?.toPair()
        return WeeklyScheduleStats(
            totalEmployees = employees.size,
            totalWorkDays = totalWork,
            totalDaysOff = totalOff,
            attendanceByDay = attendanceByDay,
            offByDay = offByDay,
            highestAttendanceDay = maxAtt,
            lowestAttendanceDay = minAtt,
            highestOffDay = maxOff,
            lowestOffDay = minOff
        )
    }
}

object FormatUtils {
    fun money(amount: Double, settings: StoreSettingsEntity, isArabic: Boolean): String {
        val currency = if (isArabic) settings.currencyAr else settings.currencyEn
        val formatted = String.format(Locale.US, "%,.2f", amount)
        return "$formatted $currency"
    }

    fun qty(value: Double, unitType: String, isArabic: Boolean): String {
        val numStr = if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
        val unitLabel = when (unitType) {
            "KG" -> if (isArabic) "كجم" else "kg"
            else -> if (isArabic) "قطعة" else "pc"
        }
        return "$numStr $unitLabel"
    }

    fun dateTime(millis: Long, isArabic: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.US
        return SimpleDateFormat("dd MMM, hh:mm a", locale).format(Date(millis))
    }

    fun daysUntil(expiryMillis: Long?): Int? {
        if (expiryMillis == null) return null
        val diff = expiryMillis - System.currentTimeMillis()
        return kotlin.math.ceil(diff / (24.0 * 60 * 60 * 1000)).toInt()
    }

    fun buildReceiptText(
        orderWithItems: SaleOrderWithItems,
        settings: StoreSettingsEntity,
        strings: AppStrings
    ): String {
        val order = orderWithItems.order
        val isAr = strings.isArabic
        val storeName = if (isAr) settings.storeNameAr else settings.storeNameEn
        val branch = if (isAr) settings.branchNameAr else settings.branchNameEn
        val tagline = if (isAr) settings.taglineAr else settings.taglineEn
        val footer = if (isAr) settings.receiptFooterAr else settings.receiptFooterEn

        val sb = StringBuilder()
        sb.appendLine("================================")
        sb.appendLine(storeName)
        sb.appendLine(branch)
        if (tagline.isNotBlank()) sb.appendLine(tagline)
        sb.appendLine("================================")
        sb.appendLine("${strings.invoiceNo}: ${order.invoiceNumber}")
        sb.appendLine(dateTime(order.createdAt, isAr))
        sb.appendLine(if (order.orderType == "DELIVERY") strings.deliveryOrderMode else strings.directPosSale)
        if (order.customerName.isNotBlank()) {
            sb.appendLine("${strings.customerName}: ${order.customerName}")
        }
        if (order.customerPhone.isNotBlank()) {
            sb.appendLine("${strings.customerPhone}: ${order.customerPhone}")
        }
        if (order.deliveryAddress.isNotBlank()) {
            sb.appendLine("${strings.deliveryAddress}: ${order.deliveryAddress}")
        }
        if (order.courierName.isNotBlank()) {
            sb.appendLine("${strings.assignCourier}: ${order.courierName}")
        }
        sb.appendLine("--------------------------------")
        orderWithItems.items.forEach { item ->
            val name = if (isAr) item.productNameAr else item.productNameEn
            sb.appendLine(name)
            sb.appendLine("  ${qty(item.quantity, item.unitType, isAr)} x ${money(item.unitPrice, settings, isAr)} = ${money(item.lineTotal, settings, isAr)}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("${strings.subtotal}: ${money(order.subtotal, settings, isAr)}")
        if (order.discountAmount > 0.0) {
            sb.appendLine("${strings.discount}: -${money(order.discountAmount, settings, isAr)}")
        }
        if (order.deliveryFee > 0.0) {
            sb.appendLine("${strings.deliveryFee}: ${money(order.deliveryFee, settings, isAr)}")
        }
        sb.appendLine("${strings.grandTotal}: ${money(order.grandTotal, settings, isAr)}")
        if (order.returnedAmount > 0.0) {
            sb.appendLine("${strings.returnedLabel}: -${money(order.returnedAmount, settings, isAr)}")
        }
        val payLabel = when (order.paymentMethod) {
            "CREDIT" -> strings.payCredit
            "WALLET" -> strings.payWallet
            else -> strings.payCash
        }
        sb.appendLine("${strings.paymentMethod}: $payLabel")
        sb.appendLine("================================")
        if (footer.isNotBlank()) sb.appendLine(footer)
        return sb.toString()
    }

    fun buildScheduleShareText(
        employees: List<EmployeeEntity>,
        strings: AppStrings,
        presets: List<PresetShiftEntity> = emptyList()
    ): String {
        val isAr = strings.isArabic
        val stats = ShiftFormatter.computeWeeklyStats(employees)
        val sb = StringBuilder()
        sb.appendLine(if (isAr) "جدول الدوام الأسبوعي للموظفين (السبت - الجمعة)" else "Weekly Staff Shift Schedule (Sat - Fri)")
        sb.appendLine("================================")
        employees.forEach { emp ->
            val name = if (isAr) emp.nameAr else emp.nameEn
            val work = ShiftFormatter.countWorkDays(emp)
            val off = 7 - work
            sb.appendLine("$name • ${strings.regularShift}: ${ShiftFormatter.localizeShift(emp.regularShift, isAr, presets)} (${strings.workDaysCol}: $work | ${strings.daysOffCol}: $off)")
            WeekDay.entries.forEach { day ->
                val dayName = if (isAr) day.labelAr else day.labelEn
                val shift = ShiftFormatter.localizeShift(ShiftFormatter.getDayShift(emp, day), isAr, presets)
                val modMark = if (ShiftFormatter.isDayModified(emp, day)) " *" else ""
                sb.appendLine("  - $dayName: $shift$modMark")
            }
            sb.appendLine()
        }
        sb.appendLine("--------------------------------")
        sb.appendLine(strings.weeklySummaryTitle)
        sb.appendLine("${strings.totalWorkDaysLabel}: ${stats.totalWorkDays} | ${strings.totalDaysOffLabel}: ${stats.totalDaysOff}")
        stats.highestAttendanceDay?.let { (d, c) ->
            sb.appendLine("${strings.highestAttendanceLabel}: ${if (isAr) d.labelAr else d.labelEn} ($c)")
        }
        stats.lowestAttendanceDay?.let { (d, c) ->
            sb.appendLine("${strings.lowestAttendanceLabel}: ${if (isAr) d.labelAr else d.labelEn} ($c)")
        }
        stats.highestOffDay?.let { (d, c) ->
            sb.appendLine("${strings.highestOffLabel}: ${if (isAr) d.labelAr else d.labelEn} ($c)")
        }
        return sb.toString()
    }

    fun buildScheduleCsv(
        employees: List<EmployeeEntity>,
        strings: AppStrings,
        presets: List<PresetShiftEntity> = emptyList()
    ): String {
        val isAr = strings.isArabic
        val stats = ShiftFormatter.computeWeeklyStats(employees)
        val sb = StringBuilder()
        // Header
        val dayHeaders = WeekDay.entries.joinToString(",") { "\"${if (isAr) it.labelAr else it.labelEn}\"" }
        sb.appendLine("\"${strings.navStaff}\",\"${strings.employeeRole}\",\"${strings.regularShift}\",$dayHeaders,\"${strings.workDaysCol}\",\"${strings.daysOffCol}\"")
        employees.forEach { emp ->
            val name = if (isAr) emp.nameAr else emp.nameEn
            val roleLabel = when {
                emp.isCourier -> strings.roleCourier
                emp.role == "CASHIER" -> strings.roleCashier
                emp.role == "MANAGER" -> strings.roleManager
                else -> strings.roleStaff
            }
            val reg = ShiftFormatter.localizeShift(emp.regularShift, isAr, presets)
            val days = WeekDay.entries.joinToString(",") { d ->
                "\"${ShiftFormatter.localizeShift(ShiftFormatter.getDayShift(emp, d), isAr, presets)}\""
            }
            val work = ShiftFormatter.countWorkDays(emp)
            val off = 7 - work
            sb.appendLine("\"$name\",\"$roleLabel\",\"$reg\",$days,$work,$off")
        }
        val attCols = WeekDay.entries.joinToString(",") { d -> (stats.attendanceByDay[d] ?: 0).toString() }
        val offCols = WeekDay.entries.joinToString(",") { d -> (stats.offByDay[d] ?: 0).toString() }
        sb.appendLine("\"${strings.dailyAttendanceRow}\",\"\",\"\",$attCols,${stats.totalWorkDays},\"\"")
        sb.appendLine("\"${strings.dailyDaysOffRow}\",\"\",\"\",$offCols,\"\",${stats.totalDaysOff}")
        return sb.toString()
    }

    fun buildScheduleJson(
        employees: List<EmployeeEntity>,
        strings: AppStrings,
        presets: List<PresetShiftEntity> = emptyList()
    ): String {
        val isAr = strings.isArabic
        val stats = ShiftFormatter.computeWeeklyStats(employees)
        val root = JSONObject()
        root.put("language", if (isAr) "ar" else "en")
        root.put("generatedAt", System.currentTimeMillis())
        root.put("summary", JSONObject().apply {
            put("totalEmployees", stats.totalEmployees)
            put("totalWorkDays", stats.totalWorkDays)
            put("totalDaysOff", stats.totalDaysOff)
            stats.highestAttendanceDay?.let { (d, c) ->
                put("highestAttendanceDay", if (isAr) d.labelAr else d.labelEn)
                put("highestAttendanceCount", c)
            }
            stats.lowestAttendanceDay?.let { (d, c) ->
                put("lowestAttendanceDay", if (isAr) d.labelAr else d.labelEn)
                put("lowestAttendanceCount", c)
            }
            stats.highestOffDay?.let { (d, c) ->
                put("highestOffDay", if (isAr) d.labelAr else d.labelEn)
                put("highestOffCount", c)
            }
            put("dailyAttendance", JSONObject().apply {
                WeekDay.entries.forEach { d ->
                    put(if (isAr) d.labelAr else d.labelEn, stats.attendanceByDay[d] ?: 0)
                }
            })
            put("dailyDaysOff", JSONObject().apply {
                WeekDay.entries.forEach { d ->
                    put(if (isAr) d.labelAr else d.labelEn, stats.offByDay[d] ?: 0)
                }
            })
        })
        root.put("employees", JSONArray().apply {
            employees.forEach { emp ->
                put(JSONObject().apply {
                    put("id", emp.id)
                    put("syncId", emp.syncId)
                    put("name", if (isAr) emp.nameAr else emp.nameEn)
                    put("nameEn", emp.nameEn)
                    put("nameAr", emp.nameAr)
                    put("role", emp.role)
                    put("regularShift", emp.regularShift)
                    put("regularShiftLocalized", ShiftFormatter.localizeShift(emp.regularShift, isAr, presets))
                    put("workDays", ShiftFormatter.countWorkDays(emp))
                    put("daysOff", ShiftFormatter.countDaysOff(emp))
                    put("schedule", JSONObject().apply {
                        WeekDay.entries.forEach { day ->
                            val raw = ShiftFormatter.getDayShift(emp, day)
                            put(day.name, JSONObject().apply {
                                put("dayLabel", if (isAr) day.labelAr else day.labelEn)
                                put("canonical", raw)
                                put("localized", ShiftFormatter.localizeShift(raw, isAr, presets))
                                put("modified", ShiftFormatter.isDayModified(emp, day))
                                put("isDayOff", ShiftFormatter.isOff(raw))
                            })
                        }
                    })
                })
            }
        })
        return root.toString(2)
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareFileContent(context: Context, fileName: String, mimeType: String, content: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
