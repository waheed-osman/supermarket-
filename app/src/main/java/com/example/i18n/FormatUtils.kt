package com.example.i18n

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.StoreSettingsEntity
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

    fun localizeShift(raw: String, isArabic: Boolean): String {
        val trimmed = raw.trim()
        if (trimmed.equals("OFF", ignoreCase = true) || trimmed.equals("Day Off", ignoreCase = true) || trimmed == "إجازة") {
            return if (isArabic) "إجازة" else "Day Off"
        }
        if (!isArabic) return trimmed

        // Parse patterns like "8:00 PM to 7:00 AM"
        val regex = Regex("""^(\d{1,2}(?::\d{2})?)\s*(AM|PM)\s+to\s+(\d{1,2}(?::\d{2})?)\s*(AM|PM)$""", RegexOption.IGNORE_CASE)
        val match = regex.matchEntire(trimmed)
        if (match != null) {
            val start = formatHourAr(match.groupValues[1], match.groupValues[2].uppercase(Locale.US))
            val end = formatHourAr(match.groupValues[3], match.groupValues[4].uppercase(Locale.US))
            return "من $start إلى $end"
        }
        return trimmed
    }

    private fun formatHourAr(timeStr: String, period: String): String {
        val cleanTime = if (timeStr.endsWith(":00")) timeStr.removeSuffix(":00") else timeStr
        val periodAr = if (period == "AM") "صباحًا" else "مساءً"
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

    fun buildScheduleShareText(employees: List<EmployeeEntity>, strings: AppStrings): String {
        val isAr = strings.isArabic
        val sb = StringBuilder()
        sb.appendLine(if (isAr) "جدول الدوام الأسبوعي للموظفين" else "Weekly Staff Shift Schedule")
        sb.appendLine("================================")
        employees.forEach { emp ->
            val name = if (isAr) emp.nameAr else emp.nameEn
            sb.appendLine("$name (${ShiftFormatter.localizeShift(emp.regularShift, isAr)})")
            WeekDay.entries.forEach { day ->
                val dayName = if (isAr) day.labelAr else day.labelEn
                val shift = ShiftFormatter.localizeShift(ShiftFormatter.getDayShift(emp, day), isAr)
                sb.appendLine("  - $dayName: $shift")
            }
            sb.appendLine()
        }
        return sb.toString()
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
