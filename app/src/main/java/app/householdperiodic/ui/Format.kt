package app.householdperiodic.ui

import app.householdperiodic.data.Asset
import app.householdperiodic.data.Item
import app.householdperiodic.domain.Anchor
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.Category
import app.householdperiodic.domain.IntervalUnit
import app.householdperiodic.domain.Recurrence
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import kotlin.math.abs

private val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

fun formatDate(d: LocalDate): String = d.format(dateFmt)

fun describeDue(item: Item, asset: Asset?, today: LocalDate = LocalDate.now()): String {
    val days = Recurrence.daysLeft(today, item.nextDue)
    val byDate = when {
        days < 0 -> "${plural(abs(days), "day")} overdue (${formatDate(item.nextDue)})"
        days == 0L -> "due today"
        days == 1L -> "due tomorrow"
        else -> "due in ${plural(days, "day")} (${formatDate(item.nextDue)})"
    }
    val km = item.nextDueKm
    val odo = asset?.odometerKm
    val byKm = when {
        km == null -> null
        odo == null -> "or at %,d km".format(km)
        km - odo < 0 -> "%,d km over".format(odo - km)
        else -> "or in %,d km".format(km - odo)
    }
    return listOfNotNull(byDate, byKm).joinToString(" ")
}

fun describeInterval(item: Item): String {
    val unit = when (item.intervalUnit) {
        IntervalUnit.DAYS -> "day"; IntervalUnit.WEEKS -> "week"
        IntervalUnit.MONTHS -> "month"; IntervalUnit.YEARS -> "year"
    }
    val base = if (item.intervalCount == 1) "Every $unit" else "Every ${item.intervalCount} ${unit}s"
    return if (item.intervalKm != null) "$base or %,d km".format(item.intervalKm) else base
}

fun formatMoney(minor: Long?, currency: String): String? {
    minor ?: return null
    val f = NumberFormat.getCurrencyInstance()
    try { f.currency = Currency.getInstance(currency) } catch (_: IllegalArgumentException) {}
    return f.format(minor / 100.0)
}

/** "1.234,50" or "1234.5" -> 123450 minor units. */
fun parseMoney(text: String): Long? {
    val cleaned = text.trim().replace(" ", "")
    if (cleaned.isEmpty()) return null
    val normalized = if (cleaned.contains(',') && cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.'))
        cleaned.replace(".", "").replace(',', '.') else cleaned.replace(",", "")
    return normalized.toBigDecimalOrNull()?.movePointRight(2)?.toLong()
}

fun plural(n: Long, word: String) = if (n == 1L) "1 $word" else "$n ${word}s"

val AssetType.label get() = when (this) {
    AssetType.CAR -> "Car"; AssetType.HOUSE -> "House"; AssetType.APARTMENT -> "Apartment"; AssetType.OTHER -> "Other"
}
val Category.label get() = when (this) {
    Category.INSURANCE -> "Insurance"; Category.INSPECTION -> "Inspection"; Category.SERVICE -> "Service"
    Category.TYRES -> "Tyres"; Category.TAX -> "Tax / fee"; Category.MAINTENANCE -> "Maintenance"; Category.OTHER -> "Other"
}
val IntervalUnit.label get() = when (this) {
    IntervalUnit.DAYS -> "days"; IntervalUnit.WEEKS -> "weeks"; IntervalUnit.MONTHS -> "months"; IntervalUnit.YEARS -> "years"
}
val Anchor.label get() = when (this) {
    Anchor.FIXED_SCHEDULE -> "Keep the same date (renewals)"
    Anchor.FROM_COMPLETION -> "Count from the day it was done"
}
